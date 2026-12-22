package com.example.data

import com.example.model.BusinessSnapshot
import com.example.model.DebitCreditRule
import com.example.model.JournalEntrySample
import com.example.model.LedgerRowSample
import com.example.model.LocalizedText
import com.example.model.PaymentMethod
import com.example.model.PracticeExerciseSample
import com.example.model.StudentModuleId
import com.example.model.StudentModuleItem
import com.example.model.TransactionItem
import com.example.model.TransactionType
import com.example.model.TrialBalanceRowSample

/**
 * Static realistic sample records for UI preview only.
 * No runtime accounting calculation engine is performed here.
 */
object SampleData {

    val businessSnapshot = BusinessSnapshot(
        businessName = LocalizedText("জাহান এন্টারপ্রাইজ", "Jahan Enterprise"),
        ownerName = LocalizedText("তাসনিম জাহান", "Tasnim Jahan"),
        periodLabel = LocalizedText("ডিসেম্বর ২০২৬ • মাসিক নমুনা", "December 2026 • Monthly Sample"),
        cashBalance = LocalizedText("৳ ১,২৪,৫০০", "৳ 124,500"),
        totalIncome = LocalizedText("৳ ২,৮৫,০০০", "৳ 285,000"),
        totalExpenses = LocalizedText("৳ ১,৬০,৫০০", "৳ 160,500"),
        outstandingDues = LocalizedText("৳ ৩৮,২০০", "৳ 38,200"),
        incomeGrowthBadge = LocalizedText("+১২.৪%", "+12.4%"),
        expenseShareBadge = LocalizedText("৫৬% আয়ের", "56% of income"),
        pendingInvoicesCount = LocalizedText("৪টি চালান", "4 invoices"),
        incomeRatioVisual = 0.59f,
        expenseRatioVisual = 0.33f,
        duesRatioVisual = 0.08f
    )

