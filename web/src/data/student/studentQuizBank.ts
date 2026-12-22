import type {
  CurriculumLevel,
  DifficultyTier,
  QuizQuestion,
  QuizQuestionType,
} from '../../types/student';

/**
 * Verified bilingual accounting question bank spanning all 6 curriculum levels,
 * 6 question formats, and 3 difficulty tiers. Every numerical answer is double-checked.
 * Mirrors Android `StudentQuizBank.kt` verbatim.
 */
export const ALL_QUIZ_QUESTIONS: readonly QuizQuestion[] = [
  // ==================== LEVEL 1 — FUNDAMENTALS (6) ====================
  {
    id: 'q_l1_1',
    level: 'LEVEL_1_FUNDAMENTALS',
    topicId: 'l1_equation',
    topicLabel: { bn: 'হিসাব সমীকরণ', en: 'Accounting Equation' },
    type: 'NUMERICAL',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'মোট সম্পদ ৳ ৫,০০,০০০ এবং মোট দায় ৳ ১,৮০,০০০ হলে মালিকানা স্বত্ব কত টাকা?',
      en: "If Total Assets are ৳ 500,000 and Total Liabilities are ৳ 180,000, what is Owner's Equity (৳)?",
    },
    expectedNumericalTaka: 320_000,
    hint: { bn: 'E = A − L সূত্র ব্যবহার করুন।', en: 'Use E = A − L.' },
    explanation: {
      bn: 'মালিকানা স্বত্ব = ৳ ৫,০০,০০০ − ৳ ১,৮০,০০০ = ৳ ৩,২০,০০০।',
      en: "Owner's Equity = ৳ 500,000 − ৳ 180,000 = ৳ 320,000.",
    },
  },
  {
    id: 'q_l1_2',
    level: 'LEVEL_1_FUNDAMENTALS',
    topicId: 'l1_principles',
    topicLabel: { bn: 'হিসাব নীতিমালা', en: 'Principles' },
    type: 'MCQ',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'মালিক ব্যক্তিগত খরচে ব্যবসা থেকে নগদ নিলে তা কোন ধারণার অধীনে ‘উত্তোলন’ হিসেবে লেখা হয়?',
      en: "Under which concept are an owner's personal cash withdrawals recorded as Drawings instead of expense?",
    },
    options: [
      { bn: 'ব্যবসায়িক সত্তা ধারণা', en: 'Business Entity Concept' },
      { bn: 'ঐতিহাসিক ক্রয়মূল্য নীতি', en: 'Historical Cost Concept' },
      { bn: 'চলমান প্রতিষ্ঠান ধারণা', en: 'Going Concern Concept' },
      { bn: 'পূর্ণ প্রকাশ নীতি', en: 'Full Disclosure Principle' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'মালিক ও ব্যবসাকে দুটি আলাদা সত্তা ধরা হয়।',
      en: 'Owner and business are kept separate.',
    },
    explanation: {
      bn: 'ব্যবসায়িক সত্তা ধারণা অনুযায়ী মালিক ও ব্যবসা পৃথক, তাই ব্যক্তিগত ব্যয় ব্যবসায়িক খরচ নয়।',
      en: 'Under the Business Entity concept, personal affairs of the owner are separate from the business.',
    },
  },
  {
    id: 'q_l1_3',
    level: 'LEVEL_1_FUNDAMENTALS',
    topicId: 'l1_dr_cr',
    topicLabel: { bn: 'ডেবিট ও ক্রেডিট', en: 'Debit & Credit' },
    type: 'TRUE_FALSE',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'সত্য না মিথ্যা: ‘ব্যয়’ এবং ‘সম্পদ’ বৃদ্ধি পেলে সর্বদা ডেবিট হয়।',
      en: 'True or False: Increases in both Assets and Expenses are recorded as Debits.',
    },
    options: [
      { bn: 'সত্য (True)', en: 'True' },
      { bn: 'মিথ্যা (False)', en: 'False' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'হিসাব সমীকরণের বাম পাশের উপাদানগুলো মনে করুন।',
      en: 'Think of A + Expenses + Drawings on the Debit side.',
    },
    explanation: {
      bn: 'সত্য! আধুনিক নিয়ম অনুযায়ী সম্পদ, ব্যয় ও উত্তোলন বাড়লে ডেবিট হয় এবং কমলে ক্রেডিট হয়।',
      en: 'True! Assets, Expenses, and Drawings all carry normal Debit balances and increase on the Debit side.',
    },
  },
  {
    id: 'q_l1_4',
    level: 'LEVEL_1_FUNDAMENTALS',
    topicId: 'l1_capital_drawings',
    topicLabel: { bn: 'মূলধন ও উত্তোলন', en: 'Capital & Drawings' },
    type: 'JOURNAL_ENTRY',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'মালিক নগদ ৳ ১,৫০,০০০ নিয়ে ব্যবসা শুরু করলে সঠিক জাবেদা কী?',
      en: 'What is the correct journal entry when an owner invests ৳ 150,000 cash into a new business?',
    },
    options: [
      { bn: 'নগদান ডে. ৳ ১,৫০,০০০ / মূলধন ক্রে. ৳ ১,৫০,০০০', en: 'Dr Cash ৳ 150,000 / Cr Capital ৳ 150,000' },
      { bn: 'মূলধন ডে. ৳ ১,৫০,০০০ / নগদান ক্রে. ৳ ১,৫০,০০০', en: 'Dr Capital ৳ 150,000 / Cr Cash ৳ 150,000' },
      { bn: 'নগদান ডে. ৳ ১,৫০,০০০ / বিক্রয় ক্রে. ৳ ১,৫০,০০০', en: 'Dr Cash ৳ 150,000 / Cr Sales ৳ 150,000' },
      { bn: 'উত্তোলন ডে. ৳ ১,৫০,০০০ / নগদান ক্রে. ৳ ১,৫০,০০০', en: 'Dr Drawings ৳ 150,000 / Cr Cash ৳ 150,000' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'নগদ (সম্পদ) বাড়ছে এবং মূলধন (মালিকানা স্বত্ব) বাড়ছে।',
      en: 'Cash (Asset) increases and Capital (Equity) increases.',
    },
    explanation: {
      bn: 'সম্পদ বৃদ্ধি = ডেবিট (নগদান) এবং মালিকানা স্বত্ব বৃদ্ধি = ক্রেডিট (মূলধন)।',
      en: "Asset increases on Debit (Cash) and Owner's Equity increases on Credit (Capital).",
    },
  },
  {
    id: 'q_l1_5',
    level: 'LEVEL_1_FUNDAMENTALS',
    topicId: 'l1_rev_exp',
    topicLabel: { bn: 'মূলধন ও মুনাফা ব্যয়', en: 'Capital vs Revenue' },
    type: 'MCQ',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'নিচের কোনটি একটি মূলধনজাতীয় ব্যয় (Capital Expenditure)?',
      en: 'Which of the following is a Capital Expenditure?',
    },
    options: [
      { bn: 'অফিস ভবনের মাসিক ভাড়া', en: 'Monthly office rent' },
      { bn: 'নতুন ডেলিভারি ভ্যান ক্রয়', en: 'Purchase of a new delivery van' },
      { bn: 'কর্মচারীদের মাসিক বেতন', en: 'Monthly staff salaries' },
      { bn: 'দোকানের বিদ্যুৎ বিল', en: 'Electricity bill' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'যে ব্যয় ১ বছরের বেশি সময় সুবিধা দেয়।',
      en: 'Provides economic benefits beyond one accounting year.',
    },
    explanation: {
      bn: 'ডেলিভারি ভ্যান দীর্ঘমেয়াদি স্থায়ী সম্পদ, তাই এটি মূলধনজাতীয় ব্যয়; বাকিগুলো চলতি মুনাফাজাতীয় ব্যয়।',
      en: 'A delivery van is a long-term asset (Capital Expenditure); rent, salary, and electricity are operating expenses.',
    },
  },
  {
    id: 'q_l1_6',
    level: 'LEVEL_1_FUNDAMENTALS',
    topicId: 'l1_cycle',
    topicLabel: { bn: 'হিসাবচক্র', en: 'Accounting Cycle' },
    type: 'MCQ',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'জাবেদা (Journal) প্রস্তুত করার ঠিক পরের ধাপ কী?',
      en: 'In the accounting cycle, which step immediately follows journalizing transactions?',
    },
    options: [
      { bn: 'আর্থিক বিবরণী তৈরি', en: 'Financial Statements' },
      { bn: 'খতিয়ানে স্থানান্তর (Ledger Posting)', en: 'Posting to the Ledger' },
      { bn: 'সমাপনী দাখিলা', en: 'Closing Entries' },
      { bn: 'রেওয়ামিল', en: 'Trial Balance' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'লেনদেন প্রথমে প্রাথমিক বইয়ে, তারপর শ্রেণিবিন্যাসের বইয়ে যায়।',
      en: 'Transactions move from the book of original entry to individual accounts.',
    },
    explanation: {
      bn: 'সঠিক ক্রম: জাবেদা → খতিয়ান → রেওয়ামিল → সমন্বয় → আর্থিক বিবরণী → সমাপনী।',
      en: 'Order: Journal → Ledger Posting → Trial Balance → Adjustments → Statements → Closing.',
    },
  },

  // ==================== LEVEL 2 — FINANCIAL ACCOUNTING (6) ====================
  {
    id: 'q_l2_1',
    level: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    topicId: 'l2_cash_book',
    topicLabel: { bn: 'নগদান বই', en: 'Cash Book' },
    type: 'JOURNAL_ENTRY',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'ব্যবসায়ের নগদ ৳ ২৫,০০০ ব্যাংকে জমা দেওয়া হলে কোনটি সঠিক কন্ট্রা এন্ট্রি?',
      en: 'What is the correct contra entry when ৳ 25,000 office cash is deposited into the bank?',
    },
    options: [
      { bn: 'ব্যাংক ডে. ৳ ২৫,০০০ / নগদান ক্রে. ৳ ২৫,০০০', en: 'Dr Bank ৳ 25,000 / Cr Cash ৳ 25,000' },
      { bn: 'নগদান ডে. ৳ ২৫,০০০ / ব্যাংক ক্রে. ৳ ২৫,০০০', en: 'Dr Cash ৳ 25,000 / Cr Bank ৳ 25,000' },
      { bn: 'ব্যাংক ডে. ৳ ২৫,০০০ / মূলধন ক্রে. ৳ ২৫,০০০', en: 'Dr Bank ৳ 25,000 / Cr Capital ৳ 25,000' },
      { bn: 'ব্যাংক খরচ ডে. ৳ ২৫,০০০ / নগদান ক্রে. ৳ ২৫,০০০', en: 'Dr Bank Expense ৳ 25,000 / Cr Cash ৳ 25,000' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'ব্যাংক ব্যালেন্স বাড়ছে এবং হাতের নগদ কমছে।',
      en: 'Bank asset increases; Cash asset decreases.',
    },
    explanation: {
      bn: 'ব্যাংকে জমা দিলে ব্যাংক (সম্পদ) বৃদ্ধি → ডেবিট, এবং নগদ (সম্পদ) হ্রাস → ক্রেডিট।',
      en: 'Cash moves into Bank: Bank is debited and Cash is credited.',
    },
  },
  {
    id: 'q_l2_2',
    level: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    topicId: 'l2_trial_balance',
    topicLabel: { bn: 'রেওয়ামিল', en: 'Trial Balance' },
    type: 'LEDGER_TRIAL_BALANCE',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'রেওয়ামিলে ‘ব্যাংক ঋণ’ এবং ‘অনুপার্জিত আয়’ কোন কলামে বসে?',
      en: "In which Trial Balance column do 'Bank Loan' and 'Unearned Revenue' appear?",
    },
    options: [
      { bn: 'উভয়ই ডেবিট কলামে', en: 'Both Debit' },
      { bn: 'উভয়ই ক্রেডিট কলামে', en: 'Both Credit' },
      { bn: 'ঋণ ডেবিট, অনুপার্জিত আয় ক্রেডিট', en: 'Loan Debit, Unearned Credit' },
      { bn: 'ঋণ ক্রেডিট, অনুপার্জিত আয় ডেবিট', en: 'Loan Credit, Unearned Debit' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'দুটিই ব্যবসায়ের দায় (Liabilities)।',
      en: 'Both accounts represent Liabilities.',
    },
    explanation: {
      bn: 'সকল দায় ক্রেডিট উদ্বৃত্ত দেখায়, তাই উভয়ই রেওয়ামিলের ক্রেডিট কলামে বসে।',
      en: 'All liabilities carry normal Credit balances and sit in the Credit column.',
    },
  },
  {
    id: 'q_l2_3',
    level: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    topicId: 'l2_accrual_prepaid',
    topicLabel: { bn: 'বকেয়া ও অগ্রিম', en: 'Accruals & Prepaids' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'বার্ষিক বিমা ৳ ২৪,০০০ প্রদান করা হলো। বছর শেষে ৫ মাসের বিমা অগ্রিম থাকলে চলতি বছরের বিমা খরচ কত টাকা?',
      en: 'Annual insurance of ৳ 24,000 was paid. If 5 months remain prepaid at year-end, what is the Insurance Expense (৳)?',
    },
    expectedNumericalTaka: 14_000,
    hint: {
      bn: 'মাসিক বিমা = ৳ ২৪,০০০ ÷ ১২ = ৳ ২,০০০। ব্যবহৃত ৭ মাস।',
      en: 'Monthly cost = ৳ 2,000. Used = 7 months.',
    },
    explanation: {
      bn: 'মাসিক বিমা ৳ ২,০০০ × ৭ মাস = ৳ ১৪,০০০ খরচ (এবং ৳ ১০,০০০ অগ্রিম সম্পদ)।',
      en: '৳ 2,000 × 7 used months = ৳ 14,000 expense (remaining ৳ 10,000 is Prepaid Asset).',
    },
  },
  {
    id: 'q_l2_4',
    level: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    topicId: 'l2_errors',
    topicLabel: { bn: 'ভুল সংশোধন', en: 'Rectification' },
    type: 'TRUE_FALSE',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'সত্য না মিথ্যা: কোনো লেনদেন সম্পূর্ণ বাদ পড়লে (Error of Omission) রেওয়ামিল অমিল হয়ে যায়।',
      en: 'True or False: A complete Error of Omission causes the Trial Balance to disagree.',
    },
    options: [
      { bn: 'সত্য (True)', en: 'True' },
      { bn: 'মিথ্যা (False)', en: 'False' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'ডেবিট ও ক্রেডিট কোনো দিকেই লেখা হয়নি।',
      en: 'Neither the debit nor the credit was recorded.',
    },
    explanation: {
      bn: 'মিথ্যা! সম্পূর্ণ বাদ পড়লে ডেবিট ও ক্রেডিট উভয়ই বাদ যায়, তাই রেওয়ামিল মিলে থাকলেও হিসাব অসম্পূর্ণ থাকে।',
      en: 'False! Both sides are omitted equally, so the Trial Balance still balances.',
    },
  },
  {
    id: 'q_l2_5',
    level: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    topicId: 'l2_brs',
    topicLabel: { bn: 'ব্যাংক সমন্বয় বিবরণী', en: 'BRS' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'নগদান বইয়ের ব্যাংক জের ৳ ৪৫,০০০। ব্যাংক চার্জ ৳ ৫০০ এবং ব্যাংক সুদ ৳ ১,৫০০ হলে সমন্বিত জের কত টাকা?',
      en: 'Cash Book bank balance is ৳ 45,000. Bank charge is ৳ 500 and bank interest earned is ৳ 1,500. Adjusted balance (৳)?',
    },
    expectedNumericalTaka: 46_000,
    hint: {
      bn: 'সুদ যোগ করুন, চার্জ বাদ দিন।',
      en: 'Add interest earned; subtract bank charge.',
    },
    explanation: {
      bn: '৳ ৪৫,০০০ − ৳ ৫০০ + ৳ ১,৫০০ = ৳ ৪৬,০০০।',
      en: '৳ 45,000 − ৳ 500 + ৳ 1,500 = ৳ 46,000.',
    },
  },
  {
    id: 'q_l2_6',
    level: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    topicId: 'l2_bad_debts',
    topicLabel: { bn: 'কুঋণ সঞ্চিতি', en: 'Bad Debts' },
    type: 'LEDGER_TRIAL_BALANCE',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'প্রাপ্য হিসাব ৳ ৮০,০০০ এবং কুঋণ সঞ্চিতি ৫% রাখা হলে ব্যালেন্স শিটে নিট প্রাপ্য হিসাব কত দেখানো হবে?',
      en: 'Receivables are ৳ 80,000 with a 5% provision for doubtful debts. What is Net Receivables on the Balance Sheet?',
    },
    options: [
      { bn: '৳ ৮০,০০০', en: '৳ 80,000' },
      { bn: '৳ ৭৬,০০০', en: '৳ 76,000' },
      { bn: '৳ ৭৫,০০০', en: '৳ 75,000' },
      { bn: '৳ ৪,০০০', en: '৳ 4,000' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'সঞ্চিতি = ৳ ৮০,০০০ × ৫% = ৳ ৪,০০০।',
      en: 'Provision = 5% of ৳ 80,000 = ৳ 4,000.',
    },
    explanation: {
      bn: 'নিট প্রাপ্য = ৳ ৮০,০০০ − ৳ ৪,০০০ = ৳ ৭৬,০০০।',
      en: 'Net Receivables = ৳ 80,000 − ৳ 4,000 = ৳ 76,000.',
    },
  },

  // ==================== LEVEL 3 — ASSETS, LIABILITIES & DEPRECIATION (6) ====================
  {
    id: 'q_l3_1',
    level: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    topicId: 'l3_slm',
    topicLabel: { bn: 'সরলরৈখিক অবচয়', en: 'SLM Depreciation' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'যন্ত্রপাতির মূল্য ৳ ১,১০,০০০, ভগ্নাবশেষ মূল্য ৳ ১০,০০০ এবং আয়ুষ্কাল ৫ বছর। SLM পদ্ধতিতে বার্ষিক অবচয় কত?',
      en: 'Machine cost ৳ 110,000, salvage value ৳ 10,000, useful life 5 years. Annual SLM depreciation (৳)?',
    },
    expectedNumericalTaka: 20_000,
    hint: {
      bn: '(ক্রয়মূল্য − ভগ্নাবশেষ মূল্য) ÷ আয়ুষ্কাল।',
      en: '(Cost − Salvage) ÷ Useful Life.',
    },
    explanation: {
      bn: '(৳ ১,১০,০০০ − ৳ ১০,০০০) ÷ ৫ = ৳ ২০,০০০/বছর।',
      en: '(৳ 110,000 − ৳ 10,000) ÷ 5 = ৳ 20,000 per year.',
    },
  },
  {
    id: 'q_l3_2',
    level: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    topicId: 'l3_wdv',
    topicLabel: { bn: 'WDV অবচয়', en: 'WDV Depreciation' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: '৳ ১,০০,০০০ মূল্যের যন্ত্রপাতির ওপর ২০% WDV হারে ২য় বছরের অবচয় কত টাকা?',
      en: "A machine costs ৳ 100,000. At 20% WDV depreciation, what is Year 2's depreciation (৳)?",
    },
    expectedNumericalTaka: 16_000,
    hint: {
      bn: '১ম বছর শেষে বইমূল্য ৳ ৮০,০০০; তার ২০% বের করুন।',
      en: 'Opening Book Value for Year 2 is ৳ 80,000.',
    },
    explanation: {
      bn: '১ম বছর অবচয় = ৳ ২০,০০০ (বইমূল্য ৳ ৮০,০০০)। ২য় বছর অবচয় = ৳ ৮০,০০০ × ২০% = ৳ ১৬,০০০।',
      en: 'Year 1 dep = ৳ 20,000 (BV = ৳ 80,000). Year 2 dep = ৳ 80,000 × 20% = ৳ 16,000.',
    },
  },
  {
    id: 'q_l3_3',
    level: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    topicId: 'l3_acquisition_disposal',
    topicLabel: { bn: 'সম্পদ বিক্রয়', en: 'Asset Disposal' },
    type: 'JOURNAL_ENTRY',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'মেশিন মূল্য ৳ ১,০০,০০০, পুঞ্জীভূত অবচয় ৳ ৬০,০০০; ৳ ৪৫,০০০-এ বিক্রয় করলে লাভ বা ক্ষতি কত?',
      en: 'Cost ৳ 100,000, Accumulated Depreciation ৳ 60,000, sold for ৳ 45,000 cash. Gain or Loss?',
    },
    options: [
      { bn: 'বিক্রয় লাভ ৳ ৫,০০০', en: 'Gain of ৳ 5,000' },
      { bn: 'বিক্রয় ক্ষতি ৳ ৫,০০০', en: 'Loss of ৳ 5,000' },
      { bn: 'বিক্রয় ক্ষতি ৳ ৫৫,০০০', en: 'Loss of ৳ 55,000' },
      { bn: 'কোনো লাভ-ক্ষতি নেই', en: 'Break-even (৳ 0)' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'বইমূল্য (NBV) = ৳ ১,০০,০০০ − ৳ ৬০,০০০ = ৳ ৪০,০০০।',
      en: 'NBV = Cost − Acc. Dep. = ৳ 40,000.',
    },
    explanation: {
      bn: 'বিক্রয়মূল্য ৳ ৪৫,০০০ − বইমূল্য ৳ ৪০,০০০ = ৳ ৫,০০০ লাভ (ক্রেডিট)।',
      en: 'Proceeds ৳ 45,000 − NBV ৳ 40,000 = ৳ 5,000 Gain on Disposal.',
    },
  },
  {
    id: 'q_l3_4',
    level: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    topicId: 'l3_loans',
    topicLabel: { bn: 'ঋণ ও সুদ', en: 'Loans' },
    type: 'TRUE_FALSE',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'সত্য না মিথ্যা: ব্যাংক থেকে ৳ ৫,০০,০০০ ঋণ নিলে তা ব্যবসায়ের আয় (Revenue) হিসেবে গণ্য হয়।',
      en: 'True or False: Receiving a ৳ 500,000 bank loan is recorded as business Revenue.',
    },
    options: [
      { bn: 'সত্য (True)', en: 'True' },
      { bn: 'মিথ্যা (False)', en: 'False' },
    ],
    correctOptionIndex: 1,
    hint: { bn: 'ঋণের টাকা ফেরত দিতে হয়।', en: 'Borrowed money must be repaid.' },
    explanation: {
      bn: 'মিথ্যা! ঋণ একটি দায় (Liability)। ব্যাংক/নগদ (সম্পদ) এবং ব্যাংক ঋণ (দায়) উভয়ই বাড়ে।',
      en: 'False! A loan creates a Liability alongside the Cash/Bank asset increase.',
    },
  },
  {
    id: 'q_l3_5',
    level: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    topicId: 'l3_interest',
    topicLabel: { bn: 'সুদের হিসাব', en: 'Interest' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: '৳ ২,০০,০০০ ঋণের ওপর ১২% বার্ষিক সরল সুদে ১ বছরের সুদ কত টাকা?',
      en: 'What is 1 year of simple interest on a ৳ 200,000 loan at 12% per annum (৳)?',
    },
    expectedNumericalTaka: 24_000,
    hint: { bn: 'I = P × R × T সূত্র প্রয়োগ করুন।', en: 'I = P × R × T.' },
    explanation: {
      bn: '৳ ২,০০,০০০ × ১২% × ১ = ৳ ২৪,০০০।',
      en: '৳ 200,000 × 0.12 × 1 = ৳ 24,000.',
    },
  },
  {
    id: 'q_l3_6',
    level: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    topicId: 'l3_equity_calc',
    topicLabel: { bn: 'মালিকানা স্বত্ব', en: 'Equity Calculation' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'প্রারম্ভিক মূলধন ৳ ২,০০,০০০ + অতিরিক্ত মূলধন ৳ ৪০,০০০ + নিট লাভ ৳ ৬০,০০০ − উত্তোলন ৳ ২৫,০০০ = সমাপনী মালিকানা স্বত্ব কত?',
      en: 'Opening Capital ৳ 200k + Additional ৳ 40k + Net Profit ৳ 60k − Drawings ৳ 25k = Ending Equity (৳)?',
    },
    expectedNumericalTaka: 275_000,
    hint: {
      bn: 'মূলধন ও লাভ যোগ করুন, উত্তোলন বাদ দিন।',
      en: 'Add capital and profit; subtract drawings.',
    },
    explanation: {
      bn: '২,০০,০০০ + ৪০,০০০ + ৬০,০০০ − ২৫,০০০ = ৳ ২,৭৫,০০০।',
      en: '200,000 + 40,000 + 60,000 − 25,000 = ৳ 275,000.',
    },
  },

  // ==================== LEVEL 4 — FINANCIAL STATEMENTS (6) ====================
  {
    id: 'q_l4_1',
    level: 'LEVEL_4_FINANCIAL_STATEMENTS',
    topicId: 'l4_trading',
    topicLabel: { bn: 'COGS ও মোট মুনাফা', en: 'Trading / COGS' },
    type: 'FINANCIAL_STATEMENT',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'প্রারম্ভিক মজুদ ৳ ৩০,০০০, ক্রয় ৳ ১,৫০,০০০ এবং সমাপনী মজুদ ৳ ২০,০০০ হলে বিক্রীত পণ্যের ব্যয় (COGS) কত?',
      en: 'Opening Stock ৳ 30,000 + Purchases ৳ 150,000 − Closing Stock ৳ 20,000. What is COGS?',
    },
    options: [
      { bn: '৳ ১,৬০,০০০', en: '৳ 160,000' },
      { bn: '৳ ১,৮০,০০০', en: '৳ 180,000' },
      { bn: '৳ ১,৪০,০০০', en: '৳ 140,000' },
      { bn: '৳ ১,২০,০০০', en: '৳ 120,000' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'COGS = প্রারম্ভিক + ক্রয় − সমাপনী মজুদ।',
      en: 'COGS = Opening + Purchases − Closing.',
    },
    explanation: {
      bn: '৩০,০০০ + ১,৫০,০০০ − ২০,০০০ = ৳ ১,৬০,০০০।',
      en: '30,000 + 150,000 − 20,000 = ৳ 160,000.',
    },
  },
  {
    id: 'q_l4_2',
    level: 'LEVEL_4_FINANCIAL_STATEMENTS',
    topicId: 'l4_cash_flow',
    topicLabel: { bn: 'নগদ প্রবাহ বনাম মুনাফা', en: 'Cash Flow vs Profit' },
    type: 'TRUE_FALSE',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'সত্য না মিথ্যা: অবচয় (Depreciation) নিট মুনাফা কমায় কিন্তু সরাসরি নগদ টাকা কমায় না।',
      en: 'True or False: Depreciation reduces net profit without reducing cash balance directly.',
    },
    options: [
      { bn: 'সত্য (True)', en: 'True' },
      { bn: 'মিথ্যা (False)', en: 'False' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'অবচয় একটি অনগদ (Non-cash) ব্যয়।',
      en: 'No cash leaves the bank when recording depreciation.',
    },
    explanation: {
      bn: 'সত্য! তাই পরোক্ষ নগদ প্রবাহ বিবরণীতে পরিচালন নগদ প্রবাহ বের করতে অবচয় নিট মুনাফায় পুনরায় যোগ করা হয়।',
      en: "True! That's why indirect Cash Flow Statements add depreciation back to Net Profit.",
    },
  },
  {
    id: 'q_l4_3',
    level: 'LEVEL_4_FINANCIAL_STATEMENTS',
    topicId: 'l4_ratios',
    topicLabel: { bn: 'চলতি অনুপাত', en: 'Current Ratio' },
    type: 'MCQ',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'চলতি সম্পদ ৳ ২,৪০,০০০ এবং চলতি দায় ৳ ১,২০,০০০ হলে চলতি অনুপাত (Current Ratio) কত?',
      en: 'Current Assets = ৳ 240,000 and Current Liabilities = ৳ 120,000. What is the Current Ratio?',
    },
    options: [
      { bn: '০.৫ : ১', en: '0.5 : 1' },
      { bn: '১.৫ : ১', en: '1.5 : 1' },
      { bn: '২.০ : ১', en: '2.0 : 1' },
      { bn: '৩.০ : ১', en: '3.0 : 1' },
    ],
    correctOptionIndex: 2,
    hint: {
      bn: 'চলতি সম্পদ ÷ চলতি দায়।',
      en: 'Current Assets ÷ Current Liabilities.',
    },
    explanation: {
      bn: '২,৪০,০০০ ÷ ১,২০,০০০ = ২.০ : ১।',
      en: '240,000 ÷ 120,000 = 2.0 : 1.',
    },
  },
  {
    id: 'q_l4_4',
    level: 'LEVEL_4_FINANCIAL_STATEMENTS',
    topicId: 'l4_working_capital',
    topicLabel: { bn: 'কার্যকরী মূলধন', en: 'Working Capital' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'চলতি সম্পদ ৳ ৩,০০,০০০ এবং চলতি দায় ৳ ১,৭৫,০০০ হলে নিট কার্যকরী মূলধন কত?',
      en: 'If Current Assets are ৳ 300,000 and Current Liabilities are ৳ 175,000, what is Working Capital (৳)?',
    },
    expectedNumericalTaka: 125_000,
    hint: {
      bn: 'চলতি সম্পদ − চলতি দায়।',
      en: 'Current Assets − Current Liabilities.',
    },
    explanation: {
      bn: '৩,০০,০০০ − ১,৭৫,০০০ = ৳ ১,২৫,০০০।',
      en: '300,000 − 175,000 = ৳ 125,000.',
    },
  },
  {
    id: 'q_l4_5',
    level: 'LEVEL_4_FINANCIAL_STATEMENTS',
    topicId: 'l4_balance_sheet',
    topicLabel: { bn: 'উদ্বৃত্তপত্র', en: 'Balance Sheet' },
    type: 'FINANCIAL_STATEMENT',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'একটি ব্যালেন্স শিটে ‘বকেয়া বেতন’ কোন শ্রেণিতে দেখানো হয়?',
      en: "Where is 'Outstanding Salary' classified on a Balance Sheet?",
    },
    options: [
      { bn: 'চলতি সম্পদ', en: 'Current Asset' },
      { bn: 'চলতি দায়', en: 'Current Liability' },
      { bn: 'মালিকানা স্বত্ব', en: 'Equity' },
      { bn: 'স্থায়ী সম্পদ', en: 'Non-current Asset' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'এটি নিকট ভবিষ্যতে পরিশোধযোগ্য দেনা।',
      en: 'It is a short-term obligation owed to staff.',
    },
    explanation: {
      bn: 'বকেয়া বেতন একটি স্বল্পমেয়াদি পরিশোধযোগ্য দায় (Current Liability)।',
      en: 'Accrued/Outstanding Salary is a Current Liability.',
    },
  },
  {
    id: 'q_l4_6',
    level: 'LEVEL_4_FINANCIAL_STATEMENTS',
    topicId: 'l4_pl_account',
    topicLabel: { bn: 'নিট মুনাফা', en: 'Net Profit' },
    type: 'FINANCIAL_STATEMENT',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'মোট মুনাফা ৳ ১,২০,০০০, অন্যান্য আয় ৳ ১০,০০০ এবং পরিচালন ব্যয় ৳ ৭০,০০০ হলে নিট মুনাফা কত?',
      en: 'Gross Profit ৳ 120,000 + Other Income ৳ 10,000 − Operating Expenses ৳ 70,000 = Net Profit?',
    },
    options: [
      { bn: '৳ ৫০,০০০', en: '৳ 50,000' },
      { bn: '৳ ৬০,০০০', en: '৳ 60,000' },
      { bn: '৳ ৭০,০০০', en: '৳ 70,000' },
      { bn: '৳ ১,৩০,০০০', en: '৳ 130,000' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'মোট মুনাফা + পরোক্ষ আয় − পরিচালন ব্যয়।',
      en: 'GP + Other Income − Indirect Expenses.',
    },
    explanation: {
      bn: '১,২০,০০০ + ১০,০০০ − ৭০,০০০ = ৳ ৬০,০০০।',
      en: '120,000 + 10,000 − 70,000 = ৳ 60,000.',
    },
  },

  // ==================== LEVEL 5 — ADVANCED ACCOUNTING (6) ====================
  {
    id: 'q_l5_1',
    level: 'LEVEL_5_ADVANCED_ACCOUNTING',
    topicId: 'l5_partnership',
    topicLabel: { bn: 'অংশীদারি', en: 'Partnership' },
    type: 'MCQ',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'অংশীদারি চুক্তি না থাকলে অংশীদারদের মধ্যে মুনাফা কীভাবে বণ্টন করা হয়?',
      en: 'In the absence of a partnership deed, how are profits shared among partners?',
    },
    options: [
      { bn: 'মূলধন অনুপাতে', en: 'In capital ratio' },
      { bn: 'সমান অনুপাতে', en: 'Equally' },
      { bn: 'বয়সের ভিত্তিতে', en: 'By seniority' },
      { bn: 'কাজের ঘণ্টা অনুযায়ী', en: 'By hours worked' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'সাধারণ শিক্ষামূলক অংশীদারি আইন অনুযায়ী।',
      en: 'Standard default partnership rule.',
    },
    explanation: {
      bn: 'কোনো চুক্তি না থাকলে সাধারণত সকল অংশীদার সমান হারে লাভ-ক্ষতি ভাগ করেন।',
      en: 'Without an agreement specifying ratios, partners share profits and losses equally.',
    },
  },
  {
    id: 'q_l5_2',
    level: 'LEVEL_5_ADVANCED_ACCOUNTING',
    topicId: 'l5_shares_debentures',
    topicLabel: { bn: 'শেয়ার ও ঋণপত্র', en: 'Shares & Debentures' },
    type: 'JOURNAL_ENTRY',
    difficulty: 'ADVANCED',
    prompt: {
      bn: '৳ ১০ অভিহিত মূল্যের ১,০০০ শেয়ার ৳ ১২-এ ইস্যু করলে ‘শেয়ার অধিহার’ কত?',
      en: '1,000 shares (৳ 10 par) issued at ৳ 12 each. What is credited to Share Premium?',
    },
    options: [
      { bn: '৳ ১২,০০০', en: '৳ 12,000' },
      { bn: '৳ ১০,০০০', en: '৳ 10,000' },
      { bn: '৳ ২,০০০', en: '৳ 2,000' },
      { bn: '৳ ২২,০০০', en: '৳ 22,000' },
    ],
    correctOptionIndex: 2,
    hint: { bn: 'শেয়ারপ্রতি অধিহার = ৳ ১২ − ৳ ১০ = ৳ ২।', en: 'Premium per share = ৳ 2.' },
    explanation: {
      bn: '১,০০০ × ৳ ২ = ৳ ২,০০০ শেয়ার অধিহার (Equity Reserve)।',
      en: '1,000 shares × ৳ 2 premium = ৳ 2,000 credited to Share Premium.',
    },
  },
  {
    id: 'q_l5_3',
    level: 'LEVEL_5_ADVANCED_ACCOUNTING',
    topicId: 'l5_marginal',
    topicLabel: { bn: 'ব্রেক-ইভেন পয়েন্ট', en: 'Break-Even' },
    type: 'NUMERICAL',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'স্থির ব্যয় ৳ ৬০,০০০, একক বিক্রয়মূল্য ৳ ১০০ এবং একক পরিবর্তনশীল ব্যয় ৳ ৬০। সমচ্ছেদ বিন্দু (BEP একক) কত?',
      en: 'Fixed Cost ৳ 60,000, Selling Price ৳ 100/unit, Variable Cost ৳ 60/unit. Break-even point (units)?',
    },
    expectedNumericalTaka: 1_500,
    hint: {
      bn: 'CM = ১০০ − ৬০ = ৪০। BEP = ৬০,০০০ ÷ ৪০।',
      en: 'Contribution Margin = ৳ 40/unit.',
    },
    explanation: {
      bn: 'BEP = ৳ ৬০,০০০ ÷ (৳ ১০০ − ৳ ৬০) = ১,৫০০ একক।',
      en: 'BEP = ৳ 60,000 ÷ ৳ 40 = 1,500 units.',
    },
  },
  {
    id: 'q_l5_4',
    level: 'LEVEL_5_ADVANCED_ACCOUNTING',
    topicId: 'l5_budget',
    topicLabel: { bn: 'বাজেট নিয়ন্ত্রণ', en: 'Budgetary Control' },
    type: 'TRUE_FALSE',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'সত্য না মিথ্যা: প্রকৃত খরচ বাজেটকৃত খরচের চেয়ে কম হলে তা অনুকূল (Favourable) বিচ্যুতি।',
      en: 'True or False: When actual cost is lower than budgeted cost, the variance is Favourable.',
    },
    options: [
      { bn: 'সত্য (True)', en: 'True' },
      { bn: 'মিথ্যা (False)', en: 'False' },
    ],
    correctOptionIndex: 0,
    hint: { bn: 'কম খরচ মুনাফা বাড়ায়।', en: 'Spending less than planned helps profit.' },
    explanation: {
      bn: 'সত্য! বাজেটের তুলনায় ব্যয় কম হলে প্রতিষ্ঠান অর্থ সাশ্রয় করে, তাই এটি অনুকূল বিচ্যুতি।',
      en: 'True! Lower-than-budgeted expense saves cost and produces a Favourable variance.',
    },
  },
  {
    id: 'q_l5_5',
    level: 'LEVEL_5_ADVANCED_ACCOUNTING',
    topicId: 'l5_cost_accounting',
    topicLabel: { bn: 'ব্যয় হিসাববিজ্ঞান', en: 'Cost Accounting' },
    type: 'MCQ',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'মুখ্য ব্যয় (Prime Cost) কোন দুটির সমষ্টি?',
      en: 'Prime Cost equals the sum of which two items?',
    },
    options: [
      { bn: 'প্রত্যক্ষ কাঁচামাল + প্রত্যক্ষ শ্রম', en: 'Direct Materials + Direct Labour' },
      { bn: 'কারখানা ভাড়া + অফিস বেতন', en: 'Factory Rent + Office Salary' },
      { bn: 'বিজ্ঞাপন + বিক্রয় কমিশন', en: 'Marketing + Sales Commission' },
      { bn: 'অবচয় + সুদ খরচ', en: 'Depreciation + Interest' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'সরাসরি পণ্যের সাথে যুক্ত ব্যয়।',
      en: 'Costs directly traceable to units produced.',
    },
    explanation: {
      bn: 'প্রত্যক্ষ কাঁচামাল ও প্রত্যক্ষ শ্রম (এবং প্রত্যক্ষ খরচ) মিলে মুখ্য ব্যয় তৈরি হয়।',
      en: 'Prime Cost = Direct Materials + Direct Labour (+ Direct Expenses).',
    },
  },
  {
    id: 'q_l5_6',
    level: 'LEVEL_5_ADVANCED_ACCOUNTING',
    topicId: 'l5_fin_mgmt',
    topicLabel: { bn: 'অর্থের সময়মূল্য', en: 'Time Value of Money' },
    type: 'NUMERICAL',
    difficulty: 'ADVANCED',
    prompt: {
      bn: '১০% চক্রবৃদ্ধি সুদে আজকের ৳ ১০,০০০ ২ বছর পর কত টাকা হবে?',
      en: 'What is the future value of ৳ 10,000 after 2 years at 10% compounded annually (৳)?',
    },
    expectedNumericalTaka: 12_100,
    hint: { bn: 'FV = ১০,০০০ × (১.১০)²।', en: 'FV = 10,000 × 1.10 × 1.10.' },
    explanation: {
      bn: '৳ ১০,০০০ × ১.২১ = ৳ ১২,১০০।',
      en: '৳ 10,000 × 1.21 = ৳ 12,100.',
    },
  },

  // ==================== LEVEL 6 — SPECIALIZED ACCOUNTING (6) ====================
  {
    id: 'q_l6_1',
    level: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    topicId: 'l6_fifo_wa',
    topicLabel: { bn: 'FIFO মজুদ', en: 'FIFO Valuation' },
    type: 'NUMERICAL',
    difficulty: 'ADVANCED',
    prompt: {
      bn: '১০০ পিস @ ৳ ৫০ ও ৫০ পিস @ ৳ ৬০ কেনা হলো। ১২০ পিস বিক্রি হলে FIFO পদ্ধতিতে COGS কত টাকা?',
      en: 'Purchased 100 units @ ৳ 50, then 50 @ ৳ 60. Sold 120 units. Under FIFO, what is COGS (৳)?',
    },
    expectedNumericalTaka: 6_200,
    hint: {
      bn: 'প্রথমে পুরাতন ১০০টি @ ৫০, তারপর ২০টি @ ৬০।',
      en: 'First 100 @ ৳ 50 + next 20 @ ৳ 60.',
    },
    explanation: {
      bn: '(১০০ × ৫০) + (২০ × ৬০) = ৫,০০০ + ১,২০০ = ৳ ৬,২০০। সমাপনী ৩০ পিস × ৬০ = ৳ ১,৮০০।',
      en: '(100 × 50) + (20 × 60) = ৳ 6,200 COGS. Ending stock = 30 × 60 = ৳ 1,800.',
    },
  },
  {
    id: 'q_l6_2',
    level: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    topicId: 'l6_vat',
    topicLabel: { bn: 'ভ্যাট (VAT)', en: 'VAT Basics' },
    type: 'NUMERICAL',
    difficulty: 'ADVANCED',
    prompt: {
      bn: '(শিক্ষামূলক উদাহরণ) উৎপাদ ভ্যাট ৳ ১২,০০০ এবং রেয়াতযোগ্য উপকরণ ভ্যাট ৳ ৭,৫০০ হলে নিট প্রদেয় ভ্যাট কত?',
      en: '(Educational example) Output VAT is ৳ 12,000 and creditable Input VAT is ৳ 7,500. Net VAT payable (৳)?',
    },
    expectedNumericalTaka: 4_500,
    hint: { bn: 'উৎপাদ ভ্যাট − উপকরণ ভ্যাট।', en: 'Output VAT − Input VAT.' },
    explanation: {
      bn: '১২,০০০ − ৭,৫০০ = ৳ ৪,৫০০। (দ্রষ্টব্য: বাস্তব হার ও মূসক বিধি NBR থেকে যাচাই করুন।)',
      en: '12,000 − 7,500 = ৳ 4,500. (Note: verify live statutory rates with NBR.)',
    },
  },
  {
    id: 'q_l6_3',
    level: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    topicId: 'l6_payroll',
    topicLabel: { bn: 'বেতন হিসাব', en: 'Payroll' },
    type: 'NUMERICAL',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'মোট বেতন ৳ ৪৫,০০০; প্রভিডেন্ট ফান্ড কর্তন ৳ ৩,০০০ এবং উৎস কর ৳ ২,০০০ হলে নিট পরিশোধযোগ্য বেতন কত?',
      en: 'Gross salary ৳ 45,000; PF deduction ৳ 3,000 and TDS ৳ 2,000. Net Pay (৳)?',
    },
    expectedNumericalTaka: 40_000,
    hint: {
      bn: 'মোট বেতন থেকে সকল কর্তন বাদ দিন।',
      en: 'Gross − Total Deductions.',
    },
    explanation: {
      bn: '৪৫,০০০ − (৩,০০০ + ২,০০০) = ৳ ৪০,০০০।',
      en: '45,000 − 5,000 = ৳ 40,000.',
    },
  },
  {
    id: 'q_l6_4',
    level: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    topicId: 'l6_internal_control',
    topicLabel: { bn: 'অভ্যন্তরীণ নিয়ন্ত্রণ', en: 'Internal Control' },
    type: 'MCQ',
    difficulty: 'INTERMEDIATE',
    prompt: {
      bn: 'অভ্যন্তরীণ নিয়ন্ত্রণে কোনটি জালিয়াতি প্রতিরোধের সবচেয়ে কার্যকর মূলনীতি?',
      en: 'Which internal control principle is most effective at preventing fraud?',
    },
    options: [
      { bn: 'একই ব্যক্তিকে সব দায়িত্ব দেওয়া', en: 'Giving one person full control' },
      { bn: 'দায়িত্ব পৃথকীকরণ (Segregation of Duties)', en: 'Segregation of Duties' },
      { bn: 'রসিদ না রাখা', en: 'Avoiding paper/digital receipts' },
      { bn: 'মাস শেষে ব্যাংক না মিলানো', en: 'Skipping bank reconciliation' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'অনুমোদন, সংরক্ষণ ও হিসাবরক্ষণ আলাদা রাখা।',
      en: 'Separate authorization, custody, and recording.',
    },
    explanation: {
      bn: 'দায়িত্ব পৃথকীকরণ নিশ্চিত করে যে একক কোনো ব্যক্তি একা ভুল বা জালিয়াতি লুকাতে পারবেন না।',
      en: 'Segregation of duties prevents any single person from committing and hiding an error or fraud.',
    },
  },
  {
    id: 'q_l6_5',
    level: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    topicId: 'l6_inventory_acc',
    topicLabel: { bn: 'মজুদ মানদণ্ড', en: 'IAS 2 Inventory' },
    type: 'TRUE_FALSE',
    difficulty: 'ADVANCED',
    prompt: {
      bn: 'সত্য না মিথ্যা: IFRS/IAS 2 মানদণ্ড অনুযায়ী মজুদ মূল্যায়নে LIFO পদ্ধতি অনুমোদিত নয়।',
      en: 'True or False: The LIFO inventory cost formula is NOT permitted under IAS 2 (IFRS).',
    },
    options: [
      { bn: 'সত্য (True)', en: 'True' },
      { bn: 'মিথ্যা (False)', en: 'False' },
    ],
    correctOptionIndex: 0,
    hint: {
      bn: 'IAS 2 কেবল Specific Identification, FIFO এবং Weighted Average অনুমোদন করে।',
      en: 'IAS 2 allows FIFO and Weighted Average.',
    },
    explanation: {
      bn: 'সত্য! IAS 2 অনুযায়ী FIFO এবং ভারযুক্ত গড় অনুমোদিত, কিন্তু LIFO অনুমোদিত নয়।',
      en: 'True! IAS 2 permits FIFO and Weighted Average (and Specific ID), not LIFO.',
    },
  },
  {
    id: 'q_l6_6',
    level: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    topicId: 'l6_ais',
    topicLabel: { bn: 'কম্পিউটারাইজড AIS', en: 'AIS' },
    type: 'MCQ',
    difficulty: 'BEGINNER',
    prompt: {
      bn: 'আধুনিক হিসাব তথ্য ব্যবস্থার (AIS) সঠিক ক্রম কোনটি?',
      en: 'What is the correct processing flow of an Accounting Information System (AIS)?',
    },
    options: [
      { bn: 'আউটপুট → ইনপুট → স্টোরেজ', en: 'Output → Input → Storage' },
      { bn: 'ইনপুট → প্রসেসিং → স্টোরেজ → আউটপুট', en: 'Input → Processing → Storage → Output' },
      { bn: 'স্টোরেজ → আউটপুট → ইনপুট', en: 'Storage → Output → Input' },
      { bn: 'প্রসেসিং → আউটপুট → লেনদেন', en: 'Processing → Output → Transaction' },
    ],
    correctOptionIndex: 1,
    hint: {
      bn: 'তথ্য প্রথমে ঢোকে, তারপর বিশ্লেষিত ও সংরক্ষিত হয়।',
      en: 'Transactions enter, get processed/stored, then reported.',
    },
    explanation: {
      bn: 'ইনপুট (ভাউচার) → প্রসেসিং (পোস্টিং) → স্টোরেজ (ডেটাবেস) → আউটপুট (বিবরণী)।',
      en: 'Input (Vouchers) → Processing (Rules/Posting) → Storage (Database) → Output (Reports).',
    },
  },
];

