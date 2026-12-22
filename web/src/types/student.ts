import type { AppLanguage } from '../i18n/strings';

export type AppMode = 'business' | 'student';

export interface LocalizedText {
  bn: string;
  en: string;
}

export function getLocalizedText(text: LocalizedText, language: AppLanguage): string {
  return language === 'bn' ? text.bn : text.en;
}

export type DifficultyTier = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';

export const DIFFICULTY_TIER_ORDER: readonly DifficultyTier[] = [
  'BEGINNER',
  'INTERMEDIATE',
  'ADVANCED',
] as const;

export const DIFFICULTY_TIER_LABELS: Record<DifficultyTier, LocalizedText> = {
  BEGINNER: { bn: 'প্রাথমিক', en: 'Introductory' },
  INTERMEDIATE: { bn: 'মাধ্যমিক', en: 'Intermediate' },
  ADVANCED: { bn: 'উচ্চতর', en: 'Advanced' },
};

export type CurriculumLevel =
  | 'LEVEL_1_FUNDAMENTALS'
  | 'LEVEL_2_FINANCIAL_ACCOUNTING'
  | 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION'
  | 'LEVEL_4_FINANCIAL_STATEMENTS'
  | 'LEVEL_5_ADVANCED_ACCOUNTING'
  | 'LEVEL_6_SPECIALIZED_ACCOUNTING';

export interface CurriculumLevelMeta {
  id: CurriculumLevel;
  number: number;
  title: LocalizedText;
  shortTitle: LocalizedText;
  subtitle: LocalizedText;
  tier: DifficultyTier;
}

export const CURRICULUM_LEVELS: readonly CurriculumLevelMeta[] = [
  {
    id: 'LEVEL_1_FUNDAMENTALS',
    number: 1,
    title: { bn: 'স্তর ১ — মৌলিক হিসাববিজ্ঞান', en: 'Level 1 — Fundamentals' },
    shortTitle: { bn: 'স্তর ১', en: 'L1' },
    subtitle: {
      bn: 'নীতিমালা, হিসাব সমীকরণ, ডেবিট-ক্রেডিট ও হিসাবচক্র',
      en: 'Principles, equation, Dr/Cr rules & cycle',
    },
    tier: 'BEGINNER',
  },
  {
    id: 'LEVEL_2_FINANCIAL_ACCOUNTING',
    number: 2,
    title: { bn: 'স্তর ২ — আর্থিক হিসাববিজ্ঞান', en: 'Level 2 — Financial Accounting' },
    shortTitle: { bn: 'স্তর ২', en: 'L2' },
    subtitle: {
      bn: 'জাবেদা, খতিয়ান, নগদান বই, রেওয়ামিল, সমন্বয় ও ব্যাংক সমন্বয়',
      en: 'Journals, ledger, cash book, TB & adjustments',
    },
    tier: 'INTERMEDIATE',
  },
  {
    id: 'LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION',
    number: 3,
    title: {
      bn: 'স্তর ৩ — সম্পদ, দায় ও অবচয়',
      en: 'Level 3 — Assets, Liabilities & Depreciation',
    },
    shortTitle: { bn: 'স্তর ৩', en: 'L3' },
    subtitle: {
      bn: 'স্থায়ী সম্পদ, অবচয় (SLM/WDV), ঋণ, সুদ ও মালিকানা স্বত্ব',
      en: 'Fixed assets, depreciation, loans & equity',
    },
    tier: 'INTERMEDIATE',
  },
  {
    id: 'LEVEL_4_FINANCIAL_STATEMENTS',
    number: 4,
    title: { bn: 'স্তর ৪ — আর্থিক বিবরণী', en: 'Level 4 — Financial Statements' },
    shortTitle: { bn: 'স্তর ৪', en: 'L4' },
    subtitle: {
      bn: 'ক্রয়-বিক্রয়, লাভ-ক্ষতি, উদ্বৃত্তপত্র, নগদ প্রবাহ ও অনুপাত',
      en: 'Trading, P&L, balance sheet, cash flow & ratios',
    },
    tier: 'INTERMEDIATE',
  },
  {
    id: 'LEVEL_5_ADVANCED_ACCOUNTING',
    number: 5,
    title: { bn: 'স্তর ৫ — উচ্চতর হিসাববিজ্ঞান', en: 'Level 5 — Advanced Accounting' },
    shortTitle: { bn: 'স্তর ৫', en: 'L5' },
    subtitle: {
      bn: 'অংশীদারি, কোম্পানি, ব্যয়, ব্যবস্থাপনা ও আর্থিক ব্যবস্থাপনা',
      en: 'Partnership, company, cost & management',
    },
    tier: 'ADVANCED',
  },
  {
    id: 'LEVEL_6_SPECIALIZED_ACCOUNTING',
    number: 6,
    title: {
      bn: 'স্তর ৬ — বিশেষায়িত হিসাববিজ্ঞান',
      en: 'Level 6 — Specialized Accounting',
    },
    shortTitle: { bn: 'স্তর ৬', en: 'L6' },
    subtitle: {
      bn: 'মজুদ মূল্যায়ন, উৎপাদন, বেতন, কর-ভ্যাট, নিরীক্ষা ও AIS',
      en: 'Inventory, payroll, tax/VAT, audit & AIS',
    },
    tier: 'ADVANCED',
  },
] as const;

