import { GuestMigrationLockError, SchemaValidationError } from './errors';
import {
  GUEST_DB_NAME,
  HisabBondhuMetaDb,
  HisabBondhuWorkspaceDb,
  metaDb as defaultMetaDb,
  userWorkspaceDbName,
} from './dbSchema';
import { nextMonotonicEpochMillis } from './validation';
import type {
  GuestWorkspaceCounts,
  LocalUserProfile,
  MigrationJournalRecord,
  SyncEntityType,
  SyncTombstoneRecord,
} from '../types/sync';
import { hasProfileData } from './serializers';

const KEY_LAST_BOUND_UID = 'last_bound_uid';
const KEY_LAST_BOUND_EMAIL = 'last_bound_email';
const KEY_LAST_SYNC_PREFIX = 'last_synced_ms_';
const GUEST_WRITE_LOCK_NAME = 'hisab-bondhu-guest-write';

const NON_TERMINAL_LOCKED_STATES = new Set([
  'BACKUP_CREATED',
  'COPYING_RECORDS',
  'VERIFYING_INTEGRITY',
  'AWAITING_CLOUD_SYNC',
  'READY_TO_CLEAR_GUEST',
  'FAILED_RECOVERABLE',
]);

export async function withExclusiveLock<T>(
  lockName: string,
  fn: () => Promise<T>
): Promise<T> {
  if (typeof navigator !== 'undefined' && navigator.locks?.request) {
    return navigator.locks.request(lockName, { mode: 'exclusive' }, fn);
  }
  return fn();
}

export class WorkspaceManager {
  readonly meta: HisabBondhuMetaDb;
  private activeDb: HisabBondhuWorkspaceDb | null = null;
  private activeUid: string | null = null;
  private guestDbInstance: HisabBondhuWorkspaceDb | null = null;

  constructor(meta: HisabBondhuMetaDb = defaultMetaDb) {
    this.meta = meta;
  }

  getActiveUid(): string | null {
    return this.activeUid;
  }

  getGuestDb(): HisabBondhuWorkspaceDb {
    if (!this.guestDbInstance || !this.guestDbInstance.isOpen()) {
      this.guestDbInstance = new HisabBondhuWorkspaceDb(GUEST_DB_NAME);
    }
    return this.guestDbInstance;
  }

  openGuestWorkspace(): HisabBondhuWorkspaceDb {
    this.closeActiveUserWorkspace();
    this.activeUid = null;
    this.activeDb = this.getGuestDb();
    return this.activeDb;
  }

  openUserWorkspace(uid: string): HisabBondhuWorkspaceDb {
    const targetName = userWorkspaceDbName(uid);
    if (this.activeUid === uid && this.activeDb && this.activeDb.isOpen()) {
      return this.activeDb;
    }
    this.closeActiveUserWorkspace();
    this.activeUid = uid;
    this.activeDb = new HisabBondhuWorkspaceDb(targetName);
    return this.activeDb;
  }

  getActiveWorkspace(): HisabBondhuWorkspaceDb {
    if (this.activeDb && this.activeDb.isOpen()) {
      return this.activeDb;
    }
    return this.openGuestWorkspace();
  }

  closeActiveUserWorkspace(): void {
    if (this.activeDb && this.activeDb.workspaceDbName !== GUEST_DB_NAME) {
      this.activeDb.close();
    }
    this.activeDb = null;
    this.activeUid = null;
  }

  closeAll(): void {
    if (this.activeDb) {
      this.activeDb.close();
      this.activeDb = null;
    }
    if (this.guestDbInstance) {
      this.guestDbInstance.close();
      this.guestDbInstance = null;
    }
    this.activeUid = null;
  }

  // --- Metadata helpers ---

  async getLastBoundOwner(): Promise<{ uid: string | null; email: string | null }> {
    const [uidRow, emailRow] = await Promise.all([
      this.meta.appMeta.get(KEY_LAST_BOUND_UID),
      this.meta.appMeta.get(KEY_LAST_BOUND_EMAIL),
    ]);
    return {
      uid: uidRow?.value?.trim() || null,
      email: emailRow?.value?.trim() || null,
    };
  }

