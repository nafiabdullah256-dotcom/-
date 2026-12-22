import { generateReferenceCode } from '../domain/categories';
import { GUEST_DB_NAME, type HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import { serializeTransactionCreate } from '../sync/serializers';
import { generateSyncId, nextMonotonicEpochMillis } from '../sync/validation';
import type { WorkspaceManager } from '../sync/workspaceManager';
import type { LocalTransaction, PaymentMethod, TransactionType } from '../types/sync';

export type CashTransactionLinkInfo =
  | { kind: 'PARTY_PAYMENT'; partySyncId: string; partyTransactionSyncId: string }
  | { kind: 'INVENTORY_PURCHASE'; productSyncId: string; purchaseSyncId: string }
  | { kind: 'INVENTORY_SALE'; productSyncId: string; saleSyncId: string };

export type DeleteTransactionResult =
  | { status: 'DELETED'; deletedSyncId: string }
  | { status: 'BLOCKED_LINKED'; link: CashTransactionLinkInfo }
  | { status: 'NOT_FOUND' };

/**
 * Checks whether a cash transaction is owned/linked by a Party payment,
 * Inventory purchase, or Inventory sale so direct deletion is safely prevented.
 */
export async function findCashTransactionLink(
  db: HisabBondhuWorkspaceDb,
  txSyncId: string
): Promise<CashTransactionLinkInfo | null> {
  const [partyTx, purchase, sale] = await Promise.all([
    db.partyTransactions.where('cashTransactionSyncId').equals(txSyncId).first(),
    db.purchases.where('cashTransactionSyncId').equals(txSyncId).first(),
    db.sales.where('cashTransactionSyncId').equals(txSyncId).first(),
  ]);

  if (partyTx) {
    return {
      kind: 'PARTY_PAYMENT',
      partySyncId: partyTx.partySyncId,
      partyTransactionSyncId: partyTx.syncId,
    };
  }
  if (purchase) {
    return {
      kind: 'INVENTORY_PURCHASE',
      productSyncId: purchase.productSyncId,
      purchaseSyncId: purchase.syncId,
    };
  }
  if (sale) {
    return {
      kind: 'INVENTORY_SALE',
      productSyncId: sale.productSyncId,
      saleSyncId: sale.syncId,
    };
  }
  return null;
}

export interface SaveTransactionParams {
  syncId?: string;
  type: TransactionType;
  amountPaisa: number;
  categoryKey: string;
  dateEpochMillis: number;
  description: string;
  partyName: string;
  paymentMethod: PaymentMethod;
  referenceCode?: string;
}

async function runWrite<T>(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  fn: (targetDb: HisabBondhuWorkspaceDb) => Promise<T>
): Promise<T> {
  if (db.workspaceDbName === GUEST_DB_NAME) {
    return manager.mutateGuestWorkspace(fn);
  }
  return fn(db);
}

export async function saveBusinessTransaction(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: SaveTransactionParams
): Promise<LocalTransaction> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = params.syncId ? await targetDb.transactions.get(params.syncId) : undefined;
    const now = nextMonotonicEpochMillis(existing?.updatedAtMillis ?? null);
    const record: LocalTransaction = {
      syncId: existing?.syncId ?? generateSyncId('TRANSACTION'),
      type: params.type,
      amountPaisa: params.amountPaisa,
      categoryKey: params.categoryKey,
      dateEpochMillis: params.dateEpochMillis,
      description: params.description.trim(),
      partyName: params.partyName.trim(),
      paymentMethod: params.paymentMethod,
      referenceCode:
        params.referenceCode?.trim() ||
        existing?.referenceCode ||
        generateReferenceCode(params.type),
      createdAtMillis: existing?.createdAtMillis ?? now,
      updatedAtMillis: now,
    };

    // Validate strictly against Firestore rules before committing to IndexedDB
    serializeTransactionCreate('schema_check_uid', record, false, {
      serverTimestamp: () => 0,
      deleteField: () => undefined,
    });

    await targetDb.transactions.put(record);
    return record;
  });
}

/**
 * Safely soft-deletes a business transaction. Blocks deletion when linked to a
 * party payment, inventory purchase, or inventory sale to preserve ledger integrity.
 */
export async function safeDeleteBusinessTransaction(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  txSyncId: string
): Promise<DeleteTransactionResult> {
  return runWrite(manager, db, async (targetDb) => {
    const link = await findCashTransactionLink(targetDb, txSyncId);
    if (link) {
      return { status: 'BLOCKED_LINKED', link };
    }
    const deleted = await manager.softDeleteTransaction(targetDb, txSyncId);
    if (!deleted) {
      return { status: 'NOT_FOUND' };
    }
    return { status: 'DELETED', deletedSyncId: deleted };
  });
}