    val transactions = listOf(
        TransactionItem(
            id = "tx_1",
            title = LocalizedText("পাইকারি পণ্য বিক্রয়", "Wholesale Goods Sale"),
            partyName = LocalizedText("রফিক ট্রেডার্স", "Rafiq Traders"),
            category = LocalizedText("বিক্রয়", "Sales"),
            amount = LocalizedText("৳ ৪২,৫০০", "৳ 42,500"),
            type = TransactionType.INCOME,
            paymentMethod = PaymentMethod.BANK,
            dateLabel = LocalizedText("আজ, বিকাল ৪:১৫", "Today, 4:15 PM"),
            referenceCode = "INV-2026-084",
            note = LocalizedText("শীতকালীন পোশাকের ২৫ পিস লট ডেলিভারি।", "Delivery of 25-piece winter apparel lot.")
        ),
        TransactionItem(
            id = "tx_2",
            title = LocalizedText("দোকান ভাড়া (ডিসেম্বর)", "Shop Rent (December)"),
            partyName = LocalizedText("মিরপুর সিটি প্লাজা", "Mirpur City Plaza"),
            category = LocalizedText("ভাড়া", "Rent"),
            amount = LocalizedText("৳ ২৮,০০০", "৳ 28,000"),
            type = TransactionType.EXPENSE,
            paymentMethod = PaymentMethod.BANK,
            dateLabel = LocalizedText("আজ, সকাল ১১:২০", "Today, 11:20 AM"),
            referenceCode = "EXP-2026-041",
            note = LocalizedText("মাসিক দোকান ভাড়া ব্যাংক ট্রান্সফার।", "Monthly showroom rent via bank transfer.")
        ),
        TransactionItem(
            id = "tx_3",
            title = LocalizedText("অনলাইন অর্ডার কালেকশন", "Online Order Settlement"),
            partyName = LocalizedText("পাঠাও কুরিয়ার", "Pathao Courier"),
            category = LocalizedText("অনলাইন বিক্রয়", "Online Sales"),
            amount = LocalizedText("৳ ১৮,৬০০", "৳ 18,600"),
            type = TransactionType.INCOME,
            paymentMethod = PaymentMethod.BKASH,
            dateLabel = LocalizedText("গতকাল, রাত ৮:০৫", "Yesterday, 8:05 PM"),
            referenceCode = "COD-2026-312",
            note = LocalizedText("১২টি ক্যাশ-অন-ডেলিভারি পার্সেলের পেমেন্ট।", "Settlement for 12 cash-on-delivery parcels.")
        ),
        TransactionItem(
            id = "tx_4",
            title = LocalizedText("বকেয়া বিল (চালান বাকি)", "Credit Invoice Pending"),
            partyName = LocalizedText("মেসার্স করিম স্টোর", "M/S Karim Store"),
            category = LocalizedText("প্রাপ্য হিসাব", "Receivable"),
            amount = LocalizedText("৳ ১৫,৪০০", "৳ 15,400"),
            type = TransactionType.DUE,
            paymentMethod = PaymentMethod.CREDIT,
            dateLabel = LocalizedText("১৭ ডিসে, বিকাল ৩:৪০", "17 Dec, 3:40 PM"),
            referenceCode = "DUE-2026-019",
            note = LocalizedText("আগামী ২৫ ডিসেম্বরের মধ্যে পরিশোধের প্রতিশ্রুতি।", "Agreed payment deadline: 25 December.")
        ),
        TransactionItem(
            id = "tx_5",
            title = LocalizedText("নতুন স্টক ক্রয়", "Inventory Restock"),
            partyName = LocalizedText("নিউ মার্কেট হোলসেল", "New Market Wholesale"),
            category = LocalizedText("পণ্য ক্রয়", "Purchase"),
            amount = LocalizedText("৳ ৩৫,০০০", "৳ 35,000"),
            type = TransactionType.EXPENSE,
            paymentMethod = PaymentMethod.CASH,
            dateLabel = LocalizedText("১৬ ডিসে, দুপুর ২:১০", "16 Dec, 2:10 PM"),
            referenceCode = "PUR-2026-067",
            note = LocalizedText("ফেব্রিক ও প্যাকেজিং সামগ্রী ক্রয়।", "Fabrics and packaging supplies restock.")
        ),
        TransactionItem(
            id = "tx_6",
            title = LocalizedText("বিদ্যুৎ বিল", "Electricity Bill"),
            partyName = LocalizedText("ডেসকো (DESCO)", "DESCO"),
            category = LocalizedText("ইউটিলিটি", "Utility"),
            amount = LocalizedText("৳ ৪,৮৫০", "৳ 4,850"),
            type = TransactionType.EXPENSE,
            paymentMethod = PaymentMethod.NAGAD,
            dateLabel = LocalizedText("১৫ ডিসে, সন্ধ্যা ৬:৩০", "15 Dec, 6:30 PM"),
            referenceCode = "UTL-2026-012",
            note = LocalizedText("নভেম্বর মাসের বাণিজ্যিক মিটার বিল।", "Commercial meter utility bill for November.")
        ),
        TransactionItem(
            id = "tx_7",
            title = LocalizedText("খুচরা বিক্রয় জমা", "Retail Counter Sales"),
            partyName = LocalizedText("দোকানের ক্রেতাগণ", "Walk-in Customers"),
            category = LocalizedText("বিক্রয়", "Sales"),
            amount = LocalizedText("৳ ২২,৮০০", "৳ 22,800"),
            type = TransactionType.INCOME,
            paymentMethod = PaymentMethod.CASH,
            dateLabel = LocalizedText("১৪ ডিসে, রাত ৯:০০", "14 Dec, 9:00 PM"),
            referenceCode = "POS-2026-119",
            note = LocalizedText("সারা দিনের কাউন্টার নগদ বিক্রয়।", "Full-day retail showroom cash sales.")
        ),
        TransactionItem(
            id = "tx_8",
            title = LocalizedText("বাকি বিক্রয় (কর্পোরেট)", "Corporate Credit Sale"),
            partyName = LocalizedText("সবুজ বাংলা ক্যাফে", "Shobuj Bangla Cafe"),
            category = LocalizedText("প্রাপ্য হিসাব", "Receivable"),
            amount = LocalizedText("৳ ২২,৮০০", "৳ 22,800"),
            type = TransactionType.DUE,
            paymentMethod = PaymentMethod.CREDIT,
            dateLabel = LocalizedText("১২ ডিসে, সকাল ১০:৩০", "12 Dec, 10:30 AM"),
            referenceCode = "DUE-2026-017",
            note = LocalizedText("কাস্টম ইউনিফর্ম অর্ডারের বকেয়া।", "Balance due for custom staff uniform order.")
        )
    )

