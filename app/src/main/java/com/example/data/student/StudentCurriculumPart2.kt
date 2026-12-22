package com.example.data.student

import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.LessonContent
import com.example.model.LocalizedText

/**
 * Levels 4–6 of the Comprehensive Student Accounting Curriculum (33 bilingual lessons).
 */
object StudentCurriculumPart2 {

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
        minutes: Int = 6,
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
        // ==================== LEVEL 4 — FINANCIAL STATEMENTS (10 topics) ====================
        lesson(
            id = "l4_trading",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "ক্রয়-বিক্রয় হিসাব (Trading Account)",
            titleEn = "Trading Account",
            summaryBn = "পণ্য ক্রয়-বিক্রয় ও প্রত্যক্ষ খরচের ভিত্তিতে মোট মুনাফা বা মোট ক্ষতি নির্ণয় করা হয়।",
            summaryEn = "Determines Gross Profit or Gross Loss from net sales and cost of goods sold.",
            conceptsBn = listOf(
                "বিক্রীত পণ্যের ব্যয় (COGS) = প্রারম্ভিক মজুদ + নিট ক্রয় + প্রত্যক্ষ খরচ − সমাপনী মজুদ।",
                "মোট মুনাফা = নিট বিক্রয় − COGS।"
            ),
            conceptsEn = listOf(
                "COGS = Opening Inventory + Net Purchases + Direct Expenses − Closing Inventory.",
                "Gross Profit = Net Sales − COGS."
            ),
            ruleBn = "মোট মুনাফা = নিট বিক্রয় − বিক্রীত পণ্যের ব্যয়",
            ruleEn = "Gross Profit = Net Sales − COGS",
            exampleBn = "বিক্রয় ৳ ৩,০০,০০০; প্রারম্ভিক মজুদ ৳ ৪০,০০০ + ক্রয় ৳ ১,৮০,০০০ − সমাপনী মজুদ ৳ ৩০,০০০ → COGS ৳ ১,৯০,০০০, মোট মুনাফা ৳ ১,১০,০০০।",
            exampleEn = "Sales ৳ 300,000; COGS = 40,000 + 180,000 − 30,000 = ৳ 190,000 → Gross Profit = ৳ 110,000.",
            keywords = "trading account gross profit COGS"
        ),
        lesson(
            id = "l4_pl_account",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "লাভ-ক্ষতি হিসাব (Profit & Loss)",
            titleEn = "Profit and Loss Account",
            summaryBn = "মোট মুনাফার সাথে পরোক্ষ আয় যোগ এবং পরোক্ষ ও পরিচালন ব্যয় বাদ দিয়ে নিট মুনাফা নির্ণয়।",
            summaryEn = "Takes Gross Profit, adds other income, and deducts operating/administrative/selling/finance expenses to reach Net Profit.",
            conceptsBn = listOf(
                "পরোক্ষ খরচ: অফিস ভাড়া, বেতন, বিজ্ঞাপন, অবচয়, সুদ, কুঋণ।",
                "পরোক্ষ আয়: প্রাপ্ত কমিশন, ব্যাংক সুদ, সম্পদ বিক্রয় লাভ।"
            ),
            conceptsEn = listOf(
                "Indirect expenses: Rent, Salary, Marketing, Depreciation, Interest, Bad Debts.",
                "Other income: Commission received, Interest income, Gain on asset disposal."
            ),
            ruleBn = "নিট মুনাফা = মোট মুনাফা + অন্যান্য আয় − পরোক্ষ ব্যয়",
            ruleEn = "Net Profit = Gross Profit + Other Income − Indirect Expenses",
            exampleBn = "মোট মুনাফা ৳ ১,১০,০০০ + অন্যান্য আয় ৳ ৫,০০০ − পরিচালন ব্যয় ৳ ৬৫,০০০ = নিট মুনাফা ৳ ৫০,০০০।",
            exampleEn = "GP ৳ 110,000 + Other Income ৳ 5,000 − Expenses ৳ 65,000 = Net Profit ৳ 50,000.",
            keywords = "profit and loss net profit"
        ),
        lesson(
            id = "l4_income_stmt",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "বিশদ আয় বিবরণী (Income Statement)",
            titleEn = "Income Statement",
            summaryBn = "আধুনিক বহুমাত্রিক (Multi-step) আয় বিবরণী — বিক্রয়, মোট মুনাফা, পরিচালন মুনাফা ও কর-পরবর্তী নিট মুনাফা ধাপে ধাপে দেখায়।",
            summaryEn = "Modern multi-step presentation showing Net Sales, Gross Profit, Operating Profit (EBIT), and Net Income.",
            conceptsBn = listOf(
                "এক-ধাপ ও বহু-ধাপ (Multi-step) ফরম্যাট।",
                "ব্যাংক ও বিনিয়োগকারীরা পরিচালন দক্ষতা মাপতে EBIT পর্যবেক্ষণ করেন।"
            ),
            conceptsEn = listOf(
                "Single-step vs. multi-step format.",
                "Separating operating profit (EBIT) highlights core business performance."
            ),
            exampleBn = "বিক্রয় ৳ ৫,০০,০০০ − COGS ৳ ৩,০০,০০০ = GP ৳ ২,০০,০০০ − পরিচালন ব্যয় ৳ ১,১০,০০০ = EBIT ৳ ৯০,০০০ − সুদ ৳ ১০,০০০ = ৳ ৮০,০০০।",
            exampleEn = "Sales ৳ 500k − COGS ৳ 300k = GP ৳ 200k − OpEx ৳ 110k = EBIT ৳ 90k − Interest ৳ 10k = EBT ৳ 80k.",
            keywords = "income statement EBIT multi-step"
        ),
        lesson(
            id = "l4_balance_sheet",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "আর্থিক অবস্থার বিবরণী (Balance Sheet)",
            titleEn = "Balance Sheet",
            summaryBn = "একটি নির্দিষ্ট তারিখে প্রতিষ্ঠানের মোট সম্পদ, দায় ও মালিকানা স্বত্বের স্থিরচিত্র।",
            summaryEn = "A point-in-time snapshot proving Total Assets equal Total Liabilities plus Owner's Equity.",
            conceptsBn = listOf(
                "স্থায়ী সম্পদ + চলতি সম্পদ = মোট সম্পদ।",
                "মালিকানা স্বত্ব + দীর্ঘমেয়াদি দায় + চলতি দায় = মোট দায় ও স্বত্ব।"
            ),
            conceptsEn = listOf(
                "Assets split into Non-Current (less Acc. Dep.) and Current Assets.",
                "Liabilities split into Non-Current and Current Liabilities plus Ending Equity."
            ),
            exampleBn = "নিট স্থায়ী সম্পদ ৳ ৩,০০,০০০ + চলতি সম্পদ ৳ ১,৫০,০০০ = ৳ ৪,৫০,০০০ = দায় ৳ ১,৫০,০০০ + স্বত্ব ৳ ৩,০০,০০০।",
            exampleEn = "Non-Current ৳ 300k + Current ৳ 150k = Total Assets ৳ 450k = Liabilities ৳ 150k + Equity ৳ 300k.",
            keywords = "balance sheet financial position"
        ),
        lesson(
            id = "l4_changes_equity",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "মালিকানা স্বত্ব পরিবর্তন বিবরণী",
            titleEn = "Statement of Changes in Equity",
            summaryBn = "প্রারম্ভিক মূলধন থেকে সমাপনী মূলধন পর্যন্ত প্রতিটি পরিবর্তন (বিনিয়োগ, মুনাফা, লভ্যাংশ/উত্তোলন) দেখায়।",
            summaryEn = "Explains how owner's/shareholders' equity changed between opening and closing balance dates.",
            conceptsBn = listOf(
                "একক মালিকানায়: প্রারম্ভিক মূলধন + অতিরিক্ত মূলধন + নিট লাভ − উত্তোলন।",
                "কোম্পানিতে: শেয়ার মূলধন, সংরক্ষিত আয়, লভ্যাংশ।"
            ),
            conceptsEn = listOf(
                "Sole proprietorship: Opening + Contributions + Net Profit − Drawings.",
                "Companies: Share capital, reserves, retained earnings, dividends."
            ),
            exampleBn = "প্রারম্ভিক ৳ ২,৫০,০০০ + নিট লাভ ৳ ৮০,০০০ − উত্তোলন ৳ ৩০,০০০ = সমাপনী ৳ ৩,০০,০০০।",
            exampleEn = "Opening ৳ 250k + Profit ৳ 80k − Drawings ৳ 30k = Closing Equity ৳ 300k.",
            keywords = "changes in equity retained earnings"
        ),
        lesson(
            id = "l4_cash_flow",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "নগদ প্রবাহ বিবরণী (Cash Flow)",
            titleEn = "Cash Flow Statement",
            summaryBn = "পরিচালন, বিনিয়োগ ও অর্থায়ন কার্যক্রম থেকে নগদের আসা-যাওয়া দেখায় — মুনাফা আর নগদ টাকা এক নয়!",
            summaryEn = "Classifies cash inflows/outflows into Operating, Investing, and Financing activities — explaining why Profit ≠ Cash.",
            conceptsBn = listOf(
                "পরিচালন (Operating): বিক্রি থেকে প্রাপ্তি, সরবরাহকারী/বেতন পরিশোধ; অনগদ অবচয় মুনাফায় ফেরত যোগ হয়।",
                "বিনিয়োগ (Investing): স্থায়ী সম্পদ ক্রয়/বিক্রয়।",
                "অর্থায়ন (Financing): মূলধন, ঋণ গ্রহণ/পরিশোধ, উত্তোলন।"
            ),
            conceptsEn = listOf(
                "Operating: core business cash (add back non-cash depreciation; adjust working capital).",
                "Investing: buying or selling fixed assets.",
                "Financing: owner contributions, loans, repayments, dividends/drawings."
            ),
            exampleBn = "নিট মুনাফা ৳ ৫০,০০০ + অবচয় ৳ ১০,০০০ − প্রাপ্য বৃদ্ধি ৳ ১৫,০০০ = পরিচালন নগদ প্রবাহ ৳ ৪৫,০০০।",
            exampleEn = "Net Profit ৳ 50k + Depreciation ৳ 10k − Increase in Receivables ৳ 15k = Operating Cash Flow ৳ 45k.",
            keywords = "cash flow operating investing financing profit vs cash"
        ),
        lesson(
            id = "l4_adjustments_fs",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "আর্থিক বিবরণীতে সমন্বয়",
            titleEn = "Adjustments in Financial Statements",
            summaryBn = "সমাপনী মজুদ, বকেয়া/অগ্রিম খরচ, অবচয় ও কুঋণ সঞ্চিতির প্রতিটি সমন্বয় সবসময় দুই জায়গায় প্রভাব ফেলে।",
            summaryEn = "Every adjustment below the Trial Balance appears twice: once in Income Statement/Trading and once in Balance Sheet.",
            conceptsBn = listOf(
                "সমাপনী মজুদ: Trading-এ COGS কমায় + Balance Sheet-এ চলতি সম্পদ।",
                "অবচয়: P&L-এ খরচ + Balance Sheet-এ সম্পদ থেকে বিয়োগ।"
            ),
            conceptsEn = listOf(
                "Closing Stock: reduces COGS + reported as Current Asset.",
                "Depreciation: expense in P&L + increases Accumulated Depreciation."
            ),
            exampleBn = "বকেয়া ভাড়া ৳ ৮,০০০: ভাড়া খরচে ৳ ৮,০০০ যোগ + চলতি দায়ে ৳ ৮,০০০।",
            exampleEn = "Outstanding Rent ৳ 8,000: add to Rent Expense + report as Current Liability.",
            keywords = "adjustments final accounts double effect"
        ),
        lesson(
            id = "l4_fs_analysis",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "আর্থিক বিবরণী বিশ্লেষণ",
            titleEn = "Financial Statement Analysis",
            summaryBn = "অনুভূমিক (Horizontal) ও উল্লম্ব (Vertical/Common-size) বিশ্লেষণের মাধ্যমে প্রবণতা ও সক্ষমতা মূল্যায়ন।",
            summaryEn = "Evaluate trends and structure using Horizontal (YoY), Vertical (Common-size %), and Ratio analysis.",
            conceptsBn = listOf(
                "অনুভূমিক বিশ্লেষণ: বছরের পর বছর বৃদ্ধি/হ্রাসের হার।",
                "উল্লম্ব বিশ্লেষণ: প্রতিটি ব্যয়কে মোট বিক্রয়ের শতকরা (%) হিসেবে দেখা।"
            ),
            conceptsEn = listOf(
                "Horizontal: compares multi-year growth rates.",
                "Vertical: expresses each line item as a % of Sales or Total Assets."
            ),
            exampleBn = "২০২৫-এর বিক্রয় ৳ ৪ লক্ষ থেকে ২০২৬-এ ৳ ৫ লক্ষ হলে প্রবৃদ্ধি = (১ ÷ ৪) × ১০০ = ২৫%।",
            exampleEn = "Sales rising from ৳ 400k to ৳ 500k shows 25% horizontal growth.",
            keywords = "analysis horizontal vertical common size"
        ),
        lesson(
            id = "l4_ratios",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "হিসাব অনুপাত (Accounting Ratios)",
            titleEn = "Accounting Ratios",
            summaryBn = "তারল্য, লাভজনকতা ও ঋণ-সক্ষমতা মাপার মূল অনুপাতসমূহ।",
            summaryEn = "Key liquidity, profitability, and solvency ratios turning raw statements into clear signals.",
            conceptsBn = listOf(
                "চলতি অনুপাত = চলতি সম্পদ ÷ চলতি দায় (সাধারণত ২:১ আদর্শ)।",
                "ত্বরিত অনুপাত (Quick) = (চলতি সম্পদ − মজুদ) ÷ চলতি দায়।",
                "মোট মুনাফা হার, নিট মুনাফা হার, ঋণ-ইক্যুইটি ও ROE।"
            ),
            conceptsEn = listOf(
                "Current Ratio = Current Assets ÷ Current Liabilities.",
                "Quick Ratio = (Cash + Receivables) ÷ Current Liabilities.",
                "Gross/Net Margin %, Debt-to-Equity, Return on Equity (ROE)."
            ),
            exampleBn = "চলতি সম্পদ ৳ ২,০০,০০০ ÷ চলতি দায় ৳ ১,০০,০০০ = চলতি অনুপাত ২.০x।",
            exampleEn = "Current Assets ৳ 200k ÷ Current Liabilities ৳ 100k = Current Ratio 2.0x.",
            keywords = "ratios current quick margin ROE debt equity"
        ),
        lesson(
            id = "l4_working_capital",
            level = CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS,
            tier = DifficultyTier.INTERMEDIATE,
            titleBn = "কার্যকরী মূলধন বিশ্লেষণ",
            titleEn = "Working Capital Analysis",
            summaryBn = "দৈনন্দিন ব্যবসা পরিচালনার জন্য প্রয়োজনীয় স্বল্পমেয়াদি তহবিল হলো কার্যকরী মূলধন।",
            summaryEn = "Measures short-term financial cushion available to fund everyday operations.",
            conceptsBn = listOf(
                "নিট কার্যকরী মূলধন = চলতি সম্পদ − চলতি দায়।",
                "ঋণাত্মক কার্যকরী মূলধন স্বল্পমেয়াদি নগদ সংকটের ইঙ্গিত দেয়।"
            ),
            conceptsEn = listOf(
                "Net Working Capital = Current Assets − Current Liabilities.",
                "Efficient receivables/inventory turnover frees up operating cash."
            ),
            ruleBn = "Working Capital = Current Assets − Current Liabilities",
            ruleEn = "Working Capital = Current Assets − Current Liabilities",
            exampleBn = "চলতি সম্পদ ৳ ৩,৫০,০০০ − চলতি দায় ৳ ২,০০,০০০ = ৳ ১,৫০,০০০।",
            exampleEn = "Current Assets ৳ 350k − Current Liabilities ৳ 200k = ৳ 150k Working Capital.",
            keywords = "working capital liquidity cycle"
        ),

