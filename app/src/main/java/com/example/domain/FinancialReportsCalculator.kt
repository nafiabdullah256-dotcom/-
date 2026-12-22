package com.example.domain

import com.example.model.BusinessCategories
import com.example.model.BusinessRecord
import com.example.model.DailyBreakdownRow
import com.example.model.DailyReportSummary
import com.example.model.FinancialReportOverview
import com.example.model.FinancialReportsBundle
import com.example.model.InventorySaleRecord
import com.example.model.MonthlyReportSummary
import com.example.model.PartyDueReport
import com.example.model.PartyEntryType
import com.example.model.PartyRecord
import com.example.model.PartyReportEntry
import com.example.model.PartyTransaction
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ProductRecord
import com.example.model.ReportDateRange
import com.example.model.ReportFilterState
import com.example.model.ReportTransactionItem
import com.example.model.TransactionType
import java.math.BigDecimal
import java.util.Calendar

/**
 * Computes Phase 05 Financial Reports strictly from Room-backed business_transactions,
 * parties, and party_transactions using exact BigDecimal/paisa arithmetic.
 *
 * Key accounting rules:
 * 1. Zero duplicate counting: cash-synced customer/supplier payments linked via
 *    PartyTransaction.cashTransactionId are tracked in Cash Flow (cashInflow/cashOutflow)
 *    but EXCLUDED from Operating Income/Expense & Net Profit/Loss because they settle
 *    an existing receivable/payable rather than generating new profit or expense.
 * 2. Standalone DUE memo rows in business_transactions are excluded from both
 *    Operating Profit/Loss and Cash Flow to avoid double-counting with the Parties ledger.
 * 3. Customer Receivables and Supplier Payables are always computed from actual opening
 *    balances + credit additions - payment records via PartyBalanceCalculator.
 */
object FinancialReportsCalculator {

    private data class PeriodAggregates(
        val operatingIncome: BigDecimal,
        val operatingExpense: BigDecimal,
        val cashInflow: BigDecimal,
        val cashOutflow: BigDecimal,
        val syncedDueCollections: BigDecimal,
        val syncedSupplierPayments: BigDecimal,
        val inventoryPurchasesOutflow: BigDecimal,
        val incomeCount: Int,
        val expenseCount: Int,
        val settlementCount: Int,
        val totalCashRecordCount: Int
    )

