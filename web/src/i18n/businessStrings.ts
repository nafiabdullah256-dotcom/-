import type { AppLanguage } from './strings';

export interface BusinessStrings {
  // Navigation
  navDashboard: string;
  navTransactions: string;
  navParties: string;
  navProfile: string;

  // Common
  save: string;
  cancel: string;
  edit: string;
  delete: string;
  confirmDelete: string;
  undo: string;
  back: string;
  close: string;
  searchPlaceholder: string;
  clearSearch: string;
  dateLabel: string;
  noteLabel: string;
  optionalLabel: string;
  allFilter: string;
  guestLockedActionHint: string;
  noResultsFound: string;
  viewAll: string;
  resetFilters: string;
  preservedAndroidNote: string;

  // Dashboard
  greetingLabel: string;
  businessModeFallback: string;
  cashBalanceLabel: string;
  cashBalanceFormula: string;
  liveBadge: string;
  addIncome: string;
  addExpense: string;
  totalIncome: string;
  totalExpense: string;
  receivables: string;
  payables: string;
  dueManagerTitle: string;
  dueManagerSubtitle: string;
  overdueLabel: string;
  reportsTitle: string;
  reportsSubtitle: string;
  netProfitLabel: string;
  netLossLabel: string;
  inventoryTitle: string;
  inventorySubtitle: string;
  stockValueLabel: string;
  lowStockShort: string;
  outOfStockShort: string;
  recentTransactions: string;
  noTransactionsYet: string;
  noTransactionsSubtitle: string;

  // Transactions
  transactionsTitle: string;
  filterIncome: string;
  filterExpense: string;
  filterDue: string;
  txCountSuffix: string;
  txFormAddIncome: string;
  txFormAddExpense: string;
  txFormEditTitle: string;
  txTypeLabel: string;
  txAmountLabel: string;
  txCategoryLabel: string;
  txDescriptionLabel: string;
  txPartyNameLabel: string;
  txPaymentMethodLabel: string;
  txRefLabel: string;
  txDetailTitle: string;
  txLinkedBannerParty: string;
  txLinkedBannerPurchase: string;
  txLinkedBannerSale: string;
  txOpenLinkedParty: string;
  txOpenLinkedProduct: string;
  txCannotDirectDeleteTitle: string;
  txCannotDirectDeleteBodyParty: string;
  txCannotDirectDeleteBodyInventory: string;
  txDeleteTitle: string;
  txDeleteBody: string;
  errAmountRequired: string;
  errAmountInvalid: string;
  errCategoryRequired: string;
  errDescriptionRequired: string;
  errDateInvalid: string;
  msgIncomeAdded: string;
  msgExpenseAdded: string;
  msgTransactionUpdated: string;
  msgTransactionDeleted: string;
  msgRestored: string;

  // Parties
  partiesTitle: string;
  customersTab: string;
  suppliersTab: string;
  addCustomer: string;
  addSupplier: string;
  editParty: string;
  partyNameLabel: string;
  partyPhoneLabel: string;
  partyOpeningBalanceLabel: string;
  partyOpeningDueDateLabel: string;
  partyOutstandingLabel: string;
  partyBilledLabel: string;
  partyPaidLabel: string;
  partySettledBadge: string;
  noPartiesCustomer: string;
  noPartiesSupplier: string;
  partySearchPlaceholder: string;
  partyRecordPayment: string;
  partyAddCredit: string;
  partyLedgerTitle: string;
  partyNoEntries: string;
  partyDeleteTitle: string;
  partyDeleteBody: string;
  partyEntryDeleteTitle: string;
  partyEntryDeleteBody: string;
  partyEntryCashLinkedBadge: string;
  partyAlsoRecordCash: string;
  partyEntryLabels: Record<string, string>;
  errNameRequired: string;
  errPhoneRequired: string;
  errPhoneInvalid: string;
  errOpeningInvalid: string;
  errAmountExceedsDue: string;
  msgCustomerAdded: string;
  msgSupplierAdded: string;
  msgPartyUpdated: string;
  msgPartyDeleted: string;
  msgPaymentRecorded: string;
  msgCreditAdded: string;
  msgPartyEntryDeleted: string;
  msgCannotDeleteBelowPayments: string;
  msgDuplicateParty: string;

  // Due Management
  dueScreenTitle: string;
  dueTabTracker: string;
  dueTabCustomers: string;
  dueTabSuppliers: string;
  dueTabByDate: string;
  dueScopeAll: string;
  dueStatusUnpaid: string;
  dueStatusPartial: string;
  dueStatusPaid: string;
  dueStatusOverdue: string;
  dueDateAll: string;
  dueDateToday: string;
  dueDateNext7: string;
  dueDateThisMonth: string;
  dueOriginalLabel: string;
  dueRemainingLabel: string;
  dueDateFieldLabel: string;
  dueNoItems: string;
  dueDaysOverdueSuffix: string;
  dueUndatedLabel: string;
  dueCollectAction: string;
  duePayAction: string;

