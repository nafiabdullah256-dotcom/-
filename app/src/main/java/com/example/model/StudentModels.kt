package com.example.model

/**
 * Progressive levels for the Comprehensive Student Accounting System.
 */
enum class CurriculumLevel(
    val number: Int,
    val title: LocalizedText,
    val shortTitle: LocalizedText,
    val subtitle: LocalizedText,
    val tier: DifficultyTier
) {
    LEVEL_1_FUNDAMENTALS(
        number = 1,
        title = LocalizedText("স্তর ১ — মৌলিক হিসাববিজ্ঞান", "Level 1 — Fundamentals"),
        shortTitle = LocalizedText("স্তর ১", "L1"),
        subtitle = LocalizedText("নীতিমালা, হিসাব সমীকরণ, ডেবিট-ক্রেডিট ও হিসাবচক্র", "Principles, equation, Dr/Cr rules & cycle"),
        tier = DifficultyTier.BEGINNER
    ),
    LEVEL_2_FINANCIAL_ACCOUNTING(
        number = 2,
        title = LocalizedText("স্তর ২ — আর্থিক হিসাববিজ্ঞান", "Level 2 — Financial Accounting"),
        shortTitle = LocalizedText("স্তর ২", "L2"),
        subtitle = LocalizedText("জাবেদা, খতিয়ান, নগদান বই, রেওয়ামিল, সমন্বয় ও ব্যাংক সমন্বয়", "Journals, ledger, cash book, TB & adjustments"),
        tier = DifficultyTier.INTERMEDIATE
    ),
    LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION(
        number = 3,
        title = LocalizedText("স্তর ৩ — সম্পদ, দায় ও অবচয়", "Level 3 — Assets, Liabilities & Depreciation"),
        shortTitle = LocalizedText("স্তর ৩", "L3"),
        subtitle = LocalizedText("স্থায়ী সম্পদ, অবচয় (SLM/WDV), ঋণ, সুদ ও মালিকানা স্বত্ব", "Fixed assets, depreciation, loans & equity"),
        tier = DifficultyTier.INTERMEDIATE
    ),
    LEVEL_4_FINANCIAL_STATEMENTS(
        number = 4,
        title = LocalizedText("স্তর ৪ — আর্থিক বিবরণী", "Level 4 — Financial Statements"),
        shortTitle = LocalizedText("স্তর ৪", "L4"),
        subtitle = LocalizedText("ক্রয়-বিক্রয়, লাভ-ক্ষতি, উদ্বৃত্তপত্র, নগদ প্রবাহ ও অনুপাত", "Trading, P&L, balance sheet, cash flow & ratios"),
        tier = DifficultyTier.INTERMEDIATE
    ),
    LEVEL_5_ADVANCED_ACCOUNTING(
        number = 5,
        title = LocalizedText("স্তর ৫ — উচ্চতর হিসাববিজ্ঞান", "Level 5 — Advanced Accounting"),
        shortTitle = LocalizedText("স্তর ৫", "L5"),
        subtitle = LocalizedText("অংশীদারি, কোম্পানি, ব্যয়, ব্যবস্থাপনা ও আর্থিক ব্যবস্থাপনা", "Partnership, company, cost & management"),
        tier = DifficultyTier.ADVANCED
    ),
    LEVEL_6_SPECIALIZED_ACCOUNTING(
        number = 6,
        title = LocalizedText("স্তর ৬ — বিশেষায়িত হিসাববিজ্ঞান", "Level 6 — Specialized Accounting"),
        shortTitle = LocalizedText("স্তর ৬", "L6"),
        subtitle = LocalizedText("মজুদ মূল্যায়ন, উৎপাদন, বেতন, কর-ভ্যাট, নিরীক্ষা ও AIS", "Inventory, payroll, tax/VAT, audit & AIS"),
        tier = DifficultyTier.ADVANCED
    )
}

enum class DifficultyTier(val label: LocalizedText) {
    BEGINNER(LocalizedText("প্রাথমিক", "Introductory")),
    INTERMEDIATE(LocalizedText("মাধ্যমিক", "Intermediate")),
    ADVANCED(LocalizedText("উচ্চতর", "Advanced"))
}

