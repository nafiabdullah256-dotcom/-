import 'fake-indexeddb/auto';
import Dexie from 'dexie';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
  appendAiMessage,
  buildTrimmedApiHistory,
  createConversation,
  deleteConversationSafely,
  getConversationMessages,
  listConversations,
} from '../../../src/data/aiChatRepository';
import { HisabBondhuMetaDb, HisabBondhuWorkspaceDb } from '../../../src/sync/dbSchema';
import { GuestMigrationLockError } from '../../../src/sync/errors';
import { WorkspaceManager } from '../../../src/sync/workspaceManager';

const NOW = 1_750_000_000_000;

describe('aiChatRepository — Dexie v3 upgrade, mode/workspace isolation, safe delete & Guest lock', () => {
  let metaDb: HisabBondhuMetaDb;
  let manager: WorkspaceManager;

  beforeEach(async () => {
    metaDb = new HisabBondhuMetaDb(`hisab_meta_ai_test_${Date.now()}_${Math.random()}`);
    manager = new WorkspaceManager(metaDb);
    const guestDb = manager.openGuestWorkspace();
    await guestDb.open();
    await Promise.all([guestDb.aiConversations.clear(), guestDb.aiMessages.clear()]);
  });

  afterEach(async () => {
    manager.closeAll();
    await metaDb.delete();
  });

  it('upgrades a v2 database to v3 additively without altering Business or Student records', async () => {
    const dbName = `hisab_v2_to_v3_${Date.now()}_${Math.random()}`;
    const v2 = new Dexie(dbName);
    v2.version(2).stores({
      profile: 'key, updatedAtMillis',
      transactions: 'syncId, type, dateEpochMillis, updatedAtMillis',
      parties: 'syncId, type, updatedAtMillis',
      partyTransactions: 'syncId, partySyncId, cashTransactionSyncId, updatedAtMillis',
      products: 'syncId, updatedAtMillis',
      purchases:
        'syncId, productSyncId, supplierSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      sales:
        'syncId, productSyncId, customerSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      stockMovements: 'syncId, productSyncId, dateEpochMillis, updatedAtMillis',
      syncTombstones: 'syncId, entityType, synced, deletedAtMillis',
      migrationBackups: 'migrationId, targetUid, createdAtMillis',
      studentLessonProgress: 'lessonId, completed, lastOpenedAtMillis',
      studentQuizAttempts: '++id, levelName, topicId, takenAtMillis',
      studentPracticeEntries: '++id, dateEpochMillis, createdAtMillis',
    });

    await v2.open();
    await v2.table('transactions').put({
      syncId: 'biz_keep_1',
      type: 'EXPENSE',
      amountPaisa: 45_000,
      categoryKey: 'rent',
      dateEpochMillis: NOW,
      description: 'Shop rent',
      partyName: '',
      paymentMethod: 'CASH',
      updatedAtMillis: NOW,
    });
    await v2.table('studentLessonProgress').put({
      lessonId: 'l1_equation',
      completed: true,
      lastOpenedAtMillis: NOW,
      completedAtMillis: NOW,
    });
    v2.close();

    const v3 = new HisabBondhuWorkspaceDb(dbName);
    await v3.open();
    expect(v3.verno).toBe(3);

    expect((await v3.transactions.get('biz_keep_1'))?.amountPaisa).toBe(45_000);
    expect((await v3.studentLessonProgress.get('l1_equation'))?.completed).toBe(true);

    // New AI tables are available and empty
    expect(await v3.aiConversations.count()).toBe(0);
    expect(await v3.aiMessages.count()).toBe(0);

    v3.close();
    await Dexie.delete(dbName);
  });

  it('isolates Business vs Student conversations and Guest vs authenticated workspaces', async () => {
    const guestBiz = await createConversation(manager, 'guest', 'business', 'Guest Biz Chat', NOW);
    const guestStu = await createConversation(manager, 'guest', 'student', 'Guest Tutor Chat', NOW + 1);
    const userBiz = await createConversation(manager, 'u:user_123', 'business', 'User Biz Chat', NOW + 2);

    await appendAiMessage(manager, 'guest', {
      conversationId: guestBiz.id,
      mode: 'business',
      role: 'USER',
      content: 'আমার লাভ কত?',
      now: NOW + 10,
    });
    await appendAiMessage(manager, 'guest', {
      conversationId: guestStu.id,
      mode: 'student',
      role: 'USER',
      content: 'ডেবিট ক্রেডিট বোঝান',
      now: NOW + 11,
    });

    // Mode isolation inside same workspace
    expect((await listConversations(manager, 'guest', 'business')).map((c) => c.id)).toEqual([
      guestBiz.id,
    ]);
    expect((await listConversations(manager, 'guest', 'student')).map((c) => c.id)).toEqual([
      guestStu.id,
    ]);
    expect(await getConversationMessages(manager, 'guest', 'student', guestBiz.id)).toEqual([]);

    // Workspace isolation across accounts
    expect((await listConversations(manager, 'u:user_123', 'business')).map((c) => c.id)).toEqual([
      userBiz.id,
    ]);
    expect(await listConversations(manager, 'u:user_456', 'business')).toEqual([]);

    // Cross-mode append rejected
    await expect(
      appendAiMessage(manager, 'guest', {
        conversationId: guestBiz.id,
        mode: 'student',
        role: 'USER',
        content: 'Should fail',
      })
    ).rejects.toThrow();
  });

  it('deletes only the targeted conversation in the matching mode/workspace', async () => {
    const biz = await createConversation(manager, 'guest', 'business', 'Keep me', NOW);
    const stu = await createConversation(manager, 'guest', 'student', 'Delete me', NOW + 1);
    await appendAiMessage(manager, 'guest', {
      conversationId: stu.id,
      mode: 'student',
      role: 'USER',
      content: 'Temp question',
      now: NOW + 2,
    });

    // Wrong mode refuses deletion
    const wrongMode = await deleteConversationSafely(manager, 'guest', 'business', stu.id);
    expect(wrongMode).toBe(false);

    // Matching mode deletes conversation and its messages cleanly
    const deleted = await deleteConversationSafely(manager, 'guest', 'student', stu.id);
    expect(deleted).toBe(true);
    expect(await getConversationMessages(manager, 'guest', 'student', stu.id)).toEqual([]);
    expect((await listConversations(manager, 'guest', 'business')).map((c) => c.id)).toEqual([biz.id]);
  });

  it('enforces Guest Write Lock during migration', async () => {
    await manager.meta.migrationJournal.put({
      migrationId: 'mig_ai_test',
      targetUid: 'uid_target',
      targetEmail: 'target@example.com',
      state: 'COPYING_RECORDS',
      guestWriteLocked: true,
      backupId: 'bak_ai',
      expectedCounts: {
        profile: false,
        transactions: 0,
        parties: 0,
        partyTransactions: 0,
        products: 0,
        purchases: 0,
        sales: 0,
        stockMovements: 0,
        tombstones: 0,
        total: 0,
      },
      copiedCounts: {
        profile: false,
        transactions: 0,
        parties: 0,
        partyTransactions: 0,
        products: 0,
        purchases: 0,
        sales: 0,
        stockMovements: 0,
        tombstones: 0,
        total: 0,
      },
      copiedSyncIds: [],
      integrityVerified: false,
      cloudSyncVerified: false,
      guestClearConfirmed: false,
      lastError: null,
      startedAtMillis: NOW,
      updatedAtMillis: NOW,
    });

    await expect(
      createConversation(manager, 'guest', 'business', 'Blocked', NOW)
    ).rejects.toBeInstanceOf(GuestMigrationLockError);

    await manager.meta.migrationJournal.update('mig_ai_test', {
      state: 'COMPLETED',
      guestWriteLocked: false,
      updatedAtMillis: NOW + 1000,
    });

    const allowed = await createConversation(manager, 'guest', 'business', 'Allowed', NOW + 1000);
    expect(allowed.title).toBe('Allowed');
  });

  it('trims API history to the last 12 non-empty messages', () => {
    const messages = Array.from({ length: 16 }, (_, idx) => ({
      id: idx + 1,
      conversationId: 'c1',
      ownerScope: 'guest',
      mode: 'student' as const,
      role: idx % 2 === 0 ? ('USER' as const) : ('MODEL' as const),
      content: `msg_${idx + 1}`,
      createdAtMillis: NOW + idx,
    }));

    const trimmed = buildTrimmedApiHistory(messages);
    expect(trimmed).toHaveLength(12);
    expect(trimmed[0]).toEqual({ role: 'user', content: 'msg_5' });
    expect(trimmed[11]).toEqual({ role: 'model', content: 'msg_16' });
  });
});
