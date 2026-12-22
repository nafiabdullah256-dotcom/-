import type {
  LocalInventorySale,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalTransaction,
  PartyEntryType,
  PartyType,
  TransactionType,
} from '../types/sync';
import { CATEGORY_INVENTORY_PURCHASE } from './categories';
import {
  endOfDayMillis,
  endOfMonthMillis,
  localDateKey,
  startOfDayMillis,
  startOfMonthMillis,
  toSafeInteger,
} from './currency';
import { computeLineTotalPaisa } from './inventoryCalculator';
import { computePartyTotals } from './partyBalanceCalculator';
import { isPartyOpeningEntry, isPartyPaymentEntry } from './partyValidator';

export interface ReportDateRange {
  startDateEpochMillis: number | null;
  endDateEpochMillis: number | null;
}

export interface ReportFilterState {
  dateRange: ReportDateRange;
  selectedDailyDateMillis: number;
  selectedYear: number;
  selectedMonth: number; // 0-indexed
}

export interface ReportTransactionItem {
  record: LocalTransaction;
  isDebtSettlement: boolean;
  linkedPartyEntrySyncId: string | null;
}

export interface FinancialReportOverview {
  totalIncomePaisa: number;
  totalExpensePaisa: number;
  netProfitLossPaisa: number;
  cashInflowPaisa: number;
  cashOutflowPaisa: number;
  netCashFlowPaisa: number;
  syncedDueCollectionsPaisa: number;
  syncedSupplierPaymentsPaisa: number;
  partyPaymentsCollectedPaisa: number;
  partyPaymentsMadePaisa: number;
  totalCustomerReceivablesPaisa: number;
  totalSupplierPayablesPaisa: number;
  costOfGoodsSoldPaisa: number;
  grossProfitPaisa: number;
  creditInventorySalesRevenuePaisa: number;
  inventoryPurchasesCashOutflowPaisa: number;
  inventoryValuationPaisa: number;
  incomeCount: number;
  expenseCount: number;
  settlementCount: number;
  totalCashRecordCount: number;
  isFilteredByRange: boolean;
}

export interface DailyBreakdownRow {
  dateKey: string;
  dateEpochMillis: number;
  incomePaisa: number;
  expensePaisa: number;
  netPaisa: number;
  entryCount: number;
}

export interface DailyReportSummary {
  dateEpochMillis: number;
  totalIncomePaisa: number;
  totalExpensePaisa: number;
  netProfitLossPaisa: number;
  cashInflowPaisa: number;
  cashOutflowPaisa: number;
  netCashFlowPaisa: number;
  syncedDueCollectionsPaisa: number;
  syncedSupplierPaymentsPaisa: number;
  transactions: ReportTransactionItem[];
}

export interface MonthlyReportSummary {
  year: number;
  month: number;
  totalIncomePaisa: number;
  totalExpensePaisa: number;
  netProfitLossPaisa: number;
  cashInflowPaisa: number;
  cashOutflowPaisa: number;
  netCashFlowPaisa: number;
  syncedDueCollectionsPaisa: number;
  syncedSupplierPaymentsPaisa: number;
  incomeCount: number;
  expenseCount: number;
  dailyBreakdown: DailyBreakdownRow[];
  transactions: ReportTransactionItem[];
}

export interface PartyReportEntry {
  party: LocalParty;
  openingBalancePaisa: number;
  totalCreditAddedPaisa: number;
  totalPaidAllTimePaisa: number;
  outstandingPaisa: number;
  periodPaymentsPaisa: number;
  paymentHistory: LocalPartyTransaction[];
  allPaymentsCount: number;
}

export interface PartyDueReport {
  partyType: PartyType;
  totalOutstandingPaisa: number;
  totalOpeningPaisa: number;
  totalPaidInPeriodPaisa: number;
  partyCount: number;
  activeDueCount: number;
  entries: PartyReportEntry[];
}

export interface FinancialReportsBundle {
  overview: FinancialReportOverview;
  periodTransactions: ReportTransactionItem[];
  dailyReport: DailyReportSummary;
  monthlyReport: MonthlyReportSummary;
  customerReport: PartyDueReport;
  supplierReport: PartyDueReport;
}

