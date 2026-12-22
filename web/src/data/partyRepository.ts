import { generateReferenceCode } from '../domain/categories';
import { normalizeDigits } from '../domain/currency';
import { computePartyTotals, findDuplicateParty } from '../domain/partyBalanceCalculator';
import { isPartyPaymentEntry } from '../domain/partyValidator';
import { GUEST_DB_NAME, type HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import {
  serializePartyCreate,
  serializePartyTransactionCreate,
  serializeTransactionCreate,
} from '../sync/serializers';
import { generateSyncId, nextMonotonicEpochMillis } from '../sync/validation';
import type { WorkspaceManager } from '../sync/workspaceManager';
import type {
  LocalParty,
  LocalPartyTransaction,
  LocalTransaction,
  PartyEntryType,
  PartyType,
  PaymentMethod,
} from '../types/sync';

const DRY_SENTINELS = { serverTimestamp: () => 0, deleteField: () => undefined };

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

export interface CreatePartyParams {
  type: PartyType;
  name: string;
  phone: string;
  openingBalancePaisa: number;
  openingNote?: string;
  openingDueDateEpochMillis?: number;
}

export async function createPartyWithOpening(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: CreatePartyParams
): Promise<LocalParty> {
  return runWrite(manager, db, async (targetDb) => {
    const now = nextMonotonicEpochMillis(null);
    const party: LocalParty = {
      syncId: generateSyncId('PARTY'),
      type: params.type,
      name: params.name.trim(),
      phone: normalizeDigits(params.phone.trim()),
      openingBalancePaisa: params.openingBalancePaisa,
      createdAtMillis: now,
      updatedAtMillis: now,
    };

    serializePartyCreate('schema_check_uid', party, false, DRY_SENTINELS);

    const openingTx: LocalPartyTransaction | null =
      params.openingBalancePaisa > 0
        ? {
            syncId: generateSyncId('PARTY_TRANSACTION'),
            partySyncId: party.syncId,
            entryType: params.type === 'CUSTOMER' ? 'OPENING_DUE' : 'OPENING_PAYABLE',
            amountPaisa: params.openingBalancePaisa,
            dateEpochMillis: now,
            note: (params.openingNote ?? '').trim(),
            ...(params.openingDueDateEpochMillis !== undefined
              ? { dueDateEpochMillis: params.openingDueDateEpochMillis }
              : {}),
            createdAtMillis: now,
            updatedAtMillis: now,
          }
        : null;

    if (openingTx) {
      serializePartyTransactionCreate('schema_check_uid', openingTx, DRY_SENTINELS);
    }

    await targetDb.transaction('rw', [targetDb.parties, targetDb.partyTransactions], async () => {
      await targetDb.parties.put(party);
      if (openingTx) {
        await targetDb.partyTransactions.put(openingTx);
      }
    });

    return party;
  });
}

export type QuickCreatePartyResult =
  | { status: 'CREATED'; party: LocalParty }
  | { status: 'DUPLICATE'; existingParty: LocalParty };

export async function createQuickParty(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: { type: PartyType; name: string; phone: string }
): Promise<QuickCreatePartyResult> {
  return runWrite(manager, db, async (targetDb) => {
    const existingAll = await targetDb.parties.toArray();
    const dup = findDuplicateParty(existingAll, params.type, params.name, params.phone);
    if (dup) {
      return { status: 'DUPLICATE', existingParty: dup };
    }
    const now = nextMonotonicEpochMillis(null);
    const party: LocalParty = {
      syncId: generateSyncId('PARTY'),
      type: params.type,
      name: params.name.trim(),
      phone: normalizeDigits(params.phone.trim()),
      openingBalancePaisa: 0,
      createdAtMillis: now,
      updatedAtMillis: now,
    };
    serializePartyCreate('schema_check_uid', party, false, DRY_SENTINELS);
    await targetDb.parties.put(party);
    return { status: 'CREATED', party };
  });
}

export async function updatePartyDetails(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  partySyncId: string,
  newName: string,
  newPhone: string
): Promise<LocalParty | null> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.parties.get(partySyncId);
    if (!existing) return null;
    const updated: LocalParty = {
      ...existing,
      name: newName.trim(),
      phone: normalizeDigits(newPhone.trim()),
      updatedAtMillis: nextMonotonicEpochMillis(existing.updatedAtMillis),
    };
    serializePartyCreate('schema_check_uid', updated, false, DRY_SENTINELS);
    await targetDb.parties.put(updated);
    return updated;
  });
}