enum class StudentAccountCategory(
    val label: LocalizedText,
    val normalSide: EntrySide
) {
    ASSET(LocalizedText("সম্পদ", "Asset"), EntrySide.DEBIT),
    CONTRA_ASSET(LocalizedText("বিপরীত সম্পদ", "Contra Asset"), EntrySide.CREDIT),
    LIABILITY(LocalizedText("দায়", "Liability"), EntrySide.CREDIT),
    EQUITY(LocalizedText("মালিকানা স্বত্ব", "Equity"), EntrySide.CREDIT),
    DRAWINGS(LocalizedText("উত্তোলন", "Drawings"), EntrySide.DEBIT),
    REVENUE(LocalizedText("আয়", "Revenue"), EntrySide.CREDIT),
    EXPENSE(LocalizedText("ব্যয়", "Expense"), EntrySide.DEBIT)
}

enum class EntrySide(val label: LocalizedText, val shortLabel: LocalizedText) {
    DEBIT(LocalizedText("ডেবিট", "Debit"), LocalizedText("ডে.", "Dr.")),
    CREDIT(LocalizedText("ক্রেডিট", "Credit"), LocalizedText("ক্রে.", "Cr."))
}

data class LessonContent(
    val id: String,
    val level: CurriculumLevel,
    val difficulty: DifficultyTier,
    val title: LocalizedText,
    val summary: LocalizedText,
    val keyConcepts: List<LocalizedText>,
    val formulaOrRule: LocalizedText? = null,
    val workedExample: LocalizedText,
    val bangladeshNote: LocalizedText? = null,
    val aiTutorPrompt: LocalizedText,
    val estimatedMinutes: Int = 5,
    val keywords: String = ""
)

// --- Workshop Models ---

data class WorkshopAccount(
    val code: String,
    val name: LocalizedText,
    val category: StudentAccountCategory
)

data class PracticeJournalLine(
    val accountCode: String,
    val debitPaisa: Long = 0L,
    val creditPaisa: Long = 0L
)

data class PracticeJournalEntry(
    val id: Long = 0L,
    val dateLabel: String,
    val narration: String,
    val entryTag: String = "JOURNAL",
    val lines: List<PracticeJournalLine>,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val totalDebitPaisa: Long get() = lines.sumOf { it.debitPaisa }
    val totalCreditPaisa: Long get() = lines.sumOf { it.creditPaisa }
    val isBalanced: Boolean get() = totalDebitPaisa > 0L && totalDebitPaisa == totalCreditPaisa
}

data class PracticeLedgerPosting(
    val entryId: Long,
    val dateLabel: String,
    val counterParticular: String,
    val narration: String,
    val side: EntrySide,
    val amountPaisa: Long
)

data class PracticeLedgerAccount(
    val account: WorkshopAccount,
    val debitPostings: List<PracticeLedgerPosting>,
    val creditPostings: List<PracticeLedgerPosting>,
    val totalDebitPaisa: Long,
    val totalCreditPaisa: Long,
    val closingBalancePaisa: Long,
    val closingSide: EntrySide?
)

data class PracticeTrialBalanceRow(
    val account: WorkshopAccount,
    val debitBalancePaisa: Long,
    val creditBalancePaisa: Long
)

data class PracticeTrialBalance(
    val rows: List<PracticeTrialBalanceRow>,
    val totalDebitPaisa: Long,
    val totalCreditPaisa: Long,
    val isBalanced: Boolean,
    val differencePaisa: Long
)

sealed interface JournalValidationResult {
    data class Valid(val totalAmountPaisa: Long) : JournalValidationResult
    data class Invalid(val reasons: List<LocalizedText>) : JournalValidationResult
}

enum class StudentDepreciationMethod(val label: LocalizedText) {
    STRAIGHT_LINE(LocalizedText("সরলরৈখিক পদ্ধতি (SLM)", "Straight Line (SLM)")),
    WRITTEN_DOWN_VALUE(LocalizedText("ক্রমহ্রাসমান জের (WDV)", "Written Down Value (WDV)"))
}

data class DepreciationScheduleYear(
    val year: Int,
    val openingBookValuePaisa: Long,
    val depreciationPaisa: Long,
    val accumulatedDepreciationPaisa: Long,
    val closingBookValuePaisa: Long
)

data class DepreciationResult(
    val method: StudentDepreciationMethod,
    val schedule: List<DepreciationScheduleYear>,
    val totalDepreciationPaisa: Long
)

data class AssetDisposalResult(
    val netBookValuePaisa: Long,
    val gainOrLossPaisa: Long, // positive = gain, negative = loss, 0 = break-even
    val journalLines: List<PracticeJournalLine>
)