  // Inventory
  invScreenTitle: string;
  invTabProducts: string;
  invTabPurchases: string;
  invTabSales: string;
  invFilterAll: string;
  invFilterLow: string;
  invFilterOut: string;
  invAddProduct: string;
  invEditProduct: string;
  invQuickPurchase: string;
  invQuickSale: string;
  invAdjustStock: string;
  invProductNameLabel: string;
  invSkuLabel: string;
  invCategoryLabel: string;
  invDescLabel: string;
  invUnitLabel: string;
  invPurchasePriceLabel: string;
  invSellingPriceLabel: string;
  invInitialStockLabel: string;
  invLowThresholdLabel: string;
  invStockLabel: string;
  invPotentialSalesLabel: string;
  invGrossProfitLabel: string;
  invCogsLabel: string;
  invInStockBadge: string;
  invLowStockBadge: string;
  invOutStockBadge: string;
  invNoProducts: string;
  invNoPurchases: string;
  invNoSales: string;
  invSelectProduct: string;
  invSelectSupplier: string;
  invSelectCustomer: string;
  invQuickAddParty: string;
  invQuantityLabel: string;
  invUnitPriceLabel: string;
  invTotalLabel: string;
  invAvailableLabel: string;
  invEstProfitLabel: string;
  invIncreaseLabel: string;
  invDecreaseLabel: string;
  invMovementsTitle: string;
  invNoMovements: string;
  invDeleteProductTitle: string;
  invDeleteProductBody: string;
  invUnitProfitLabel: string;
  errProductNameRequired: string;
  errProductRequired: string;
  errPriceInvalid: string;
  errQtyRequired: string;
  errQtyInvalid: string;
  errInsufficientStock: string;
  errSupplierRequiredForCredit: string;
  errCustomerRequiredForCredit: string;
  msgProductAdded: string;
  msgProductUpdated: string;
  msgProductDeleted: string;
  msgPurchaseRecorded: string;
  msgSaleRecorded: string;
  msgStockAdjusted: string;

  // Reports
  repScreenTitle: string;
  repTabOverview: string;
  repTabDaily: string;
  repTabMonthly: string;
  repTabCustomers: string;
  repTabSuppliers: string;
  repStartDate: string;
  repEndDate: string;
  repClearRange: string;
  repOperatingRevenue: string;
  repOperatingExpense: string;
  repCogsLabel: string;
  repGrossProfit: string;
  repCashInflow: string;
  repCashOutflow: string;
  repNetCashFlow: string;
  repCashVsProfitTitle: string;
  repSettlementsNote: string;
  repStockPurchaseAsset: string;
  repCreditSalesRev: string;
  repDailyBreakdown: string;
  repNoPeriodData: string;
  repPeriodPayments: string;
  repAllTimePaid: string;

  // Profile, Settings & Recovery
  profTitle: string;
  profSetupPrompt: string;
  profEditAll: string;
  profPersonalName: string;
  profBusinessName: string;
  profBusinessType: string;
  profBusinessAddress: string;
  profAvatarSection: string;
  profAvatarNone: string;
  profAvatarMale: string;
  profAvatarFemale: string;
  profUploadPhoto: string;
  profRemovePhoto: string;
  profLocalPhotoNote: string;
  profLanguageSection: string;
  profDiagnosticsToggle: string;
  profRecentlyDeletedTitle: string;
  profRecentlyDeletedSubtitle: string;
  profNoDeletedItems: string;
  profRestoreBtn: string;
  profEntityLabels: Record<string, string>;
  errPersonalNameRequired: string;
  msgProfileUpdated: string;
  msgAvatarUpdated: string;
  msgPhotoFailed: string;
  profAboutApp: string;
  profAboutDesc: string;
  profDataScopeTitle: string;
  profDataScopeBody: string;
}

