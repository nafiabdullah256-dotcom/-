import type {
  PracticeJournalEntry,
  StudentInventoryEvent,
  WorkshopAccount,
} from '../../types/student';

/**
 * Curated educational Chart of Accounts & sample Bangladeshi Taka (৳) accounting scenarios
 * for the Student Mode Practical Workshop. Strictly separate from Business Mode records.
 * Mirrors Android `StudentAccountsCatalog.kt` verbatim.
 */
export const STUDENT_WORKSHOP_ACCOUNTS: readonly WorkshopAccount[] = [
  // Assets (1xxx)
  { code: '1010', name: { bn: 'নগদান হিসাব', en: 'Cash A/C' }, category: 'ASSET' },
  { code: '1020', name: { bn: 'ব্যাংক হিসাব', en: 'Bank A/C' }, category: 'ASSET' },
  { code: '1110', name: { bn: 'প্রাপ্য হিসাব (দেনাদার)', en: 'Accounts Receivable' }, category: 'ASSET' },
  { code: '1210', name: { bn: 'মজুদ পণ্য', en: 'Inventory / Stock' }, category: 'ASSET' },
  { code: '1310', name: { bn: 'অগ্রিম খরচ', en: 'Prepaid Expense' }, category: 'ASSET' },
  { code: '1510', name: { bn: 'যন্ত্রপাতি ও আসবাবপত্র', en: 'Furniture & Equipment' }, category: 'ASSET' },
  { code: '1520', name: { bn: 'কম্পিউটার ও অফিস সরঞ্জাম', en: 'Office Computer' }, category: 'ASSET' },
  { code: '1590', name: { bn: 'পুঞ্জীভূত অবচয়', en: 'Accumulated Depreciation' }, category: 'CONTRA_ASSET' },

  // Liabilities (2xxx)
  { code: '2010', name: { bn: 'প্রদেয় হিসাব (পাওনাদার)', en: 'Accounts Payable' }, category: 'LIABILITY' },
  { code: '2110', name: { bn: 'বকেয়া খরচ', en: 'Outstanding Expense' }, category: 'LIABILITY' },
  { code: '2120', name: { bn: 'অনুপার্জিত আয়', en: 'Unearned Revenue' }, category: 'LIABILITY' },
  { code: '2210', name: { bn: 'ব্যাংক ঋণ', en: 'Bank Loan' }, category: 'LIABILITY' },

  // Equity & Drawings (3xxx)
  { code: '3010', name: { bn: 'মূলধন হিসাব', en: "Owner's Capital" }, category: 'EQUITY' },
  { code: '3110', name: { bn: 'উত্তোলন হিসাব', en: 'Drawings' }, category: 'DRAWINGS' },

  // Revenue (4xxx)
  { code: '4010', name: { bn: 'বিক্রয় আয়', en: 'Sales Revenue' }, category: 'REVENUE' },
  { code: '4110', name: { bn: 'সেবা আয়', en: 'Service Income' }, category: 'REVENUE' },
  { code: '4200', name: { bn: 'সম্পদ বিক্রয় লাভ / অন্যান্য আয়', en: 'Gain on Disposal / Other Income' }, category: 'REVENUE' },

  // Expenses (5xxx)
  { code: '5010', name: { bn: 'ক্রয় হিসাব', en: 'Purchases' }, category: 'EXPENSE' },
  { code: '5110', name: { bn: 'ভাড়া খরচ', en: 'Rent Expense' }, category: 'EXPENSE' },
  { code: '5120', name: { bn: 'বেতন খরচ', en: 'Salary Expense' }, category: 'EXPENSE' },
  { code: '5130', name: { bn: 'বিদ্যুৎ ও ইউটিলিটি', en: 'Utilities Expense' }, category: 'EXPENSE' },
  { code: '5210', name: { bn: 'অবচয় খরচ', en: 'Depreciation Expense' }, category: 'EXPENSE' },
  { code: '5310', name: { bn: 'সুদ খরচ', en: 'Interest Expense' }, category: 'EXPENSE' },
  { code: '5410', name: { bn: 'কুঋণ খরচ', en: 'Bad Debt Expense' }, category: 'EXPENSE' },
  { code: '5600', name: { bn: 'সম্পদ বিক্রয় ক্ষতি', en: 'Loss on Disposal' }, category: 'EXPENSE' },
] as const;

export const STUDENT_ACCOUNTS_BY_CODE: Record<string, WorkshopAccount> =
  STUDENT_WORKSHOP_ACCOUNTS.reduce(
    (acc, account) => {
      acc[account.code] = account;
      return acc;
    },
    {} as Record<string, WorkshopAccount>
  );

/**
 * Realistic balanced Month-1 cycle for "Rahman Traders" (৳).
 * Total Debits = Total Credits on every voucher; Trial Balance balances cleanly.
 */