interface PeriodAggregates {
  operatingIncome: bigint;
  operatingExpense: bigint;
  cashInflow: bigint;
  cashOutflow: bigint;
  syncedDueCollections: bigint;
  syncedSupplierPayments: bigint;
  inventoryPurchasesOutflow: bigint;
  incomeCount: number;
  expenseCount: number;
  settlementCount: number;
  totalCashRecordCount: number;
}

function isMatchingSettlement(txType: TransactionType, entryType: PartyEntryType): boolean {
  return (
    (txType === 'INCOME' && entryType === 'PAYMENT_RECEIVED') ||
    (txType === 'EXPENSE' && entryType === 'PAYMENT_MADE')
  );
}

export function normalizeDateRange(range: ReportDateRange): ReportDateRange {
  const rawStart =
    range.startDateEpochMillis !== null ? startOfDayMillis(range.startDateEpochMillis) : null;
  const rawEnd =
    range.endDateEpochMillis !== null ? endOfDayMillis(range.endDateEpochMillis) : null;
  if (rawStart !== null && rawEnd !== null && rawStart > rawEnd) {
    return {
      startDateEpochMillis: startOfDayMillis(rawEnd),
      endDateEpochMillis: endOfDayMillis(rawStart),
    };
  }
  return { startDateEpochMillis: rawStart, endDateEpochMillis: rawEnd };
}

function isInRange(epochMillis: number, range: ReportDateRange): boolean {
  const afterStart =
    range.startDateEpochMillis === null || epochMillis >= range.startDateEpochMillis;
  const beforeEnd =
    range.endDateEpochMillis === null || epochMillis <= range.endDateEpochMillis;
  return afterStart && beforeEnd;
}

function aggregateItems(items: readonly ReportTransactionItem[]): PeriodAggregates {
  let operatingIncome = 0n;
  let operatingExpense = 0n;
  let cashInflow = 0n;
  let cashOutflow = 0n;
  let syncedDueCollections = 0n;
  let syncedSupplierPayments = 0n;
  let inventoryPurchasesOutflow = 0n;
  let incomeCount = 0;
  let expenseCount = 0;
  let settlementCount = 0;

  for (const item of items) {
    const amount = BigInt(item.record.amountPaisa);
    if (item.record.type === 'INCOME') {
      cashInflow += amount;
      if (item.isDebtSettlement) {
        syncedDueCollections += amount;
        settlementCount++;
      } else {
        operatingIncome += amount;
        incomeCount++;
      }
    } else if (item.record.type === 'EXPENSE') {
      cashOutflow += amount;
      if (item.isDebtSettlement) {
        syncedSupplierPayments += amount;
        settlementCount++;
      } else if (item.record.categoryKey === CATEGORY_INVENTORY_PURCHASE) {
        // Unsold stock purchase is an Inventory Asset (cash outflow only).
        inventoryPurchasesOutflow += amount;
      } else {
        operatingExpense += amount;
        expenseCount++;
      }
    }
  }

  return {
    operatingIncome,
    operatingExpense,
    cashInflow,
    cashOutflow,
    syncedDueCollections,
    syncedSupplierPayments,
    inventoryPurchasesOutflow,
    incomeCount,
    expenseCount,
    settlementCount,
    totalCashRecordCount: items.length,
  };
}

