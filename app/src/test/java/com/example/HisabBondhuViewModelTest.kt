package com.example

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModel
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.PartyRepository
import com.example.data.local.TransactionRepository
import com.example.model.BusinessRecord
import com.example.model.PartyEntryType
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.TransactionType
import com.example.viewmodel.FeedbackMessageType
import com.example.viewmodel.HisabBondhuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HisabBondhuViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var db: HisabDatabase
    private lateinit var txRepo: TransactionRepository
    private lateinit var partyRepo: PartyRepository
    private lateinit var viewModelStore: ViewModelStore

    private fun createViewModel(): HisabBondhuViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HisabBondhuViewModel(txRepo, partyRepo) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[HisabBondhuViewModel::class.java]
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Mark seeded so each test controls exact DB state cleanly
        context.getSharedPreferences("hisab_bondhu_seed_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("seeded_transactions_v1", true)
            .putBoolean("seeded_parties_v1", true)
            .commit()

        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        txRepo = TransactionRepository(db.transactionDao(), context)
        partyRepo = PartyRepository(db.partyDao(), context)
    }

    @After
    fun tearDown() {
        // Cancel viewModelScope Room Flow collectors BEFORE closing the SQLite DB
        viewModelStore.clear()
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun paymentWithCashSync_updatesBothReceivableAndCashBalance() = runBlocking {
        val vm = createViewModel()
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "Test Buyer",
            phone = "01711223344",
            openingBalancePaisa = 1000000L, // ৳ 10,000
            openingNote = "Opening"
        )

        val loadedState = withTimeout(5_000) {
            vm.uiState.first { state -> state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 1000000L } }
        }
        val party = loadedState.parties.first { it.id == customerId }

        vm.openPartyPaymentForm(party, PartyEntryType.PAYMENT_RECEIVED)
        vm.updatePartyPaymentAmount("4000")
        vm.updatePartyPaymentAlsoCash(true)
        vm.updatePartyPaymentNote("Cash collection")
        vm.submitPartyPaymentForm()

        val updatedState = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.partySummary.totalReceivablesPaisa == 600000L &&
                    state.financialSummary.totalIncomePaisa == 400000L
            }
        }

        assertEquals(600000L, updatedState.partySummary.totalReceivablesPaisa)
        assertEquals(400000L, updatedState.financialSummary.totalIncomePaisa)
        assertEquals(400000L, updatedState.financialSummary.balancePaisa)
        assertEquals(FeedbackMessageType.PAYMENT_RECORDED, updatedState.feedbackMessage)
    }

    @Test
    fun deleteOpeningDue_blockedWhenPaymentsWouldCreateNegativeBalance() = runBlocking {
        val vm = createViewModel()
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "Integrity Test Buyer",
            phone = "01811223344",
            openingBalancePaisa = 1000000L, // ৳ 10,000
            openingNote = "Opening"
        )
        partyRepo.addPartyTransaction(
            partyId = customerId,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            amountPaisa = 400000L, // ৳ 4,000
            dateEpochMillis = 1700000005000L,
            note = "Partial"
        )

        val loadedState = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 600000L } &&
                    state.partyTransactions.count { it.partyId == customerId } == 2
            }
        }

        val openingEntry = loadedState.partyTransactions.first {
            it.partyId == customerId && it.entryType == PartyEntryType.OPENING_DUE
        }
        vm.requestDeletePartyEntry(openingEntry)
        vm.confirmDeletePartyEntry()

        // Deletion was safely blocked, keeping exact ৳ 6,000 balance
        val afterAttempt = vm.uiState.value
        assertEquals(
            FeedbackMessageType.CANNOT_DELETE_ENTRY_BELOW_PAYMENTS,
            afterAttempt.feedbackMessage
        )
        val party = afterAttempt.parties.first { it.id == customerId }
        assertEquals(600000L, party.outstandingBalancePaisa)
        assertNotNull(
            afterAttempt.partyTransactions.firstOrNull { it.id == openingEntry.id }
        )
    }

    @Test
    fun updateFormType_lockedForDueRecord() = runBlocking {
        val vm = createViewModel()
        val dueRecord = BusinessRecord(
            id = 42L,
            type = TransactionType.DUE,
            amountPaisa = 1540000L,
            categoryKey = "receivable",
            dateEpochMillis = 1700000000000L,
            description = "Invoice DUE-019",
            partyName = "Karim Store",
            paymentMethod = PaymentMethod.CREDIT,
            referenceCode = "DUE-2026-019"
        )

        vm.openEditTransactionForm(dueRecord)
        assertEquals(TransactionType.DUE, vm.uiState.value.formState?.type)

        vm.updateFormType(TransactionType.INCOME)
        assertEquals(TransactionType.DUE, vm.uiState.value.formState?.type)
        assertEquals("receivable", vm.uiState.value.formState?.categoryKey)
        assertEquals(PaymentMethod.CREDIT, vm.uiState.value.formState?.paymentMethod)

        vm.updateFormType(TransactionType.EXPENSE)
        assertEquals(TransactionType.DUE, vm.uiState.value.formState?.type)

        // Switching an Income form into DUE is also blocked
        vm.openAddTransactionForm(TransactionType.INCOME)
        vm.updateFormType(TransactionType.DUE)
        assertEquals(TransactionType.INCOME, vm.uiState.value.formState?.type)
    }

    @Test
    fun paymentWithCashSyncOff_doesNotModifyCashLedger() = runBlocking {
        val vm = createViewModel()
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "Cash Off Buyer",
            phone = "01722334455",
            openingBalancePaisa = 1000000L,
            openingNote = "Opening"
        )

        val loadedState = withTimeout(5_000) {
            vm.uiState.first { state -> state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 1000000L } }
        }
        val party = loadedState.parties.first { it.id == customerId }

        vm.openPartyPaymentForm(party, PartyEntryType.PAYMENT_RECEIVED)
        // Verify default is OFF
        assertEquals(false, vm.uiState.value.partyPaymentFormState?.alsoRecordInCashLedger)
        vm.updatePartyPaymentAmount("3000")
        vm.submitPartyPaymentForm()

        val updatedState = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.partySummary.totalReceivablesPaisa == 700000L
            }
        }
        assertEquals(700000L, updatedState.partySummary.totalReceivablesPaisa)
        assertEquals(0L, updatedState.financialSummary.totalIncomePaisa)
        assertEquals(0L, updatedState.financialSummary.balancePaisa)
        assertEquals(0, updatedState.businessRecords.size)
    }

    @Test
    fun supplierPaymentWithCashSyncOn_updatesPayableAndCashExpense() = runBlocking {
        val vm = createViewModel()
        val supplierId = partyRepo.createParty(
            type = PartyType.SUPPLIER,
            name = "Textile Hub",
            phone = "01611223344",
            openingBalancePaisa = 1500000L,
            openingNote = "Opening Payable"
        )

        val loadedState = withTimeout(5_000) {
            vm.uiState.first { state -> state.parties.any { it.id == supplierId && it.outstandingBalancePaisa == 1500000L } }
        }
        val supplier = loadedState.parties.first { it.id == supplierId }

        vm.openPartyPaymentForm(supplier, PartyEntryType.PAYMENT_MADE)
        vm.updatePartyPaymentAmount("5000")
        vm.updatePartyPaymentAlsoCash(true)
        vm.updatePartyPaymentNote("Paid supplier")
        vm.submitPartyPaymentForm()

        val updatedState = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.partySummary.totalPayablesPaisa == 1000000L &&
                    state.financialSummary.totalExpensePaisa == 500000L
            }
        }
        assertEquals(1000000L, updatedState.partySummary.totalPayablesPaisa)
        assertEquals(500000L, updatedState.financialSummary.totalExpensePaisa)
        assertEquals(-500000L, updatedState.financialSummary.balancePaisa)
        assertEquals(1, updatedState.businessRecords.size)
        assertEquals(TransactionType.EXPENSE, updatedState.businessRecords.first().type)
        assertEquals("purchase", updatedState.businessRecords.first().categoryKey)
    }

    @Test
    fun creditSaleWithCashSyncFlag_neverWritesToCashLedger() = runBlocking {
        val vm = createViewModel()
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "Credit Buyer",
            phone = "01911223344",
            openingBalancePaisa = 500000L,
            openingNote = "Opening"
        )

        val loadedState = withTimeout(5_000) {
            vm.uiState.first { state -> state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 500000L } }
        }
        val party = loadedState.parties.first { it.id == customerId }

        vm.openPartyPaymentForm(party, PartyEntryType.CREDIT_SALE)
        vm.updatePartyPaymentAmount("2000")
        vm.updatePartyPaymentAlsoCash(true)
        vm.submitPartyPaymentForm()

        val updatedState = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.CREDIT_ENTRY_ADDED &&
                    state.partySummary.totalReceivablesPaisa == 700000L
            }
        }
        assertEquals(700000L, updatedState.partySummary.totalReceivablesPaisa)
        assertEquals(0L, updatedState.financialSummary.totalIncomePaisa)
        assertEquals(0, updatedState.businessRecords.size)
    }

    @Test
    fun deleteSyncedCustomerPayment_deletesLinkedCashIncomeAndRestoresBalances() = runBlocking {
        val vm = createViewModel()
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "Synced Buyer",
            phone = "01733445566",
            openingBalancePaisa = 1000000L,
            openingNote = "Opening"
        )

        val loaded = withTimeout(5_000) {
            vm.uiState.first { state -> state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 1000000L } }
        }
        val customer = loaded.parties.first { it.id == customerId }

        vm.openPartyPaymentForm(customer, PartyEntryType.PAYMENT_RECEIVED)
        vm.updatePartyPaymentAmount("4000")
        vm.updatePartyPaymentAlsoCash(true)
        vm.updatePartyPaymentNote("Cash collection")
        vm.submitPartyPaymentForm()

        val afterSync = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.partySummary.totalReceivablesPaisa == 600000L &&
                    state.financialSummary.totalIncomePaisa == 400000L &&
                    state.businessRecords.size == 1 &&
                    state.partyTransactions.any {
                        it.partyId == customerId && it.entryType == PartyEntryType.PAYMENT_RECEIVED
                    }
            }
        }
        vm.consumeFeedbackMessage()

        val syncedPayment = afterSync.partyTransactions.first {
            it.partyId == customerId && it.entryType == PartyEntryType.PAYMENT_RECEIVED
        }
        val cashId = syncedPayment.cashTransactionId
        assertNotNull(cashId)
        assertEquals(cashId, afterSync.businessRecords.first().id)

        vm.requestDeletePartyEntry(syncedPayment)
        vm.confirmDeletePartyEntry()

        val afterDelete = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PARTY_ENTRY_DELETED &&
                    state.partySummary.totalReceivablesPaisa == 1000000L &&
                    state.businessRecords.isEmpty()
            }
        }
        assertEquals(1000000L, afterDelete.partySummary.totalReceivablesPaisa)
        assertEquals(0L, afterDelete.financialSummary.totalIncomePaisa)
        assertEquals(0L, afterDelete.financialSummary.balancePaisa)
        assertEquals(0, afterDelete.businessRecords.size)
    }

    @Test
    fun deleteSyncedSupplierPayment_deletesLinkedCashExpenseAndRestoresBalances() = runBlocking {
        val vm = createViewModel()
        val supplierId = partyRepo.createParty(
            type = PartyType.SUPPLIER,
            name = "Synced Supplier",
            phone = "01633445566",
            openingBalancePaisa = 1200000L,
            openingNote = "Opening Payable"
        )

        val loaded = withTimeout(5_000) {
            vm.uiState.first { state -> state.parties.any { it.id == supplierId && it.outstandingBalancePaisa == 1200000L } }
        }
        val supplier = loaded.parties.first { it.id == supplierId }

        vm.openPartyPaymentForm(supplier, PartyEntryType.PAYMENT_MADE)
        vm.updatePartyPaymentAmount("5000")
        vm.updatePartyPaymentAlsoCash(true)
        vm.updatePartyPaymentNote("Bank payment")
        vm.submitPartyPaymentForm()

        val afterSync = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.partySummary.totalPayablesPaisa == 700000L &&
                    state.financialSummary.totalExpensePaisa == 500000L &&
                    state.businessRecords.size == 1 &&
                    state.partyTransactions.any {
                        it.partyId == supplierId && it.entryType == PartyEntryType.PAYMENT_MADE
                    }
            }
        }
        vm.consumeFeedbackMessage()

        val syncedPayment = afterSync.partyTransactions.first {
            it.partyId == supplierId && it.entryType == PartyEntryType.PAYMENT_MADE
        }
        assertNotNull(syncedPayment.cashTransactionId)

        vm.requestDeletePartyEntry(syncedPayment)
        vm.confirmDeletePartyEntry()

        val afterDelete = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PARTY_ENTRY_DELETED &&
                    state.partySummary.totalPayablesPaisa == 1200000L &&
                    state.businessRecords.isEmpty()
            }
        }
        assertEquals(1200000L, afterDelete.partySummary.totalPayablesPaisa)
        assertEquals(0L, afterDelete.financialSummary.totalExpensePaisa)
        assertEquals(0L, afterDelete.financialSummary.balancePaisa)
        assertEquals(0, afterDelete.businessRecords.size)
    }

    @Test
    fun deleteUnsyncedPayment_doesNotAffectAnyCashTransactions() = runBlocking {
        val vm = createViewModel()
        val existingIncomeId = txRepo.insert(
            BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 300000L,
                categoryKey = "due_collection",
                dateEpochMillis = 1700000001000L,
                description = "Manual income",
                partyName = "Unsynced Buyer",
                paymentMethod = PaymentMethod.CASH
            )
        )
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "Unsynced Buyer",
            phone = "01744556677",
            openingBalancePaisa = 900000L,
            openingNote = "Opening"
        )

        val loaded = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 900000L } &&
                    state.businessRecords.any { it.id == existingIncomeId }
            }
        }
        val customer = loaded.parties.first { it.id == customerId }

        vm.openPartyPaymentForm(customer, PartyEntryType.PAYMENT_RECEIVED)
        vm.updatePartyPaymentAmount("3000")
        vm.updatePartyPaymentAlsoCash(false)
        vm.submitPartyPaymentForm()

        val afterPayment = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.partySummary.totalReceivablesPaisa == 600000L &&
                    state.partyTransactions.any {
                        it.partyId == customerId && it.entryType == PartyEntryType.PAYMENT_RECEIVED
                    }
            }
        }
        vm.consumeFeedbackMessage()

        val unsyncedPayment = afterPayment.partyTransactions.first {
            it.partyId == customerId && it.entryType == PartyEntryType.PAYMENT_RECEIVED
        }
        assertEquals(null, unsyncedPayment.cashTransactionId)

        vm.requestDeletePartyEntry(unsyncedPayment)
        vm.confirmDeletePartyEntry()

        val afterDelete = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PARTY_ENTRY_DELETED &&
                    state.partySummary.totalReceivablesPaisa == 900000L
            }
        }
        assertEquals(1, afterDelete.businessRecords.size)
        assertEquals(existingIncomeId, afterDelete.businessRecords.first().id)
        assertEquals(300000L, afterDelete.financialSummary.totalIncomePaisa)
        assertEquals(300000L, afterDelete.financialSummary.balancePaisa)
    }

    @Test
    fun deleteSyncedPayment_preservesUnrelatedIdenticalTransactions() = runBlocking {
        val vm = createViewModel()
        val fixedDate = 1700000050000L
        val partyName = "Repeat Buyer"
        val note = "Cash installment"
        val unrelatedTxId = txRepo.insert(
            BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 400000L,
                categoryKey = "due_collection",
                dateEpochMillis = fixedDate,
                description = "$partyName — $note",
                partyName = partyName,
                paymentMethod = PaymentMethod.CASH
            )
        )
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = partyName,
            phone = "01855667788",
            openingBalancePaisa = 1000000L,
            openingNote = "Opening"
        )

        val loaded = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.parties.any { it.id == customerId && it.outstandingBalancePaisa == 1000000L } &&
                    state.businessRecords.any { it.id == unrelatedTxId }
            }
        }
        val customer = loaded.parties.first { it.id == customerId }

        vm.openPartyPaymentForm(customer, PartyEntryType.PAYMENT_RECEIVED)
        vm.updatePartyPaymentAmount("4000")
        vm.updatePartyPaymentDate(fixedDate)
        vm.updatePartyPaymentNote(note)
        vm.updatePartyPaymentAlsoCash(true)
        vm.submitPartyPaymentForm()

        val afterSync = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PAYMENT_RECORDED &&
                    state.businessRecords.size == 2 &&
                    state.financialSummary.totalIncomePaisa == 800000L &&
                    state.partyTransactions.any {
                        it.partyId == customerId && it.entryType == PartyEntryType.PAYMENT_RECEIVED
                    }
            }
        }
        vm.consumeFeedbackMessage()

        val syncedPayment = afterSync.partyTransactions.first {
            it.partyId == customerId && it.entryType == PartyEntryType.PAYMENT_RECEIVED
        }
        assertNotNull(syncedPayment.cashTransactionId)
        assertEquals(true, syncedPayment.cashTransactionId != unrelatedTxId)

        vm.requestDeletePartyEntry(syncedPayment)
        vm.confirmDeletePartyEntry()

        val afterDelete = withTimeout(5_000) {
            vm.uiState.first { state ->
                state.feedbackMessage == FeedbackMessageType.PARTY_ENTRY_DELETED &&
                    state.partySummary.totalReceivablesPaisa == 1000000L &&
                    state.businessRecords.size == 1
            }
        }
        assertEquals(1, afterDelete.businessRecords.size)
        assertEquals(unrelatedTxId, afterDelete.businessRecords.first().id)
        assertEquals(400000L, afterDelete.financialSummary.totalIncomePaisa)
        assertEquals(400000L, afterDelete.financialSummary.balancePaisa)
    }
}
