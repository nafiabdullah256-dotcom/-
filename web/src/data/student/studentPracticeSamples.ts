import type {
  PracticeExerciseSample,
  StudentModuleItem,
} from '../../types/student';

/**
 * Classic quick-reference Student Mode modules & 3 guided textbook exercises.
 * Mirrors Android `SampleData.studentModules` and `SampleData.practiceExercises`.
 */
export const STUDENT_CLASSIC_MODULES: readonly StudentModuleItem[] = [
  {
    id: 'DEBIT_CREDIT',
    title: { bn: 'ডেবিট ও ক্রেডিট', en: 'Debit & Credit' },
    subtitle: {
      bn: 'সম্পদ, দায়, মালিকানা স্বত্ব, আয় ও ব্যয়ের নিয়ম',
      en: 'Rules for Assets, Liabilities, Equity, Income & Expense',
    },
    lessonCount: { bn: '৪ / ৪ পাঠ', en: '4 / 4 lessons' },
    progressFraction: 1.0,
    progressPercentLabel: { bn: '১০০%', en: '100%' },
  },
  {
    id: 'JOURNAL_ENTRIES',
    title: { bn: 'জাবেদা দাখিলা', en: 'Journal Entries' },
    subtitle: {
      bn: 'তারিখ অনুযায়ী লেনদেন লিপিবদ্ধ করার ছক',
      en: 'Chronological double-entry recording examples',
    },
    lessonCount: { bn: '৩ / ৪ পাঠ', en: '3 / 4 lessons' },
    progressFraction: 0.75,
    progressPercentLabel: { bn: '৭৫%', en: '75%' },
  },
  {
    id: 'LEDGER',
    title: { bn: 'খতিয়ান', en: 'Ledger' },
    subtitle: {
      bn: 'হিসাবের শ্রেণিবিন্যাস ও T-ছক উদাহরণ',
      en: 'Account classification and T-account layout',
    },
    lessonCount: { bn: '৩ / ৪ পাঠ', en: '3 / 4 lessons' },
    progressFraction: 0.75,
    progressPercentLabel: { bn: '৭৫%', en: '75%' },
  },
  {
    id: 'TRIAL_BALANCE',
    title: { bn: 'রেওয়ামিল', en: 'Trial Balance' },
    subtitle: {
      bn: 'গাণিতিক শুদ্ধতা যাচাইয়ের নমুনা ছক',
      en: 'Sample debit & credit balance verification sheet',
    },
    lessonCount: { bn: '২ / ৪ পাঠ', en: '2 / 4 lessons' },
    progressFraction: 0.5,
    progressPercentLabel: { bn: '৫০%', en: '50%' },
  },
  {
    id: 'PRACTICE_EXERCISES',
    title: { bn: 'অনুশীলন', en: 'Practice Exercises' },
    subtitle: {
      bn: 'সমাধানসহ বাস্তবমুখী হিসাববিজ্ঞান প্রশ্ন',
      en: 'Guided HSC & BBA accounting practice sets',
    },
    lessonCount: { bn: '১ / ৪ সেট', en: '1 / 4 sets' },
    progressFraction: 0.25,
    progressPercentLabel: { bn: '২৫%', en: '25%' },
  },
] as const;

export const STUDENT_PRACTICE_EXERCISES: readonly PracticeExerciseSample[] = [
  {
    id: 'ex_1',
    topicTag: { bn: 'জাবেদা', en: 'Journal' },
    difficulty: { bn: 'সহজ', en: 'Easy' },
    question: {
      bn: 'ব্যবসায়ের জন্য নগদ ৳ ২০,০০০ মূল্যের একটি অফিস কম্পিউটার ক্রয় করা হলো। জাবেদা দাখিলা কী হবে?',
      en: 'An office computer worth ৳ 20,000 was purchased for cash. What is the journal entry?',
    },
    hint: {
      bn: 'কম্পিউটার একটি সম্পদ এবং নগদ টাকাও একটি সম্পদ।',
      en: 'Both Office Equipment and Cash are asset accounts.',
    },
    solutionTitle: {
      bn: 'ডেবিট: অফিস সরঞ্জাম • ক্রেডিট: নগদান',
      en: 'Dr: Office Equipment • Cr: Cash',
    },
    solutionDetail: {
      bn: 'অফিস সরঞ্জাম হিসাব ডেবিট — ৳ ২০,০০০\nনগদান হিসাব ক্রেডিট — ৳ ২০,০০০',
      en: 'Office Equipment A/C Dr. — ৳ 20,000\nTo Cash A/C Cr. — ৳ 20,000',
    },
  },
  {
    id: 'ex_2',
    topicTag: { bn: 'ডেবিট ও ক্রেডিট', en: 'Debit & Credit' },
    difficulty: { bn: 'মাঝারি', en: 'Medium' },
    question: {
      bn: 'করিমের নিকট বাকিতে ৳ ১২,৫০০ টাকার পণ্য বিক্রয় করা হলো। কোন হিসাবটি ডেবিট হবে?',
      en: 'Goods worth ৳ 12,500 were sold to Karim on credit. Which account is debited?',
    },
    hint: {
      bn: 'বাকিতে বিক্রয় করলে প্রাপ্য হিসাব (সম্পদ) বৃদ্ধি পায়।',
      en: 'Selling on credit increases Accounts Receivable (an asset).',
    },
    solutionTitle: {
      bn: 'প্রাপ্য হিসাব (করিম) ডেবিট হবে',
      en: 'Accounts Receivable (Karim) is Debited',
    },
    solutionDetail: {
      bn: 'প্রাপ্য হিসাব (করিম) ডেবিট — ৳ ১২,৫০০\nবিক্রয় হিসাব ক্রেডিট — ৳ ১২,৫০০',
      en: 'Accounts Receivable (Karim) Dr. — ৳ 12,500\nTo Sales Revenue A/C Cr. — ৳ 12,500',
    },
  },
  {
    id: 'ex_3',
    topicTag: { bn: 'রেওয়ামিল', en: 'Trial Balance' },
    difficulty: { bn: 'সহজ', en: 'Easy' },
    question: {
      bn: '‘বেতন খরচ’ এবং ‘ব্যাংক ঋণ’ রেওয়ামিলের কোন দিকে বসবে?',
      en: "On which side of a Trial Balance do 'Salary Expense' and 'Bank Loan' appear?",
    },
    hint: {
      bn: 'সকল খরচ ডেবিট উদ্বৃত্ত এবং সকল দায় ক্রেডিট উদ্বৃত্ত দেখায়।',
      en: 'Expenses carry debit balances; liabilities carry credit balances.',
    },
    solutionTitle: {
      bn: 'বেতন খরচ: ডেবিট • ব্যাংক ঋণ: ক্রেডিট',
      en: 'Salary: Debit • Bank Loan: Credit',
    },
    solutionDetail: {
      bn: '• বেতন খরচ → ডেবিট কলাম (ব্যয়)\n• ব্যাংক ঋণ → ক্রেডিট কলাম (দায়)',
      en: '• Salary Expense → Debit column (Expense)\n• Bank Loan → Credit column (Liability)',
    },
  },
] as const;
