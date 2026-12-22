package com.example

import com.example.domain.PartyBalanceCalculator
import com.example.model.PartyEntryType
import com.example.model.PartyRecord
import com.example.model.PartyTransaction
import com.example.model.PartyType
import org.junit.Assert.assertEquals
import org.junit.Test

class PartyBalanceCalculatorTest {

    @Test
    fun computePartyTotals_customerReceivableExactMath() {
        val entries = listOf(
            PartyTransaction(1, 10L, PartyEntryType.OPENING_DUE, 100050L, 1L),   // ৳ 1,000.50
            PartyTransaction(2, 10L, PartyEntryType.CREDIT_SALE, 50025L, 2L),    // ৳ 500.25
            PartyTransaction(3, 10L, PartyEntryType.PAYMENT_RECEIVED, 30075L, 3L) // ৳ 300.75
        )
        val totals = PartyBalanceCalculator.computePartyTotals(PartyType.CUSTOMER, entries)
        assertEquals(150075L, totals.totalBilledPaisa)
        assertEquals(30075L, totals.totalPaidPaisa)
        assertEquals(120000L, totals.outstandingPaisa) // 1500.75 - 300.75 = 1200.00 exact
        assertEquals(3, totals.entryCount)
        assertEquals(3L, totals.lastActivityMillis)
    }

    @Test
    fun computePartyTotals_supplierPayableExactMath() {
        val entries = listOf(
            PartyTransaction(1, 20L, PartyEntryType.OPENING_PAYABLE, 3500000L, 1L), // ৳ 35,000
            PartyTransaction(2, 20L, PartyEntryType.CREDIT_PURCHASE, 500050L, 2L),  // ৳ 5,000.50
            PartyTransaction(3, 20L, PartyEntryType.PAYMENT_MADE, 1500050L, 3L)     // ৳ 15,000.50
        )
        val totals = PartyBalanceCalculator.computePartyTotals(PartyType.SUPPLIER, entries)
        assertEquals(4000050L, totals.totalBilledPaisa)
        assertEquals(1500050L, totals.totalPaidPaisa)
        assertEquals(2500000L, totals.outstandingPaisa) // ৳ 25,000 exact
    }

    @Test
    fun computeSummary_aggregatesSeparateReceivablesAndPayables() {
        val parties = listOf(
            PartyRecord(1L, PartyType.CUSTOMER, "A", "01711111111", outstandingBalancePaisa = 1040000L),
            PartyRecord(2L, PartyType.CUSTOMER, "B", "01722222222", outstandingBalancePaisa = 2280000L),
            PartyRecord(3L, PartyType.CUSTOMER, "C", "01733333333", outstandingBalancePaisa = 0L),
            PartyRecord(4L, PartyType.SUPPLIER, "S1", "01744444444", outstandingBalancePaisa = 2000000L),
            PartyRecord(5L, PartyType.SUPPLIER, "S2", "01755555555", outstandingBalancePaisa = 1850000L)
        )
        val summary = PartyBalanceCalculator.computeSummary(parties)
        assertEquals(3320000L, summary.totalReceivablesPaisa)
        assertEquals(3850000L, summary.totalPayablesPaisa)
        assertEquals(3, summary.customerCount)
        assertEquals(2, summary.supplierCount)
        assertEquals(2, summary.activeReceivableCount)
        assertEquals(2, summary.activePayableCount)
    }
}
