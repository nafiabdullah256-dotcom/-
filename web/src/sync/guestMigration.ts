import { classifySyncError } from './errors';
import {
  assertAmountPaisa,
  assertEpochMillis,
  assertQtyMilli,
  assertSignedQtyMilli,
} from './validation';
import { HisabBondhuWorkspaceDb } from './dbSchema';
import { WorkspaceManager, withExclusiveLock } from './workspaceManager';
import type {
  GuestSnapshotPayload,
  GuestWorkspaceCounts,
  MigrationBackupRecord,
  MigrationJournalRecord,
  MigrationState,
} from '../types/sync';

const GUEST_WRITE_LOCK_NAME = 'hisab-bondhu-guest-write';

export type MigrationProgressListener = (journal: MigrationJournalRecord) => void;

export interface MigrationCrashInjector {
  /** Test-only hook to simulate tab crash / power loss after a specific step */
  beforeStep?: (step: MigrationState, context?: { entity?: string; syncId?: string }) => void;
}

export interface RunMigrationOptions {
  targetUid: string;
  targetEmail: string;
  syncCloud: () => Promise<void>;
  onProgress?: MigrationProgressListener;
  crashInjector?: MigrationCrashInjector;
}

function emptyCounts(): GuestWorkspaceCounts {
  return {
    hasProfile: false,
    transactions: 0,
    parties: 0,
    partyTransactions: 0,
    products: 0,
    purchases: 0,
    sales: 0,
    stockMovements: 0,
    tombstones: 0,
    total: 0,
  };
}

