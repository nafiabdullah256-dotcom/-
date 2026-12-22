package com.example.model

import java.math.BigDecimal

/**
 * Curated bilingual categories for Business Mode income, expense, and due records.
 */
data class CategoryOption(
    val key: String,
    val label: LocalizedText,
    val type: TransactionType
)

object BusinessCategories {
    const val CATEGORY_INVENTORY_SALE = "inventory_sale"
    const val CATEGORY_INVENTORY_PURCHASE = "inventory_purchase"

    val incomeCategories = listOf(
        CategoryOption("sales", LocalizedText("বিক্রয়", "Sales"), TransactionType.INCOME),
        CategoryOption(CATEGORY_INVENTORY_SALE, LocalizedText("পণ্য বিক্রয় (ইনভেন্টরি)", "Inventory Sale"), TransactionType.INCOME),
        CategoryOption("online_sales", LocalizedText("অনলাইন বিক্রয়", "Online Sales"), TransactionType.INCOME),
        CategoryOption("service", LocalizedText("সেবা আয়", "Service Income"), TransactionType.INCOME),
        CategoryOption("due_collection", LocalizedText("বকেয়া আদায়", "Due Collection"), TransactionType.INCOME),
        CategoryOption("other_income", LocalizedText("অন্যান্য আয়", "Other Income"), TransactionType.INCOME)
    )

    val expenseCategories = listOf(
        CategoryOption("purchase", LocalizedText("পণ্য ক্রয়", "Purchase"), TransactionType.EXPENSE),
        CategoryOption(CATEGORY_INVENTORY_PURCHASE, LocalizedText("স্টক ক্রয় (সম্পদ)", "Stock Purchase (Asset)"), TransactionType.EXPENSE),
        CategoryOption("rent", LocalizedText("ভাড়া", "Rent"), TransactionType.EXPENSE),
        CategoryOption("salary", LocalizedText("বেতন", "Salary"), TransactionType.EXPENSE),
        CategoryOption("utility", LocalizedText("ইউটিলিটি বিল", "Utilities"), TransactionType.EXPENSE),
        CategoryOption("transport", LocalizedText("পরিবহন", "Transport"), TransactionType.EXPENSE),
        CategoryOption("marketing", LocalizedText("বিপণন", "Marketing"), TransactionType.EXPENSE),
        CategoryOption("other_expense", LocalizedText("অন্যান্য ব্যয়", "Other Expense"), TransactionType.EXPENSE)
    )

    val dueCategories = listOf(
        CategoryOption("receivable", LocalizedText("প্রাপ্য হিসাব", "Receivable"), TransactionType.DUE)
    )

    fun forType(type: TransactionType): List<CategoryOption> = when (type) {
        TransactionType.INCOME -> incomeCategories
        TransactionType.EXPENSE -> expenseCategories
        TransactionType.DUE -> dueCategories
    }

    fun labelFor(key: String, type: TransactionType, language: AppLanguage): String {
        val all = incomeCategories + expenseCategories + dueCategories
        return all.firstOrNull { it.key == key }?.label?.get(language)
            ?: forType(type).firstOrNull()?.label?.get(language)
            ?: key
    }
}

/**
 * Live editable Business Mode transaction record backed by Room local storage.
 */
data class BusinessRecord(
    val id: Long = 0L,
    val type: TransactionType,
    val amountPaisa: Long,
    val categoryKey: String,
    val dateEpochMillis: Long,
    val description: String,
    val partyName: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val referenceCode: String = ""
)

/**
 * Exact financial totals computed strictly from stored BusinessRecord entries.
 * Balance = Total Income - Total Expenses.
 */
data class FinancialSummary(
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L,
    val totalDuePaisa: Long = 0L,
    val balancePaisa: Long = 0L,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0,
    val dueCount: Int = 0,
    val incomeRatioVisual: Float = 0.5f,
    val expenseRatioVisual: Float = 0.5f,
    val duesRatioVisual: Float = 0.0f
) {
    companion object {
        fun calculate(records: List<BusinessRecord>): FinancialSummary {
            var income = BigDecimal.ZERO
            var expense = BigDecimal.ZERO
            var due = BigDecimal.ZERO
            var incomeCount = 0
            var expenseCount = 0
            var dueCount = 0

            for (record in records) {
                val value = BigDecimal.valueOf(record.amountPaisa)
                when (record.type) {
                    TransactionType.INCOME -> {
                        income = income.add(value)
                        incomeCount++
                    }
                    TransactionType.EXPENSE -> {
                        expense = expense.add(value)
                        expenseCount++
                    }
                    TransactionType.DUE -> {
                        due = due.add(value)
                        dueCount++
                    }
                }
            }

            val balance = income.subtract(expense)
            val totalMagnitude = income.add(expense).add(due)

            val (incomeRatio, expenseRatio, dueRatio) = if (totalMagnitude.compareTo(BigDecimal.ZERO) == 0) {
                Triple(0f, 0f, 0f)
            } else {
                val totalFloat = totalMagnitude.toFloat()
                Triple(
                    (income.toFloat() / totalFloat).coerceIn(0f, 1f),
                    (expense.toFloat() / totalFloat).coerceIn(0f, 1f),
                    (due.toFloat() / totalFloat).coerceIn(0f, 1f)
                )
            }

            return FinancialSummary(
                totalIncomePaisa = income.longValueExact(),
                totalExpensePaisa = expense.longValueExact(),
                totalDuePaisa = due.longValueExact(),
                balancePaisa = balance.longValueExact(),
                incomeCount = incomeCount,
                expenseCount = expenseCount,
                dueCount = dueCount,
                incomeRatioVisual = incomeRatio,
                expenseRatioVisual = expenseRatio,
                duesRatioVisual = dueRatio
            )
        }
    }
}

enum class FormFieldError {
    AMOUNT_REQUIRED,
    AMOUNT_INVALID,
    CATEGORY_REQUIRED,
    DESCRIPTION_REQUIRED,
    DATE_INVALID
}

data class TransactionFormState(
    val editingRecordId: Long? = null,
    val type: TransactionType = TransactionType.INCOME,
    val amountInput: String = "",
    val categoryKey: String = BusinessCategories.incomeCategories.first().key,
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val description: String = "",
    val partyName: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val amountError: FormFieldError? = null,
    val categoryError: FormFieldError? = null,
    val descriptionError: FormFieldError? = null,
    val dateError: FormFieldError? = null
)
