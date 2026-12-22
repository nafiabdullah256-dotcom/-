import { decideProfileSyncAction, decideSyncAction } from './conflictResolver';
import { AccountMismatchError, classifySyncError } from './errors';
import {
  FIRESTORE_SENTINELS,
  deserializeParty,
  deserializePartyTransaction,
  deserializeProduct,
  deserializeProfile,
  deserializePurchase,
  deserializeSale,
  deserializeStockMovement,
  deserializeTransaction,
  hasProfileData,
  serializeDeletedPartyPlaceholder,
  serializeDeletedProductPlaceholder,
  serializeDeletedTransactionPlaceholder,
  serializePartyCreate,
  serializePartyTransactionCreate,
  serializePartyTransactionUpdate,
  serializePartyUpdate,
  serializeProductCreate,
  serializeProductUpdate,
  serializeProfileCreate,
  serializeProfileUpdate,
  serializePurchaseCreate,
  serializePurchaseUpdate,
  serializeSaleCreate,
  serializeSaleUpdate,
  serializeSoftDeleteUpdate,
  serializeStockMovementCreate,
  serializeStockMovementUpdate,
  serializeTransactionCreate,
  serializeTransactionUpdate,
  type RemoteDocResult,
  type SentinelFactory,
} from './serializers';
import type { RemoteSyncStore } from './remoteStore';
import { WorkspaceManager, withExclusiveLock } from './workspaceManager';
import { assertValidFirestoreId } from './validation';
import {
  SYNC_COLLECTION_MAP,
  type LocalUserProfile,
  type SyncEntityType,
  type SyncSummary,
  type SyncTombstoneRecord,
} from '../types/sync';

const SYNC_LOCK_NAME = 'hisab-bondhu-sync';

export interface SyncEngineOptions {
  remoteStore: RemoteSyncStore;
  workspaceManager: WorkspaceManager;
  getCurrentAuthUid: () => string | null;
  getCurrentAuthEmail?: () => string;
  sentinels?: SentinelFactory;
}

interface CollectionCounters {
  pushed: number;
  pulled: number;
  deleted: number;
  skippedInvalid: number;
  skippedOrphan: number;
}

function emptyCounters(): CollectionCounters {
  return { pushed: 0, pulled: 0, deleted: 0, skippedInvalid: 0, skippedOrphan: 0 };
}

function isValidIdSafe(id: string): boolean {
  try {
    assertValidFirestoreId(id, 'syncId');
    return true;
  } catch {
    return false;
  }
}

export class SyncEngine {
  private readonly remote: RemoteSyncStore;
  private readonly workspaces: WorkspaceManager;
  private readonly getCurrentAuthUid: () => string | null;
  private readonly getCurrentAuthEmail: () => string;
  private readonly sentinels: SentinelFactory;
  private inFlightPromise: Promise<SyncSummary> | null = null;

  constructor(options: SyncEngineOptions) {
    this.remote = options.remoteStore;
    this.workspaces = options.workspaceManager;
    this.getCurrentAuthUid = options.getCurrentAuthUid;
    this.getCurrentAuthEmail = options.getCurrentAuthEmail ?? (() => '');
    this.sentinels = options.sentinels ?? FIRESTORE_SENTINELS;
  }

  private assertAuthorizedUid(expectedUid: string): string {
    const authUid = this.getCurrentAuthUid();
    if (!authUid) {
      throw new Error('User must be signed in with Google before syncing.');
    }
    if (authUid !== expectedUid) {
      throw new AccountMismatchError(null);
    }
    return authUid;
  }

  /**
   * Single-flight two-way sync across all 8 collections in dependency order.
   * Uses BOTH an in-tab promise guard AND the Web Locks API across tabs.
   */
  async syncAll(expectedUid: string, signal?: AbortSignal): Promise<SyncSummary> {
    if (this.inFlightPromise) {
      return this.inFlightPromise;
    }

    const runner = withExclusiveLock(SYNC_LOCK_NAME, () =>
      this.performSync(expectedUid, signal)
    ).finally(() => {
      this.inFlightPromise = null;
    });

    this.inFlightPromise = runner;
    return runner;
  }

  private throwIfAborted(signal?: AbortSignal): void {
    if (signal?.aborted) {
      throw new DOMException('Sync aborted.', 'AbortError');
    }
  }

