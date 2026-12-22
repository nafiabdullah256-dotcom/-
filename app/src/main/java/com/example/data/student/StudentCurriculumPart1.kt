package com.example.data.student

import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.LessonContent
import com.example.model.LocalizedText

/**
 * Levels 1–3 of the Comprehensive Student Accounting Curriculum (41 bilingual lessons).
 */
object StudentCurriculumPart1 {

    private fun lesson(
        id: String,
        level: CurriculumLevel,
        tier: DifficultyTier,
        titleBn: String,
        titleEn: String,
        summaryBn: String,
        summaryEn: String,
        conceptsBn: List<String>,
        conceptsEn: List<String>,
        ruleBn: String? = null,
        ruleEn: String? = null,
        exampleBn: String,
        exampleEn: String,
        noteBn: String? = null,
        noteEn: String? = null,
        minutes: Int = 5,
        keywords: String = ""
    ) = LessonContent(
        id = id,
        level = level,
        difficulty = tier,
        title = LocalizedText(titleBn, titleEn),
        summary = LocalizedText(summaryBn, summaryEn),
        keyConcepts = conceptsBn.zip(conceptsEn) { b, e -> LocalizedText(b, e) },
        formulaOrRule = if (ruleBn != null && ruleEn != null) LocalizedText(ruleBn, ruleEn) else null,
        workedExample = LocalizedText(exampleBn, exampleEn),
        bangladeshNote = if (noteBn != null && noteEn != null) LocalizedText(noteBn, noteEn) else null,
        aiTutorPrompt = LocalizedText(
            "আমাকে \"$titleBn\" ($titleEn) বিষয়টি সহজ উদাহরণ ও ধাপে ধাপে ব্যাখ্যাসহ শেখাও।",
            "Teach me \"$titleEn\" ($titleBn) step by step with a practical BDT (৳) example and a quick check question."
        ),
        estimatedMinutes = minutes,
        keywords = keywords
    )

