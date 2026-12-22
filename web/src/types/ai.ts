import type { AppLanguage } from '../i18n/strings';
import type { AppMode } from './student';

export type AiChatRole = 'USER' | 'MODEL';

export type AiErrorKind =
  | 'NONE'
  | 'OFFLINE'
  | 'TIMEOUT'
  | 'QUOTA_EXCEEDED'
  | 'AUTH_REQUIRED'
  | 'PERMISSION_DENIED'
  | 'SERVER_NOT_CONFIGURED'
  | 'EMPTY_RESPONSE'
  | 'GENERIC';

export const AI_LIMITS = {
  MAX_HISTORY_TURNS: 12,
  MAX_PROMPT_CHARS: 4000,
  MAX_HISTORY_MESSAGE_CHARS: 6000,
  MAX_CONTEXT_BLOCK_CHARS: 16000,
  MAX_TOPIC_CONTEXT_CHARS: 1000,
  MAX_CONVERSATIONS_PER_MODE: 50,
} as const;

/**
 * Explicit opt-in toggles controlling which Business Mode data sections
 * the user authorizes sending to the AI Assistant.
 * Every toggle defaults to FALSE until explicitly enabled by the user.
 */
export interface AiBusinessContextSelection {
  overview: boolean;
  monthlyTrend: boolean;
  partiesAndDues: boolean;
  inventory: boolean;
  categoriesAndRecent: boolean;
}

export const EMPTY_BUSINESS_CONTEXT_SELECTION: AiBusinessContextSelection = {
  overview: false,
  monthlyTrend: false,
  partiesAndDues: false,
  inventory: false,
  categoriesAndRecent: false,
};

export function hasAnySelectedContext(selection: AiBusinessContextSelection): boolean {
  return (
    selection.overview ||
    selection.monthlyTrend ||
    selection.partiesAndDues ||
    selection.inventory ||
    selection.categoriesAndRecent
  );
}

export function countSelectedContextSections(selection: AiBusinessContextSelection): number {
  let count = 0;
  if (selection.overview) count++;
  if (selection.monthlyTrend) count++;
  if (selection.partiesAndDues) count++;
  if (selection.inventory) count++;
  if (selection.categoriesAndRecent) count++;
  return count;
}

export interface AiFinancialContext {
  promptBlock: string;
  isAllowed: boolean;
  isBlockedByMismatch: boolean;
  includedSections: Array<keyof AiBusinessContextSelection>;
}

/**
 * Local-only Dexie v3 table: `aiConversations`.
 * Strictly scoped by workspace DB (`guest` vs `u_<uid>`), `ownerScope`, and `mode`.
 */
export interface LocalAiConversation {
  id: string;
  ownerScope: string;
  mode: AppMode;
  title: string;
  createdAtMillis: number;
  updatedAtMillis: number;
}

/**
 * Local-only Dexie v3 table: `aiMessages`.
 * Always queried by both `conversationId` and `mode` to prevent cross-mode leakage.
 */
export interface LocalAiMessage {
  id?: number;
  conversationId: string;
  ownerScope: string;
  mode: AppMode;
  role: AiChatRole;
  content: string;
  createdAtMillis: number;
}

export interface AiChatRequestPayload {
  mode: AppMode;
  language: AppLanguage;
  prompt: string;
  history: Array<{ role: 'user' | 'model'; content: string }>;
  financialContextBlock?: string;
  topicContext?: string;
}

export interface AiTopicSeed {
  label: string;
  prompt: string;
  topicContext: string;
}

export const GUEST_OWNER_SCOPE = 'guest';

export function ownerScopeForWorkspaceKey(workspaceKey: string): string {
  if (!workspaceKey || workspaceKey === 'guest') {
    return GUEST_OWNER_SCOPE;
  }
  const uid = workspaceKey.startsWith('u:') ? workspaceKey.slice(2) : workspaceKey;
  return uid.trim() ? `uid:${uid.trim()}` : GUEST_OWNER_SCOPE;
}