data class LoanRepaymentYear(
    val period: Int,
    val openingPrincipalPaisa: Long,
    val paymentPaisa: Long,
    val interestPaisa: Long,
    val principalRepaidPaisa: Long,
    val closingPrincipalPaisa: Long
)

data class LoanCalculationResult(
    val simpleTotalInterestPaisa: Long,
    val periodicPaymentPaisa: Long,
    val totalPayablePaisa: Long,
    val totalInterestPaisa: Long,
    val schedule: List<LoanRepaymentYear>
)

data class CapitalEquityResult(
    val netProfitOrLossPaisa: Long,
    val endingEquityPaisa: Long,
    val accountingEquationAssetsCheckPaisa: Long? = null,
    val isEquationBalanced: Boolean = true
)

data class FinancialStatementsInput(
    val salesPaisa: Long = 0L,
    val salesReturnsPaisa: Long = 0L,
    val openingInventoryPaisa: Long = 0L,
    val purchasesPaisa: Long = 0L,
    val purchaseReturnsPaisa: Long = 0L,
    val directExpensesPaisa: Long = 0L,
    val closingInventoryPaisa: Long = 0L,
    val otherIncomePaisa: Long = 0L,
    val operatingExpensesPaisa: Long = 0L,
    val depreciationExpensePaisa: Long = 0L,
    val interestExpensePaisa: Long = 0L,
    val nonCurrentAssetsGrossPaisa: Long = 0L,
    val accumulatedDepreciationPaisa: Long = 0L,
    val cashAndBankPaisa: Long = 0L,
    val receivablesPaisa: Long = 0L,
    val prepaidExpensesPaisa: Long = 0L,
    val payablesPaisa: Long = 0L,
    val shortTermLoansPaisa: Long = 0L,
    val longTermLoansPaisa: Long = 0L,
    val openingCapitalPaisa: Long = 0L,
    val additionalCapitalPaisa: Long = 0L,
    val drawingsPaisa: Long = 0L
)

data class FinancialStatementsResult(
    val netSalesPaisa: Long,
    val netPurchasesPaisa: Long,
    val costOfGoodsSoldPaisa: Long,
    val grossProfitPaisa: Long,
    val totalOperatingAndOtherExpensesPaisa: Long,
    val netProfitPaisa: Long,
    val netNonCurrentAssetsPaisa: Long,
    val totalCurrentAssetsPaisa: Long,
    val totalAssetsPaisa: Long,
    val totalCurrentLiabilitiesPaisa: Long,
    val totalLiabilitiesPaisa: Long,
    val endingEquityPaisa: Long,
    val totalLiabilitiesAndEquityPaisa: Long,
    val isBalanceSheetBalanced: Boolean,
    val balanceDifferencePaisa: Long,
    val workingCapitalPaisa: Long,
    val currentRatio: Double?,
    val quickRatio: Double?,
    val grossProfitMarginPct: Double?,
    val netProfitMarginPct: Double?,
    val debtToEquityRatio: Double?,
    val returnOnEquityPct: Double?,
    val cashFlowProfitDifferenceNote: LocalizedText
)

enum class StudentInventoryMethod(val label: LocalizedText) {
    FIFO(LocalizedText("FIFO (প্রথমে আসা, প্রথমে যাওয়া)", "FIFO (First-In, First-Out)")),
    WEIGHTED_AVERAGE(LocalizedText("ভারযুক্ত গড় পদ্ধতি", "Weighted Average"))
}

enum class InventoryEventType { PURCHASE, SALE }

data class StudentInventoryEvent(
    val label: String,
    val type: InventoryEventType,
    val quantity: Long,
    val unitCostPaisa: Long = 0L
)

data class InventoryValuationStep(
    val label: String,
    val type: InventoryEventType,
    val quantity: Long,
    val transactionCostPaisa: Long,
    val remainingUnits: Long,
    val remainingValuePaisa: Long
)

data class InventoryValuationResult(
    val method: StudentInventoryMethod,
    val totalPurchasesUnits: Long,
    val totalPurchasesCostPaisa: Long,
    val totalSoldUnits: Long,
    val costOfGoodsSoldPaisa: Long,
    val endingUnits: Long,
    val endingInventoryValuePaisa: Long,
    val steps: List<InventoryValuationStep>,
    val error: LocalizedText? = null
)

