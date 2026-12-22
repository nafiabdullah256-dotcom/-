package com.example

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.TransactionEntity
import com.example.data.student.StudentAccountsCatalog
import com.example.data.student.StudentLearningRepository
import com.example.domain.StudentAccountingEngine
import com.example.model.AppMode
import com.example.model.AppScreen
import com.example.model.CurriculumLevel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric tests verifying Student Mode Room persistence, owner-scope isolation,
 * Business Mode isolation, and AI Tutor context isolation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudentModeRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var repo: StudentLearningRepository
    private lateinit var viewModelStore: ViewModelStore
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = StudentLearningRepository(db.studentPracticeDao())
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun lessonProgressAndQuizAttempts_persistPerOwnerScope() = runTest {
        repo.markLessonOpened("guest", "l1_equation", now = 1000L)
        repo.setLessonCompleted("guest", "l1_equation", completed = true, now = 2000L)
        repo.saveQuizAttempt(
            ownerScope = "guest",
            levelName = CurriculumLevel.LEVEL_1_FUNDAMENTALS.name,
            topicId = "ALL",
            difficulty = "ALL",
            totalQuestions = 6,
            correctCount = 5,
            now = 3000L
        )

        repo.setLessonCompleted("uid_student_1", "l2_brs", completed = true, now = 4000L)

        val guestProgress = repo.observeProgress("guest").first()
        assertEquals(setOf("l1_equation"), guestProgress.completedLessonIds)
        assertEquals("l1_equation", guestProgress.lastOpenedLessonId)
        assertEquals(1, guestProgress.quizAttempts.size)
        assertEquals(83, guestProgress.quizAttempts.first().scorePercent)

        val userProgress = repo.observeProgress("uid_student_1").first()
        assertEquals(setOf("l2_brs"), userProgress.completedLessonIds)
        assertTrue(userProgress.quizAttempts.isEmpty())
    }

    @Test
    fun practiceWorkshop_neverTouchesBusinessTransactionsTable() = runTest {
        // Seed a real Business Mode transaction
        db.transactionDao().insert(
            TransactionEntity(
                type = "INCOME",
                amountPaisa = 999_000L,
                categoryKey = "sales",
                dateEpochMillis = 1700000000000L,
                description = "Real Shop Sale",
                partyName = "Cash Customer",
                paymentMethod = "CASH",
                referenceCode = "INC-REAL-1"
            )
        )

        // Load full Student sample cycle & clear it
        repo.loadSampleCycle("guest")
        val entries = repo.observePracticeEntries("guest").first()
        assertEquals(8, entries.size)

        val ledgers = StudentAccountingEngine.buildLedgers(entries, StudentAccountsCatalog.byCode)
        val tb = StudentAccountingEngine.buildTrialBalance(ledgers)
        assertTrue(tb.isBalanced)

        repo.clearPracticeEntries("guest")
        assertTrue(repo.observePracticeEntries("guest").first().isEmpty())

        // Business Mode transaction remains completely untouched
        val businessRows = db.transactionDao().observeAll().first()
        assertEquals(1, businessRows.size)
        assertEquals("Real Shop Sale", businessRows.first().description)
        assertEquals(999_000L, businessRows.first().amountPaisa)
    }

    @Test
    fun askAiTutorAboutTopic_switchesToStudentModeAndBlocksBusinessReportContext() = runTest {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return HisabBondhuViewModel(studentLearningRepository = repo) as T
            }
        }
        val viewModel = ViewModelProvider(viewModelStore, factory)[HisabBondhuViewModel::class.java]
        advanceUntilIdle()

        viewModel.askAiTutorAboutTopic(
            topicTitle = "Straight Line Depreciation",
            levelLabel = "Level 3",
            difficultyLabel = "Intermediate",
            suggestedPrompt = "Explain SLM depreciation with a ৳ example."
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AppMode.STUDENT, state.selectedMode)
        assertEquals(AppScreen.AiAssistant, state.currentScreen)
        assertFalse("Student AI Tutor must never attach Business Mode report context", state.aiState.isReportContextAllowed)
        assertTrue(state.aiState.inputText.contains("SLM depreciation"))
    }
}
