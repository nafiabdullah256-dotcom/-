package com.example

import com.example.domain.FinancialReportsCalculator
import com.example.model.BusinessRecord
import com.example.model.PartyEntryType
import com.example.model.PartyRecord
import com.example.model.PartyTransaction
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ReportDateRange
import com.example.model.ReportFilterState
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FinancialReportsCalculatorTest {

    private fun dateMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, hour, 0, 0)
        }.timeInMillis
    }

    @Test
    fun emptyDatabase_returnsZeroesSafely() {
        val bundle = FinancialReportsCalculator.computeBundle(
            businessRecords = emptyList(),
            parties = emptyList(),
            partyTransactions = emptyList(),
            filterState = ReportFilterState(
                selectedDailyDateMillis = dateMillis(2026, Calendar.DECEMBER, 15),
                selectedYear = 2026,
                selectedMonth = Calendar.DECEMBER
            )
        )

        assertEquals(0L, bundle.overview.totalIncomePaisa)
        assertEquals(0L, bundle.overview.totalExpensePaisa)
        assertEquals(0L, bundle.overview.netProfitLossPaisa)
        assertEquals(0L, bundle.overview.cashInflowPaisa)
        assertEquals(0L, bundle.overview.cashOutflowPaisa)
        assertEquals(0L, bundle.overview.netCashFlowPaisa)
        assertEquals(0L, bundle.overview.totalCustomerReceivablesPaisa)
        assertEquals(0L, bundle.overview.totalSupplierPayablesPaisa)
        assertTrue(bundle.periodTransactions.isEmpty())
        assertTrue(bundle.dailyReport.transactions.isEmpty())
        assertTrue(bundle.monthlyReport.dailyBreakdown.isEmpty())
        assertTrue(bundle.customerReport.entries.isEmpty())
        assertTrue(bundle.supplierReport.entries.isEmpty())
    }

    @Test
    fun syncedCustomerAndSupplierPayments_affectCashFlowButNotOperatingProfit() {
        val day1 = dateMillis(2026, Calendar.DECEMBER, 10)
        val day2 = dateMillis(2026, Calendar.DECEMBER, 12)

        val records = listOf(
            // Operating sale: ৳ 10,000
            BusinessRecord(
                id = 1L,
                type = TransactionType.INCOME,
                amountPaisa = 1_000_000L,
                categoryKey = "sales",
                dateEpochMillis = day1,
                description = "Cash sales"
            ),
            // Operating expense: ৳ 4,000
            BusinessRecord(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaisa = 400_000L,
                categoryKey = "rent",
                dateEpochMillis = day1,
                description = "Shop rent"
            ),
            // Cash-synced customer payment: ৳ 2,500 (linked to partyTx id 102)
            BusinessRecord(
                id = 3L,
                type = TransactionType.INCOME,
                amountPaisa = 250_000L,
                categoryKey = "due_collection",
                dateEpochMillis = day2,
                description = "Karim — Due Collection",
                paymentMethod = PaymentMethod.CASH
            ),
            // Cash-synced supplier payment: ৳ 1,500 (linked to partyTx id 202)
            BusinessRecord(
                id = 4L,
                type = TransactionType.EXPENSE,
                amountPaisa = 150_000L,
                categoryKey = "purchase",
                dateEpochMillis = day2,
                description = "Wholesale — Payment",
                paymentMethod = PaymentMethod.CASH
            ),
            // Legacy standalone DUE memo: must NOT affect Profit/Loss or Cash Flow
            BusinessRecord(
                id = 5L,
                type = TransactionType.DUE,
                amountPaisa = 900_000L,
                categoryKey = "receivable",
                dateEpochMillis = day2,
                description = "Memo due",
                paymentMethod = PaymentMethod.CREDIT
            )
        )

        val customer = PartyRecord(id = 10L, type = PartyType.CUSTOMER, name = "করিম স্টোর", phone = "01711", openingBalancePaisa = 500_000L)
        val supplier = PartyRecord(id = 20L, type = PartyType.SUPPLIER, name = "নিউ মার্কেট হোলসেল", phone = "01811", openingBalancePaisa = 300_000L)

        val partyTx = listOf(
            PartyTransaction(id = 101L, partyId = 10L, entryType = PartyEntryType.OPENING_DUE, amountPaisa = 500_000L, dateEpochMillis = day1),
            PartyTransaction(id = 102L, partyId = 10L, entryType = PartyEntryType.PAYMENT_RECEIVED, amountPaisa = 250_000L, dateEpochMillis = day2, cashTransactionId = 3L),
            PartyTransaction(id = 201L, partyId = 20L, entryType = PartyEntryType.OPENING_PAYABLE, amountPaisa = 300_000L, dateEpochMillis = day1),
            PartyTransaction(id = 202L, partyId = 20L, entryType = PartyEntryType.PAYMENT_MADE, amountPaisa = 150_000L, dateEpochMillis = day2, cashTransactionId = 4L)
        )

        val bundle = FinancialReportsCalculator.computeBundle(
            businessRecords = records,
            parties = listOf(customer, supplier),
            partyTransactions = partyTx,
            filterState = ReportFilterState(
                selectedDailyDateMillis = day2,
                selectedYear = 2026,
                selectedMonth = Calendar.DECEMBER
            )
        )

        val ov = bundle.overview
        // Operating P&L excludes settlements & DUE memo
        assertEquals(1_000_000L, ov.totalIncomePaisa)
        assertEquals(400_000L, ov.totalExpensePaisa)
        assertEquals(600_000L, ov.netProfitLossPaisa)
        assertEquals(1, ov.incomeCount)
        assertEquals(1, ov.expenseCount)
        assertEquals(2, ov.settlementCount)

        // Cash Flow includes all saved cash INCOME/EXPENSE rows (still excludes DUE memo)
        assertEquals(1_250_000L, ov.cashInflowPaisa)
        assertEquals(550_000L, ov.cashOutflowPaisa)
        assertEquals(700_000L, ov.netCashFlowPaisa)
        assertEquals(250_000L, ov.syncedDueCollectionsPaisa)
        assertEquals(150_000L, ov.syncedSupplierPaymentsPaisa)

        // Party collections/payments counted once
        assertEquals(250_000L, ov.partyPaymentsCollectedPaisa)
        assertEquals(150_000L, ov.partyPaymentsMadePaisa)

        // Exact Receivables & Payables (opening - payments)
        assertEquals(250_000L, ov.totalCustomerReceivablesPaisa)
        assertEquals(150_000L, ov.totalSupplierPayablesPaisa)

        // Settlement rows flagged in periodTransactions
        val tx3 = bundle.periodTransactions.first { it.record.id == 3L }
        assertTrue(tx3.isDebtSettlement)
        val tx1 = bundle.periodTransactions.first { it.record.id == 1L }
        assertFalse(tx1.isDebtSettlement)
    }

    @Test
    fun dailyAndMonthlyReports_filterAccuratelyAndComputeLossAndDailyBreakdown() {
        val novDay = dateMillis(2026, Calendar.NOVEMBER, 20)
        val dec5 = dateMillis(2026, Calendar.DECEMBER, 5, hour = 9)
        val dec5Evening = dateMillis(2026, Calendar.DECEMBER, 5, hour = 19)
        val dec12 = dateMillis(2026, Calendar.DECEMBER, 12)

        val records = listOf(
            BusinessRecord(1L, TransactionType.INCOME, 500_000L, "sales", novDay, "Nov sale"),
            BusinessRecord(2L, TransactionType.INCOME, 200_000L, "sales", dec5, "Dec 5 sale"),
            BusinessRecord(3L, TransactionType.EXPENSE, 350_000L, "purchase", dec5Evening, "Dec 5 stock"),
            BusinessRecord(4L, TransactionType.INCOME, 400_000L, "service", dec12, "Dec 12 service")
        )

        val daily = FinancialReportsCalculator.computeDailyReport(records, emptyList(), dec5)
        assertEquals(200_000L, daily.totalIncomePaisa)
        assertEquals(350_000L, daily.totalExpensePaisa)
        assertEquals(-150_000L, daily.netProfitLossPaisa) // Net Loss!
        assertEquals(2, daily.transactions.size)

        val monthly = FinancialReportsCalculator.computeMonthlyReport(records, emptyList(), 2026, Calendar.DECEMBER)
        assertEquals(600_000L, monthly.totalIncomePaisa)
        assertEquals(350_000L, monthly.totalExpensePaisa)
        assertEquals(250_000L, monthly.netProfitLossPaisa)
        assertEquals(2, monthly.dailyBreakdown.size)
        // Newest day first
        assertEquals("2026-12-12", monthly.dailyBreakdown[0].dateKey)
        assertEquals(400_000L, monthly.dailyBreakdown[0].netPaisa)
        assertEquals("2026-12-05", monthly.dailyBreakdown[1].dateKey)
        assertEquals(-150_000L, monthly.dailyBreakdown[1].netPaisa)

        // Cross-year month shift check
        assertEquals(2027 to Calendar.JANUARY, FinancialReportsCalculator.shiftMonth(2026, Calendar.DECEMBER, 1))
        assertEquals(2025 to Calendar.DECEMBER, FinancialReportsCalculator.shiftMonth(2026, Calendar.JANUARY, -1))
    }

    @Test
    fun dateRangeFilter_updatesTotalsAndPaymentHistoryWhilePreservingExactOutstanding() {
        val d1 = dateMillis(2026, Calendar.DECEMBER, 1)
        val d10 = dateMillis(2026, Calendar.DECEMBER, 10)
        val d20 = dateMillis(2026, Calendar.DECEMBER, 20)

        val records = listOf(
            BusinessRecord(1L, TransactionType.INCOME, 100_000L, "sales", d1, "Early"),
            BusinessRecord(2L, TransactionType.INCOME, 300_000L, "sales", d10, "Mid"),
            BusinessRecord(3L, TransactionType.EXPENSE, 120_000L, "utility", d10, "Mid exp"),
            BusinessRecord(4L, TransactionType.INCOME, 900_000L, "sales", d20, "Late")
        )

        val customer = PartyRecord(10L, PartyType.CUSTOMER, "রফিক ট্রেডার্স", "01911", openingBalancePaisa = 1_000_000L)
        val partyTx = listOf(
            PartyTransaction(1L, 10L, PartyEntryType.OPENING_DUE, 1_000_000L, d1),
            PartyTransaction(2L, 10L, PartyEntryType.CREDIT_SALE, 200_000L, d10),
            PartyTransaction(3L, 10L, PartyEntryType.PAYMENT_RECEIVED, 400_000L, d1),
            PartyTransaction(4L, 10L, PartyEntryType.PAYMENT_RECEIVED, 300_000L, d10)
        )

        // Intentionally inverted dates (d15..d5) must auto-normalize to d5..d15
        val bundle = FinancialReportsCalculator.computeBundle(
            businessRecords = records,
            parties = listOf(customer),
            partyTransactions = partyTx,
            filterState = ReportFilterState(
                dateRange = ReportDateRange(
                    startDateEpochMillis = dateMillis(2026, Calendar.DECEMBER, 15),
                    endDateEpochMillis = dateMillis(2026, Calendar.DECEMBER, 5)
                )
            )
        )

        assertTrue(bundle.overview.isFilteredByRange)
        assertEquals(300_000L, bundle.overview.totalIncomePaisa)
        assertEquals(120_000L, bundle.overview.totalExpensePaisa)
        assertEquals(180_000L, bundle.overview.netProfitLossPaisa)

        // Customer outstanding ALWAYS uses full history: 10000 + 2000 - (4000 + 3000) = 5000 (500_000 paisa)
        val cEntry = bundle.customerReport.entries.single()
        assertEquals(1_000_000L, cEntry.openingBalancePaisa)
        assertEquals(200_000L, cEntry.totalCreditAddedPaisa)
        assertEquals(700_000L, cEntry.totalPaidAllTimePaisa)
        assertEquals(500_000L, cEntry.outstandingPaisa)
        // While period payments history filters strictly to Dec 5..Dec 15
        assertEquals(300_000L, cEntry.periodPaymentsPaisa)
        assertEquals(1, cEntry.paymentHistory.size)
        assertEquals(2, cEntry.allPaymentsCount)
    }
}
