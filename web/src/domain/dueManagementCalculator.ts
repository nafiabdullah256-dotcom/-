import type {
  LocalPartyTransaction,
  PartyEntryType,
  PartyType,
} from '../types/sync';
import {
  addDaysLocal,
  localDateKey,
  normalizeDigits,
  normalizeForSearch,
  startOfDayMillis,
  toSafeInteger,
} from './currency';
import type { PartyViewRecord } from './partyBalanceCalculator';

export type DueStatus = 'UNPAID' | 'PARTIAL' | 'PAID';
export type DuePartyScope = 'ALL' | 'CUSTOMER' | 'SUPPLIER';
export type DueStatusFilter = 'ALL' | 'UNPAID' | 'PARTIAL' | 'PAID' | 'OVERDUE';
export type DueDateFilter = 'ALL' | 'OVERDUE' | 'TODAY' | 'NEXT_7_DAYS' | 'THIS_MONTH';

export interface DueItem {
  entrySyncId: string;
  partySyncId: string;
  partyName: string;
  partyPhone: string;
  partyType: PartyType;
  entryType: PartyEntryType;
  originalAmountPaisa: number;
  paidAmountPaisa: number;
  remainingPaisa: number;
  status: DueStatus;
  createdDateMillis: number;
  dueDateEpochMillis?: number;
  isOverdue: boolean;
  daysOverdue: number;
  note: string;
}

export interface PartyOutstandingReportRow {
  partySyncId: string;
  partyName: string;
  partyPhone: string;
  partyType: PartyType;
  totalBilledPaisa: number;
  totalPaidPaisa: number;
  outstandingPaisa: number;
  overduePaisa: number;
  openItemCount: number;
  overdueItemCount: number;
  earliestOpenDueDateMillis: number | null;
  status: DueStatus;
}

export interface DateDueSummaryRow {
  dateKey: string;
  dateEpochMillis: number | null;
  receivableRemainingPaisa: number;
  payableRemainingPaisa: number;
  totalOriginalPaisa: number;
  totalRemainingPaisa: number;
  itemCount: number;
  overdueCount: number;
  isOverdue: boolean;
}

export interface DueDashboardSummary {
  totalCustomerReceivablesPaisa: number;
  totalSupplierPayablesPaisa: number;
  totalOverduePaisa: number;
  overdueReceivablesPaisa: number;
  overduePayablesPaisa: number;
  overdueCount: number;
  unpaidCount: number;
  partialCount: number;
  paidCount: number;
}

export interface DueOverview {
  summary: DueDashboardSummary;
  items: DueItem[];
  customerReport: PartyOutstandingReportRow[];
  supplierReport: PartyOutstandingReportRow[];
  dateSummary: DateDueSummaryRow[];
}

export interface DueFilterState {
  partyScope: DuePartyScope;
  statusFilter: DueStatusFilter;
  dateFilter: DueDateFilter;
  searchQuery: string;
}

const UNDATED_KEY = '9999-99-99';

function isMatchingDueEntry(partyType: PartyType, entryType: PartyEntryType): boolean {
  return partyType === 'CUSTOMER'
    ? entryType === 'OPENING_DUE' || entryType === 'CREDIT_SALE'
    : entryType === 'OPENING_PAYABLE' || entryType === 'CREDIT_PURCHASE';
}

function isMatchingPaymentEntry(partyType: PartyType, entryType: PartyEntryType): boolean {
  return partyType === 'CUSTOMER'
    ? entryType === 'PAYMENT_RECEIVED'
    : entryType === 'PAYMENT_MADE';
}

/**
 * FIFO payment allocation guaranteeing SUM(item.remainingPaisa) == party.outstandingBalancePaisa.
 * Mirrors Android `DueManagementCalculator.kt`.
 */