    val studentModules = listOf(
        StudentModuleItem(
            id = StudentModuleId.DEBIT_CREDIT,
            title = LocalizedText("ডেবিট ও ক্রেডিট", "Debit & Credit"),
            subtitle = LocalizedText("সম্পদ, দায়, মালিকানা স্বত্ব, আয় ও ব্যয়ের নিয়ম", "Rules for Assets, Liabilities, Equity, Income & Expense"),
            lessonCount = LocalizedText("৪ / ৪ পাঠ", "4 / 4 lessons"),
            progressFraction = 1.0f,
            progressPercentLabel = LocalizedText("১০০%", "100%")
        ),
        StudentModuleItem(
            id = StudentModuleId.JOURNAL_ENTRIES,
            title = LocalizedText("জাবেদা দাখিলা", "Journal Entries"),
            subtitle = LocalizedText("তারিখ অনুযায়ী লেনদেন লিপিবদ্ধ করার ছক", "Chronological double-entry recording examples"),
            lessonCount = LocalizedText("৩ / ৪ পাঠ", "3 / 4 lessons"),
            progressFraction = 0.75f,
            progressPercentLabel = LocalizedText("৭৫%", "75%")
        ),
        StudentModuleItem(
            id = StudentModuleId.LEDGER,
            title = LocalizedText("খতিয়ান", "Ledger"),
            subtitle = LocalizedText("হিসাবের শ্রেণিবিন্যাস ও T-ছক উদাহরণ", "Account classification and T-account layout"),
            lessonCount = LocalizedText("৩ / ৪ পাঠ", "3 / 4 lessons"),
            progressFraction = 0.75f,
            progressPercentLabel = LocalizedText("৭৫%", "75%")
        ),
        StudentModuleItem(
            id = StudentModuleId.TRIAL_BALANCE,
            title = LocalizedText("রেওয়ামিল", "Trial Balance"),
            subtitle = LocalizedText("গাণিতিক শুদ্ধতা যাচাইয়ের নমুনা ছক", "Sample debit & credit balance verification sheet"),
            lessonCount = LocalizedText("২ / ৪ পাঠ", "2 / 4 lessons"),
            progressFraction = 0.50f,
            progressPercentLabel = LocalizedText("৫০%", "50%")
        ),
        StudentModuleItem(
            id = StudentModuleId.PRACTICE_EXERCISES,
            title = LocalizedText("অনুশীলন", "Practice Exercises"),
            subtitle = LocalizedText("সমাধানসহ বাস্তবমুখী হিসাববিজ্ঞান প্রশ্ন", "Guided HSC & BBA accounting practice sets"),
            lessonCount = LocalizedText("১ / ৪ সেট", "1 / 4 sets"),
            progressFraction = 0.25f,
            progressPercentLabel = LocalizedText("২৫%", "25%")
        )
    )

