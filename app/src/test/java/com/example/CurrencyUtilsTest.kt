package com.example

import com.example.domain.CurrencyUtils
import com.example.model.AppLanguage
import com.example.model.BusinessRecord
import com.example.model.FinancialSummary
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyUtilsTest {

    @Test
    fun parseAmountToPaisa_supportsEnglishAndBengaliDigitsAndCommas() {
        assertEquals(125000L, CurrencyUtils.parseAmountToPaisa("1250"))
        assertEquals(125050L, CurrencyUtils.parseAmountToPaisa("1,250.50"))
        assertEquals(250000L, CurrencyUtils.parseAmountToPaisa("২৫০০"))
        assertEquals(12450075L, CurrencyUtils.parseAmountToPaisa("৳ ১,২৪,৫০০.৭৫"))
    }

    @Test
    fun parseAmountToPaisa_rejectsInvalidOrNonPositiveValues() {
        assertNull(CurrencyUtils.parseAmountToPaisa(""))
        assertNull(CurrencyUtils.parseAmountToPaisa("0"))
        assertNull(CurrencyUtils.parseAmountToPaisa("০.০০"))
        assertNull(CurrencyUtils.parseAmountToPaisa("-500"))
        assertNull(CurrencyUtils.parseAmountToPaisa("12.345"))
        assertNull(CurrencyUtils.parseAmountToPaisa("abc"))
    }

    @Test
    fun formatTaka_usesBangladeshiGroupingAndLocalizedDigits() {
        assertEquals("৳ 1,24,500", CurrencyUtils.formatTaka(12450000L, AppLanguage.EN))
        assertEquals("৳ ১,২৪,৫০০", CurrencyUtils.formatTaka(12450000L, AppLanguage.BN))
        assertEquals("৳ 1,250.50", CurrencyUtils.formatTaka(125050L, AppLanguage.EN))
        assertEquals("− ৳ ৫০০", CurrencyUtils.formatTaka(-50000L, AppLanguage.BN))
    }

    @Test
    fun financialSummary_calculatesExactBalanceWithoutRoundingDrift() {
        val records = listOf(
            BusinessRecord(1, TransactionType.INCOME, 10010L, "sales", 1L, "Sale 1"),
            BusinessRecord(2, TransactionType.INCOME, 20020L, "sales", 2L, "Sale 2"),
            BusinessRecord(3, TransactionType.EXPENSE, 5030L, "rent", 3L, "Expense 1"),
            BusinessRecord(4, TransactionType.DUE, 9000L, "receivable", 4L, "Due 1")
        )
        val summary = FinancialSummary.calculate(records)

        assertEquals(30030L, summary.totalIncomePaisa)
        assertEquals(5030L, summary.totalExpensePaisa)
        assertEquals(25000L, summary.balancePaisa) // 300.30 - 50.30 = 250.00 exact
        assertEquals(9000L, summary.totalDuePaisa)
        assertEquals(2, summary.incomeCount)
        assertEquals(1, summary.expenseCount)
        assertEquals(1, summary.dueCount)
    }

    @Test
    fun financialSummary_handlesNegativeBalanceHonestly() {
        val records = listOf(
            BusinessRecord(1, TransactionType.INCOME, 100000L, "sales", 1L, "Small sale"),
            BusinessRecord(2, TransactionType.EXPENSE, 250000L, "rent", 2L, "Big rent")
        )
        val summary = FinancialSummary.calculate(records)
        assertEquals(-150000L, summary.balancePaisa)
    }
}