function buildPartyDueReport(
  partyType: PartyType,
  parties: readonly LocalParty[],
  txByParty: Map<string, LocalPartyTransaction[]>,
  dateRange: ReportDateRange
): PartyDueReport {
  const matching = parties.filter((p) => p.type === partyType);
  let totalOutstanding = 0n;
  let totalOpening = 0n;
  let totalPaidInPeriod = 0n;
  let activeDueCount = 0;

  const entries: PartyReportEntry[] = matching
    .map((party) => {
      const allTx = txByParty.get(party.syncId) ?? [];
      const totals = computePartyTotals(partyType, allTx, party.createdAtMillis);
      const openingEntries = allTx.filter((t) => isPartyOpeningEntry(t.entryType));
      const openingPaisa =
        openingEntries.length > 0
          ? toSafeInteger(
              openingEntries.reduce((acc, t) => acc + BigInt(t.amountPaisa), 0n),
              'openingPaisa'
            )
          : party.openingBalancePaisa;

      const creditAdded = allTx
        .filter(
          (t) =>
            (partyType === 'CUSTOMER' && t.entryType === 'CREDIT_SALE') ||
            (partyType === 'SUPPLIER' && t.entryType === 'CREDIT_PURCHASE')
        )
        .reduce((acc, t) => acc + BigInt(t.amountPaisa), 0n);

      const allPayments = allTx
        .filter(
          (t) =>
            (partyType === 'CUSTOMER' && t.entryType === 'PAYMENT_RECEIVED') ||
            (partyType === 'SUPPLIER' && t.entryType === 'PAYMENT_MADE')
        )
        .sort((a, b) =>
          a.dateEpochMillis !== b.dateEpochMillis
            ? b.dateEpochMillis - a.dateEpochMillis
            : b.syncId.localeCompare(a.syncId)
        );

      const filteredPayments = allPayments.filter((p) => isInRange(p.dateEpochMillis, dateRange));
      const periodPaid = filteredPayments.reduce((acc, p) => acc + BigInt(p.amountPaisa), 0n);

      const exactOutstanding = Math.max(0, totals.outstandingPaisa);
      if (exactOutstanding > 0) {
        totalOutstanding += BigInt(exactOutstanding);
        activeDueCount++;
      }
      totalOpening += BigInt(openingPaisa);
      totalPaidInPeriod += periodPaid;

      return {
        party,
        openingBalancePaisa: openingPaisa,
        totalCreditAddedPaisa: toSafeInteger(creditAdded, 'totalCreditAddedPaisa'),
        totalPaidAllTimePaisa: totals.totalPaidPaisa,
        outstandingPaisa: totals.outstandingPaisa,
        periodPaymentsPaisa: toSafeInteger(periodPaid, 'periodPaymentsPaisa'),
        paymentHistory: filteredPayments,
        allPaymentsCount: allPayments.length,
      };
    })
    .sort((a, b) =>
      a.outstandingPaisa !== b.outstandingPaisa
        ? b.outstandingPaisa - a.outstandingPaisa
        : a.party.name.toLowerCase().localeCompare(b.party.name.toLowerCase())
    );

  return {
    partyType,
    totalOutstandingPaisa: toSafeInteger(totalOutstanding, 'totalOutstandingPaisa'),
    totalOpeningPaisa: toSafeInteger(totalOpening, 'totalOpeningPaisa'),
    totalPaidInPeriodPaisa: toSafeInteger(totalPaidInPeriod, 'totalPaidInPeriodPaisa'),
    partyCount: matching.length,
    activeDueCount,
    entries,
  };
}

/**
 * Exact perpetual-inventory Financial Reports Calculator mirroring Android
 * `com.example.domain.FinancialReportsCalculator`.
 */