export const CURRICULUM_LEVEL_BY_ID: Record<CurriculumLevel, CurriculumLevelMeta> =
  CURRICULUM_LEVELS.reduce(
    (acc, meta) => {
      acc[meta.id] = meta;
      return acc;
    },
    {} as Record<CurriculumLevel, CurriculumLevelMeta>
  );

export type EntrySide = 'DEBIT' | 'CREDIT';

export const ENTRY_SIDE_LABELS: Record<EntrySide, { label: LocalizedText; shortLabel: LocalizedText }> = {
  DEBIT: {
    label: { bn: 'ডেবিট', en: 'Debit' },
    shortLabel: { bn: 'ডে.', en: 'Dr.' },
  },
  CREDIT: {
    label: { bn: 'ক্রেডিট', en: 'Credit' },
    shortLabel: { bn: 'ক্রে.', en: 'Cr.' },
  },
};

export type StudentAccountCategory =
  | 'ASSET'
  | 'CONTRA_ASSET'
  | 'LIABILITY'
  | 'EQUITY'
  | 'DRAWINGS'
  | 'REVENUE'
  | 'EXPENSE';

export const STUDENT_ACCOUNT_CATEGORY_META: Record<
  StudentAccountCategory,
  { label: LocalizedText; normalSide: EntrySide }
> = {
  ASSET: { label: { bn: 'সম্পদ', en: 'Asset' }, normalSide: 'DEBIT' },
  CONTRA_ASSET: { label: { bn: 'বিপরীত সম্পদ', en: 'Contra Asset' }, normalSide: 'CREDIT' },
  LIABILITY: { label: { bn: 'দায়', en: 'Liability' }, normalSide: 'CREDIT' },
  EQUITY: { label: { bn: 'মালিকানা স্বত্ব', en: 'Equity' }, normalSide: 'CREDIT' },
  DRAWINGS: { label: { bn: 'উত্তোলন', en: 'Drawings' }, normalSide: 'DEBIT' },
  REVENUE: { label: { bn: 'আয়', en: 'Revenue' }, normalSide: 'CREDIT' },
  EXPENSE: { label: { bn: 'ব্যয়', en: 'Expense' }, normalSide: 'DEBIT' },
};

export interface LessonContent {
  id: string;
  level: CurriculumLevel;
  difficulty: DifficultyTier;
  title: LocalizedText;
  summary: LocalizedText;
  keyConcepts: LocalizedText[];
  formulaOrRule?: LocalizedText;
  workedExample: LocalizedText;
  bangladeshNote?: LocalizedText;
  aiTutorPrompt: LocalizedText;
  estimatedMinutes: number;
  keywords: string;
}

// --- Classic Quick-Reference Modules & Guided Exercises ---

export type StudentModuleId =
  | 'DEBIT_CREDIT'
  | 'JOURNAL_ENTRIES'
  | 'LEDGER'
  | 'TRIAL_BALANCE'
  | 'PRACTICE_EXERCISES';