  async setLastBoundOwner(uid: string, email: string): Promise<void> {
    const now = Date.now();
    await this.meta.appMeta.bulkPut([
      { key: KEY_LAST_BOUND_UID, value: uid, updatedAt: now },
      { key: KEY_LAST_BOUND_EMAIL, value: email, updatedAt: now },
    ]);
  }

  async getLastSyncedAtMillis(uid: string): Promise<number | null> {
    const row = await this.meta.appMeta.get(`${KEY_LAST_SYNC_PREFIX}${uid}`);
    if (!row) return null;
    const parsed = Number(row.value);
    return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : null;
  }

  async setLastSyncedAtMillis(uid: string, epochMillis: number): Promise<void> {
    await this.meta.appMeta.put({
      key: `${KEY_LAST_SYNC_PREFIX}${uid}`,
      value: String(epochMillis),
      updatedAt: epochMillis,
    });
  }

  // --- Guest Migration Write Lock (enforced at storage layer) ---

  async getActiveGuestLockJournal(): Promise<MigrationJournalRecord | null> {
    const records = await this.meta.migrationJournal.toArray();
    const locked = records.find(
      (r) => r.guestWriteLocked && NON_TERMINAL_LOCKED_STATES.has(r.state)
    );
    return locked ?? null;
  }

  async assertGuestWritable(): Promise<void> {
    const lock = await this.getActiveGuestLockJournal();
    if (lock) {
      throw new GuestMigrationLockError(lock.migrationId);
    }
  }

  /**
   * Executes any guest-workspace mutation under the cross-tab exclusive lock
   * AND persistent migration write lock. Prevents losing concurrent writes
   * during backup, copy, verification, and user confirmation.
   */
  async mutateGuestWorkspace<T>(
    mutation: (guestDb: HisabBondhuWorkspaceDb) => Promise<T>
  ): Promise<T> {
    return withExclusiveLock(GUEST_WRITE_LOCK_NAME, async () => {
      await this.assertGuestWritable();
      const guestDb = this.getGuestDb();
      return mutation(guestDb);
    });
  }

  /**
   * Reads exact counts from a workspace database.
   */
  async countWorkspaceRecords(db: HisabBondhuWorkspaceDb): Promise<GuestWorkspaceCounts> {
    const [
      profile,
      transactions,
      parties,
      partyTransactions,
      products,
      purchases,
      sales,
      stockMovements,
      tombstones,
    ] = await Promise.all([
      db.profile.get('main'),
      db.transactions.count(),
      db.parties.count(),
      db.partyTransactions.count(),
      db.products.count(),
      db.purchases.count(),
      db.sales.count(),
      db.stockMovements.count(),
      db.syncTombstones.count(),
    ]);

    const hasProfile = hasProfileData(profile);
    const total =
      (hasProfile ? 1 : 0) +
      transactions +
      parties +
      partyTransactions +
      products +
      purchases +
      sales +
      stockMovements;

    return {
      hasProfile,
      transactions,
      parties,
      partyTransactions,
      products,
      purchases,
      sales,
      stockMovements,
      tombstones,
      total,
    };
  }

  // --- Safe Delete with Cascade Tombstones & Undo/Restore ---