async function computeSha256Hex(input: string): Promise<string> {
  const bytes = new TextEncoder().encode(input);
  if (typeof crypto !== 'undefined' && crypto.subtle?.digest) {
    const hash = await crypto.subtle.digest('SHA-256', bytes);
    return Array.from(new Uint8Array(hash))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  // Deterministic non-crypto fallback only for constrained legacy environments
  let h = 2166136261;
  for (const byte of bytes) {
    h ^= byte;
    h = Math.imul(h, 16777619);
  }
  return `fnv32_${(h >>> 0).toString(16).padStart(8, '0')}`;
}

function createMigrationId(uid: string): string {
  const suffix =
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID().replace(/-/g, '').slice(0, 12)
      : Date.now().toString(36);
  return `mig_${uid.slice(0, 8)}_${suffix}`;
}

async function saveJournal(
  manager: WorkspaceManager,
  journal: MigrationJournalRecord,
  onProgress?: MigrationProgressListener
): Promise<MigrationJournalRecord> {
  const updated: MigrationJournalRecord = { ...journal, updatedAtMillis: Date.now() };
  await manager.meta.migrationJournal.put(updated);
  onProgress?.(updated);
  return updated;
}

function validateSnapshotIntegers(snapshot: GuestSnapshotPayload): void {
  if (snapshot.profile) {
    assertEpochMillis(snapshot.profile.updatedAtMillis, 'profile.updatedAtMillis');
  }
  for (const tx of snapshot.transactions) {
    assertAmountPaisa(tx.amountPaisa, `tx(${tx.syncId}).amountPaisa`);
    assertEpochMillis(tx.dateEpochMillis, `tx(${tx.syncId}).dateEpochMillis`);
    assertEpochMillis(tx.createdAtMillis, `tx(${tx.syncId}).createdAtMillis`);
    assertEpochMillis(tx.updatedAtMillis, `tx(${tx.syncId}).updatedAtMillis`);
  }
  for (const pty of snapshot.parties) {
    assertAmountPaisa(pty.openingBalancePaisa, `party(${pty.syncId}).openingBalancePaisa`);
    assertEpochMillis(pty.createdAtMillis, `party(${pty.syncId}).createdAtMillis`);
    assertEpochMillis(pty.updatedAtMillis, `party(${pty.syncId}).updatedAtMillis`);
  }
  for (const ptx of snapshot.partyTransactions) {
    assertAmountPaisa(ptx.amountPaisa, `ptx(${ptx.syncId}).amountPaisa`);
    assertEpochMillis(ptx.dateEpochMillis, `ptx(${ptx.syncId}).dateEpochMillis`);
    if (ptx.dueDateEpochMillis !== undefined) {
      assertEpochMillis(ptx.dueDateEpochMillis, `ptx(${ptx.syncId}).dueDateEpochMillis`);
    }
    assertEpochMillis(ptx.createdAtMillis, `ptx(${ptx.syncId}).createdAtMillis`);
    assertEpochMillis(ptx.updatedAtMillis, `ptx(${ptx.syncId}).updatedAtMillis`);
  }
  for (const prd of snapshot.products) {
    assertAmountPaisa(prd.purchasePricePaisa, `prd(${prd.syncId}).purchasePricePaisa`);
    assertAmountPaisa(prd.sellingPricePaisa, `prd(${prd.syncId}).sellingPricePaisa`);
    assertQtyMilli(prd.stockQuantityMilli, `prd(${prd.syncId}).stockQuantityMilli`);
    assertQtyMilli(prd.lowStockThresholdMilli, `prd(${prd.syncId}).lowStockThresholdMilli`);
    assertEpochMillis(prd.createdAtMillis, `prd(${prd.syncId}).createdAtMillis`);
    assertEpochMillis(prd.updatedAtMillis, `prd(${prd.syncId}).updatedAtMillis`);
  }
  for (const pur of snapshot.purchases) {
    assertQtyMilli(pur.quantityMilli, `pur(${pur.syncId}).quantityMilli`);
    assertAmountPaisa(pur.unitPricePaisa, `pur(${pur.syncId}).unitPricePaisa`);
    assertAmountPaisa(pur.totalPaisa, `pur(${pur.syncId}).totalPaisa`);
    assertEpochMillis(pur.dateEpochMillis, `pur(${pur.syncId}).dateEpochMillis`);
    assertEpochMillis(pur.createdAtMillis, `pur(${pur.syncId}).createdAtMillis`);
    assertEpochMillis(pur.updatedAtMillis, `pur(${pur.syncId}).updatedAtMillis`);
  }
  for (const sal of snapshot.sales) {
    assertQtyMilli(sal.quantityMilli, `sal(${sal.syncId}).quantityMilli`);
    assertAmountPaisa(sal.unitSalePricePaisa, `sal(${sal.syncId}).unitSalePricePaisa`);
    assertAmountPaisa(sal.unitCostPaisa, `sal(${sal.syncId}).unitCostPaisa`);
    assertAmountPaisa(sal.totalAmountPaisa, `sal(${sal.syncId}).totalAmountPaisa`);
    assertAmountPaisa(sal.cogsPaisa, `sal(${sal.syncId}).cogsPaisa`);
    assertEpochMillis(sal.dateEpochMillis, `sal(${sal.syncId}).dateEpochMillis`);
    assertEpochMillis(sal.createdAtMillis, `sal(${sal.syncId}).createdAtMillis`);
    assertEpochMillis(sal.updatedAtMillis, `sal(${sal.syncId}).updatedAtMillis`);
  }
  for (const mov of snapshot.stockMovements) {
    assertSignedQtyMilli(mov.quantityDeltaMilli, `mov(${mov.syncId}).quantityDeltaMilli`);
    assertQtyMilli(mov.resultingStockMilli, `mov(${mov.syncId}).resultingStockMilli`);
    assertAmountPaisa(mov.unitCostPaisa, `mov(${mov.syncId}).unitCostPaisa`);
    assertEpochMillis(mov.dateEpochMillis, `mov(${mov.syncId}).dateEpochMillis`);
    assertEpochMillis(mov.createdAtMillis, `mov(${mov.syncId}).createdAtMillis`);
    assertEpochMillis(mov.updatedAtMillis, `mov(${mov.syncId}).updatedAtMillis`);
  }
}

async function readGuestSnapshot(
  manager: WorkspaceManager,
  guestDb: HisabBondhuWorkspaceDb
): Promise<{ snapshot: GuestSnapshotPayload; snapshotJson: string; checksumSha256: string }> {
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
    guestDb.profile.get('main'),
    guestDb.transactions.toArray(),
    guestDb.parties.toArray(),
    guestDb.partyTransactions.toArray(),
    guestDb.products.toArray(),
    guestDb.purchases.toArray(),
    guestDb.sales.toArray(),
    guestDb.stockMovements.toArray(),
    guestDb.syncTombstones.toArray(),
  ]);

  const counts = await manager.countWorkspaceRecords(guestDb);
  const snapshot: GuestSnapshotPayload = {
    schemaVersion: 1,
    createdAtMillis: Date.now(),
    counts,
    profile: profile ?? null,
    transactions,
    parties,
    partyTransactions,
    products,
    purchases,
    sales,
    stockMovements,
    tombstones,
  };

  validateSnapshotIntegers(snapshot);

  const snapshotJson = JSON.stringify(snapshot);
  const checksumSha256 = await computeSha256Hex(snapshotJson);
  return { snapshot, snapshotJson, checksumSha256 };
}