export interface StudentModuleItem {
  id: StudentModuleId;
  title: LocalizedText;
  subtitle: LocalizedText;
  lessonCount: LocalizedText;
  progressFraction: number;
  progressPercentLabel: LocalizedText;
}

export interface PracticeExerciseSample {
  id: string;
  topicTag: LocalizedText;
  difficulty: LocalizedText;
  question: LocalizedText;
  hint: LocalizedText;
  solutionTitle: LocalizedText;
  solutionDetail: LocalizedText;
}

// --- Workshop Models ---

export interface WorkshopAccount {
  code: string;
  name: LocalizedText;
  category: StudentAccountCategory;
}

export interface PracticeJournalLine {
  accountCode: string;
  debitPaisa: number;
  creditPaisa: number;
}

export interface PracticeJournalEntry {
  id?: number;
  dateLabel: string;
  narration: string;
  entryTag: string;
  lines: PracticeJournalLine[];
  createdAtMillis: number;
}

export interface PracticeLedgerPosting {
  entryId: number;
  dateLabel: string;
  counterParticular: string;
  narration: string;
  side: EntrySide;
  amountPaisa: number;
}

export interface PracticeLedgerAccount {
  account: WorkshopAccount;
  debitPostings: PracticeLedgerPosting[];
  creditPostings: PracticeLedgerPosting[];
  totalDebitPaisa: number;
  totalCreditPaisa: number;
  closingBalancePaisa: number;
  closingSide: EntrySide | null;
}

export interface PracticeTrialBalanceRow {
  account: WorkshopAccount;
  debitBalancePaisa: number;
  creditBalancePaisa: number;
}

export interface PracticeTrialBalance {
  rows: PracticeTrialBalanceRow[];
  totalDebitPaisa: number;
  totalCreditPaisa: number;
  isBalanced: boolean;
  differencePaisa: number;
}

export type JournalValidationResult =
  | { valid: true; totalAmountPaisa: number }
  | { valid: false; reasons: LocalizedText[] };

export type StudentDepreciationMethod = 'STRAIGHT_LINE' | 'WRITTEN_DOWN_VALUE';

export const DEPRECIATION_METHOD_LABELS: Record<StudentDepreciationMethod, LocalizedText> = {
  STRAIGHT_LINE: { bn: 'সরলরৈখিক পদ্ধতি (SLM)', en: 'Straight Line (SLM)' },
  WRITTEN_DOWN_VALUE: { bn: 'ক্রমহ্রাসমান জের (WDV)', en: 'Written Down Value (WDV)' },
};

export interface DepreciationScheduleYear {
  year: number;
  openingBookValuePaisa: number;
  depreciationPaisa: number;
  accumulatedDepreciationPaisa: number;
  closingBookValuePaisa: number;
}

export interface DepreciationResult {
  method: StudentDepreciationMethod;
  schedule: DepreciationScheduleYear[];
  totalDepreciationPaisa: number;
}

export interface AssetDisposalResult {
  netBookValuePaisa: number;
  gainOrLossPaisa: number; // positive = gain, negative = loss, 0 = break-even
  journalLines: PracticeJournalLine[];
}

export interface LoanRepaymentYear {
  period: number;
  openingPrincipalPaisa: number;
  paymentPaisa: number;
  interestPaisa: number;
  principalRepaidPaisa: number;
  closingPrincipalPaisa: number;
}

export interface LoanCalculationResult {
  simpleTotalInterestPaisa: number;
  periodicPaymentPaisa: number;
  totalPayablePaisa: number;
  totalInterestPaisa: number;
  schedule: LoanRepaymentYear[];
}

export interface CapitalEquityResult {
  netProfitOrLossPaisa: number;
  endingEquityPaisa: number;
  accountingEquationAssetsCheckPaisa: number | null;
  isEquationBalanced: boolean;
}