    fun computeBundle(
        businessRecords: List<BusinessRecord>,
        parties: List<PartyRecord>,
        partyTransactions: List<PartyTransaction>,
        filterState: ReportFilterState,
        inventorySales: List<InventorySaleRecord> = emptyList(),
        products: List<ProductRecord> = emptyList()
    ): FinancialReportsBundle {
        val linkedPaymentMap: Map<Long, PartyTransaction> = partyTransactions
            .filter { it.entryType.isPayment() && it.cashTransactionId != null }
            .associateBy { it.cashTransactionId!! }

        val normalizedRange = normalizeDateRange(filterState.dateRange)

        // Filter business_transactions by selected date range (excluding DUE memos from P&L/Cash)
        val rangeRecords = businessRecords
            .filter { it.type != TransactionType.DUE && isInRange(it.dateEpochMillis, normalizedRange) }
            .sortedWith(compareByDescending<BusinessRecord> { it.dateEpochMillis }.thenByDescending { it.id })

        val periodItems = rangeRecords.map { record ->
            val linked = linkedPaymentMap[record.id]
            val isSettlement = linked != null && isMatchingSettlement(record.type, linked.entryType)
            ReportTransactionItem(
                record = record,
                isDebtSettlement = isSettlement,
                linkedPartyEntryId = if (isSettlement) linked.id else null
            )
        }

        val agg = aggregateItems(periodItems)

        // Perpetual Inventory accounting:
        // - Sales Revenue includes credit inventory sales (cash sales are already in business_transactions).
        // - COGS reduces Gross Profit & Net Profit/Loss when goods are actually SOLD.
        // - Unsold inventory purchases (categoryKey == inventory_purchase) stay as Cash Outflow / Asset, NOT Expense.
        val rangeSales = inventorySales.filter { isInRange(it.dateEpochMillis, normalizedRange) }
        val periodCogs = rangeSales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.cogsPaisa)) }
        val periodCreditSalesRevenue = rangeSales
            .filter { it.paymentMethod == PaymentMethod.CREDIT }
            .fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.totalAmountPaisa)) }
        val totalRevenue = agg.operatingIncome.add(periodCreditSalesRevenue)
        val grossProfit = totalRevenue.subtract(periodCogs)
        val netProfitLoss = grossProfit.subtract(agg.operatingExpense)
        val inventoryValuation = products.fold(BigDecimal.ZERO) { acc, p ->
            val value = InventoryCalculator.computeLineTotalPaisa(
                p.stockQuantityMilli.coerceAtLeast(0L),
                p.purchasePricePaisa
            )
            acc.add(BigDecimal.valueOf(value))
        }

        // Compute party totals cleanly using PartyBalanceCalculator from raw transactions
        val txByParty = partyTransactions.groupBy { it.partyId }
        val customerReport = buildPartyDueReport(
            partyType = PartyType.CUSTOMER,
            parties = parties,
            txByParty = txByParty,
            dateRange = normalizedRange
        )
        val supplierReport = buildPartyDueReport(
            partyType = PartyType.SUPPLIER,
            parties = parties,
            txByParty = txByParty,
            dateRange = normalizedRange
        )

        // Period party payments from party_transactions (counted once across synced + unsynced)
        val periodCustomerPayments = partyTransactions
            .filter { it.entryType == PartyEntryType.PAYMENT_RECEIVED && isInRange(it.dateEpochMillis, normalizedRange) }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(BigDecimal.valueOf(tx.amountPaisa)) }

        val periodSupplierPayments = partyTransactions
            .filter { it.entryType == PartyEntryType.PAYMENT_MADE && isInRange(it.dateEpochMillis, normalizedRange) }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(BigDecimal.valueOf(tx.amountPaisa)) }

        val overview = FinancialReportOverview(
            totalIncomePaisa = totalRevenue.longValueExact(),
            totalExpensePaisa = agg.operatingExpense.longValueExact(),
            netProfitLossPaisa = netProfitLoss.longValueExact(),
            cashInflowPaisa = agg.cashInflow.longValueExact(),
            cashOutflowPaisa = agg.cashOutflow.longValueExact(),
            netCashFlowPaisa = agg.cashInflow.subtract(agg.cashOutflow).longValueExact(),
            syncedDueCollectionsPaisa = agg.syncedDueCollections.longValueExact(),
            syncedSupplierPaymentsPaisa = agg.syncedSupplierPayments.longValueExact(),
            partyPaymentsCollectedPaisa = periodCustomerPayments.longValueExact(),
            partyPaymentsMadePaisa = periodSupplierPayments.longValueExact(),
            totalCustomerReceivablesPaisa = customerReport.totalOutstandingPaisa,
            totalSupplierPayablesPaisa = supplierReport.totalOutstandingPaisa,
            costOfGoodsSoldPaisa = periodCogs.longValueExact(),
            grossProfitPaisa = grossProfit.longValueExact(),
            creditInventorySalesRevenuePaisa = periodCreditSalesRevenue.longValueExact(),
            inventoryPurchasesCashOutflowPaisa = agg.inventoryPurchasesOutflow.longValueExact(),
            inventoryValuationPaisa = inventoryValuation.longValueExact(),
            incomeCount = agg.incomeCount + rangeSales.count { it.paymentMethod == PaymentMethod.CREDIT },
            expenseCount = agg.expenseCount,
            settlementCount = agg.settlementCount,
            totalCashRecordCount = agg.totalCashRecordCount,
            isFilteredByRange = normalizedRange.isActive
        )

        val dailyReport = computeDailyReport(
            businessRecords = businessRecords,
            linkedPaymentMap = linkedPaymentMap,
            selectedDateEpochMillis = filterState.selectedDailyDateMillis,
            inventorySales = inventorySales
        )

        val monthlyReport = computeMonthlyReport(
            businessRecords = businessRecords,
            linkedPaymentMap = linkedPaymentMap,
            year = filterState.selectedYear,
            month = filterState.selectedMonth,
            inventorySales = inventorySales
        )

        return FinancialReportsBundle(
            overview = overview,
            periodTransactions = periodItems,
            dailyReport = dailyReport,
            monthlyReport = monthlyReport,
            customerReport = customerReport,
            supplierReport = supplierReport
        )
    }

    fun computeDailyReport(
        businessRecords: List<BusinessRecord>,
        partyTransactions: List<PartyTransaction>,
        selectedDateEpochMillis: Long
    ): DailyReportSummary {
        val linkedPaymentMap = partyTransactions
            .filter { it.entryType.isPayment() && it.cashTransactionId != null }
            .associateBy { it.cashTransactionId!! }
        return computeDailyReport(businessRecords, linkedPaymentMap, selectedDateEpochMillis)
    }

    private fun computeDailyReport(
        businessRecords: List<BusinessRecord>,
        linkedPaymentMap: Map<Long, PartyTransaction>,
        selectedDateEpochMillis: Long,
        inventorySales: List<InventorySaleRecord> = emptyList()
    ): DailyReportSummary {
        val dayStart = startOfDayMillis(selectedDateEpochMillis)
        val dayEnd = endOfDayMillis(selectedDateEpochMillis)

        val items = businessRecords
            .filter {
                it.type != TransactionType.DUE &&
                    it.dateEpochMillis in dayStart..dayEnd
            }
            .sortedWith(compareByDescending<BusinessRecord> { it.dateEpochMillis }.thenByDescending { it.id })
            .map { record ->
                val linked = linkedPaymentMap[record.id]
                val isSettlement = linked != null && isMatchingSettlement(record.type, linked.entryType)
                ReportTransactionItem(
                    record = record,
                    isDebtSettlement = isSettlement,
                    linkedPartyEntryId = if (isSettlement) linked.id else null
                )
            }

        val agg = aggregateItems(items)
        val daySales = inventorySales.filter { it.dateEpochMillis in dayStart..dayEnd }
        val dayCogs = daySales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.cogsPaisa)) }
        val dayCreditRev = daySales
            .filter { it.paymentMethod == PaymentMethod.CREDIT }
            .fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.totalAmountPaisa)) }
        val dayTotalIncome = agg.operatingIncome.add(dayCreditRev)
        val dayNet = dayTotalIncome.subtract(dayCogs).subtract(agg.operatingExpense)

        return DailyReportSummary(
            dateEpochMillis = dayStart,
            totalIncomePaisa = dayTotalIncome.longValueExact(),
            totalExpensePaisa = agg.operatingExpense.longValueExact(),
            netProfitLossPaisa = dayNet.longValueExact(),
            cashInflowPaisa = agg.cashInflow.longValueExact(),
            cashOutflowPaisa = agg.cashOutflow.longValueExact(),
            netCashFlowPaisa = agg.cashInflow.subtract(agg.cashOutflow).longValueExact(),
            syncedDueCollectionsPaisa = agg.syncedDueCollections.longValueExact(),
            syncedSupplierPaymentsPaisa = agg.syncedSupplierPayments.longValueExact(),
            transactions = items
        )
    }

    fun computeMonthlyReport(
        businessRecords: List<BusinessRecord>,
        partyTransactions: List<PartyTransaction>,
        year: Int,
        month: Int
    ): MonthlyReportSummary {
        val linkedPaymentMap = partyTransactions
            .filter { it.entryType.isPayment() && it.cashTransactionId != null }
            .associateBy { it.cashTransactionId!! }
        return computeMonthlyReport(businessRecords, linkedPaymentMap, year, month)
    }

    private fun computeMonthlyReport(
        businessRecords: List<BusinessRecord>,
        linkedPaymentMap: Map<Long, PartyTransaction>,
        year: Int,
        month: Int,
        inventorySales: List<InventorySaleRecord> = emptyList()
    ): MonthlyReportSummary {
        val monthStart = startOfMonthMillis(year, month)
        val monthEnd = endOfMonthMillis(year, month)

        val items = businessRecords
            .filter {
                it.type != TransactionType.DUE &&
                    it.dateEpochMillis in monthStart..monthEnd
            }
            .sortedWith(compareByDescending<BusinessRecord> { it.dateEpochMillis }.thenByDescending { it.id })
            .map { record ->
                val linked = linkedPaymentMap[record.id]
                val isSettlement = linked != null && isMatchingSettlement(record.type, linked.entryType)
                ReportTransactionItem(
                    record = record,
                    isDebtSettlement = isSettlement,
                    linkedPartyEntryId = if (isSettlement) linked.id else null
                )
            }

        val agg = aggregateItems(items)
        val monthSales = inventorySales.filter { it.dateEpochMillis in monthStart..monthEnd }
        val monthCogs = monthSales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.cogsPaisa)) }
        val monthCreditRev = monthSales
            .filter { it.paymentMethod == PaymentMethod.CREDIT }
            .fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.totalAmountPaisa)) }
        val monthTotalIncome = agg.operatingIncome.add(monthCreditRev)
        val monthNet = monthTotalIncome.subtract(monthCogs).subtract(agg.operatingExpense)

        val itemsByDate = items.groupBy { dateKey(it.record.dateEpochMillis) }
        val creditSalesByDate = monthSales
            .filter { it.paymentMethod == PaymentMethod.CREDIT }
            .groupBy { dateKey(it.dateEpochMillis) }
        val salesByDate = monthSales.groupBy { dateKey(it.dateEpochMillis) }
        val allDateKeys = (itemsByDate.keys + creditSalesByDate.keys).sortedDescending()

        val dailyRows = allDateKeys.map { key ->
            val dayItems = itemsByDate[key].orEmpty()
            val dayAgg = aggregateItems(dayItems)
            val daySales = salesByDate[key].orEmpty()
            val dayCogs = daySales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.cogsPaisa)) }
            val dayCreditSales = creditSalesByDate[key].orEmpty()
            val dayCreditRev = dayCreditSales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.totalAmountPaisa)) }
            val repMillis = when {
                dayItems.isNotEmpty() -> startOfDayMillis(dayItems.first().record.dateEpochMillis)
                else -> startOfDayMillis(dayCreditSales.first().dateEpochMillis)
            }
            val inc = dayAgg.operatingIncome.add(dayCreditRev)
            DailyBreakdownRow(
                dateKey = key,
                dateEpochMillis = repMillis,
                incomePaisa = inc.longValueExact(),
                expensePaisa = dayAgg.operatingExpense.longValueExact(),
                netPaisa = inc.subtract(dayCogs).subtract(dayAgg.operatingExpense).longValueExact(),
                entryCount = dayItems.size + dayCreditSales.size
            )
        }

        return MonthlyReportSummary(
            year = year,
            month = month,
            totalIncomePaisa = monthTotalIncome.longValueExact(),
            totalExpensePaisa = agg.operatingExpense.longValueExact(),
            netProfitLossPaisa = monthNet.longValueExact(),
            cashInflowPaisa = agg.cashInflow.longValueExact(),
            cashOutflowPaisa = agg.cashOutflow.longValueExact(),
            netCashFlowPaisa = agg.cashInflow.subtract(agg.cashOutflow).longValueExact(),
            syncedDueCollectionsPaisa = agg.syncedDueCollections.longValueExact(),
            syncedSupplierPaymentsPaisa = agg.syncedSupplierPayments.longValueExact(),
            incomeCount = agg.incomeCount + monthSales.count { it.paymentMethod == PaymentMethod.CREDIT },
            expenseCount = agg.expenseCount,
            dailyBreakdown = dailyRows,
            transactions = items
        )
    }

    private fun buildPartyDueReport(
        partyType: PartyType,
        parties: List<PartyRecord>,
        txByParty: Map<Long, List<PartyTransaction>>,
        dateRange: ReportDateRange
    ): PartyDueReport {
        val matchingParties = parties.filter { it.type == partyType }
        var totalOutstanding = BigDecimal.ZERO
        var totalOpening = BigDecimal.ZERO
        var totalPaidInPeriod = BigDecimal.ZERO
        var activeDueCount = 0

        val entries = matchingParties.map { party ->
            val allTx = txByParty[party.id].orEmpty()
            val totals = PartyBalanceCalculator.computePartyTotals(
                partyType = partyType,
                entries = allTx,
                fallbackCreatedAt = party.createdAt
            )
            val openingFromEntries = allTx
                .filter { it.entryType.isOpening() }
                .fold(BigDecimal.ZERO) { acc, tx -> acc.add(BigDecimal.valueOf(tx.amountPaisa)) }
            val openingPaisa = if (allTx.any { it.entryType.isOpening() }) {
                openingFromEntries.longValueExact()
            } else {
                party.openingBalancePaisa
            }
            val creditAdded = allTx
                .filter {
                    (partyType == PartyType.CUSTOMER && it.entryType == PartyEntryType.CREDIT_SALE) ||
                        (partyType == PartyType.SUPPLIER && it.entryType == PartyEntryType.CREDIT_PURCHASE)
                }
                .fold(BigDecimal.ZERO) { acc, tx -> acc.add(BigDecimal.valueOf(tx.amountPaisa)) }

            val allPayments = allTx
                .filter {
                    (partyType == PartyType.CUSTOMER && it.entryType == PartyEntryType.PAYMENT_RECEIVED) ||
                        (partyType == PartyType.SUPPLIER && it.entryType == PartyEntryType.PAYMENT_MADE)
                }
                .sortedWith(compareByDescending<PartyTransaction> { it.dateEpochMillis }.thenByDescending { it.id })

            val filteredPayments = allPayments.filter { isInRange(it.dateEpochMillis, dateRange) }
            val periodPaid = filteredPayments.fold(BigDecimal.ZERO) { acc, tx ->
                acc.add(BigDecimal.valueOf(tx.amountPaisa))
            }

            // Reconcile exact outstanding from opening + credit - all payments
            val exactOutstanding = totals.outstandingPaisa.coerceAtLeast(0L)
            if (exactOutstanding > 0L) {
                totalOutstanding = totalOutstanding.add(BigDecimal.valueOf(exactOutstanding))
                activeDueCount++
            }
            totalOpening = totalOpening.add(BigDecimal.valueOf(openingPaisa))
            totalPaidInPeriod = totalPaidInPeriod.add(periodPaid)

            PartyReportEntry(
                party = party.copy(
                    totalBilledPaisa = totals.totalBilledPaisa,
                    totalPaidPaisa = totals.totalPaidPaisa,
                    outstandingBalancePaisa = totals.outstandingPaisa
                ),
                openingBalancePaisa = openingPaisa,
                totalCreditAddedPaisa = creditAdded.longValueExact(),
                totalPaidAllTimePaisa = totals.totalPaidPaisa,
                outstandingPaisa = totals.outstandingPaisa,
                periodPaymentsPaisa = periodPaid.longValueExact(),
                paymentHistory = filteredPayments,
                allPaymentsCount = allPayments.size
            )
        }.sortedWith(
            compareByDescending<PartyReportEntry> { it.outstandingPaisa }
                .thenBy { it.party.name.lowercase() }
        )

        return PartyDueReport(
            partyType = partyType,
            totalOutstandingPaisa = totalOutstanding.longValueExact(),
            totalOpeningPaisa = totalOpening.longValueExact(),
            totalPaidInPeriodPaisa = totalPaidInPeriod.longValueExact(),
            partyCount = matchingParties.size,
            activeDueCount = activeDueCount,
            entries = entries
        )
    }

    private fun aggregateItems(items: List<ReportTransactionItem>): PeriodAggregates {
        var operatingIncome = BigDecimal.ZERO
        var operatingExpense = BigDecimal.ZERO
        var cashInflow = BigDecimal.ZERO
        var cashOutflow = BigDecimal.ZERO
        var syncedDueCollections = BigDecimal.ZERO
        var syncedSupplierPayments = BigDecimal.ZERO
        var inventoryPurchasesOutflow = BigDecimal.ZERO
        var incomeCount = 0
        var expenseCount = 0
        var settlementCount = 0

        for (item in items) {
            val amount = BigDecimal.valueOf(item.record.amountPaisa)
            when (item.record.type) {
                TransactionType.INCOME -> {
                    cashInflow = cashInflow.add(amount)
                    if (item.isDebtSettlement) {
                        syncedDueCollections = syncedDueCollections.add(amount)
                        settlementCount++
                    } else {
                        operatingIncome = operatingIncome.add(amount)
                        incomeCount++
                    }
                }
                TransactionType.EXPENSE -> {
                    cashOutflow = cashOutflow.add(amount)
                    when {
                        item.isDebtSettlement -> {
                            syncedSupplierPayments = syncedSupplierPayments.add(amount)
                            settlementCount++
                        }
                        item.record.categoryKey == BusinessCategories.CATEGORY_INVENTORY_PURCHASE -> {
                            // Unsold stock purchase is an Inventory Asset (cash outflow only).
                            // Its cost enters P&L solely as COGS when units are sold.
                            inventoryPurchasesOutflow = inventoryPurchasesOutflow.add(amount)
                        }
                        else -> {
                            operatingExpense = operatingExpense.add(amount)
                            expenseCount++
                        }
                    }
                }
                TransactionType.DUE -> Unit
            }
        }

        return PeriodAggregates(
            operatingIncome = operatingIncome,
            operatingExpense = operatingExpense,
            cashInflow = cashInflow,
            cashOutflow = cashOutflow,
            syncedDueCollections = syncedDueCollections,
            syncedSupplierPayments = syncedSupplierPayments,
            inventoryPurchasesOutflow = inventoryPurchasesOutflow,
            incomeCount = incomeCount,
            expenseCount = expenseCount,
            settlementCount = settlementCount,
            totalCashRecordCount = items.size
        )
    }

    private fun isMatchingSettlement(txType: TransactionType, entryType: PartyEntryType): Boolean {
        return (txType == TransactionType.INCOME && entryType == PartyEntryType.PAYMENT_RECEIVED) ||
            (txType == TransactionType.EXPENSE && entryType == PartyEntryType.PAYMENT_MADE)
    }

    fun normalizeDateRange(range: ReportDateRange): ReportDateRange {
        val rawStart = range.startDateEpochMillis?.let { startOfDayMillis(it) }
        val rawEnd = range.endDateEpochMillis?.let { endOfDayMillis(it) }
        return if (rawStart != null && rawEnd != null && rawStart > rawEnd) {
            ReportDateRange(
                startDateEpochMillis = startOfDayMillis(rawEnd),
                endDateEpochMillis = endOfDayMillis(rawStart)
            )
        } else {
            ReportDateRange(startDateEpochMillis = rawStart, endDateEpochMillis = rawEnd)
        }
    }

    private fun isInRange(epochMillis: Long, range: ReportDateRange): Boolean {
        val afterStart = range.startDateEpochMillis == null || epochMillis >= range.startDateEpochMillis
        val beforeEnd = range.endDateEpochMillis == null || epochMillis <= range.endDateEpochMillis
        return afterStart && beforeEnd
    }

    fun startOfDayMillis(epochMillis: Long): Long = DueManagementCalculator.startOfDayMillis(epochMillis)

    fun endOfDayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun startOfMonthMillis(year: Int, month: Int): Long {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfMonthMillis(year: Int, month: Int): Long {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month, 1, 23, 59, 59)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun shiftDay(epochMillis: Long, deltaDays: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDayMillis(epochMillis)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return cal.timeInMillis
    }

    private fun dateKey(epochMillis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        val year = cal.get(Calendar.YEAR)
        val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$year-$month-$day"
    }
}