export interface AddPartyEntryParams {
  partySyncId: string;
  partyName: string;
  entryType: PartyEntryType;
  amountPaisa: number;
  dateEpochMillis: number;
  note: string;
  dueDateEpochMillis?: number;
  alsoRecordInCashLedger?: boolean;
  cashPaymentMethod?: PaymentMethod;
  cashDescription?: string;
}

export async function addPartyEntry(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: AddPartyEntryParams
): Promise<LocalPartyTransaction> {
  return runWrite(manager, db, async (targetDb) => {
    const party = await targetDb.parties.get(params.partySyncId);
    if (!party) {
      throw new Error('Party not found.');
    }

    const now = nextMonotonicEpochMillis(null);
    const shouldSyncCash =
      Boolean(params.alsoRecordInCashLedger) && isPartyPaymentEntry(params.entryType);

    let cashTx: LocalTransaction | null = null;
    if (shouldSyncCash) {
      const txType = params.entryType === 'PAYMENT_RECEIVED' ? 'INCOME' : 'EXPENSE';
      const categoryKey =
        params.entryType === 'PAYMENT_RECEIVED' ? 'due_collection' : 'purchase';
      const method =
        params.cashPaymentMethod && params.cashPaymentMethod !== 'CREDIT'
          ? params.cashPaymentMethod
          : 'CASH';
      cashTx = {
        syncId: generateSyncId('TRANSACTION'),
        type: txType,
        amountPaisa: params.amountPaisa,
        categoryKey,
        dateEpochMillis: params.dateEpochMillis,
        description: (params.cashDescription ?? params.note).trim() || party.name,
        partyName: party.name,
        paymentMethod: method,
        referenceCode: generateReferenceCode(txType),
        createdAtMillis: now,
        updatedAtMillis: now,
      };
      serializeTransactionCreate('schema_check_uid', cashTx, false, DRY_SENTINELS);
    }

    const partyTx: LocalPartyTransaction = {
      syncId: generateSyncId('PARTY_TRANSACTION'),
      partySyncId: party.syncId,
      entryType: params.entryType,
      amountPaisa: params.amountPaisa,
      dateEpochMillis: params.dateEpochMillis,
      note: params.note.trim(),
      ...(cashTx ? { cashTransactionSyncId: cashTx.syncId } : {}),
      ...(!isPartyPaymentEntry(params.entryType) && params.dueDateEpochMillis !== undefined
        ? { dueDateEpochMillis: params.dueDateEpochMillis }
        : {}),
      createdAtMillis: now,
      updatedAtMillis: now,
    };
    serializePartyTransactionCreate('schema_check_uid', partyTx, DRY_SENTINELS);

    await targetDb.transaction(
      'rw',
      [targetDb.partyTransactions, targetDb.transactions],
      async () => {
        if (cashTx) {
          await targetDb.transactions.put(cashTx);
        }
        await targetDb.partyTransactions.put(partyTx);
      }
    );

    return partyTx;
  });
}

export type DeletePartyEntryResult =
  | { status: 'DELETED'; deletedSyncIds: string[] }
  | { status: 'BLOCKED_BELOW_PAYMENTS' }
  | { status: 'NOT_FOUND' };

/**
 * Deletes a party ledger entry atomically with its linked cash transaction (if any).
 * Mirrors Android guard: blocks deleting a due/opening entry if remaining billed < total paid.
 */
export async function deletePartyEntrySafely(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  entrySyncId: string
): Promise<DeletePartyEntryResult> {
  return runWrite(manager, db, async (targetDb) => {
    const entry = await targetDb.partyTransactions.get(entrySyncId);
    if (!entry) return { status: 'NOT_FOUND' };

    if (!isPartyPaymentEntry(entry.entryType)) {
      const [party, siblingEntries] = await Promise.all([
        targetDb.parties.get(entry.partySyncId),
        targetDb.partyTransactions.where('partySyncId').equals(entry.partySyncId).toArray(),
      ]);
      if (party) {
        const totals = computePartyTotals(party.type, siblingEntries, party.createdAtMillis);
        if (BigInt(totals.totalBilledPaisa) - BigInt(entry.amountPaisa) < BigInt(totals.totalPaidPaisa)) {
          return { status: 'BLOCKED_BELOW_PAYMENTS' };
        }
      }
    }

    const result = await manager.softDeletePartyEntryWithLinkedCash(targetDb, entrySyncId);
    if (!result) return { status: 'NOT_FOUND' };
    return { status: 'DELETED', deletedSyncIds: result.deletedSyncIds };
  });
}

export async function deletePartyWithCascadeSafely(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  partySyncId: string
): Promise<string[]> {
  return runWrite(manager, db, async (targetDb) => {
    return manager.softDeletePartyWithCascadeIds(targetDb, partySyncId);
  });
}
