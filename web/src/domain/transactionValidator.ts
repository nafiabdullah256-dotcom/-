import type { LocalTransaction, PaymentMethod, TransactionType } from '../types/sync';
import { categoriesForType } from './categories';
import { parseAmountToPaisa, toSafeInteger } from './currency';

export type TransactionFieldError =
  | 'AMOUNT_REQUIRED'
  | 'AMOUNT_INVALID'
  | 'CATEGORY_REQUIRED'
  | 'DESCRIPTION_REQUIRED'
  | 'DATE_INVALID';

export interface TransactionFormInput {
  type: TransactionType;
  amountInput: string;
  categoryKey: string;
  dateEpochMillis: number;
  description: string;
  partyName: string;
  paymentMethod: PaymentMethod;
}

export type TransactionValidationResult =
  | {
      valid: true;
      data: {
        type: TransactionType;
        amountPaisa: number;
        categoryKey: string;
        dateEpochMillis: number;
        description: string;
        partyName: string;
        paymentMethod: PaymentMethod;
      };
    }
  | {
      valid: false;
      errors: {
        amount?: TransactionFieldError;
        category?: TransactionFieldError;
        description?: TransactionFieldError;
        date?: TransactionFieldError;
      };
    };

export function validateTransactionForm(input: TransactionFormInput): TransactionValidationResult {
  const errors: {
    amount?: TransactionFieldError;
    category?: TransactionFieldError;
    description?: TransactionFieldError;
    date?: TransactionFieldError;
  } = {};

  const trimmedAmount = input.amountInput.trim();
  let parsedPaisa: number | null = null;
  if (!trimmedAmount) {
    errors.amount = 'AMOUNT_REQUIRED';
  } else {
    parsedPaisa = parseAmountToPaisa(trimmedAmount);
    if (parsedPaisa === null) {
      errors.amount = 'AMOUNT_INVALID';
    }
  }

  const validKeys = new Set(categoriesForType(input.type).map((c) => c.key));
  if (!input.categoryKey.trim() || !validKeys.has(input.categoryKey)) {
    errors.category = 'CATEGORY_REQUIRED';
  }

  const trimmedDesc = input.description.trim();
  if (!trimmedDesc) {
    errors.description = 'DESCRIPTION_REQUIRED';
  }

  if (!Number.isSafeInteger(input.dateEpochMillis) || input.dateEpochMillis <= 0) {
    errors.date = 'DATE_INVALID';
  }

  if (Object.keys(errors).length > 0 || parsedPaisa === null) {
    return { valid: false, errors };
  }

  return {
    valid: true,
    data: {
      type: input.type,
      amountPaisa: parsedPaisa,
      categoryKey: input.categoryKey,
      dateEpochMillis: input.dateEpochMillis,
      description: trimmedDesc,
      partyName: input.partyName.trim(),
      paymentMethod: input.paymentMethod,
    },
  };
}

export interface FinancialSummary {
  totalIncomePaisa: number;
  totalExpensePaisa: number;
  totalDuePaisa: number;
  balancePaisa: number;
  incomeCount: number;
  expenseCount: number;
  dueCount: number;
  incomeRatio: number;
  expenseRatio: number;
  duesRatio: number;
}

/**
 * Exact Android FinancialSummary.calculate(records).
 * Balance = Total Income - Total Expenses.
 */
export function calculateFinancialSummary(records: readonly LocalTransaction[]): FinancialSummary {
  let income = 0n;
  let expense = 0n;
  let due = 0n;
  let incomeCount = 0;
  let expenseCount = 0;
  let dueCount = 0;

  for (const r of records) {
    const val = BigInt(r.amountPaisa);
    if (r.type === 'INCOME') {
      income += val;
      incomeCount++;
    } else if (r.type === 'EXPENSE') {
      expense += val;
      expenseCount++;
    } else if (r.type === 'DUE') {
      due += val;
      dueCount++;
    }
  }

  const balance = income - expense;
  const totalMag = income + expense + due;
  let incomeRatio = 0;
  let expenseRatio = 0;
  let duesRatio = 0;
  if (totalMag > 0n) {
    incomeRatio = Number((income * 1000n) / totalMag) / 1000;
    expenseRatio = Number((expense * 1000n) / totalMag) / 1000;
    duesRatio = Number((due * 1000n) / totalMag) / 1000;
  }

  return {
    totalIncomePaisa: toSafeInteger(income, 'totalIncomePaisa'),
    totalExpensePaisa: toSafeInteger(expense, 'totalExpensePaisa'),
    totalDuePaisa: toSafeInteger(due, 'totalDuePaisa'),
    balancePaisa: toSafeInteger(balance, 'balancePaisa'),
    incomeCount,
    expenseCount,
    dueCount,
    incomeRatio,
    expenseRatio,
    duesRatio,
  };
}
