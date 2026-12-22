import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { HisabBondhuMetaDb } from '../../src/sync/dbSchema';
import type { RemoteDocEntry, RemoteSyncStore } from '../../src/sync/remoteStore';
import { SyncEngine } from '../../src/sync/syncEngine';
import { WorkspaceManager } from '../../src/sync/workspaceManager';

class InMemoryRemoteStore implements RemoteSyncStore {
  profiles = new Map<string, Record<string, unknown>>();
  collections = new Map<string, Map<string, Record<string, unknown>>>();
  writeCount = 0;

  private col(uid: string, name: string) {
    const key = `${uid}/${name}`;
    let map = this.collections.get(key);
    if (!map) {
      map = new Map();
      this.collections.set(key, map);
    }
    return map;
  }

  async getProfile(uid: string) {
    return this.profiles.get(uid) ?? null;
  }
  async setProfile(uid: string, payload: Record<string, unknown>) {
    this.writeCount += 1;
    this.profiles.set(uid, { ...payload });
  }
  async updateProfile(uid: string, payload: Record<string, unknown>) {
    this.writeCount += 1;
    this.profiles.set(uid, { ...(this.profiles.get(uid) ?? {}), ...payload });
  }
  async listCollection(uid: string, name: string): Promise<RemoteDocEntry[]> {
    return Array.from(this.col(uid, name).entries()).map(([id, data]) => ({ id, data }));
  }
  async setDocument(uid: string, name: string, id: string, payload: Record<string, unknown>) {
    this.writeCount += 1;
    this.col(uid, name).set(id, { ...payload });
  }
  async updateDocument(uid: string, name: string, id: string, payload: Record<string, unknown>) {
    this.writeCount += 1;
    const prev = this.col(uid, name).get(id) ?? {};
    const next = { ...prev };
    for (const [k, v] of Object.entries(payload)) {
      if (v && typeof v === 'object' && '__sentinel' in v && v.__sentinel === 'deleteField') {
        delete next[k];
      } else {
        next[k] = v;
      }
    }
    this.col(uid, name).set(id, next);
  }
}

const TEST_SENTINELS = {
  serverTimestamp: () => ({ __sentinel: 'serverTimestamp' }),
  deleteField: () => ({ __sentinel: 'deleteField' }),
};

describe('SyncEngine two-way sync, tombstones, cascade deletes & single-flight mutex', () => {
  let metaDb: HisabBondhuMetaDb;
  let manager: WorkspaceManager;
  let remote: InMemoryRemoteStore;
  let uid: string;
  let engine: SyncEngine;

  beforeEach(() => {
    uid = `syncu_${Math.random().toString(36).slice(2, 8)}`;
    metaDb = new HisabBondhuMetaDb(`hisab_meta_sync_${Math.random().toString(36).slice(2, 8)}`);
    manager = new WorkspaceManager(metaDb);
    remote = new InMemoryRemoteStore();
    engine = new SyncEngine({
      remoteStore: remote,
      workspaceManager: manager,
      getCurrentAuthUid: () => uid,
      getCurrentAuthEmail: () => 'sync@example.com',
      sentinels: TEST_SENTINELS,
    });
  });

  afterEach(async () => {
    const db = manager.openUserWorkspace(uid);
    await db.delete();
    manager.closeAll();
    await metaDb.delete();
  });

  it('syncs cascade-deleted party/children with Android placeholder parity and supports restore', async () => {
    const db = manager.openUserWorkspace(uid);
    const ts = 1_700_000_000_000;
    await db.parties.put({
      syncId: 'pty_1',
      type: 'CUSTOMER',
      name: 'করিম',
      phone: '01700000000',
      openingBalancePaisa: 0,
      createdAtMillis: ts,
      updatedAtMillis: ts,
    });
    await db.partyTransactions.put({
      syncId: 'ptx_1',
      partySyncId: 'pty_1',
      entryType: 'CREDIT_SALE',
      amountPaisa: 5000,
      dateEpochMillis: ts,
      note: 'বাকি',
      createdAtMillis: ts,
      updatedAtMillis: ts,
    });

    // Cascade delete locally BEFORE ever pushing to cloud
    const tombCount = await manager.softDeletePartyWithCascade(db, 'pty_1');
    expect(tombCount).toBe(2);

    await engine.syncAll(uid);

    // Party gets soft-deleted placeholder doc when remote==null (matches Android)
    const partyRemote = remote.collections.get(`${uid}/parties`)?.get('pty_1');
    expect(partyRemote?.deleted).toBe(true);
    // Child party_transaction does NOT fabricate placeholder doc when remote==null (matches Android)
    expect(remote.collections.get(`${uid}/party_transactions`)?.has('ptx_1') ?? false).toBe(false);

    // Restore party locally overrides soft-delete on next sync
    const restoreRes = await manager.restoreFromTombstone(db, 'pty_1');
    expect(restoreRes.restored).toBe(true);
    await engine.syncAll(uid);
    expect(remote.collections.get(`${uid}/parties`)?.get('pty_1')?.deleted).toBe(false);
  });

  it('skips malformed remote docs cleanly without coercing to zero', async () => {
    const ts = 1_700_000_000_000;
    await remote.setDocument(uid, 'transactions', 'tx_bad_float', {
      userId: uid,
      type: 'INCOME',
      amountPaisa: 123.45,
      categoryKey: 'sales',
      dateEpochMillis: ts,
      description: 'corrupt',
      partyName: '',
      paymentMethod: 'CASH',
      referenceCode: '',
      deleted: false,
      createdAtMillis: ts,
      updatedAtMillis: ts,
    });

    const summary = await engine.syncAll(uid);
    expect(summary.skippedInvalidCount).toBe(1);
    expect(summary.pulledCount).toBe(0);
  });

  it('serializes concurrent syncAll calls via single-flight guard', async () => {
    const db = manager.openUserWorkspace(uid);
    const ts = 1_700_000_000_000;
    await db.transactions.put({
      syncId: 'tx_single',
      type: 'INCOME',
      amountPaisa: 1000,
      categoryKey: 'sales',
      dateEpochMillis: ts,
      description: 'single flight',
      partyName: '',
      paymentMethod: 'CASH',
      referenceCode: 'INC-1',
      createdAtMillis: ts,
      updatedAtMillis: ts,
    });

    const [s1, s2] = await Promise.all([engine.syncAll(uid), engine.syncAll(uid)]);
    expect(s1).toBe(s2);
    expect(remote.writeCount).toBe(1);
  });
});