export function computeDueOverview(
  parties: readonly PartyViewRecord[],
  transactions: readonly LocalPartyTransaction[],
  nowEpochMillis = Date.now()
): DueOverview {
  const todayStart = startOfDayMillis(nowEpochMillis);
  const txByParty = new Map<string, LocalPartyTransaction[]>();
  for (const tx of transactions) {
    const list = txByParty.get(tx.partySyncId) ?? [];
    list.push(tx);
    txByParty.set(tx.partySyncId, list);
  }

  const allItems: DueItem[] = [];
  const customerReport: PartyOutstandingReportRow[] = [];
  const supplierReport: PartyOutstandingReportRow[] = [];

  for (const party of parties) {
    const entries = txByParty.get(party.syncId) ?? [];
    const dueEntries = entries
      .filter((e) => isMatchingDueEntry(party.type, e.entryType))
      .sort((a, b) =>
        a.dateEpochMillis !== b.dateEpochMillis
          ? a.dateEpochMillis - b.dateEpochMillis
          : a.syncId.localeCompare(b.syncId)
      );

    let paymentPool = entries
      .filter((e) => isMatchingPaymentEntry(party.type, e.entryType))
      .reduce((acc, tx) => acc + BigInt(tx.amountPaisa), 0n);

    const partyItems: DueItem[] = dueEntries.map((entry) => {
      const original = BigInt(entry.amountPaisa);
      const allocatedPaid =
        paymentPool >= original ? original : paymentPool > 0n ? paymentPool : 0n;
      paymentPool -= allocatedPaid;
      const remaining = original - allocatedPaid > 0n ? original - allocatedPaid : 0n;

      const paidLong = toSafeInteger(allocatedPaid, 'paidAmountPaisa');
      const remainingLong = toSafeInteger(remaining, 'remainingPaisa');
      const status: DueStatus =
        remainingLong === 0 ? 'PAID' : paidLong > 0 ? 'PARTIAL' : 'UNPAID';

      const dueMillis = entry.dueDateEpochMillis;
      const dueStart = dueMillis !== undefined ? startOfDayMillis(dueMillis) : null;
      const isOverdue = remainingLong > 0 && dueStart !== null && dueStart < todayStart;
      const daysOverdue = isOverdue && dueStart !== null
        ? Math.max(1, Math.floor((todayStart - dueStart) / 86_400_000))
        : 0;

      return {
        entrySyncId: entry.syncId,
        partySyncId: party.syncId,
        partyName: party.name,
        partyPhone: party.phone,
        partyType: party.type,
        entryType: entry.entryType,
        originalAmountPaisa: entry.amountPaisa,
        paidAmountPaisa: paidLong,
        remainingPaisa: remainingLong,
        status,
        createdDateMillis: entry.dateEpochMillis,
        dueDateEpochMillis: dueMillis,
        isOverdue,
        daysOverdue,
        note: entry.note,
      };
    });

    allItems.push(...partyItems);

    let billed = 0n;
    let paid = 0n;
    let remaining = 0n;
    let overdue = 0n;
    let openCount = 0;
    let overdueCount = 0;
    let earliestDue: number | null = null;

    for (const item of partyItems) {
      billed += BigInt(item.originalAmountPaisa);
      paid += BigInt(item.paidAmountPaisa);
      if (item.remainingPaisa > 0) {
        remaining += BigInt(item.remainingPaisa);
        openCount++;
        if (
          item.dueDateEpochMillis !== undefined &&
          (earliestDue === null || item.dueDateEpochMillis < earliestDue)
        ) {
          earliestDue = item.dueDateEpochMillis;
        }
      }
      if (item.isOverdue) {
        overdue += BigInt(item.remainingPaisa);
        overdueCount++;
      }
    }

    const rowRem = toSafeInteger(remaining, 'outstandingPaisa');
    const rowPaid = toSafeInteger(paid, 'totalPaidPaisa');
    const reportRow: PartyOutstandingReportRow = {
      partySyncId: party.syncId,
      partyName: party.name,
      partyPhone: party.phone,
      partyType: party.type,
      totalBilledPaisa: toSafeInteger(billed, 'totalBilledPaisa'),
      totalPaidPaisa: rowPaid,
      outstandingPaisa: rowRem,
      overduePaisa: toSafeInteger(overdue, 'overduePaisa'),
      openItemCount: openCount,
      overdueItemCount: overdueCount,
      earliestOpenDueDateMillis: earliestDue,
      status: rowRem === 0 ? 'PAID' : rowPaid > 0 ? 'PARTIAL' : 'UNPAID',
    };

    if (party.type === 'CUSTOMER') customerReport.push(reportRow);
    else supplierReport.push(reportRow);
  }

  allItems.sort((a, b) => {
    const paidDiff = Number(a.status === 'PAID') - Number(b.status === 'PAID');
    if (paidDiff !== 0) return paidDiff;
    const overdueDiff = Number(b.isOverdue) - Number(a.isOverdue);
    if (overdueDiff !== 0) return overdueDiff;
    const aDue = a.dueDateEpochMillis ?? Number.MAX_SAFE_INTEGER;
    const bDue = b.dueDateEpochMillis ?? Number.MAX_SAFE_INTEGER;
    if (aDue !== bDue) return aDue - bDue;
    if (a.createdDateMillis !== b.createdDateMillis) return b.createdDateMillis - a.createdDateMillis;
    return b.entrySyncId.localeCompare(a.entrySyncId);
  });

  const sortReport = (list: PartyOutstandingReportRow[]) =>
    list.sort((a, b) => {
      const ovDiff = Number(b.overduePaisa > 0) - Number(a.overduePaisa > 0);
      if (ovDiff !== 0) return ovDiff;
      if (a.outstandingPaisa !== b.outstandingPaisa) return b.outstandingPaisa - a.outstandingPaisa;
      return a.partyName.toLowerCase().localeCompare(b.partyName.toLowerCase());
    });

  let receivables = 0n;
  let payables = 0n;
  let overdueReceivables = 0n;
  let overduePayables = 0n;
  let overdueCount = 0;
  let unpaidCount = 0;
  let partialCount = 0;
  let paidCount = 0;

  for (const item of allItems) {
    const rem = BigInt(item.remainingPaisa);
    if (item.remainingPaisa > 0) {
      if (item.partyType === 'CUSTOMER') receivables += rem;
      else payables += rem;
    }
    if (item.isOverdue) {
      overdueCount++;
      if (item.partyType === 'CUSTOMER') overdueReceivables += rem;
      else overduePayables += rem;
    }
    if (item.status === 'UNPAID') unpaidCount++;
    else if (item.status === 'PARTIAL') partialCount++;
    else paidCount++;
  }

  const groupedByDate = new Map<string, DueItem[]>();
  for (const item of allItems) {
    const key =
      item.dueDateEpochMillis !== undefined
        ? localDateKey(item.dueDateEpochMillis)
        : UNDATED_KEY;
    const list = groupedByDate.get(key) ?? [];
    list.push(item);
    groupedByDate.set(key, list);
  }

  const dateSummary: DateDueSummaryRow[] = Array.from(groupedByDate.entries())
    .map(([dateKey, group]) => {
      let recRem = 0n;
      let payRem = 0n;
      let totalOrig = 0n;
      let totalRem = 0n;
      let ovCount = 0;
      let repMillis: number | null = null;
      for (const item of group) {
        totalOrig += BigInt(item.originalAmountPaisa);
        const rem = BigInt(item.remainingPaisa);
        totalRem += rem;
        if (item.partyType === 'CUSTOMER') recRem += rem;
        else payRem += rem;
        if (item.isOverdue) ovCount++;
        if (repMillis === null && item.dueDateEpochMillis !== undefined) {
          repMillis = startOfDayMillis(item.dueDateEpochMillis);
        }
      }
      return {
        dateKey,
        dateEpochMillis: repMillis,
        receivableRemainingPaisa: toSafeInteger(recRem, 'receivableRemainingPaisa'),
        payableRemainingPaisa: toSafeInteger(payRem, 'payableRemainingPaisa'),
        totalOriginalPaisa: toSafeInteger(totalOrig, 'totalOriginalPaisa'),
        totalRemainingPaisa: toSafeInteger(totalRem, 'totalRemainingPaisa'),
        itemCount: group.length,
        overdueCount: ovCount,
        isOverdue: ovCount > 0,
      };
    })
    .sort((a, b) => a.dateKey.localeCompare(b.dateKey));

  return {
    summary: {
      totalCustomerReceivablesPaisa: toSafeInteger(receivables, 'totalCustomerReceivablesPaisa'),
      totalSupplierPayablesPaisa: toSafeInteger(payables, 'totalSupplierPayablesPaisa'),
      totalOverduePaisa: toSafeInteger(overdueReceivables + overduePayables, 'totalOverduePaisa'),
      overdueReceivablesPaisa: toSafeInteger(overdueReceivables, 'overdueReceivablesPaisa'),
      overduePayablesPaisa: toSafeInteger(overduePayables, 'overduePayablesPaisa'),
      overdueCount,
      unpaidCount,
      partialCount,
      paidCount,
    },
    items: allItems,
    customerReport: sortReport(customerReport),
    supplierReport: sortReport(supplierReport),
    dateSummary,
  };
}