/**
 * Finds any non-terminal migration journal for a given UID (or any UID if omitted).
 */
export async function findPendingMigrationJournal(
  manager: WorkspaceManager,
  targetUid?: string
): Promise<MigrationJournalRecord | null> {
  const all = await manager.meta.migrationJournal.toArray();
  const pending = all
    .filter(
      (j) =>
        j.state !== 'COMPLETED' &&
        j.state !== 'IDLE' &&
        (targetUid ? j.targetUid === targetUid : true)
    )
    .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis);
  return pending[0] ?? null;
}

export async function getMigrationBackup(
  manager: WorkspaceManager,
  targetUid: string,
  migrationId: string
): Promise<MigrationBackupRecord | null> {
  const targetDb = manager.openUserWorkspace(targetUid);
  return (await targetDb.migrationBackups.get(migrationId)) ?? null;
}

/**
 * Crash-safe, idempotent Guest -> Google migration engine with:
 * - Persisted Guest Write Lock enforced in storage layer + cross-tab Web Lock
 * - Complete pre-migration backup with SHA-256 checksum inside target DB
 * - Record-by-record idempotent copy (each record committed with journal checkpoint)
 * - Full FK & safe-integer integrity verification
 * - Cloud sync confirmation gate before READY_TO_CLEAR_GUEST
 * - NEVER clears guest database automatically (requires confirmClearGuestDatabase())
 */
