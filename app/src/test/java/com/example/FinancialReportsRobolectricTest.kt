package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.PartyRepository
import com.example.data.local.TransactionRepository
import com.example.domain.FinancialReportsCalculator
import com.example.model.BusinessRecord
import com.example.model.PartyEntryType
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ReportFilterState
import com.example.model.ReportTab
import com.example.model.TransactionType
import com.example.ui.screens.FinancialReportsScreen
import com.example.ui.theme.HisabBondhuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinancialReportsRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val dbName = "financial_reports_test.db"
    private lateinit var db: HisabDatabase
    private lateinit var txRepo: TransactionRepository
    private lateinit var partyRepo: PartyRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        db = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        txRepo = TransactionRepository(db.transactionDao(), context)
        partyRepo = PartyRepository(db.partyDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
    }

    private fun dateMillis(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, 12, 0, 0)
        }.timeInMillis
    }

    @Test
    fun reportsPersistAccuratelyAcrossRoomDatabaseReopen() = runTest {
        val dec10 = dateMillis(2026, Calendar.DECEMBER, 10)
        val dec15 = dateMillis(2026, Calendar.DECEMBER, 15)

        // Operating income ৳ 15,000 + expense ৳ 6,000 => Profit ৳ 9,000
        txRepo.insert(
            BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 1_500_000L,
                categoryKey = "sales",
                dateEpochMillis = dec10,
                description = "পাইকারি বিক্রয়"
            )
        )
        txRepo.insert(
            BusinessRecord(
                type = TransactionType.EXPENSE,
                amountPaisa = 600_000L,
                categoryKey = "rent",
                dateEpochMillis = dec10,
                description = "দোকান ভাড়া"
            )
        )

        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "করিম স্টোর",
            phone = "01712345678",
            openingBalancePaisa = 800_000L
        )
        val supplierId = partyRepo.createParty(
            type = PartyType.SUPPLIER,
            name = "নিউ মার্কেট হোলসেল",
            phone = "01812345678",
            openingBalancePaisa = 500_000L
        )

        // Cash-synced customer payment ৳ 3,000 -> reduces receivable to ৳ 5,000, adds cash inflow only
        partyRepo.addPartyPaymentWithCashSync(
            partyId = customerId,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            amountPaisa = 300_000L,
            dateEpochMillis = dec15,
            note = "বিকাশ পরিশোধ",
            cashRecord = BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 300_000L,
                categoryKey = "due_collection",
                dateEpochMillis = dec15,
                description = "করিম স্টোর — বিকাশ পরিশোধ",
                partyName = "করিম স্টোর",
                paymentMethod = PaymentMethod.BKASH
            )
        )

        // Cash-synced supplier payment ৳ 2,000 -> reduces payable to ৳ 3,000, adds cash outflow only
        partyRepo.addPartyPaymentWithCashSync(
            partyId = supplierId,
            entryType = PartyEntryType.PAYMENT_MADE,
            amountPaisa = 200_000L,
            dateEpochMillis = dec15,
            note = "নগদ পরিশোধ",
            cashRecord = BusinessRecord(
                type = TransactionType.EXPENSE,
                amountPaisa = 200_000L,
                categoryKey = "purchase",
                dateEpochMillis = dec15,
                description = "নিউ মার্কেট হোলসেল — নগদ পরিশোধ",
                partyName = "নিউ মার্কেট হোলসেল",
                paymentMethod = PaymentMethod.CASH
            )
        )

        // Simulate app restart by closing and reopening Room DB
        db.close()
        val reopened = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        try {
            val reloadedTxRepo = TransactionRepository(reopened.transactionDao(), context)
            val reloadedPartyRepo = PartyRepository(reopened.partyDao(), context)

            val records = reloadedTxRepo.allRecords.first()
            val parties = reloadedPartyRepo.allParties.first()
            val partyTx = reloadedPartyRepo.allPartyTransactions.first()

            val bundle = FinancialReportsCalculator.computeBundle(
                businessRecords = records,
                parties = parties,
                partyTransactions = partyTx,
                filterState = ReportFilterState(
                    selectedDailyDateMillis = dec15,
                    selectedYear = 2026,
                    selectedMonth = Calendar.DECEMBER
                )
            )

            assertEquals(1_500_000L, bundle.overview.totalIncomePaisa)
            assertEquals(600_000L, bundle.overview.totalExpensePaisa)
            assertEquals(900_000L, bundle.overview.netProfitLossPaisa)
            assertEquals(1_800_000L, bundle.overview.cashInflowPaisa)
            assertEquals(800_000L, bundle.overview.cashOutflowPaisa)
            assertEquals(1_000_000L, bundle.overview.netCashFlowPaisa)
            assertEquals(500_000L, bundle.overview.totalCustomerReceivablesPaisa)
            assertEquals(300_000L, bundle.overview.totalSupplierPayablesPaisa)
            assertEquals(1, bundle.customerReport.entries.single().paymentHistory.size)
            assertEquals(1, bundle.supplierReport.entries.single().paymentHistory.size)
        } finally {
            reopened.close()
        }
    }

    @Test
    fun financialReportsScreen_rendersTabsAndSummaryCards() = runTest {
        val today = dateMillis(2026, Calendar.DECEMBER, 20)
        txRepo.insert(
            BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 500_000L,
                categoryKey = "sales",
                dateEpochMillis = today,
                description = "খুচরা বিক্রয়"
            )
        )
        partyRepo.createParty(PartyType.CUSTOMER, "রহিম ট্রেডার্স", "01711111111", 250_000L)
        partyRepo.createParty(PartyType.SUPPLIER, "মদিনা টেক্সটাইল", "01811111111", 150_000L)

        val records = txRepo.allRecords.first()
        val parties = partyRepo.allParties.first()
        val partyTx = partyRepo.allPartyTransactions.first()
        val filter = ReportFilterState(
            activeTab = ReportTab.OVERVIEW,
            selectedDailyDateMillis = today,
            selectedYear = 2026,
            selectedMonth = Calendar.DECEMBER
        )
        val bundle = FinancialReportsCalculator.computeBundle(records, parties, partyTx, filter)

        var selectedTab: ReportTab = ReportTab.OVERVIEW
        composeTestRule.setContent {
            HisabBondhuTheme {
                FinancialReportsScreen(
                    bundle = bundle,
                    filterState = filter,
                    onBack = {},
                    onTabSelected = { selectedTab = it },
                    onDateRangeChange = {},
                    onDailyDateChange = {},
                    onShiftMonth = {},
                    onRecordClick = {},
                    onOpenParty = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("report_net_profit_hero").assertIsDisplayed()
        composeTestRule.onNodeWithTag("financial_reports_list")
            .performScrollToNode(hasTestTag("report_metric_income"))
        composeTestRule.onNodeWithTag("report_metric_income").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_metric_expense").assertIsDisplayed()
        composeTestRule.onNodeWithTag("financial_reports_list")
            .performScrollToNode(hasTestTag("report_metric_receivables"))
        composeTestRule.onNodeWithTag("report_metric_receivables").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_metric_payables").assertIsDisplayed()
        composeTestRule.onNodeWithTag("financial_reports_list")
            .performScrollToNode(hasTestTag("report_cash_vs_profit_card"))
        composeTestRule.onNodeWithTag("report_cash_vs_profit_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_tab_daily").performClick()
        composeTestRule.waitForIdle()
        assertEquals(ReportTab.DAILY, selectedTab)
    }
}
