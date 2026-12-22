package com.example.model

import java.util.Calendar

enum class ReportTab {
    OVERVIEW,
    DAILY,
    MONTHLY,
    CUSTOMERS,
    SUPPLIERS
}

/**
 * Optional inclusive date range filter for Financial Reports.
 * Null start or end means unbounded on that side (null/null = all saved records).
 */
data class ReportDateRange(
    val startDateEpochMillis: Long? = null,
    val endDateEpochMillis: Long? = null
) {
    val isActive: Boolean
        get() = startDateEpochMillis != null || endDateEpochMillis != null
}

data class ReportFilterState(
    val activeTab: ReportTab = ReportTab.OVERVIEW,
    val dateRange: ReportDateRange = ReportDateRange(),
    val selectedDailyDateMillis: Long = System.currentTimeMillis(),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) // 0-indexed Calendar.MONTH
)

/**
 * Single transaction displayed inside Financial Reports with an explicit flag
 * marking cash-synced customer/supplier payment settlements so profit/loss
 * and cash flow are transparently reconciled without double-counting.
 */
data class ReportTransactionItem(
    val record: BusinessRecord,
    val isDebtSettlement: Boolean = false,
    val linkedPartyEntryId: Long? = null
)

/**
 * Period financial totals separating Accounting Profit/Loss from Cash Flow.
 * - Operating Income/Expense exclude cash-synced party debt settlements (and DUE memos).
 * - Cash Inflow/Outflow include ALL saved INCOME/EXPENSE rows in business_transactions.
 * - Customer Receivables and Supplier Payables reflect exact Room opening + credit - payment totals.
 */
data class FinancialReportOverview(
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val netProfitLossPaisa: Long = 0L,
    val cashInflowPaisa: Long = 0L,
    val cashOutflowPaisa: Long = 0L,
    val netCashFlowPaisa: Long = 0L,
    val syncedDueCollectionsPaisa: Long = 0L,
    val syncedSupplierPaymentsPaisa: Long = 0L,
    val partyPaymentsCollectedPaisa: Long = 0L,
    val partyPaymentsMadePaisa: Long = 0L,
    val totalCustomerReceivablesPaisa: Long = 0L,
    val totalSupplierPayablesPaisa: Long = 0L,
    // Phase 06: Perpetual Inventory & COGS integration
    val costOfGoodsSoldPaisa: Long = 0L,
    val grossProfitPaisa: Long = 0L,
    val creditInventorySalesRevenuePaisa: Long = 0L,
    val inventoryPurchasesCashOutflowPaisa: Long = 0L,
    val inventoryValuationPaisa: Long = 0L,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0,
    val settlementCount: Int = 0,
    val totalCashRecordCount: Int = 0,
    val isFilteredByRange: Boolean = false
)

data class DailyBreakdownRow(
    val dateKey: String,
    val dateEpochMillis: Long,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val netPaisa: Long,
    val entryCount: Int
)

data class DailyReportSummary(
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val netProfitLossPaisa: Long = 0L,
    val cashInflowPaisa: Long = 0L,
    val cashOutflowPaisa: Long = 0L,
    val netCashFlowPaisa: Long = 0L,
    val syncedDueCollectionsPaisa: Long = 0L,
    val syncedSupplierPaymentsPaisa: Long = 0L,
    val transactions: List<ReportTransactionItem> = emptyList()
)

data class MonthlyReportSummary(
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH),
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val netProfitLossPaisa: Long = 0L,
    val cashInflowPaisa: Long = 0L,
    val cashOutflowPaisa: Long = 0L,
    val netCashFlowPaisa: Long = 0L,
    val syncedDueCollectionsPaisa: Long = 0L,
    val syncedSupplierPaymentsPaisa: Long = 0L,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0,
    val dailyBreakdown: List<DailyBreakdownRow> = emptyList(),
    val transactions: List<ReportTransactionItem> = emptyList()
)

data class PartyReportEntry(
    val party: PartyRecord,
    val openingBalancePaisa: Long,
    val totalCreditAddedPaisa: Long,
    val totalPaidAllTimePaisa: Long,
    val outstandingPaisa: Long,
    val periodPaymentsPaisa: Long,
    val paymentHistory: List<PartyTransaction>,
    val allPaymentsCount: Int
)

data class PartyDueReport(
    val partyType: PartyType,
    val totalOutstandingPaisa: Long = 0L,
    val totalOpeningPaisa: Long = 0L,
    val totalPaidInPeriodPaisa: Long = 0L,
    val partyCount: Int = 0,
    val activeDueCount: Int = 0,
    val entries: List<PartyReportEntry> = emptyList()
)

data class FinancialReportsBundle(
    val overview: FinancialReportOverview = FinancialReportOverview(),
    val periodTransactions: List<ReportTransactionItem> = emptyList(),
    val dailyReport: DailyReportSummary = DailyReportSummary(),
    val monthlyReport: MonthlyReportSummary = MonthlyReportSummary(),
    val customerReport: PartyDueReport = PartyDueReport(partyType = PartyType.CUSTOMER),
    val supplierReport: PartyDueReport = PartyDueReport(partyType = PartyType.SUPPLIER)
)
