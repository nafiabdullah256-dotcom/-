package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.PartyRepository
import com.example.data.local.TransactionRepository
import com.example.data.local.UserProfileRepository
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.TransactionFormState
import com.example.model.TransactionType
import com.example.ui.components.TransactionFormSheet
import com.example.ui.theme.HisabBondhuTheme
import com.example.viewmodel.HisabBondhuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileInputAndFreshStartRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var context: Context
    private val dbName = "profile_input_fresh_start.db"
    private lateinit var db: HisabDatabase
    private lateinit var txRepo: TransactionRepository
    private lateinit var partyRepo: PartyRepository
    private lateinit var profileRepo: UserProfileRepository

    private fun createViewModel(): HisabBondhuViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HisabBondhuViewModel(txRepo, partyRepo, profileRepo) as T
            }
        }
        return ViewModelProvider(viewModelStore, factory)[HisabBondhuViewModel::class.java]
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModelStore = ViewModelStore()
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        context.getSharedPreferences("hisab_bondhu_seed_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        db = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        txRepo = TransactionRepository(db.transactionDao(), context)
        partyRepo = PartyRepository(db.partyDao(), context)
        profileRepo = UserProfileRepository(db.userProfileDao(), context)
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        db.close()
        context.deleteDatabase(dbName)
        Dispatchers.resetMain()
    }

    // Test B: Sticky Save button allows direct save without pressing keyboard Done + prevents duplicate submission
    @Test
    fun testB_transactionFormSheet_saveButtonDirectlyClickableAndDisablesWhileSaving() {
        var saveCount = 0
        var form = TransactionFormState(
            type = TransactionType.INCOME,
            amountInput = "1500",
            categoryKey = "sales",
            dateEpochMillis = 1_700_000_000_000L,
            description = "",
            paymentMethod = PaymentMethod.CASH
        )

        composeTestRule.setContent {
            HisabBondhuTheme {
                TransactionFormSheet(
                    formState = form,
                    onTypeChange = {},
                    onAmountChange = {},
                    onCategoryChange = {},
                    onDateChange = {},
                    onDescriptionChange = { form = form.copy(description = it) },
                    onPartyNameChange = {},
                    onPaymentMethodChange = {},
                    onSave = { saveCount++ },
                    onDismiss = {},
                    isSaving = false
                )
            }
        }

        // Enter Bengali description and tap Save directly without pressing IME Done
        composeTestRule.onNodeWithTag("form_description_input").performTextInput("নগদে পণ্য বিক্রয়")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("form_save_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, saveCount)
    }

    @Test
    fun testB_transactionFormSheet_disablesSaveButtonWhileSavingToPreventDuplicates() {
        var saveCount = 0
        composeTestRule.setContent {
            HisabBondhuTheme {
                TransactionFormSheet(
                    formState = TransactionFormState(
                        type = TransactionType.EXPENSE,
                        amountInput = "500",
                        categoryKey = "rent",
                        dateEpochMillis = 1_700_000_000_000L,
                        description = "দোকান ভাড়া",
                        paymentMethod = PaymentMethod.CASH
                    ),
                    onTypeChange = {},
                    onAmountChange = {},
                    onCategoryChange = {},
                    onDateChange = {},
                    onDescriptionChange = {},
                    onPartyNameChange = {},
                    onPaymentMethodChange = {},
                    onSave = { saveCount++ },
                    onDismiss = {},
                    isSaving = true
                )
            }
        }

        composeTestRule.onNodeWithTag("form_save_button").assertIsNotEnabled()
        assertEquals(0, saveCount)
    }

    @Test
    fun testB_viewModel_savesIncomeAndExpenseWithBengaliDescriptionsExactlyOnceOnDoubleSubmit() = runBlocking {
        val viewModel = createViewModel()
        withTimeout(5_000) {
            viewModel.uiState.first { it.isRecordsLoaded }
        }

        // Income saved once even when submitTransactionForm() is invoked twice back-to-back
        viewModel.openAddTransactionForm(TransactionType.INCOME)
        viewModel.updateFormAmount("2500.50")
        viewModel.updateFormDescription("পাইকারি চাল বিক্রয় — মিরপুর")
        viewModel.submitTransactionForm()
        viewModel.submitTransactionForm()
        withTimeout(5_000) {
            viewModel.uiState.first { it.businessRecords.size == 1 && !it.isSavingTransaction }
        }

        // Expense saved once even when submitTransactionForm() is invoked twice back-to-back
        viewModel.openAddTransactionForm(TransactionType.EXPENSE)
        viewModel.updateFormAmount("750")
        viewModel.updateFormDescription("দোকানের বিদ্যুৎ বিল পরিশোধ")
        viewModel.submitTransactionForm()
        viewModel.submitTransactionForm()
        val updatedState = withTimeout(5_000) {
            viewModel.uiState.first { it.businessRecords.size == 2 && !it.isSavingTransaction }
        }

        val saved = txRepo.allRecords.first()
        assertEquals(2, saved.size)
        val income = saved.first { it.type == TransactionType.INCOME }
        val expense = saved.first { it.type == TransactionType.EXPENSE }
        assertEquals("পাইকারি চাল বিক্রয় — মিরপুর", income.description)
        assertEquals(250050L, income.amountPaisa)
        assertEquals("দোকানের বিদ্যুৎ বিল পরিশোধ", expense.description)
        assertEquals(75000L, expense.amountPaisa)
        assertEquals(175050L, updatedState.financialSummary.balancePaisa)
    }

    // Test C: Full Bengali Unicode round-trip across customer, supplier, business, personal, description, address
    @Test
    fun testC_bengaliUnicodeRoundTrip_acrossAllEntitiesInRoom() = runTest {
        val customerName = "মোঃ আব্দুর রহমান এন্টারপ্রাইজ"
        val supplierName = "মেসার্স করিম অ্যান্ড সন্স"
        val txDescription = "খুচরা ও পাইকারি কাপড় বিক্রয় — ঈদ কালেকশন"
        val personalName = "তাসনিম জাহান চৌধুরী"
        val businessType = "মুদি ও ডিপার্টমেন্টাল স্টোর"
        val businessName = "হিসাববন্ধু ট্রেডার্স"
        val businessAddress = "বাড়ি ১২, রোড ৫, মিরপুর-১০, ঢাকা-১২১৬"

        partyRepo.createParty(PartyType.CUSTOMER, customerName, "01711000111", 500000L, "প্রারম্ভিক বাকি")
        partyRepo.createParty(PartyType.SUPPLIER, supplierName, "01811000222", 300000L, "প্রারম্ভিক দেনা")
        txRepo.insert(
            com.example.model.BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 100000L,
                categoryKey = "sales",
                dateEpochMillis = 1_700_000_000_000L,
                description = txDescription,
                partyName = customerName,
                paymentMethod = PaymentMethod.CASH
            )
        )
        profileRepo.saveProfileDetails(personalName, businessType, businessName, businessAddress)

        // Reopen database to verify UTF-8 storage integrity
        db.close()
        val reopened = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val parties = reopened.partyDao().observeAllParties().first()
            assertEquals(customerName, parties.first { it.type == "CUSTOMER" }.name)
            assertEquals(supplierName, parties.first { it.type == "SUPPLIER" }.name)
            val tx = reopened.transactionDao().observeAll().first().first()
            assertEquals(txDescription, tx.description)
            assertEquals(customerName, tx.partyName)
            val profile = reopened.userProfileDao().getProfile()
            assertEquals(personalName, profile?.personalName)
            assertEquals(businessType, profile?.businessType)
            assertEquals(businessName, profile?.businessName)
            assertEquals(businessAddress, profile?.businessAddress)
        } finally {
            reopened.close()
        }
    }

    // Test D: Brand-new user starts with all ৳0 totals and zero demo records; adding a transaction updates summaries
    @Test
    fun testD_newUserStartsAtZeroAcrossDashboardAndReports_thenUpdatesOnFirstTransaction() = runBlocking {
        val viewModel = createViewModel()
        val initial = withTimeout(5_000) {
            viewModel.uiState.first { it.isRecordsLoaded }
        }

        assertTrue(initial.businessRecords.isEmpty())
        assertTrue(initial.parties.isEmpty())
        assertEquals(0L, initial.financialSummary.totalIncomePaisa)
        assertEquals(0L, initial.financialSummary.totalExpensePaisa)
        assertEquals(0L, initial.financialSummary.balancePaisa)
        assertEquals(0L, initial.partySummary.totalReceivablesPaisa)
        assertEquals(0L, initial.partySummary.totalPayablesPaisa)
        assertEquals(0L, initial.financialReportsBundle.overview.totalIncomePaisa)
        assertEquals(0L, initial.financialReportsBundle.overview.totalExpensePaisa)
        assertEquals(0L, initial.financialReportsBundle.overview.netProfitLossPaisa)
        assertEquals(0L, initial.financialReportsBundle.overview.totalCustomerReceivablesPaisa)
        assertEquals(0L, initial.financialReportsBundle.overview.totalSupplierPayablesPaisa)

        // Add first real transaction and verify all summaries update immediately
        viewModel.openAddTransactionForm(TransactionType.INCOME)
        viewModel.updateFormAmount("1200")
        viewModel.updateFormDescription("প্রথম বিক্রয়")
        viewModel.submitTransactionForm()
        val updated = withTimeout(5_000) {
            viewModel.uiState.first { it.businessRecords.size == 1 && !it.isSavingTransaction }
        }

        assertEquals(1, updated.businessRecords.size)
        assertEquals(120000L, updated.financialSummary.totalIncomePaisa)
        assertEquals(0L, updated.financialSummary.totalExpensePaisa)
        assertEquals(120000L, updated.financialSummary.balancePaisa)
        assertEquals(120000L, updated.financialReportsBundle.overview.netProfitLossPaisa)
    }
}