export async function runGuestMigration(
  manager: WorkspaceManager,
  options: RunMigrationOptions
): Promise<MigrationJournalRecord> {
  const { targetUid, targetEmail, syncCloud, onProgress, crashInjector } = options;

  return withExclusiveLock(GUEST_WRITE_LOCK_NAME, async () => {
    const guestDb = manager.getGuestDb();
    const targetDb = manager.openUserWorkspace(targetUid);

    let journal = await findPendingMigrationJournal(manager, targetUid);

    // Step 1: Create lock + complete backup if starting fresh
    if (!journal) {
      const { snapshot, snapshotJson, checksumSha256 } = await readGuestSnapshot(manager, guestDb);
      const migrationId = createMigrationId(targetUid);
      const now = Date.now();

      const backup: MigrationBackupRecord = {
        migrationId,
        targetUid,
        createdAtMillis: now,
        checksumSha256,
        counts: snapshot.counts,
        snapshotJson,
      };

      // Single-DB transaction on target DB saves full backup atomically
      await targetDb.transaction('rw', [targetDb.migrationBackups], async () => {
        await targetDb.migrationBackups.put(backup);
      });

      journal = await saveJournal(
        manager,
        {
          migrationId,
          targetUid,
          targetEmail,
          state: 'BACKUP_CREATED',
          guestWriteLocked: true,
          checksumSha256,
          sourceCounts: snapshot.counts,
          copiedCounts: emptyCounts(),
          lastCopiedEntity: null,
          lastCopiedKey: null,
          orphanKeys: [],
          createdAtMillis: now,
          updatedAtMillis: now,
          verifiedAtMillis: null,
          cloudSyncedAtMillis: null,
          completedAtMillis: null,
          failedState: null,
          failedEntity: null,
          failedSyncId: null,
          errorKind: null,
          errorMessage: null,
        },
        onProgress
      );
    } else if (journal.state === 'FAILED_RECOVERABLE') {
      // Resume from the step that failed (always keep guest locked!)
      const resumeState: MigrationState =
        journal.failedState && journal.failedState !== 'FAILED_RECOVERABLE'
          ? journal.failedState
          : 'COPYING_RECORDS';
      journal = await saveJournal(
        manager,
        {
          ...journal,
          state: resumeState,
          guestWriteLocked: true,
          failedState: null,
          failedEntity: null,
          failedSyncId: null,
          errorKind: null,
          errorMessage: null,
        },
        onProgress
      );
    }

    // Already waiting on explicit user confirmation? Do NOT auto-clear!
    if (journal.state === 'READY_TO_CLEAR_GUEST') {
      return journal;
    }

    try {
      // Verify backup integrity before copying/resuming
      const backup = await targetDb.migrationBackups.get(journal.migrationId);
      if (!backup) {
        throw new Error('Migration backup snapshot is missing from target database.');
      }
      const computedChecksum = await computeSha256Hex(backup.snapshotJson);
      if (computedChecksum !== journal.checksumSha256) {
        throw new Error('Migration backup checksum mismatch detected.');
      }
      const snapshot = JSON.parse(backup.snapshotJson) as GuestSnapshotPayload;
      validateSnapshotIntegers(snapshot);

      // Step 2: Record-by-record idempotent copy in dependency order
      if (journal.state === 'BACKUP_CREATED' || journal.state === 'COPYING_RECORDS') {
        crashInjector?.beforeStep?.('COPYING_RECORDS');
        journal = await saveJournal(
          manager,
          { ...journal, state: 'COPYING_RECORDS', guestWriteLocked: true },
          onProgress
        );

        const copied = emptyCounts();

        if (snapshot.profile && snapshot.counts.hasProfile) {
          crashInjector?.beforeStep?.('COPYING_RECORDS', {
            entity: 'profile',
            syncId: 'main',
          });
          await targetDb.transaction('rw', [targetDb.profile], async () => {
            const existing = await targetDb.profile.get('main');
            if (!existing || snapshot.profile!.updatedAtMillis > existing.updatedAtMillis) {
              await targetDb.profile.put({
                ...snapshot.profile!,
                key: 'main',
                localAvatarDataUrl:
                  snapshot.profile!.localAvatarDataUrl ?? existing?.localAvatarDataUrl ?? null,
              });
            }
          });
          copied.hasProfile = true;
          copied.total += 1;
          journal = await saveJournal(
            manager,
            {
              ...journal,
              copiedCounts: { ...copied },
              lastCopiedEntity: 'profile',
              lastCopiedKey: 'main',
            },
            onProgress
          );
        }

        const copyTable = async <T extends { syncId: string; updatedAtMillis: number }>(
          entityName: string,
          tableName:
            | 'transactions'
            | 'parties'
            | 'partyTransactions'
            | 'products'
            | 'purchases'
            | 'sales'
            | 'stockMovements',
          rows: T[],
          onIncrement: () => void
        ) => {
          const table = targetDb[tableName];
          for (const row of rows) {
            crashInjector?.beforeStep?.('COPYING_RECORDS', {
              entity: entityName,
              syncId: row.syncId,
            });
            await targetDb.transaction('rw', [table], async () => {
              const existing = (await table.get(row.syncId)) as
                | { updatedAtMillis: number }
                | undefined;
              // Idempotent LWW copy: never overwrite a newer cloud/target record
              if (!existing || row.updatedAtMillis > existing.updatedAtMillis) {
                await table.put(row as never);
              }
            });
            onIncrement();
            copied.total += 1;
            journal = await saveJournal(
              manager,
              {
                ...journal!,
                copiedCounts: { ...copied },
                lastCopiedEntity: entityName,
                lastCopiedKey: row.syncId,
              },
              onProgress
            );
          }
        };

        await copyTable('transactions', 'transactions', snapshot.transactions, () => {
          copied.transactions += 1;
        });
        await copyTable('parties', 'parties', snapshot.parties, () => {
          copied.parties += 1;
        });
        await copyTable(
          'partyTransactions',
          'partyTransactions',
          snapshot.partyTransactions,
          () => {
            copied.partyTransactions += 1;
          }
        );
        await copyTable('products', 'products', snapshot.products, () => {
          copied.products += 1;
        });
        await copyTable('purchases', 'purchases', snapshot.purchases, () => {
          copied.purchases += 1;
        });
        await copyTable('sales', 'sales', snapshot.sales, () => {
          copied.sales += 1;
        });
        await copyTable('stockMovements', 'stockMovements', snapshot.stockMovements, () => {
          copied.stockMovements += 1;
        });

        for (const tomb of snapshot.tombstones) {
          crashInjector?.beforeStep?.('COPYING_RECORDS', {
            entity: 'syncTombstones',
            syncId: tomb.syncId,
          });
          await targetDb.transaction('rw', [targetDb.syncTombstones], async () => {
            const existing = await targetDb.syncTombstones.get(tomb.syncId);
            if (!existing || tomb.deletedAtMillis > existing.deletedAtMillis) {
              await targetDb.syncTombstones.put(tomb);
            }
          });
          copied.tombstones += 1;
          journal = await saveJournal(
            manager,
            {
              ...journal,
              copiedCounts: { ...copied },
              lastCopiedEntity: 'syncTombstones',
              lastCopiedKey: tomb.syncId,
            },
            onProgress
          );
        }

        journal = await saveJournal(
          manager,
          { ...journal, state: 'VERIFYING_INTEGRITY', copiedCounts: { ...copied } },
          onProgress
        );
      }

      // Step 3: Full presence, FK integrity & safe-integer verification
      if (journal.state === 'VERIFYING_INTEGRITY') {
        crashInjector?.beforeStep?.('VERIFYING_INTEGRITY');
        const [
          targetProfile,
          targetTxs,
          targetParties,
          targetPtxs,
          targetProducts,
          targetPurchases,
          targetSales,
          targetMovements,
          targetTombstones,
        ] = await Promise.all([
          targetDb.profile.get('main'),
          targetDb.transactions.toArray(),
          targetDb.parties.toArray(),
          targetDb.partyTransactions.toArray(),
          targetDb.products.toArray(),
          targetDb.purchases.toArray(),
          targetDb.sales.toArray(),
          targetDb.stockMovements.toArray(),
          targetDb.syncTombstones.toArray(),
        ]);

        const txSet = new Set(targetTxs.map((r) => r.syncId));
        const partySet = new Set(targetParties.map((r) => r.syncId));
        const ptxSet = new Set(targetPtxs.map((r) => r.syncId));
        const productSet = new Set(targetProducts.map((r) => r.syncId));
        const purSet = new Set(targetPurchases.map((r) => r.syncId));
        const salSet = new Set(targetSales.map((r) => r.syncId));
        const movSet = new Set(targetMovements.map((r) => r.syncId));
        const tombSet = new Set(targetTombstones.map((r) => r.syncId));

        const missingKeys: string[] = [];
        if (snapshot.counts.hasProfile && !targetProfile) missingKeys.push('profile:main');
        for (const r of snapshot.transactions) {
          if (!txSet.has(r.syncId) && !tombSet.has(r.syncId)) missingKeys.push(`tx:${r.syncId}`);
        }
        for (const r of snapshot.parties) {
          if (!partySet.has(r.syncId) && !tombSet.has(r.syncId))
            missingKeys.push(`pty:${r.syncId}`);
        }
        for (const r of snapshot.partyTransactions) {
          if (!ptxSet.has(r.syncId) && !tombSet.has(r.syncId)) missingKeys.push(`ptx:${r.syncId}`);
        }
        for (const r of snapshot.products) {
          if (!productSet.has(r.syncId) && !tombSet.has(r.syncId))
            missingKeys.push(`prd:${r.syncId}`);
        }
        for (const r of snapshot.purchases) {
          if (!purSet.has(r.syncId) && !tombSet.has(r.syncId)) missingKeys.push(`pur:${r.syncId}`);
        }
        for (const r of snapshot.sales) {
          if (!salSet.has(r.syncId) && !tombSet.has(r.syncId)) missingKeys.push(`sal:${r.syncId}`);
        }
        for (const r of snapshot.stockMovements) {
          if (!movSet.has(r.syncId) && !tombSet.has(r.syncId)) missingKeys.push(`mov:${r.syncId}`);
        }

        if (missingKeys.length > 0) {
          throw new Error(`Migration verification failed — missing keys: ${missingKeys.join(', ')}`);
        }

        const orphanKeys: string[] = [];
        const hasRef = (id: string | undefined, set: Set<string>) =>
          id === undefined || set.has(id) || tombSet.has(id);

        for (const ptx of targetPtxs) {
          if (!hasRef(ptx.partySyncId, partySet)) {
            orphanKeys.push(`partyTransaction:${ptx.syncId}->party:${ptx.partySyncId}`);
          }
          if (!hasRef(ptx.cashTransactionSyncId, txSet)) {
            orphanKeys.push(`partyTransaction:${ptx.syncId}->tx:${ptx.cashTransactionSyncId}`);
          }
        }
        for (const pur of targetPurchases) {
          if (!hasRef(pur.productSyncId, productSet)) {
            orphanKeys.push(`purchase:${pur.syncId}->product:${pur.productSyncId}`);
          }
          if (!hasRef(pur.supplierSyncId, partySet)) {
            orphanKeys.push(`purchase:${pur.syncId}->supplier:${pur.supplierSyncId}`);
          }
          if (!hasRef(pur.cashTransactionSyncId, txSet)) {
            orphanKeys.push(`purchase:${pur.syncId}->tx:${pur.cashTransactionSyncId}`);
          }
          if (!hasRef(pur.partyTransactionSyncId, ptxSet)) {
            orphanKeys.push(`purchase:${pur.syncId}->ptx:${pur.partyTransactionSyncId}`);
          }
        }
        for (const sal of targetSales) {
          if (!hasRef(sal.productSyncId, productSet)) {
            orphanKeys.push(`sale:${sal.syncId}->product:${sal.productSyncId}`);
          }
          if (!hasRef(sal.customerSyncId, partySet)) {
            orphanKeys.push(`sale:${sal.syncId}->customer:${sal.customerSyncId}`);
          }
          if (!hasRef(sal.cashTransactionSyncId, txSet)) {
            orphanKeys.push(`sale:${sal.syncId}->tx:${sal.cashTransactionSyncId}`);
          }
          if (!hasRef(sal.partyTransactionSyncId, ptxSet)) {
            orphanKeys.push(`sale:${sal.syncId}->ptx:${sal.partyTransactionSyncId}`);
          }
        }
        for (const mov of targetMovements) {
          if (!hasRef(mov.productSyncId, productSet)) {
            orphanKeys.push(`stockMovement:${mov.syncId}->product:${mov.productSyncId}`);
          }
        }

        if (orphanKeys.length > 0) {
          journal = await saveJournal(
            manager,
            {
              ...journal,
              orphanKeys,
              state: 'FAILED_RECOVERABLE',
              failedState: 'VERIFYING_INTEGRITY',
              errorKind: 'VALIDATION_ERROR',
              errorMessage: `Foreign-key integrity check found ${orphanKeys.length} broken reference(s).`,
            },
            onProgress
          );
          return journal;
        }

        journal = await saveJournal(
          manager,
          {
            ...journal,
            orphanKeys: [],
            verifiedAtMillis: Date.now(),
            state: 'AWAITING_CLOUD_SYNC',
          },
          onProgress
        );
      }

      // Step 4: Cloud synchronization gate
      if (journal.state === 'AWAITING_CLOUD_SYNC') {
        crashInjector?.beforeStep?.('AWAITING_CLOUD_SYNC');
        await syncCloud();
        journal = await saveJournal(
          manager,
          {
            ...journal,
            cloudSyncedAtMillis: Date.now(),
            state: 'READY_TO_CLEAR_GUEST',
            // Keep guest locked until user explicitly confirms clear or cancels!
            guestWriteLocked: true,
          },
          onProgress
        );
      }

      return journal;
    } catch (error) {
      const classified = classifySyncError(error);
      const failedState =
        journal.state === 'FAILED_RECOVERABLE'
          ? journal.failedState ?? 'COPYING_RECORDS'
          : journal.state;
      journal = await saveJournal(
        manager,
        {
          ...journal,
          state: 'FAILED_RECOVERABLE',
          guestWriteLocked: true,
          failedState,
          errorKind: classified.kind,
          errorMessage: classified.message,
        },
        onProgress
      );
      return journal;
    }
  });
}

