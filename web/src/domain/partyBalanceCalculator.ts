import type { LocalParty, LocalPartyTransaction, PartyType } from '../types/sync';
import { toSafeInteger } from './currency';
import { normalizePhoneDigits } from './partyValidator';

export interface PartyTotals {
  totalBilledPaisa: number;
  totalPaidPaisa: number;
  outstandingPaisa: number;
  entryCount: number;
  lastActivityMillis: number;
}

export interface PartyViewRecord extends LocalParty {
  outstandingBalancePaisa: number;
  totalBilledPaisa: number;
  totalPaidPaisa: number;
  entryCount: number;
  lastActivityMillis: number;
}

export interface PartySummary {
  totalReceivablesPaisa: number;
  totalPayablesPaisa: number;
  customerCount: number;
  supplierCount: number;
  activeReceivableCount: number;
  activePayableCount: number;
}

/**
 * Exact BigInt port of Android PartyBalanceCalculator.
 */
export function computePartyTotals(
  partyType: PartyType,
  entries: readonly LocalPartyTransaction[],
  fallbackCreatedAt = 0
): PartyTotals {
  let billed = 0n;
  let paid = 0n;
  let lastActivity = fallbackCreatedAt;

  for (const entry of entries) {
    if (entry.dateEpochMillis > lastActivity) {
      lastActivity = entry.dateEpochMillis;
    }
    const amt = BigInt(entry.amountPaisa);
    if (partyType === 'CUSTOMER') {
      if (entry.entryType === 'OPENING_DUE' || entry.entryType === 'CREDIT_SALE') {
        billed += amt;
      } else if (entry.entryType === 'PAYMENT_RECEIVED') {
        paid += amt;
      }
    } else {
      if (entry.entryType === 'OPENING_PAYABLE' || entry.entryType === 'CREDIT_PURCHASE') {
        billed += amt;
      } else if (entry.entryType === 'PAYMENT_MADE') {
        paid += amt;
      }
    }
  }

  return {
    totalBilledPaisa: toSafeInteger(billed, 'totalBilledPaisa'),
    totalPaidPaisa: toSafeInteger(paid, 'totalPaidPaisa'),
    outstandingPaisa: toSafeInteger(billed - paid, 'outstandingPaisa'),
    entryCount: entries.length,
    lastActivityMillis: lastActivity,
  };
}

export function buildPartyViewRecords(
  parties: readonly LocalParty[],
  partyTransactions: readonly LocalPartyTransaction[]
): PartyViewRecord[] {
  const txByParty = new Map<string, LocalPartyTransaction[]>();
  for (const tx of partyTransactions) {
    const list = txByParty.get(tx.partySyncId) ?? [];
    list.push(tx);
    txByParty.set(tx.partySyncId, list);
  }

  return parties
    .map((party) => {
      const entries = txByParty.get(party.syncId) ?? [];
      const totals = computePartyTotals(party.type, entries, party.createdAtMillis);
      return {
        ...party,
        outstandingBalancePaisa: totals.outstandingPaisa,
        totalBilledPaisa: totals.totalBilledPaisa,
        totalPaidPaisa: totals.totalPaidPaisa,
        entryCount: totals.entryCount,
        lastActivityMillis: totals.lastActivityMillis,
      };
    })
    .sort((a, b) => a.name.localeCompare(b.name));
}

export function computePartySummary(parties: readonly PartyViewRecord[]): PartySummary {
  let receivables = 0n;
  let payables = 0n;
  let customerCount = 0;
  let supplierCount = 0;
  let activeReceivableCount = 0;
  let activePayableCount = 0;

  for (const party of parties) {
    const balance = BigInt(party.outstandingBalancePaisa);
    if (party.type === 'CUSTOMER') {
      customerCount++;
      if (party.outstandingBalancePaisa > 0) {
        receivables += balance;
        activeReceivableCount++;
      }
    } else {
      supplierCount++;
      if (party.outstandingBalancePaisa > 0) {
        payables += balance;
        activePayableCount++;
      }
    }
  }

  return {
    totalReceivablesPaisa: toSafeInteger(receivables, 'totalReceivablesPaisa'),
    totalPayablesPaisa: toSafeInteger(payables, 'totalPayablesPaisa'),
    customerCount,
    supplierCount,
    activeReceivableCount,
    activePayableCount,
  };
}

/**
 * Matches Android PartyRepository.findDuplicateParty:
 * NFC lowercase name OR normalized phone digits (ignoring +, spaces, dashes).
 */
export function findDuplicateParty(
  existing: readonly LocalParty[],
  type: PartyType,
  name: string,
  phone: string
): LocalParty | null {
  const normName = name.trim().toLowerCase().normalize('NFC');
  const rawPhone = normalizePhoneDigits(phone);
  const normPhone = rawPhone.startsWith('+') ? rawPhone.slice(1) : rawPhone;

  return (
    existing.find((party) => {
      if (party.type !== type) return false;
      const existingName = party.name.trim().toLowerCase().normalize('NFC');
      const eRawPhone = normalizePhoneDigits(party.phone);
      const existingPhone = eRawPhone.startsWith('+') ? eRawPhone.slice(1) : eRawPhone;
      const nameMatch = normName.length > 0 && existingName === normName;
      const phoneMatch =
        normPhone.length > 0 && existingPhone.length > 0 && existingPhone === normPhone;
      return nameMatch || phoneMatch;
    }) ?? null
  );
}
