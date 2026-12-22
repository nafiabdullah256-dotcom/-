import type { AppLanguage } from './strings';

export interface StudentStrings {
  // Navigation & Mode Switching
  navHome: string;
  navCurriculum: string;
  navWorkshop: string;
  navQuiz: string;
  navProfile: string;
  modeSectionTitle: string;
  modeBusinessTitle: string;
  modeBusinessSubtitle: string;
  modeStudentTitle: string;
  modeStudentSubtitle: string;
  modeActiveBadge: string;
  studentSubtitle: string;
  localOnlyBadge: string;
  localOnlyNote: string;
  // Dashboard Hub
  curriculumCardTitle: string;
  curriculumCardSubtitle: string;
  workshopCardTitle: string;
  workshopCardSubtitle: string;
  quizCardTitle: string;
  quizCardSubtitle: string;
  resumeLearningLabel: string;
  levelsHeading: string;
  classicModulesHeading: string;
  lessonsShort: string;
  lessonsCompletedSuffix: string;
  quizzesTakenLabel: string;
  avgScoreLabel: string;
  practiceVouchersLabel: string;
  guidedExercisesTitle: string;
  guidedExercisesSubtitle: string;
  // Curriculum & Lesson
  searchPlaceholder: string;
  allLevelsChip: string;
  allTiersChip: string;
  noLessonsFound: string;
  keyConceptsHeading: string;
  ruleFormulaHeading: string;
  workedExampleHeading: string;
  markCompleteLabel: string;
  completedLabel: string;
  prevLessonLabel: string;
  nextLessonLabel: string;
  copyStudyPromptLabel: string;
  studyPromptCopiedToast: string;
  studyPromptHint: string;
  minReadSuffix: string;
  bdDisclaimerTitle: string;
  backLabel: string;
  // Practice Exercises
  practiceScreenTitle: string;
  practiceScreenSubtitle: string;
  textbookExampleBadge: string;
  hintPrefix: string;
  showAnswerLabel: string;
  hideAnswerLabel: string;
  // Workshop
  workshopTitle: string;
  workshopIsolatedBadge: string;
  addLineLabel: string;
  removeLineLabel: string;
  selectAccountLabel: string;
  saveVoucherLabel: string;
  loadSampleCycleLabel: string;
  clearVouchersLabel: string;
  clearVouchersConfirmTitle: string;
  clearVouchersConfirmBody: string;
  deleteVoucherLabel: string;
  dateLabel: string;
  narrationLabel: string;
  narrationPlaceholder: string;
  debitLabel: string;
  creditLabel: string;
  balancedLabel: string;
  outOfBalanceLabel: string;
  savedVouchersHeading: string;
  noVouchersYet: string;
  ledgerSelectAccount: string;
  balanceCdLabel: string;
  noLedgerDataYet: string;
  trialBalanceBalanced: string;
  trialBalanceUnbalanced: string;
  trialBalanceDifferenceLabel: string;
  // Workshop Tools
  assetCostLabel: string;
  salvageValueLabel: string;
  usefulLifeYearsLabel: string;
  wdvRateLabel: string;
  accDepInputLabel: string;
  saleProceedsLabel: string;
  depreciationScheduleTitle: string;
  assetDisposalTitle: string;
  netBookValueLabel: string;
  gainOnDisposalLabel: string;
  lossOnDisposalLabel: string;
  breakEvenLabel: string;
  totalDepLabel: string;
  yearLabel: string;
  openingBvLabel: string;
  depAmountLabel: string;
  accDepLabel: string;
  closingBvLabel: string;
  loanCalcTitle: string;
  principalLabel: string;
  interestRateLabel: string;
  periodsYearsLabel: string;
  simpleInterestLabel: string;
  periodicPaymentLabel: string;
  totalPayableLabel: string;
  totalInterestLabel: string;
  capitalEquityTitle: string;
  openingCapitalLabel: string;
  additionalCapitalLabel: string;
  revenueLabel: string;
  expensesLabel: string;
  drawingsLabel: string;
  endingAssetsOptionalLabel: string;
  endingLiabilitiesOptionalLabel: string;
  netProfitLabel: string;
  netLossLabel: string;
  endingEquityLabel: string;
  equationBalancedLabel: string;
  equationUnbalancedLabel: string;
  statementsTitle: string;
  inventoryTitle: string;
  loadSampleInventoryLabel: string;
  addEventLabel: string;
  purchaseLabel: string;
  saleLabel: string;
  qtyLabel: string;
  unitCostLabel: string;
  eventLabelPlaceholder: string;
  cogsLabel: string;
  endingUnitsLabel: string;
  endingValueLabel: string;
  grossProfitLabel: string;
  workingCapitalLabel: string;
  // Quiz
  quizTitle: string;
  tabTakeQuiz: string;
  tabHistory: string;
  allTypesChip: string;
  startQuizLabel: string;
  questionProgressPrefix: string;
  checkAnswerLabel: string;
  nextQuestionLabel: string;
  finishQuizLabel: string;
  correctBadge: string;
  incorrectBadge: string;
  numericalPlaceholder: string;
  copyExplainPromptLabel: string;
  quizCompleteTitle: string;
  retakeQuizLabel: string;
  noQuizHistory: string;
  topicPerformanceHeading: string;
  recentAttemptsHeading: string;
  takeChapterQuizLabel: string;
  chapterQuizSectionTitle: string;
  chapterQuizNoQuestionsYet: string;
  chapterQuizModeBanner: string;
  switchToAllQuestionsLabel: string;
  questionCountHeading: string;
  limitedVerifiedNoticeTitle: string;
  noQuestionsMatchFilter: string;
  passStatusLabel: string;
  failStatusLabel: string;
  totalQuestionsLabel: string;
  correctAnswersLabel: string;
  incorrectAnswersLabel: string;
  obtainedMarksLabel: string;
  percentageLabel: string;
  reviewIncorrectHeading: string;
  allCorrectReviewMessage: string;
  yourAnswerLabel: string;
  correctAnswerLabel: string;
  explanationLabel: string;
  notAnsweredLabel: string;
  chapterPerformanceHeading: string;
  passMarkNotePrefix: string;
  guestLockNotice: string;
}