  private async performSync(expectedUid: string, signal?: AbortSignal): Promise<SyncSummary> {
    const uid = this.assertAuthorizedUid(expectedUid);
    const db = this.workspaces.openUserWorkspace(uid);
    const email = this.getCurrentAuthEmail();

    const totals: CollectionCounters = emptyCounters();
    const accumulate = (c: CollectionCounters) => {
      totals.pushed += c.pushed;
      totals.pulled += c.pulled;
      totals.deleted += c.deleted;
      totals.skippedInvalid += c.skippedInvalid;
      totals.skippedOrphan += c.skippedOrphan;
    };

    const allTombstones = await db.syncTombstones.toArray();
    const tombstoneMap = new Map<string, SyncTombstoneRecord>(
      allTombstones.map((t) => [t.syncId, t])
    );

    // 1. Profile
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(await this.syncProfile(uid, db));

    // 2. Business Transactions
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(await this.syncTransactions(uid, db, tombstoneMap));

    // 3. Parties
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(await this.syncParties(uid, db, tombstoneMap));

    // Refresh parent key sets after step 2 & 3
    const [txKeys, partyKeys] = await Promise.all([
      db.transactions.toCollection().primaryKeys(),
      db.parties.toCollection().primaryKeys(),
    ]);
    const txSet = new Set(txKeys);
    const partySet = new Set(partyKeys);

    // 4. Party Transactions
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(await this.syncPartyTransactions(uid, db, tombstoneMap, partySet, txSet));

    const ptxKeys = await db.partyTransactions.toCollection().primaryKeys();
    const ptxSet = new Set(ptxKeys);

    // 5. Products
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(await this.syncProducts(uid, db, tombstoneMap));

    const productKeys = await db.products.toCollection().primaryKeys();
    const productSet = new Set(productKeys);

    // 6. Inventory Purchases
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(
      await this.syncPurchases(uid, db, tombstoneMap, productSet, partySet, txSet, ptxSet)
    );

    // 7. Inventory Sales
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(
      await this.syncSales(uid, db, tombstoneMap, productSet, partySet, txSet, ptxSet)
    );

    // 8. Stock Movements
    this.throwIfAborted(signal);
    this.assertAuthorizedUid(uid);
    accumulate(await this.syncStockMovements(uid, db, tombstoneMap, productSet));

    const syncedAtMillis = Date.now();
    await this.workspaces.setLastBoundOwner(uid, email);
    await this.workspaces.setLastSyncedAtMillis(uid, syncedAtMillis);

    return {
      pushedCount: totals.pushed,
      pulledCount: totals.pulled,
      deletedCount: totals.deleted,
      skippedInvalidCount: totals.skippedInvalid,
      skippedOrphanCount: totals.skippedOrphan,
      syncedAtMillis,
    };
  }

  private async syncProfile(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const rawRemote = await this.remote.getProfile(uid);
    const local = await db.profile.get('main');
    const localHasData = hasProfileData(local);
    const localUpdated = localHasData && local ? local.updatedAtMillis : null;

    let remoteProfile: LocalUserProfile | null = null;
    if (rawRemote !== null) {
      try {
        remoteProfile = deserializeProfile(rawRemote, local?.localAvatarDataUrl ?? null);
      } catch {
        c.skippedInvalid += 1;
        return c;
      }
    }

    const decision = decideProfileSyncAction(
      localUpdated,
      remoteProfile ? remoteProfile.updatedAtMillis : null
    );

    if (decision === 'PUSH_CREATE' && local) {
      this.assertAuthorizedUid(uid);
      await this.remote.setProfile(uid, serializeProfileCreate(uid, local, this.sentinels));
      c.pushed += 1;
    } else if (decision === 'PUSH_UPDATE' && local) {
      this.assertAuthorizedUid(uid);
      await this.remote.updateProfile(uid, serializeProfileUpdate(local, this.sentinels));
      c.pushed += 1;
    } else if (decision === 'PULL' && remoteProfile) {
      await db.profile.put(remoteProfile);
      c.pulled += 1;
    }

    return c;
  }

  private async loadRemoteMap<T>(
    uid: string,
    entityType: SyncEntityType,
    deserialize: (syncId: string, raw: unknown) => RemoteDocResult<T>
  ): Promise<{
    parsed: Map<string, RemoteDocResult<T>>;
    rawMap: Map<string, Record<string, unknown>>;
    skippedInvalid: number;
  }> {
    const entries = await this.remote.listCollection(uid, SYNC_COLLECTION_MAP[entityType]);
    const parsed = new Map<string, RemoteDocResult<T>>();
    const rawMap = new Map<string, Record<string, unknown>>();
    let skippedInvalid = 0;

    for (const entry of entries) {
      if (!isValidIdSafe(entry.id)) {
        skippedInvalid += 1;
        continue;
      }
      try {
        parsed.set(entry.id, deserialize(entry.id, entry.data));
        rawMap.set(entry.id, entry.data);
      } catch {
        // Strict parity rule: never coerce malformed remote docs to zero
        skippedInvalid += 1;
      }
    }

    return { parsed, rawMap, skippedInvalid };
  }