export function filterDueItems(
  items: readonly DueItem[],
  filter: DueFilterState,
  nowEpochMillis = Date.now()
): DueItem[] {
  const todayStart = startOfDayMillis(nowEpochMillis);
  const tomorrowStart = addDaysLocal(todayStart, 1);
  const next7End = addDaysLocal(todayStart, 8);
  const todayDate = new Date(todayStart);
  const currentYear = todayDate.getFullYear();
  const currentMonth = todayDate.getMonth();
  const query = normalizeForSearch(filter.searchQuery);

  return items.filter((item) => {
    const matchesScope =
      filter.partyScope === 'ALL' || item.partyType === filter.partyScope;

    const matchesStatus =
      filter.statusFilter === 'ALL' ||
      (filter.statusFilter === 'OVERDUE'
        ? item.isOverdue
        : item.status === filter.statusFilter);

    let matchesDate = true;
    if (filter.dateFilter === 'OVERDUE') {
      matchesDate = item.isOverdue;
    } else if (filter.dateFilter === 'TODAY') {
      const dueStart =
        item.dueDateEpochMillis !== undefined ? startOfDayMillis(item.dueDateEpochMillis) : null;
      matchesDate = dueStart !== null && dueStart >= todayStart && dueStart < tomorrowStart;
    } else if (filter.dateFilter === 'NEXT_7_DAYS') {
      const dueStart =
        item.dueDateEpochMillis !== undefined ? startOfDayMillis(item.dueDateEpochMillis) : null;
      matchesDate = dueStart !== null && dueStart >= todayStart && dueStart < next7End;
    } else if (filter.dateFilter === 'THIS_MONTH') {
      if (item.dueDateEpochMillis === undefined) {
        matchesDate = false;
      } else {
        const d = new Date(item.dueDateEpochMillis);
        matchesDate = d.getFullYear() === currentYear && d.getMonth() === currentMonth;
      }
    }

    const matchesQuery =
      !query ||
      normalizeForSearch(item.partyName).includes(query) ||
      normalizeDigits(item.partyPhone).includes(query) ||
      normalizeForSearch(item.note).includes(query);

    return matchesScope && matchesStatus && matchesDate && matchesQuery;
  });
}