const BN_STUDENT_STRINGS: StudentStrings = {
  navHome: 'হোম',
  navCurriculum: 'পাঠ্যক্রম',
  navWorkshop: 'ওয়ার্কশপ',
  navQuiz: 'কুইজ',
  navProfile: 'প্রোফাইল',
  modeSectionTitle: 'অ্যাপ মোড নির্বাচন',
  modeBusinessTitle: 'ব্যবসা মোড',
  modeBusinessSubtitle: 'আয়-ব্যয়, বাকি, ইনভেন্টরি ও ক্লাউড সিঙ্ক',
  modeStudentTitle: 'ছাত্র মোড (শিক্ষা)',
  modeStudentSubtitle: 'HSC, Honours ও BBA — ৭৪টি পাঠ, ওয়ার্কশপ ও কুইজ',
  modeActiveBadge: 'সক্রিয়',
  studentSubtitle: 'হিসাববিজ্ঞান শিক্ষা ও অনুশীলন',
  localOnlyBadge: 'এই ডিভাইসে সংরক্ষিত',
  localOnlyNote:
    'ছাত্র মোডের পাঠ অগ্রগতি, কুইজ ইতিহাস ও অনুশীলন ভাউচার ব্যবসা মোড এবং ক্লাউড ফায়ারস্টোর থেকে সম্পূর্ণ আলাদা ও শুধু এই ডিভাইসে সংরক্ষিত থাকে।',
  curriculumCardTitle: '৬-স্তর পাঠ্যক্রম',
  curriculumCardSubtitle: 'HSC, Honours ও BBA — ৭৪টি বাংলা/ইংরেজি পাঠ',
  workshopCardTitle: 'প্র্যাকটিস ওয়ার্কশপ',
  workshopCardSubtitle: 'জাবেদা, খতিয়ান, রেওয়ামিল, অবচয়, ঋণ, বিবরণী ও FIFO',
  quizCardTitle: 'কুইজ ও মূল্যায়ন',
  quizCardSubtitle: 'MCQ, সত্য/মিথ্যা, গাণিতিক, জাবেদা ও রেওয়ামিল',
  resumeLearningLabel: 'পড়া চালিয়ে যান',
  levelsHeading: 'ধাপে ধাপে পাঠ্যক্রম (৬টি স্তর)',
  classicModulesHeading: 'দ্রুত রেফারেন্স মডিউল',
  lessonsShort: 'পাঠ',
  lessonsCompletedSuffix: 'পাঠ সম্পন্ন',
  quizzesTakenLabel: 'কুইজ',
  avgScoreLabel: 'গড় স্কোর',
  practiceVouchersLabel: 'ভাউচার',
  guidedExercisesTitle: 'সমাধানসহ অনুশীলন',
  guidedExercisesSubtitle: '৩টি বাস্তবমুখী পাঠ্যবইয়ের প্রশ্ন ও ইঙ্গিত',
  searchPlaceholder: 'বিষয় খুঁজুন (যেমন: অবচয়, FIFO, BRS)...',
  allLevelsChip: 'সব স্তর',
  allTiersChip: 'সব মান',
  noLessonsFound: 'কোনো পাঠ পাওয়া যায়নি। অন্য শব্দ দিয়ে খুঁজুন।',
  keyConceptsHeading: 'মূল ধারণা',
  ruleFormulaHeading: 'সূত্র / নিয়ম',
  workedExampleHeading: 'সমাধানসহ উদাহরণ (৳)',
  markCompleteLabel: 'সম্পন্ন হিসেবে চিহ্নিত করুন',
  completedLabel: 'সম্পন্ন ✓',
  prevLessonLabel: 'আগের পাঠ',
  nextLessonLabel: 'পরের পাঠ',
  copyStudyPromptLabel: 'স্টাডি প্রম্পট কপি করুন',
  studyPromptCopiedToast: 'স্টাডি প্রম্পট ক্লিপবোর্ডে কপি হয়েছে।',
  studyPromptHint: 'লাইভ টিউটর যুক্ত না হওয়া পর্যন্ত এই প্রম্পট কপি করে নিজের মতো অনুশীলন বা রেফারেন্স হিসেবে ব্যবহার করুন।',
  minReadSuffix: 'মিনিট',
  bdDisclaimerTitle: 'বাংলাদেশ শিক্ষামূলক নোট',
  backLabel: 'ফিরে যান',
  practiceScreenTitle: 'সমাধানসহ অনুশীলন',
  practiceScreenSubtitle: 'HSC ও BBA শিক্ষার্থীদের জন্য ধাপে ধাপে ইঙ্গিতসহ বাস্তবমুখী হিসাব প্রশ্ন।',
  textbookExampleBadge: 'পাঠ্যবই উদাহরণ',
  hintPrefix: 'ইঙ্গিত:',
  showAnswerLabel: 'সমাধান দেখুন',
  hideAnswerLabel: 'সমাধান লুকান',
  workshopTitle: 'প্র্যাকটিক্যাল অ্যাকাউন্টিং ওয়ার্কশপ',
  workshopIsolatedBadge: 'শিক্ষামূলক অনুশীলন • ব্যবসা মোড থেকে সম্পূর্ণ আলাদা',
  addLineLabel: '+ সারি যোগ করুন',
  removeLineLabel: 'সারি মুছুন',
  selectAccountLabel: 'হিসাব নির্বাচন করুন',
  saveVoucherLabel: 'জাবেদা সংরক্ষণ ও পোস্ট',
  loadSampleCycleLabel: 'নমুনা ব্যবসা চক্র লোড',
  clearVouchersLabel: 'সব মুছুন',
  clearVouchersConfirmTitle: 'সব অনুশীলন ভাউচার মুছবেন?',
  clearVouchersConfirmBody: 'এটি কেবল ছাত্র মোডের অনুশীলন ভাউচার মুছে ফেলবে। ব্যবসা মোডের কোনো তথ্য প্রভাবিত হবে না।',
  deleteVoucherLabel: 'ভাউচার মুছুন',
  dateLabel: 'তারিখ',
  narrationLabel: 'ব্যাখ্যা (Narration)',
  narrationPlaceholder: 'যেমন: নগদে আসবাবপত্র ক্রয়',
  debitLabel: 'ডেবিট (৳)',
  creditLabel: 'ক্রেডিট (৳)',
  balancedLabel: 'সমান (Balanced)',
  outOfBalanceLabel: 'সমান নয়',
  savedVouchersHeading: 'সংরক্ষিত অনুশীলন ভাউচার',
  noVouchersYet: 'এখনো কোনো অনুশীলন ভাউচার নেই। নতুন জাবেদা দিন অথবা নমুনা ব্যবসা চক্র লোড করুন।',
  ledgerSelectAccount: 'খতিয়ান হিসাব নির্বাচন করুন',
  balanceCdLabel: 'সমাপনী ব্যালেন্স c/d',
  noLedgerDataYet: 'খতিয়ান দেখার জন্য প্রথমে জাবেদা ট্যাবে ভাউচার যোগ করুন অথবা নমুনা চক্র লোড করুন।',
  trialBalanceBalanced: 'রেওয়ামিল মিলেছে ✓ (Dr = Cr)',
  trialBalanceUnbalanced: 'রেওয়ামিল মেলেনি!',
  trialBalanceDifferenceLabel: 'পার্থক্য',
  assetCostLabel: 'সম্পদের ক্রয়মূল্য (৳)',
  salvageValueLabel: 'ভগ্নাবশেষ মূল্য (৳)',
  usefulLifeYearsLabel: 'আয়ুষ্কাল (বছর)',
  wdvRateLabel: 'অবচয়ের হার (%)',
  accDepInputLabel: 'পুঞ্জীভূত অবচয় (৳)',
  saleProceedsLabel: 'বিক্রয়মূল্য (৳)',
  depreciationScheduleTitle: 'অবচয় তফসিল (SLM / WDV)',
  assetDisposalTitle: 'স্থায়ী সম্পদ বিক্রয় (Disposal)',
  netBookValueLabel: 'নিট বইমূল্য (NBV)',
  gainOnDisposalLabel: 'বিক্রয় লাভ',
  lossOnDisposalLabel: 'বিক্রয় ক্ষতি',
  breakEvenLabel: 'লাভ-ক্ষতি শূন্য (Break-even)',
  totalDepLabel: 'মোট অবচয়',
  yearLabel: 'বছর',
  openingBvLabel: 'প্রারম্ভিক বইমূল্য',
  depAmountLabel: 'অবচয়',
  accDepLabel: 'পুঞ্জীভূত অবচয়',
  closingBvLabel: 'সমাপনী বইমূল্য',
  loanCalcTitle: 'ঋণ ও কিস্তি তফসিল',
  principalLabel: 'আসল ঋণ (৳)',
  interestRateLabel: 'বার্ষিক সুদের হার (%)',
  periodsYearsLabel: 'মেয়াদ (বছর)',
  simpleInterestLabel: 'মোট সরল সুদ',
  periodicPaymentLabel: 'বার্ষিক সমান কিস্তি',
  totalPayableLabel: 'মোট পরিশোধযোগ্য',
  totalInterestLabel: 'মোট কিস্তি সুদ',
  capitalEquityTitle: 'মালিকানা স্বত্ব ও হিসাব সমীকরণ',
  openingCapitalLabel: 'প্রারম্ভিক মূলধন (৳)',
  additionalCapitalLabel: 'অতিরিক্ত মূলধন (৳)',
  revenueLabel: 'মোট আয় (৳)',
  expensesLabel: 'মোট ব্যয় (৳)',
  drawingsLabel: 'উত্তোলন (৳)',
  endingAssetsOptionalLabel: 'সমাপনী সম্পদ (ঐচ্ছিক যাচাই)',
  endingLiabilitiesOptionalLabel: 'সমাপনী দায় (ঐচ্ছিক যাচাই)',
  netProfitLabel: 'নিট মুনাফা',
  netLossLabel: 'নিট ক্ষতি',
  endingEquityLabel: 'সমাপনী মালিকানা স্বত্ব',
  equationBalancedLabel: 'হিসাব সমীকরণ মিলেছে (A − L = E)',
  equationUnbalancedLabel: 'হিসাব সমীকরণ মেলেনি!',
  statementsTitle: 'আর্থিক বিবরণী ও অনুপাত',
  inventoryTitle: 'মজুদ মূল্যায়ন (FIFO ও ভারযুক্ত গড়)',
  loadSampleInventoryLabel: 'নমুনা মজুদ লোড',
  addEventLabel: 'ঘটনা যোগ করুন',
  purchaseLabel: 'ক্রয়',
  saleLabel: 'বিক্রয়',
  qtyLabel: 'পরিমাণ (একক)',
  unitCostLabel: 'একক মূল্য (৳)',
  eventLabelPlaceholder: 'যেমন: 05 Feb Purchase',
  cogsLabel: 'বিক্রীত পণ্যের ব্যয় (COGS)',
  endingUnitsLabel: 'সমাপনী একক',
  endingValueLabel: 'সমাপনী মজুদ মূল্য',
  grossProfitLabel: 'মোট মুনাফা',
  workingCapitalLabel: 'কার্যকরী মূলধন',
  quizTitle: 'কুইজ ও মূল্যায়ন কেন্দ্র',
  tabTakeQuiz: 'কুইজ দিন',
  tabHistory: 'ফলাফল ও অগ্রগতি',
  allTypesChip: 'সব ধরন',
  startQuizLabel: 'কুইজ শুরু করুন',
  questionProgressPrefix: 'প্রশ্ন',
  checkAnswerLabel: 'উত্তর যাচাই করুন',
  nextQuestionLabel: 'পরবর্তী প্রশ্ন',
  finishQuizLabel: 'ফলাফল দেখুন',
  correctBadge: 'সঠিক!',
  incorrectBadge: 'ভুল হয়েছে',
  numericalPlaceholder: 'উত্তর লিখুন (টাকা বা একক)',
  copyExplainPromptLabel: 'ব্যাখ্যার প্রম্পট কপি করুন',
  quizCompleteTitle: 'কুইজ সম্পন্ন হয়েছে!',
  retakeQuizLabel: 'আবার চেষ্টা করুন',
  noQuizHistory: 'এখনো কোনো কুইজ সম্পন্ন করা হয়নি।',
  topicPerformanceHeading: 'স্তরভিত্তিক দক্ষতা',
  recentAttemptsHeading: 'সাম্প্রতিক কুইজ ইতিহাস',
  takeChapterQuizLabel: 'অধ্যায়ের কুইজ দিন',
  chapterQuizSectionTitle: 'অধ্যায়ভিত্তিক মূল্যায়ন',
  chapterQuizNoQuestionsYet: 'এই অধ্যায়ের জন্য এখনো যাচাইকৃত প্রশ্ন যুক্ত করা হয়নি।',
  chapterQuizModeBanner: 'অধ্যায়ভিত্তিক কুইজ',
  switchToAllQuestionsLabel: 'সব প্রশ্ন',
  questionCountHeading: 'প্রশ্নের সংখ্যা',
  limitedVerifiedNoticeTitle: 'শুধু যাচাইকৃত প্রশ্নই দেখানো হচ্ছে',
  noQuestionsMatchFilter: 'নির্বাচিত ফিল্টারে কোনো যাচাইকৃত প্রশ্ন নেই। অন্য ফিল্টার বেছে নিন।',
  passStatusLabel: 'উত্তীর্ণ (Pass)',
  failStatusLabel: 'অনুত্তীর্ণ (Fail)',
  totalQuestionsLabel: 'মোট প্রশ্ন',
  correctAnswersLabel: 'সঠিক উত্তর',
  incorrectAnswersLabel: 'ভুল উত্তর',
  obtainedMarksLabel: 'প্রাপ্ত নম্বর',
  percentageLabel: 'শতকরা স্কোর',
  reviewIncorrectHeading: 'ভুল উত্তরের পর্যালোচনা ও ব্যাখ্যা',
  allCorrectReviewMessage: 'অভিনন্দন! সব প্রশ্নের উত্তর সঠিক হয়েছে।',
  yourAnswerLabel: 'আপনার উত্তর',
  correctAnswerLabel: 'সঠিক উত্তর',
  explanationLabel: 'ব্যাখ্যা',
  notAnsweredLabel: 'উত্তর দেওয়া হয়নি',
  chapterPerformanceHeading: 'অধ্যায়ভিত্তিক কুইজ ইতিহাস',
  passMarkNotePrefix: 'পাসের মান:',
  guestLockNotice: 'গেস্ট মাইগ্রেশন চলাকালীন ছাত্র মোডে নতুন পরিবর্তন সাময়িকভাবে বন্ধ আছে।',
};

