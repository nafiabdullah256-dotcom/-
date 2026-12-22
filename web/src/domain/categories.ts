import type { AppLanguage } from '../i18n/strings';
import type { PaymentMethod, StockMovementType, TransactionType } from '../types/sync';

export interface CategoryOption {
  key: string;
  bn: string;
  en: string;
  type: TransactionType;
}

export const CATEGORY_INVENTORY_SALE = 'inventory_sale';
export const CATEGORY_INVENTORY_PURCHASE = 'inventory_purchase';
export const CATEGORY_DUE_COLLECTION = 'due_collection';

export const INCOME_CATEGORIES: readonly CategoryOption[] = [
  { key: 'sales', bn: 'বিক্রয়', en: 'Sales', type: 'INCOME' },
  { key: CATEGORY_INVENTORY_SALE, bn: 'পণ্য বিক্রয় (ইনভেন্টরি)', en: 'Inventory Sale', type: 'INCOME' },
  { key: 'online_sales', bn: 'অনলাইন বিক্রয়', en: 'Online Sales', type: 'INCOME' },
  { key: 'service', bn: 'সেবা আয়', en: 'Service Income', type: 'INCOME' },
  { key: CATEGORY_DUE_COLLECTION, bn: 'বকেয়া আদায়', en: 'Due Collection', type: 'INCOME' },
  { key: 'other_income', bn: 'অন্যান্য আয়', en: 'Other Income', type: 'INCOME' },
];

export const EXPENSE_CATEGORIES: readonly CategoryOption[] = [
  { key: 'purchase', bn: 'পণ্য ক্রয়', en: 'Purchase', type: 'EXPENSE' },
  { key: CATEGORY_INVENTORY_PURCHASE, bn: 'স্টক ক্রয় (সম্পদ)', en: 'Stock Purchase (Asset)', type: 'EXPENSE' },
  { key: 'rent', bn: 'ভাড়া', en: 'Rent', type: 'EXPENSE' },
  { key: 'salary', bn: 'বেতন', en: 'Salary', type: 'EXPENSE' },
  { key: 'utility', bn: 'ইউটিলিটি বিল', en: 'Utilities', type: 'EXPENSE' },
  { key: 'transport', bn: 'পরিবহন', en: 'Transport', type: 'EXPENSE' },
  { key: 'marketing', bn: 'বিপণন', en: 'Marketing', type: 'EXPENSE' },
  { key: 'other_expense', bn: 'অন্যান্য ব্যয়', en: 'Other Expense', type: 'EXPENSE' },
];

export const DUE_CATEGORIES: readonly CategoryOption[] = [
  { key: 'receivable', bn: 'প্রাপ্য হিসাব', en: 'Receivable', type: 'DUE' },
];

export const ALL_CATEGORIES: readonly CategoryOption[] = [
  ...INCOME_CATEGORIES,
  ...EXPENSE_CATEGORIES,
  ...DUE_CATEGORIES,
];

export function categoriesForType(type: TransactionType): readonly CategoryOption[] {
  switch (type) {
    case 'INCOME':
      return INCOME_CATEGORIES;
    case 'EXPENSE':
      return EXPENSE_CATEGORIES;
    case 'DUE':
      return DUE_CATEGORIES;
  }
}

export function categoryLabel(
  key: string,
  type: TransactionType,
  language: AppLanguage
): string {
  const found = ALL_CATEGORIES.find((c) => c.key === key);
  if (found) return found[language];
  const fallback = categoriesForType(type)[0];
  return fallback ? fallback[language] : key;
}

export const PAYMENT_METHOD_LABELS: Record<PaymentMethod, { bn: string; en: string }> = {
  CASH: { bn: 'নগদ', en: 'Cash' },
  BKASH: { bn: 'বিকাশ', en: 'bKash' },
  NAGAD: { bn: 'নগদ (Nagad)', en: 'Nagad' },
  BANK: { bn: 'ব্যাংক', en: 'Bank' },
  CREDIT: { bn: 'বাকি (ক্রেডিট)', en: 'Credit' },
};

export function paymentMethodLabel(method: PaymentMethod, language: AppLanguage): string {
  return PAYMENT_METHOD_LABELS[method][language];
}

export const PRODUCT_UNITS = [
  'PIECE',
  'KG',
  'GRAM',
  'LITER',
  'BOX',
  'PACKET',
  'DOZEN',
  'METER',
] as const;
export type ProductUnit = (typeof PRODUCT_UNITS)[number];

export const PRODUCT_UNIT_LABELS: Record<ProductUnit, { bn: string; en: string }> = {
  PIECE: { bn: 'পিস', en: 'pcs' },
  KG: { bn: 'কেজি', en: 'kg' },
  GRAM: { bn: 'গ্রাম', en: 'g' },
  LITER: { bn: 'লিটার', en: 'L' },
  BOX: { bn: 'বক্স', en: 'box' },
  PACKET: { bn: 'প্যাকেট', en: 'pkt' },
  DOZEN: { bn: 'ডজন', en: 'doz' },
  METER: { bn: 'মিটার', en: 'm' },
};

export function productUnitLabel(unit: string, language: AppLanguage): string {
  const upper = unit.toUpperCase() as ProductUnit;
  return PRODUCT_UNIT_LABELS[upper]?.[language] ?? unit;
}

export const STOCK_MOVEMENT_LABELS: Record<StockMovementType, { bn: string; en: string }> = {
  INITIAL_STOCK: { bn: 'প্রারম্ভিক স্টক', en: 'Initial Stock' },
  PURCHASE: { bn: 'পণ্য ক্রয়', en: 'Purchase' },
  SALE: { bn: 'পণ্য বিক্রয়', en: 'Sale' },
  ADJUST_IN: { bn: 'স্টক বৃদ্ধি', en: 'Adjustment (+)' },
  ADJUST_OUT: { bn: 'স্টক হ্রাস', en: 'Adjustment (−)' },
};

export function stockMovementLabel(type: StockMovementType, language: AppLanguage): string {
  return STOCK_MOVEMENT_LABELS[type][language];
}

export const SUGGESTED_BUSINESS_TYPES: ReadonlyArray<{ bn: string; en: string }> = [
  { bn: 'মুদি দোকান', en: 'Retail Shop' },
  { bn: 'পাইকারি ব্যবসা', en: 'Wholesale' },
  { bn: 'অনলাইন শপ', en: 'Online Shop' },
  { bn: 'ফার্মেসি', en: 'Pharmacy' },
  { bn: 'রেস্টুরেন্ট', en: 'Restaurant' },
  { bn: 'সেবা / সার্ভিস', en: 'Service' },
];

export function generateReferenceCode(type: TransactionType): string {
  const prefix = type === 'INCOME' ? 'INC' : type === 'EXPENSE' ? 'EXP' : 'DUE';
  const suffix = String(Date.now() % 100000).padStart(5, '0');
  return `${prefix}-${suffix}`;
}