export interface FinancialStatementsInput {
  salesPaisa: number;
  salesReturnsPaisa: number;
  openingInventoryPaisa: number;
  purchasesPaisa: number;
  purchaseReturnsPaisa: number;
  directExpensesPaisa: number;
  closingInventoryPaisa: number;
  otherIncomePaisa: number;
  operatingExpensesPaisa: number;
  depreciationExpensePaisa: number;
  interestExpensePaisa: number;
  nonCurrentAssetsGrossPaisa: number;
  accumulatedDepreciationPaisa: number;
  cashAndBankPaisa: number;
  receivablesPaisa: number;
  prepaidExpensesPaisa: number;
  payablesPaisa: number;
  shortTermLoansPaisa: number;
  longTermLoansPaisa: number;
  openingCapitalPaisa: number;
  additionalCapitalPaisa: number;
  drawingsPaisa: number;
}

export interface FinancialStatementsResult {
  netSalesPaisa: number;
  netPurchasesPaisa: number;
  costOfGoodsSoldPaisa: number;
  grossProfitPaisa: number;
  totalOperatingAndOtherExpensesPaisa: number;
  netProfitPaisa: number;
  netNonCurrentAssetsPaisa: number;
  totalCurrentAssetsPaisa: number;
  totalAssetsPaisa: number;
  totalCurrentLiabilitiesPaisa: number;
  totalLiabilitiesPaisa: number;
  endingEquityPaisa: number;
  totalLiabilitiesAndEquityPaisa: number;
  isBalanceSheetBalanced: boolean;
  balanceDifferencePaisa: number;
  workingCapitalPaisa: number;
  currentRatio: number | null;
  quickRatio: number | null;
  grossProfitMarginPct: number | null;
  netProfitMarginPct: number | null;
  debtToEquityRatio: number | null;
  returnOnEquityPct: number | null;
  cashFlowProfitDifferenceNote: LocalizedText;
}

export type StudentInventoryMethod = 'FIFO' | 'WEIGHTED_AVERAGE';

export const INVENTORY_METHOD_LABELS: Record<StudentInventoryMethod, LocalizedText> = {
  FIFO: { bn: 'FIFO (প্রথমে আসা, প্রথমে যাওয়া)', en: 'FIFO (First-In, First-Out)' },
  WEIGHTED_AVERAGE: { bn: 'ভারযুক্ত গড় পদ্ধতি', en: 'Weighted Average' },
};

export type InventoryEventType = 'PURCHASE' | 'SALE';

export interface StudentInventoryEvent {
  label: string;
  type: InventoryEventType;
  quantity: number;
  unitCostPaisa: number;
}

export interface InventoryValuationStep {
  label: string;
  type: InventoryEventType;
  quantity: number;
  transactionCostPaisa: number;
  remainingUnits: number;
  remainingValuePaisa: number;
}

export interface InventoryValuationResult {
  method: StudentInventoryMethod;
  totalPurchasesUnits: number;
  totalPurchasesCostPaisa: number;
  totalSoldUnits: number;
  costOfGoodsSoldPaisa: number;
  endingUnits: number;
  endingInventoryValuePaisa: number;
  steps: InventoryValuationStep[];
  error: LocalizedText | null;
}

export type WorkshopTab =
  | 'JOURNAL'
  | 'LEDGER'
  | 'TRIAL_BALANCE'
  | 'ASSETS_DEP'
  | 'LOANS_CAPITAL'
  | 'STATEMENTS'
  | 'INVENTORY';

export const WORKSHOP_TABS: ReadonlyArray<{ id: WorkshopTab; label: LocalizedText }> = [
  { id: 'JOURNAL', label: { bn: 'জাবেদা', en: 'Journal' } },
  { id: 'LEDGER', label: { bn: 'খতিয়ান', en: 'Ledger' } },
  { id: 'TRIAL_BALANCE', label: { bn: 'রেওয়ামিল', en: 'Trial Bal.' } },
  { id: 'ASSETS_DEP', label: { bn: 'সম্পদ ও অবচয়', en: 'Assets/Dep.' } },
  { id: 'LOANS_CAPITAL', label: { bn: 'ঋণ ও মূলধন', en: 'Loans/Cap.' } },
  { id: 'STATEMENTS', label: { bn: 'আর্থিক বিবরণী', en: 'Statements' } },
  { id: 'INVENTORY', label: { bn: 'মজুদ মূল্যায়ন', en: 'Inventory' } },
] as const;

// --- Quiz & Assessment Models ---

