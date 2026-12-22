package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.TransactionRepository
import com.example.model.BusinessRecord
import com.example.model.FinancialSummary
import com.example.model.PaymentMethod
import com.example.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TransactionRepositoryRobolectricTest {

    private lateinit var db: HisabDatabase
    private lateinit var repository: TransactionRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TransactionRepository(db.transactionDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertUpdateDelete_updatesStoredRecordsAndBalanceCorrectly() = runTest {
        val incomeId = repository.insert(
            BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 500000L, // ৳ 5,000
                categoryKey = "sales",
                dateEpochMillis = 1700000001000L,
                description = "Initial Sale"
            )
        )
        val expenseId = repository.insert(
            BusinessRecord(
                type = TransactionType.EXPENSE,
                amountPaisa = 125050L, // ৳ 1,250.50
                categoryKey = "rent",
                dateEpochMillis = 1700000002000L,
                description = "Utility Expense"
            )
        )

        var records = repository.allRecords.first()
        assertEquals(2, records.size)
        var summary = FinancialSummary.calculate(records)
        assertEquals(374950L, summary.balancePaisa) // 5000.00 - 1250.50 = 3749.50

        // Update income
        repository.update(
            records.first { it.id == incomeId }.copy(
                amountPaisa = 800000L, // ৳ 8,000
                description = "Updated Sale"
            )
        )
        records = repository.allRecords.first()
        summary = FinancialSummary.calculate(records)
        assertEquals(674950L, summary.balancePaisa) // 8000.00 - 1250.50 = 6749.50
        assertEquals("Updated Sale", records.first { it.id == incomeId }.description)

        // Delete expense
        repository.deleteById(expenseId)
        records = repository.allRecords.first()
        assertEquals(1, records.size)
        summary = FinancialSummary.calculate(records)
        assertEquals(800000L, summary.balancePaisa)

        // Delete final record
        repository.deleteById(incomeId)
        records = repository.allRecords.first()
        assertTrue(records.isEmpty())
        summary = FinancialSummary.calculate(records)
        assertEquals(0L, summary.balancePaisa)
    }

    @Test
    fun seedInitialSampleDataIfNeeded_keepsNewUsersAtZeroAndPreservesExistingTransactions() = runTest {
        // Fresh user must start with zero demo transactions and ৳0 totals
        repository.seedInitialSampleDataIfNeeded()
        val initial = repository.allRecords.first()
        val initialSummary = FinancialSummary.calculate(initial)

        assertTrue(initial.isEmpty())
        assertEquals(0L, initialSummary.totalIncomePaisa)
        assertEquals(0L, initialSummary.totalExpensePaisa)
        assertEquals(0L, initialSummary.balancePaisa)
        assertEquals(0L, initialSummary.totalDuePaisa)

        // Existing saved user records must never be wiped on subsequent calls
        repository.insert(
            BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 250000L,
                categoryKey = "sales",
                dateEpochMillis = 1_700_000_000_000L,
                description = "নগদে বিক্রয়",
                partyName = "রহিম",
                paymentMethod = PaymentMethod.CASH
            )
        )
        repository.seedInitialSampleDataIfNeeded()
        val after = repository.allRecords.first()
        assertEquals(1, after.size)
        assertEquals(250000L, after.first().amountPaisa)
    }
}