  private async syncTransactions(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.TRANSACTION;
    const { parsed: remoteMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'TRANSACTION',
      deserializeTransaction
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.transactions.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'TRANSACTION')
    );

    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeTransactionCreate(uid, local, false, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeTransactionUpdate(local, this.sentinels)
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        this.assertAuthorizedUid(uid);
        if (!remote) {
          // Matches Android parity: create placeholder soft-deleted doc for transactions
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeDeletedTransactionPlaceholder(
              uid,
              syncId,
              tomb.deletedAtMillis,
              this.sentinels
            )
          );
        } else if (!remote.deleted) {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        await db.transactions.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.transactions.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'TRANSACTION',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }

  private async syncParties(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.PARTY;
    const { parsed: remoteMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'PARTY',
      deserializeParty
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.parties.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'PARTY')
    );
    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializePartyCreate(uid, local, false, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializePartyUpdate(local, this.sentinels)
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeDeletedPartyPlaceholder(uid, syncId, tomb.deletedAtMillis, this.sentinels)
          );
        } else if (!remote.deleted) {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        await db.parties.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.parties.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'PARTY',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }

  private async syncPartyTransactions(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>,
    partySet: Set<string>,
    txSet: Set<string>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.PARTY_TRANSACTION;
    const { parsed: remoteMap, rawMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'PARTY_TRANSACTION',
      deserializePartyTransaction
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.partyTransactions.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'PARTY_TRANSACTION')
    );
    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const rawRemote = rawMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        if (!partySet.has(local.partySyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        const sanitizedCashId =
          local.cashTransactionSyncId && txSet.has(local.cashTransactionSyncId)
            ? local.cashTransactionSyncId
            : undefined;
        const outgoing = { ...local, cashTransactionSyncId: sanitizedCashId };
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializePartyTransactionCreate(uid, outgoing, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializePartyTransactionUpdate(
              outgoing,
              {
                cashTransactionSyncId: rawRemote ? 'cashTransactionSyncId' in rawRemote : false,
                dueDateEpochMillis: rawRemote ? 'dueDateEpochMillis' in rawRemote : false,
              },
              this.sentinels
            )
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        // Matches Android parity: do NOT create placeholder doc when remote == null
        if (remote && !remote.deleted) {
          this.assertAuthorizedUid(uid);
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        if (!partySet.has(remote.data.partySyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        await db.partyTransactions.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.partyTransactions.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'PARTY_TRANSACTION',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }

  private async syncProducts(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.PRODUCT;
    const { parsed: remoteMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'PRODUCT',
      deserializeProduct
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.products.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'PRODUCT')
    );
    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeProductCreate(uid, local, false, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeProductUpdate(local, this.sentinels)
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeDeletedProductPlaceholder(uid, syncId, tomb.deletedAtMillis, this.sentinels)
          );
        } else if (!remote.deleted) {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        await db.products.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.products.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'PRODUCT',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }

  private async syncPurchases(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>,
    productSet: Set<string>,
    partySet: Set<string>,
    txSet: Set<string>,
    ptxSet: Set<string>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.PURCHASE;
    const { parsed: remoteMap, rawMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'PURCHASE',
      deserializePurchase
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.purchases.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'PURCHASE')
    );
    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const rawRemote = rawMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        if (!productSet.has(local.productSyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        const outgoing = {
          ...local,
          supplierSyncId:
            local.supplierSyncId && partySet.has(local.supplierSyncId)
              ? local.supplierSyncId
              : undefined,
          cashTransactionSyncId:
            local.cashTransactionSyncId && txSet.has(local.cashTransactionSyncId)
              ? local.cashTransactionSyncId
              : undefined,
          partyTransactionSyncId:
            local.partyTransactionSyncId && ptxSet.has(local.partyTransactionSyncId)
              ? local.partyTransactionSyncId
              : undefined,
        };
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializePurchaseCreate(uid, outgoing, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializePurchaseUpdate(
              outgoing,
              {
                supplierSyncId: rawRemote ? 'supplierSyncId' in rawRemote : false,
                cashTransactionSyncId: rawRemote ? 'cashTransactionSyncId' in rawRemote : false,
                partyTransactionSyncId: rawRemote ? 'partyTransactionSyncId' in rawRemote : false,
              },
              this.sentinels
            )
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        if (remote && !remote.deleted) {
          this.assertAuthorizedUid(uid);
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        if (!productSet.has(remote.data.productSyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        await db.purchases.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.purchases.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'PURCHASE',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }

  private async syncSales(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>,
    productSet: Set<string>,
    partySet: Set<string>,
    txSet: Set<string>,
    ptxSet: Set<string>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.SALE;
    const { parsed: remoteMap, rawMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'SALE',
      deserializeSale
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.sales.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'SALE')
    );
    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const rawRemote = rawMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        if (!productSet.has(local.productSyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        const outgoing = {
          ...local,
          customerSyncId:
            local.customerSyncId && partySet.has(local.customerSyncId)
              ? local.customerSyncId
              : undefined,
          cashTransactionSyncId:
            local.cashTransactionSyncId && txSet.has(local.cashTransactionSyncId)
              ? local.cashTransactionSyncId
              : undefined,
          partyTransactionSyncId:
            local.partyTransactionSyncId && ptxSet.has(local.partyTransactionSyncId)
              ? local.partyTransactionSyncId
              : undefined,
        };
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeSaleCreate(uid, outgoing, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSaleUpdate(
              outgoing,
              {
                customerSyncId: rawRemote ? 'customerSyncId' in rawRemote : false,
                cashTransactionSyncId: rawRemote ? 'cashTransactionSyncId' in rawRemote : false,
                partyTransactionSyncId: rawRemote ? 'partyTransactionSyncId' in rawRemote : false,
              },
              this.sentinels
            )
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        if (remote && !remote.deleted) {
          this.assertAuthorizedUid(uid);
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        if (!productSet.has(remote.data.productSyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        await db.sales.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.sales.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'SALE',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }

  private async syncStockMovements(
    uid: string,
    db: ReturnType<WorkspaceManager['openUserWorkspace']>,
    allTombs: Map<string, SyncTombstoneRecord>,
    productSet: Set<string>
  ): Promise<CollectionCounters> {
    const c = emptyCounters();
    const colName = SYNC_COLLECTION_MAP.STOCK_MOVEMENT;
    const { parsed: remoteMap, skippedInvalid } = await this.loadRemoteMap(
      uid,
      'STOCK_MOVEMENT',
      deserializeStockMovement
    );
    c.skippedInvalid += skippedInvalid;

    const localRows = await db.stockMovements.toArray();
    const localMap = new Map(localRows.map((r) => [r.syncId, r]));
    const tombMap = new Map(
      Array.from(allTombs.entries()).filter(([, t]) => t.entityType === 'STOCK_MOVEMENT')
    );
    const allIds = new Set([...remoteMap.keys(), ...localMap.keys(), ...tombMap.keys()]);

    for (const syncId of allIds) {
      if (!isValidIdSafe(syncId)) continue;
      const local = localMap.get(syncId);
      const tomb = tombMap.get(syncId);
      const remote = remoteMap.get(syncId);
      const decision = decideSyncAction(
        local ? local.updatedAtMillis : null,
        tomb ? tomb.deletedAtMillis : null,
        remote ? remote.updatedAtMillis : null,
        remote ? remote.deleted : false
      );

      if (decision === 'PUSH_LOCAL' && local) {
        if (!productSet.has(local.productSyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        this.assertAuthorizedUid(uid);
        if (!remote) {
          await this.remote.setDocument(
            uid,
            colName,
            syncId,
            serializeStockMovementCreate(uid, local, this.sentinels)
          );
        } else {
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeStockMovementUpdate(local, this.sentinels)
          );
        }
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pushed += 1;
      } else if (decision === 'PUSH_DELETE' && tomb) {
        if (remote && !remote.deleted) {
          this.assertAuthorizedUid(uid);
          await this.remote.updateDocument(
            uid,
            colName,
            syncId,
            serializeSoftDeleteUpdate(tomb.deletedAtMillis, this.sentinels)
          );
        }
        await db.syncTombstones.update(syncId, { synced: true });
        c.pushed += 1;
      } else if (decision === 'PULL_REMOTE' && remote?.data && !remote.deleted) {
        if (!productSet.has(remote.data.productSyncId)) {
          c.skippedOrphan += 1;
          continue;
        }
        await db.stockMovements.put(remote.data);
        if (tomb) await db.syncTombstones.delete(syncId);
        c.pulled += 1;
      } else if (decision === 'DELETE_LOCAL') {
        await db.stockMovements.delete(syncId);
        await db.syncTombstones.put({
          syncId,
          entityType: 'STOCK_MOVEMENT',
          deletedAtMillis: remote?.updatedAtMillis ?? Date.now(),
          synced: true,
        });
        c.deleted += 1;
      } else if (decision === 'NO_OP' && tomb && !tomb.synced && remote?.deleted) {
        await db.syncTombstones.update(syncId, { synced: true });
      }
    }

    return c;
  }
}

export const SYNC_BACKOFF_DELAYS_MS = [5_000, 15_000, 45_000, 120_000] as const;

export function nextBackoffDelayMs(attempt: number): number {
  const idx = Math.min(Math.max(0, attempt), SYNC_BACKOFF_DELAYS_MS.length - 1);
  return SYNC_BACKOFF_DELAYS_MS[idx];
}

export { classifySyncError };
