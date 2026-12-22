import type { AppLanguage } from './strings';

export interface AiStrings {
  // Entry & Navigation
  openAssistantLabel: string;
  businessAssistantTitle: string;
  studentTutorTitle: string;
  businessModeBadge: string;
  studentModeBadge: string;
  backLabel: string;
  historyLabel: string;
  newChatLabel: string;
  deleteChatLabel: string;
  closeLabel: string;
  // Conversations Drawer
  conversationsHeading: string;
  noConversationsYet: string;
  untitledConversation: string;
  deleteConversationTitle: string;
  deleteConversationBody: string;
  deleteConfirmLabel: string;
  cancelLabel: string;
  clearedToast: string;
  messageCountSuffix: string;
  // Context & Explicit Consent
  studentContextLabel: string;
  contextBlockedMismatchLabel: string;
  contextOffLabel: string;
  contextSelectedPrefix: string;
  contextManageLabel: string;
  contextPanelTitle: string;
  contextPanelNote: string;
  ctxOverviewLabel: string;
  ctxMonthlyTrendLabel: string;
  ctxPartiesAndDuesLabel: string;
  ctxInventoryLabel: string;
  ctxCategoriesAndRecentLabel: string;
  readOnlySafetyNote: string;
  topicContextPrefix: string;
  clearTopicContextLabel: string;
  // Guest Mode & Backend Setup Notices
  guestNoticeTitle: string;
  guestNoticeBody: string;
  guestSignInAction: string;
  serverNotConfiguredTitle: string;
  serverNotConfiguredBody: string;
  // Empty State & Starter Prompts
  businessWelcomeTitle: string;
  businessWelcomeBody: string;
  studentWelcomeTitle: string;
  studentWelcomeBody: string;
  starterPromptsHeading: string;
  businessPrompts: readonly string[];
  studentPrompts: readonly string[];
  // Input & Chat Status
  inputPlaceholderBusiness: string;
  inputPlaceholderStudent: string;
  sendLabel: string;
  stopLabel: string;
  thinkingLabel: string;
  streamingLabel: string;
  youLabel: string;
  assistantLabel: string;
  retryAction: string;
  historyLimitNote: string;
  charLimitError: string;
  // Errors
  errorOffline: string;
  errorTimeout: string;
  errorQuotaExceeded: string;
  errorAuthRequired: string;
  errorPermissionDenied: string;
  errorServerNotConfigured: string;
  errorEmptyResponse: string;
  errorGeneric: string;
}