    val lessons: List<LessonContent> = listOf(
        // ==================== LEVEL 1 — FUNDAMENTALS (11 topics) ====================
        lesson(
            id = "l1_intro",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "হিসাববিজ্ঞানের পরিচিতি",
            titleEn = "Introduction to Accounting",
            summaryBn = "হিসাববিজ্ঞান হলো ব্যবসায়ের ভাষা — আর্থিক লেনদেন শনাক্তকরণ, লিপিবদ্ধকরণ, শ্রেণিবিন্যাস, সংক্ষিপ্তকরণ ও বিশ্লেষণের বিজ্ঞান।",
            summaryEn = "Accounting is the language of business: identifying, recording, classifying, summarizing, and communicating financial events.",
            conceptsBn = listOf(
                "কেবলমাত্র অর্থের অঙ্কে পরিমাপযোগ্য আর্থিক ঘটনাই লেনদেন হিসেবে গণ্য হয়।",
                "অভ্যন্তরীণ ব্যবহারকারী: মালিক, ব্যবস্থাপনা ও কর্মচারী।",
                "বাহ্যিক ব্যবহারকারী: ব্যাংক, বিনিয়োগকারী, পাওনাদার ও কর কর্তৃপক্ষ।"
            ),
            conceptsEn = listOf(
                "Only events measurable in monetary terms are recorded as transactions.",
                "Internal users: owners, managers, and employees.",
                "External users: banks, investors, suppliers, and tax authorities."
            ),
            ruleBn = "শনাক্তকরণ → লিপিবদ্ধকরণ → শ্রেণিবিন্যাস → সংক্ষিপ্তকরণ → বিশ্লেষণ ও প্রতিবেদন",
            ruleEn = "Identify → Record → Classify → Summarize → Analyze & Communicate",
            exampleBn = "রহিম স্টোর ৳ ১০,০০০ নগদে পণ্য বিক্রি করল — এটি একটি লেনদেন। কিন্তু একজন দক্ষ ম্যানেজার নিয়োগ দেওয়া আর্থিক লেনদেন নয়।",
            exampleEn = "Rahim Store sells goods for ৳ 10,000 cash — this is a transaction. Hiring a skilled manager is not yet a monetary transaction.",
            keywords = "intro language of business transaction"
        ),
        lesson(
            id = "l1_objectives",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "হিসাববিজ্ঞানের উদ্দেশ্য ও কার্যাবলি",
            titleEn = "Objectives and Functions of Accounting",
            summaryBn = "সঠিক হিসাব সংরক্ষণ, লাভ-ক্ষতি নির্ণয়, আর্থিক অবস্থা জানা এবং সিদ্ধান্ত গ্রহণে সহায়তা করা হিসাববিজ্ঞানের মূল উদ্দেশ্য।",
            summaryEn = "Accounting maintains systematic records, determines profit or loss, shows financial position, and supports informed decisions.",
            conceptsBn = listOf(
                "স্থায়ী ও সুশৃঙ্খলভাবে লেনদেন সংরক্ষণ।",
                "নির্দিষ্ট সময় শেষে নিট মুনাফা বা ক্ষতি নির্ণয়।",
                "দেনাদার ও পাওনাদারের প্রকৃত অবস্থা জানা।",
                "জালিয়াতি প্রতিরোধ ও ব্যয় নিয়ন্ত্রণ।"
            ),
            conceptsEn = listOf(
                "Keep systematic and permanent financial records.",
                "Determine net profit or loss for each period.",
                "Track receivables, payables, and true financial position.",
                "Prevent fraud and support cost control."
            ),
            exampleBn = "মাস শেষে ৳ ৮০,০০০ আয় ও ৳ ৫৫,০০০ খরচ থেকে ৳ ২৫,০০০ নিট লাভ নির্ণয় করে মালিক ব্যবসা সম্প্রসারণের সিদ্ধান্ত নিতে পারেন।",
            exampleEn = "From ৳ 80,000 monthly revenue and ৳ 55,000 expenses, the owner sees ৳ 25,000 profit and decides whether to expand.",
            keywords = "objectives functions profit control"
        ),
        lesson(
            id = "l1_principles",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "হিসাববিজ্ঞানের নীতিমালা ও ধারণা",
            titleEn = "Accounting Principles and Concepts",
            summaryBn = "সকল প্রতিষ্ঠান যেন অভিন্ন ও নির্ভরযোগ্যভাবে হিসাব প্রস্তুত করে সেজন্য GAAP ও মৌলিক ধারণাগুলো মেনে চলা হয়।",
            summaryEn = "Fundamental concepts and conventions ensure financial statements are reliable, consistent, and comparable across businesses.",
            conceptsBn = listOf(
                "ব্যবসায়িক সত্তা ধারণা: মালিক ও ব্যবসা দুটি আলাদা সত্তা।",
                "চলমান প্রতিষ্ঠান ধারণা: ব্যবসা অনির্দিষ্টকাল চলবে।",
                "ঐতিহাসিক ক্রয়মূল্য নীতি: সম্পদ ক্রয়মূল্যে লিপিবদ্ধ হয়।",
                "রক্ষণশীলতা নীতি: সম্ভাব্য ক্ষতি হিসাবভুক্ত, সম্ভাব্য লাভ নয়।",
                "মিলকরণ নীতি (Matching): একই সময়ের আয়ের সাথে সংশ্লিষ্ট ব্যয় মেলানো।"
            ),
            conceptsEn = listOf(
                "Business Entity: the owner and business are legally/financially separate.",
                "Going Concern: the business will continue operating into the foreseeable future.",
                "Historical Cost: assets are recorded at acquisition cost.",
                "Prudence / Conservatism: anticipate probable losses, not unrealized gains.",
                "Matching Principle: match expenses against the revenues they help earn."
            ),
            exampleBn = "মালিক ব্যক্তিগত খরচের জন্য ব্যবসা থেকে ৳ ৫,০০০ নিলে তা খরচ নয়, ‘উত্তোলন’ হিসেবে দেখানো হয় — এটি ব্যবসায়িক সত্তা ধারণার প্রয়োগ।",
            exampleEn = "When the owner withdraws ৳ 5,000 for personal use, it is recorded as Drawings (not Business Expense) under the Business Entity concept.",
            keywords = "GAAP concepts entity going concern matching prudence"
        ),
        lesson(
            id = "l1_standards",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "হিসাবমান: প্রাথমিক ধারণা",
            titleEn = "Accounting Standards: Introductory Concepts",
            summaryBn = "IFRS ও IAS হলো আন্তর্জাতিক হিসাবমান যা বিশ্বজুড়ে আর্থিক প্রতিবেদনের স্বচ্ছতা ও তুলনাযোগ্যতা নিশ্চিত করে।",
            summaryEn = "IFRS and IAS provide internationally recognized rules so financial reports remain transparent and comparable.",
            conceptsBn = listOf(
                "IAS (International Accounting Standards) ও IFRS (International Financial Reporting Standards)।",
                "বাংলাদেশে FRC (Financial Reporting Council) ও ICAB মানদণ্ড প্রয়োগ তদারকি করে।",
                "ছোট ও মাঝারি প্রতিষ্ঠানের জন্য IFRS for SMEs ব্যবহৃত হয়।"
            ),
            conceptsEn = listOf(
                "IAS and IFRS govern recognition, measurement, and disclosure of financial items.",
                "In Bangladesh, FRC and ICAB oversee accounting/reporting standards adoption.",
                "Simplified reporting frameworks like IFRS for SMEs help smaller entities."
            ),
            noteBn = "শিক্ষামূলক নোট: সর্বদা প্রাসঙ্গিক ও হালনাগাদ FRC/ICAB নির্দেশনা যাচাই করুন; এই অ্যাপে কোনো কাল্পনিক মানদণ্ড তৈরি করা হয় না।",
            noteEn = "Educational note: Always verify current FRC/ICAB adoption notices for statutory reporting; this app never invents standards.",
            exampleBn = "মজুদ পণ্য মূল্যায়নে IAS 2 অনুযায়ী ‘ক্রয়মূল্য ও নিট আদায়যোগ্য মূল্যের মধ্যে যেটি কম’ নীতি অনুসরণ করা হয়।",
            exampleEn = "Under IAS 2, inventory is measured at the lower of cost and net realizable value (NRV).",
            keywords = "IAS IFRS standards FRC ICAB"
        ),
        lesson(
            id = "l1_equation",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "হিসাব সমীকরণ",
            titleEn = "Accounting Equation",
            summaryBn = "প্রতিটি লেনদেন সম্পদ, দায় ও মালিকানা স্বত্বের ভারসাম্য বজায় রাখে।",
            summaryEn = "Every transaction preserves the balance between what a business owns and who has claims against it.",
            conceptsBn = listOf(
                "মৌলিক সমীকরণ: সম্পদ (A) = দায় (L) + মালিকানা স্বত্ব (E)।",
                "বর্ধিত সমীকরণ: A = L + C + R − Ex − D।",
                "প্রতিটি লেনদেন কমপক্ষে দুটি উপাদানে প্রভাব ফেলে।"
            ),
            conceptsEn = listOf(
                "Basic equation: Assets (A) = Liabilities (L) + Equity (E).",
                "Expanded equation: A = L + Capital + Revenue − Expenses − Drawings.",
                "Every transaction keeps both sides equal."
            ),
            ruleBn = "A = L + (C + R − Ex − D)",
            ruleEn = "Assets = Liabilities + Capital + Revenue − Expenses − Drawings",
            exampleBn = "মালিক ৳ ১,০০,০০০ নগদ ও ৳ ৫০,০০০ ব্যাংক ঋণ নিয়ে ব্যবসা শুরু করলে: সম্পদ ৳ ১,৫০,০০০ = দায় ৳ ৫০,০০০ + মূলধন ৳ ১,০০,০০০।",
            exampleEn = "Owner invests ৳ 100,000 cash and takes a ৳ 50,000 bank loan: Assets ৳ 150,000 = Liabilities ৳ 50,000 + Equity ৳ 100,000.",
            keywords = "equation A=L+E assets liabilities equity"
        ),
        lesson(
            id = "l1_ale",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "সম্পদ, দায় ও মালিকানা স্বত্ব",
            titleEn = "Assets, Liabilities and Owner's Equity",
            summaryBn = "ব্যবসায়ের মূল তিনটি স্থিতিপত্র উপাদান চিনতে শেখা সকল হিসাববিজ্ঞানের ভিত্তি।",
            summaryEn = "Assets are economic resources controlled, liabilities are obligations owed, and equity is the residual owner claim.",
            conceptsBn = listOf(
                "সম্পদ: নগদ, ব্যাংক, দেনাদার, মজুদ, আসবাবপত্র, যন্ত্রপাতি।",
                "দায়: পাওনাদার, ব্যাংক ঋণ, বকেয়া বেতন, অনুপার্জিত আয়।",
                "মালিকানা স্বত্ব: মূলধন + মুনাফা − উত্তোলন।"
            ),
            conceptsEn = listOf(
                "Assets: Cash, Bank, Receivables, Inventory, Furniture, Machinery.",
                "Liabilities: Payables, Bank Loans, Accrued Expenses, Unearned Revenue.",
                "Owner's Equity: Capital + Retained Profit − Drawings."
            ),
            exampleBn = "মোট সম্পদ ৳ ৩,২০,০০০ এবং মোট দায় ৳ ১,২০,০০০ হলে মালিকানা স্বত্ব = ৳ ২,০০,০০০।",
            exampleEn = "If Total Assets = ৳ 320,000 and Total Liabilities = ৳ 120,000, then Owner's Equity = ৳ 200,000.",
            keywords = "assets liabilities equity balance sheet"
        ),
        lesson(
            id = "l1_rev_exp",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "রাজস্ব, ব্যয়, আয় ও খরচের পার্থক্য",
            titleEn = "Revenue, Expenses, Income and Expenditure",
            summaryBn = "দৈনন্দিন মুনাফাজাতীয় ব্যয় ও দীর্ঘমেয়াদি মূলধনজাতীয় ব্যয় এবং রাজস্ব ও নিট আয়ের পার্থক্য বোঝা জরুরি।",
            summaryEn = "Distinguish operating revenue from net income, and recurring expenses from capital expenditures.",
            conceptsBn = listOf(
                "রাজস্ব (Revenue): পণ্য/সেবা বিক্রয়ের মোট অর্থ (যেমন ৳ ১,০০,০০০ বিক্রয়)।",
                "ব্যয় (Expense): রাজস্ব অর্জনের জন্য চলতি মেয়াদের খরচ (ভাড়া, বেতন, বিদ্যুৎ)।",
                "আয় (Income): রাজস্ব − ব্যয় (অথবা কমিশন/সুদ আয়)।",
                "মূলধনজাতীয় ব্যয় (Expenditure): দীর্ঘমেয়াদি সম্পদ অর্জনে ব্যয় (যন্ত্রপাতি ক্রয়)।"
            ),
            conceptsEn = listOf(
                "Revenue: gross inflows from core sales/services.",
                "Expense: current-period costs consumed to earn revenue (rent, salary).",
                "Income: net gain after deducting costs (or non-operating gains).",
                "Capital Expenditure: spending that creates long-term assets (machinery)."
            ),
            exampleBn = "৳ ৬০,০০০ দিয়ে ডেলিভারি ভ্যান কেনা একটি মূলধনজাতীয় ব্যয় (সম্পদ), কিন্তু ৳ ৩,০০০ জ্বালানি কেনা মুনাফাজাতীয় ব্যয় (খরচ)।",
            exampleEn = "Buying a ৳ 60,000 delivery scooter is Capital Expenditure (Asset); paying ৳ 3,000 fuel is a Revenue Expense.",
            keywords = "revenue expense income expenditure capital"
        ),
        lesson(
            id = "l1_capital_drawings",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "মূলধন ও উত্তোলন",
            titleEn = "Capital and Drawings",
            summaryBn = "মালিকের বিনিয়োগ হলো মূলধন (মালিকানা স্বত্ব বাড়ায়), আর ব্যক্তিগত প্রয়োজনে তোলা অর্থ/পণ্য হলো উত্তোলন (মালিকানা স্বত্ব কমায়)।",
            summaryEn = "Capital increases owner's equity through contributions, while drawings reduce equity for personal withdrawals.",
            conceptsBn = listOf(
                "মূলধন ক্রেডিট উদ্বৃত্ত দেখায়।",
                "উত্তোলন ডেবিট উদ্বৃত্ত দেখায় (মালিকানা স্বত্বের বিপরীত হিসাব)।",
                "উত্তোলন কখনোই লাভ-ক্ষতি হিসাবে খরচ হিসেবে যায় না।"
            ),
            conceptsEn = listOf(
                "Capital carries a normal Credit balance.",
                "Drawings carries a normal Debit balance (contra-equity).",
                "Drawings never appear as an operating expense on the Income Statement."
            ),
            exampleBn = "মালিক ব্যক্তিগত খরচে নগদ ৳ ৮,০০০ নিলে:\nউত্তোলন হিসাব ডে. ৳ ৮,০০০\n  নগদান হিসাব ক্রে. ৳ ৮,০০০",
            exampleEn = "Owner withdraws ৳ 8,000 cash for personal use:\nDrawings A/C Dr. ৳ 8,000\n  To Cash A/C Cr. ৳ 8,000",
            keywords = "capital drawings equity owner"
        ),
        lesson(
            id = "l1_dr_cr",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "ডেবিট ও ক্রেডিটের নিয়ম",
            titleEn = "Debit and Credit Rules",
            summaryBn = "আধুনিক সমীকরণ নিয়ম (DEAD / CLIC) এবং সনাতন গোল্ডেন রুল জানলে যেকোনো জাবেদা নির্ভুলভাবে করা যায়।",
            summaryEn = "Master both the Modern rules (Assets, Expenses, Drawings vs. Liabilities, Equity, Revenue) and the Traditional Golden Rules.",
            conceptsBn = listOf(
                "সম্পদ, ব্যয়, উত্তোলন → বাড়লে ডেবিট, কমলে ক্রেডিট।",
                "দায়, মূলধন/স্বত্ব, আয় → বাড়লে ক্রেডিট, কমলে ডেবিট।",
                "গোল্ডেন রুল: ব্যক্তি (গ্রহীতা ডে./দাতা ক্রে.), সম্পত্তি (আসলে ডে./গেলে ক্রে.), নামিক (ব্যয় ডে./আয় ক্রে.)।"
            ),
            conceptsEn = listOf(
                "Assets, Expenses, Drawings → Increase = Debit, Decrease = Credit.",
                "Liabilities, Equity, Revenue → Increase = Credit, Decrease = Debit.",
                "Golden Rules: Personal (Receiver Dr/Giver Cr), Real (In Dr/Out Cr), Nominal (Expense Dr/Income Cr)."
            ),
            ruleBn = "A + Ex + D = L + E + R  (বাম দিক ডেবিট, ডান দিক ক্রেডিট)",
            ruleEn = "Debit Normal: Assets, Expenses, Drawings | Credit Normal: Liabilities, Equity, Revenue",
            exampleBn = "বেতন ৳ ১২,০০০ নগদে পরিশোধ: বেতন (ব্যয় বৃদ্ধি) ডেবিট ৳ ১২,০০০; নগদান (সম্পদ হ্রাস) ক্রেডিট ৳ ১২,০০০।",
            exampleEn = "Paid salary ৳ 12,000 cash: Salary Expense (Expense ↑) Dr. ৳ 12,000; Cash (Asset ↓) Cr. ৳ 12,000.",
            keywords = "debit credit golden rules modern rules"
        ),
        lesson(
            id = "l1_double_entry",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "দু'তরফা দাখিলা পদ্ধতি",
            titleEn = "Double Entry System",
            summaryBn = "প্রতিটি লেনদেনের দুটি সমান ও বিপরীতমুখী প্রভাব থাকে — মোট ডেবিট সর্বদা মোট ক্রেডিটের সমান।",
            summaryEn = "Every financial transaction affects at least two accounts with equal total Debits and Credits.",
            conceptsBn = listOf(
                "লুকা প্যাসিওলি (১৪৯৪) আধুনিক দু'তরফা দাখিলা পদ্ধতির জনক।",
                "গাণিতিক শুদ্ধতা যাচাইয়ের মাধ্যমে ভুল ধরা সহজ হয়।",
                "একতরফা বা অসম্পূর্ণ হিসাবের চেয়ে এটি বেশি নির্ভরযোগ্য।"
            ),
            conceptsEn = listOf(
                "Systematized by Luca Pacioli in 1494.",
                "Enables self-checking mathematical accuracy (Dr = Cr).",
                "Provides complete records of assets, liabilities, equity, revenue, and expenses."
            ),
            exampleBn = "৳ ২৫,০০০ বাকিতে যন্ত্রপাতি কিনলে: যন্ত্রপাতি (সম্পদ) ডেবিট ৳ ২৫,০০০ এবং প্রদেয় হিসাব (দায়) ক্রেডিট ৳ ২৫,০০০।",
            exampleEn = "Buying machinery on credit ৳ 25,000: Machinery Dr. ৳ 25,000; Accounts Payable Cr. ৳ 25,000.",
            keywords = "double entry pacioli balanced"
        ),
        lesson(
            id = "l1_cycle",
            level = CurriculumLevel.LEVEL_1_FUNDAMENTALS,
            tier = DifficultyTier.BEGINNER,
            titleBn = "হিসাবচক্র",
            titleEn = "Accounting Cycle",
            summaryBn = "একটি হিসাবকালের শুরু থেকে আর্থিক বিবরণী ও সমাপনী দাখিলা পর্যন্ত ধারাবাহিক ধাপসমূহ হলো হিসাবচক্র।",
            summaryEn = "The complete step-by-step sequence performed each accounting period from transaction analysis to post-closing trial balance.",
            conceptsBn = listOf(
                "১. লেনদেন বিশ্লেষণ → ২. জাবেদা → ৩. খতিয়ান।",
                "৪. রেওয়ামিল → ৫. সমন্বয় দাখিলা → ৬. সমন্বিত রেওয়ামিল।",
                "৭. আর্থিক বিবরণী → ৮. সমাপনী দাখিলা → ৯. সমাপনী-পরবর্তী রেওয়ামিল।"
            ),
            conceptsEn = listOf(
                "1. Analyze → 2. Journalize → 3. Post to Ledger.",
                "4. Unadjusted Trial Balance → 5. Adjusting Entries → 6. Adjusted TB.",
                "7. Financial Statements → 8. Closing Entries → 9. Post-Closing TB."
            ),
            exampleBn = "হিসাব বছর শেষে অস্থায়ী হিসাব (আয়, ব্যয়, উত্তোলন) বন্ধ করে পরবর্তী বছরের জন্য স্থায়ী হিসাবগুলো (সম্পদ, দায়, মূলধন) জের টানা হয়।",
            exampleEn = "At year-end, temporary accounts (Revenue, Expense, Drawings) close into Equity while permanent accounts carry forward.",
            keywords = "accounting cycle steps closing"
        ),

        // ==================== LEVEL 2 — FINANCIAL ACCOUNTING (15 topics) ====================
        lesson(
            id = "l2_journal",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "জাবেদা ও জাবেদা দাখিলা",
            titleEn = "Journal and Journal Entries",
            summaryBn = "হিসাবের প্রাথমিক বই — এখানে লেনদেনগুলো তারিখ অনুযায়ী ডেবিট-ক্রেডিট বিশ্লেষণ ও ব্যাখ্যাসহ লেখা হয়।",
            summaryEn = "The book of original entry where transactions are recorded chronologically with narrations.",
            conceptsBn = listOf(
                "৫টি কলাম: তারিখ, বিবরণ, খতিয়ান পৃষ্ঠা, ডেবিট টাকা, ক্রেডিট টাকা।",
                "মিশ্র জাবেদায় একাধিক ডেবিট বা ক্রেডিট থাকতে পারে, তবে মোট সমান হবে।",
                "প্রতিটি দাখিলার নিচে সংক্ষিপ্ত ব্যাখ্যা (Narration) লেখা আবশ্যক।"
            ),
            conceptsEn = listOf(
                "Standard columns: Date, Particulars, Folio/L.F., Debit (৳), Credit (৳).",
                "Compound entries involve 3+ accounts while keeping total Dr = total Cr.",
                "Always include a concise narration explaining the transaction."
            ),
            exampleBn = "পণ্য বিক্রয়: নগদ ৳ ৩০,০০০ ও বাকি ৳ ২০,০০০:\nনগদান ডে. ৳ ৩০,০০০\nপ্রাপ্য হিসাব ডে. ৳ ২০,০০০\n  বিক্রয় ক্রে. ৳ ৫০,০০০",
            exampleEn = "Goods sold for ৳ 30,000 cash and ৳ 20,000 credit:\nCash Dr. ৳ 30,000\nAccounts Receivable Dr. ৳ 20,000\n  To Sales Cr. ৳ 50,000",
            keywords = "journal compound narration"
        ),
        lesson(
            id = "l2_special_journals",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "বিশেষ জাবেদা ও সহায়ক বই",
            titleEn = "Special Journals and Subsidiary Books",
            summaryBn = "একই ধরনের পুনরাবৃত্ত লেনদেন দ্রুত সংরক্ষণের জন্য ক্রয় জাবেদা, বিক্রয় জাবেদা ও ফেরত বই ব্যবহৃত হয়।",
            summaryEn = "Special journals group repetitive transactions like credit purchases, credit sales, and returns efficiently.",
            conceptsBn = listOf(
                "ক্রয় জাবেদা (বাকিতে পণ্য ক্রয়), বিক্রয় জাবেদা (বাকিতে পণ্য বিক্রয়)।",
                "ক্রয় ফেরত বই (Debit Note), বিক্রয় ফেরত বই (Credit Note)।",
                "প্রকৃত জাবেদা (General Journal): সমন্বয়, সংশোধনী ও সমাপনী দাখিলা।"
            ),
            conceptsEn = listOf(
                "Purchases Journal (credit merchandise buys) & Sales Journal (credit sales).",
                "Purchase Returns Book (Debit Note) & Sales Returns Book (Credit Note).",
                "General Journal handles adjustments, corrections, and closing entries."
            ),
            exampleBn = "নগদে পণ্য বিক্রয় কখনো বিক্রয় জাবেদায় যাবে না — এটি নগদান বইয়ে লিপিবদ্ধ হয়।",
            exampleEn = "Cash sales never go into the Credit Sales Journal — they are recorded in the Cash Book.",
            keywords = "special journals subsidiary sales purchase book"
        ),
        lesson(
            id = "l2_ledger",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "খতিয়ান স্থানান্তর (Posting)",
            titleEn = "Ledger Posting",
            summaryBn = "জাবেদা থেকে প্রতিটি হিসাবের আলাদা T-ছক বা চলমান জের ছকে লেনদেন স্থানান্তর করে উদ্বৃত্ত নির্ণয় করা হয়।",
            summaryEn = "Posting transfers journal amounts into individual account ledgers to calculate closing balances.",
            conceptsBn = listOf(
                "T-ছকে বাম পাশে ডেবিট ও ডান পাশে ক্রেডিট।",
                "ব্যালেন্স c/d হলো মাস শেষের জের, যা পরের মাসে b/d হয়ে শুরু হয়।",
                "আধুনিক সফটওয়্যারে (যেমন TallyPrime) চলমান জের (Running Balance) ছক ব্যবহৃত হয়।"
            ),
            conceptsEn = listOf(
                "T-accounts show Debits on the left and Credits on the right.",
                "Balance c/d (carried down) closes the period and becomes next period's Balance b/d.",
                "Accounting software displays live running-balance ledgers automatically."
            ),
            exampleBn = "নগদান হিসাবে ডেবিট মোট ৳ ১,৪০,০০০ এবং ক্রেডিট মোট ৳ ২৫,০০০ হলে ব্যালেন্স c/d = ৳ ১,১৫,০০০ (ডেবিট উদ্বৃত্ত)।",
            exampleEn = "Cash A/C has total debits ৳ 140,000 and credits ৳ 25,000 → closing Debit balance = ৳ 115,000.",
            keywords = "ledger posting t-account balance cd bd"
        ),
        lesson(
            id = "l2_cash_book",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "নগদান বই",
            titleEn = "Cash Book",
            summaryBn = "একঘরা, দুইঘরা ও তিনঘরা নগদান বই নগদ, ব্যাংক ও বাট্টা লেনদেন একত্রে সংরক্ষণ করে — এটি জাবেদা ও খতিয়ান উভয়ই।",
            summaryEn = "Single, double, and triple-column cash books track cash, bank, and cash discounts, acting as both journal and ledger.",
            conceptsBn = listOf(
                "কন্ট্রা এন্ট্রি (C): নগদ ↔ ব্যাংক স্থানান্তর উভয় দিকে বসে।",
                "প্রদত্ত বাট্টা (ডেবিট দিকে) ও প্রাপ্ত বাট্টা (ক্রেডিট দিকে)।",
                "নগদ ঘরের জের কখনোই ক্রেডিট হতে পারে না; ব্যাংক ওভারড্রাফট হলে ক্রেডিট হতে পারে।"
            ),
            conceptsEn = listOf(
                "Contra Entry (C): Cash deposited into Bank or withdrawn from Bank for office use.",
                "Discount Allowed sits on the Debit side; Discount Received sits on the Credit side.",
                "Cash column can never have a credit balance; Bank may show an overdraft."
            ),
            exampleBn = "অফিস প্রয়োজনে ব্যাংক থেকে ৳ ১০,০০০ উত্তোলন (কন্ট্রা এন্ট্রি):\nনগদান ডে. ৳ ১০,০০০\n  ব্যাংক ক্রে. ৳ ১০,০০০",
            exampleEn = "Withdrew ৳ 10,000 from Bank for office cash (Contra):\nCash Dr. ৳ 10,000\n  To Bank Cr. ৳ 10,000",
            keywords = "cash book contra discount bank"
        ),
        lesson(
            id = "l2_petty_cash",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "খুচরা নগদান বই",
            titleEn = "Petty Cash Book",
            summaryBn = "অফিসের ছোটখাট দৈনন্দিন খরচ (চা, ডাক, যাতায়াত) সহজে পরিচালনার জন্য অগ্রদত্ত (Imprest) পদ্ধতিতে খুচরা নগদান বই রাখা হয়।",
            summaryEn = "Petty cash tracks small daily expenses cleanly using the Imprest replenishment system.",
            conceptsBn = listOf(
                "নির্দিষ্ট তহবিল (যেমন ৳ ৫,০০০) প্রধান ক্যাশিয়ার থেকে নেওয়া হয়।",
                "মাস শেষে প্রকৃত খরচের সমান টাকা পুনরায় প্রদান করা হয়।"
            ),
            conceptsEn = listOf(
                "A fixed float (e.g., ৳ 5,000) is handed to the petty cashier.",
                "At period end, only the exact amount spent is reimbursed to restore the float."
            ),
            exampleBn = "অগ্রদত্ত তহবিল ৳ ৫,০০০ থেকে ৳ ৩,৪০০ খরচ হলে মেয়াদ শেষে ৳ ৩,৪০০ পুনরায় জমা দিলে তহবিল আবার ৳ ৫,০০০ হবে।",
            exampleEn = "With a ৳ 5,000 imprest fund and ৳ 3,400 spent, reimbursing ৳ 3,400 restores the balance to ৳ 5,000.",
            keywords = "petty cash imprest float"
        ),
        lesson(
            id = "l2_trial_balance",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "রেওয়ামিল",
            titleEn = "Trial Balance",
            summaryBn = "খতিয়ানের সকল জেরের ডেবিট ও ক্রেডিট তালিকা করে গাণিতিক শুদ্ধতা যাচাই করার বিবরণী হলো রেওয়ামিল।",
            summaryEn = "A summary listing every ledger's ending debit or credit balance to verify total Debits equal total Credits.",
            conceptsBn = listOf(
                "ডেবিট কলামে: সম্পদ, ব্যয়, উত্তোলন।",
                "ক্রেডিট কলামে: দায়, মূলধন, আয়।",
                "সমাপনী মজুদ পণ্য সাধারণত রেওয়ামিলে আসে না (সমন্বিত ক্রয় থাকলে আসে)।"
            ),
            conceptsEn = listOf(
                "Debit column: Assets, Expenses, Drawings.",
                "Credit column: Liabilities, Capital, Revenues.",
                "Closing inventory usually appears outside TB unless Adjusted Purchases is used."
            ),
            exampleBn = "রেওয়ামিল মিলে গেলেও নীতিগত ভুল, বাদ পড়ার ভুল বা পরিপূরক ভুল থেকে যেতে পারে।",
            exampleEn = "A balanced Trial Balance proves arithmetic equality but cannot catch omissions or principle errors.",
            keywords = "trial balance debit credit limitations"
        ),
        lesson(
            id = "l2_adjusting",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "সমন্বয় দাখিলা",
            titleEn = "Adjusting Entries",
            summaryBn = "বকেয়া ভিত্তিক হিসাব (Accrual Basis) অনুসারে সঠিক লাভ-ক্ষতি ও আর্থিক অবস্থা পেতে বছর শেষে সমন্বয় দাখিলা দেওয়া হয়।",
            summaryEn = "End-of-period entries ensuring revenues and expenses are recorded in the period earned or incurred.",
            conceptsBn = listOf(
                "প্রতিটি সমন্বয় দাখিলায় একটি আয়-ব্যয় হিসাব এবং একটি স্থিতিপত্র হিসাব থাকে।",
                "বকেয়া, অগ্রিম, অনুপার্জিত আয় ও অবচয় প্রধান সমন্বয় বিষয়।"
            ),
            conceptsEn = listOf(
                "Every adjusting entry affects one Income Statement account and one Balance Sheet account.",
                "Covers accruals, prepayments, unearned revenue, bad debt provisions, and depreciation."
            ),
            exampleBn = "ডিসেম্বর মাসের বেতন ৳ ১৫,০০০ এখনো বকেয়া থাকলে:\nবেতন খরচ ডে. ৳ ১৫,০০০\n  বকেয়া বেতন ক্রে. ৳ ১৫,০০০",
            exampleEn = "December salary ৳ 15,000 unpaid:\nSalary Expense Dr. ৳ 15,000\n  To Salary Payable Cr. ৳ 15,000",
            keywords = "adjusting accrual matching"
        ),
        lesson(
            id = "l2_closing",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "সমাপনী দাখিলা",
            titleEn = "Closing Entries",
            summaryBn = "হিসাব বছর শেষে আয়, ব্যয় ও উত্তোলন হিসাবগুলোর জের শূন্য করে মূলধনে স্থানান্তরের দাখিলা।",
            summaryEn = "Entries that reset temporary accounts (revenue, expense, drawings) to zero and transfer net income into Equity.",
            conceptsBn = listOf(
                "আয় হিসাব বন্ধ করতে আয় ডেবিট, আয় সারাংশ ক্রেডিট।",
                "ব্যয় হিসাব বন্ধ করতে আয় সারাংশ ডেবিট, ব্যয় ক্রেডিট।",
                "নিট মুনাফা ও উত্তোলন মূলধন হিসাবে স্থানান্তরিত হয়।"
            ),
            conceptsEn = listOf(
                "Close revenues: Dr Revenue, Cr Income Summary.",
                "Close expenses: Dr Income Summary, Cr Expenses.",
                "Close Income Summary & Drawings into Owner's Capital."
            ),
            exampleBn = "বিক্রয় আয় ৳ ৫০,০০০ বন্ধ করতে: বিক্রয় ডেবিট ৳ ৫০,০০০; আয় সারাংশ ক্রেডিট ৳ ৫০,০০০।",
            exampleEn = "To close ৳ 50,000 Sales Revenue: Dr Sales ৳ 50,000; Cr Income Summary ৳ 50,000.",
            keywords = "closing entries temporary permanent"
        ),
        lesson(
            id = "l2_accrual_prepaid",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "বকেয়া ও অগ্রিম খরচ",
            titleEn = "Accrual and Prepaid Expenses",
            summaryBn = "চলতি বছরের অনাদায়ী খরচ হলো বকেয়া (দায়), আর পরবর্তী বছরের জন্য আগেই দেওয়া খরচ হলো অগ্রিম (সম্পদ)।",
            summaryEn = "Accrued expenses are incurred but unpaid (Liability); prepaid expenses are paid ahead of benefit (Asset).",
            conceptsBn = listOf(
                "বকেয়া খরচ: সংশ্লিষ্ট খরচের সাথে যোগ + চলতি দায়।",
                "অগ্রিম খরচ: সংশ্লিষ্ট খরচ থেকে বাদ + চলতি সম্পদ।"
            ),
            conceptsEn = listOf(
                "Accrued Expense: add to current-period expense + report as Current Liability.",
                "Prepaid Expense: deduct unused portion from expense + report as Current Asset."
            ),
            exampleBn = "বার্ষিক বিমা ৳ ২৪,০০০ প্রদান করা হলো, কিন্তু ৬ মাস মেয়াদ শেষ হয়নি: অগ্রিম বিমা ৳ ১২,০০০ সম্পদ হিসেবে দেখাতে হবে।",
            exampleEn = "Paid ৳ 24,000 annual insurance; 6 months remain unexpired → Prepaid Insurance Asset = ৳ 12,000, Expense = ৳ 12,000.",
            keywords = "accrual prepaid insurance adjustment"
        ),
        lesson(
            id = "l2_outstanding",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "প্রাপ্য আয় ও বকেয়া ব্যয়",
            titleEn = "Outstanding Income and Expenses",
            summaryBn = "অর্জিত কিন্তু এখনো নগদে পাওয়া যায়নি এমন আয় হলো প্রাপ্য আয় (সম্পদ), আর অনাদায়ী খরচ হলো বকেয়া ব্যয় (দায়)।",
            summaryEn = "Accrued (outstanding) income is earned but uncollected (Asset); outstanding expense is owed (Liability).",
            conceptsBn = listOf(
                "প্রাপ্য আয়: প্রাপ্য আয় ডেবিট, সংশ্লিষ্ট আয় ক্রেডিট।",
                "বকেয়া ব্যয়: সংশ্লিষ্ট ব্যয় ডেবিট, বকেয়া ব্যয় ক্রেডিট।"
            ),
            conceptsEn = listOf(
                "Accrued Income: Dr Accrued Income (Asset), Cr Income.",
                "Outstanding Expense: Dr Expense, Cr Outstanding Expense (Liability)."
            ),
            exampleBn = "ব্যাংক আমানতে অর্জিত সুদ ৳ ২,৫০০ এখনো জমা হয়নি:\nপ্রাপ্য সুদ ডে. ৳ ২,৫০০\n  সুদ আয় ক্রে. ৳ ২,৫০০",
            exampleEn = "Bank deposit interest earned ৳ 2,500 not yet received:\nAccrued Interest Dr. ৳ 2,500\n  To Interest Income Cr. ৳ 2,500",
            keywords = "outstanding accrued income expense"
        ),
        lesson(
            id = "l2_unearned",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "অনুপার্জিত আয়",
            titleEn = "Unearned Revenue",
            summaryBn = "পণ্য বা সেবা প্রদানের আগেই গ্রাহকের কাছ থেকে প্রাপ্ত অগ্রিম অর্থ হলো অনুপার্জিত আয় — এটি একটি চলতি দায়।",
            summaryEn = "Cash collected before delivering goods or services creates a Current Liability until earned.",
            conceptsBn = listOf(
                "অগ্রিম প্রাপ্তি: নগদান ডেবিট, অনুপার্জিত আয় ক্রেডিট।",
                "সেবা প্রদানের পর: অনুপার্জিত আয় ডেবিট, সেবা আয় ক্রেডিট।"
            ),
            conceptsEn = listOf(
                "On receipt: Dr Cash, Cr Unearned Revenue (Liability).",
                "When earned: Dr Unearned Revenue, Cr Service Revenue."
            ),
            exampleBn = "গ্রাহক থেকে ৳ ৩০,০০০ অগ্রিম নেওয়া হলো এবং মাসে ৳ ১০,০০০-এর সেবা দেওয়া হলো → আয় ৳ ১০,০০০, অবশিষ্ট দায় ৳ ২০,০০০।",
            exampleEn = "Received ৳ 30,000 advance; delivered ৳ 10,000 of work → Revenue ৳ 10,000, remaining Unearned Liability ৳ 20,000.",
            keywords = "unearned revenue deferred liability"
        ),
        lesson(
            id = "l2_bad_debts",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "কুঋণ ও কুঋণ সঞ্চিতি",
            titleEn = "Bad Debts and Provision",
            summaryBn = "দেনাদারের যে অংশ আদায়যোগ্য নয় তা কুঋণ; আর ভবিষ্যৎ সম্ভাব্য ক্ষতির জন্য তৈরি সংরক্ষণ হলো কুঋণ সঞ্চিতি।",
            summaryEn = "Bad debts write off uncollectible receivables; provisions estimate doubtful accounts under prudence.",
            conceptsBn = listOf(
                "নিট দেনাদার = মোট প্রাপ্য − নতুন কুঋণ − নতুন কুঋণ সঞ্চিতি।",
                "আয় বিবরণীতে খরচ = কুঋণ + নতুন কুঋণ + নতুন সঞ্চিতি − পুরাতন সঞ্চিতি।"
            ),
            conceptsEn = listOf(
                "Net Receivables = Gross Receivables − Additional Bad Debts − New Provision.",
                "P&L charge = Bad Debts + New Provision − Old Provision."
            ),
            exampleBn = "প্রাপ্য হিসাব ৳ ১,০০,০০০ এবং ৫% কুঋণ সঞ্চিতি রাখলে সঞ্চিতি = ৳ ৫,০০০ ও নিট প্রাপ্য = ৳ ৯৫,০০০।",
            exampleEn = "On ৳ 100,000 receivables with a 5% provision: Allowance = ৳ 5,000, Net Receivables = ৳ 95,000.",
            keywords = "bad debt provision allowance doubtful"
        ),
        lesson(
            id = "l2_brs",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "ব্যাংক সমন্বয় বিবরণী (BRS)",
            titleEn = "Bank Reconciliation Statement",
            summaryBn = "নগদান বইয়ের ব্যাংক জের ও ব্যাংক বিবরণীর (পাস বই) জেরের পার্থক্যের কারণ মিলানোর বিবরণী।",
            summaryEn = "Reconciles timing and recording differences between Cash Book bank balance and Bank Statement balance.",
            conceptsBn = listOf(
                "ইস্যুকৃত কিন্তু উপস্থাপিত হয়নি এমন চেক (Unpresented cheque)।",
                "জমাকৃত কিন্তু এখনো আদায় হয়নি এমন চেক (Deposit in transit)।",
                "ব্যাংক চার্জ, সুদ, সরাসরি জমা বা এনএসএফ চেক।"
            ),
            conceptsEn = listOf(
                "Unpresented cheques (issued by business, not yet cleared by bank).",
                "Deposits in transit (deposited by business, not yet credited by bank).",
                "Bank charges, bank interest, direct customer credits, NSF cheques."
            ),
            exampleBn = "নগদান বইয়ের জের ৳ ৫০,০০০; ব্যাংক চার্জ ৳ ৫০০ বাদ দিতে হবে ও ব্যাংক সুদ ৳ ১,২০০ যোগ করতে হবে → সমন্বিত জের ৳ ৫০,৭০০।",
            exampleEn = "Cash Book ৳ 50,000 − Bank Charge ৳ 500 + Bank Interest ৳ 1,200 = Adjusted Bank Balance ৳ 50,700.",
            keywords = "BRS bank reconciliation cheque"
        ),
        lesson(
            id = "l2_errors",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "ভুল সংশোধন (Rectification)",
            titleEn = "Rectification of Errors",
            summaryBn = "হিসাব না কেটে বরং সঠিক সংশোধনী জাবেদা দাখিলার মাধ্যমে ভুল সংশোধন করা হয়।",
            summaryEn = "Accounting errors are corrected using proper journal entries rather than erasing or overwriting records.",
            conceptsBn = listOf(
                "রেওয়ামিলে ধরা পড়ে না: বাদ পড়ার ভুল, নীতিগত ভুল, পরিপূরক ভুল, লেখার ভুল।",
                "রেওয়ামিলে ধরা পড়ে: একতরফা পোস্টিং, যোগফলের ভুল, বিপরীত দিকে লেখা।"
            ),
            conceptsEn = listOf(
                "Not revealed by TB: Omission, Principle, Compensating, Commission (wrong account same side).",
                "Revealed by TB: One-sided posting, casting error, transposition/wrong-side posting."
            ),
            exampleBn = "আসবাবপত্র ক্রয় ৳ ১০,০০০ ভুলবশত ‘ক্রয়’ হিসাবে ডেবিট করলে সংশোধনী:\nআসবাবপত্র ডে. ৳ ১০,০০০\n  ক্রয় ক্রে. ৳ ১০,০০০",
            exampleEn = "Furniture ৳ 10,000 wrongly debited to Purchases:\nFurniture Dr. ৳ 10,000\n  To Purchases Cr. ৳ 10,000",
            keywords = "rectification errors principle omission"
        ),
        lesson(
            id = "l2_suspense",
            level = CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "অনিশ্চিত হিসাব (Suspense Account)",
            titleEn = "Suspense Account",
            summaryBn = "রেওয়ামিল না মিললে তাৎক্ষণিকভাবে সমতা আনতে যে অস্থায়ী হিসাব খোলা হয় তাই অনিশ্চিত হিসাব।",
            summaryEn = "A temporary account opened to balance a disagreeing Trial Balance until one-sided errors are located and rectified.",
            conceptsBn = listOf(
                "ডেবিট কম হলে অনিশ্চিত হিসাব ডেবিট দিকে বসে।",
                "সব ভুল সংশোধন হলে অনিশ্চিত হিসাবের জের শূন্য হয়ে বন্ধ হয়ে যায়।"
            ),
            conceptsEn = listOf(
                "Placed on the lighter side of the Trial Balance temporarily.",
                "Once all one-sided errors are corrected, Suspense A/C balance becomes zero."
            ),
            exampleBn = "বিক্রয় বইয়ের যোগফল ৳ ২,০০০ কম লেখা হলে সংশোধনী:\nঅনিশ্চিত হিসাব ডে. ৳ ২,০০০\n  বিক্রয় হিসাব ক্রে. ৳ ২,০০০",
            exampleEn = "Sales book undercast by ৳ 2,000:\nSuspense A/C Dr. ৳ 2,000\n  To Sales A/C Cr. ৳ 2,000",
            keywords = "suspense account undercast overcast"
        ),

        // ==================== LEVEL 3 — ASSETS, LIABILITIES & DEPRECIATION (15 topics) ====================
        lesson(
            id = "l3_fixed_assets",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "স্থায়ী সম্পদ (Fixed Assets)",
            titleEn = "Fixed Assets",
            summaryBn = "এক বছরের বেশি সময় ব্যবসায় ব্যবহারের জন্য অর্জিত ভৌত সম্পদসমূহ (ভূমি, দালান, যন্ত্রপাতি, আসবাবপত্র)।",
            summaryEn = "Long-term tangible assets held for use in business operations rather than immediate resale.",
            conceptsBn = listOf(
                "ক্রয়মূল্য + পরিবহন + সংস্থাপন ব্যয় = স্থায়ী সম্পদের মোট অর্জন ব্যয়।",
                "ভূমি বাদে অধিকাংশ স্থায়ী সম্পদের ওপর অবচয় ধার্য হয়।"
            ),
            conceptsEn = listOf(
                "Capitalized cost includes purchase price, freight, import duties, and installation.",
                "Most fixed assets depreciate over useful life (land normally does not)."
            ),
            exampleBn = "মেশিন ৳ ১,২০,০০০ + পরিবহন ৳ ৫,০০০ + সংস্থাপন ৳ ১০,০০০ → যন্ত্রপাতি হিসাবে লিপিবদ্ধ হবে ৳ ১,৩৫,০০০।",
            exampleEn = "Machine ৳ 120,000 + Freight ৳ 5,000 + Installation ৳ 10,000 = Capitalized Cost ৳ 135,000.",
            keywords = "fixed assets PPE tangible cost"
        ),
        lesson(
            id = "l3_current_assets",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "চলতি সম্পদ (Current Assets)",
            titleEn = "Current Assets",
            summaryBn = "যেসব সম্পদ এক হিসাব বছরের মধ্যে নগদে রূপান্তরিত বা ব্যবহৃত হওয়ার প্রত্যাশা করা হয়।",
            summaryEn = "Assets expected to be converted into cash, sold, or consumed within 12 months or one operating cycle.",
            conceptsBn = listOf(
                "নগদ ও ব্যাংক জমা, প্রাপ্য হিসাব, মজুদ পণ্য, অগ্রিম খরচ।",
                "তরলতা ক্রমে (Liquidity order) সাজানো হয়।"
            ),
            conceptsEn = listOf(
                "Cash, Bank, Accounts Receivable, Inventory, Prepaid Expenses.",
                "Critical for working capital and short-term solvency."
            ),
            exampleBn = "নগদ ৳ ৪০,০০০ + দেনাদার ৳ ৩০,০০০ + মজুদ ৳ ৫০,০০০ = মোট চলতি সম্পদ ৳ ১,২০,০০০।",
            exampleEn = "Cash ৳ 40,000 + Receivables ৳ 30,000 + Inventory ৳ 50,000 = Current Assets ৳ 120,000.",
            keywords = "current assets liquidity working capital"
        ),
        lesson(
            id = "l3_intangible",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "অদৃশ্যমান সম্পদ (Intangible Assets)",
            titleEn = "Intangible Assets",
            summaryBn = "সুনাম (Goodwill), পেটেন্ট, ট্রেডমার্ক ও সফটওয়্যার লাইসেন্স — দৃশ্যমান নয় কিন্তু দীর্ঘমেয়াদি অর্থনৈতিক সুবিধা দেয়।",
            summaryEn = "Non-physical assets providing long-term economic benefits such as Goodwill, Patents, Trademarks, and Software.",
            conceptsBn = listOf(
                "সীমিত মেয়াদি অদৃশ্য সম্পদের ওপর অ্যামোর্টাইজেশন (Amortization) ধার্য হয়।",
                "নিজস্বভাবে সৃষ্ট সুনাম সাধারণত ব্যালেন্স শিটে লিপিবদ্ধ হয় না।"
            ),
            conceptsEn = listOf(
                "Finite-life intangibles are amortized over their useful lives.",
                "Internally generated goodwill is generally not recognized on the Balance Sheet."
            ),
            exampleBn = "৫ বছরের জন্য ৳ ৫০,০০০ দিয়ে পেটেন্ট কিনলে বার্ষিক অ্যামোর্টাইজেশন = ৳ ১০,০০০।",
            exampleEn = "A 5-year patent bought for ৳ 50,000 incurs ৳ 10,000 annual amortization.",
            keywords = "intangible goodwill patent amortization"
        ),
        lesson(
            id = "l3_acquisition_disposal",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "সম্পদ অর্জন ও বিক্রয় (Disposal)",
            titleEn = "Asset Acquisition and Disposal",
            summaryBn = "স্থায়ী সম্পদ বিক্রয়ের সময় নিট বইমূল্য (NBV) ও বিক্রয়মূল্যের পার্থক্য থেকে লাভ বা ক্ষতি নির্ণয় করা হয়।",
            summaryEn = "When disposing of an asset, remove its cost and accumulated depreciation, then recognize gain or loss vs. proceeds.",
            conceptsBn = listOf(
                "বইমূল্য (NBV) = ক্রয়মূল্য − পুঞ্জীভূত অবচয়।",
                "বিক্রয়মূল্য > NBV হলে লাভ; বিক্রয়মূল্য < NBV হলে ক্ষতি।"
            ),
            conceptsEn = listOf(
                "NBV = Original Cost − Accumulated Depreciation.",
                "Gain/Loss = Sale Proceeds − NBV."
            ),
            exampleBn = "মেশিন মূল্য ৳ ১,০০,০০০, পুঞ্জীভূত অবচয় ৳ ৬০,০০০ (NBV ৳ ৪০,০০০)। ৳ ৪৮,০০০-এ বিক্রয় করলে লাভ ৳ ৮,০০০।\nনগদ ডে. ৳ ৪৮,০০০ | পুঞ্জীভূত অবচয় ডে. ৳ ৬০,০০০\n  মেশিন ক্রে. ৳ ১,০০,০০০ | বিক্রয় লাভ ক্রে. ৳ ৮,০০০",
            exampleEn = "Cost ৳ 100,000, Acc. Dep. ৳ 60,000 (NBV ৳ 40,000), sold for ৳ 48,000 → Gain ৳ 8,000.\nDr Cash ৳ 48,000 | Dr Acc. Dep. ৳ 60,000\n  Cr Machine ৳ 100,000 | Cr Gain on Disposal ৳ 8,000",
            keywords = "disposal gain loss NBV fixed asset"
        ),
        lesson(
            id = "l3_depreciation",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "অবচয় (Depreciation)",
            titleEn = "Depreciation",
            summaryBn = "ব্যবহার, সময় ও অপ্রচলিততার কারণে স্থায়ী সম্পদের ব্যয়কে আয়ুষ্কাল জুড়ে বণ্টন করার প্রক্রিয়াই অবচয়।",
            summaryEn = "Systematic allocation of a tangible fixed asset's depreciable cost over its useful life.",
            conceptsBn = listOf(
                "অবচয় একটি অনগদ (Non-cash) পরিচালন খরচ।",
                "এটি মুনাফা কমায় কিন্তু নগদ প্রবাহ সরাসরি কমায় না।"
            ),
            conceptsEn = listOf(
                "Non-cash expense that matches asset cost with the revenues it generates.",
                "Reduces accounting profit without reducing cash balance directly."
            ),
            ruleBn = "অবচয় খরচ ডেবিট | পুঞ্জীভূত অবচয় ক্রেডিট",
            ruleEn = "Dr Depreciation Expense | Cr Accumulated Depreciation",
            exampleBn = "কম্পিউটারের মূল্য ৳ ৬০,০০০ থেকে বছর শেষে ৳ ১২,০০০ অবচয় ধার্য করলে বইমূল্য হবে ৳ ৪৮,০০০।",
            exampleEn = "A ৳ 60,000 computer depreciated by ৳ 12,000 ends year 1 with Net Book Value ৳ 48,000.",
            keywords = "depreciation non-cash expense"
        ),
        lesson(
            id = "l3_slm",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "সরলরৈখিক পদ্ধতি (SLM)",
            titleEn = "Straight Line Method",
            summaryBn = "প্রতি বছর সমান পরিমাণ অবচয় ধার্য করার সবচেয়ে সহজ ও বহুল ব্যবহৃত পদ্ধতি।",
            summaryEn = "Charges an equal amount of depreciation each year across the asset's useful life.",
            conceptsBn = listOf(
                "অবচয়যোগ্য মূল্য = ক্রয়মূল্য − ভগ্নাবশেষ মূল্য।",
                "প্রতি বছর অবচয়ের পরিমাণ অপরিবর্তিত থাকে।"
            ),
            conceptsEn = listOf(
                "Depreciable base = Cost − Salvage Value.",
                "Produces uniform annual depreciation expense."
            ),
            ruleBn = "বার্ষিক অবচয় = (ক্রয়মূল্য − ভগ্নাবশেষ মূল্য) ÷ আয়ুষ্কাল",
            ruleEn = "Annual Dep. = (Cost − Salvage Value) ÷ Useful Life",
            exampleBn = "ক্রয়মূল্য ৳ ১,১০,০০০, ভগ্নাবশেষ মূল্য ৳ ১০,০০০, আয়ুষ্কাল ৫ বছর → বার্ষিক অবচয় = (১,১০,০০০ − ১০,০০০) ÷ ৫ = ৳ ২০,০০০।",
            exampleEn = "Cost ৳ 110,000, Salvage ৳ 10,000, Life 5 yrs → Annual Depreciation = (110,000 − 10,000) ÷ 5 = ৳ 20,000.",
            keywords = "SLM straight line depreciation"
        ),
        lesson(
            id = "l3_wdv",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "ক্রমহ্রাসমান জের পদ্ধতি (WDV)",
            titleEn = "Written Down Value Method",
            summaryBn = "প্রতি বছর প্রারম্ভিক বইমূল্যের ওপর নির্দিষ্ট হারে অবচয় ধার্য হয় — প্রথম বছর বেশি, পরের বছরগুলো ক্রমান্বয়ে কম।",
            summaryEn = "Applies a constant percentage rate to each year's declining opening book value.",
            conceptsBn = listOf(
                "নতুন অবস্থায় মেরামত খরচ কম তাই অবচয় বেশি রাখা যুক্তিসঙ্গত।",
                "বইমূল্য কখনোই পুরোপুরি শূন্য হয় না।"
            ),
            conceptsEn = listOf(
                "Higher depreciation early on balances lower early repair costs.",
                "Book value declines exponentially each year."
            ),
            ruleBn = "বার্ষিক অবচয় = প্রারম্ভিক বইমূল্য × অবচয়ের হার (%)",
            ruleEn = "Annual Dep. = Opening Book Value × Rate%",
            exampleBn = "মূল্য ৳ ১,০০,০০০, হার ২০%: ১ম বছর ৳ ২০,০০০ (বইমূল্য ৳ ৮০,০০০); ২য় বছর ৳ ১৬,০০০ (বইমূল্য ৳ ৬৪,০০০)।",
            exampleEn = "Cost ৳ 100,000 at 20%: Yr 1 = ৳ 20,000 (BV ৳ 80,000); Yr 2 = ৳ 16,000 (BV ৳ 64,000).",
            keywords = "WDV written down value reducing balance"
        ),
        lesson(
            id = "l3_acc_dep",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "পুঞ্জীভূত অবচয়",
            titleEn = "Accumulated Depreciation",
            summaryBn = "কোনো সম্পদের ওপর এ পর্যন্ত ধার্যকৃত মোট অবচয় সংরক্ষণকারী বিপরীত সম্পদ (Contra-Asset) হিসাব।",
            summaryEn = "A contra-asset account summing all depreciation recognized on a fixed asset since acquisition.",
            conceptsBn = listOf(
                "এটি ক্রেডিট উদ্বৃত্ত দেখায় এবং মূল সম্পদ থেকে বাদ দেওয়া হয়।",
                "ঐতিহাসিক ক্রয়মূল্য অক্ষুণ্ণ থাকে।"
            ),
            conceptsEn = listOf(
                "Carries a Credit balance and is deducted from gross asset cost on the Balance Sheet.",
                "Preserves original historical cost visibility."
            ),
            exampleBn = "যন্ত্রপাতি ৳ ২,০০,০০০ − পুঞ্জীভূত অবচয় ৳ ৫০,০০০ = নিট যন্ত্রপাতি ৳ ১,৫০,০০০।",
            exampleEn = "Machinery ৳ 200,000 − Accumulated Depreciation ৳ 50,000 = Net Machinery ৳ 150,000.",
            keywords = "accumulated depreciation contra asset"
        ),
        lesson(
            id = "l3_asset_register",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "সম্পদ নিবন্ধন খাতা (Asset Register)",
            titleEn = "Asset Register",
            summaryBn = "প্রতিটি স্থায়ী সম্পদের ক্রয় তারিখ, সিরিয়াল নম্বর, অবস্থান, অবচয় পদ্ধতি ও বর্তমান বইমূল্য রাখার পূর্ণাঙ্গ তালিকা।",
            summaryEn = "A detailed schedule tracking each asset's code, purchase date, cost, location, depreciation method, and NBV.",
            conceptsBn = listOf(
                "অডিট ও সম্পদের চুরি/অপব্যবহার রোধে অত্যন্ত কার্যকর।",
                "TallyPrime-এর মতো সফটওয়্যারে স্থায়ী সম্পদ লেজারের সহায়ক রেকর্ড হিসেবে ব্যবহৃত হয়।"
            ),
            conceptsEn = listOf(
                "Essential for audits, insurance valuation, and physical asset verification.",
                "Complements the general ledger fixed asset control account."
            ),
            exampleBn = "কলাম: সম্পদ আইডি | নাম | ক্রয় তারিখ | মূল্য | হার | পুঞ্জীভূত অবচয় | নিট বইমূল্য।",
            exampleEn = "Columns: Asset ID | Description | Date | Cost | Method/Rate | Acc. Dep. | NBV.",
            keywords = "asset register fixed asset tracking"
        ),
        lesson(
            id = "l3_loans",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "ঋণ ও ধার (Loans & Borrowings)",
            titleEn = "Loans and Borrowings",
            summaryBn = "ব্যাংক বা আর্থিক প্রতিষ্ঠান থেকে নেওয়া অর্থ যা নির্দিষ্ট সুদসহ পরিশোধ করতে হয় — এটি একটি দায়।",
            summaryEn = "Borrowed funds create a Liability (Current if due within 12 months, Non-current otherwise) — never revenue.",
            conceptsBn = listOf(
                "ঋণ গ্রহণ আয় নয়; এটি সম্পদ (নগদ/ব্যাংক) ও দায় (ঋণ) উভয় বাড়ায়।",
                "কিস্তি পরিশোধে আসল অংশ দায় কমায়, আর সুদ অংশ ব্যয় হিসেবে যায়।"
            ),
            conceptsEn = listOf(
                "Loan proceeds are NOT income; they increase Cash and Loan Liability.",
                "Repayment splits into Principal reduction (Liability ↓) and Interest Expense."
            ),
            exampleBn = "ব্যাংক ঋণ গ্রহণ ৳ ২,০০,০০০:\nব্যাংক ডে. ৳ ২,০০,০০০\n  ব্যাংক ঋণ ক্রে. ৳ ২,০০,০০০",
            exampleEn = "Received ৳ 200,000 bank loan:\nBank Dr. ৳ 200,000\n  To Bank Loan Cr. ৳ 200,000",
            keywords = "loan borrowing principal liability"
        ),
        lesson(
            id = "l3_interest",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "সুদের হিসাব (Interest Calculations)",
            titleEn = "Interest Calculations",
            summaryBn = "সরল সুদ (I = P × R × T) এবং ক্রমহ্রাসমান কিস্তি (EMI/Amortization) পদ্ধতিতে সুদ ও আসলের বিভাজন।",
            summaryEn = "Compute Simple Interest (P × R × T) and reducing-balance installment interest across loan periods.",
            conceptsBn = listOf(
                "সরল সুদে আসল স্থির থাকে।",
                "কিস্তি পদ্ধতিতে (Amortization) প্রতিটি কিস্তির পর আসল কমায় সুদও কমে।"
            ),
            conceptsEn = listOf(
                "Simple Interest uses constant principal.",
                "Reducing-balance schedules charge interest on the remaining unpaid principal."
            ),
            ruleBn = "সরল সুদ = আসল (P) × বার্ষিক হার (R) × সময় (T)",
            ruleEn = "Simple Interest = P × R × T",
            exampleBn = "৳ ১,০০,০০০ ঋণে ১০% হারে ১ বছরের সুদ = ৳ ১০,০০০।",
            exampleEn = "1 year interest on ৳ 100,000 loan at 10% p.a. = ৳ 10,000.",
            keywords = "interest simple reducing balance EMI"
        ),
        lesson(
            id = "l3_owners_capital",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "মালিকের মূলধন",
            titleEn = "Owner's Capital",
            summaryBn = "ব্যবসা শুরু করার সময় বা চলাকালীন মালিক কর্তৃক বিনিয়োগকৃত নগদ ও সম্পদের মোট মূল্য।",
            summaryEn = "Total cash and assets invested by the owner into the business.",
            conceptsBn = listOf(
                "মালিক নগদ ছাড়াও আসবাবপত্র বা পণ্য দিয়ে মূলধন আনতে পারেন।",
                "প্রতিটি মূলধন বিনিয়োগে মূলধন হিসাব ক্রেডিট হয়।"
            ),
            conceptsEn = listOf(
                "Contributions may be cash, bank transfers, equipment, or opening inventory.",
                "Credited to Owner's Capital (Equity)."
            ),
            exampleBn = "মালিক নগদ ৳ ১,০০,০০০ ও ৳ ৩০,০০০ আসবাবপত্র আনলে মূলধন ক্রেডিট হবে ৳ ১,৩০,০০০।",
            exampleEn = "Owner invests ৳ 100,000 cash + ৳ 30,000 furniture → Capital credited ৳ 130,000.",
            keywords = "owner capital investment"
        ),
        lesson(
            id = "l3_additional_capital",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "অতিরিক্ত মূলধন",
            titleEn = "Additional Capital",
            summaryBn = "বছরের মাঝখানে ব্যবসা সম্প্রসারণের জন্য মালিক নতুন করে যে অর্থ বা সম্পদ আনেন তা অতিরিক্ত মূলধন।",
            summaryEn = "Fresh capital injected by the owner during the accounting period after initial startup.",
            conceptsBn = listOf(
                "সমাপনী মূলধন নির্ণয়ে প্রারম্ভিক মূলধনের সাথে অতিরিক্ত মূলধন যোগ হয়।",
                "মূলধনের ওপর সুদ গণনায় সময়-ভিত্তিক অনুপাত (Time-weighting) লাগে।"
            ),
            conceptsEn = listOf(
                "Added directly to Opening Capital when computing Ending Equity.",
                "Pro-rated by months if interest on capital is calculated."
            ),
            exampleBn = "প্রারম্ভিক মূলধন ৳ ১,৫০,০০০ + জুলাই মাসে অতিরিক্ত মূলধন ৳ ৫০,০০০ = মোট বিনিয়োগ ৳ ২,০০,০০০।",
            exampleEn = "Opening Capital ৳ 150,000 + Additional Capital ৳ 50,000 = ৳ 200,000 total contributed capital.",
            keywords = "additional capital fresh equity"
        ),
        lesson(
            id = "l3_drawings",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "উত্তোলন হিসাব (Drawings)",
            titleEn = "Drawings",
            summaryBn = "মালিক ব্যক্তিগত প্রয়োজনে নগদ টাকা বা পণ্য গ্রহণ করলে উত্তোলন হিসাব ডেবিট হয় এবং মালিকানা স্বত্ব কমে।",
            summaryEn = "Personal withdrawals of cash or goods by the owner reduce Owner's Equity.",
            conceptsBn = listOf(
                "পণ্য উত্তোলন করলে ‘ক্রয়’ হিসাব ক্রেডিট করা হয়।",
                "জীবন বিমা বা আয়কর প্রদান ব্যক্তিগত হলে উত্তোলন হিসেবে গণ্য হয়।"
            ),
            conceptsEn = listOf(
                "Goods taken for personal use credit Purchases (or Inventory).",
                "Owner's personal bills paid by business cash are Drawings."
            ),
            exampleBn = "মালিক ব্যক্তিগত প্রয়োজনে ৳ ৪,০০০ টাকার পণ্য নিলে:\nউত্তোলন ডে. ৳ ৪,০০০\n  ক্রয় ক্রে. ৳ ৪,০০০",
            exampleEn = "Owner takes goods costing ৳ 4,000:\nDrawings Dr. ৳ 4,000\n  To Purchases Cr. ৳ 4,000",
            keywords = "drawings personal withdrawal"
        ),
        lesson(
            id = "l3_equity_calc",
            level = CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "মালিকানা স্বত্ব নির্ণয়",
            titleEn = "Owner's Equity Calculations",
            summaryBn = "প্রারম্ভিক মূলধন, অতিরিক্ত মূলধন, নিট মুনাফা/ক্ষতি এবং উত্তোলন সমন্বয় করে সমাপনী মালিকানা স্বত্ব বের করা হয়।",
            summaryEn = "Calculate ending equity from opening balance, contributions, net profit/loss, and drawings.",
            conceptsBn = listOf(
                "মুনাফা হলে মালিকানা স্বত্ব বাড়ে, ক্ষতি হলে কমে।",
                "সবসময় পরীক্ষা করুন: সমাপনী মালিকানা স্বত্ব = সমাপনী সম্পদ − সমাপনী দায়।"
            ),
            conceptsEn = listOf(
                "Profits increase Equity; losses and drawings reduce Equity.",
                "Cross-check: Ending Equity = Ending Assets − Ending Liabilities."
            ),
            ruleBn = "সমাপনী স্বত্ব = প্রারম্ভিক মূলধন + অতিরিক্ত মূলধন + নিট মুনাফা − উত্তোলন",
            ruleEn = "Ending Equity = Opening Capital + Additional Capital + Net Profit − Drawings",
            exampleBn = "৳ ২,০০,০০০ + ৳ ৫০,০০০ + ৳ ৭৫,০০০ − ৳ ২৫,০০০ = ৳ ৩,০০,০০০।",
            exampleEn = "৳ 200,000 + ৳ 50,000 + ৳ 75,000 − ৳ 25,000 = ৳ 300,000.",
            keywords = "equity formula ending capital"
        )
    )
}
