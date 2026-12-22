package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AccountingAiService
import com.example.data.ai.AiAssistantRepository
import com.example.data.ai.AiAssistantUiState
import com.example.data.ai.AiChatMessage
import com.example.data.ai.AiChatRole
import com.example.data.ai.AiErrorClassifier
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiFinancialContextBuilder
import com.example.data.ai.AiServiceException
import com.example.data.ai.AiSystemPrompts
import com.example.data.local.HisabDatabase
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.example.model.BusinessRecord
import com.example.model.DueOverview
import com.example.model.FinancialReportOverview
import com.example.model.FinancialReportsBundle
import com.example.model.FinancialSummary
import com.example.model.InventorySummary
import com.example.model.PartyRecord
import com.example.model.PartySummary
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ProductRecord
import com.example.model.ProductUnit
import com.example.model.TransactionType
import com.example.model.UserProfile
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsFor
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.theme.HisabBondhuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
class GeminiAiAssistantRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var dbName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbName = "ai_assistant_test_${System.nanoTime()}.db"
        db = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
    }

    private fun sampleRecords() = listOf(
        BusinessRecord(
            id = 1L,
            type = TransactionType.INCOME,
            amountPaisa = 1500000L, // ৳15,000
            categoryKey = "sales",
            dateEpochMillis = 1730000000000L,
            description = "চাল বিক্রয়",
            partyName = "করিম স্টোর",
            paymentMethod = PaymentMethod.CASH
        ),
        BusinessRecord(
            id = 2L,
            type = TransactionType.EXPENSE,
            amountPaisa = 400000L, // ৳4,000
            categoryKey = "rent",
            dateEpochMillis = 1730000100000L,
            description = "দোকান ভাড়া",
            paymentMethod = PaymentMethod.BANK
        )
    )

    private fun sampleParties() = listOf(
        PartyRecord(
            id = 1L,
            type = PartyType.CUSTOMER,
            name = "রহিম ট্রেডার্স",
            phone = "01711999888", // Must NEVER be sent to Gemini!
            outstandingBalancePaisa = 650000L // ৳6,500
        ),
        PartyRecord(
            id = 2L,
            type = PartyType.SUPPLIER,
            name = "পদ্মা পাইকারি",
            phone = "01822333444", // Must NEVER be sent to Gemini!
            outstandingBalancePaisa = 300000L // ৳3,000
        )
    )

    private fun sampleProducts() = listOf(
        ProductRecord(
            id = 1L,
            name = "মিনিকেট চাল",
            unit = ProductUnit.KG,
            purchasePricePaisa = 6500L,
            sellingPricePaisa = 7200L,
            stockQuantityMilli = 2000L,
            lowStockThresholdMilli = 5000L
        )
    )

    @Test
    fun financialContextBuilder_businessModeUsesExactUserDataAndWithholdsPhoneNumbers() {
        val ctx = AiFinancialContextBuilder.build(
            mode = AppMode.BUSINESS,
            language = AppLanguage.BN,
            isAccountMismatch = false,
            isAuthenticated = true,
            userProfile = UserProfile(businessName = "হাসান স্টোর", businessType = "মুদি"),
            summary = FinancialSummary(
                totalIncomePaisa = 1500000L,
                totalExpensePaisa = 400000L,
                balancePaisa = 1100000L,
                incomeCount = 1,
                expenseCount = 1
            ),
            reportsBundle = FinancialReportsBundle(
                overview = FinancialReportOverview(
                    totalIncomePaisa = 1500000L,
                    totalExpensePaisa = 400000L,
                    netProfitLossPaisa = 1100000L,
                    cashInflowPaisa = 1500000L,
                    cashOutflowPaisa = 400000L,
                    netCashFlowPaisa = 1100000L,
                    incomeCount = 1,
                    expenseCount = 1
                )
            ),
            partySummary = PartySummary(
                totalReceivablesPaisa = 650000L,
                totalPayablesPaisa = 300000L,
                customerCount = 1,
                supplierCount = 1,
                activeReceivableCount = 1,
                activePayableCount = 1
            ),
            dueOverview = DueOverview(),
            inventorySummary = InventorySummary(productCount = 1, totalStockValuePaisa = 13000L, lowStockCount = 1),
            records = sampleRecords(),
            parties = sampleParties(),
            products = sampleProducts()
        )

        assertTrue(ctx.isAllowed)
        assertFalse(ctx.isBlockedByMismatch)
        assertTrue(ctx.promptBlock.contains("15,000"))
        assertTrue(ctx.promptBlock.contains("4,000"))
        assertTrue(ctx.promptBlock.contains("11,000"))
        assertTrue(ctx.promptBlock.contains("6,500"))
        assertTrue(ctx.promptBlock.contains("3,000"))
        assertTrue(ctx.promptBlock.contains("রহিম ট্রেডার্স"))
        assertTrue(ctx.promptBlock.contains("LOW_STOCK"))
        // Sensitive personal/contact info must never be included in AI prompts
        assertFalse(ctx.promptBlock.contains("01711999888"))
        assertFalse(ctx.promptBlock.contains("01822333444"))
        assertFalse(ctx.promptBlock.contains("হাসান স্টোর"))
        assertTrue(ctx.promptBlock.contains("Tracked Assets & Liabilities"))
    }

    @Test
    fun financialContextBuilder_blocksDataOnAccountMismatchAndInStudentMode() {
        val mismatchCtx = AiFinancialContextBuilder.build(
            mode = AppMode.BUSINESS,
            language = AppLanguage.EN,
            isAccountMismatch = true,
            isAuthenticated = true,
            userProfile = UserProfile(businessName = "Private Shop"),
            summary = FinancialSummary(totalIncomePaisa = 999900L),
            reportsBundle = FinancialReportsBundle(overview = FinancialReportOverview(totalIncomePaisa = 999900L)),
            partySummary = PartySummary(totalReceivablesPaisa = 500000L),
            dueOverview = DueOverview(),
            inventorySummary = InventorySummary(),
            records = sampleRecords(),
            parties = sampleParties(),
            products = sampleProducts()
        )
        assertFalse(mismatchCtx.isAllowed)
        assertTrue(mismatchCtx.isBlockedByMismatch)
        assertFalse(mismatchCtx.promptBlock.contains("9,999"))
        assertFalse(mismatchCtx.promptBlock.contains("Private Shop"))
        assertFalse(mismatchCtx.promptBlock.contains("রহিম ট্রেডার্স"))

        val studentCtx = AiFinancialContextBuilder.build(
            mode = AppMode.STUDENT,
            language = AppLanguage.BN,
            isAccountMismatch = false,
            isAuthenticated = true,
            userProfile = UserProfile(businessName = "Private Shop"),
            summary = FinancialSummary(totalIncomePaisa = 999900L),
            reportsBundle = FinancialReportsBundle(),
            partySummary = PartySummary(),
            dueOverview = DueOverview(),
            inventorySummary = InventorySummary(),
            records = sampleRecords(),
            parties = sampleParties(),
            products = sampleProducts()
        )
        assertFalse(studentCtx.isAllowed)
        assertFalse(studentCtx.isBlockedByMismatch)
        assertEquals("", studentCtx.promptBlock)
    }

    @Test
    fun systemPrompts_enforceReadOnlyBusinessSafetyAndStudentTutorScope() {
        val businessPrompt = AiSystemPrompts.forMode(AppMode.BUSINESS, AppLanguage.BN)
        assertTrue(businessPrompt.contains("READ-ONLY"))
        assertTrue(businessPrompt.contains("Bengali"))
        assertTrue(businessPrompt.contains("confirmation"))
        assertTrue(businessPrompt.contains("Recorded Facts"))
        assertTrue(businessPrompt.contains("AI Suggestions"))
        assertTrue(businessPrompt.contains("assets"))
        assertTrue(businessPrompt.contains("liabilities"))
        assertTrue(businessPrompt.contains("equity"))

        val studentPrompt = AiSystemPrompts.forMode(AppMode.STUDENT, AppLanguage.EN)
        assertTrue(studentPrompt.contains("Accounting Equation"))
        assertTrue(studentPrompt.contains("Journal Entries"))
        assertTrue(studentPrompt.contains("Trial Balance"))
        assertTrue(studentPrompt.contains("beginner"))
        assertTrue(studentPrompt.contains("Do NOT reference"))
    }

    @Test
    fun chatHistory_strictlyIsolatesUsersAndModes() = runTest {
        val repo = AiAssistantRepository(db.aiChatDao(), fakeAiService("উত্তর"))

        repo.saveUserMessage("uid:user_a", AppMode.BUSINESS, "User A business question")
        repo.saveModelMessage("uid:user_a", AppMode.BUSINESS, "User A business reply")
        repo.saveUserMessage("uid:user_a", AppMode.STUDENT, "User A student question")
        repo.saveUserMessage("uid:user_b", AppMode.BUSINESS, "User B business question")
        repo.saveUserMessage("guest", AppMode.BUSINESS, "Guest question")

        val userABiz = repo.observeMessages("uid:user_a", AppMode.BUSINESS).first()
        val userAStu = repo.observeMessages("uid:user_a", AppMode.STUDENT).first()
        val userBBiz = repo.observeMessages("uid:user_b", AppMode.BUSINESS).first()
        val guestBiz = repo.observeMessages("guest", AppMode.BUSINESS).first()

        assertEquals(2, userABiz.size)
        assertEquals(1, userAStu.size)
        assertEquals(1, userBBiz.size)
        assertEquals(1, guestBiz.size)
        assertEquals("User B business question", userBBiz.first().content)
        assertEquals("Guest question", guestBiz.first().content)

        // Clearing User A Business leaves Student and User B untouched
        repo.clearConversation("uid:user_a", AppMode.BUSINESS)
        assertTrue(repo.getMessages("uid:user_a", AppMode.BUSINESS).isEmpty())
        assertEquals(1, repo.getMessages("uid:user_a", AppMode.STUDENT).size)
        assertEquals(1, repo.getMessages("uid:user_b", AppMode.BUSINESS).size)
    }

    @Test
    fun aiRepository_streamsAndHandlesApiFailureWithoutMockFallback() = runTest {
        val chunks = mutableListOf<String>()
        val repo = AiAssistantRepository(
            aiChatDao = db.aiChatDao(),
            aiService = object : AccountingAiService {
                override suspend fun streamReply(
                    mode: AppMode,
                    language: AppLanguage,
                    history: List<AiChatMessage>,
                    userPrompt: String,
                    financialContextBlock: String,
                    onChunk: (String) -> Unit
                ): String {
                    onChunk("লাভ ")
                    onChunk("লাভ হয়েছে ৳১১,০০০")
                    return "লাভ হয়েছে ৳১১,০০০"
                }
            }
        )

        val saved = repo.generateAndSaveReply(
            ownerScope = "uid:user_a",
            mode = AppMode.BUSINESS,
            language = AppLanguage.BN,
            historyBeforePrompt = emptyList(),
            userPrompt = "আমার লাভ কত?",
            financialContextBlock = "Profit: 11000",
            onChunk = { chunks.add(it) }
        )

        assertEquals("লাভ হয়েছে ৳১১,০০০", saved.content)
        assertEquals(2, chunks.size)

        // Failure case surfaces real AiServiceException rather than mock text
        val failingRepo = AiAssistantRepository(
            aiChatDao = db.aiChatDao(),
            aiService = object : AccountingAiService {
                override suspend fun streamReply(
                    mode: AppMode,
                    language: AppLanguage,
                    history: List<AiChatMessage>,
                    userPrompt: String,
                    financialContextBlock: String,
                    onChunk: (String) -> Unit
                ): String {
                    throw AiServiceException(AiErrorKind.APP_CHECK, "App Check failed")
                }
            }
        )
        var caughtKind: AiErrorKind? = null
        try {
            failingRepo.generateAndSaveReply(
                ownerScope = "uid:user_a",
                mode = AppMode.BUSINESS,
                language = AppLanguage.EN,
                historyBeforePrompt = emptyList(),
                userPrompt = "Analyze profit",
                financialContextBlock = "",
                onChunk = {}
            )
        } catch (e: AiServiceException) {
            caughtKind = e.kind
        }
        assertEquals(AiErrorKind.APP_CHECK, caughtKind)
    }

    @Test
    fun errorClassifier_distinguishesTransientVsNonTransientFailures() {
        assertTrue(AiErrorClassifier.isTransientServerMessage("HTTP 503 service unavailable"))
        assertTrue(AiErrorClassifier.isTransientServerMessage("HTTP 429 rate limit exceeded"))
        assertFalse(AiErrorClassifier.isTransientServerMessage("HTTP 403 App Check token invalid"))
        assertFalse(AiErrorClassifier.isTransientServerMessage("HTTP 400 invalid argument"))

        assertEquals(AiErrorKind.OFFLINE, AiErrorClassifier.classify(UnknownHostException("offline")))
        assertEquals(AiErrorKind.APP_CHECK, AiErrorClassifier.classify(RuntimeException("HTTP 403 App Check failed")))
        assertEquals(AiErrorKind.QUOTA_EXCEEDED, AiErrorClassifier.classify(RuntimeException("HTTP 429 resource_exhausted")))
        assertEquals(AiErrorKind.PERMISSION_DENIED, AiErrorClassifier.classify(RuntimeException("HTTP 403 forbidden")))
        assertEquals(AiErrorKind.TIMEOUT, AiErrorClassifier.classify(RuntimeException("deadline exceeded timeout")))
    }

    @Test
    fun migration8To9_preservesExistingRecordsAndCreatesAiChatTable() = runTest {
        val v8Name = "migration_test_v8_to_v9.db"
        context.deleteDatabase(v8Name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(v8Name)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `business_transactions` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `syncId` TEXT NOT NULL,
                                `type` TEXT NOT NULL,
                                `amountPaisa` INTEGER NOT NULL,
                                `categoryKey` TEXT NOT NULL,
                                `dateEpochMillis` INTEGER NOT NULL,
                                `description` TEXT NOT NULL,
                                `partyName` TEXT NOT NULL,
                                `paymentMethod` TEXT NOT NULL,
                                `referenceCode` TEXT NOT NULL,
                                `createdAt` INTEGER NOT NULL,
                                `updatedAtMillis` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_business_transactions_syncId` ON `business_transactions` (`syncId`)")
                        db.execSQL(
                            """
                            INSERT INTO `business_transactions`
                            (`id`, `syncId`, `type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`, `updatedAtMillis`)
                            VALUES (1, 'tx_existing_1', 'INCOME', 550000, 'sales', 1730000000000, 'পুরনো বিক্রয়', 'করিম', 'CASH', 'INC-1', 1730000000000, 1730000000000)
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        HisabDatabase.MIGRATION_8_9.migrate(rawDb)

        rawDb.query("SELECT description, amountPaisa FROM business_transactions").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("পুরনো বিক্রয়", cursor.getString(0))
            assertEquals(550000L, cursor.getLong(1))
        }
        rawDb.execSQL(
            """
            INSERT INTO `ai_chat_messages` (`ownerScope`, `mode`, `role`, `content`, `createdAtMillis`)
            VALUES ('guest', 'STUDENT', 'USER', 'জাবেদা কী?', 1730000001000)
            """.trimIndent()
        )
        rawDb.query("SELECT content FROM ai_chat_messages WHERE ownerScope='guest' AND mode='STUDENT'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("জাবেদা কী?", cursor.getString(0))
        }
        rawDb.close()
        helper.close()
        context.deleteDatabase(v8Name)
    }

    @Test
    fun aiAssistantScreen_displaysBengaliBusinessErrorRetryAndStudentTutorStates() {
        var retried = false
        val failedState = AiAssistantUiState(
            messages = listOf(
                AiChatMessage(
                    id = 1L,
                    ownerScope = "uid:u1",
                    mode = AppMode.BUSINESS,
                    role = AiChatRole.USER,
                    content = "আমার লাভ কত?"
                )
            ),
            errorKind = AiErrorKind.OFFLINE,
            lastFailedPrompt = "আমার লাভ কত?",
            isReportContextAllowed = true,
            isContextBlockedByMismatch = false
        )

        composeTestRule.setContent {
            val strings = stringsFor(AppLanguage.BN)
            androidx.compose.runtime.CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalAppLanguage provides AppLanguage.BN
            ) {
                HisabBondhuTheme {
                    AiAssistantScreen(
                        mode = AppMode.BUSINESS,
                        aiState = failedState,
                        onBack = {},
                        onInputChange = {},
                        onSendPrompt = {},
                        onRetry = { retried = true },
                        onClearChat = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("ai_mode_badge").assertTextContains("ব্যবসা মোড")
        composeTestRule.onNodeWithTag("ai_user_message_bubble").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_error_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_retry_button").performClick()
        assertTrue(retried)
    }

    @Test
    fun aiAssistantScreen_studentModeShowsTutorBadgeAndEnglishStarterPrompts() {
        var clickedPrompt: String? = null
        composeTestRule.setContent {
            val strings = stringsFor(AppLanguage.EN)
            androidx.compose.runtime.CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalAppLanguage provides AppLanguage.EN
            ) {
                HisabBondhuTheme {
                    AiAssistantScreen(
                        mode = AppMode.STUDENT,
                        aiState = AiAssistantUiState(isReportContextAllowed = false),
                        onBack = {},
                        onInputChange = {},
                        onSendPrompt = { clickedPrompt = it },
                        onRetry = {},
                        onClearChat = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("ai_mode_badge").assertTextContains("Student Mode")
        composeTestRule.onNodeWithTag("ai_context_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_empty_state")
            .performScrollToNode(hasTestTag("ai_starter_prompt_0"))
        composeTestRule.onNodeWithTag("ai_starter_prompt_0").performClick()
        assertTrue(!clickedPrompt.isNullOrBlank())
    }

    private fun fakeAiService(reply: String) = object : AccountingAiService {
        override suspend fun streamReply(
            mode: AppMode,
            language: AppLanguage,
            history: List<AiChatMessage>,
            userPrompt: String,
            financialContextBlock: String,
            onChunk: (String) -> Unit
        ): String {
            onChunk(reply)
            return reply
        }
    }
}