        // ==================== LEVEL 5 — ADVANCED ACCOUNTING (12 topics) ====================
        lesson(
            id = "l5_partnership",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "অংশীদারি হিসাববিজ্ঞান",
            titleEn = "Partnership Accounting",
            summaryBn = "চুক্তিপত্র অনুযায়ী দুই বা ততোধিক অংশীদারের মুনাফা বণ্টন, মূলধনের সুদ, উত্তোলনের সুদ ও বেতন হিসাব।",
            summaryEn = "Allocating profits, interest on capital/drawings, and partner salaries through the P&L Appropriation Account.",
            conceptsBn = listOf(
                "চুক্তি না থাকলে লাভ-ক্ষতি সমান হারে বণ্টিত হয়।",
                "স্থির মূলধন ও পরিবর্তনশীল মূলধন পদ্ধতি।"
            ),
            conceptsEn = listOf(
                "Without a partnership deed, profits are shared equally (educational rule).",
                "Fixed vs. fluctuating partner capital accounts."
            ),
            exampleBn = "বণ্টনযোগ্য মুনাফা ৳ ৯০,০০০ (অনুপাত ২:১): A পাবে ৳ ৬০,০০০ এবং B পাবে ৳ ৩০,০০০।",
            exampleEn = "Divisible profit ৳ 90,000 in 2:1 ratio → Partner A: ৳ 60,000, Partner B: ৳ 30,000.",
            keywords = "partnership appropriation ratio"
        ),
        lesson(
            id = "l5_admission_retirement",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "অংশীদারের আগমন ও অবসর",
            titleEn = "Admission and Retirement of Partners",
            summaryBn = "নতুন অংশীদার এলে বা কেউ অবসর নিলে পুনর্মূল্যায়ন, সুনাম ও নতুন মুনাফা বণ্টন অনুপাত নির্ণয় করতে হয়।",
            summaryEn = "Revalue assets/liabilities, compute sacrificing/gaining ratios, and adjust goodwill on admission or retirement.",
            conceptsBn = listOf(
                "ত্যাগ অনুপাত = পুরাতন অনুপাত − নতুন অনুপাত (আগমনে)।",
                "অর্জন অনুপাত = নতুন অনুপাত − পুরাতন অনুপাত (অবসরে)।"
            ),
            conceptsEn = listOf(
                "Sacrificing Ratio = Old Share − New Share (admission).",
                "Gaining Ratio = New Share − Old Share (retirement)."
            ),
            exampleBn = "সম্পদের মূল্য ৳ ২০,০০০ বাড়লে: সম্পদ ডে. ৳ ২০,০০০; পুনর্মূল্যায়ন ক্রে. ৳ ২০,০০০।",
            exampleEn = "Asset revalued up by ৳ 20,000: Dr Asset ৳ 20,000; Cr Revaluation A/C ৳ 20,000.",
            keywords = "admission retirement goodwill revaluation"
        ),
        lesson(
            id = "l5_company",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "কোম্পানি হিসাববিজ্ঞান",
            titleEn = "Company Accounting",
            summaryBn = "যৌথ মূলধনী কোম্পানির আইনগত সত্তা, সীমিত দায় ও আর্থিক বিবরণীর কাঠামো।",
            summaryEn = "Corporate accounting for separate legal entities with limited liability and board-approved financial statements.",
            conceptsBn = listOf(
                "প্রাইভেট ও পাবলিক লিমিটেড কোম্পানি।",
                "সংরক্ষিত আয় ও লভ্যাংশ ঘোষণা।"
            ),
            conceptsEn = listOf(
                "Private vs. Public Limited companies.",
                "Retained earnings, statutory reserves, and dividend distributions."
            ),
            exampleBn = "শেয়ারহোল্ডারদের দায় কেবল তাদের শেয়ারের অবশিষ্ট তলবকৃত অর্থের মধ্যে সীমাবদ্ধ।",
            exampleEn = "Shareholders' liability is limited to unpaid capital on their shares.",
            keywords = "company limited liability dividend"
        ),
        lesson(
            id = "l5_share_capital",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "শেয়ার মূলধন (Share Capital)",
            titleEn = "Share Capital",
            summaryBn = "অনুমোদিত, ইস্যুকৃত, বিলিকৃত, তলবকৃত ও আদায়কৃত শেয়ার মূলধনের শ্রেণিবিন্যাস।",
            summaryEn = "Hierarchy of share capital: Authorized, Issued, Subscribed, Called-up, and Paid-up.",
            conceptsBn = listOf(
                "সাধারণ শেয়ার (Ordinary) ও অগ্রাধিকার শেয়ার (Preference)।",
                "আদায়কৃত মূলধনই ব্যালেন্স শিটের মূলধন হিসেবে যোগ হয়।"
            ),
            conceptsEn = listOf(
                "Ordinary shares carry voting rights; preference shares carry fixed dividend priority.",
                "Paid-up share capital forms core corporate equity."
            ),
            exampleBn = "১০,০০০ শেয়ার × অভিহিত মূল্য ৳ ১০ = ৳ ১,০০,০০০ শেয়ার মূলধন।",
            exampleEn = "10,000 shares × ৳ 10 par value = ৳ 100,000 Share Capital.",
            keywords = "share capital par value equity"
        ),
        lesson(
            id = "l5_shares_debentures",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "শেয়ার ও ঋণপত্র ইস্যু",
            titleEn = "Issue of Shares and Debentures",
            summaryBn = "সমহারে, অধিহারে (Premium) ও অবহারে (Discount) শেয়ার এবং দীর্ঘমেয়াদি ঋণপত্র ইস্যু করার জাবেদা।",
            summaryEn = "Accounting for issuing shares at par/premium and long-term debentures (debt instruments).",
            conceptsBn = listOf(
                "শেয়ার অধিহার মালিকানা স্বত্বে (Capital Reserve) বসে।",
                "ঋণপত্র একটি দীর্ঘমেয়াদি দায়, যার ওপর নির্দিষ্ট সুদ দিতে হয়।"
            ),
            conceptsEn = listOf(
                "Share Premium is part of Equity reserves.",
                "Debentures are long-term Liabilities paying fixed contractual interest."
            ),
            exampleBn = "৳ ১০ শেয়ার ৳ ১২-এ ইস্যু (১,০০০ শেয়ার):\nব্যাংক ডে. ৳ ১২,০০০\n  শেয়ার মূলধন ক্রে. ৳ ১০,০০০\n  শেয়ার অধিহার ক্রে. ৳ ২,০০০",
            exampleEn = "1,000 shares (৳ 10 par) issued at ৳ 12:\nDr Bank ৳ 12,000\n  Cr Share Capital ৳ 10,000\n  Cr Share Premium ৳ 2,000",
            keywords = "issue shares debenture premium par"
        ),
        lesson(
            id = "l5_cost_accounting",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "ব্যয় হিসাববিজ্ঞান (Cost Accounting)",
            titleEn = "Cost Accounting",
            summaryBn = "পণ্য বা সেবার প্রকৃত উৎপাদন ব্যয় নির্ণয়, বিশ্লেষণ ও ব্যয় নিয়ন্ত্রণের পদ্ধতি।",
            summaryEn = "Tracks, classifies, and controls production costs to support pricing and efficiency.",
            conceptsBn = listOf(
                "প্রত্যক্ষ ব্যয় (Prime Cost) ও পরোক্ষ ব্যয় (Overhead)।",
                "স্থির ব্যয় (Fixed) ও পরিবর্তনশীল ব্যয় (Variable)।"
            ),
            conceptsEn = listOf(
                "Prime Cost = Direct Materials + Direct Labour.",
                "Fixed vs. Variable vs. Semi-variable costs."
            ),
            exampleBn = "মুখ্য ব্যয় ৳ ৬০,০০০ + কারখানা উপরিব্যয় ৳ ২৫,০০০ = উৎপাদন ব্যয় ৳ ৮৫,০০০।",
            exampleEn = "Prime Cost ৳ 60k + Factory Overhead ৳ 25k = Works/Factory Cost ৳ 85k.",
            keywords = "cost accounting prime overhead fixed variable"
        ),
        lesson(
            id = "l5_mat_lab_oh",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "কাঁচামাল, শ্রম ও উপরিব্যয়",
            titleEn = "Material, Labour and Overhead Cost",
            summaryBn = "উৎপাদন ব্যয়ের তিনটি মূল উপাদান ও তাদের একক ব্যয় বণ্টন পদ্ধতি।",
            summaryEn = "The three core elements of product cost and overhead absorption rates.",
            conceptsBn = listOf(
                "EOQ (মিতব্যয়ী ফরমায়েশ পরিমাণ) কাঁচামাল ব্যয় কমায়।",
                "উপরিব্যয় শোষণ হার = বাজেটকৃত উপরিব্যয় ÷ ভিত্তি ঘণ্টা।"
            ),
            conceptsEn = listOf(
                "EOQ optimizes ordering vs. carrying costs.",
                "Overhead absorption rate = Budgeted Overhead ÷ Allocation Base."
            ),
            exampleBn = "উপরিব্যয় ৳ ১,০০,০০০ ÷ ৫,০০০ শ্রম ঘণ্টা = ঘণ্টাপ্রতি ৳ ২০ শোষণ হার।",
            exampleEn = "৳ 100,000 overhead ÷ 5,000 labour hours = ৳ 20/hour absorption rate.",
            keywords = "material labour overhead EOQ"
        ),
        lesson(
            id = "l5_job_process",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "কার্যাদেশ ও প্রক্রিয়া ব্যয় নির্ণয়",
            titleEn = "Job Costing and Process Costing",
            summaryBn = "বিশেষ অর্ডারের জন্য Job Costing এবং ধারাবাহিক বৃহৎ উৎপাদনের জন্য Process Costing ব্যবহৃত হয়।",
            summaryEn = "Job costing fits custom orders; process costing fits continuous mass production through sequential stages.",
            conceptsBn = listOf(
                "প্রিন্টিং প্রেস/ফার্নিচার অর্ডার → Job Costing।",
                "টেক্সটাইল/চিনি/সিমেন্ট শিল্প → Process Costing (স্বাভাবিক ও অস্বাভাবিক ক্ষতি)।"
            ),
            conceptsEn = listOf(
                "Job Costing: custom furniture, printing, construction.",
                "Process Costing: textiles, chemicals, cement (normal vs. abnormal loss)."
            ),
            exampleBn = "একটি কাস্টম অর্ডারে কাঁচামাল ৳ ১৫,০০০ + শ্রম ৳ ১০,০০০ + উপরিব্যয় ৳ ৫,০০০ = মোট জব ব্যয় ৳ ৩০,০০০।",
            exampleEn = "Custom job: Material ৳ 15k + Labour ৳ 10k + OH ৳ 5k = Total Job Cost ৳ 30k.",
            keywords = "job costing process costing"
        ),
        lesson(
            id = "l5_marginal",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "প্রান্তিক ব্যয় ও ব্রেক-ইভেন",
            titleEn = "Marginal Costing",
            summaryBn = "CVP বিশ্লেষণ, অনুদান প্রান্ত (Contribution Margin) এবং সমচ্ছেদ বিন্দু (Break-Even Point)।",
            summaryEn = "Uses contribution margin to determine break-even volume and short-term pricing decisions.",
            conceptsBn = listOf(
                "অনুদান প্রান্ত (CM) = বিক্রয় − পরিবর্তনশীল ব্যয়।",
                "সমচ্ছেদ বিন্দু (একক) = স্থির ব্যয় ÷ এককপ্রতি CM।"
            ),
            conceptsEn = listOf(
                "Contribution Margin = Sales − Variable Costs.",
                "BEP (units) = Fixed Costs ÷ Unit Contribution Margin."
            ),
            ruleBn = "BEP (একক) = স্থির ব্যয় ÷ (একক বিক্রয়মূল্য − একক পরিবর্তনশীল ব্যয়)",
            ruleEn = "BEP (units) = Fixed Cost ÷ (Price − Variable Cost/unit)",
            exampleBn = "স্থির ব্যয় ৳ ৬০,০০০; বিক্রয়মূল্য ৳ ১০০, পরিবর্তনশীল ব্যয় ৳ ৬০ → CM ৳ ৪০ → BEP = ১,৫০০ একক।",
            exampleEn = "FC ৳ 60k, Price ৳ 100, VC ৳ 60 → CM ৳ 40 → BEP = 1,500 units.",
            keywords = "marginal costing CVP BEP break even"
        ),
        lesson(
            id = "l5_budget",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "বাজেটীয় নিয়ন্ত্রণ",
            titleEn = "Budgetary Control",
            summaryBn = "বাজেট তৈরি করে প্রকৃত ফলাফলের সাথে তুলনা ও বিচ্যুতি (Variance) বিশ্লেষণ।",
            summaryEn = "Plans targets via budgets, compares actual outcomes, and analyzes favourable or adverse variances.",
            conceptsBn = listOf(
                "নগদ বাজেট, বিক্রয় বাজেট ও নমনীয় (Flexible) বাজেট।",
                "প্রকৃত ব্যয় < বাজেট হলে অনুকূল (Favourable) বিচ্যুতি।"
            ),
            conceptsEn = listOf(
                "Cash budget, sales budget, and flexible budgets.",
                "Actual < Budgeted Cost = Favourable variance."
            ),
            exampleBn = "বাজেটকৃত খরচ ৳ ৫০,০০০, প্রকৃত খরচ ৳ ৪৭,০০০ → ৳ ৩,০০০ অনুকূল (F) বিচ্যুতি।",
            exampleEn = "Budget ৳ 50k vs Actual ৳ 47k → ৳ 3k Favourable variance.",
            keywords = "budget variance control"
        ),
        lesson(
            id = "l5_management_acc",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "ব্যবস্থাপনা হিসাববিজ্ঞান",
            titleEn = "Management Accounting",
            summaryBn = "অভ্যন্তরীণ সিদ্ধান্ত গ্রহণের (Make vs. Buy, পণ্য মিশ্রণ, বিশেষ অর্ডার) জন্য আর্থিক ও অ-আর্থিক তথ্য বিশ্লেষণ।",
            summaryEn = "Internal decision-support accounting focusing on future projections, relevant costs, and segment performance.",
            conceptsBn = listOf(
                "প্রাসঙ্গিক ব্যয় (Relevant Cost) বিবেচনা করা হয়, নিমজ্জিত ব্যয় (Sunk Cost) নয়।",
                "কোনো আইনগত বাধ্যবাধকতা নেই — ব্যবহারকারী অভ্যন্তরীণ ব্যবস্থাপনা।"
            ),
            conceptsEn = listOf(
                "Focuses on relevant future costs, ignoring sunk costs.",
                "Designed solely for internal planning and control."
            ),
            exampleBn = "অব্যবহৃত ক্ষমতায় বিশেষ অর্ডারের মূল্য পরিবর্তনশীল ব্যয়ের বেশি হলে তা মুনাফা বাড়াবে।",
            exampleEn = "With spare capacity, accepting a special order above variable cost increases contribution.",
            keywords = "management accounting relevant sunk cost"
        ),
        lesson(
            id = "l5_fin_mgmt",
            level = CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "আর্থিক ব্যবস্থাপনার মূলনীতি",
            titleEn = "Financial Management Fundamentals",
            summaryBn = "অর্থের সময়মূল্য (TVM), মূলধন বাজেটিং (NPV/Payback) ও মূলধন কাঠামোর প্রাথমিক ধারণা।",
            summaryEn = "Introduces Time Value of Money, NPV, Payback Period, and balancing risk vs. return.",
            conceptsBn = listOf(
                "আজকের ৳ ১,০০০ ভবিষ্যতের ৳ ১,০০০-এর চেয়ে বেশি মূল্যবান।",
                "NPV > ০ হলে প্রকল্পটি গ্রহণযোগ্য বিবেচিত হয়।"
            ),
            conceptsEn = listOf(
                "Time Value of Money: FV = PV × (1 + r)ⁿ.",
                "Positive NPV indicates value creation above the cost of capital."
            ),
            exampleBn = "১০% সুদে আজকের ৳ ১০,০০০ ২ বছর পর = ৳ ১০,০০০ × (১.১০)² = ৳ ১২,১০০।",
            exampleEn = "৳ 10,000 today at 10% p.a. grows in 2 years to ৳ 12,100.",
            keywords = "financial management TVM NPV payback"
        ),

