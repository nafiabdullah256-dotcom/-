package com.example

import com.example.domain.DueManagementCalculator
import com.example.model.DueDateFilter
import com.example.model.DueFilterState
import com.example.model.DuePartyScope
import com.example.model.DueStatus
import com.example.model.DueStatusFilter
import com.example.model.PartyEntryType
import com.example.model.PartyRecord
import com.example.model.PartyTransaction
import com.example.model.PartyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DueManagementCalculatorTest {

    private fun localMillis(year: Int, month: Int, day: Int, hour: Int = 10, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun customer(id: Long, name: String, phone: String = "0171100000$id") = PartyRecord(
        id = id,
        type = PartyType.CUSTOMER,
        name = name,
        phone = phone,
        openingBalancePaisa = 0L
    )

    private fun supplier(id: Long, name: String, phone: String = "0181100000$id") = PartyRecord(
        id = id,
        type = PartyType.SUPPLIER,
        name = name,
        phone = phone,
        openingBalancePaisa = 0L
    )

    @Test
    fun fifoAllocation_handlesPaidPartialAndUnpaid_withZeroDoubleCounting() {
        val now = localMillis(2026, 5, 15, 14, 0)
        val c1 = customer(1L, "Karim Store")
        val txs = listOf(
            // Oldest due: 1,000.00 -> fully paid by 1,400.00 payment
            PartyTransaction(
                id = 1L, partyId = 1L, entryType = PartyEntryType.OPENING_DUE,
                amountPaisa = 100_000L, dateEpochMillis = localMillis(2026, 5, 1),
                dueDateEpochMillis = localMillis(2026, 5, 10), note = "Oldest"
            ),
            // Second due: 800.00 -> partially paid (400.00 paid, 400.00 left)
            PartyTransaction(
                id = 2L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 80_000L, dateEpochMillis = localMillis(2026, 5, 5),
                dueDateEpochMillis = localMillis(2026, 5, 12), note = "Second"
            ),
            // Third due: 500.00 -> untouched (UNPAID)
            PartyTransaction(
                id = 3L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 50_000L, dateEpochMillis = localMillis(2026, 5, 10),
                dueDateEpochMillis = localMillis(2026, 5, 20), note = "Third"
            ),
            // Two separate payments totaling 1,400.00
            PartyTransaction(
                id = 4L, partyId = 1L, entryType = PartyEntryType.PAYMENT_RECEIVED,
                amountPaisa = 90_000L, dateEpochMillis = localMillis(2026, 5, 6), note = "Pay 1"
            ),
            PartyTransaction(
                id = 5L, partyId = 1L, entryType = PartyEntryType.PAYMENT_RECEIVED,
                amountPaisa = 50_000L, dateEpochMillis = localMillis(2026, 5, 11), note = "Pay 2"
            )
        )

        val overview = DueManagementCalculator.computeOverview(listOf(c1), txs, now)
        val byId = overview.items.associateBy { it.entryId }

        assertEquals(DueStatus.PAID, byId[1L]?.status)
        assertEquals(100_000L, byId[1L]?.paidAmountPaisa)
        assertEquals(0L, byId[1L]?.remainingPaisa)
        assertFalse(byId[1L]!!.isOverdue)

        assertEquals(DueStatus.PARTIAL, byId[2L]?.status)
        assertEquals(40_000L, byId[2L]?.paidAmountPaisa)
        assertEquals(40_000L, byId[2L]?.remainingPaisa)
        assertTrue(byId[2L]!!.isOverdue)
        assertEquals(3, byId[2L]?.daysOverdue)

        assertEquals(DueStatus.UNPAID, byId[3L]?.status)
        assertEquals(0L, byId[3L]?.paidAmountPaisa)
        assertEquals(50_000L, byId[3L]?.remainingPaisa)
        assertFalse(byId[3L]!!.isOverdue)

        // Exact zero double-counting invariant: SUM(remaining) == billed - paid
        val sumRemaining = overview.items.sumOf { it.remainingPaisa }
        assertEquals(90_000L, sumRemaining)
        assertEquals(90_000L, overview.summary.totalCustomerReceivablesPaisa)
        assertEquals(40_000L, overview.summary.totalOverduePaisa)
        assertEquals(1, overview.summary.paidCount)
        assertEquals(1, overview.summary.partialCount)
        assertEquals(1, overview.summary.unpaidCount)
        assertEquals(1, overview.summary.overdueCount)
    }

    @Test
    fun overdueBoundary_usesStartOfDay_todayIsNotOverdue() {
        val now = localMillis(2026, 5, 15, 23, 59)
        val c1 = customer(1L, "Test Customer")
        val txs = listOf(
            PartyTransaction(
                id = 1L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 10_000L, dateEpochMillis = localMillis(2026, 5, 10),
                dueDateEpochMillis = localMillis(2026, 5, 14, 23, 59) // Yesterday late night
            ),
            PartyTransaction(
                id = 2L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 20_000L, dateEpochMillis = localMillis(2026, 5, 10),
                dueDateEpochMillis = localMillis(2026, 5, 15, 0, 1) // Today early morning
            ),
            PartyTransaction(
                id = 3L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 30_000L, dateEpochMillis = localMillis(2026, 5, 10),
                dueDateEpochMillis = localMillis(2026, 5, 16, 0, 1) // Tomorrow
            )
        )

        val byId = DueManagementCalculator.computeOverview(listOf(c1), txs, now).items.associateBy { it.entryId }

        assertTrue(byId[1L]!!.isOverdue)
        assertEquals(1, byId[1L]!!.daysOverdue)
        assertFalse(byId[2L]!!.isOverdue)
        assertEquals(0, byId[2L]!!.daysOverdue)
        assertFalse(byId[3L]!!.isOverdue)
    }

    @Test
    fun filters_andReports_segmentCustomersSuppliersStatusesDatesAndUndated() {
        val now = localMillis(2026, 5, 15, 12, 0)
        val c1 = customer(1L, "রহিম স্টোর", "01711111111")
        val s1 = supplier(2L, "Metro Wholesale", "01822222222")

        val txs = listOf(
            // Customer overdue due
            PartyTransaction(
                id = 1L, partyId = 1L, entryType = PartyEntryType.OPENING_DUE,
                amountPaisa = 100_000L, dateEpochMillis = localMillis(2026, 5, 1),
                dueDateEpochMillis = localMillis(2026, 5, 13), note = "বাকি চাল"
            ),
            // Customer due today
            PartyTransaction(
                id = 2L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 50_000L, dateEpochMillis = localMillis(2026, 5, 12),
                dueDateEpochMillis = localMillis(2026, 5, 15), note = "তেল"
            ),
            // Supplier due in 4 days, partially paid
            PartyTransaction(
                id = 3L, partyId = 2L, entryType = PartyEntryType.OPENING_PAYABLE,
                amountPaisa = 200_000L, dateEpochMillis = localMillis(2026, 5, 2),
                dueDateEpochMillis = localMillis(2026, 5, 19), note = "Bulk stock"
            ),
            PartyTransaction(
                id = 4L, partyId = 2L, entryType = PartyEntryType.PAYMENT_MADE,
                amountPaisa = 75_000L, dateEpochMillis = localMillis(2026, 5, 10), note = "Advance"
            ),
            // Supplier undated due
            PartyTransaction(
                id = 5L, partyId = 2L, entryType = PartyEntryType.CREDIT_PURCHASE,
                amountPaisa = 40_000L, dateEpochMillis = localMillis(2026, 5, 14),
                dueDateEpochMillis = null, note = "No due date"
            ),
            // Customer next month due
            PartyTransaction(
                id = 6L, partyId = 1L, entryType = PartyEntryType.CREDIT_SALE,
                amountPaisa = 30_000L, dateEpochMillis = localMillis(2026, 5, 15),
                dueDateEpochMillis = localMillis(2026, 6, 10), note = "Future"
            )
        )

        val overview = DueManagementCalculator.computeOverview(listOf(c1, s1), txs, now)

        // Dashboard totals (zero double counting across parties)
        assertEquals(180_000L, overview.summary.totalCustomerReceivablesPaisa)
        assertEquals(165_000L, overview.summary.totalSupplierPayablesPaisa)
        assertEquals(100_000L, overview.summary.totalOverduePaisa)
        assertEquals(100_000L, overview.summary.overdueReceivablesPaisa)
        assertEquals(0L, overview.summary.overduePayablesPaisa)

        // Scope filter
        val supplierOnly = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(partyScope = DuePartyScope.SUPPLIER), now
        )
        assertEquals(2, supplierOnly.size)
        assertTrue(supplierOnly.all { it.partyType == PartyType.SUPPLIER })

        // Status filter
        val partialOnly = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(statusFilter = DueStatusFilter.PARTIAL), now
        )
        assertEquals(listOf(3L), partialOnly.map { it.entryId })

        val overdueOnly = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(statusFilter = DueStatusFilter.OVERDUE), now
        )
        assertEquals(listOf(1L), overdueOnly.map { it.entryId })

        // Date filters
        val todayOnly = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(dateFilter = DueDateFilter.TODAY), now
        )
        assertEquals(listOf(2L), todayOnly.map { it.entryId })

        val next7 = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(dateFilter = DueDateFilter.NEXT_7_DAYS), now
        )
        assertEquals(setOf(2L, 3L), next7.map { it.entryId }.toSet())

        val thisMonth = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(dateFilter = DueDateFilter.THIS_MONTH), now
        )
        assertEquals(setOf(1L, 2L, 3L), thisMonth.map { it.entryId }.toSet())

        // Bengali digit normalized search
        val banglaDigitSearch = DueManagementCalculator.filterItems(
            overview.items, DueFilterState(searchQuery = "০১৮২২"), now
        )
        assertEquals(2, banglaDigitSearch.size)
        assertTrue(banglaDigitSearch.all { it.partyId == 2L })

        // Reports
        assertEquals(1, overview.customerReport.size)
        assertEquals(180_000L, overview.customerReport.first().outstandingPaisa)
        assertEquals(100_000L, overview.customerReport.first().overduePaisa)
        assertEquals(3, overview.customerReport.first().openItemCount)
        assertEquals(1, overview.customerReport.first().overdueItemCount)

        assertEquals(1, overview.supplierReport.size)
        assertEquals(165_000L, overview.supplierReport.first().outstandingPaisa)
        assertEquals(75_000L, overview.supplierReport.first().totalPaidPaisa)
        assertEquals(240_000L, overview.supplierReport.first().totalBilledPaisa)

        // Date summary places undated bucket last
        assertEquals(5, overview.dateSummary.size)
        assertEquals(null, overview.dateSummary.last().dateEpochMillis)
        assertEquals(40_000L, overview.dateSummary.last().totalRemainingPaisa)
        assertTrue(overview.dateSummary.first().isOverdue)
        assertEquals(100_000L, overview.dateSummary.first().receivableRemainingPaisa)
    }
}
