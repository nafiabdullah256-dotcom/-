import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { HisabBondhuMetaDb } from '../../src/sync/dbSchema';
import { GuestMigrationLockError } from '../../src/sync/errors';
import {
  confirmClearGuestDatabase,
  findPendingMigrationJournal,
  getMigrationBackup,
  keepGuestSeparateAndUnlock,
  runGuestMigration,
} from '../../src/sync/guestMigration';
import { WorkspaceManager } from '../../src/sync/workspaceManager';

let metaDb: HisabBondhuMetaDb;
let manager: WorkspaceManager;
let targetUid: string;

async function seedGuestSample() {
  const guestDb = manager.getGuestDb();
  await guestDb.transactions.clear();
  await guestDb.parties.clear();
  await guestDb.partyTransactions.clear();
  await guestDb.products.clear();
  await guestDb.purchases.clear();
  await guestDb.sales.clear();
  await guestDb.stockMovements.clear();
  await guestDb.syncTombstones.clear();
  await guestDb.profile.clear();

  const ts = 1_700_000_000_000;
  await guestDb.profile.put({
    key: 'main',
    personalName: 'করিম',
    businessType: 'মুদি দোকান',
    businessName: 'করিম স্টোর',
    businessAddress: 'ঢাকা',
    defaultAvatar: 'MALE',
    updatedAtMillis: ts,
    localAvatarDataUrl: 'data:image/png;base64,LOCAL',
  });
  await guestDb.transactions.put({
    syncId: 'tx_g1',
    type: 'INCOME',
    amountPaisa: 50000,
    categoryKey: 'sales',
    dateEpochMillis: ts,
    description: 'নগদ বিক্রি',
    partyName: 'রহিম',
    paymentMethod: 'CASH',
    referenceCode: 'INC-1',
    createdAtMillis: ts,
    updatedAtMillis: ts,
  });
  await guestDb.parties.put({
    syncId: 'pty_g1',
    type: 'CUSTOMER',
    name: 'রহিম স্টোর',
    phone: '01711112222',
    openingBalancePaisa: 10000,
    createdAtMillis: ts,
    updatedAtMillis: ts,
  });
  await guestDb.partyTransactions.put({
    syncId: 'ptx_g1',
    partySyncId: 'pty_g1',
    entryType: 'PAYMENT_RECEIVED',
    amountPaisa: 5000,
    dateEpochMillis: ts,
    note: 'নগদ',
    cashTransactionSyncId: 'tx_g1',
    createdAtMillis: ts,
    updatedAtMillis: ts,
  });
}

