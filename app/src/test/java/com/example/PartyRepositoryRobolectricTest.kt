package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.PartyRepository
import com.example.domain.PartyBalanceCalculator
import com.example.model.PartyEntryType
import com.example.model.PartyType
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
class PartyRepositoryRobolectricTest {

    private lateinit var db: HisabDatabase
    private lateinit var repository: PartyRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PartyRepository(db.partyDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun customerAndSupplierLifecycle_updatesBalancesAndCascadesDeletes() = runTest {
        val customerId = repository.createParty(
            type = PartyType.CUSTOMER,
            name = "Karim Store",
            phone = "01712345678",
            openingBalancePaisa = 1500000L, // ৳ 15,000
            openingNote = "Opening Due"
        )
        val supplierId = repository.createParty(
            type = PartyType.SUPPLIER,
            name = "Wholesale Hub",
            phone = "01812345678",
            openingBalancePaisa = 2500000L, // ৳ 25,000
            openingNote = "Opening Payable"
        )

        var parties = repository.allParties.first()
        var summary = PartyBalanceCalculator.computeSummary(parties)
        assertEquals(1500000L, summary.totalReceivablesPaisa)
        assertEquals(2500000L, summary.totalPayablesPaisa)

        // Receive ৳ 5,500.50 from customer
        repository.addPartyTransaction(
            partyId = customerId,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            amountPaisa = 550050L,
            dateEpochMillis = 1700000005000L,
            note = "bKash payment"
        )
        // Pay ৳ 10,000 to supplier
        repository.addPartyTransaction(
            partyId = supplierId,
            entryType = PartyEntryType.PAYMENT_MADE,
            amountPaisa = 1000000L,
            dateEpochMillis = 1700000006000L,
            note = "Bank transfer"
        )

        parties = repository.allParties.first()
        summary = PartyBalanceCalculator.computeSummary(parties)
        assertEquals(949950L, summary.totalReceivablesPaisa)  // 15000.00 - 5500.50 = 9499.50
        assertEquals(1500000L, summary.totalPayablesPaisa)    // 25000.00 - 10000.00 = 15000.00

        // Delete customer and verify cascade deletes its transactions
        repository.deletePartyById(customerId)
        val remainingParties = repository.allParties.first()
        assertEquals(1, remainingParties.size)
        val remainingTx = repository.allPartyTransactions.first()
        assertTrue(remainingTx.all { it.partyId == supplierId })
    }

    @Test
    fun seedInitialPartiesIfNeeded_keepsNewUsersEmptyAndPreservesExistingParties() = runTest {
        // Fresh user must start with zero demo customers/suppliers (৳0 receivables & payables)
        repository.seedInitialPartiesIfNeeded()
        val initialParties = repository.allParties.first()
        val initialSummary = PartyBalanceCalculator.computeSummary(initialParties)

        assertTrue(initialParties.isEmpty())
        assertEquals(0, initialSummary.customerCount)
        assertEquals(0, initialSummary.supplierCount)
        assertEquals(0L, initialSummary.totalReceivablesPaisa)
        assertEquals(0L, initialSummary.totalPayablesPaisa)

        // Existing saved user records must never be wiped when called again
        repository.createParty(PartyType.CUSTOMER, "করিম স্টোর", "01711223344", 500000L, "Opening")
        repository.seedInitialPartiesIfNeeded()
        val after = repository.allParties.first()
        assertEquals(1, after.size)
        assertEquals("করিম স্টোর", after.first().name)
    }
}