    val debitCreditRules = listOf(
        DebitCreditRule(
            accountType = LocalizedText("সম্পদ (Assets)", "Assets"),
            increaseRule = LocalizedText("ডেবিট (Dr.)", "Debit (Dr.)"),
            decreaseRule = LocalizedText("ক্রেডিট (Cr.)", "Credit (Cr.)"),
            example = LocalizedText("নগদ টাকা, ব্যাংক জমা, আসবাবপত্র", "Cash, Bank, Furniture")
        ),
        DebitCreditRule(
            accountType = LocalizedText("ব্যয় (Expenses)", "Expenses"),
            increaseRule = LocalizedText("ডেবিট (Dr.)", "Debit (Dr.)"),
            decreaseRule = LocalizedText("ক্রেডিট (Cr.)", "Credit (Cr.)"),
            example = LocalizedText("ভাড়া, বেতন, বিদ্যুৎ বিল, ক্রয়", "Rent, Salary, Utilities, Purchases")
        ),
        DebitCreditRule(
            accountType = LocalizedText("দায় (Liabilities)", "Liabilities"),
            increaseRule = LocalizedText("ক্রেডিট (Cr.)", "Credit (Cr.)"),
            decreaseRule = LocalizedText("ডেবিট (Dr.)", "Debit (Dr.)"),
            example = LocalizedText("পাওনাদার, ব্যাংক ঋণ, বকেয়া খরচ", "Accounts Payable, Bank Loan")
        ),
        DebitCreditRule(
            accountType = LocalizedText("মালিকানা স্বত্ব (Equity)", "Owner's Equity"),
            increaseRule = LocalizedText("ক্রেডিট (Cr.)", "Credit (Cr.)"),
            decreaseRule = LocalizedText("ডেবিট (Dr.)", "Debit (Dr.)"),
            example = LocalizedText("মূলধন, সংরক্ষিত আয়", "Capital, Retained Earnings")
        ),
        DebitCreditRule(
            accountType = LocalizedText("আয় (Income / Revenue)", "Revenue / Income"),
            increaseRule = LocalizedText("ক্রেডিট (Cr.)", "Credit (Cr.)"),
            decreaseRule = LocalizedText("ডেবিট (Dr.)", "Debit (Dr.)"),
            example = LocalizedText("বিক্রয় আয়, সেবা আয়, কমিশন প্রাপ্তি", "Sales Revenue, Service Income")
        )
    )

    val journalSamples = listOf(
        JournalEntrySample(
            date = LocalizedText("০১ ডিসে", "01 Dec"),
            debitTitle = LocalizedText("নগদান হিসাব ডেবিট", "Cash A/C Dr."),
            creditTitle = LocalizedText("মূলধন হিসাব ক্রেডিট", "To Capital A/C"),
            debitAmount = LocalizedText("৳ ১,০০,০০০", "৳ 100,000"),
            creditAmount = LocalizedText("৳ ১,০০,০০০", "৳ 100,000"),
            narration = LocalizedText("(নগদ টাকা নিয়ে ব্যবসা শুরু করা হলো)", "(Started business with cash capital)")
        ),
        JournalEntrySample(
            date = LocalizedText("০৪ ডিসে", "04 Dec"),
            debitTitle = LocalizedText("ক্রয় হিসাব ডেবিট", "Purchases A/C Dr."),
            creditTitle = LocalizedText("নগদান হিসাব ক্রেডিট", "To Cash A/C"),
            debitAmount = LocalizedText("৳ ২৫,০০০", "৳ 25,000"),
            creditAmount = LocalizedText("৳ ২৫,০০০", "৳ 25,000"),
            narration = LocalizedText("(নগদে পণ্য ক্রয় করা হলো)", "(Purchased merchandise for cash)")
        ),
        JournalEntrySample(
            date = LocalizedText("০৮ ডিসে", "08 Dec"),
            debitTitle = LocalizedText("নগদান হিসাব ডেবিট", "Cash A/C Dr."),
            creditTitle = LocalizedText("বিক্রয় হিসাব ক্রেডিট", "To Sales A/C"),
            debitAmount = LocalizedText("৳ ৪০,০০০", "৳ 40,000"),
            creditAmount = LocalizedText("৳ ৪০,০০০", "৳ 40,000"),
            narration = LocalizedText("(নগদে পণ্য বিক্রয় করা হলো)", "(Sold goods for cash)")
        ),
        JournalEntrySample(
            date = LocalizedText("১২ ডিসে", "12 Dec"),
            debitTitle = LocalizedText("ভাড়া হিসাব ডেবিট", "Rent Expense A/C Dr."),
            creditTitle = LocalizedText("ব্যাংক হিসাব ক্রেডিট", "To Bank A/C"),
            debitAmount = LocalizedText("৳ ১৫,০০০", "৳ 15,000"),
            creditAmount = LocalizedText("৳ ১৫,০০০", "৳ 15,000"),
            narration = LocalizedText("(চেকের মাধ্যমে দোকান ভাড়া পরিশোধ)", "(Paid showroom rent by cheque)")
        )
    )

