package com.example.model

enum class AppLanguage(val code: String, val nativeLabel: String) {
    BN("bn", "বাংলা"),
    EN("en", "English")
}

enum class AppMode {
    BUSINESS,
    STUDENT
}

enum class MainTab {
    DASHBOARD,
    ACTIVITY,
    PARTIES,
    PROFILE
}

sealed interface AppScreen {
    data object Splash : AppScreen
    data object Welcome : AppScreen
    data object Main : AppScreen
    data class ModuleDetail(val moduleId: StudentModuleId) : AppScreen
    data class PartyDetail(val partyId: Long) : AppScreen
    data object DueManagement : AppScreen
    data object FinancialReports : AppScreen
    data object Inventory : AppScreen
    data class ProductDetail(val productId: Long) : AppScreen
    data object AiAssistant : AppScreen
    data class StudentCurriculum(val initialLevel: CurriculumLevel? = null) : AppScreen
    data class StudentLessonDetail(val lessonId: String) : AppScreen
    data class StudentWorkshop(val initialTab: WorkshopTab = WorkshopTab.JOURNAL) : AppScreen
    data class StudentQuiz(
        val initialLevel: CurriculumLevel? = null,
        val initialLessonId: String? = null
    ) : AppScreen
}

enum class TransactionType {
    INCOME,
    EXPENSE,
    DUE
}

enum class TransactionFilter {
    ALL,
    INCOME,
    EXPENSE,
    DUE
}

enum class PaymentMethod {
    CASH,
    BKASH,
    NAGAD,
    BANK,
    CREDIT
}

data class LocalizedText(
    val bn: String,
    val en: String
) {
    fun get(language: AppLanguage): String = if (language == AppLanguage.BN) bn else en
}

data class TransactionItem(
    val id: String,
    val title: LocalizedText,
    val partyName: LocalizedText,
    val category: LocalizedText,
    val amount: LocalizedText,
    val type: TransactionType,
    val paymentMethod: PaymentMethod,
    val dateLabel: LocalizedText,
    val referenceCode: String,
    val note: LocalizedText
)

data class BusinessSnapshot(
    val businessName: LocalizedText,
    val ownerName: LocalizedText,
    val periodLabel: LocalizedText,
    val cashBalance: LocalizedText,
    val totalIncome: LocalizedText,
    val totalExpenses: LocalizedText,
    val outstandingDues: LocalizedText,
    val incomeGrowthBadge: LocalizedText,
    val expenseShareBadge: LocalizedText,
    val pendingInvoicesCount: LocalizedText,
    val incomeRatioVisual: Float,
    val expenseRatioVisual: Float,
    val duesRatioVisual: Float
)

enum class StudentModuleId {
    DEBIT_CREDIT,
    JOURNAL_ENTRIES,
    LEDGER,
    TRIAL_BALANCE,
    PRACTICE_EXERCISES
}

data class StudentModuleItem(
    val id: StudentModuleId,
    val title: LocalizedText,
    val subtitle: LocalizedText,
    val lessonCount: LocalizedText,
    val progressFraction: Float,
    val progressPercentLabel: LocalizedText
)

data class DebitCreditRule(
    val accountType: LocalizedText,
    val increaseRule: LocalizedText,
    val decreaseRule: LocalizedText,
    val example: LocalizedText
)

data class JournalEntrySample(
    val date: LocalizedText,
    val debitTitle: LocalizedText,
    val creditTitle: LocalizedText,
    val debitAmount: LocalizedText,
    val creditAmount: LocalizedText,
    val narration: LocalizedText
)

data class LedgerRowSample(
    val date: LocalizedText,
    val particular: LocalizedText,
    val amount: LocalizedText
)

data class TrialBalanceRowSample(
    val accountName: LocalizedText,
    val debitAmount: LocalizedText,
    val creditAmount: LocalizedText
)

data class PracticeExerciseSample(
    val id: String,
    val topicTag: LocalizedText,
    val difficulty: LocalizedText,
    val question: LocalizedText,
    val hint: LocalizedText,
    val solutionTitle: LocalizedText,
    val solutionDetail: LocalizedText
)