export function getSampleBusinessCycle(baseTimeMillis = Date.now()): PracticeJournalEntry[] {
  return [
    {
      dateLabel: '01 Jan',
      narration: 'নগদ ৳ ২,০০,০০০ মূলধন নিয়ে ব্যবসা শুরু (Started business with cash capital)',
      entryTag: 'CAPITAL',
      lines: [
        { accountCode: '1010', debitPaisa: 20_000_000, creditPaisa: 0 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 20_000_000 },
      ],
      createdAtMillis: baseTimeMillis,
    },
    {
      dateLabel: '03 Jan',
      narration: 'নগদে আসবাবপত্র ক্রয় ৳ ৫০,০০০ (Bought furniture for cash)',
      entryTag: 'ASSET',
      lines: [
        { accountCode: '1510', debitPaisa: 5_000_000, creditPaisa: 0 },
        { accountCode: '1010', debitPaisa: 0, creditPaisa: 5_000_000 },
      ],
      createdAtMillis: baseTimeMillis + 1,
    },
    {
      dateLabel: '05 Jan',
      narration: 'বাকিতে পণ্য ক্রয় ৳ ৬০,০০০ (Credit purchase of goods)',
      entryTag: 'PURCHASE',
      lines: [
        { accountCode: '5010', debitPaisa: 6_000_000, creditPaisa: 0 },
        { accountCode: '2010', debitPaisa: 0, creditPaisa: 6_000_000 },
      ],
      createdAtMillis: baseTimeMillis + 2,
    },
    {
      dateLabel: '10 Jan',
      narration: 'নগদে পণ্য বিক্রয় ৳ ৭৫,০০০ ও বাকিতে ৳ ২৫,০০০ (Cash & credit sales)',
      entryTag: 'SALES',
      lines: [
        { accountCode: '1010', debitPaisa: 7_500_000, creditPaisa: 0 },
        { accountCode: '1110', debitPaisa: 2_500_000, creditPaisa: 0 },
        { accountCode: '4010', debitPaisa: 0, creditPaisa: 10_000_000 },
      ],
      createdAtMillis: baseTimeMillis + 3,
    },
    {
      dateLabel: '15 Jan',
      narration: 'দোকান ভাড়া নগদে পরিশোধ ৳ ১৫,০০০ (Paid shop rent in cash)',
      entryTag: 'EXPENSE',
      lines: [
        { accountCode: '5110', debitPaisa: 1_500_000, creditPaisa: 0 },
        { accountCode: '1010', debitPaisa: 0, creditPaisa: 1_500_000 },
      ],
      createdAtMillis: baseTimeMillis + 4,
    },
    {
      dateLabel: '22 Jan',
      narration: 'পাওনাদারকে নগদ পরিশোধ ৳ ৩০,০০০ (Paid supplier on account)',
      entryTag: 'PAYMENT',
      lines: [
        { accountCode: '2010', debitPaisa: 3_000_000, creditPaisa: 0 },
        { accountCode: '1010', debitPaisa: 0, creditPaisa: 3_000_000 },
      ],
      createdAtMillis: baseTimeMillis + 5,
    },
    {
      dateLabel: '28 Jan',
      narration: 'মালিকের ব্যক্তিগত প্রয়োজনে উত্তোলন ৳ ১০,০০০ (Owner drawings)',
      entryTag: 'DRAWINGS',
      lines: [
        { accountCode: '3110', debitPaisa: 1_000_000, creditPaisa: 0 },
        { accountCode: '1010', debitPaisa: 0, creditPaisa: 1_000_000 },
      ],
      createdAtMillis: baseTimeMillis + 6,
    },
    {
      dateLabel: '31 Jan',
      narration: 'আসবাবপত্রের মাসিক অবচয় সমন্বয় ৳ ৫০০ (Monthly depreciation adjusting entry)',
      entryTag: 'ADJUSTING',
      lines: [
        { accountCode: '5210', debitPaisa: 50_000, creditPaisa: 0 },
        { accountCode: '1590', debitPaisa: 0, creditPaisa: 50_000 },
      ],
      createdAtMillis: baseTimeMillis + 7,
    },
  ];
}

export function getSampleInventoryEvents(): StudentInventoryEvent[] {
  return [
    { label: '01 Jan Purchase', type: 'PURCHASE', quantity: 100, unitCostPaisa: 5_000 },
    { label: '08 Jan Purchase', type: 'PURCHASE', quantity: 50, unitCostPaisa: 6_000 },
    { label: '15 Jan Sale', type: 'SALE', quantity: 120, unitCostPaisa: 0 },
    { label: '22 Jan Purchase', type: 'PURCHASE', quantity: 40, unitCostPaisa: 7_000 },
    { label: '28 Jan Sale', type: 'SALE', quantity: 30, unitCostPaisa: 0 },
  ];
}