export const BUSINESS_STRINGS: Record<AppLanguage, BusinessStrings> = {
  bn: {
    navDashboard: 'ড্যাশবোর্ড',
    navTransactions: 'লেনদেন',
    navParties: 'পার্টি',
    navProfile: 'প্রোফাইল',

    save: 'সংরক্ষণ করুন',
    cancel: 'বাতিল',
    edit: 'সম্পাদনা',
    delete: 'মুছে ফেলুন',
    confirmDelete: 'হ্যাঁ, মুছে ফেলুন',
    undo: 'ফিরিয়ে আনুন',
    back: 'ফিরে যান',
    close: 'বন্ধ করুন',
    searchPlaceholder: 'খুঁজুন...',
    clearSearch: 'অনুসন্ধান মুছুন',
    dateLabel: 'তারিখ',
    noteLabel: 'নোট / বিবরণ',
    optionalLabel: 'ঐচ্ছিক',
    allFilter: 'সব',
    guestLockedActionHint: 'গেস্ট মাইগ্রেশন চলাকালীন নতুন পরিবর্তন সাময়িকভাবে বন্ধ আছে।',
    noResultsFound: 'কোনো ফলাফল পাওয়া যায়নি',
    viewAll: 'সব দেখুন',
    resetFilters: 'ফিল্টার রিসেট',
    preservedAndroidNote:
      'নোট: স্টুডেন্ট মোড ও এআই অ্যাসিস্ট্যান্ট মূল অ্যান্ড্রয়েড অ্যাপে সম্পূর্ণ অক্ষত রয়েছে। এই পর্ব ৩ শুধু বিজনেস মোড ওয়েব অভিজ্ঞতার ওপর কেন্দ্রীভূত।',

    greetingLabel: 'শুভ সকাল',
    businessModeFallback: 'আমার ব্যবসা',
    cashBalanceLabel: 'মোট ক্যাশ ব্যালেন্স',
    cashBalanceFormula: 'মোট আয় − মোট ব্যয়',
    liveBadge: 'লাইভ',
    addIncome: 'আয় যোগ করুন',
    addExpense: 'ব্যয় যোগ করুন',
    totalIncome: 'মোট আয়',
    totalExpense: 'মোট ব্যয়',
    receivables: 'পাবো (প্রাপ্য)',
    payables: 'দেবো (প্রদেয়)',
    dueManagerTitle: 'বাকি ব্যবস্থাপনা',
    dueManagerSubtitle: 'FIFO ভিত্তিক বকেয়া ট্র্যাকার ও আদায়',
    overdueLabel: 'মেয়াদোত্তীর্ণ',
    reportsTitle: 'আর্থিক রিপোর্ট',
    reportsSubtitle: 'লাভ-ক্ষতি, ক্যাশ ফ্লো ও দৈনিক/মাসিক সারাংশ',
    netProfitLabel: 'নিট লাভ',
    netLossLabel: 'নিট ক্ষতি',
    inventoryTitle: 'ইনভেন্টরি ও স্টক',
    inventorySubtitle: 'পণ্য, ক্রয়, বিক্রয় ও স্টক হিসাব',
    stockValueLabel: 'স্টক মূল্য',
    lowStockShort: 'কম স্টক',
    outOfStockShort: 'স্টক শেষ',
    recentTransactions: 'সাম্প্রতিক লেনদেন',
    noTransactionsYet: 'এখনো কোনো লেনদেন নেই',
    noTransactionsSubtitle: 'উপরের বাটন থেকে আপনার প্রথম আয় বা ব্যয় যোগ করুন।',

    transactionsTitle: 'লেনদেনের ইতিহাস',
    filterIncome: 'আয়',
    filterExpense: 'ব্যয়',
    filterDue: 'বাকি',
    txCountSuffix: 'টি লেনদেন',
    txFormAddIncome: 'নতুন আয় যোগ করুন',
    txFormAddExpense: 'নতুন ব্যয় যোগ করুন',
    txFormEditTitle: 'লেনদেন সম্পাদনা',
    txTypeLabel: 'ধরন',
    txAmountLabel: 'পরিমাণ (৳)',
    txCategoryLabel: 'ক্যাটাগরি',
    txDescriptionLabel: 'বিবরণ',
    txPartyNameLabel: 'পার্টি / ক্রেতার নাম (ঐচ্ছিক)',
    txPaymentMethodLabel: 'পেমেন্ট মাধ্যম',
    txRefLabel: 'রেফারেন্স কোড',
    txDetailTitle: 'লেনদেনের বিবরণ',
    txLinkedBannerParty: 'এই লেনদেনটি একটি পার্টি পেমেন্টের সাথে যুক্ত।',
    txLinkedBannerPurchase: 'এই লেনদেনটি একটি ইনভেন্টরি ক্রয়ের সাথে যুক্ত।',
    txLinkedBannerSale: 'এই লেনদেনটি একটি ইনভেন্টরি বিক্রয়ের সাথে যুক্ত।',
    txOpenLinkedParty: 'পার্টি খাতায় যান',
    txOpenLinkedProduct: 'পণ্যের পাতায় যান',
    txCannotDirectDeleteTitle: 'সরাসরি মুছে ফেলা যাবে না',
    txCannotDirectDeleteBodyParty:
      'হিসাবের নির্ভুলতা বজায় রাখতে পার্টি পেমেন্টের সাথে যুক্ত ক্যাশ লেনদেন এখান থেকে সরাসরি মুছা যাবে না। অনুগ্রহ করে সংশ্লিষ্ট পার্টির বিস্তারিত পাতা থেকে এন্ট্রিটি মুছুন।',
    txCannotDirectDeleteBodyInventory:
      'স্টক ও লাভ-ক্ষতির সঠিকতা বজায় রাখতে ইনভেন্টরি ক্রয়/বিক্রয়ের সাথে যুক্ত ক্যাশ লেনদেন সরাসরি মুছা যাবে না। অনুগ্রহ করে সংশ্লিষ্ট পণ্যের পাতা থেকে স্টক সমন্বয় করুন।',
    txDeleteTitle: 'লেনদেন মুছে ফেলবেন?',
    txDeleteBody: 'মুছে ফেললেও আপনি Undo বা “সম্প্রতি মুছে ফেলা” অংশ থেকে ফিরিয়ে আনতে পারবেন।',
    errAmountRequired: 'পরিমাণ লিখুন।',
    errAmountInvalid: 'সঠিক ধনাত্মক পরিমাণ লিখুন (সর্বোচ্চ ২ দশমিক)।',
    errCategoryRequired: 'একটি ক্যাটাগরি নির্বাচন করুন।',
    errDescriptionRequired: 'বিবরণ লিখুন।',
    errDateInvalid: 'সঠিক তারিখ নির্বাচন করুন।',
    msgIncomeAdded: 'আয় সফলভাবে সংরক্ষিত হয়েছে।',
    msgExpenseAdded: 'ব্যয় সফলভাবে সংরক্ষিত হয়েছে।',
    msgTransactionUpdated: 'লেনদেন হালনাগাদ হয়েছে।',
    msgTransactionDeleted: 'লেনদেন মুছে ফেলা হয়েছে।',
    msgRestored: 'সফলভাবে ফিরিয়ে আনা হয়েছে।',

    partiesTitle: 'কাস্টমার ও সাপ্লায়ার',
    customersTab: 'কাস্টমার',
    suppliersTab: 'সাপ্লায়ার',
    addCustomer: 'কাস্টমার যোগ করুন',
    addSupplier: 'সাপ্লায়ার যোগ করুন',
    editParty: 'পার্টির তথ্য সম্পাদনা',
    partyNameLabel: 'নাম',
    partyPhoneLabel: 'মোবাইল নম্বর',
    partyOpeningBalanceLabel: 'প্রারম্ভিক বাকি (৳, ঐচ্ছিক)',
    partyOpeningDueDateLabel: 'পরিশোধের সম্ভাব্য তারিখ (ঐচ্ছিক)',
    partyOutstandingLabel: 'বর্তমান বকেয়া',
    partyBilledLabel: 'মোট বিল',
    partyPaidLabel: 'মোট পরিশোধ',
    partySettledBadge: 'পরিশোধিত',
    noPartiesCustomer: 'এখনো কোনো কাস্টমার যোগ করা হয়নি।',
    noPartiesSupplier: 'এখনো কোনো সাপ্লায়ার যোগ করা হয়নি।',
    partySearchPlaceholder: 'নাম বা ফোন নম্বর দিয়ে খুঁজুন...',
    partyRecordPayment: 'পেমেন্ট নিন / দিন',
    partyAddCredit: 'বাকি যোগ করুন',
    partyLedgerTitle: 'লেনদেন খতিয়ান',
    partyNoEntries: 'এই পার্টির কোনো এন্ট্রি নেই।',
    partyDeleteTitle: 'পার্টি মুছে ফেলবেন?',
    partyDeleteBody: 'এই পার্টির সকল বাকি ও পেমেন্ট এন্ট্রি একসাথে মুছে যাবে। পরে Undo করা যাবে।',
    partyEntryDeleteTitle: 'এন্ট্রিটি মুছে ফেলবেন?',
    partyEntryDeleteBody: 'ক্যাশ লেজারে যুক্ত থাকলে সেই লেনদেনটিও একসাথে মুছে যাবে।',
    partyEntryCashLinkedBadge: 'ক্যাশ যুক্ত',
    partyAlsoRecordCash: 'ক্যাশ লেজারেও স্বয়ংক্রিয়ভাবে রেকর্ড করুন',
    partyEntryLabels: {
      OPENING_DUE: 'প্রারম্ভিক প্রাপ্য',
      CREDIT_SALE: 'বাকিতে বিক্রয়',
      PAYMENT_RECEIVED: 'টাকা আদায়',
      OPENING_PAYABLE: 'প্রারম্ভিক প্রদেয়',
      CREDIT_PURCHASE: 'বাকিতে ক্রয়',
      PAYMENT_MADE: 'টাকা পরিশোধ',
    },
    errNameRequired: 'নাম লিখুন।',
    errPhoneRequired: 'ফোন নম্বর লিখুন।',
    errPhoneInvalid: 'সঠিক ফোন নম্বর লিখুন (৬–১৫ সংখ্যা)।',
    errOpeningInvalid: 'সঠিক প্রারম্ভিক ব্যালেন্স লিখুন (০ বা বেশি)।',
    errAmountExceedsDue: 'পেমেন্টের পরিমাণ বর্তমান বকেয়ার চেয়ে বেশি হতে পারে না।',
    msgCustomerAdded: 'কাস্টমার যোগ করা হয়েছে।',
    msgSupplierAdded: 'সাপ্লায়ার যোগ করা হয়েছে।',
    msgPartyUpdated: 'পার্টির তথ্য হালনাগাদ হয়েছে।',
    msgPartyDeleted: 'পার্টি মুছে ফেলা হয়েছে।',
    msgPaymentRecorded: 'পেমেন্ট সফলভাবে রেকর্ড হয়েছে।',
    msgCreditAdded: 'বাকির এন্ট্রি যোগ করা হয়েছে।',
    msgPartyEntryDeleted: 'এন্ট্রি মুছে ফেলা হয়েছে।',
    msgCannotDeleteBelowPayments:
      'ইতিমধ্যে পরিশোধিত টাকার চেয়ে কম বিল রাখা যাবে না। আগে সংশ্লিষ্ট পেমেন্ট মুছুন।',
    msgDuplicateParty: 'একই নাম বা ফোন নম্বরে একটি পার্টি ইতিমধ্যে আছে।',

    dueScreenTitle: 'বাকি ব্যবস্থাপনা',
    dueTabTracker: 'ট্র্যাকার',
    dueTabCustomers: 'কাস্টমার',
    dueTabSuppliers: 'সাপ্লায়ার',
    dueTabByDate: 'তারিখ অনুযায়ী',
    dueScopeAll: 'সবাই',
    dueStatusUnpaid: 'অপরিশোধিত',
    dueStatusPartial: 'আংশিক',
    dueStatusPaid: 'পরিশোধিত',
    dueStatusOverdue: 'মেয়াদোত্তীর্ণ',
    dueDateAll: 'সব তারিখ',
    dueDateToday: 'আজ',
    dueDateNext7: 'আগামী ৭ দিন',
    dueDateThisMonth: 'এই মাস',
    dueOriginalLabel: 'মূল টাকা',
    dueRemainingLabel: 'অবশিষ্ট',
    dueDateFieldLabel: 'পরিশোধের তারিখ',
    dueNoItems: 'কোনো বকেয়া আইটেম পাওয়া যায়নি।',
    dueDaysOverdueSuffix: 'দিন ওভারডিউ',
    dueUndatedLabel: 'তারিখবিহীন',
    dueCollectAction: 'আদায় করুন',
    duePayAction: 'পরিশোধ করুন',

    invScreenTitle: 'ইনভেন্টরি ও স্টক',
    invTabProducts: 'পণ্যসমূহ',
    invTabPurchases: 'ক্রয়',
    invTabSales: 'বিক্রয়',
    invFilterAll: 'সব পণ্য',
    invFilterLow: 'কম স্টক',
    invFilterOut: 'স্টক শেষ',
    invAddProduct: 'পণ্য যোগ করুন',
    invEditProduct: 'পণ্য সম্পাদনা',
    invQuickPurchase: 'স্টক ক্রয়',
    invQuickSale: 'পণ্য বিক্রয়',
    invAdjustStock: 'স্টক সমন্বয়',
    invProductNameLabel: 'পণ্যের নাম',
    invSkuLabel: 'SKU / কোড (ঐচ্ছিক)',
    invCategoryLabel: 'ক্যাটাগরি (ঐচ্ছিক)',
    invDescLabel: 'বিবরণ (ঐচ্ছিক)',
    invUnitLabel: 'একক',
    invPurchasePriceLabel: 'ক্রয়মূল্য (৳)',
    invSellingPriceLabel: 'বিক্রয়মূল্য (৳)',
    invInitialStockLabel: 'প্রারম্ভিক স্টক',
    invLowThresholdLabel: 'কম স্টক সতর্কতা সীমা',
    invStockLabel: 'বর্তমান স্টক',
    invPotentialSalesLabel: 'সম্ভাব্য বিক্রয়মূল্য',
    invGrossProfitLabel: 'মোট মুনাফা',
    invCogsLabel: 'বিক্রীত পণ্যের ব্যয় (COGS)',
    invInStockBadge: 'স্টক আছে',
    invLowStockBadge: 'কম স্টক',
    invOutStockBadge: 'স্টক শেষ',
    invNoProducts: 'এখনো কোনো পণ্য যোগ করা হয়নি।',
    invNoPurchases: 'এখনো কোনো ক্রয় রেকর্ড নেই।',
    invNoSales: 'এখনো কোনো বিক্রয় রেকর্ড নেই।',
    invSelectProduct: 'পণ্য নির্বাচন করুন',
    invSelectSupplier: 'সাপ্লায়ার নির্বাচন করুন',
    invSelectCustomer: 'কাস্টমার নির্বাচন করুন',
    invQuickAddParty: 'নতুন যোগ করুন',
    invQuantityLabel: 'পরিমাণ',
    invUnitPriceLabel: 'একক মূল্য (৳)',
    invTotalLabel: 'মোট টাকা',
    invAvailableLabel: 'মজুদ আছে',
    invEstProfitLabel: 'আনুমানিক লাভ',
    invIncreaseLabel: 'স্টক বাড়ান (+)',
    invDecreaseLabel: 'স্টক কমান (−)',
    invMovementsTitle: 'স্টক মুভমেন্ট ইতিহাস',
    invNoMovements: 'কোনো স্টক মুভমেন্ট নেই।',
    invDeleteProductTitle: 'পণ্যটি মুছে ফেলবেন?',
    invDeleteProductBody: 'এই পণ্যের ক্রয়, বিক্রয় ও স্টক ইতিহাস একসাথে মুছে যাবে। পরে Undo করা যাবে।',
    invUnitProfitLabel: 'একক প্রতি লাভ',
    errProductNameRequired: 'পণ্যের নাম লিখুন।',
    errProductRequired: 'একটি পণ্য নির্বাচন করুন।',
    errPriceInvalid: 'সঠিক মূল্য লিখুন।',
    errQtyRequired: 'পরিমাণ লিখুন।',
    errQtyInvalid: 'সঠিক পরিমাণ লিখুন (সর্বোচ্চ ৩ দশমিক)।',
    errInsufficientStock: 'পর্যাপ্ত স্টক নেই।',
    errSupplierRequiredForCredit: 'বাকিতে ক্রয়ের জন্য সাপ্লায়ার নির্বাচন করুন।',
    errCustomerRequiredForCredit: 'বাকিতে বিক্রয়ের জন্য কাস্টমার নির্বাচন করুন।',
    msgProductAdded: 'পণ্য সফলভাবে যোগ হয়েছে।',
    msgProductUpdated: 'পণ্যের তথ্য হালনাগাদ হয়েছে।',
    msgProductDeleted: 'পণ্য মুছে ফেলা হয়েছে।',
    msgPurchaseRecorded: 'স্টক ক্রয় সংরক্ষিত হয়েছে (গড় মূল্য হালনাগাদ)।',
    msgSaleRecorded: 'বিক্রয় ও COGS সফলভাবে সংরক্ষিত হয়েছে।',
    msgStockAdjusted: 'স্টক সফলভাবে সমন্বয় করা হয়েছে।',

    repScreenTitle: 'আর্থিক রিপোর্ট',
    repTabOverview: 'সারাংশ',
    repTabDaily: 'দৈনিক',
    repTabMonthly: 'মাসিক',
    repTabCustomers: 'কাস্টমার বাকি',
    repTabSuppliers: 'সাপ্লায়ার দেনা',
    repStartDate: 'শুরুর তারিখ',
    repEndDate: 'শেষ তারিখ',
    repClearRange: 'সব তারিখ দেখান',
    repOperatingRevenue: 'মোট আয় (রেভিনিউ)',
    repOperatingExpense: 'পরিচালনা ব্যয়',
    repCogsLabel: 'বিক্রীত পণ্যের ব্যয় (COGS)',
    repGrossProfit: 'মোট লাভ (Gross)',
    repCashInflow: 'ক্যাশ ইনফ্লো',
    repCashOutflow: 'ক্যাশ আউটফ্লো',
    repNetCashFlow: 'নিট ক্যাশ ফ্লো',
    repCashVsProfitTitle: 'ক্যাশ ফ্লো বনাম লাভ-ক্ষতি',
    repSettlementsNote: 'বকেয়া আদায়/পরিশোধ ক্যাশ ফ্লোতে যুক্ত হয়েছে, কিন্তু লাভ-ক্ষতিতে দ্বিগুণ গণনা করা হয়নি।',
    repStockPurchaseAsset: 'স্টক ক্রয় (সম্পদ / ক্যাশ আউটফ্লো)',
    repCreditSalesRev: 'বাকিতে ইনভেন্টরি বিক্রয়',
    repDailyBreakdown: 'দৈনিক বিভাজন',
    repNoPeriodData: 'নির্বাচিত সময়ে কোনো তথ্য পাওয়া যায়নি।',
    repPeriodPayments: 'এই সময়ে পরিশোধ',
    repAllTimePaid: 'মোট পরিশোধিত',

    profTitle: 'প্রোফাইল ও সেটিংস',
    profSetupPrompt: 'ব্যবসার প্রোফাইল সেট করুন',
    profEditAll: 'প্রোফাইল সম্পাদনা',
    profPersonalName: 'আপনার নাম',
    profBusinessName: 'ব্যবসার নাম',
    profBusinessType: 'ব্যবসার ধরন',
    profBusinessAddress: 'ঠিকানা',
    profAvatarSection: 'অ্যাভাটার / ছবি',
    profAvatarNone: 'সাধারণ',
    profAvatarMale: 'পুরুষ',
    profAvatarFemale: 'নারী',
    profUploadPhoto: 'ছবি নির্বাচন',
    profRemovePhoto: 'ছবি সরান',
    profLocalPhotoNote: 'ছবি শুধুমাত্র এই ডিভাইসে সংরক্ষিত থাকে, ক্লাউডে আপলোড হয় না।',
    profLanguageSection: 'ভাষা',
    profDiagnosticsToggle: 'PWA ও Firebase ডায়াগনস্টিকস',
    profRecentlyDeletedTitle: 'সম্প্রতি মুছে ফেলা ও পুনরুদ্ধার',
    profRecentlyDeletedSubtitle: 'মুছে ফেলা লেনদেন, পার্টি বা পণ্য ফিরিয়ে আনুন।',
    profNoDeletedItems: 'পুনরুদ্ধারের জন্য কোনো মুছে ফেলা রেকর্ড নেই।',
    profRestoreBtn: 'ফিরিয়ে আনুন',
    profEntityLabels: {
      TRANSACTION: 'লেনদেন',
      PARTY: 'পার্টি',
      PARTY_TRANSACTION: 'পার্টি এন্ট্রি',
      PRODUCT: 'পণ্য',
      PURCHASE: 'স্টক ক্রয়',
      SALE: 'বিক্রয়',
      STOCK_MOVEMENT: 'স্টক মুভমেন্ট',
    },
    errPersonalNameRequired: 'আপনার নাম লিখুন।',
    msgProfileUpdated: 'প্রোফাইল সংরক্ষিত হয়েছে।',
    msgAvatarUpdated: 'অ্যাভাটার হালনাগাদ হয়েছে।',
    msgPhotoFailed: 'ছবি প্রক্রিয়া করা যায়নি।',
    profAboutApp: 'অ্যাপ সম্পর্কে',
    profAboutDesc: 'হিসাব বন্ধু — ব্যবসা ও হিসাবরক্ষণের সহজ, নিরাপদ ও অফলাইন-প্রথম অ্যাপ।',
    profDataScopeTitle: 'অ্যাকাউন্ট ও ডেটা নিরাপত্তা',
    profDataScopeBody:
      'প্রতিটি Google অ্যাকাউন্টের হিসাব আলাদা IndexedDB-তে সংরক্ষিত থাকে। গেস্ট ডেটা কখনই স্বয়ংক্রিয়ভাবে মুছা হয় না।',
  },

  en: {
    navDashboard: 'Dashboard',
    navTransactions: 'Activity',
    navParties: 'Parties',
    navProfile: 'Profile',

    save: 'Save',
    cancel: 'Cancel',
    edit: 'Edit',
    delete: 'Delete',
    confirmDelete: 'Yes, Delete',
    undo: 'Undo',
    back: 'Back',
    close: 'Close',
    searchPlaceholder: 'Search...',
    clearSearch: 'Clear search',
    dateLabel: 'Date',
    noteLabel: 'Note / Description',
    optionalLabel: 'Optional',
    allFilter: 'All',
    guestLockedActionHint: 'Edits are temporarily paused during guest migration.',
    noResultsFound: 'No matching results found',
    viewAll: 'View All',
    resetFilters: 'Reset Filters',
    preservedAndroidNote:
      'Note: Student Mode and AI Assistant remain fully intact in the native Android app. Phase 3 focuses on the Business Mode web experience.',

    greetingLabel: 'Good day',
    businessModeFallback: 'My Business',
    cashBalanceLabel: 'Total Cash Balance',
    cashBalanceFormula: 'Total Income − Total Expenses',
    liveBadge: 'LIVE',
    addIncome: 'Add Income',
    addExpense: 'Add Expense',
    totalIncome: 'Total Income',
    totalExpense: 'Total Expense',
    receivables: 'Receivables',
    payables: 'Payables',
    dueManagerTitle: 'Due Management',
    dueManagerSubtitle: 'FIFO due tracker & collections',
    overdueLabel: 'Overdue',
    reportsTitle: 'Financial Reports',
    reportsSubtitle: 'Profit & loss, cash flow, daily & monthly',
    netProfitLabel: 'Net Profit',
    netLossLabel: 'Net Loss',
    inventoryTitle: 'Inventory & Stock',
    inventorySubtitle: 'Products, purchases, sales & stock ledger',
    stockValueLabel: 'Stock Value',
    lowStockShort: 'Low',
    outOfStockShort: 'Out',
    recentTransactions: 'Recent Transactions',
    noTransactionsYet: 'No transactions yet',
    noTransactionsSubtitle: 'Add your first income or expense using the buttons above.',

    transactionsTitle: 'Transaction History',
    filterIncome: 'Income',
    filterExpense: 'Expense',
    filterDue: 'Due',
    txCountSuffix: ' entries',
    txFormAddIncome: 'Add Income',
    txFormAddExpense: 'Add Expense',
    txFormEditTitle: 'Edit Transaction',
    txTypeLabel: 'Type',
    txAmountLabel: 'Amount (৳)',
    txCategoryLabel: 'Category',
    txDescriptionLabel: 'Description',
    txPartyNameLabel: 'Party / Customer Name (Optional)',
    txPaymentMethodLabel: 'Payment Method',
    txRefLabel: 'Reference Code',
    txDetailTitle: 'Transaction Details',
    txLinkedBannerParty: 'Linked to a party payment entry.',
    txLinkedBannerPurchase: 'Linked to an inventory purchase.',
    txLinkedBannerSale: 'Linked to an inventory sale.',
    txOpenLinkedParty: 'Open Party Ledger',
    txOpenLinkedProduct: 'Open Product',
    txCannotDirectDeleteTitle: 'Direct Delete Blocked',
    txCannotDirectDeleteBodyParty:
      'To keep your ledger balanced, cash entries linked to a party payment cannot be deleted here. Please delete the entry from the Party Detail screen instead.',
    txCannotDirectDeleteBodyInventory:
      'To keep stock and profit accurate, cash entries linked to an inventory purchase or sale cannot be deleted directly. Please manage stock from the Product Detail screen.',
    txDeleteTitle: 'Delete this transaction?',
    txDeleteBody: 'You can restore it using Undo or from Recently Deleted in Profile.',
    errAmountRequired: 'Amount is required.',
    errAmountInvalid: 'Enter a valid positive amount (up to 2 decimals).',
    errCategoryRequired: 'Select a valid category.',
    errDescriptionRequired: 'Description is required.',
    errDateInvalid: 'Select a valid date.',
    msgIncomeAdded: 'Income saved.',
    msgExpenseAdded: 'Expense saved.',
    msgTransactionUpdated: 'Transaction updated.',
    msgTransactionDeleted: 'Transaction deleted.',
    msgRestored: 'Restored successfully.',

    partiesTitle: 'Customers & Suppliers',
    customersTab: 'Customers',
    suppliersTab: 'Suppliers',
    addCustomer: 'Add Customer',
    addSupplier: 'Add Supplier',
    editParty: 'Edit Party',
    partyNameLabel: 'Name',
    partyPhoneLabel: 'Phone Number',
    partyOpeningBalanceLabel: 'Opening Balance (৳, Optional)',
    partyOpeningDueDateLabel: 'Opening Due Date (Optional)',
    partyOutstandingLabel: 'Outstanding Balance',
    partyBilledLabel: 'Total Billed',
    partyPaidLabel: 'Total Paid',
    partySettledBadge: 'Settled',
    noPartiesCustomer: 'No customers added yet.',
    noPartiesSupplier: 'No suppliers added yet.',
    partySearchPlaceholder: 'Search by name or phone...',
    partyRecordPayment: 'Record Payment',
    partyAddCredit: 'Add Credit / Due',
    partyLedgerTitle: 'Party Ledger',
    partyNoEntries: 'No entries for this party yet.',
    partyDeleteTitle: 'Delete this party?',
    partyDeleteBody: 'All due and payment entries for this party will be removed. You can Undo right after.',
    partyEntryDeleteTitle: 'Delete this entry?',
    partyEntryDeleteBody: 'If linked to the Cash Ledger, that cash transaction will also be deleted atomically.',
    partyEntryCashLinkedBadge: 'Cash Linked',
    partyAlsoRecordCash: 'Also record in Cash Ledger automatically',
    partyEntryLabels: {
      OPENING_DUE: 'Opening Due',
      CREDIT_SALE: 'Credit Sale',
      PAYMENT_RECEIVED: 'Payment Received',
      OPENING_PAYABLE: 'Opening Payable',
      CREDIT_PURCHASE: 'Credit Purchase',
      PAYMENT_MADE: 'Payment Made',
    },
    errNameRequired: 'Name is required.',
    errPhoneRequired: 'Phone number is required.',
    errPhoneInvalid: 'Enter a valid phone number (6–15 digits).',
    errOpeningInvalid: 'Enter a valid non-negative opening balance.',
    errAmountExceedsDue: 'Payment cannot exceed the current outstanding balance.',
    msgCustomerAdded: 'Customer added.',
    msgSupplierAdded: 'Supplier added.',
    msgPartyUpdated: 'Party updated.',
    msgPartyDeleted: 'Party deleted.',
    msgPaymentRecorded: 'Payment recorded.',
    msgCreditAdded: 'Credit entry added.',
    msgPartyEntryDeleted: 'Entry deleted.',
    msgCannotDeleteBelowPayments:
      'Cannot delete a due entry that reduces total billed below total payments made. Delete payments first.',
    msgDuplicateParty: 'A party with this name or phone already exists.',

    dueScreenTitle: 'Due Management',
    dueTabTracker: 'Tracker',
    dueTabCustomers: 'Customers',
    dueTabSuppliers: 'Suppliers',
    dueTabByDate: 'By Date',
    dueScopeAll: 'All',
    dueStatusUnpaid: 'Unpaid',
    dueStatusPartial: 'Partial',
    dueStatusPaid: 'Paid',
    dueStatusOverdue: 'Overdue',
    dueDateAll: 'All Dates',
    dueDateToday: 'Today',
    dueDateNext7: 'Next 7 Days',
    dueDateThisMonth: 'This Month',
    dueOriginalLabel: 'Original',
    dueRemainingLabel: 'Remaining',
    dueDateFieldLabel: 'Due Date',
    dueNoItems: 'No due items found.',
    dueDaysOverdueSuffix: 'd overdue',
    dueUndatedLabel: 'No due date',
    dueCollectAction: 'Collect',
    duePayAction: 'Pay',

    invScreenTitle: 'Inventory & Stock',
    invTabProducts: 'Products',
    invTabPurchases: 'Purchases',
    invTabSales: 'Sales',
    invFilterAll: 'All',
    invFilterLow: 'Low Stock',
    invFilterOut: 'Out of Stock',
    invAddProduct: 'Add Product',
    invEditProduct: 'Edit Product',
    invQuickPurchase: 'Purchase',
    invQuickSale: 'Record Sale',
    invAdjustStock: 'Adjust Stock',
    invProductNameLabel: 'Product Name',
    invSkuLabel: 'SKU / Code (Optional)',
    invCategoryLabel: 'Category (Optional)',
    invDescLabel: 'Description (Optional)',
    invUnitLabel: 'Unit',
    invPurchasePriceLabel: 'Purchase Price (৳)',
    invSellingPriceLabel: 'Selling Price (৳)',
    invInitialStockLabel: 'Initial Stock',
    invLowThresholdLabel: 'Low Stock Threshold',
    invStockLabel: 'Current Stock',
    invPotentialSalesLabel: 'Potential Sales',
    invGrossProfitLabel: 'Gross Profit',
    invCogsLabel: 'Cost of Goods Sold (COGS)',
    invInStockBadge: 'In Stock',
    invLowStockBadge: 'Low Stock',
    invOutStockBadge: 'Out of Stock',
    invNoProducts: 'No products added yet.',
    invNoPurchases: 'No purchases recorded yet.',
    invNoSales: 'No sales recorded yet.',
    invSelectProduct: 'Select Product',
    invSelectSupplier: 'Select Supplier',
    invSelectCustomer: 'Select Customer',
    invQuickAddParty: 'Quick Add',
    invQuantityLabel: 'Quantity',
    invUnitPriceLabel: 'Unit Price (৳)',
    invTotalLabel: 'Total Amount',
    invAvailableLabel: 'Available',
    invEstProfitLabel: 'Est. Profit',
    invIncreaseLabel: 'Increase (+)',
    invDecreaseLabel: 'Decrease (−)',
    invMovementsTitle: 'Stock Movements',
    invNoMovements: 'No stock movements yet.',
    invDeleteProductTitle: 'Delete this product?',
    invDeleteProductBody: 'All purchases, sales, and stock movements for this product will be removed. You can Undo right after.',
    invUnitProfitLabel: 'Profit / Unit',
    errProductNameRequired: 'Product name is required.',
    errProductRequired: 'Select a product.',
    errPriceInvalid: 'Enter a valid price.',
    errQtyRequired: 'Quantity is required.',
    errQtyInvalid: 'Enter a valid quantity (up to 3 decimals).',
    errInsufficientStock: 'Insufficient stock available.',
    errSupplierRequiredForCredit: 'Select a supplier for credit purchases.',
    errCustomerRequiredForCredit: 'Select a customer for credit sales.',
    msgProductAdded: 'Product added.',
    msgProductUpdated: 'Product updated.',
    msgProductDeleted: 'Product deleted.',
    msgPurchaseRecorded: 'Purchase saved (weighted-avg cost updated).',
    msgSaleRecorded: 'Sale & COGS saved.',
    msgStockAdjusted: 'Stock adjusted.',

    repScreenTitle: 'Financial Reports',
    repTabOverview: 'Overview',
    repTabDaily: 'Daily',
    repTabMonthly: 'Monthly',
    repTabCustomers: 'Customer Dues',
    repTabSuppliers: 'Supplier Dues',
    repStartDate: 'Start Date',
    repEndDate: 'End Date',
    repClearRange: 'All Dates',
    repOperatingRevenue: 'Operating Revenue',
    repOperatingExpense: 'Operating Expense',
    repCogsLabel: 'Cost of Goods Sold (COGS)',
    repGrossProfit: 'Gross Profit',
    repCashInflow: 'Cash Inflow',
    repCashOutflow: 'Cash Outflow',
    repNetCashFlow: 'Net Cash Flow',
    repCashVsProfitTitle: 'Cash Flow vs. Profit & Loss',
    repSettlementsNote: 'Party settlements count in Cash Flow but are excluded from P&L to avoid double counting.',
    repStockPurchaseAsset: 'Stock Purchases (Asset Outflow)',
    repCreditSalesRev: 'Credit Inventory Sales',
    repDailyBreakdown: 'Daily Breakdown',
    repNoPeriodData: 'No entries found for the selected period.',
    repPeriodPayments: 'Paid in Period',
    repAllTimePaid: 'All-time Paid',

    profTitle: 'Profile & Settings',
    profSetupPrompt: 'Set up your business profile',
    profEditAll: 'Edit Profile',
    profPersonalName: 'Your Name',
    profBusinessName: 'Business Name',
    profBusinessType: 'Business Type',
    profBusinessAddress: 'Address',
    profAvatarSection: 'Avatar / Photo',
    profAvatarNone: 'Default',
    profAvatarMale: 'Male',
    profAvatarFemale: 'Female',
    profUploadPhoto: 'Choose Photo',
    profRemovePhoto: 'Remove',
    profLocalPhotoNote: 'Photos stay strictly on this device and are never uploaded to the cloud.',
    profLanguageSection: 'Language',
    profDiagnosticsToggle: 'PWA & Firebase Diagnostics',
    profRecentlyDeletedTitle: 'Recently Deleted & Recovery',
    profRecentlyDeletedSubtitle: 'Restore soft-deleted transactions, parties, or products.',
    profNoDeletedItems: 'No deleted items available to recover.',
    profRestoreBtn: 'Restore',
    profEntityLabels: {
      TRANSACTION: 'Transaction',
      PARTY: 'Party',
      PARTY_TRANSACTION: 'Party Entry',
      PRODUCT: 'Product',
      PURCHASE: 'Purchase',
      SALE: 'Sale',
      STOCK_MOVEMENT: 'Stock Movement',
    },
    errPersonalNameRequired: 'Your name is required.',
    msgProfileUpdated: 'Profile saved.',
    msgAvatarUpdated: 'Avatar updated.',
    msgPhotoFailed: 'Could not process image.',
    profAboutApp: 'About App',
    profAboutDesc: 'Hisab Bondhu — simple, secure, offline-first accounting for business.',
    profDataScopeTitle: 'Account & Data Isolation',
    profDataScopeBody:
      'Each Google account uses a separate IndexedDB workspace. Guest data is never deleted automatically.',
  },
};