const EN_STUDENT_STRINGS: StudentStrings = {
  navHome: 'Home',
  navCurriculum: 'Curriculum',
  navWorkshop: 'Workshop',
  navQuiz: 'Quiz',
  navProfile: 'Profile',
  modeSectionTitle: 'App Mode',
  modeBusinessTitle: 'Business Mode',
  modeBusinessSubtitle: 'Cashbook, dues, inventory & cloud sync',
  modeStudentTitle: 'Student Mode (Learning)',
  modeStudentSubtitle: 'HSC, Honours & BBA — 74 lessons, workshop & quiz',
  modeActiveBadge: 'Active',
  studentSubtitle: 'Accounting Learning & Practice',
  localOnlyBadge: 'Saved on this device',
  localOnlyNote:
    'Student lesson progress, quiz history, and practice vouchers stay strictly isolated from Business Mode and Cloud Firestore — saved locally on this device.',
  curriculumCardTitle: '6-Level Curriculum',
  curriculumCardSubtitle: 'HSC, Honours & BBA — 74 bilingual lessons',
  workshopCardTitle: 'Practical Workshop',
  workshopCardSubtitle: 'Journal, Ledger, TB, Dep., Loans, Statements & FIFO',
  quizCardTitle: 'Quiz & Assessment',
  quizCardSubtitle: 'MCQ, True/False, Numerical, Journal & TB drills',
  resumeLearningLabel: 'Resume Learning',
  levelsHeading: 'Progressive Curriculum (6 Levels)',
  classicModulesHeading: 'Quick-Reference Modules',
  lessonsShort: 'lessons',
  lessonsCompletedSuffix: 'lessons completed',
  quizzesTakenLabel: 'Quizzes',
  avgScoreLabel: 'Avg Score',
  practiceVouchersLabel: 'Vouchers',
  guidedExercisesTitle: 'Practice Exercises',
  guidedExercisesSubtitle: '3 guided textbook problems with hints & solutions',
  searchPlaceholder: 'Search topics (e.g., Depreciation, FIFO, BRS)...',
  allLevelsChip: 'All Levels',
  allTiersChip: 'All Tiers',
  noLessonsFound: 'No lessons match your filter. Try another keyword.',
  keyConceptsHeading: 'Key Concepts',
  ruleFormulaHeading: 'Formula / Accounting Rule',
  workedExampleHeading: 'Worked Example (৳)',
  markCompleteLabel: 'Mark Lesson Complete',
  completedLabel: 'Completed ✓',
  prevLessonLabel: 'Previous',
  nextLessonLabel: 'Next Lesson',
  copyStudyPromptLabel: 'Copy Study Prompt',
  studyPromptCopiedToast: 'Study prompt copied to clipboard.',
  studyPromptHint: 'Copy this structured prompt for self-study or your preferred tutor tool.',
  minReadSuffix: 'min',
  bdDisclaimerTitle: 'Bangladesh Educational Note',
  backLabel: 'Back',
  practiceScreenTitle: 'Guided Practice Exercises',
  practiceScreenSubtitle: 'Worked HSC & BBA accounting problems with hints and toggleable solutions.',
  textbookExampleBadge: 'Textbook Example',
  hintPrefix: 'Hint:',
  showAnswerLabel: 'Show Answer',
  hideAnswerLabel: 'Hide Answer',
  workshopTitle: 'Practical Accounting Workshop',
  workshopIsolatedBadge: 'Educational Practice • Isolated from Business Mode',
  addLineLabel: '+ Add Line',
  removeLineLabel: 'Remove line',
  selectAccountLabel: 'Select account',
  saveVoucherLabel: 'Validate & Post Voucher',
  loadSampleCycleLabel: 'Load Sample Cycle',
  clearVouchersLabel: 'Clear All',
  clearVouchersConfirmTitle: 'Clear all practice vouchers?',
  clearVouchersConfirmBody: 'This only clears Student Mode practice vouchers. Business Mode data is untouched.',
  deleteVoucherLabel: 'Delete voucher',
  dateLabel: 'Date',
  narrationLabel: 'Narration',
  narrationPlaceholder: 'e.g., Purchased furniture for cash',
  debitLabel: 'Debit (৳)',
  creditLabel: 'Credit (৳)',
  balancedLabel: 'Balanced (Dr = Cr)',
  outOfBalanceLabel: 'Out of Balance',
  savedVouchersHeading: 'Saved Practice Vouchers',
  noVouchersYet: 'No practice vouchers yet. Create a journal entry above or load the sample cycle.',
  ledgerSelectAccount: 'Select Ledger Account',
  balanceCdLabel: 'Closing Balance c/d',
  noLedgerDataYet: 'Add journal vouchers or load the sample cycle first to view T-account ledgers.',
  trialBalanceBalanced: 'Trial Balance Agreed ✓ (Dr = Cr)',
  trialBalanceUnbalanced: 'Trial Balance Disagrees!',
  trialBalanceDifferenceLabel: 'Difference',
  assetCostLabel: 'Asset Cost (৳)',
  salvageValueLabel: 'Salvage Value (৳)',
  usefulLifeYearsLabel: 'Useful Life (years)',
  wdvRateLabel: 'Depreciation Rate (%)',
  accDepInputLabel: 'Accumulated Depreciation (৳)',
  saleProceedsLabel: 'Sale Proceeds (৳)',
  depreciationScheduleTitle: 'Depreciation Schedule (SLM / WDV)',
  assetDisposalTitle: 'Fixed Asset Disposal',
  netBookValueLabel: 'Net Book Value (NBV)',
  gainOnDisposalLabel: 'Gain on Disposal',
  lossOnDisposalLabel: 'Loss on Disposal',
  breakEvenLabel: 'Break-even (৳ 0)',
  totalDepLabel: 'Total Depreciation',
  yearLabel: 'Year',
  openingBvLabel: 'Opening BV',
  depAmountLabel: 'Depreciation',
  accDepLabel: 'Acc. Dep.',
  closingBvLabel: 'Closing BV',
  loanCalcTitle: 'Loan & Amortization Schedule',
  principalLabel: 'Principal (৳)',
  interestRateLabel: 'Annual Rate (%)',
  periodsYearsLabel: 'Term (years)',
  simpleInterestLabel: 'Total Simple Interest',
  periodicPaymentLabel: 'Annual Payment',
  totalPayableLabel: 'Total Payable',
  totalInterestLabel: 'Total Schedule Interest',
  capitalEquityTitle: "Owner's Equity & Equation Check",
  openingCapitalLabel: 'Opening Capital (৳)',
  additionalCapitalLabel: 'Additional Capital (৳)',
  revenueLabel: 'Revenue (৳)',
  expensesLabel: 'Expenses (৳)',
  drawingsLabel: 'Drawings (৳)',
  endingAssetsOptionalLabel: 'Ending Assets (optional check)',
  endingLiabilitiesOptionalLabel: 'Ending Liabilities (optional check)',
  netProfitLabel: 'Net Profit',
  netLossLabel: 'Net Loss',
  endingEquityLabel: 'Ending Equity',
  equationBalancedLabel: 'Equation balanced (A − L = E)',
  equationUnbalancedLabel: 'Equation out of balance!',
  statementsTitle: 'Financial Statements & Ratios',
  inventoryTitle: 'Inventory Valuation (FIFO & Weighted Average)',
  loadSampleInventoryLabel: 'Load Sample Inventory',
  addEventLabel: 'Add Event',
  purchaseLabel: 'Purchase',
  saleLabel: 'Sale',
  qtyLabel: 'Quantity (units)',
  unitCostLabel: 'Unit Cost (৳)',
  eventLabelPlaceholder: 'e.g., 05 Feb Purchase',
  cogsLabel: 'Cost of Goods Sold (COGS)',
  endingUnitsLabel: 'Ending Units',
  endingValueLabel: 'Ending Inventory Value',
  grossProfitLabel: 'Gross Profit',
  workingCapitalLabel: 'Working Capital',
  quizTitle: 'Quiz & Assessment Center',
  tabTakeQuiz: 'Take Quiz',
  tabHistory: 'Progress & History',
  allTypesChip: 'All Types',
  startQuizLabel: 'Start Quiz',
  questionProgressPrefix: 'Question',
  checkAnswerLabel: 'Check Answer',
  nextQuestionLabel: 'Next Question',
  finishQuizLabel: 'Finish & Save',
  correctBadge: 'Correct!',
  incorrectBadge: 'Not quite right',
  numericalPlaceholder: 'Enter number (৳ or units)',
  copyExplainPromptLabel: 'Copy Explanation Prompt',
  quizCompleteTitle: 'Quiz Complete!',
  retakeQuizLabel: 'Retake Quiz',
  noQuizHistory: 'No quiz attempts recorded yet.',
  topicPerformanceHeading: 'Level-Wise Accuracy',
  recentAttemptsHeading: 'Recent Quiz History',
  takeChapterQuizLabel: 'Take Chapter Quiz',
  chapterQuizSectionTitle: 'Chapter Quiz',
  chapterQuizNoQuestionsYet: 'No verified questions are available for this chapter yet.',
  chapterQuizModeBanner: 'Chapter Quiz',
  switchToAllQuestionsLabel: 'All Questions',
  questionCountHeading: 'Number of Questions',
  limitedVerifiedNoticeTitle: 'Showing verified chapter questions only',
  noQuestionsMatchFilter: 'No verified questions match the selected filters.',
  passStatusLabel: 'Pass',
  failStatusLabel: 'Fail',
  totalQuestionsLabel: 'Total Questions',
  correctAnswersLabel: 'Correct Answers',
  incorrectAnswersLabel: 'Incorrect Answers',
  obtainedMarksLabel: 'Obtained Marks',
  percentageLabel: 'Score (%)',
  reviewIncorrectHeading: 'Review Incorrect Answers',
  allCorrectReviewMessage: 'Excellent! You answered every question correctly.',
  yourAnswerLabel: 'Your Answer',
  correctAnswerLabel: 'Correct Answer',
  explanationLabel: 'Explanation',
  notAnsweredLabel: 'Not answered',
  chapterPerformanceHeading: 'Chapter-Wise Quiz Progress',
  passMarkNotePrefix: 'Pass mark:',
  guestLockNotice: 'Student Mode edits are temporarily locked while guest migration is in progress.',
};

export const STUDENT_STRINGS: Record<AppLanguage, StudentStrings> = {
  bn: BN_STUDENT_STRINGS,
  en: EN_STUDENT_STRINGS,
};