enum class WorkshopTab(val label: LocalizedText) {
    JOURNAL(LocalizedText("জাবেদা", "Journal")),
    LEDGER(LocalizedText("খতিয়ান", "Ledger")),
    TRIAL_BALANCE(LocalizedText("রেওয়ামিল", "Trial Bal.")),
    ASSETS_DEP(LocalizedText("সম্পদ ও অবচয়", "Assets/Dep.")),
    LOANS_CAPITAL(LocalizedText("ঋণ ও মূলধন", "Loans/Cap.")),
    STATEMENTS(LocalizedText("আর্থিক বিবরণী", "Statements")),
    INVENTORY(LocalizedText("মজুদ মূল্যায়ন", "Inventory"))
}

// --- Quiz & Assessment Models ---

enum class QuizQuestionType(val label: LocalizedText) {
    MCQ(LocalizedText("বহুনির্বাচনী (MCQ)", "MCQ")),
    TRUE_FALSE(LocalizedText("সত্য / মিথ্যা", "True / False")),
    NUMERICAL(LocalizedText("গাণিতিক সমস্যা", "Numerical")),
    JOURNAL_ENTRY(LocalizedText("জাবেদা অনুশীলন", "Journal Entry")),
    LEDGER_TRIAL_BALANCE(LocalizedText("খতিয়ান ও রেওয়ামিল", "Ledger / TB")),
    FINANCIAL_STATEMENT(LocalizedText("আর্থিক বিবরণী", "Statements"))
}

/**
 * Single source of truth for Student Mode assessment rules and quiz counts.
 */
object QuizPolicy {
    const val PASS_PERCENTAGE: Int = 70
    val QUESTION_COUNT_OPTIONS: List<Int> = listOf(10, 20, 30, 40, 50)
    const val DEFAULT_QUESTION_COUNT: Int = 10

    fun scorePercent(correct: Int, total: Int): Int =
        if (total > 0) (correct * 100) / total else 0

    fun isPassing(scorePercent: Int): Boolean = scorePercent >= PASS_PERCENTAGE
}

data class QuizQuestion(
    val id: String,
    val level: CurriculumLevel,
    val topicId: String,
    val topicLabel: LocalizedText,
    val type: QuizQuestionType,
    val difficulty: DifficultyTier,
    val prompt: LocalizedText,
    val options: List<LocalizedText> = emptyList(),
    val correctOptionIndex: Int = 0,
    val expectedNumericalTaka: Long? = null,
    val hint: LocalizedText,
    val explanation: LocalizedText
)

data class QuizAttemptSummary(
    val id: Long,
    val levelName: String,
    val topicId: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePercent: Int,
    val completedAtMillis: Long
)

data class TopicPerformance(
    val level: CurriculumLevel,
    val attempts: Int,
    val totalQuestions: Int,
    val correctAnswers: Int
) {
    val accuracyPercent: Int
        get() = if (totalQuestions > 0) (correctAnswers * 100) / totalQuestions else 0
}

data class StudentProgressSnapshot(
    val completedLessonIds: Set<String> = emptySet(),
    val lastOpenedLessonId: String? = null,
    val quizAttempts: List<QuizAttemptSummary> = emptyList(),
    val practiceEntryCount: Int = 0
) {
    fun completionPercent(totalLessons: Int): Int {
        if (totalLessons <= 0) return 0
        return ((completedLessonIds.size.coerceAtMost(totalLessons) * 100f) / totalLessons).toInt()
    }

    fun completionFraction(totalLessons: Int): Float {
        if (totalLessons <= 0) return 0f
        return (completedLessonIds.size.toFloat() / totalLessons).coerceIn(0f, 1f)
    }

    val averageQuizScore: Int
        get() {
            if (quizAttempts.isEmpty()) return 0
            return quizAttempts.sumOf { it.scorePercent } / quizAttempts.size
        }
}

data class StudentLearningUiState(
    val progress: StudentProgressSnapshot = StudentProgressSnapshot(),
    val practiceEntries: List<PracticeJournalEntry> = emptyList(),
    val activeCurriculumLevel: CurriculumLevel? = null,
    val curriculumSearchQuery: String = "",
    val curriculumDifficultyFilter: DifficultyTier? = null,
    val activeWorkshopTab: WorkshopTab = WorkshopTab.JOURNAL,
    val activeQuizLevel: CurriculumLevel? = null,
    val activeQuizChapterId: String? = null,
    val quizDifficultyFilter: DifficultyTier? = null,
    val quizTypeFilter: QuizQuestionType? = null
)