    val ledgerDebitRows = listOf(
        LedgerRowSample(
            date = LocalizedText("০১ ডিসে", "01 Dec"),
            particular = LocalizedText("মূলধন হিসাব", "Capital A/C"),
            amount = LocalizedText("৳ ১,০০,০০০", "৳ 100,000")
        ),
        LedgerRowSample(
            date = LocalizedText("০৮ ডিসে", "08 Dec"),
            particular = LocalizedText("বিক্রয় হিসাব", "Sales A/C"),
            amount = LocalizedText("৳ ৪০,০০০", "৳ 40,000")
        )
    )

    val ledgerCreditRows = listOf(
        LedgerRowSample(
            date = LocalizedText("০৪ ডিসে", "04 Dec"),
            particular = LocalizedText("ক্রয় হিসাব", "Purchases A/C"),
            amount = LocalizedText("৳ ২৫,০০০", "৳ 25,000")
        ),
        LedgerRowSample(
            date = LocalizedText("১৫ ডিসে", "15 Dec"),
            particular = LocalizedText("ব্যালেন্স সি/ডি", "Balance c/d"),
            amount = LocalizedText("৳ ১,১৫,০০০", "৳ 115,000")
        )
    )

    val trialBalanceRows = listOf(
        TrialBalanceRowSample(
            accountName = LocalizedText("নগদান হিসাব", "Cash Account"),
            debitAmount = LocalizedText("৳ ১,১৫,০০০", "৳ 115,000"),
            creditAmount = LocalizedText("—", "—")
        ),
        TrialBalanceRowSample(
            accountName = LocalizedText("আসবাবপত্র", "Furniture"),
            debitAmount = LocalizedText("৳ ৩০,০০০", "৳ 30,000"),
            creditAmount = LocalizedText("—", "—")
        ),
        TrialBalanceRowSample(
            accountName = LocalizedText("ক্রয় হিসাব", "Purchases"),
            debitAmount = LocalizedText("৳ ২৫,০০০", "৳ 25,000"),
            creditAmount = LocalizedText("—", "—")
        ),
        TrialBalanceRowSample(
            accountName = LocalizedText("ভাড়া খরচ", "Rent Expense"),
            debitAmount = LocalizedText("৳ ১৫,০০০", "৳ 15,000"),
            creditAmount = LocalizedText("—", "—")
        ),
        TrialBalanceRowSample(
            accountName = LocalizedText("মূলধন হিসাব", "Capital Account"),
            debitAmount = LocalizedText("—", "—"),
            creditAmount = LocalizedText("৳ ১,০০,০০০", "৳ 100,000")
        ),
        TrialBalanceRowSample(
            accountName = LocalizedText("বিক্রয় হিসাব", "Sales Revenue"),
            debitAmount = LocalizedText("—", "—"),
            creditAmount = LocalizedText("৳ ৪০,০০০", "৳ 40,000")
        ),
        TrialBalanceRowSample(
            accountName = LocalizedText("ব্যাংক ঋণ", "Bank Loan"),
            debitAmount = LocalizedText("—", "—"),
            creditAmount = LocalizedText("৳ ৪৫,০০০", "৳ 45,000")
        )
    )

    val trialBalanceTotalDebit = LocalizedText("৳ ১,৮৫,০০০", "৳ 185,000")
    val trialBalanceTotalCredit = LocalizedText("৳ ১,৮৫,০০০", "৳ 185,000")