describe('Crash-safe guest migration journal & write lock', () => {
  beforeEach(async () => {
    targetUid = `miguser_${Math.random().toString(36).slice(2, 8)}`;
    metaDb = new HisabBondhuMetaDb(`hisab_meta_mig_${Math.random().toString(36).slice(2, 8)}`);
    manager = new WorkspaceManager(metaDb);
    await seedGuestSample();
  });

  afterEach(async () => {
    const guestDb = manager.getGuestDb();
    await guestDb.delete();
    const targetDb = manager.openUserWorkspace(targetUid);
    await targetDb.delete();
    manager.closeAll();
    await metaDb.delete();
  });

  it('locks guest writes during migration, survives simulated crash mid-copy, and resumes idempotently', async () => {
    let crashOnce = true;
    const failedJournal = await runGuestMigration(manager, {
      targetUid,
      targetEmail: 'karim@example.com',
      syncCloud: async () => {},
      crashInjector: {
        beforeStep: (step, ctx) => {
          if (crashOnce && step === 'COPYING_RECORDS' && ctx?.entity === 'parties') {
            crashOnce = false;
            throw new Error('Simulated tab crash mid-copy');
          }
        },
      },
    });

    expect(failedJournal.state).toBe('FAILED_RECOVERABLE');
    expect(failedJournal.guestWriteLocked).toBe(true);

    // Concurrent guest write MUST be blocked by persisted write lock!
    await expect(
      manager.mutateGuestWorkspace(async (guestDb) => {
        await guestDb.transactions.put({
          syncId: 'tx_lost_if_allowed',
          type: 'EXPENSE',
          amountPaisa: 1000,
          categoryKey: 'other',
          dateEpochMillis: 1_700_000_005_000,
          description: 'should be blocked',
          partyName: '',
          paymentMethod: 'CASH',
          referenceCode: 'EXP-X',
          createdAtMillis: 1_700_000_005_000,
          updatedAtMillis: 1_700_000_005_000,
        });
      })
    ).rejects.toThrow(GuestMigrationLockError);

    // Guest data must still be 100% intact
    const guestCountsAfterCrash = await manager.countWorkspaceRecords(manager.getGuestDb());
    expect(guestCountsAfterCrash.total).toBe(4);

    // Resume from persisted journal
    const pending = await findPendingMigrationJournal(manager, targetUid);
    expect(pending?.migrationId).toBe(failedJournal.migrationId);

    const readyJournal = await runGuestMigration(manager, {
      targetUid,
      targetEmail: 'karim@example.com',
      syncCloud: async () => {},
    });
    expect(readyJournal.state).toBe('READY_TO_CLEAR_GUEST');
    expect(readyJournal.guestWriteLocked).toBe(true);

    // Backup exists and matches checksum
    const backup = await getMigrationBackup(manager, targetUid, readyJournal.migrationId);
    expect(backup?.checksumSha256).toBe(readyJournal.checksumSha256);

    // Guest data is STILL NOT auto-cleared!
    expect((await manager.countWorkspaceRecords(manager.getGuestDb())).total).toBe(4);

    // Reject clearing without explicit confirmation
    await expect(
      confirmClearGuestDatabase(manager, readyJournal.migrationId, false)
    ).rejects.toThrow();

    // Explicit confirmation clears guest and unlocks
    const done = await confirmClearGuestDatabase(manager, readyJournal.migrationId, true);
    expect(done.state).toBe('COMPLETED');
    expect(done.guestWriteLocked).toBe(false);
    expect((await manager.countWorkspaceRecords(manager.getGuestDb())).total).toBe(0);

    // Target workspace has every single migrated record + local avatar preserved
    const targetDb = manager.openUserWorkspace(targetUid);
    expect((await manager.countWorkspaceRecords(targetDb)).total).toBe(4);
    expect((await targetDb.profile.get('main'))?.localAvatarDataUrl).toBe(
      'data:image/png;base64,LOCAL'
    );
  });

  it('recovers from failed cloud synchronization without losing migrated local records', async () => {
    const failedCloud = await runGuestMigration(manager, {
      targetUid,
      targetEmail: 'karim@example.com',
      syncCloud: async () => {
        throw new Error('network offline');
      },
    });
    expect(failedCloud.state).toBe('FAILED_RECOVERABLE');
    expect(failedCloud.failedState).toBe('AWAITING_CLOUD_SYNC');
    expect(failedCloud.verifiedAtMillis).not.toBeNull();

    // Local records already exist safely inside target DB
    const targetDb = manager.openUserWorkspace(targetUid);
    expect((await manager.countWorkspaceRecords(targetDb)).total).toBe(4);

    // Retry succeeds after reconnect
    const recovered = await runGuestMigration(manager, {
      targetUid,
      targetEmail: 'karim@example.com',
      syncCloud: async () => {},
    });
    expect(recovered.state).toBe('READY_TO_CLEAR_GUEST');
  });

  it('detects broken foreign keys during integrity verification and keeps guest unlocked on cancel', async () => {
    const guestDb = manager.getGuestDb();
    await guestDb.partyTransactions.put({
      syncId: 'ptx_orphan',
      partySyncId: 'pty_missing',
      entryType: 'CREDIT_SALE',
      amountPaisa: 2000,
      dateEpochMillis: 1_700_000_000_000,
      note: 'orphan',
      createdAtMillis: 1_700_000_000_000,
      updatedAtMillis: 1_700_000_000_000,
    });

    const result = await runGuestMigration(manager, {
      targetUid,
      targetEmail: 'karim@example.com',
      syncCloud: async () => {},
    });
    expect(result.state).toBe('FAILED_RECOVERABLE');
    expect(result.failedState).toBe('VERIFYING_INTEGRITY');
    expect(result.orphanKeys.length).toBeGreaterThan(0);

    // Cancel keeps guest data completely intact and unlocks guest writes
    const unlocked = await keepGuestSeparateAndUnlock(manager, result.migrationId);
    expect(unlocked.state).toBe('IDLE');
    expect(unlocked.guestWriteLocked).toBe(false);
    expect((await manager.countWorkspaceRecords(manager.getGuestDb())).total).toBe(5);
  });

  it('preserves newer cloud/target records during idempotent copy', async () => {
    const targetDb = manager.openUserWorkspace(targetUid);
    await targetDb.transactions.put({
      syncId: 'tx_g1',
      type: 'INCOME',
      amountPaisa: 99000,
      categoryKey: 'sales',
      dateEpochMillis: 1_700_000_000_000,
      description: 'নতুন ক্লাউড ভার্সন',
      partyName: 'রহিম',
      paymentMethod: 'BKASH',
      referenceCode: 'INC-1',
      createdAtMillis: 1_700_000_000_000,
      updatedAtMillis: 1_700_000_999_000,
    });

    const ready = await runGuestMigration(manager, {
      targetUid,
      targetEmail: 'karim@example.com',
      syncCloud: async () => {},
    });
    expect(ready.state).toBe('READY_TO_CLEAR_GUEST');
    const kept = await targetDb.transactions.get('tx_g1');
    expect(kept?.amountPaisa).toBe(99000);
    expect(kept?.description).toBe('নতুন ক্লাউড ভার্সন');
  });
});