const BENGALI_AI_STRINGS: AiStrings = {
  openAssistantLabel: 'AI সহায়ক',
  businessAssistantTitle: 'AI হিসাব সহায়ক',
  studentTutorTitle: 'AI হিসাব টিউটর',
  businessModeBadge: 'ব্যবসা মোড',
  studentModeBadge: 'শিক্ষার্থী মোড',
  backLabel: 'ফিরে যান',
  historyLabel: 'ইতিহাস',
  newChatLabel: 'নতুন চ্যাট',
  deleteChatLabel: 'মুছুন',
  closeLabel: 'বন্ধ',
  conversationsHeading: 'কথোপকথনের ইতিহাস',
  noConversationsYet: 'এই মোডে এখনো কোনো সংরক্ষিত কথোপকথন নেই।',
  untitledConversation: 'নতুন কথোপকথন',
  deleteConversationTitle: 'এই কথোপকথন মুছবেন?',
  deleteConversationBody:
    'এই চ্যাটের সব বার্তা স্থায়ীভাবে মুছে যাবে। আপনার আসল হিসাব, লেনদেন বা পাঠের অগ্রগতি সম্পূর্ণ নিরাপদ থাকবে।',
  deleteConfirmLabel: 'মুছে ফেলুন',
  cancelLabel: 'বাতিল',
  clearedToast: 'কথোপকথন মুছে ফেলা হয়েছে।',
  messageCountSuffix: 'বার্তা',
  studentContextLabel: 'টিউটর মোড — কোনো ব্যবসায়িক তথ্য ব্যবহৃত হচ্ছে না',
  contextBlockedMismatchLabel: 'ভিন্ন অ্যাকাউন্ট — নিরাপত্তার জন্য ব্যবসায়িক তথ্য বন্ধ রাখা হয়েছে',
  contextOffLabel: 'কোনো ব্যক্তিগত ব্যবসায়িক তথ্য সংযুক্ত নেই (ঐচ্ছিক)',
  contextSelectedPrefix: 'অনুমোদিত তথ্য সংযুক্ত',
  contextManageLabel: 'তথ্য নির্বাচন',
  contextPanelTitle: 'কোন তথ্য AI-এর সাথে শেয়ার করবেন?',
  contextPanelNote:
    'আপনি স্পষ্টভাবে নির্বাচন না করা পর্যন্ত কোনো ব্যবসায়িক হিসাব সার্ভারে পাঠানো হবে না। ফোন নম্বর, ইমেইল বা UID কখনো পাঠানো হয় না।',
  ctxOverviewLabel: 'আর্থিক সারসংক্ষেপ (আয়, ব্যয়, COGS, লাভ/ক্ষতি, ক্যাশ ফ্লো)',
  ctxMonthlyTrendLabel: 'চলতি মাসের দৈনিক প্রবণতা',
  ctxPartiesAndDuesLabel: 'বকেয়া পাওনা ও দেনা (শীর্ষ ৫টি নাম ও পরিমাণ)',
  ctxInventoryLabel: 'স্টক মূল্য ও লো-স্টক সতর্কতা',
  ctxCategoriesAndRecentLabel: 'ক্যাটাগরি ও সাম্প্রতিক ১০টি লেনদেন',
  readOnlySafetyNote: 'AI শুধু পড়ার জন্য — স্বয়ংক্রিয়ভাবে কোনো লেনদেন তৈরি বা পরিবর্তন করবে না।',
  topicContextPrefix: 'বিষয় প্রসঙ্গ',
  clearTopicContextLabel: 'সরান',
  guestNoticeTitle: 'গেস্ট মোড সীমাবদ্ধতা',
  guestNoticeBody:
    'নিরাপত্তার জন্য লাইভ AI সহায়ক সাধারণত Google সাইন-ইনকৃত ব্যবহারকারীদের জন্য সক্রিয় থাকে। গেস্ট মোডে আপনি অফলাইনে সব হিসাব, পাঠ ও অনুশীলন ব্যবহার এবং "Copy Study Prompt" ব্যবহার করতে পারবেন।',
  guestSignInAction: 'Google দিয়ে সাইন-ইন করুন',
  serverNotConfiguredTitle: 'AI সার্ভার এখনো কনফিগার করা হয়নি',
  serverNotConfiguredBody:
    'ক্লায়েন্ট কোডে কোনো API key রাখা হয় না। লাইভ উত্তর পেতে `web/server/aiServer.mjs` বা আপনার হোস্টিং ব্যাকএন্ডে `GEMINI_API_KEY` এবং `FIREBASE_WEB_API_KEY` সেট করুন।',
  businessWelcomeTitle: 'আসসালামু আলাইকুম! আমি হিসাব বন্ধু',
  businessWelcomeBody:
    'আয়, ব্যয়, লাভ-ক্ষতি, ক্যাশ ফ্লো, দেনাদার-পাওনাদার, অবচয়, ঋণ বা ইনভেন্টরি নিয়ে বাংলা বা ইংরেজিতে যেকোনো প্রশ্ন করুন।',
  studentWelcomeTitle: 'স্বাগতম! আপনার AI হিসাববিজ্ঞান টিউটর',
  studentWelcomeBody:
    'ডেবিট-ক্রেডিট, জাবেদা, খতিয়ান, রেওয়ামিল, আর্থিক বিবরণী বুঝতে বা ভুল ধরতে ধাপে ধাপে সহায়তা নিন।',
  starterPromptsHeading: 'দ্রুত শুরু করুন',
  businessPrompts: [
    'আমার বর্তমান লাভ-ক্ষতি ও আর্থিক অবস্থা বিশ্লেষণ করুন',
    'কাস্টমারের কাছে সবচেয়ে বেশি কত টাকা পাওনা আছে?',
    'নগদ প্রবাহ (Cash Flow) ও হিসাবের লাভের পার্থক্য বোঝান',
    'ব্যবসার খরচ কমানোর বাস্তবসম্মত কিছু পরামর্শ দিন',
  ],
  studentPrompts: [
    'ডেবিট ও ক্রেডিটের সহজ নিয়ম ও হিসাব সমীকরণ বোঝান',
    'সরলরৈখিক (SLM) ও WDV অবচয়ের পার্থক্য উদাহরণসহ দেখান',
    'বিক্রীত পণ্যের ব্যয় (COGS), নিট মুনাফা ও ক্যাশ ফ্লোর পার্থক্য বোঝান',
    'FIFO ও ভারযুক্ত গড় পদ্ধতিতে মজুদ মূল্যায়ন শেখান',
    'ভ্যাট (Input/Output VAT) হিসাবের শিক্ষামূলক উদাহরণ দাও',
    'ব্যাংক সমন্বয় বিবরণী (BRS) তৈরির ধাপগুলো অনুশীলন করান',
  ],
  inputPlaceholderBusiness: 'হিসাব বা রিপোর্ট সম্পর্কে লিখুন...',
  inputPlaceholderStudent: 'হিসাববিজ্ঞানের প্রশ্ন লিখুন...',
  sendLabel: 'পাঠান',
  stopLabel: 'থামান',
  thinkingLabel: 'বিশ্লেষণ করছে...',
  streamingLabel: 'উত্তর লিখছে...',
  youLabel: 'আপনি',
  assistantLabel: 'হিসাব বন্ধু',
  retryAction: 'আবার চেষ্টা করুন',
  historyLimitNote: 'দ্রুত ও নির্ভুল উত্তরের জন্য সর্বশেষ ১২টি বার্তা প্রসঙ্গ হিসেবে পাঠানো হয়।',
  charLimitError: 'প্রশ্নটি ৪,০০০ অক্ষরের মধ্যে রাখুন।',
  errorOffline: 'ইন্টারনেট সংযোগ নেই। সংযোগ ফিরে এলে আবার চেষ্টা করুন। অ্যাপের বাকি সব কাজ স্বাভাবিকভাবে চলবে।',
  errorTimeout: 'উত্তর আসতে বেশি সময় লাগছে। অনুগ্রহ করে আবার চেষ্টা করুন।',
  errorQuotaExceeded: 'AI ব্যবহারের সাময়িক সীমা শেষ হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।',
  errorAuthRequired: 'লাইভ AI ব্যবহার করতে অনুগ্রহ করে Google অ্যাকাউন্টে সাইন-ইন করুন।',
  errorPermissionDenied: 'এই মুহূর্তে AI সেবায় অনুমতি পাওয়া যাচ্ছে না।',
  errorServerNotConfigured: 'AI ব্যাকএন্ড সার্ভারে এখনো GEMINI_API_KEY কনফিগার করা হয়নি।',
  errorEmptyResponse: 'কোনো উত্তর পাওয়া যায়নি। প্রশ্নটি একটু স্পষ্ট করে আবার চেষ্টা করুন।',
  errorGeneric: 'AI থেকে উত্তর আনতে সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।',
};