/**
 * Clears the guest database ONLY when:
 * 1. The journal is verified in `READY_TO_CLEAR_GUEST`.
 * 2. The caller passes `userConfirmed === true`.
 * 3. Backup snapshot still exists inside the target workspace.
 */
export async function confirmClearGuestDatabase(
  manager: WorkspaceManager,
  migrationId: string,
  userConfirmed: boolean,
  onProgress?: MigrationProgressListener
): Promise<MigrationJournalRecord> {
  if (!userConfirmed) {
    throw new Error('Explicit user confirmation is required before clearing guest data.');
  }

  return withExclusiveLock(GUEST_WRITE_LOCK_NAME, async () => {
    const journal = await manager.meta.migrationJournal.get(migrationId);
    if (!journal) {
      throw new Error(`Migration journal not found: ${migrationId}`);
    }
    if (journal.state !== 'READY_TO_CLEAR_GUEST') {
      throw new Error(
        `Cannot clear guest database while migration state is ${journal.state}.`
      );
    }

    const targetDb = manager.openUserWorkspace(journal.targetUid);
    const backup = await targetDb.migrationBackups.get(migrationId);
    if (!backup) {
      throw new Error('Cannot clear guest database: pre-migration backup snapshot is missing.');
    }

    const guestDb = manager.getGuestDb();
    await guestDb.transaction(
      'rw',
      [
        guestDb.profile,
        guestDb.transactions,
        guestDb.parties,
        guestDb.partyTransactions,
        guestDb.products,
        guestDb.purchases,
        guestDb.sales,
        guestDb.stockMovements,
        guestDb.syncTombstones,
      ],
      async () => {
        await Promise.all([
          guestDb.profile.clear(),
          guestDb.transactions.clear(),
          guestDb.parties.clear(),
          guestDb.partyTransactions.clear(),
          guestDb.products.clear(),
          guestDb.purchases.clear(),
          guestDb.sales.clear(),
          guestDb.stockMovements.clear(),
          guestDb.syncTombstones.clear(),
        ]);
      }
    );

    return saveJournal(
      manager,
      {
        ...journal,
        state: 'COMPLETED',
        guestWriteLocked: false,
        completedAtMillis: Date.now(),
        errorKind: null,
        errorMessage: null,
      },
      onProgress
    );
  });
}

/**
 * Releases the guest write lock and marks migration cancelled/kept-separate
 * without deleting ANY guest or cloud data.
 */
export async function keepGuestSeparateAndUnlock(
  manager: WorkspaceManager,
  migrationId: string,
  onProgress?: MigrationProgressListener
): Promise<MigrationJournalRecord> {
  return withExclusiveLock(GUEST_WRITE_LOCK_NAME, async () => {
    const journal = await manager.meta.migrationJournal.get(migrationId);
    if (!journal) {
      throw new Error(`Migration journal not found: ${migrationId}`);
    }
    return saveJournal(
      manager,
      {
        ...journal,
        state: 'IDLE',
        guestWriteLocked: false,
        errorKind: null,
        errorMessage: null,
      },
      onProgress
    );
  });
}
