import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
  clearPracticeEntries,
  decodePracticeLines,
  deletePracticeEntry,
  encodePracticeLines,
  loadSamplePracticeCycle,
  markLessonOpened,
  readStudentWorkspaceSnapshot,
  savePracticeEntry,
  saveQuizAttempt,
  setLessonCompleted,
} from '../../../src/data/studentRepository';
import { HisabBondhuMetaDb, HisabBondhuWorkspaceDb } from '../../../src/sync/dbSchema';
import { GuestMigrationLockError } from '../../../src/sync/errors';
import { WorkspaceManager } from '../../../src/sync/workspaceManager';
import Dexie from 'dexie';

const NOW = 1_750_000_000_000;

describe('StudentRepository — Dexie v2 persistence, migration, isolation & Guest lock', () => {
  let metaDb: HisabBondhuMetaDb;
  let manager: WorkspaceManager;

  beforeEach(async () => {
    metaDb = new HisabBondhuMetaDb(`hisab_meta_stu_test_${Date.now()}_${Math.random()}`);
    manager = new WorkspaceManager(metaDb);
    const guestDb = manager.openGuestWorkspace();
    await guestDb.open();
    await Promise.all([
      guestDb.transactions.clear(),
      guestDb.studentLessonProgress.clear(),
      guestDb.studentQuizAttempts.clear(),
      guestDb.studentPracticeEntries.clear(),
    ]);
  });

  afterEach(async () => {
    manager.closeAll();
    await metaDb.delete();
  });

  it('upgrades a v1 database to v2 additively without altering existing Business Mode rows', async () => {
    const legacyDbName = `hisab_v1_upgrade_test_${Date.now()}_${Math.random()}`;
    const v1 = new Dexie(legacyDbName);
    v1.version(1).stores({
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
    });

    await v1.open();
    await v1.table('transactions').put({
      syncId: 'tx_legacy_1',
      type: 'INCOME',
      amountPaisa: 125_000,
      categoryKey: 'sales',
      dateEpochMillis: NOW,
      description: 'Legacy business sale',
      partyName: 'Karim',
      paymentMethod: 'CASH',
      updatedAtMillis: NOW,
    });
    v1.close();

    // Reopen using the real HisabBondhuWorkspaceDb (now v3: additive over v1 and v2)
    const v2 = new HisabBondhuWorkspaceDb(legacyDbName);
    await v2.open();
    expect(v2.verno).toBeGreaterThanOrEqual(2);

    const preserved = await v2.transactions.get('tx_legacy_1');
    expect(preserved?.amountPaisa).toBe(125_000);
    expect(preserved?.description).toBe('Legacy business sale');

    // New Student tables exist and are writable
    await v2.studentLessonProgress.put({
      lessonId: 'l1_equation',
      completed: true,
      lastOpenedAtMillis: NOW,
      completedAtMillis: NOW,
    });
    expect((await v2.studentLessonProgress.get('l1_equation'))?.completed).toBe(true);

    v2.close();
    await Dexie.delete(legacyDbName);
  });

  it('tracks lesson progress, quiz history ordering, and practice voucher CRUD', async () => {
    await markLessonOpened(manager, 'guest', 'l1_intro', NOW);
    await setLessonCompleted(manager, 'guest', 'l1_equation', true, NOW + 100);
    await markLessonOpened(manager, 'guest', 'l2_journal', NOW + 200);

    await saveQuizAttempt(manager, 'guest', {
      levelName: 'LEVEL_1_FUNDAMENTALS',
      topicId: 'ALL',
      difficulty: 'ALL',
      totalQuestions: 10,
      correctCount: 7,
      now: NOW + 10,
    });
    await saveQuizAttempt(manager, 'guest', {
      levelName: 'LEVEL_2_CYCLE',
      topicId: 'ALL',
      difficulty: 'BEGINNER',
      totalQuestions: 5,
      correctCount: 5,
      now: NOW + 50,
    });

    const entryId = await savePracticeEntry(manager, 'guest', {
      dateLabel: '01 Feb',
      narration: 'Cash capital',
      entryTag: 'CAPITAL',
      lines: [
        { accountCode: '1010', debitPaisa: 50_000, creditPaisa: 0 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 50_000 },
      ],
      createdAtMillis: NOW,
    });

    const snap = await readStudentWorkspaceSnapshot(manager, 'guest');
    expect(snap.progress.completedLessonIds.has('l1_equation')).toBe(true);
    expect(snap.progress.lastOpenedLessonId).toBe('l2_journal');
    expect(snap.progress.quizAttempts).toHaveLength(2);
    expect(snap.progress.quizAttempts[0].scorePercent).toBe(100);
    expect(snap.progress.quizAttempts[1].scorePercent).toBe(70);
    expect(snap.practiceEntries).toHaveLength(1);
    expect(snap.practiceEntries[0].lines).toHaveLength(2);

    await deletePracticeEntry(manager, 'guest', entryId);
    expect((await readStudentWorkspaceSnapshot(manager, 'guest')).practiceEntries).toHaveLength(0);

    await loadSamplePracticeCycle(manager, 'guest', NOW);
    expect((await readStudentWorkspaceSnapshot(manager, 'guest')).practiceEntries).toHaveLength(8);

    await clearPracticeEntries(manager, 'guest');
    expect((await readStudentWorkspaceSnapshot(manager, 'guest')).practiceEntries).toHaveLength(0);
  });

  it('strictly isolates Guest and per-user Student Mode data', async () => {
    const userKey = `u:test_user_${Date.now()}`;
    await setLessonCompleted(manager, 'guest', 'l1_intro', true, NOW);
    await setLessonCompleted(manager, userKey, 'l6_consolidation', true, NOW);
    await saveQuizAttempt(manager, userKey, {
      levelName: 'LEVEL_6_ADVANCED',
      topicId: 'ALL',
      difficulty: 'ADVANCED',
      totalQuestions: 6,
      correctCount: 5,
      now: NOW,
    });

    const guestSnap = await readStudentWorkspaceSnapshot(manager, 'guest');
    const userSnap = await readStudentWorkspaceSnapshot(manager, userKey);

    expect(guestSnap.progress.completedLessonIds.has('l1_intro')).toBe(true);
    expect(guestSnap.progress.completedLessonIds.has('l6_consolidation')).toBe(false);
    expect(guestSnap.progress.quizAttempts).toHaveLength(0);

    expect(userSnap.progress.completedLessonIds.has('l6_consolidation')).toBe(true);
    expect(userSnap.progress.completedLessonIds.has('l1_intro')).toBe(false);
    expect(userSnap.progress.quizAttempts).toHaveLength(1);
  });

  it('enforces GuestMigrationLockError on Guest Student writes while permitting unlock', async () => {
    await manager.meta.migrationJournal.put({
      migrationId: 'mig_stu_lock',
      targetUid: 'uid_stu',
      targetEmail: 'stu@example.com',
      state: 'COPYING_RECORDS',
      guestWriteLocked: true,
      backupId: 'bak_stu',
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

    await expect(markLessonOpened(manager, 'guest', 'l1_intro', NOW)).rejects.toBeInstanceOf(
      GuestMigrationLockError
    );
    await expect(
      setLessonCompleted(manager, 'guest', 'l1_intro', true, NOW)
    ).rejects.toBeInstanceOf(GuestMigrationLockError);
    await expect(loadSamplePracticeCycle(manager, 'guest', NOW)).rejects.toBeInstanceOf(
      GuestMigrationLockError
    );
    await expect(
      saveQuizAttempt(manager, 'guest', {
        levelName: 'ALL',
        topicId: 'ALL',
        difficulty: 'ALL',
        totalQuestions: 10,
        correctCount: 8,
        now: NOW,
      })
    ).rejects.toBeInstanceOf(GuestMigrationLockError);

    // Unlock allows writes again
    await manager.meta.migrationJournal.update('mig_stu_lock', {
      state: 'COMPLETED',
      guestWriteLocked: false,
      updatedAtMillis: NOW + 1000,
    });
    await setLessonCompleted(manager, 'guest', 'l1_intro', true, NOW + 1000);
    const snap = await readStudentWorkspaceSnapshot(manager, 'guest');
    expect(snap.progress.completedLessonIds.has('l1_intro')).toBe(true);
  });

  it('safely round-trips practice journal lines and rejects malformed JSON or float values', () => {
    const encoded = encodePracticeLines([
      { accountCode: '1010', debitPaisa: 123_45, creditPaisa: 0 },
      { accountCode: '3010', debitPaisa: 0, creditPaisa: 123_45 },
    ]);
    expect(decodePracticeLines(encoded)).toEqual([
      { accountCode: '1010', debitPaisa: 123_45, creditPaisa: 0 },
      { accountCode: '3010', debitPaisa: 0, creditPaisa: 123_45 },
    ]);
    expect(decodePracticeLines('not-json')).toEqual([]);
    expect(decodePracticeLines('[{"code":"1010","dr":12.5,"cr":0}]')).toEqual([
      { accountCode: '1010', debitPaisa: 0, creditPaisa: 0 },
    ]);
  });
});