    val practiceExercises = listOf(
        PracticeExerciseSample(
            id = "ex_1",
            topicTag = LocalizedText("জাবেদা", "Journal"),
            difficulty = LocalizedText("সহজ", "Easy"),
            question = LocalizedText(
                "ব্যবসায়ের জন্য নগদ ৳ ২০,০০০ মূল্যের একটি অফিস কম্পিউটার ক্রয় করা হলো। জাবেদা দাখিলা কী হবে?",
                "An office computer worth ৳ 20,000 was purchased for cash. What is the journal entry?"
            ),
            hint = LocalizedText(
                "কম্পিউটার একটি সম্পদ এবং নগদ টাকাও একটি সম্পদ।",
                "Both Office Equipment and Cash are asset accounts."
            ),
            solutionTitle = LocalizedText("ডেবিট: অফিস সরঞ্জাম • ক্রেডিট: নগদান", "Dr: Office Equipment • Cr: Cash"),
            solutionDetail = LocalizedText(
                "অফিস সরঞ্জাম হিসাব ডেবিট — ৳ ২০,০০০\nনগদান হিসাব ক্রেডিট — ৳ ২০,০০০",
                "Office Equipment A/C Dr. — ৳ 20,000\nTo Cash A/C Cr. — ৳ 20,000"
            )
        ),
        PracticeExerciseSample(
            id = "ex_2",
            topicTag = LocalizedText("ডেবিট ও ক্রেডিট", "Debit & Credit"),
            difficulty = LocalizedText("মাঝারি", "Medium"),
            question = LocalizedText(
                "করিমের নিকট বাকিতে ৳ ১২,৫০০ টাকার পণ্য বিক্রয় করা হলো। কোন হিসাবটি ডেবিট হবে?",
                "Goods worth ৳ 12,500 were sold to Karim on credit. Which account is debited?"
            ),
            hint = LocalizedText(
                "বাকিতে বিক্রয় করলে প্রাপ্য হিসাব (সম্পদ) বৃদ্ধি পায়।",
                "Selling on credit increases Accounts Receivable (an asset)."
            ),
            solutionTitle = LocalizedText("প্রাপ্য হিসাব (করিম) ডেবিট হবে", "Accounts Receivable (Karim) is Debited"),
            solutionDetail = LocalizedText(
                "প্রাপ্য হিসাব (করিম) ডেবিট — ৳ ১২,৫০০\nবিক্রয় হিসাব ক্রেডিট — ৳ ১২,৫০০",
                "Accounts Receivable (Karim) Dr. — ৳ 12,500\nTo Sales Revenue A/C Cr. — ৳ 12,500"
            )
        ),
        PracticeExerciseSample(
            id = "ex_3",
            topicTag = LocalizedText("রেওয়ামিল", "Trial Balance"),
            difficulty = LocalizedText("সহজ", "Easy"),
            question = LocalizedText(
                "‘বেতন খরচ’ এবং ‘ব্যাংক ঋণ’ রেওয়ামিলের কোন দিকে বসবে?",
                "On which side of a Trial Balance do 'Salary Expense' and 'Bank Loan' appear?"
            ),
            hint = LocalizedText(
                "সকল খরচ ডেবিট উদ্বৃত্ত এবং সকল দায় ক্রেডিট উদ্বৃত্ত দেখায়।",
                "Expenses carry debit balances; liabilities carry credit balances."
            ),
            solutionTitle = LocalizedText("বেতন খরচ: ডেবিট • ব্যাংক ঋণ: ক্রেডিট", "Salary: Debit • Bank Loan: Credit"),
            solutionDetail = LocalizedText(
                "• বেতন খরচ → ডেবিট কলাম (ব্যয়)\n• ব্যাংক ঋণ → ক্রেডিট কলাম (দায়)",
                "• Salary Expense → Debit column (Expense)\n• Bank Loan → Credit column (Liability)"
            )
        )
    )
}