const QUESTIONS_BY_ID = new Map<string, QuizQuestion>(
  ALL_QUIZ_QUESTIONS.map((q) => [q.id, q])
);

export function getQuizQuestionById(id: string): QuizQuestion | undefined {
  return QUESTIONS_BY_ID.get(id);
}

/**
 * Returns only verified questions belonging strictly to the requested chapter/lesson ID.
 */
export function getQuestionsForChapter(lessonId: string): QuizQuestion[] {
  return ALL_QUIZ_QUESTIONS.filter((q) => q.topicId === lessonId);
}

export function filterQuizQuestions(params: {
  level?: CurriculumLevel | null;
  type?: QuizQuestionType | null;
  difficulty?: DifficultyTier | null;
  chapterId?: string | null;
}): QuizQuestion[] {
  const { level = null, type = null, difficulty = null, chapterId = null } = params;
  return ALL_QUIZ_QUESTIONS.filter(
    (q) =>
      (chapterId === null || q.topicId === chapterId) &&
      (level === null || q.level === level) &&
      (type === null || q.type === type) &&
      (difficulty === null || q.difficulty === difficulty)
  );
}

/**
 * Selects up to `requestedCount` verified questions from `pool` using round-robin
 * across Beginner / Intermediate / Advanced tiers for a balanced mix.
 * Never fabricates or adds irrelevant questions outside `pool`.
 */
export function selectBalancedQuestions(
  pool: readonly QuizQuestion[],
  requestedCount: number
): QuizQuestion[] {
  if (pool.length === 0 || requestedCount <= 0) return [];
  if (pool.length <= requestedCount) return [...pool];

  const buckets: QuizQuestion[][] = [
    pool.filter((q) => q.difficulty === 'BEGINNER'),
    pool.filter((q) => q.difficulty === 'INTERMEDIATE'),
    pool.filter((q) => q.difficulty === 'ADVANCED'),
  ];

  const result: QuizQuestion[] = [];
  let round = 0;
  while (result.length < requestedCount) {
    let addedThisRound = false;
    for (const bucket of buckets) {
      if (round < bucket.length && result.length < requestedCount) {
        result.push(bucket[round]);
        addedThisRound = true;
      }
    }
    if (!addedThisRound) break;
    round++;
  }
  return result;
}
