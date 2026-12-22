package com.example.data.student

import com.example.model.InventoryEventType
import com.example.model.LocalizedText
import com.example.model.PracticeJournalEntry
import com.example.model.PracticeJournalLine
import com.example.model.StudentAccountCategory
import com.example.model.StudentInventoryEvent
import com.example.model.WorkshopAccount

/**
 * Curated educational Chart of Accounts & sample Bangladeshi Taka (৳) accounting scenarios
 * for the Student Mode Practical Workshop. Strictly separate from Business Mode records.
 */
object StudentAccountsCatalog {

    val accounts: List<WorkshopAccount> = listOf(
        // Assets (1xxx)
        WorkshopAccount("1010", LocalizedText("নগদান হিসাব", "Cash A/C"), StudentAccountCategory.ASSET),
        WorkshopAccount("1020", LocalizedText("ব্যাংক হিসাব", "Bank A/C"), StudentAccountCategory.ASSET),
        WorkshopAccount("1110", LocalizedText("প্রাপ্য হিসাব (দেনাদার)", "Accounts Receivable"), StudentAccountCategory.ASSET),
        WorkshopAccount("1210", LocalizedText("মজুদ পণ্য", "Inventory / Stock"), StudentAccountCategory.ASSET),
        WorkshopAccount("1310", LocalizedText("অগ্রিম খরচ", "Prepaid Expense"), StudentAccountCategory.ASSET),
        WorkshopAccount("1510", LocalizedText("যন্ত্রপাতি ও আসবাবপত্র", "Furniture & Equipment"), StudentAccountCategory.ASSET),
        WorkshopAccount("1520", LocalizedText("কম্পিউটার ও অফিস সরঞ্জাম", "Office Computer"), StudentAccountCategory.ASSET),
        WorkshopAccount("1590", LocalizedText("পুঞ্জীভূত অবচয়", "Accumulated Depreciation"), StudentAccountCategory.CONTRA_ASSET),

        // Liabilities (2xxx)
        WorkshopAccount("2010", LocalizedText("প্রদেয় হিসাব (পাওনাদার)", "Accounts Payable"), StudentAccountCategory.LIABILITY),
        WorkshopAccount("2110", LocalizedText("বকেয়া খরচ", "Outstanding Expense"), StudentAccountCategory.LIABILITY),
        WorkshopAccount("2120", LocalizedText("অনুপার্জিত আয়", "Unearned Revenue"), StudentAccountCategory.LIABILITY),
        WorkshopAccount("2210", LocalizedText("ব্যাংক ঋণ", "Bank Loan"), StudentAccountCategory.LIABILITY),

        // Equity & Drawings (3xxx)
        WorkshopAccount("3010", LocalizedText("মূলধন হিসাব", "Owner's Capital"), StudentAccountCategory.EQUITY),
        WorkshopAccount("3110", LocalizedText("উত্তোলন হিসাব", "Drawings"), StudentAccountCategory.DRAWINGS),

        // Revenue (4xxx)
        WorkshopAccount("4010", LocalizedText("বিক্রয় আয়", "Sales Revenue"), StudentAccountCategory.REVENUE),
        WorkshopAccount("4110", LocalizedText("সেবা আয়", "Service Income"), StudentAccountCategory.REVENUE),
        WorkshopAccount("4200", LocalizedText("সম্পদ বিক্রয় লাভ / অন্যান্য আয়", "Gain on Disposal / Other Income"), StudentAccountCategory.REVENUE),

        // Expenses (5xxx)
        WorkshopAccount("5010", LocalizedText("ক্রয় হিসাব", "Purchases"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5110", LocalizedText("ভাড়া খরচ", "Rent Expense"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5120", LocalizedText("বেতন খরচ", "Salary Expense"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5130", LocalizedText("বিদ্যুৎ ও ইউটিলিটি", "Utilities Expense"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5210", LocalizedText("অবচয় খরচ", "Depreciation Expense"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5310", LocalizedText("সুদ খরচ", "Interest Expense"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5410", LocalizedText("কুঋণ খরচ", "Bad Debt Expense"), StudentAccountCategory.EXPENSE),
        WorkshopAccount("5600", LocalizedText("সম্পদ বিক্রয় ক্ষতি", "Loss on Disposal"), StudentAccountCategory.EXPENSE)
    )

    val byCode: Map<String, WorkshopAccount> = accounts.associateBy { it.code }

    /**
     * Realistic balanced Month-1 cycle for "Rahman Traders" (৳).
     * Total Debits = Total Credits on every voucher; Trial Balance balances cleanly.
     */
    fun sampleBusinessCycle(): List<PracticeJournalEntry> = listOf(
        PracticeJournalEntry(
            dateLabel = "01 Jan",
            narration = "নগদ ৳ ২,০০,০০০ মূলধন নিয়ে ব্যবসা শুরু (Started business with cash capital)",
            entryTag = "CAPITAL",
            lines = listOf(
                PracticeJournalLine("1010", debitPaisa = 20_000_000L),
                PracticeJournalLine("3010", creditPaisa = 20_000_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "03 Jan",
            narration = "নগদে আসবাবপত্র ক্রয় ৳ ৫০,০০০ (Bought furniture for cash)",
            entryTag = "ASSET",
            lines = listOf(
                PracticeJournalLine("1510", debitPaisa = 5_000_000L),
                PracticeJournalLine("1010", creditPaisa = 5_000_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "05 Jan",
            narration = "বাকিতে পণ্য ক্রয় ৳ ৬০,০০০ (Credit purchase of goods)",
            entryTag = "PURCHASE",
            lines = listOf(
                PracticeJournalLine("5010", debitPaisa = 6_000_000L),
                PracticeJournalLine("2010", creditPaisa = 6_000_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "10 Jan",
            narration = "নগদে পণ্য বিক্রয় ৳ ৭৫,০০০ ও বাকিতে ৳ ২৫,০০০ (Cash & credit sales)",
            entryTag = "SALES",
            lines = listOf(
                PracticeJournalLine("1010", debitPaisa = 7_500_000L),
                PracticeJournalLine("1110", debitPaisa = 2_500_000L),
                PracticeJournalLine("4010", creditPaisa = 10_000_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "15 Jan",
            narration = "দোকান ভাড়া নগদে পরিশোধ ৳ ১৫,০০০ (Paid shop rent in cash)",
            entryTag = "EXPENSE",
            lines = listOf(
                PracticeJournalLine("5110", debitPaisa = 1_500_000L),
                PracticeJournalLine("1010", creditPaisa = 1_500_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "22 Jan",
            narration = "পাওনাদারকে নগদ পরিশোধ ৳ ৩০,০০০ (Paid supplier on account)",
            entryTag = "PAYMENT",
            lines = listOf(
                PracticeJournalLine("2010", debitPaisa = 3_000_000L),
                PracticeJournalLine("1010", creditPaisa = 3_000_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "28 Jan",
            narration = "মালিকের ব্যক্তিগত প্রয়োজনে উত্তোলন ৳ ১০,০০০ (Owner drawings)",
            entryTag = "DRAWINGS",
            lines = listOf(
                PracticeJournalLine("3110", debitPaisa = 1_000_000L),
                PracticeJournalLine("1010", creditPaisa = 1_000_000L)
            )
        ),
        PracticeJournalEntry(
            dateLabel = "31 Jan",
            narration = "আসবাবপত্রের মাসিক অবচয় সমন্বয় ৳ ৫০০ (Monthly depreciation adjusting entry)",
            entryTag = "ADJUSTING",
            lines = listOf(
                PracticeJournalLine("5210", debitPaisa = 50_000L),
                PracticeJournalLine("1590", creditPaisa = 50_000L)
            )
        )
    )

    fun sampleInventoryEvents(): List<StudentInventoryEvent> = listOf(
        StudentInventoryEvent("01 Jan Purchase", InventoryEventType.PURCHASE, quantity = 100, unitCostPaisa = 5000L),
        StudentInventoryEvent("08 Jan Purchase", InventoryEventType.PURCHASE, quantity = 50, unitCostPaisa = 6000L),
        StudentInventoryEvent("15 Jan Sale", InventoryEventType.SALE, quantity = 120),
        StudentInventoryEvent("22 Jan Purchase", InventoryEventType.PURCHASE, quantity = 40, unitCostPaisa = 7000L),
        StudentInventoryEvent("28 Jan Sale", InventoryEventType.SALE, quantity = 30)
    )
}
