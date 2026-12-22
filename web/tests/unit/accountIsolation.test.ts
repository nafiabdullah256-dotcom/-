import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { HisabBondhuMetaDb } from '../../src/sync/dbSchema';
import { WorkspaceManager } from '../../src/sync/workspaceManager';
import { SyncEngine } from '../../src/sync/syncEngine';
import { AccountMismatchError } from '../../src/sync/errors';

let metaDb: HisabBondhuMetaDb;
let manager: WorkspaceManager;

function uniqueMetaName(): string {
  return `hisab_meta_iso_${Math.random().toString(36).slice(2, 10)}`;
}

describe('Account isolation & cross-account leakage prevention', () => {
  beforeEach(() => {
    metaDb = new HisabBondhuMetaDb(uniqueMetaName());
    manager = new WorkspaceManager(metaDb);
  });

  afterEach(async () => {
    manager.closeAll();
    await metaDb.delete();
  });

  it('keeps Account A offline edits intact across logout and invisible to Account B', async () => {
    const uidA = `alice_${Math.random().toString(36).slice(2, 8)}`;
    const uidB = `bob_${Math.random().toString(36).slice(2, 8)}`;

    const dbA = manager.openUserWorkspace(uidA);
    await dbA.transactions.put({
      syncId: 'tx_alice_offline_1',
      type: 'INCOME',
      amountPaisa: 75000,
      categoryKey: 'sales',
      dateEpochMillis: 1_700_000_000_000,
      description: 'আব্দুল্লাহর গোপন বিক্রয়',
      partyName: 'রহিম',
      paymentMethod: 'CASH',
      referenceCode: 'INC-1',
      createdAtMillis: 1_700_000_000_000,
      updatedAtMillis: 1_700_000_000_000,
    });
    await manager.setLastBoundOwner(uidA, 'alice@example.com');

    // Logout closes A cleanly without deleting A's unsynced local work
    manager.openGuestWorkspace();
    expect(manager.getActiveUid()).toBeNull();
    expect(await manager.getActiveWorkspace().transactions.count()).toBe(0);

    // Account B signs in -> isolated DB with zero bleed from A
    const dbB = manager.openUserWorkspace(uidB);
    expect(await dbB.transactions.count()).toBe(0);
    await dbB.transactions.put({
      syncId: 'tx_bob_1',
      type: 'EXPENSE',
      amountPaisa: 12000,
      categoryKey: 'rent',
      dateEpochMillis: 1_700_000_001_000,
      description: 'দোকান ভাড়া',
      partyName: '',
      paymentMethod: 'BKASH',
      referenceCode: 'EXP-1',
      createdAtMillis: 1_700_000_001_000,
      updatedAtMillis: 1_700_000_001_000,
    });

    // Account A returns -> all unsynced edits still intact and zero bleed from B
    const dbAReturn = manager.openUserWorkspace(uidA);
    const rowsA = await dbAReturn.transactions.toArray();
    expect(rowsA).toHaveLength(1);
    expect(rowsA[0].syncId).toBe('tx_alice_offline_1');

    // Clean up test DBs
    await dbAReturn.delete();
    const cleanB = manager.openUserWorkspace(uidB);
    await cleanB.delete();
  });

  it('blocks SyncEngine when auth UID mismatches expected workspace UID', async () => {
    const engine = new SyncEngine({
      remoteStore: {
        getProfile: async () => null,
        setProfile: async () => {},
        updateProfile: async () => {},
        listCollection: async () => [],
        setDocument: async () => {},
        updateDocument: async () => {},
      },
      workspaceManager: manager,
      getCurrentAuthUid: () => 'bob_uid',
    });

    await expect(engine.syncAll('alice_uid')).rejects.toThrow(AccountMismatchError);
  });
});
