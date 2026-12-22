package com.example

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.TransactionRepository
import com.example.data.student.StudentCurriculumCatalog
import com.example.data.student.StudentLearningRepository
import com.example.data.student.StudentQuizBank
import com.example.domain.PartyValidator
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.example.model.AppScreen
import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.MainTab
import com.example.model.QuizPolicy
import com.example.model.TransactionType
import com.example.model.WorkshopTab
import com.example.ui.localization.BengaliStrings
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.ai
import com.example.viewmodel.HisabBondhuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RealDeviceFixesAndChapterQuizRobolectricTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var studentRepo: StudentLearningRepository
    private lateinit var txRepo: TransactionRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        studentRepo = StudentLearningRepository(db.studentPracticeDao())
        txRepo = TransactionRepository(db.transactionDao(), context, db.syncDao())
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    // ==================== TASK 0: Official App Name ====================

    @Test
    fun appBranding_usesOfficialNameWithoutAi() {
        assertEquals("হিসাব বন্ধু", context.getString(R.string.app_name))
        assertEquals("Hisab Bondhu Logo", context.getString(R.string.cd_app_logo))

        assertEquals("হিসাব বন্ধু", BengaliStrings.appName)
        assertFalse(BengaliStrings.welcomeTitle.contains("AI"))
        assertFalse(BengaliStrings.aboutSectionTitle.contains("AI"))
        assertFalse(BengaliStrings.ai.assistantLabel.contains("AI"))
        assertFalse(BengaliStrings.ai.businessCardTitle.contains("AI"))
        assertFalse(BengaliStrings.ai.studentCardTitle.contains("AI"))

        assertEquals("Hisab Bondhu", EnglishStrings.appName)
        assertFalse(EnglishStrings.welcomeTitle.contains("AI"))
        assertFalse(EnglishStrings.aboutSectionTitle.contains("AI"))
        assertFalse(EnglishStrings.ai.assistantLabel.contains("AI"))
        assertFalse(EnglishStrings.ai.businessCardTitle.contains("AI"))
        assertFalse(EnglishStrings.ai.studentCardTitle.contains("AI"))
    }

    // ==================== TASK 1: Navigation & State Restoration ====================

    @Test
    fun savedStateHandle_restoresScreenModeTabAndSkipsSplashAfterOnboarding() = runTest {
        val handle = SavedStateHandle()
        val vm1 = HisabBondhuViewModel(
            repository = txRepo,
            studentLearningRepository = studentRepo,
            savedStateHandle = handle
        )
        advanceUntilIdle()

        vm1.selectModeAndEnter(AppMode.STUDENT)
        vm1.setLanguage(AppLanguage.EN)
        vm1.openStudentLesson("l1_equation")
        advanceUntilIdle()

        // Simulate process death & recreation with same SavedStateHandle
        val vm2 = HisabBondhuViewModel(
            repository = txRepo,
            studentLearningRepository = studentRepo,
            savedStateHandle = handle
        )
        advanceUntilIdle()

        assertEquals(AppScreen.StudentLessonDetail("l1_equation"), vm2.uiState.value.currentScreen)
        assertEquals(AppMode.STUDENT, vm2.uiState.value.selectedMode)
        assertEquals(AppLanguage.EN, vm2.uiState.value.language)
        assertEquals(true, handle.get<Boolean>(HisabBondhuViewModel.KEY_COMPLETED_ONBOARDING))
    }

    @Test
    fun savedStateHandle_restoresChapterQuizAndDraftInputsWithoutDuplicatingTransactions() = runTest {
        val handle = SavedStateHandle()
        val vm1 = HisabBondhuViewModel(
            repository = txRepo,
            studentLearningRepository = studentRepo,
            savedStateHandle = handle
        )
        advanceUntilIdle()

        val initialCount = txRepo.allRecords.first().size
        vm1.selectModeAndEnter(AppMode.STUDENT)
        vm1.openStudentChapterQuiz("l2_brs")
        vm1.updateAiInput("ব্যাংক সমন্বয় বিবরণী বুঝিয়ে দাও")
        vm1.updateCurriculumSearch("অবচয়")
        vm1.selectWorkshopTab(WorkshopTab.LEDGER)
        advanceUntilIdle()

        val vm2 = HisabBondhuViewModel(
            repository = txRepo,
            studentLearningRepository = studentRepo,
            savedStateHandle = handle
        )
        advanceUntilIdle()

        assertEquals(
            AppScreen.StudentQuiz(
                initialLevel = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
                initialLessonId = "l2_brs"
            ),
            vm2.uiState.value.currentScreen
        )
        assertEquals("l2_brs", vm2.uiState.value.studentState.activeQuizChapterId)
        assertEquals("ব্যাংক সমন্বয় বিবরণী বুঝিয়ে দাও", vm2.uiState.value.aiState.inputText)
        assertEquals("অবচয়", vm2.uiState.value.studentState.curriculumSearchQuery)
        assertEquals(WorkshopTab.LEDGER, vm2.uiState.value.studentState.activeWorkshopTab)
        assertEquals(initialCount, txRepo.allRecords.first().size)

        // Back from chapter quiz returns straight to that chapter lesson
        vm2.navigateBack()
        assertEquals(AppScreen.StudentLessonDetail("l2_brs"), vm2.uiState.value.currentScreen)
    }

    @Test
    fun finishSplash_whenOnboardingAlreadyCompleted_goesDirectToMain() = runTest {
        val handle = SavedStateHandle(mapOf(HisabBondhuViewModel.KEY_COMPLETED_ONBOARDING to true))
        val vm = HisabBondhuViewModel(savedStateHandle = handle)
        advanceUntilIdle()
        assertEquals(AppScreen.Main, vm.uiState.value.currentScreen)

        val freshVm = HisabBondhuViewModel(savedStateHandle = SavedStateHandle())
        freshVm.finishSplash()
        assertEquals(AppScreen.Welcome, freshVm.uiState.value.currentScreen)
    }

    // ==================== TASK 2: Bengali & English Voice Typing Integrity ====================

    @Test
    fun textInputs_preserveBengaliAndEnglishVoiceTextWithoutStripping() = runTest {
        val vm = HisabBondhuViewModel()
        val bengaliVoice = "আজকের নগদ বিক্রয় দুই হাজার পাঁচ শত টাকা"
        val englishVoice = "Cash sale received from Karim Traders"

        vm.openAddTransactionForm(TransactionType.INCOME)
        vm.updateFormDescription(bengaliVoice)
        assertEquals(bengaliVoice, vm.uiState.value.formState?.description)

        vm.updateFormPartyName(englishVoice)
        assertEquals(englishVoice, vm.uiState.value.formState?.partyName)

        vm.updateAiInput(bengaliVoice)
        assertEquals(bengaliVoice, vm.uiState.value.aiState.inputText)

        vm.updateInventorySearchQuery("চাল ২৫ কেজি")
        assertEquals("চাল ২৫ কেজি", vm.uiState.value.inventorySearchQuery)

        vm.updateCurriculumSearch("হিসাব সমীকরণ")
        assertEquals("হিসাব সমীকরণ", vm.uiState.value.studentState.curriculumSearchQuery)

        // Phone normalization accepts Bengali digits + spaces from voice dictation
        assertEquals("01712345678", PartyValidator.normalizePhoneDigits("০১৭১২ ৩৪৫৬৭৮"))
    }

    // ==================== TASK 3: Chapter-Based Quiz System ====================

    @Test
    fun quizBank_everyQuestionMapsToRealLesson_andChapterFilterIsStrict() {
        StudentQuizBank.allQuestions.forEach { q ->
            assertNotNull("Missing lesson for ${q.id}: ${q.topicId}", StudentCurriculumCatalog.getLesson(q.topicId))
        }

        val chapterQuestions = StudentQuizBank.questionsForChapter("l1_equation")
        assertTrue(chapterQuestions.isNotEmpty())
        assertTrue(chapterQuestions.all { it.topicId == "l1_equation" })
    }

    @Test
    fun quizBank_selectBalancedQuestions_balancesTiersAndNeverInventsFiller() {
        val fullPool = StudentQuizBank.allQuestions
        val pick10 = StudentQuizBank.selectBalancedQuestions(fullPool, 10)
        assertEquals(10, pick10.size)
        val tiers = pick10.map { it.difficulty }.toSet()
        assertTrue(tiers.contains(DifficultyTier.BEGINNER))
        assertTrue(tiers.contains(DifficultyTier.INTERMEDIATE))
        assertTrue(tiers.contains(DifficultyTier.ADVANCED))

        // Requesting 50 when only 36 verified exist returns strictly 36 (zero irrelevant filler)
        val pick50 = StudentQuizBank.selectBalancedQuestions(fullPool, 50)
        assertEquals(fullPool.size, pick50.size)

        // Chapter with 1 verified question returns strictly 1 when 10/20/30/40/50 requested
        val chapterPool = StudentQuizBank.questionsForChapter("l2_brs")
        QuizPolicy.QUESTION_COUNT_OPTIONS.forEach { req ->
            val selected = StudentQuizBank.selectBalancedQuestions(chapterPool, req)
            assertEquals(chapterPool.size, selected.size)
            assertTrue(selected.all { it.topicId == "l2_brs" })
        }
    }

    @Test
    fun quizPolicy_passFailThresholdsAreConsistent() {
        assertEquals(listOf(10, 20, 30, 40, 50), QuizPolicy.QUESTION_COUNT_OPTIONS)
        assertEquals(70, QuizPolicy.PASS_PERCENTAGE)
        assertFalse(QuizPolicy.isPassing(69))
        assertTrue(QuizPolicy.isPassing(70))
        assertTrue(QuizPolicy.isPassing(100))
        assertEquals(0, QuizPolicy.scorePercent(0, 0))
        assertEquals(70, QuizPolicy.scorePercent(7, 10))
    }

    @Test
    fun chapterQuizAttempts_persistOwnerScopedInRoomAndStayIsolatedFromBusiness() = runTest {
        val txBefore = txRepo.allRecords.first().size
        studentRepo.saveQuizAttempt(
            ownerScope = "user_a",
            levelName = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING.name,
            topicId = "l2_brs",
            difficulty = "BALANCED",
            totalQuestions = 10,
            correctCount = 8
        )
        studentRepo.saveQuizAttempt(
            ownerScope = "user_b",
            levelName = CurriculumLevel.LEVEL_1_FUNDAMENTALS.name,
            topicId = "l1_equation",
            difficulty = "BALANCED",
            totalQuestions = 10,
            correctCount = 5
        )

        val userA = studentRepo.observeProgress("user_a").first().quizAttempts
        val userB = studentRepo.observeProgress("user_b").first().quizAttempts

        assertEquals(1, userA.size)
        assertEquals("l2_brs", userA.first().topicId)
        assertEquals(80, userA.first().scorePercent)
        assertTrue(QuizPolicy.isPassing(userA.first().scorePercent))

        assertEquals(1, userB.size)
        assertEquals("l1_equation", userB.first().topicId)
        assertEquals(50, userB.first().scorePercent)
        assertFalse(QuizPolicy.isPassing(userB.first().scorePercent))

        // Verify Business Mode transactions were completely untouched
        assertEquals(txBefore, txRepo.allRecords.first().size)
    }

    @Test
    fun savedStateHandle_businessTabAndDetailRouteWaitStatePreserved() = runTest {
        val handle = SavedStateHandle()
        val vm1 = HisabBondhuViewModel(savedStateHandle = handle)
        advanceUntilIdle()
        vm1.selectModeAndEnter(AppMode.BUSINESS)
        vm1.selectTab(MainTab.PARTIES)
        vm1.openProductDetail(42L)
        advanceUntilIdle()

        val vm2 = HisabBondhuViewModel(savedStateHandle = handle)
        advanceUntilIdle()
        assertEquals(AppScreen.ProductDetail(42L), vm2.uiState.value.currentScreen)
        assertEquals(AppMode.BUSINESS, vm2.uiState.value.selectedMode)
        assertEquals(MainTab.PARTIES, vm2.uiState.value.activeTab)
        assertFalse(vm2.uiState.value.isProductsLoaded)
        assertNull(vm2.uiState.value.products.firstOrNull { it.id == 42L })
    }
}
