package com.example.data.student

import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.LocalizedText
import com.example.model.QuizQuestion
import com.example.model.QuizQuestionType

/**
 * Verified bilingual accounting question bank spanning all 6 curriculum levels,
 * 6 question formats, and 3 difficulty tiers. Every numerical answer is double-checked.
 */
object StudentQuizBank {

    val allQuestions: List<QuizQuestion> = listOf(
        // ==================== LEVEL 1 — FUNDAMENTALS (6) ====================
        QuizQuestion(
            id = "q_l1_1",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            topicId = "l1_equation",
            topicLabel = LocalizedText("হিসাব সমীকরণ", "Accounting Equation"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "মোট সম্পদ ৳ ৫,০০,০০০ এবং মোট দায় ৳ ১,৮০,০০০ হলে মালিকানা স্বত্ব কত টাকা?",
                "If Total Assets are ৳ 500,000 and Total Liabilities are ৳ 180,000, what is Owner's Equity (৳)?"
            ),
            expectedNumericalTaka = 320_000L,
            hint = LocalizedText("E = A − L সূত্র ব্যবহার করুন।", "Use E = A − L."),
            explanation = LocalizedText(
                "মালিকানা স্বত্ব = ৳ ৫,০০,০০০ − ৳ ১,৮০,০০০ = ৳ ৩,২০,০০০।",
                "Owner's Equity = ৳ 500,000 − ৳ 180,000 = ৳ 320,000."
            )
        ),
        QuizQuestion(
            id = "q_l1_2",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            topicId = "l1_principles",
            topicLabel = LocalizedText("হিসাব নীতিমালা", "Principles"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "মালিক ব্যক্তিগত খরচে ব্যবসা থেকে নগদ নিলে তা কোন ধারণার অধীনে ‘উত্তোলন’ হিসেবে লেখা হয়?",
                "Under which concept are an owner's personal cash withdrawals recorded as Drawings instead of expense?"
            ),
            options = listOf(
                LocalizedText("ব্যবসায়িক সত্তা ধারণা", "Business Entity Concept"),
                LocalizedText("ঐতিহাসিক ক্রয়মূল্য নীতি", "Historical Cost Concept"),
                LocalizedText("চলমান প্রতিষ্ঠান ধারণা", "Going Concern Concept"),
                LocalizedText("পূর্ণ প্রকাশ নীতি", "Full Disclosure Principle")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("মালিক ও ব্যবসাকে দুটি আলাদা সত্তা ধরা হয়।", "Owner and business are kept separate."),
            explanation = LocalizedText(
                "ব্যবসায়িক সত্তা ধারণা অনুযায়ী মালিক ও ব্যবসা পৃথক, তাই ব্যক্তিগত ব্যয় ব্যবসায়িক খরচ নয়।",
                "Under the Business Entity concept, personal affairs of the owner are separate from the business."
            )
        ),
        QuizQuestion(
            id = "q_l1_3",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            topicId = "l1_dr_cr",
            topicLabel = LocalizedText("ডেবিট ও ক্রেডিট", "Debit & Credit"),
            type = QuizQuestionType.TRUE_FALSE,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "সত্য না মিথ্যা: ‘ব্যয়’ এবং ‘সম্পদ’ বৃদ্ধি পেলে সর্বদা ডেবিট হয়।",
                "True or False: Increases in both Assets and Expenses are recorded as Debits."
            ),
            options = listOf(
                LocalizedText("সত্য (True)", "True"),
                LocalizedText("মিথ্যা (False)", "False")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("হিসাব সমীকরণের বাম পাশের উপাদানগুলো মনে করুন।", "Think of A + Expenses + Drawings on the Debit side."),
            explanation = LocalizedText(
                "সত্য! আধুনিক নিয়ম অনুযায়ী সম্পদ, ব্যয় ও উত্তোলন বাড়লে ডেবিট হয় এবং কমলে ক্রেডিট হয়।",
                "True! Assets, Expenses, and Drawings all carry normal Debit balances and increase on the Debit side."
            )
        ),
        QuizQuestion(
            id = "q_l1_4",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            topicId = "l1_capital_drawings",
            topicLabel = LocalizedText("মূলধন ও উত্তোলন", "Capital & Drawings"),
            type = QuizQuestionType.JOURNAL_ENTRY,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "মালিক নগদ ৳ ১,৫০,০০০ নিয়ে ব্যবসা শুরু করলে সঠিক জাবেদা কী?",
                "What is the correct journal entry when an owner invests ৳ 150,000 cash into a new business?"
            ),
            options = listOf(
                LocalizedText("নগদান ডে. ৳ ১,৫০,০০০ / মূলধন ক্রে. ৳ ১,৫০,০০০", "Dr Cash ৳ 150,000 / Cr Capital ৳ 150,000"),
                LocalizedText("মূলধন ডে. ৳ ১,৫০,০০০ / নগদান ক্রে. ৳ ১,৫০,০০০", "Dr Capital ৳ 150,000 / Cr Cash ৳ 150,000"),
                LocalizedText("নগদান ডে. ৳ ১,৫০,০০০ / বিক্রয় ক্রে. ৳ ১,৫০,০০০", "Dr Cash ৳ 150,000 / Cr Sales ৳ 150,000"),
                LocalizedText("উত্তোলন ডে. ৳ ১,৫০,০০০ / নগদান ক্রে. ৳ ১,৫০,০০০", "Dr Drawings ৳ 150,000 / Cr Cash ৳ 150,000")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("নগদ (সম্পদ) বাড়ছে এবং মূলধন (মালিকানা স্বত্ব) বাড়ছে।", "Cash (Asset) increases and Capital (Equity) increases."),
            explanation = LocalizedText(
                "সম্পদ বৃদ্ধি = ডেবিট (নগদান) এবং মালিকানা স্বত্ব বৃদ্ধি = ক্রেডিট (মূলধন)।",
                "Asset increases on Debit (Cash) and Owner's Equity increases on Credit (Capital)."
            )
        ),
        QuizQuestion(
            id = "q_l1_5",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            topicId = "l1_rev_exp",
            topicLabel = LocalizedText("মূলধন ও মুনাফা ব্যয়", "Capital vs Revenue"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "নিচের কোনটি একটি মূলধনজাতীয় ব্যয় (Capital Expenditure)?",
                "Which of the following is a Capital Expenditure?"
            ),
            options = listOf(
                LocalizedText("অফিস ভবনের মাসিক ভাড়া", "Monthly office rent"),
                LocalizedText("নতুন ডেলিভারি ভ্যান ক্রয়", "Purchase of a new delivery van"),
                LocalizedText("কর্মচারীদের মাসিক বেতন", "Monthly staff salaries"),
                LocalizedText("দোকানের বিদ্যুৎ বিল", "Electricity bill")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("যে ব্যয় ১ বছরের বেশি সময় সুবিধা দেয়।", "Provides economic benefits beyond one accounting year."),
            explanation = LocalizedText(
                "ডেলিভারি ভ্যান দীর্ঘমেয়াদি স্থায়ী সম্পদ, তাই এটি মূলধনজাতীয় ব্যয়; বাকিগুলো চলতি মুনাফাজাতীয় ব্যয়।",
                "A delivery van is a long-term asset (Capital Expenditure); rent, salary, and electricity are operating expenses."
            )
        ),
        QuizQuestion(
            id = "q_l1_6",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            topicId = "l1_cycle",
            topicLabel = LocalizedText("হিসাবচক্র", "Accounting Cycle"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "জাবেদা (Journal) প্রস্তুত করার ঠিক পরের ধাপ কী?",
                "In the accounting cycle, which step immediately follows journalizing transactions?"
            ),
            options = listOf(
                LocalizedText("আর্থিক বিবরণী তৈরি", "Financial Statements"),
                LocalizedText("খতিয়ানে স্থানান্তর (Ledger Posting)", "Posting to the Ledger"),
                LocalizedText("সমাপনী দাখিলা", "Closing Entries"),
                LocalizedText("রেওয়ামিল", "Trial Balance")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("লেনদেন প্রথমে প্রাথমিক বইয়ে, তারপর শ্রেণিবিন্যাসের বইয়ে যায়।", "Transactions move from the book of original entry to individual accounts."),
            explanation = LocalizedText(
                "সঠিক ক্রম: জাবেদা → খতিয়ান → রেওয়ামিল → সমন্বয় → আর্থিক বিবরণী → সমাপনী।",
                "Order: Journal → Ledger Posting → Trial Balance → Adjustments → Statements → Closing."
            )
        ),

        // ==================== LEVEL 2 — FINANCIAL ACCOUNTING (6) ====================
        QuizQuestion(
            id = "q_l2_1",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            topicId = "l2_cash_book",
            topicLabel = LocalizedText("নগদান বই", "Cash Book"),
            type = QuizQuestionType.JOURNAL_ENTRY,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "ব্যবসায়ের নগদ ৳ ২৫,০০০ ব্যাংকে জমা দেওয়া হলে কোনটি সঠিক কন্ট্রা এন্ট্রি?",
                "What is the correct contra entry when ৳ 25,000 office cash is deposited into the bank?"
            ),
            options = listOf(
                LocalizedText("ব্যাংক ডে. ৳ ২৫,০০০ / নগদান ক্রে. ৳ ২৫,০০০", "Dr Bank ৳ 25,000 / Cr Cash ৳ 25,000"),
                LocalizedText("নগদান ডে. ৳ ২৫,০০০ / ব্যাংক ক্রে. ৳ ২৫,০০০", "Dr Cash ৳ 25,000 / Cr Bank ৳ 25,000"),
                LocalizedText("ব্যাংক ডে. ৳ ২৫,০০০ / মূলধন ক্রে. ৳ ২৫,০০০", "Dr Bank ৳ 25,000 / Cr Capital ৳ 25,000"),
                LocalizedText("ব্যাংক খরচ ডে. ৳ ২৫,০০০ / নগদান ক্রে. ৳ ২৫,০০০", "Dr Bank Expense ৳ 25,000 / Cr Cash ৳ 25,000")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("ব্যাংক ব্যালেন্স বাড়ছে এবং হাতের নগদ কমছে।", "Bank asset increases; Cash asset decreases."),
            explanation = LocalizedText(
                "ব্যাংকে জমা দিলে ব্যাংক (সম্পদ) বৃদ্ধি → ডেবিট, এবং নগদ (সম্পদ) হ্রাস → ক্রেডিট।",
                "Cash moves into Bank: Bank is debited and Cash is credited."
            )
        ),
        QuizQuestion(
            id = "q_l2_2",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            topicId = "l2_trial_balance",
            topicLabel = LocalizedText("রেওয়ামিল", "Trial Balance"),
            type = QuizQuestionType.LEDGER_TRIAL_BALANCE,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "রেওয়ামিলে ‘ব্যাংক ঋণ’ এবং ‘অনুপার্জিত আয়’ কোন কলামে বসে?",
                "In which Trial Balance column do 'Bank Loan' and 'Unearned Revenue' appear?"
            ),
            options = listOf(
                LocalizedText("উভয়ই ডেবিট কলামে", "Both Debit"),
                LocalizedText("উভয়ই ক্রেডিট কলামে", "Both Credit"),
                LocalizedText("ঋণ ডেবিট, অনুপার্জিত আয় ক্রেডিট", "Loan Debit, Unearned Credit"),
                LocalizedText("ঋণ ক্রেডিট, অনুপার্জিত আয় ডেবিট", "Loan Credit, Unearned Debit")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("দুটিই ব্যবসায়ের দায় (Liabilities)।", "Both accounts represent Liabilities."),
            explanation = LocalizedText(
                "সকল দায় ক্রেডিট উদ্বৃত্ত দেখায়, তাই উভয়ই রেওয়ামিলের ক্রেডিট কলামে বসে।",
                "All liabilities carry normal Credit balances and sit in the Credit column."
            )
        ),
        QuizQuestion(
            id = "q_l2_3",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            topicId = "l2_accrual_prepaid",
            topicLabel = LocalizedText("বকেয়া ও অগ্রিম", "Accruals & Prepaids"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "বার্ষিক বিমা ৳ ২৪,০০০ প্রদান করা হলো। বছর শেষে ৫ মাসের বিমা অগ্রিম থাকলে চলতি বছরের বিমা খরচ কত টাকা?",
                "Annual insurance of ৳ 24,000 was paid. If 5 months remain prepaid at year-end, what is the Insurance Expense (৳)?"
            ),
            expectedNumericalTaka = 14_000L,
            hint = LocalizedText("মাসিক বিমা = ৳ ২৪,০০০ ÷ ১২ = ৳ ২,০০০। ব্যবহৃত ৭ মাস।", "Monthly cost = ৳ 2,000. Used = 7 months."),
            explanation = LocalizedText(
                "মাসিক বিমা ৳ ২,০০০ × ৭ মাস = ৳ ১৪,০০০ খরচ (এবং ৳ ১০,০০০ অগ্রিম সম্পদ)।",
                "৳ 2,000 × 7 used months = ৳ 14,000 expense (remaining ৳ 10,000 is Prepaid Asset)."
            )
        ),
        QuizQuestion(
            id = "q_l2_4",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            topicId = "l2_errors",
            topicLabel = LocalizedText("ভুল সংশোধন", "Rectification"),
            type = QuizQuestionType.TRUE_FALSE,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "সত্য না মিথ্যা: কোনো লেনদেন সম্পূর্ণ বাদ পড়লে (Error of Omission) রেওয়ামিল অমিল হয়ে যায়।",
                "True or False: A complete Error of Omission causes the Trial Balance to disagree."
            ),
            options = listOf(
                LocalizedText("সত্য (True)", "True"),
                LocalizedText("মিথ্যা (False)", "False")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("ডেবিট ও ক্রেডিট কোনো দিকেই লেখা হয়নি।", "Neither the debit nor the credit was recorded."),
            explanation = LocalizedText(
                "মিথ্যা! সম্পূর্ণ বাদ পড়লে ডেবিট ও ক্রেডিট উভয়ই বাদ যায়, তাই রেওয়ামিল মিলে থাকলেও হিসাব অসম্পূর্ণ থাকে।",
                "False! Both sides are omitted equally, so the Trial Balance still balances."
            )
        ),
        QuizQuestion(
            id = "q_l2_5",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            topicId = "l2_brs",
            topicLabel = LocalizedText("ব্যাংক সমন্বয় বিবরণী", "BRS"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "নগদান বইয়ের ব্যাংক জের ৳ ৪৫,০০০। ব্যাংক চার্জ ৳ ৫০০ এবং ব্যাংক সুদ ৳ ১,৫০০ হলে সমন্বিত জের কত টাকা?",
                "Cash Book bank balance is ৳ 45,000. Bank charge is ৳ 500 and bank interest earned is ৳ 1,500. Adjusted balance (৳)?"
            ),
            expectedNumericalTaka = 46_000L,
            hint = LocalizedText("সুদ যোগ করুন, চার্জ বাদ দিন।", "Add interest earned; subtract bank charge."),
            explanation = LocalizedText(
                "৳ ৪৫,০০০ − ৳ ৫০০ + ৳ ১,৫০০ = ৳ ৪৬,০০০।",
                "৳ 45,000 − ৳ 500 + ৳ 1,500 = ৳ 46,000."
            )
        ),
        QuizQuestion(
            id = "q_l2_6",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            topicId = "l2_bad_debts",
            topicLabel = LocalizedText("কুঋণ সঞ্চিতি", "Bad Debts"),
            type = QuizQuestionType.LEDGER_TRIAL_BALANCE,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "প্রাপ্য হিসাব ৳ ৮০,০০০ এবং কুঋণ সঞ্চিতি ৫% রাখা হলে ব্যালেন্স শিটে নিট প্রাপ্য হিসাব কত দেখানো হবে?",
                "Receivables are ৳ 80,000 with a 5% provision for doubtful debts. What is Net Receivables on the Balance Sheet?"
            ),
            options = listOf(
                LocalizedText("৳ ৮০,০০০", "৳ 80,000"),
                LocalizedText("৳ ৭৬,০০০", "৳ 76,000"),
                LocalizedText("৳ ৭৫,০০০", "৳ 75,000"),
                LocalizedText("৳ ৪,০০০", "৳ 4,000")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("সঞ্চিতি = ৳ ৮০,০০০ × ৫% = ৳ ৪,০০০।", "Provision = 5% of ৳ 80,000 = ৳ 4,000."),
            explanation = LocalizedText(
                "নিট প্রাপ্য = ৳ ৮০,০০০ − ৳ ৪,০০০ = ৳ ৭৬,০০০।",
                "Net Receivables = ৳ 80,000 − ৳ 4,000 = ৳ 76,000."
            )
        ),

        // ==================== LEVEL 3 — ASSETS, LIABILITIES & DEPRECIATION (6) ====================
        QuizQuestion(
            id = "q_l3_1",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            topicId = "l3_slm",
            topicLabel = LocalizedText("সরলরৈখিক অবচয়", "SLM Depreciation"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "যন্ত্রপাতির মূল্য ৳ ১,১০,০০০, ভগ্নাবশেষ মূল্য ৳ ১০,০০০ এবং আয়ুষ্কাল ৫ বছর। SLM পদ্ধতিতে বার্ষিক অবচয় কত?",
                "Machine cost ৳ 110,000, salvage value ৳ 10,000, useful life 5 years. Annual SLM depreciation (৳)?"
            ),
            expectedNumericalTaka = 20_000L,
            hint = LocalizedText("(ক্রয়মূল্য − ভগ্নাবশেষ মূল্য) ÷ আয়ুষ্কাল।", "(Cost − Salvage) ÷ Useful Life."),
            explanation = LocalizedText(
                "(৳ ১,১০,০০০ − ৳ ১০,০০০) ÷ ৫ = ৳ ২০,০০০/বছর।",
                "(৳ 110,000 − ৳ 10,000) ÷ 5 = ৳ 20,000 per year."
            )
        ),
        QuizQuestion(
            id = "q_l3_2",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            topicId = "l3_wdv",
            topicLabel = LocalizedText("WDV অবচয়", "WDV Depreciation"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "৳ ১,০০,০০০ মূল্যের যন্ত্রপাতির ওপর ২০% WDV হারে ২য় বছরের অবচয় কত টাকা?",
                "A machine costs ৳ 100,000. At 20% WDV depreciation, what is Year 2's depreciation (৳)?"
            ),
            expectedNumericalTaka = 16_000L,
            hint = LocalizedText("১ম বছর শেষে বইমূল্য ৳ ৮০,০০০; তার ২০% বের করুন।", "Opening Book Value for Year 2 is ৳ 80,000."),
            explanation = LocalizedText(
                "১ম বছর অবচয় = ৳ ২০,০০০ (বইমূল্য ৳ ৮০,০০০)। ২য় বছর অবচয় = ৳ ৮০,০০০ × ২০% = ৳ ১৬,০০০।",
                "Year 1 dep = ৳ 20,000 (BV = ৳ 80,000). Year 2 dep = ৳ 80,000 × 20% = ৳ 16,000."
            )
        ),
        QuizQuestion(
            id = "q_l3_3",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            topicId = "l3_acquisition_disposal",
            topicLabel = LocalizedText("সম্পদ বিক্রয়", "Asset Disposal"),
            type = QuizQuestionType.JOURNAL_ENTRY,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "মেশিন মূল্য ৳ ১,০০,০০০, পুঞ্জীভূত অবচয় ৳ ৬০,০০০; ৳ ৪৫,০০০-এ বিক্রয় করলে লাভ বা ক্ষতি কত?",
                "Cost ৳ 100,000, Accumulated Depreciation ৳ 60,000, sold for ৳ 45,000 cash. Gain or Loss?"
            ),
            options = listOf(
                LocalizedText("বিক্রয় লাভ ৳ ৫,০০০", "Gain of ৳ 5,000"),
                LocalizedText("বিক্রয় ক্ষতি ৳ ৫,০০০", "Loss of ৳ 5,000"),
                LocalizedText("বিক্রয় ক্ষতি ৳ ৫৫,০০০", "Loss of ৳ 55,000"),
                LocalizedText("কোনো লাভ-ক্ষতি নেই", "Break-even (৳ 0)")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("বইমূল্য (NBV) = ৳ ১,০০,০০০ − ৳ ৬০,০০০ = ৳ ৪০,০০০।", "NBV = Cost − Acc. Dep. = ৳ 40,000."),
            explanation = LocalizedText(
                "বিক্রয়মূল্য ৳ ৪৫,০০০ − বইমূল্য ৳ ৪০,০০০ = ৳ ৫,০০০ লাভ (ক্রেডিট)।",
                "Proceeds ৳ 45,000 − NBV ৳ 40,000 = ৳ 5,000 Gain on Disposal."
            )
        ),
        QuizQuestion(
            id = "q_l3_4",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            topicId = "l3_loans",
            topicLabel = LocalizedText("ঋণ ও সুদ", "Loans"),
            type = QuizQuestionType.TRUE_FALSE,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "সত্য না মিথ্যা: ব্যাংক থেকে ৳ ৫,০০,০০০ ঋণ নিলে তা ব্যবসায়ের আয় (Revenue) হিসেবে গণ্য হয়।",
                "True or False: Receiving a ৳ 500,000 bank loan is recorded as business Revenue."
            ),
            options = listOf(
                LocalizedText("সত্য (True)", "True"),
                LocalizedText("মিথ্যা (False)", "False")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("ঋণের টাকা ফেরত দিতে হয়।", "Borrowed money must be repaid."),
            explanation = LocalizedText(
                "মিথ্যা! ঋণ একটি দায় (Liability)। ব্যাংক/নগদ (সম্পদ) এবং ব্যাংক ঋণ (দায়) উভয়ই বাড়ে।",
                "False! A loan creates a Liability alongside the Cash/Bank asset increase."
            )
        ),
        QuizQuestion(
            id = "q_l3_5",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            topicId = "l3_interest",
            topicLabel = LocalizedText("সুদের হিসাব", "Interest"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "৳ ২,০০,০০০ ঋণের ওপর ১২% বার্ষিক সরল সুদে ১ বছরের সুদ কত টাকা?",
                "What is 1 year of simple interest on a ৳ 200,000 loan at 12% per annum (৳)?"
            ),
            expectedNumericalTaka = 24_000L,
            hint = LocalizedText("I = P × R × T সূত্র প্রয়োগ করুন।", "I = P × R × T."),
            explanation = LocalizedText(
                "৳ ২,০০,০০০ × ১২% × ১ = ৳ ২৪,০০০।",
                "৳ 200,000 × 0.12 × 1 = ৳ 24,000."
            )
        ),
        QuizQuestion(
            id = "q_l3_6",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            topicId = "l3_equity_calc",
            topicLabel = LocalizedText("মালিকানা স্বত্ব", "Equity Calculation"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "প্রারম্ভিক মূলধন ৳ ২,০০,০০০ + অতিরিক্ত মূলধন ৳ ৪০,০০০ + নিট লাভ ৳ ৬০,০০০ − উত্তোলন ৳ ২৫,০০০ = সমাপনী মালিকানা স্বত্ব কত?",
                "Opening Capital ৳ 200k + Additional ৳ 40k + Net Profit ৳ 60k − Drawings ৳ 25k = Ending Equity (৳)?"
            ),
            expectedNumericalTaka = 275_000L,
            hint = LocalizedText("মূলধন ও লাভ যোগ করুন, উত্তোলন বাদ দিন।", "Add capital and profit; subtract drawings."),
            explanation = LocalizedText(
                "২,০০,০০০ + ৪০,০০০ + ৬০,০০০ − ২৫,০০০ = ৳ ২,৭৫,০০০।",
                "200,000 + 40,000 + 60,000 − 25,000 = ৳ 275,000."
            )
        ),

        // ==================== LEVEL 4 — FINANCIAL STATEMENTS (6) ====================
        QuizQuestion(
            id = "q_l4_1",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            topicId = "l4_trading",
            topicLabel = LocalizedText("COGS ও মোট মুনাফা", "Trading / COGS"),
            type = QuizQuestionType.FINANCIAL_STATEMENT,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "প্রারম্ভিক মজুদ ৳ ৩০,০০০, ক্রয় ৳ ১,৫০,০০০ এবং সমাপনী মজুদ ৳ ২০,০০০ হলে বিক্রীত পণ্যের ব্যয় (COGS) কত?",
                "Opening Stock ৳ 30,000 + Purchases ৳ 150,000 − Closing Stock ৳ 20,000. What is COGS?"
            ),
            options = listOf(
                LocalizedText("৳ ১,৬০,০০০", "৳ 160,000"),
                LocalizedText("৳ ১,৮০,০০০", "৳ 180,000"),
                LocalizedText("৳ ১,৪০,০০০", "৳ 140,000"),
                LocalizedText("৳ ১,২০,০০০", "৳ 120,000")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("COGS = প্রারম্ভিক + ক্রয় − সমাপনী মজুদ।", "COGS = Opening + Purchases − Closing."),
            explanation = LocalizedText(
                "৩০,০০০ + ১,৫০,০০০ − ২০,০০০ = ৳ ১,৬০,০০০।",
                "30,000 + 150,000 − 20,000 = ৳ 160,000."
            )
        ),
        QuizQuestion(
            id = "q_l4_2",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            topicId = "l4_cash_flow",
            topicLabel = LocalizedText("নগদ প্রবাহ বনাম মুনাফা", "Cash Flow vs Profit"),
            type = QuizQuestionType.TRUE_FALSE,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "সত্য না মিথ্যা: অবচয় (Depreciation) নিট মুনাফা কমায় কিন্তু সরাসরি নগদ টাকা কমায় না।",
                "True or False: Depreciation reduces net profit without reducing cash balance directly."
            ),
            options = listOf(
                LocalizedText("সত্য (True)", "True"),
                LocalizedText("মিথ্যা (False)", "False")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("অবচয় একটি অনগদ (Non-cash) ব্যয়।", "No cash leaves the bank when recording depreciation."),
            explanation = LocalizedText(
                "সত্য! তাই পরোক্ষ নগদ প্রবাহ বিবরণীতে পরিচালন নগদ প্রবাহ বের করতে অবচয় নিট মুনাফায় পুনরায় যোগ করা হয়।",
                "True! That's why indirect Cash Flow Statements add depreciation back to Net Profit."
            )
        ),
        QuizQuestion(
            id = "q_l4_3",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            topicId = "l4_ratios",
            topicLabel = LocalizedText("চলতি অনুপাত", "Current Ratio"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "চলতি সম্পদ ৳ ২,৪০,০০০ এবং চলতি দায় ৳ ১,২০,০০০ হলে চলতি অনুপাত (Current Ratio) কত?",
                "Current Assets = ৳ 240,000 and Current Liabilities = ৳ 120,000. What is the Current Ratio?"
            ),
            options = listOf(
                LocalizedText("০.৫ : ১", "0.5 : 1"),
                LocalizedText("১.৫ : ১", "1.5 : 1"),
                LocalizedText("২.০ : ১", "2.0 : 1"),
                LocalizedText("৩.০ : ১", "3.0 : 1")
            ),
            correctOptionIndex = 2,
            hint = LocalizedText("চলতি সম্পদ ÷ চলতি দায়।", "Current Assets ÷ Current Liabilities."),
            explanation = LocalizedText(
                "২,৪০,০০০ ÷ ১,২০,০০০ = ২.০ : ১।",
                "240,000 ÷ 120,000 = 2.0 : 1."
            )
        ),
        QuizQuestion(
            id = "q_l4_4",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            topicId = "l4_working_capital",
            topicLabel = LocalizedText("কার্যকরী মূলধন", "Working Capital"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "চলতি সম্পদ ৳ ৩,০০,০০০ এবং চলতি দায় ৳ ১,৭৫,০০০ হলে নিট কার্যকরী মূলধন কত?",
                "If Current Assets are ৳ 300,000 and Current Liabilities are ৳ 175,000, what is Working Capital (৳)?"
            ),
            expectedNumericalTaka = 125_000L,
            hint = LocalizedText("চলতি সম্পদ − চলতি দায়।", "Current Assets − Current Liabilities."),
            explanation = LocalizedText(
                "৩,০০,০০০ − ১,৭৫,০০০ = ৳ ১,২৫,০০০।",
                "300,000 − 175,000 = ৳ 125,000."
            )
        ),
        QuizQuestion(
            id = "q_l4_5",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            topicId = "l4_balance_sheet",
            topicLabel = LocalizedText("উদ্বৃত্তপত্র", "Balance Sheet"),
            type = QuizQuestionType.FINANCIAL_STATEMENT,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "একটি ব্যালেন্স শিটে ‘বকেয়া বেতন’ কোন শ্রেণিতে দেখানো হয়?",
                "Where is 'Outstanding Salary' classified on a Balance Sheet?"
            ),
            options = listOf(
                LocalizedText("চলতি সম্পদ", "Current Asset"),
                LocalizedText("চলতি দায়", "Current Liability"),
                LocalizedText("মালিকানা স্বত্ব", "Equity"),
                LocalizedText("স্থায়ী সম্পদ", "Non-current Asset")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("এটি নিকট ভবিষ্যতে পরিশোধযোগ্য দেনা।", "It is a short-term obligation owed to staff."),
            explanation = LocalizedText(
                "বকেয়া বেতন একটি স্বল্পমেয়াদি পরিশোধযোগ্য দায় (Current Liability)।",
                "Accrued/Outstanding Salary is a Current Liability."
            )
        ),
        QuizQuestion(
            id = "q_l4_6",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            topicId = "l4_pl_account",
            topicLabel = LocalizedText("নিট মুনাফা", "Net Profit"),
            type = QuizQuestionType.FINANCIAL_STATEMENT,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "মোট মুনাফা ৳ ১,২০,০০০, অন্যান্য আয় ৳ ১০,০০০ এবং পরিচালন ব্যয় ৳ ৭০,০০০ হলে নিট মুনাফা কত?",
                "Gross Profit ৳ 120,000 + Other Income ৳ 10,000 − Operating Expenses ৳ 70,000 = Net Profit?"
            ),
            options = listOf(
                LocalizedText("৳ ৫০,০০০", "৳ 50,000"),
                LocalizedText("৳ ৬০,০০০", "৳ 60,000"),
                LocalizedText("৳ ৭০,০০০", "৳ 70,000"),
                LocalizedText("৳ ১,৩০,০০০", "৳ 130,000")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("মোট মুনাফা + পরোক্ষ আয় − পরিচালন ব্যয়।", "GP + Other Income − Indirect Expenses."),
            explanation = LocalizedText(
                "১,২০,০০০ + ১০,০০০ − ৭০,০০০ = ৳ ৬০,০০০।",
                "120,000 + 10,000 − 70,000 = ৳ 60,000."
            )
        ),

        // ==================== LEVEL 5 — ADVANCED ACCOUNTING (6) ====================
        QuizQuestion(
            id = "q_l5_1",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            topicId = "l5_partnership",
            topicLabel = LocalizedText("অংশীদারি", "Partnership"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "অংশীদারি চুক্তি না থাকলে অংশীদারদের মধ্যে মুনাফা কীভাবে বণ্টন করা হয়?",
                "In the absence of a partnership deed, how are profits shared among partners?"
            ),
            options = listOf(
                LocalizedText("মূলধন অনুপাতে", "In capital ratio"),
                LocalizedText("সমান অনুপাতে", "Equally"),
                LocalizedText("বয়সের ভিত্তিতে", "By seniority"),
                LocalizedText("কাজের ঘণ্টা অনুযায়ী", "By hours worked")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("সাধারণ শিক্ষামূলক অংশীদারি আইন অনুযায়ী।", "Standard default partnership rule."),
            explanation = LocalizedText(
                "কোনো চুক্তি না থাকলে সাধারণত সকল অংশীদার সমান হারে লাভ-ক্ষতি ভাগ করেন।",
                "Without an agreement specifying ratios, partners share profits and losses equally."
            )
        ),
        QuizQuestion(
            id = "q_l5_2",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            topicId = "l5_shares_debentures",
            topicLabel = LocalizedText("শেয়ার ও ঋণপত্র", "Shares & Debentures"),
            type = QuizQuestionType.JOURNAL_ENTRY,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "৳ ১০ অভিহিত মূল্যের ১,০০০ শেয়ার ৳ ১২-এ ইস্যু করলে ‘শেয়ার অধিহার’ কত?",
                "1,000 shares (৳ 10 par) issued at ৳ 12 each. What is credited to Share Premium?"
            ),
            options = listOf(
                LocalizedText("৳ ১২,০০০", "৳ 12,000"),
                LocalizedText("৳ ১০,০০০", "৳ 10,000"),
                LocalizedText("৳ ২,০০০", "৳ 2,000"),
                LocalizedText("৳ ২২,০০০", "৳ 22,000")
            ),
            correctOptionIndex = 2,
            hint = LocalizedText("শেয়ারপ্রতি অধিহার = ৳ ১২ − ৳ ১০ = ৳ ২।", "Premium per share = ৳ 2."),
            explanation = LocalizedText(
                "১,০০০ × ৳ ২ = ৳ ২,০০০ শেয়ার অধিহার (Equity Reserve)।",
                "1,000 shares × ৳ 2 premium = ৳ 2,000 credited to Share Premium."
            )
        ),
        QuizQuestion(
            id = "q_l5_3",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            topicId = "l5_marginal",
            topicLabel = LocalizedText("ব্রেক-ইভেন পয়েন্ট", "Break-Even"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "স্থির ব্যয় ৳ ৬০,০০০, একক বিক্রয়মূল্য ৳ ১০০ এবং একক পরিবর্তনশীল ব্যয় ৳ ৬০। সমচ্ছেদ বিন্দু (BEP একক) কত?",
                "Fixed Cost ৳ 60,000, Selling Price ৳ 100/unit, Variable Cost ৳ 60/unit. Break-even point (units)?"
            ),
            expectedNumericalTaka = 1_500L,
            hint = LocalizedText("CM = ১০০ − ৬০ = ৪০। BEP = ৬০,০০০ ÷ ৪০।", "Contribution Margin = ৳ 40/unit."),
            explanation = LocalizedText(
                "BEP = ৳ ৬০,০০০ ÷ (৳ ১০০ − ৳ ৬০) = ১,৫০০ একক।",
                "BEP = ৳ 60,000 ÷ ৳ 40 = 1,500 units."
            )
        ),
        QuizQuestion(
            id = "q_l5_4",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            topicId = "l5_budget",
            topicLabel = LocalizedText("বাজেট নিয়ন্ত্রণ", "Budgetary Control"),
            type = QuizQuestionType.TRUE_FALSE,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "সত্য না মিথ্যা: প্রকৃত খরচ বাজেটকৃত খরচের চেয়ে কম হলে তা অনুকূল (Favourable) বিচ্যুতি।",
                "True or False: When actual cost is lower than budgeted cost, the variance is Favourable."
            ),
            options = listOf(
                LocalizedText("সত্য (True)", "True"),
                LocalizedText("মিথ্যা (False)", "False")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("কম খরচ মুনাফা বাড়ায়।", "Spending less than planned helps profit."),
            explanation = LocalizedText(
                "সত্য! বাজেটের তুলনায় ব্যয় কম হলে প্রতিষ্ঠান অর্থ সাশ্রয় করে, তাই এটি অনুকূল বিচ্যুতি।",
                "True! Lower-than-budgeted expense saves cost and produces a Favourable variance."
            )
        ),
        QuizQuestion(
            id = "q_l5_5",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            topicId = "l5_cost_accounting",
            topicLabel = LocalizedText("ব্যয় হিসাববিজ্ঞান", "Cost Accounting"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "মুখ্য ব্যয় (Prime Cost) কোন দুটির সমষ্টি?",
                "Prime Cost equals the sum of which two items?"
            ),
            options = listOf(
                LocalizedText("প্রত্যক্ষ কাঁচামাল + প্রত্যক্ষ শ্রম", "Direct Materials + Direct Labour"),
                LocalizedText("কারখানা ভাড়া + অফিস বেতন", "Factory Rent + Office Salary"),
                LocalizedText("বিজ্ঞাপন + বিক্রয় কমিশন", "Marketing + Sales Commission"),
                LocalizedText("অবচয় + সুদ খরচ", "Depreciation + Interest")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("সরাসরি পণ্যের সাথে যুক্ত ব্যয়।", "Costs directly traceable to units produced."),
            explanation = LocalizedText(
                "প্রত্যক্ষ কাঁচামাল ও প্রত্যক্ষ শ্রম (এবং প্রত্যক্ষ খরচ) মিলে মুখ্য ব্যয় তৈরি হয়।",
                "Prime Cost = Direct Materials + Direct Labour (+ Direct Expenses)."
            )
        ),
        QuizQuestion(
            id = "q_l5_6",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            topicId = "l5_fin_mgmt",
            topicLabel = LocalizedText("অর্থের সময়মূল্য", "Time Value of Money"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "১০% চক্রবৃদ্ধি সুদে আজকের ৳ ১০,০০০ ২ বছর পর কত টাকা হবে?",
                "What is the future value of ৳ 10,000 after 2 years at 10% compounded annually (৳)?"
            ),
            expectedNumericalTaka = 12_100L,
            hint = LocalizedText("FV = ১০,০০০ × (১.১০)²।", "FV = 10,000 × 1.10 × 1.10."),
            explanation = LocalizedText(
                "৳ ১০,০০০ × ১.২১ = ৳ ১২,১০০।",
                "৳ 10,000 × 1.21 = ৳ 12,100."
            )
        ),

        // ==================== LEVEL 6 — SPECIALIZED ACCOUNTING (6) ====================
        QuizQuestion(
            id = "q_l6_1",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            topicId = "l6_fifo_wa",
            topicLabel = LocalizedText("FIFO মজুদ", "FIFO Valuation"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "১০০ পিস @ ৳ ৫০ ও ৫০ পিস @ ৳ ৬০ কেনা হলো। ১২০ পিস বিক্রি হলে FIFO পদ্ধতিতে COGS কত টাকা?",
                "Purchased 100 units @ ৳ 50, then 50 @ ৳ 60. Sold 120 units. Under FIFO, what is COGS (৳)?"
            ),
            expectedNumericalTaka = 6_200L,
            hint = LocalizedText("প্রথমে পুরাতন ১০০টি @ ৫০, তারপর ২০টি @ ৬০।", "First 100 @ ৳ 50 + next 20 @ ৳ 60."),
            explanation = LocalizedText(
                "(১০০ × ৫০) + (২০ × ৬০) = ৫,০০০ + ১,২০০ = ৳ ৬,২০০। সমাপনী ৩০ পিস × ৬০ = ৳ ১,৮০০।",
                "(100 × 50) + (20 × 60) = ৳ 6,200 COGS. Ending stock = 30 × 60 = ৳ 1,800."
            )
        ),
        QuizQuestion(
            id = "q_l6_2",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            topicId = "l6_vat",
            topicLabel = LocalizedText("ভ্যাট (VAT)", "VAT Basics"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "(শিক্ষামূলক উদাহরণ) উৎপাদ ভ্যাট ৳ ১২,০০০ এবং রেয়াতযোগ্য উপকরণ ভ্যাট ৳ ৭,৫০০ হলে নিট প্রদেয় ভ্যাট কত?",
                "(Educational example) Output VAT is ৳ 12,000 and creditable Input VAT is ৳ 7,500. Net VAT payable (৳)?"
            ),
            expectedNumericalTaka = 4_500L,
            hint = LocalizedText("উৎপাদ ভ্যাট − উপকরণ ভ্যাট।", "Output VAT − Input VAT."),
            explanation = LocalizedText(
                "১২,০০০ − ৭,৫০০ = ৳ ৪,৫০০। (দ্রষ্টব্য: বাস্তব হার ও মূসক বিধি NBR থেকে যাচাই করুন।)",
                "12,000 − 7,500 = ৳ 4,500. (Note: verify live statutory rates with NBR.)"
            )
        ),
        QuizQuestion(
            id = "q_l6_3",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            topicId = "l6_payroll",
            topicLabel = LocalizedText("বেতন হিসাব", "Payroll"),
            type = QuizQuestionType.NUMERICAL,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "মোট বেতন ৳ ৪৫,০০০; প্রভিডেন্ট ফান্ড কর্তন ৳ ৩,০০০ এবং উৎস কর ৳ ২,০০০ হলে নিট পরিশোধযোগ্য বেতন কত?",
                "Gross salary ৳ 45,000; PF deduction ৳ 3,000 and TDS ৳ 2,000. Net Pay (৳)?"
            ),
            expectedNumericalTaka = 40_000L,
            hint = LocalizedText("মোট বেতন থেকে সকল কর্তন বাদ দিন।", "Gross − Total Deductions."),
            explanation = LocalizedText(
                "৪৫,০০০ − (৩,০০০ + ২,০০০) = ৳ ৪০,০০০।",
                "45,000 − 5,000 = ৳ 40,000."
            )
        ),
        QuizQuestion(
            id = "q_l6_4",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            topicId = "l6_internal_control",
            topicLabel = LocalizedText("অভ্যন্তরীণ নিয়ন্ত্রণ", "Internal Control"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.INTERMEDIATE,
            prompt = LocalizedText(
                "অভ্যন্তরীণ নিয়ন্ত্রণে কোনটি জালিয়াতি প্রতিরোধের সবচেয়ে কার্যকর মূলনীতি?",
                "Which internal control principle is most effective at preventing fraud?"
            ),
            options = listOf(
                LocalizedText("একই ব্যক্তিকে সব দায়িত্ব দেওয়া", "Giving one person full control"),
                LocalizedText("দায়িত্ব পৃথকীকরণ (Segregation of Duties)", "Segregation of Duties"),
                LocalizedText("রসিদ না রাখা", "Avoiding paper/digital receipts"),
                LocalizedText("মাস শেষে ব্যাংক না মিলানো", "Skipping bank reconciliation")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("অনুমোদন, সংরক্ষণ ও হিসাবরক্ষণ আলাদা রাখা।", "Separate authorization, custody, and recording."),
            explanation = LocalizedText(
                "দায়িত্ব পৃথকীকরণ নিশ্চিত করে যে একক কোনো ব্যক্তি একা ভুল বা জালিয়াতি লুকাতে পারবেন না।",
                "Segregation of duties prevents any single person from committing and hiding an error or fraud."
            )
        ),
        QuizQuestion(
            id = "q_l6_5",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            topicId = "l6_inventory_acc",
            topicLabel = LocalizedText("মজুদ মানদণ্ড", "IAS 2 Inventory"),
            type = QuizQuestionType.TRUE_FALSE,
            difficulty = DifficultyTier.ADVANCED,
            prompt = LocalizedText(
                "সত্য না মিথ্যা: IFRS/IAS 2 মানদণ্ড অনুযায়ী মজুদ মূল্যায়নে LIFO পদ্ধতি অনুমোদিত নয়।",
                "True or False: The LIFO inventory cost formula is NOT permitted under IAS 2 (IFRS)."
            ),
            options = listOf(
                LocalizedText("সত্য (True)", "True"),
                LocalizedText("মিথ্যা (False)", "False")
            ),
            correctOptionIndex = 0,
            hint = LocalizedText("IAS 2 কেবল Specific Identification, FIFO এবং Weighted Average অনুমোদন করে।", "IAS 2 allows FIFO and Weighted Average."),
            explanation = LocalizedText(
                "সত্য! IAS 2 অনুযায়ী FIFO এবং ভারযুক্ত গড় অনুমোদিত, কিন্তু LIFO অনুমোদিত নয়।",
                "True! IAS 2 permits FIFO and Weighted Average (and Specific ID), not LIFO."
            )
        ),
        QuizQuestion(
            id = "q_l6_6",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            topicId = "l6_ais",
            topicLabel = LocalizedText("কম্পিউটারাইজড AIS", "AIS"),
            type = QuizQuestionType.MCQ,
            difficulty = DifficultyTier.BEGINNER,
            prompt = LocalizedText(
                "আধুনিক হিসাব তথ্য ব্যবস্থার (AIS) সঠিক ক্রম কোনটি?",
                "What is the correct processing flow of an Accounting Information System (AIS)?"
            ),
            options = listOf(
                LocalizedText("আউটপুট → ইনপুট → স্টোরেজ", "Output → Input → Storage"),
                LocalizedText("ইনপুট → প্রসেসিং → স্টোরেজ → আউটপুট", "Input → Processing → Storage → Output"),
                LocalizedText("স্টোরেজ → আউটপুট → ইনপুট", "Storage → Output → Input"),
                LocalizedText("প্রসেসিং → আউটপুট → লেনদেন", "Processing → Output → Transaction")
            ),
            correctOptionIndex = 1,
            hint = LocalizedText("তথ্য প্রথমে ঢোকে, তারপর বিশ্লেষিত ও সংরক্ষিত হয়।", "Transactions enter, get processed/stored, then reported."),
            explanation = LocalizedText(
                "ইনপুট (ভাউচার) → প্রসেসিং (পোস্টিং) → স্টোরেজ (ডেটাবেস) → আউটপুট (বিবরণী)।",
                "Input (Vouchers) → Processing (Rules/Posting) → Storage (Database) → Output (Reports)."
            )
        )
    )

    private val byId: Map<String, QuizQuestion> by lazy {
        allQuestions.associateBy { it.id }
    }

    fun getQuestionById(id: String): QuizQuestion? = byId[id]

    /**
     * Returns only verified questions belonging strictly to the requested chapter/lesson ID.
     */
    fun questionsForChapter(lessonId: String): List<QuizQuestion> =
        allQuestions.filter { it.topicId == lessonId }

    fun filter(
        level: CurriculumLevel? = null,
        type: QuizQuestionType? = null,
        difficulty: DifficultyTier? = null,
        chapterId: String? = null
    ): List<QuizQuestion> = allQuestions.filter { q ->
        (chapterId == null || q.topicId == chapterId) &&
            (level == null || q.level == level) &&
            (type == null || q.type == type) &&
            (difficulty == null || q.difficulty == difficulty)
    }

    /**
     * Selects up to [requestedCount] verified questions from [pool] using round-robin
     * across Beginner / Intermediate / Advanced tiers for a balanced mix.
     * Never fabricates or adds irrelevant questions outside [pool].
     */
    fun selectBalancedQuestions(
        pool: List<QuizQuestion>,
        requestedCount: Int
    ): List<QuizQuestion> {
        if (pool.isEmpty() || requestedCount <= 0) return emptyList()
        if (pool.size <= requestedCount) return pool

        val buckets = listOf(
            pool.filter { it.difficulty == DifficultyTier.BEGINNER },
            pool.filter { it.difficulty == DifficultyTier.INTERMEDIATE },
            pool.filter { it.difficulty == DifficultyTier.ADVANCED }
        )
        val result = ArrayList<QuizQuestion>(requestedCount)
        var round = 0
        while (result.size < requestedCount) {
            var addedThisRound = false
            for (bucket in buckets) {
                if (round < bucket.size && result.size < requestedCount) {
                    result.add(bucket[round])
                    addedThisRound = true
                }
            }
            if (!addedThisRound) break
            round++
        }
        return result
    }
}
