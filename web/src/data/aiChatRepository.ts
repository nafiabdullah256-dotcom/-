import type { HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import type { WorkspaceManager } from '../sync/workspaceManager';
import {
  AI_LIMITS,
  ownerScopeForWorkspaceKey,
  type AiChatRole,
  type LocalAiConversation,
  type LocalAiMessage,
} from '../types/ai';
import type { AppMode } from '../types/student';

/**
 * Local-only Dexie v3 repository for AI Assistant conversations and messages.
 *
 * Invariants:
 * - Strictly isolated per workspace DB (`hisab_bondhu_guest` vs `hisab_bondhu_u_<uid>`).
 * - Strictly isolated per `mode` (`business` vs `student`). Every read/write filters by both `mode` and `ownerScope`.
 * - Enforces Guest Write Lock (`manager.mutateGuestWorkspace`) on all Guest mutations.
 * - NEVER synced to Firestore (`firestore.rules` remains untouched).
 */

function isGuestKey(workspaceKey: string): boolean {
  return !workspaceKey || workspaceKey === 'guest';
}

function resolveUserUid(workspaceKey: string): string {
  return workspaceKey.startsWith('u:') ? workspaceKey.slice(2) : workspaceKey;
}

function getWorkspaceDb(
  manager: WorkspaceManager,
  workspaceKey: string
): HisabBondhuWorkspaceDb {
  return isGuestKey(workspaceKey)
    ? manager.openGuestWorkspace()
    : manager.openUserWorkspace(resolveUserUid(workspaceKey));
}

async function runAiWrite<T>(
  manager: WorkspaceManager,
  workspaceKey: string,
  operation: (db: HisabBondhuWorkspaceDb) => Promise<T>
): Promise<T> {
  if (isGuestKey(workspaceKey)) {
    return manager.mutateGuestWorkspace(operation);
  }
  const db = manager.openUserWorkspace(resolveUserUid(workspaceKey));
  return operation(db);
}

function generateConversationId(): string {
  const rand =
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID().slice(0, 12)
      : Math.random().toString(36).slice(2, 14);
  return `aic_${Date.now()}_${rand}`;
}

export function deriveConversationTitle(prompt: string, fallback: string): string {
  const singleLine = prompt.replace(/\s+/g, ' ').trim();
  if (!singleLine) return fallback;
  return singleLine.length > 48 ? `${singleLine.slice(0, 47)}…` : singleLine;
}

export async function listConversations(
  manager: WorkspaceManager,
  workspaceKey: string,
  mode: AppMode
): Promise<LocalAiConversation[]> {
  const ownerScope = ownerScopeForWorkspaceKey(workspaceKey);
  const db = getWorkspaceDb(manager, workspaceKey);
  const rows = await db.aiConversations.where('mode').equals(mode).toArray();
  return rows
    .filter((c) => c.ownerScope === ownerScope)
    .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis);
}

export async function getConversationMessages(
  manager: WorkspaceManager,
  workspaceKey: string,
  mode: AppMode,
  conversationId: string
): Promise<LocalAiMessage[]> {
  const ownerScope = ownerScopeForWorkspaceKey(workspaceKey);
  const db = getWorkspaceDb(manager, workspaceKey);
  const rows = await db.aiMessages
    .where('conversationId')
    .equals(conversationId)
    .toArray();
  return rows
    .filter((m) => m.mode === mode && m.ownerScope === ownerScope)
    .sort((a, b) => {
      if (a.createdAtMillis !== b.createdAtMillis) {
        return a.createdAtMillis - b.createdAtMillis;
      }
      return (a.id ?? 0) - (b.id ?? 0);
    });
}