export function computeFinancialReportsBundle(
  businessRecords: readonly LocalTransaction[],
  parties: readonly LocalParty[],
  partyTransactions: readonly LocalPartyTransaction[],
  filterState: ReportFilterState,
  inventorySales: readonly LocalInventorySale[] = [],
  products: readonly LocalProduct[] = []
): FinancialReportsBundle {
  const linkedPaymentMap = new Map<string, LocalPartyTransaction>();
  for (const pt of partyTransactions) {
    if (isPartyPaymentEntry(pt.entryType) && pt.cashTransactionSyncId) {
      linkedPaymentMap.set(pt.cashTransactionSyncId, pt);
    }
  }

  const normalizedRange = normalizeDateRange(filterState.dateRange);
  const rangeRecords = businessRecords
    .filter((r) => r.type !== 'DUE' && isInRange(r.dateEpochMillis, normalizedRange))
    .sort((a, b) =>
      a.dateEpochMillis !== b.dateEpochMillis
        ? b.dateEpochMillis - a.dateEpochMillis
        : b.syncId.localeCompare(a.syncId)
    );

  const periodItems: ReportTransactionItem[] = rangeRecords.map((record) => {
    const linked = linkedPaymentMap.get(record.syncId);
    const isSettlement =
      linked !== undefined && isMatchingSettlement(record.type, linked.entryType);
    return {
      record,
      isDebtSettlement: isSettlement,
      linkedPartyEntrySyncId: isSettlement && linked ? linked.syncId : null,
    };
  });

  const agg = aggregateItems(periodItems);
  const rangeSales = inventorySales.filter((s) => isInRange(s.dateEpochMillis, normalizedRange));
  const periodCogs = rangeSales.reduce((acc, s) => acc + BigInt(s.cogsPaisa), 0n);
  const periodCreditSalesRevenue = rangeSales
    .filter((s) => s.paymentMethod === 'CREDIT')
    .reduce((acc, s) => acc + BigInt(s.totalAmountPaisa), 0n);

  const totalRevenue = agg.operatingIncome + periodCreditSalesRevenue;
  const grossProfit = totalRevenue - periodCogs;
  const netProfitLoss = grossProfit - agg.operatingExpense;

  const inventoryValuation = products.reduce(
    (acc, p) =>
      acc + BigInt(computeLineTotalPaisa(Math.max(0, p.stockQuantityMilli), p.purchasePricePaisa)),
    0n
  );

  const txByParty = new Map<string, LocalPartyTransaction[]>();
  for (const pt of partyTransactions) {
    const list = txByParty.get(pt.partySyncId) ?? [];
    list.push(pt);
    txByParty.set(pt.partySyncId, list);
  }

  const customerReport = buildPartyDueReport('CUSTOMER', parties, txByParty, normalizedRange);
  const supplierReport = buildPartyDueReport('SUPPLIER', parties, txByParty, normalizedRange);

  const periodCustomerPayments = partyTransactions
    .filter((t) => t.entryType === 'PAYMENT_RECEIVED' && isInRange(t.dateEpochMillis, normalizedRange))
    .reduce((acc, t) => acc + BigInt(t.amountPaisa), 0n);
  const periodSupplierPayments = partyTransactions
    .filter((t) => t.entryType === 'PAYMENT_MADE' && isInRange(t.dateEpochMillis, normalizedRange))
    .reduce((acc, t) => acc + BigInt(t.amountPaisa), 0n);

  const overview: FinancialReportOverview = {
    totalIncomePaisa: toSafeInteger(totalRevenue, 'totalIncomePaisa'),
    totalExpensePaisa: toSafeInteger(agg.operatingExpense, 'totalExpensePaisa'),
    netProfitLossPaisa: toSafeInteger(netProfitLoss, 'netProfitLossPaisa'),
    cashInflowPaisa: toSafeInteger(agg.cashInflow, 'cashInflowPaisa'),
    cashOutflowPaisa: toSafeInteger(agg.cashOutflow, 'cashOutflowPaisa'),
    netCashFlowPaisa: toSafeInteger(agg.cashInflow - agg.cashOutflow, 'netCashFlowPaisa'),
    syncedDueCollectionsPaisa: toSafeInteger(agg.syncedDueCollections, 'syncedDueCollectionsPaisa'),
    syncedSupplierPaymentsPaisa: toSafeInteger(
      agg.syncedSupplierPayments,
      'syncedSupplierPaymentsPaisa'
    ),
    partyPaymentsCollectedPaisa: toSafeInteger(
      periodCustomerPayments,
      'partyPaymentsCollectedPaisa'
    ),
    partyPaymentsMadePaisa: toSafeInteger(periodSupplierPayments, 'partyPaymentsMadePaisa'),
    totalCustomerReceivablesPaisa: customerReport.totalOutstandingPaisa,
    totalSupplierPayablesPaisa: supplierReport.totalOutstandingPaisa,
    costOfGoodsSoldPaisa: toSafeInteger(periodCogs, 'costOfGoodsSoldPaisa'),
    grossProfitPaisa: toSafeInteger(grossProfit, 'grossProfitPaisa'),
    creditInventorySalesRevenuePaisa: toSafeInteger(
      periodCreditSalesRevenue,
      'creditInventorySalesRevenuePaisa'
    ),
    inventoryPurchasesCashOutflowPaisa: toSafeInteger(
      agg.inventoryPurchasesOutflow,
      'inventoryPurchasesCashOutflowPaisa'
    ),
    inventoryValuationPaisa: toSafeInteger(inventoryValuation, 'inventoryValuationPaisa'),
    incomeCount: agg.incomeCount + rangeSales.filter((s) => s.paymentMethod === 'CREDIT').length,
    expenseCount: agg.expenseCount,
    settlementCount: agg.settlementCount,
    totalCashRecordCount: agg.totalCashRecordCount,
    isFilteredByRange:
      normalizedRange.startDateEpochMillis !== null ||
      normalizedRange.endDateEpochMillis !== null,
  };

  // Daily report
  const dayStart = startOfDayMillis(filterState.selectedDailyDateMillis);
  const dayEnd = endOfDayMillis(filterState.selectedDailyDateMillis);
  const dailyItems = businessRecords
    .filter((r) => r.type !== 'DUE' && r.dateEpochMillis >= dayStart && r.dateEpochMillis <= dayEnd)
    .sort((a, b) =>
      a.dateEpochMillis !== b.dateEpochMillis
        ? b.dateEpochMillis - a.dateEpochMillis
        : b.syncId.localeCompare(a.syncId)
    )
    .map((record) => {
      const linked = linkedPaymentMap.get(record.syncId);
      const isSettlement =
        linked !== undefined && isMatchingSettlement(record.type, linked.entryType);
      return {
        record,
        isDebtSettlement: isSettlement,
        linkedPartyEntrySyncId: isSettlement && linked ? linked.syncId : null,
      };
    });
  const dayAgg = aggregateItems(dailyItems);
  const daySales = inventorySales.filter(
    (s) => s.dateEpochMillis >= dayStart && s.dateEpochMillis <= dayEnd
  );
  const dayCogs = daySales.reduce((acc, s) => acc + BigInt(s.cogsPaisa), 0n);
  const dayCreditRev = daySales
    .filter((s) => s.paymentMethod === 'CREDIT')
    .reduce((acc, s) => acc + BigInt(s.totalAmountPaisa), 0n);
  const dayTotalIncome = dayAgg.operatingIncome + dayCreditRev;

  const dailyReport: DailyReportSummary = {
    dateEpochMillis: dayStart,
    totalIncomePaisa: toSafeInteger(dayTotalIncome, 'dayTotalIncome'),
    totalExpensePaisa: toSafeInteger(dayAgg.operatingExpense, 'dayTotalExpense'),
    netProfitLossPaisa: toSafeInteger(
      dayTotalIncome - dayCogs - dayAgg.operatingExpense,
      'dayNetProfit'
    ),
    cashInflowPaisa: toSafeInteger(dayAgg.cashInflow, 'dayCashInflow'),
    cashOutflowPaisa: toSafeInteger(dayAgg.cashOutflow, 'dayCashOutflow'),
    netCashFlowPaisa: toSafeInteger(dayAgg.cashInflow - dayAgg.cashOutflow, 'dayNetCashFlow'),
    syncedDueCollectionsPaisa: toSafeInteger(
      dayAgg.syncedDueCollections,
      'daySyncedCollections'
    ),
    syncedSupplierPaymentsPaisa: toSafeInteger(
      dayAgg.syncedSupplierPayments,
      'daySyncedSupplierPayments'
    ),
    transactions: dailyItems,
  };

  // Monthly report
  const monthStart = startOfMonthMillis(filterState.selectedYear, filterState.selectedMonth);
  const monthEnd = endOfMonthMillis(filterState.selectedYear, filterState.selectedMonth);
  const monthItems = businessRecords
    .filter(
      (r) => r.type !== 'DUE' && r.dateEpochMillis >= monthStart && r.dateEpochMillis <= monthEnd
    )
    .sort((a, b) =>
      a.dateEpochMillis !== b.dateEpochMillis
        ? b.dateEpochMillis - a.dateEpochMillis
        : b.syncId.localeCompare(a.syncId)
    )
    .map((record) => {
      const linked = linkedPaymentMap.get(record.syncId);
      const isSettlement =
        linked !== undefined && isMatchingSettlement(record.type, linked.entryType);
      return {
        record,
        isDebtSettlement: isSettlement,
        linkedPartyEntrySyncId: isSettlement && linked ? linked.syncId : null,
      };
    });
  const monthAgg = aggregateItems(monthItems);
  const monthSales = inventorySales.filter(
    (s) => s.dateEpochMillis >= monthStart && s.dateEpochMillis <= monthEnd
  );
  const monthCogs = monthSales.reduce((acc, s) => acc + BigInt(s.cogsPaisa), 0n);
  const monthCreditRev = monthSales
    .filter((s) => s.paymentMethod === 'CREDIT')
    .reduce((acc, s) => acc + BigInt(s.totalAmountPaisa), 0n);
  const monthTotalIncome = monthAgg.operatingIncome + monthCreditRev;

  const itemsByDate = new Map<string, ReportTransactionItem[]>();
  for (const item of monthItems) {
    const k = localDateKey(item.record.dateEpochMillis);
    const list = itemsByDate.get(k) ?? [];
    list.push(item);
    itemsByDate.set(k, list);
  }
  const salesByDate = new Map<string, LocalInventorySale[]>();
  const creditSalesByDate = new Map<string, LocalInventorySale[]>();
  for (const s of monthSales) {
    const k = localDateKey(s.dateEpochMillis);
    const allList = salesByDate.get(k) ?? [];
    allList.push(s);
    salesByDate.set(k, allList);
    if (s.paymentMethod === 'CREDIT') {
      const cList = creditSalesByDate.get(k) ?? [];
      cList.push(s);
      creditSalesByDate.set(k, cList);
    }
  }

  const allKeys = Array.from(
    new Set([...itemsByDate.keys(), ...creditSalesByDate.keys()])
  ).sort((a, b) => b.localeCompare(a));

  const dailyBreakdown: DailyBreakdownRow[] = allKeys.map((key) => {
    const dItems = itemsByDate.get(key) ?? [];
    const dAgg = aggregateItems(dItems);
    const dSales = salesByDate.get(key) ?? [];
    const dCredit = creditSalesByDate.get(key) ?? [];
    const dCogs = dSales.reduce((acc, s) => acc + BigInt(s.cogsPaisa), 0n);
    const dCreditRev = dCredit.reduce((acc, s) => acc + BigInt(s.totalAmountPaisa), 0n);
    const repMillis =
      dItems.length > 0
        ? startOfDayMillis(dItems[0].record.dateEpochMillis)
        : startOfDayMillis(dCredit[0].dateEpochMillis);
    const inc = dAgg.operatingIncome + dCreditRev;
    return {
      dateKey: key,
      dateEpochMillis: repMillis,
      incomePaisa: toSafeInteger(inc, 'dailyIncome'),
      expensePaisa: toSafeInteger(dAgg.operatingExpense, 'dailyExpense'),
      netPaisa: toSafeInteger(inc - dCogs - dAgg.operatingExpense, 'dailyNet'),
      entryCount: dItems.length + dCredit.length,
    };
  });

  const monthlyReport: MonthlyReportSummary = {
    year: filterState.selectedYear,
    month: filterState.selectedMonth,
    totalIncomePaisa: toSafeInteger(monthTotalIncome, 'monthTotalIncome'),
    totalExpensePaisa: toSafeInteger(monthAgg.operatingExpense, 'monthTotalExpense'),
    netProfitLossPaisa: toSafeInteger(
      monthTotalIncome - monthCogs - monthAgg.operatingExpense,
      'monthNetProfit'
    ),
    cashInflowPaisa: toSafeInteger(monthAgg.cashInflow, 'monthCashInflow'),
    cashOutflowPaisa: toSafeInteger(monthAgg.cashOutflow, 'monthCashOutflow'),
    netCashFlowPaisa: toSafeInteger(
      monthAgg.cashInflow - monthAgg.cashOutflow,
      'monthNetCashFlow'
    ),
    syncedDueCollectionsPaisa: toSafeInteger(
      monthAgg.syncedDueCollections,
      'monthSyncedCollections'
    ),
    syncedSupplierPaymentsPaisa: toSafeInteger(
      monthAgg.syncedSupplierPayments,
      'monthSyncedSupplierPayments'
    ),
    incomeCount:
      monthAgg.incomeCount + monthSales.filter((s) => s.paymentMethod === 'CREDIT').length,
    expenseCount: monthAgg.expenseCount,
    dailyBreakdown,
    transactions: monthItems,
  };

  return {
    overview,
    periodTransactions: periodItems,
    dailyReport,
    monthlyReport,
    customerReport,
    supplierReport,
  };
}