        // ==================== LEVEL 6 — SPECIALIZED ACCOUNTING (11 topics) ====================
        lesson(
            id = "l6_inventory_acc",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "মজুদ হিসাববিজ্ঞান",
            titleEn = "Inventory Accounting",
            summaryBn = "কালান্তিক (Periodic) ও অবিরত (Perpetual) মজুদ পদ্ধতি এবং মজুদ পণ্যের সঠিক মূল্যায়ন।",
            summaryEn = "Compares Periodic and Perpetual inventory systems and tracks COGS accurately.",
            conceptsBn = listOf(
                "অবিরত পদ্ধতিতে প্রতিটি বিক্রয়েই COGS হালনাগাদ হয় (সফটওয়্যারের আদর্শ পদ্ধতি)।",
                "কালান্তিক পদ্ধতিতে বছর শেষে গণনা করে COGS বের করা হয়।"
            ),
            conceptsEn = listOf(
                "Perpetual updates stock and COGS on every purchase/sale (ideal for software).",
                "Periodic calculates COGS via physical count at period end."
            ),
            exampleBn = "বিক্রয়ের সময় অবিরত পদ্ধতিতে: COGS ডে. এবং মজুদ ক্রে. দাখিলাও দিতে হয়।",
            exampleEn = "Under Perpetual inventory, each sale records both Revenue and COGS/Inventory reduction.",
            keywords = "inventory periodic perpetual"
        ),
        lesson(
            id = "l6_purchase_sales",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "ক্রয় ও বিক্রয় হিসাব",
            titleEn = "Purchase and Sales Accounting",
            summaryBn = "বাণিজ্যিক বাট্টা (Trade Discount), নগদ বাট্টা (Cash Discount), পরিবহন ও ফেরতসহ প্রকৃত হিসাব।",
            summaryEn = "Handles trade discounts (deducted immediately), cash discounts (recorded separately), freight, and returns.",
            conceptsBn = listOf(
                "কারবারি বাট্টা কখনো খাতায় আলাদাভাবে লেখা হয় না; নিট মূল্যে হিসাব হয়।",
                "নগদ বাট্টা দ্রুত পরিশোধের প্রণোদনা হিসেবে আলাদা হিসাবে বসে।"
            ),
            conceptsEn = listOf(
                "Trade discounts reduce invoice price directly (not recorded separately).",
                "Cash discounts are recorded as Discount Allowed or Received."
            ),
            exampleBn = "৳ ২০,০০০ তালিকার পণ্যে ১০% কারবারি বাট্টা দিলে চালান মূল্য = ৳ ১৮,০০০।",
            exampleEn = "৳ 20,000 list price less 10% trade discount = ৳ 18,000 invoice recorded.",
            keywords = "purchase sales trade discount cash discount"
        ),
        lesson(
            id = "l6_fifo_wa",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "মজুদ মূল্যায়ন: FIFO ও ভারযুক্ত গড়",
            titleEn = "Inventory Valuation: FIFO and Weighted Average",
            summaryBn = "দামের ওঠানামায় COGS ও সমাপনী মজুদ বের করার দুটি প্রধান পদ্ধতি (LIFO IFRS-এ অনুমোদিত নয়)।",
            summaryEn = "Two primary IFRS-compliant cost formulas (note: LIFO is prohibited under IAS 2).",
            conceptsBn = listOf(
                "FIFO: প্রথমে কেনা পণ্য প্রথমে বিক্রি হয়; সমাপনী মজুদ নতুন দামে থাকে।",
                "ভারযুক্ত গড়: প্রতিটি ক্রয়ের পর নতুন গড় একক মূল্য নির্ণয় হয়।"
            ),
            conceptsEn = listOf(
                "FIFO issues oldest cost layers first; ending stock reflects recent prices.",
                "Weighted Average recalculates average unit cost after each purchase."
            ),
            exampleBn = "১০০ পিস @ ৳ ৫০ ও ৫০ পিস @ ৳ ৬০ কিনে ১২০ পিস বিক্রি:\n• FIFO COGS = (১০০×৫০) + (২০×৬০) = ৳ ৬,২০০; সমাপনী = ৳ ১,৮০০।\n• গড় দর = ৳ ৮,০০০ ÷ ১৫০ = ৳ ৫৩.৩৩; COGS ≈ ৳ ৬,৪০০।",
            exampleEn = "Buy 100 @ ৳ 50, then 50 @ ৳ 60; sell 120:\n• FIFO COGS = (100×50)+(20×60) = ৳ 6,200; Ending = ৳ 1,800.\n• Avg cost = ৳ 8,000/150 = ৳ 53.33; COGS ≈ ৳ 6,400.",
            keywords = "FIFO weighted average IAS 2 valuation"
        ),
        lesson(
            id = "l6_manufacturing",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "উৎপাদন হিসাব (Manufacturing Accounts)",
            titleEn = "Manufacturing Accounts",
            summaryBn = "কাঁচামাল, চলতি কাজ (WIP) এবং তৈরি পণ্যের মোট উৎপাদন ব্যয় নির্ণয় বিবরণী।",
            summaryEn = "Determines Cost of Goods Manufactured (COGM) from raw materials, direct labour, factory OH, and WIP adjustments.",
            conceptsBn = listOf(
                "ব্যবহৃত কাঁচামাল = প্রারম্ভিক + ক্রয় − সমাপনী কাঁচামাল।",
                "COGM = মুখ্য ব্যয় + কারখানা উপরিব্যয় + প্রারম্ভিক WIP − সমাপনী WIP।"
            ),
            conceptsEn = listOf(
                "Direct Materials Used = Opening RM + Purchases − Closing RM.",
                "COGM = Prime Cost + Factory OH + Opening WIP − Closing WIP."
            ),
            exampleBn = "ব্যবহৃত কাঁচামাল ৳ ১,০০,০০০ + শ্রম ৳ ৫০,০০০ + উপরিব্যয় ৳ ৩০,০০০ + প্রারম্ভিক WIP ৳ ২০,০০০ − সমাপনী WIP ৳ ১৫,০০০ = ৳ ১,৮৫,০০০।",
            exampleEn = "RM ৳ 100k + Labour ৳ 50k + OH ৳ 30k + Open WIP ৳ 20k − Close WIP ৳ 15k = COGM ৳ 185k.",
            keywords = "manufacturing WIP COGM factory"
        ),
        lesson(
            id = "l6_payroll",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "বেতন ও মজুরি হিসাব (Payroll)",
            titleEn = "Payroll Accounting",
            summaryBn = "মোট বেতন (Gross), কর্তন (উৎস কর, প্রভিডেন্ট ফান্ড, ঋণ সমন্বয়) এবং নিট পরিশোধযোগ্য বেতন নির্ণয়।",
            summaryEn = "Calculates Gross Pay, statutory/voluntary deductions, and Net Pay payable to employees.",
            conceptsBn = listOf(
                "নিট বেতন = মূল বেতন + ভাতা − কর্তনসমূহ।",
                "কর্তনকৃত অর্থ প্রতিষ্ঠানের জন্য স্বল্পমেয়াদি দায়।"
            ),
            conceptsEn = listOf(
                "Net Pay = Gross Salary − Deductions (TDS, Provident Fund, Advances).",
                "Withheld amounts are liabilities until remitted."
            ),
            exampleBn = "মোট বেতন ৳ ৪০,০০০; PF কর্তন ৳ ২,০০০ ও কর ৳ ১,০০০ → নিট বেতন প্রদেয় ৳ ৩৭,০০০।",
            exampleEn = "Gross ৳ 40,000 − PF ৳ 2,000 − Tax ৳ 1,000 = Net Pay ৳ 37,000.",
            keywords = "payroll salary gross net deductions"
        ),
        lesson(
            id = "l6_tax",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "কর হিসাববিজ্ঞানের মূলনীতি",
            titleEn = "Tax Accounting Fundamentals",
            summaryBn = "করযোগ্য আয়, উৎস কর (TDS) এবং হিসাব মুনাফা বনাম করযোগ্য মুনাফার পার্থক্য।",
            summaryEn = "Introductory concepts of taxable income, tax deducted at source (TDS), and book vs. tax profit.",
            conceptsBn = listOf(
                "কর ব্যয় সাধারণত কর-পূর্ব মুনাফার ওপর প্রযোজ্য হারে নির্ণীত হয়।",
                "স্থগিত কর (Deferred Tax) সময়গত পার্থক্য থেকে তৈরি হয়।"
            ),
            conceptsEn = listOf(
                "Accounting profit and taxable income often differ due to allowable deductions.",
                "Withholding tax (TDS) is remitted to the government on behalf of payees."
            ),
            noteBn = "বাংলাদেশ শিক্ষামূলক সতর্কতা: কর হার, করমুক্ত সীমা ও আইন প্রতি অর্থবছরে (Finance Act) পরিবর্তিত হয়। বাস্তব রিটার্ন দাখিলে সর্বদা হালনাগাদ NBR বিধি ও পেশাদার কর পরামর্শদাতার সহায়তা নিন।",
            noteEn = "Bangladesh disclaimer: Tax rates, thresholds, and rules change annually with the Finance Act. This lesson uses illustrative examples only — verify current NBR regulations before real filings.",
            exampleBn = "উদাহরণস্বরূপ, করযোগ্য মুনাফা ৳ ২,০০,০০০ হলে একটি কাল্পনিক ২০% হারে কর দায় হবে ৳ ৪০,০০০।",
            exampleEn = "Illustrative example only: taxable income of ৳ 200,000 at a hypothetical 20% rate gives ৳ 40,000 tax.",
            keywords = "tax accounting TDS NBR income tax"
        ),
        lesson(
            id = "l6_vat",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "ভ্যাট (VAT) হিসাবের মূলনীতি",
            titleEn = "VAT Accounting Fundamentals",
            summaryBn = "উপকরণ ভ্যাট (Input VAT), উৎপাদ ভ্যাট (Output VAT) ও নিট প্রদেয় ভ্যাট নির্ণয়ের প্রাথমিক ধারণা।",
            summaryEn = "Educational mechanics of Output VAT collected on sales, Input VAT paid on purchases, and Net VAT payable.",
            conceptsBn = listOf(
                "নিট প্রদেয় ভ্যাট = উৎপাদ ভ্যাট − রেয়াতযোগ্য উপকরণ ভ্যাট।",
                "ভ্যাট কোনো আয় বা ব্যয় নয়; এটি সরকারের জন্য সংগৃহীত একটি দায়।"
            ),
            conceptsEn = listOf(
                "Net VAT Payable = Output VAT − Creditable Input VAT.",
                "VAT is typically a pass-through Liability/Receivable, not Revenue or Expense."
            ),
            noteBn = "বাংলাদেশ শিক্ষামূলক সতর্কতা: এখানে ব্যবহৃত ভ্যাট হার কেবল শ্রেণিকক্ষের উদাহরণ। প্রকৃত ভ্যাট চালান (মূসক ৬.৩) ও রিটার্নের জন্য সর্বদা হালনাগাদ NBR ভ্যাট আইন যাচাই করুন।",
            noteEn = "Bangladesh disclaimer: Rates shown here are purely educational illustrations. Always confirm current NBR VAT & SD Act rules and Mushak requirements for business filings.",
            exampleBn = "উদাহরণ: ৳ ৫০,০০০ ক্রয়ে ১৫% ভ্যাট ৳ ৭,৫০০; ৳ ৮০,০০০ বিক্রয়ে ১৫% ভ্যাট ৳ ১২,০০০ → নিট প্রদেয় ভ্যাট = ৳ ৪,৫০০।",
            exampleEn = "Illustrative: Input VAT on ৳ 50,000 @ 15% = ৳ 7,500; Output VAT on ৳ 80,000 @ 15% = ৳ 12,000 → Net payable = ৳ 4,500.",
            keywords = "VAT mushak input output NBR"
        ),
        lesson(
            id = "l6_auditing",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "নিরীক্ষা (Auditing) মূলনীতি",
            titleEn = "Auditing Fundamentals",
            summaryBn = "নিরপেক্ষভাবে আর্থিক বিবরণীর সত্যতা ও ন্যায্যতা যাচাই করার প্রক্রিয়া।",
            summaryEn = "Independent examination of financial records to express an opinion on whether they give a true and fair view.",
            conceptsBn = listOf(
                "অভ্যন্তরীণ নিরীক্ষা (Internal) বনাম বহিঃনিরীক্ষা (External)।",
                "ভাউচিং, প্রমাণক যাচাই ও নিরীক্ষা প্রতিবেদন (Unmodified/Qualified)।"
            ),
            conceptsEn = listOf(
                "Internal vs. External statutory audit.",
                "Vouching, verification, audit trail, and audit opinions."
            ),
            exampleBn = "বিক্রয় চালান, ব্যাংক স্টেটমেন্ট ও ডেলিভারি নোট মিলিয়ে দেখা নিরীক্ষার সাধারণ প্রমাণ।",
            exampleEn = "Matching invoices, bank statements, and delivery notes establishes reliable audit evidence.",
            keywords = "auditing vouching internal external"
        ),
        lesson(
            id = "l6_internal_control",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "অভ্যন্তরীণ নিয়ন্ত্রণ (Internal Control)",
            titleEn = "Internal Control",
            summaryBn = "ভুল ও জালিয়াতি প্রতিরোধে দায়িত্ব বণ্টন, অনুমোদন ও নিয়মিত পুনর্মিলন ব্যবস্থা।",
            summaryEn = "Policies and procedures safeguarding assets, ensuring accurate reporting, and preventing fraud.",
            conceptsBn = listOf(
                "দায়িত্ব পৃথকীকরণ (Segregation of Duties): অনুমোদন, সংরক্ষণ ও হিসাবরক্ষণ আলাদা ব্যক্তি।",
                "নিয়মিত নগদ গণনা, ব্যাংক সমন্বয় ও অ্যাক্সেস নিয়ন্ত্রণ।"
            ),
            conceptsEn = listOf(
                "Segregation of duties: separate authorization, custody, and recording.",
                "Regular reconciliations, approvals, and user access limits."
            ),
            exampleBn = "যে কর্মী নগদ টাকা সংগ্রহ করেন, তিনি নিজে যেন খতিয়ানের জের মুছতে বা পরিবর্তন করতে না পারেন।",
            exampleEn = "The cashier collecting cash should not have sole access to adjust receivable ledgers.",
            keywords = "internal control segregation fraud"
        ),
        lesson(
            id = "l6_computerized",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "কম্পিউটারাইজড হিসাববিজ্ঞান",
            titleEn = "Computerized Accounting",
            summaryBn = "ভাউচার এন্ট্রি থেকে স্বয়ংক্রিয় খতিয়ান, রেওয়ামিল, ইনভেন্টরি ও আর্থিক বিবরণী তৈরি — আধুনিক সফটওয়্যারের কাজের ধারা।",
            summaryEn = "Automates posting from voucher entry straight to ledgers, trial balances, inventory valuation, and financial reports.",
            conceptsBn = listOf(
                "একবার ভাউচার এন্ট্রি করলেই স্বয়ংক্রিয়ভাবে খতিয়ান ও প্রতিবেদন হালনাগাদ হয়।",
                "দ্রুততা, কম ভুল, ব্যাকআপ এবং রিয়েল-টাইম বিশ্লেষণ।"
            ),
            conceptsEn = listOf(
                "Enter a balanced voucher once; ledgers and statements update instantaneously.",
                "Delivers speed, audit trails, cloud backups, and real-time analytics."
            ),
            exampleBn = "আমাদের ‘হিসাব বন্ধু প্র্যাকটিস ওয়ার্কশপ’-এ একটি জাবেদা দিলেই খতিয়ান ও রেওয়ামিল স্বয়ংক্রিয়ভাবে আপডেট হয়!",
            exampleEn = "In our Practical Workshop, entering one balanced journal voucher instantly updates Ledgers and Trial Balance!",
            keywords = "computerized tallyprime software voucher automation"
        ),
        lesson(
            id = "l6_ais",
            level = CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING,
            tier = DifficultyTier.ADVANCED,
            titleBn = "হিসাব তথ্য ব্যবস্থা (AIS)",
            titleEn = "Accounting Information Systems",
            summaryBn = "মানুষ, প্রক্রিয়া, ডেটা, সফটওয়্যার ও নিরাপত্তার সমন্বয়ে গঠিত সম্পূর্ণ আর্থিক তথ্য কাঠামো।",
            summaryEn = "Integrates people, procedures, databases, software, and internal controls to turn transactions into decision insights.",
            conceptsBn = listOf(
                "ইনপুট (লেনদেন) → প্রসেসিং (শ্রেণিবিন্যাস/গণনা) → স্টোরেজ (ডেটাবেস) → আউটপুট (প্রতিবেদন)।",
                "তথ্যের নিরাপত্তা, এনক্রিপশন ও অ্যাক্সেস কন্ট্রোল।"
            ),
            conceptsEn = listOf(
                "Input → Processing → Secure Storage → Decision Output.",
                "Requires role-based privacy, validation rules, and backups."
            ),
            exampleBn = "এই অ্যাপের Room (অফলাইন ডেটাবেস) + Firebase Security Rules + Read-Only AI বিশ্লেষণ একটি আধুনিক AIS-এর উদাহরণ।",
            exampleEn = "Local Room storage + isolated cloud rules + validated read-only analytics illustrate modern AIS design.",
            keywords = "AIS information system database security"
        )
    )
}