const ENGLISH_AI_STRINGS: AiStrings = {
  openAssistantLabel: 'AI Assistant',
  businessAssistantTitle: 'AI Accounting Assistant',
  studentTutorTitle: 'AI Accounting Tutor',
  businessModeBadge: 'Business Mode',
  studentModeBadge: 'Student Mode',
  backLabel: 'Back',
  historyLabel: 'History',
  newChatLabel: 'New chat',
  deleteChatLabel: 'Delete',
  closeLabel: 'Close',
  conversationsHeading: 'Conversation History',
  noConversationsYet: 'No saved conversations in this mode yet.',
  untitledConversation: 'New conversation',
  deleteConversationTitle: 'Delete this conversation?',
  deleteConversationBody:
    'All messages in this chat will be removed permanently. Your real accounting records and lesson progress stay completely safe.',
  deleteConfirmLabel: 'Delete',
  cancelLabel: 'Cancel',
  clearedToast: 'Conversation deleted.',
  messageCountSuffix: 'messages',
  studentContextLabel: 'Tutor Mode — no business data attached',
  contextBlockedMismatchLabel: 'Account mismatch — business data withheld for privacy',
  contextOffLabel: 'No private business data attached (opt-in)',
  contextSelectedPrefix: 'Authorized data attached',
  contextManageLabel: 'Select data',
  contextPanelTitle: 'Choose which business data to share',
  contextPanelNote:
    'No business records are sent unless you explicitly check them above. Phone numbers, emails, and UIDs are never sent.',
  ctxOverviewLabel: 'Financial overview (Income, Expense, COGS, P/L, Cash Flow)',
  ctxMonthlyTrendLabel: 'Selected month daily trend',
  ctxPartiesAndDuesLabel: 'Receivables & payables (top 5 names & balances)',
  ctxInventoryLabel: 'Stock valuation & low-stock alerts',
  ctxCategoriesAndRecentLabel: 'Category totals & 10 most recent transactions',
  readOnlySafetyNote: 'Read-only AI — never creates or modifies transactions without you.',
  topicContextPrefix: 'Topic context',
  clearTopicContextLabel: 'Clear',
  guestNoticeTitle: 'Guest Mode limitation',
  guestNoticeBody:
    'For security, live AI access requires Google Sign-In by default. In Guest Mode, all offline accounting, lessons, practice tools, and "Copy Study Prompt" continue to work normally.',
  guestSignInAction: 'Sign in with Google',
  serverNotConfiguredTitle: 'AI backend not configured yet',
  serverNotConfiguredBody:
    'No API keys are stored in browser code. Set `GEMINI_API_KEY` and `FIREBASE_WEB_API_KEY` on `web/server/aiServer.mjs` or your server backend to enable live replies.',
  businessWelcomeTitle: "Hello! I'm Hisab Bondhu",
  businessWelcomeBody:
    'Ask anything about income, expenses, profit/loss, cash flow, receivables, payables, depreciation, loans, or stock in Bengali or English.',
  studentWelcomeTitle: 'Welcome to your AI Accounting Tutor',
  studentWelcomeBody:
    'Get step-by-step guidance on debit & credit, journal entries, ledger, trial balance, financial statements, or finding mistakes.',
  starterPromptsHeading: 'Quick prompts',
  businessPrompts: [
    'Analyze my current profit/loss and financial health',
    'Which customers owe me the most right now?',
    'Explain cash flow vs accounting profit simply',
    'Give practical tips to reduce my business expenses',
  ],
  studentPrompts: [
    'Explain debit/credit rules and A = L + E with examples',
    'Compare Straight Line (SLM) vs WDV depreciation with a ৳ schedule',
    'Explain COGS, Net Profit, and why Profit ≠ Cash Flow',
    'Teach FIFO vs Weighted Average inventory valuation step by step',
    'Give an educational example of Input vs Output VAT entries',
    'Quiz me on adjusting entries and bank reconciliation (BRS)',
  ],
  inputPlaceholderBusiness: 'Ask about your accounts or reports...',
  inputPlaceholderStudent: 'Ask an accounting question...',
  sendLabel: 'Send',
  stopLabel: 'Stop',
  thinkingLabel: 'Analyzing...',
  streamingLabel: 'Writing reply...',
  youLabel: 'You',
  assistantLabel: 'Hisab Bondhu',
  retryAction: 'Retry',
  historyLimitNote: 'The last 12 messages are included as context for fast, focused answers.',
  charLimitError: 'Please keep your prompt under 4,000 characters.',
  errorOffline: 'No internet connection. Please retry when online. All other app features keep working normally.',
  errorTimeout: 'The response took too long. Please try again.',
  errorQuotaExceeded: 'Temporary AI quota reached. Please try again shortly.',
  errorAuthRequired: 'Please sign in with Google to use the live AI Assistant.',
  errorPermissionDenied: 'AI service access is currently denied.',
  errorServerNotConfigured: 'The AI backend server does not have GEMINI_API_KEY configured yet.',
  errorEmptyResponse: 'No response was returned. Try rephrasing your question.',
  errorGeneric: 'Could not get a response from AI. Please try again.',
};

export const AI_STRINGS: Record<AppLanguage, AiStrings> = {
  bn: BENGALI_AI_STRINGS,
  en: ENGLISH_AI_STRINGS,
};