export async function createConversation(
  manager: WorkspaceManager,
  workspaceKey: string,
  mode: AppMode,
  title: string,
  now = Date.now()
): Promise<LocalAiConversation> {
  const ownerScope = ownerScopeForWorkspaceKey(workspaceKey);
  const conversation: LocalAiConversation = {
    id: generateConversationId(),
    ownerScope,
    mode,
    title: title.trim().slice(0, 80),
    createdAtMillis: now,
    updatedAtMillis: now,
  };

  await runAiWrite(manager, workspaceKey, async (db) => {
    await db.transaction('rw', [db.aiConversations, db.aiMessages], async () => {
      await db.aiConversations.put(conversation);
      // Enforce sensible cap per mode by trimming oldest conversations beyond limit.
      const allForMode = (await db.aiConversations.where('mode').equals(mode).toArray())
        .filter((c) => c.ownerScope === ownerScope)
        .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis);
      if (allForMode.length > AI_LIMITS.MAX_CONVERSATIONS_PER_MODE) {
        const overflow = allForMode.slice(AI_LIMITS.MAX_CONVERSATIONS_PER_MODE);
        for (const oldConv of overflow) {
          await db.aiMessages.where('conversationId').equals(oldConv.id).delete();
          await db.aiConversations.delete(oldConv.id);
        }
      }
    });
  });

  return conversation;
}

export async function appendAiMessage(
  manager: WorkspaceManager,
  workspaceKey: string,
  params: {
    conversationId: string;
    mode: AppMode;
    role: AiChatRole;
    content: string;
    titleIfFirst?: string;
    now?: number;
  }
): Promise<LocalAiMessage> {
  const { conversationId, mode, role, content, titleIfFirst, now = Date.now() } = params;
  const ownerScope = ownerScopeForWorkspaceKey(workspaceKey);
  const trimmed = content.trim();
  if (!trimmed) {
    throw new Error('AI message content cannot be empty.');
  }

  return runAiWrite(manager, workspaceKey, async (db) => {
    return db.transaction('rw', [db.aiConversations, db.aiMessages], async () => {
      const conv = await db.aiConversations.get(conversationId);
      if (!conv || conv.mode !== mode || conv.ownerScope !== ownerScope) {
        throw new Error('Conversation not found in active mode/workspace.');
      }

      const message: LocalAiMessage = {
        conversationId,
        ownerScope,
        mode,
        role,
        content: trimmed,
        createdAtMillis: now,
      };
      const id = await db.aiMessages.add(message);

      const updates: Partial<LocalAiConversation> = { updatedAtMillis: now };
      if (titleIfFirst && conv.title.trim().length === 0) {
        updates.title = deriveConversationTitle(titleIfFirst, titleIfFirst);
      }
      await db.aiConversations.update(conversationId, updates);

      return { ...message, id };
    });
  });
}

export async function deleteConversationSafely(
  manager: WorkspaceManager,
  workspaceKey: string,
  mode: AppMode,
  conversationId: string
): Promise<boolean> {
  const ownerScope = ownerScopeForWorkspaceKey(workspaceKey);
  return runAiWrite(manager, workspaceKey, async (db) => {
    return db.transaction('rw', [db.aiConversations, db.aiMessages], async () => {
      const conv = await db.aiConversations.get(conversationId);
      if (!conv || conv.mode !== mode || conv.ownerScope !== ownerScope) {
        return false;
      }
      await db.aiMessages
        .where('conversationId')
        .equals(conversationId)
        .filter((m) => m.mode === mode && m.ownerScope === ownerScope)
        .delete();
      await db.aiConversations.delete(conversationId);
      return true;
    });
  });
}

export function buildTrimmedApiHistory(
  messages: readonly LocalAiMessage[]
): Array<{ role: 'user' | 'model'; content: string }> {
  return messages
    .slice(-AI_LIMITS.MAX_HISTORY_TURNS)
    .filter((m) => m.content.trim().length > 0)
    .map((m) => ({
      role: m.role === 'USER' ? 'user' : 'model',
      content: m.content.trim().slice(0, AI_LIMITS.MAX_HISTORY_MESSAGE_CHARS),
    }));
}