export type QuizQuestionType =
  | 'MCQ'
  | 'TRUE_FALSE'
  | 'NUMERICAL'
  | 'JOURNAL_ENTRY'
  | 'LEDGER_TRIAL_BALANCE'
  | 'FINANCIAL_STATEMENT';

export const QUIZ_QUESTION_TYPES: readonly QuizQuestionType[] = [
  'MCQ',
  'TRUE_FALSE',
  'NUMERICAL',
  'JOURNAL_ENTRY',
  'LEDGER_TRIAL_BALANCE',
  'FINANCIAL_STATEMENT',
] as const;

export const QUIZ_TYPE_LABELS: Record<QuizQuestionType, LocalizedText> = {
  MCQ: { bn: 'বহুনির্বাচনী (MCQ)', en: 'MCQ' },
  TRUE_FALSE: { bn: 'সত্য / মিথ্যা', en: 'True / False' },
  NUMERICAL: { bn: 'গাণিতিক সমস্যা', en: 'Numerical' },
  JOURNAL_ENTRY: { bn: 'জাবেদা অনুশীলন', en: 'Journal Entry' },
  LEDGER_TRIAL_BALANCE: { bn: 'খতিয়ান ও রেওয়ামিল', en: 'Ledger / TB' },
  FINANCIAL_STATEMENT: { bn: 'আর্থিক বিবরণী', en: 'Statements' },
};

/**
 * Single source of truth for Student Mode assessment rules and quiz counts.
 * Mirrors Android `QuizPolicy`.
 */
export const QuizPolicy = {
  PASS_PERCENTAGE: 70,
  QUESTION_COUNT_OPTIONS: [10, 20, 30, 40, 50] as const,
  DEFAULT_QUESTION_COUNT: 10,
  scorePercent(correct: number, total: number): number {
    return total > 0 ? Math.trunc((correct * 100) / total) : 0;
  },
  isPassing(scorePercent: number): boolean {
    return scorePercent >= this.PASS_PERCENTAGE;
  },
} as const;

export interface QuizQuestion {
  id: string;
  level: CurriculumLevel;
  topicId: string;
  topicLabel: LocalizedText;
  type: QuizQuestionType;
  difficulty: DifficultyTier;
  prompt: LocalizedText;
  options?: LocalizedText[];
  correctOptionIndex?: number;
  expectedNumericalTaka?: number;
  hint: LocalizedText;
  explanation: LocalizedText;
}

export interface QuizAttemptSummary {
  id: number;
  levelName: string;
  topicId: string;
  difficulty: string;
  totalQuestions: number;
  correctCount: number;
  scorePercent: number;
  completedAtMillis: number;
}

export interface StudentProgressSnapshot {
  completedLessonIds: Set<string>;
  lastOpenedLessonId: string | null;
  quizAttempts: QuizAttemptSummary[];
  practiceEntryCount: number;
}

export function getCompletionPercent(completedCount: number, totalLessons: number): number {
  if (totalLessons <= 0) return 0;
  const clamped = Math.min(completedCount, totalLessons);
  return Math.trunc((clamped * 100) / totalLessons);
}

export function getAverageQuizScore(attempts: QuizAttemptSummary[]): number {
  if (attempts.length === 0) return 0;
  const sum = attempts.reduce((acc, a) => acc + a.scorePercent, 0);
  return Math.trunc(sum / attempts.length);
}

// --- Local-Only IndexedDB Entities (mirrors Android `StudentEntities.kt`) ---

export interface LocalStudentLessonProgress {
  lessonId: string;
  completed: boolean;
  lastOpenedAtMillis: number;
  completedAtMillis: number;
}

export interface LocalStudentQuizAttempt {
  id?: number;
  levelName: string;
  topicId: string;
  difficulty: string;
  totalQuestions: number;
  correctCount: number;
  scorePercent: number;
  completedAtMillis: number;
}

export interface LocalStudentPracticeEntry {
  id?: number;
  dateLabel: string;
  narration: string;
  entryTag: string;
  linesJson: string;
  totalAmountPaisa: number;
  createdAtMillis: number;
}

export type StudentNavTab = 'dashboard' | 'curriculum' | 'workshop' | 'quiz' | 'profile';