  async softDeletePartyWithCascade(
    db: HisabBondhuWorkspaceDb,
    partySyncId: string
  ): Promise<number> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction(
      'rw',
      [db.parties, db.partyTransactions, db.syncTombstones],
      async () => {
        const party = await db.parties.get(partySyncId);
        if (!party) return 0;

        const children = await db.partyTransactions
          .where('partySyncId')
          .equals(partySyncId)
          .toArray();
        const now = nextMonotonicEpochMillis(party.updatedAtMillis);
        const tombstones: SyncTombstoneRecord[] = [
          {
            syncId: party.syncId,
            entityType: 'PARTY',
            deletedAtMillis: now,
            synced: false,
            previousSnapshotJson: JSON.stringify(party),
          },
        ];

        for (const child of children) {
          const childDeletedAt = nextMonotonicEpochMillis(
            Math.max(child.updatedAtMillis, now)
          );
          tombstones.push({
            syncId: child.syncId,
            entityType: 'PARTY_TRANSACTION',
            deletedAtMillis: childDeletedAt,
            synced: false,
            previousSnapshotJson: JSON.stringify(child),
          });
          await db.partyTransactions.delete(child.syncId);
        }

        await db.parties.delete(partySyncId);
        await db.syncTombstones.bulkPut(tombstones);
        return tombstones.length;
      }
    );
  }

  async softDeleteProductWithCascade(
    db: HisabBondhuWorkspaceDb,
    productSyncId: string
  ): Promise<number> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction(
      'rw',
      [db.products, db.purchases, db.sales, db.stockMovements, db.syncTombstones],
      async () => {
        const product = await db.products.get(productSyncId);
        if (!product) return 0;

        const [purchases, sales, movements] = await Promise.all([
          db.purchases.where('productSyncId').equals(productSyncId).toArray(),
          db.sales.where('productSyncId').equals(productSyncId).toArray(),
          db.stockMovements.where('productSyncId').equals(productSyncId).toArray(),
        ]);

        const now = nextMonotonicEpochMillis(product.updatedAtMillis);
        const tombstones: SyncTombstoneRecord[] = [
          {
            syncId: product.syncId,
            entityType: 'PRODUCT',
            deletedAtMillis: now,
            synced: false,
            previousSnapshotJson: JSON.stringify(product),
          },
        ];

        for (const pur of purchases) {
          tombstones.push({
            syncId: pur.syncId,
            entityType: 'PURCHASE',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(pur.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(pur),
          });
          await db.purchases.delete(pur.syncId);
        }
        for (const sal of sales) {
          tombstones.push({
            syncId: sal.syncId,
            entityType: 'SALE',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(sal.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(sal),
          });
          await db.sales.delete(sal.syncId);
        }
        for (const mov of movements) {
          tombstones.push({
            syncId: mov.syncId,
            entityType: 'STOCK_MOVEMENT',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(mov.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(mov),
          });
          await db.stockMovements.delete(mov.syncId);
        }

        await db.products.delete(productSyncId);
        await db.syncTombstones.bulkPut(tombstones);
        return tombstones.length;
      }
    );
  }

  /**
   * Restores a soft-deleted record from its local tombstone snapshot using the
   * same `syncId` and a strictly newer monotonic `updatedAtMillis` so cloud
   * sync resurrects it across Web and Android.
   */
  async restoreFromTombstone(
    db: HisabBondhuWorkspaceDb,
    syncId: string
  ): Promise<{ restored: boolean; entityType: SyncEntityType | null }> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction(
      'rw',
      [
        db.transactions,
        db.parties,
        db.partyTransactions,
        db.products,
        db.purchases,
        db.sales,
        db.stockMovements,
        db.syncTombstones,
      ],
      async () => {
        const tomb = await db.syncTombstones.get(syncId);
        if (!tomb || !tomb.previousSnapshotJson) {
          return { restored: false, entityType: tomb?.entityType ?? null };
        }
        const parsed = JSON.parse(tomb.previousSnapshotJson) as Record<string, unknown>;
        const restoredUpdatedAt = nextMonotonicEpochMillis(tomb.deletedAtMillis);
        const restoredRecord = { ...parsed, syncId, updatedAtMillis: restoredUpdatedAt };

        switch (tomb.entityType) {
          case 'TRANSACTION':
            await db.transactions.put(restoredRecord as never);
            break;
          case 'PARTY':
            await db.parties.put(restoredRecord as never);
            break;
          case 'PARTY_TRANSACTION':
            await db.partyTransactions.put(restoredRecord as never);
            break;
          case 'PRODUCT':
            await db.products.put(restoredRecord as never);
            break;
          case 'PURCHASE':
            await db.purchases.put(restoredRecord as never);
            break;
          case 'SALE':
            await db.sales.put(restoredRecord as never);
            break;
          case 'STOCK_MOVEMENT':
            await db.stockMovements.put(restoredRecord as never);
            break;
          default:
            throw new SchemaValidationError(`Unknown tombstone entityType: ${tomb.entityType}`);
        }

        await db.syncTombstones.delete(syncId);
        return { restored: true, entityType: tomb.entityType };
      }
    );
  }

  /**
   * Optional profile uniqueness check helper: preserves existing local avatar when null/omitted.
   */
  async upsertProfile(
    db: HisabBondhuWorkspaceDb,
    incoming: LocalUserProfile
  ): Promise<void> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    const existing = await db.profile.get('main');
    await db.profile.put({
      ...incoming,
      key: 'main',
      localAvatarDataUrl: incoming.localAvatarDataUrl ?? existing?.localAvatarDataUrl ?? null,
    });
  }

  /**
   * Soft-deletes a single business transaction with a local recovery snapshot.
   */
  async softDeleteTransaction(
    db: HisabBondhuWorkspaceDb,
    txSyncId: string
  ): Promise<string | null> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction('rw', [db.transactions, db.syncTombstones], async () => {
      const existing = await db.transactions.get(txSyncId);
      if (!existing) return null;
      const deletedAt = nextMonotonicEpochMillis(existing.updatedAtMillis);
      await db.syncTombstones.put({
        syncId: existing.syncId,
        entityType: 'TRANSACTION',
        deletedAtMillis: deletedAt,
        synced: false,
        previousSnapshotJson: JSON.stringify(existing),
      });
      await db.transactions.delete(txSyncId);
      return existing.syncId;
    });
  }

  /**
   * Returns all tombstone syncIds created by a party cascade delete (for grouped Undo).
   */
  async softDeletePartyWithCascadeIds(
    db: HisabBondhuWorkspaceDb,
    partySyncId: string
  ): Promise<string[]> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction(
      'rw',
      [db.parties, db.partyTransactions, db.syncTombstones],
      async () => {
        const party = await db.parties.get(partySyncId);
        if (!party) return [];
        const children = await db.partyTransactions
          .where('partySyncId')
          .equals(partySyncId)
          .toArray();
        const now = nextMonotonicEpochMillis(party.updatedAtMillis);
        const tombstones: SyncTombstoneRecord[] = [
          {
            syncId: party.syncId,
            entityType: 'PARTY',
            deletedAtMillis: now,
            synced: false,
            previousSnapshotJson: JSON.stringify(party),
          },
        ];
        for (const child of children) {
          tombstones.push({
            syncId: child.syncId,
            entityType: 'PARTY_TRANSACTION',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(child.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(child),
          });
          await db.partyTransactions.delete(child.syncId);
        }
        await db.parties.delete(partySyncId);
        await db.syncTombstones.bulkPut(tombstones);
        return tombstones.map((t) => t.syncId);
      }
    );
  }

  /**
   * Returns all tombstone syncIds created by a product cascade delete (for grouped Undo).
   */
  async softDeleteProductWithCascadeIds(
    db: HisabBondhuWorkspaceDb,
    productSyncId: string
  ): Promise<string[]> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction(
      'rw',
      [db.products, db.purchases, db.sales, db.stockMovements, db.syncTombstones],
      async () => {
        const product = await db.products.get(productSyncId);
        if (!product) return [];
        const [purchases, sales, movements] = await Promise.all([
          db.purchases.where('productSyncId').equals(productSyncId).toArray(),
          db.sales.where('productSyncId').equals(productSyncId).toArray(),
          db.stockMovements.where('productSyncId').equals(productSyncId).toArray(),
        ]);
        const now = nextMonotonicEpochMillis(product.updatedAtMillis);
        const tombstones: SyncTombstoneRecord[] = [
          {
            syncId: product.syncId,
            entityType: 'PRODUCT',
            deletedAtMillis: now,
            synced: false,
            previousSnapshotJson: JSON.stringify(product),
          },
        ];
        for (const pur of purchases) {
          tombstones.push({
            syncId: pur.syncId,
            entityType: 'PURCHASE',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(pur.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(pur),
          });
          await db.purchases.delete(pur.syncId);
        }
        for (const sal of sales) {
          tombstones.push({
            syncId: sal.syncId,
            entityType: 'SALE',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(sal.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(sal),
          });
          await db.sales.delete(sal.syncId);
        }
        for (const mov of movements) {
          tombstones.push({
            syncId: mov.syncId,
            entityType: 'STOCK_MOVEMENT',
            deletedAtMillis: nextMonotonicEpochMillis(Math.max(mov.updatedAtMillis, now)),
            synced: false,
            previousSnapshotJson: JSON.stringify(mov),
          });
          await db.stockMovements.delete(mov.syncId);
        }
        await db.products.delete(productSyncId);
        await db.syncTombstones.bulkPut(tombstones);
        return tombstones.map((t) => t.syncId);
      }
    );
  }

  /**
   * Deletes a party transaction (and its directly linked cash row, if any) atomically.
   * Returns deleted tombstone syncIds for Undo, or null if not found.
   */
  async softDeletePartyEntryWithLinkedCash(
    db: HisabBondhuWorkspaceDb,
    entrySyncId: string
  ): Promise<{ deletedSyncIds: string[]; linkedCashSyncId: string | null } | null> {
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    return db.transaction(
      'rw',
      [db.partyTransactions, db.transactions, db.syncTombstones],
      async () => {
        const entry = await db.partyTransactions.get(entrySyncId);
        if (!entry) return null;
        const now = nextMonotonicEpochMillis(entry.updatedAtMillis);
        const tombstones: SyncTombstoneRecord[] = [
          {
            syncId: entry.syncId,
            entityType: 'PARTY_TRANSACTION',
            deletedAtMillis: now,
            synced: false,
            previousSnapshotJson: JSON.stringify(entry),
          },
        ];
        let linkedCashSyncId: string | null = null;
        if (entry.cashTransactionSyncId) {
          const cashTx = await db.transactions.get(entry.cashTransactionSyncId);
          if (cashTx) {
            linkedCashSyncId = cashTx.syncId;
            tombstones.push({
              syncId: cashTx.syncId,
              entityType: 'TRANSACTION',
              deletedAtMillis: nextMonotonicEpochMillis(Math.max(cashTx.updatedAtMillis, now)),
              synced: false,
              previousSnapshotJson: JSON.stringify(cashTx),
            });
            await db.transactions.delete(cashTx.syncId);
          }
        }
        await db.partyTransactions.delete(entry.syncId);
        await db.syncTombstones.bulkPut(tombstones);
        return {
          deletedSyncIds: tombstones.map((t) => t.syncId),
          linkedCashSyncId,
        };
      }
    );
  }

  /**
   * Atomically restores a group of tombstones (e.g., parent party/product + cascaded children)
   * using the same `syncId`s and strictly newer monotonic `updatedAtMillis` timestamps.
   */
  async restoreTombstoneGroup(
    db: HisabBondhuWorkspaceDb,
    syncIds: readonly string[]
  ): Promise<number> {
    if (syncIds.length === 0) return 0;
    if (db.workspaceDbName === GUEST_DB_NAME) {
      await this.assertGuestWritable();
    }
    const order: Record<SyncEntityType, number> = {
      PARTY: 0,
      PRODUCT: 1,
      TRANSACTION: 2,
      PARTY_TRANSACTION: 3,
      PURCHASE: 4,
      SALE: 5,
      STOCK_MOVEMENT: 6,
    };
    return db.transaction(
      'rw',
      [
        db.transactions,
        db.parties,
        db.partyTransactions,
        db.products,
        db.purchases,
        db.sales,
        db.stockMovements,
        db.syncTombstones,
      ],
      async () => {
        const rawTombs = await Promise.all(syncIds.map((id) => db.syncTombstones.get(id)));
        const validTombs = rawTombs
          .filter((t): t is SyncTombstoneRecord => Boolean(t && t.previousSnapshotJson))
          .sort((a, b) => order[a.entityType] - order[b.entityType]);

        let restored = 0;
        for (const tomb of validTombs) {
          const parsed = JSON.parse(tomb.previousSnapshotJson!) as Record<string, unknown>;
          const updatedAtMillis = nextMonotonicEpochMillis(tomb.deletedAtMillis);
          const rec = { ...parsed, syncId: tomb.syncId, updatedAtMillis };
          switch (tomb.entityType) {
            case 'TRANSACTION':
              await db.transactions.put(rec as never);
              break;
            case 'PARTY':
              await db.parties.put(rec as never);
              break;
            case 'PARTY_TRANSACTION':
              await db.partyTransactions.put(rec as never);
              break;
            case 'PRODUCT':
              await db.products.put(rec as never);
              break;
            case 'PURCHASE':
              await db.purchases.put(rec as never);
              break;
            case 'SALE':
              await db.sales.put(rec as never);
              break;
            case 'STOCK_MOVEMENT':
              await db.stockMovements.put(rec as never);
              break;
          }
          await db.syncTombstones.delete(tomb.syncId);
          restored++;
        }
        return restored;
      }
    );
  }
}
