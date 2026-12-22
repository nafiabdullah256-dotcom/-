import type { PartyEntryType } from '../types/sync';
import { normalizeDigits, parseAmountToPaisa, parseNonNegativeAmountToPaisa } from './currency';

export type PartyFormError =
  | 'NAME_REQUIRED'
  | 'PHONE_REQUIRED'
  | 'PHONE_INVALID'
  | 'OPENING_BALANCE_INVALID'
  | 'AMOUNT_REQUIRED'
  | 'AMOUNT_INVALID'
  | 'AMOUNT_EXCEEDS_DUE'
  | 'DATE_INVALID';

export function isPartyPaymentEntry(entryType: PartyEntryType): boolean {
  return entryType === 'PAYMENT_RECEIVED' || entryType === 'PAYMENT_MADE';
}

export function isPartyOpeningEntry(entryType: PartyEntryType): boolean {
  return entryType === 'OPENING_DUE' || entryType === 'OPENING_PAYABLE';
}

export function normalizePhoneDigits(rawPhone: string): string {
  return normalizeDigits(rawPhone)
    .replace(/[\s\-()]/g, '')
    .trim();
}

export interface PartyFormInput {
  isEditing: boolean;
  name: string;
  phone: string;
  openingBalanceInput: string;
}

export type PartyValidationResult =
  | {
      valid: true;
      data: {
        name: string;
        phone: string;
        openingBalancePaisa: number;
      };
    }
  | {
      valid: false;
      errors: {
        name?: PartyFormError;
        phone?: PartyFormError;
        openingBalance?: PartyFormError;
      };
    };

export function validatePartyForm(input: PartyFormInput): PartyValidationResult {
  const errors: {
    name?: PartyFormError;
    phone?: PartyFormError;
    openingBalance?: PartyFormError;
  } = {};

  const trimmedName = input.name.trim();
  if (!trimmedName) {
    errors.name = 'NAME_REQUIRED';
  }

  const normalizedPhone = normalizePhoneDigits(input.phone);
  const digitsOnly = normalizedPhone.startsWith('+') ? normalizedPhone.slice(1) : normalizedPhone;
  if (!input.phone.trim()) {
    errors.phone = 'PHONE_REQUIRED';
  } else if (!/^\d{6,15}$/.test(digitsOnly)) {
    errors.phone = 'PHONE_INVALID';
  }

  let openingPaisa = 0;
  if (!input.isEditing) {
    const parsed = parseNonNegativeAmountToPaisa(input.openingBalanceInput, true);
    if (parsed === null) {
      errors.openingBalance = 'OPENING_BALANCE_INVALID';
    } else {
      openingPaisa = parsed;
    }
  }

  if (Object.keys(errors).length > 0) {
    return { valid: false, errors };
  }

  return {
    valid: true,
    data: {
      name: trimmedName,
      phone: normalizeDigits(input.phone.trim()),
      openingBalancePaisa: openingPaisa,
    },
  };
}

export interface PartyPaymentFormInput {
  entryType: PartyEntryType;
  currentOutstandingPaisa: number;
  amountInput: string;
  dateEpochMillis: number;
  note: string;
}

export type PartyPaymentValidationResult =
  | {
      valid: true;
      data: {
        amountPaisa: number;
        dateEpochMillis: number;
        note: string;
      };
    }
  | {
      valid: false;
      errors: {
        amount?: PartyFormError;
        date?: PartyFormError;
      };
    };

export function validatePartyPaymentForm(
  input: PartyPaymentFormInput
): PartyPaymentValidationResult {
  const errors: {
    amount?: PartyFormError;
    date?: PartyFormError;
  } = {};

  const trimmedAmount = input.amountInput.trim();
  let parsedPaisa: number | null = null;
  if (!trimmedAmount) {
    errors.amount = 'AMOUNT_REQUIRED';
  } else {
    parsedPaisa = parseAmountToPaisa(trimmedAmount);
    if (parsedPaisa === null) {
      errors.amount = 'AMOUNT_INVALID';
    } else if (
      isPartyPaymentEntry(input.entryType) &&
      parsedPaisa > input.currentOutstandingPaisa
    ) {
      errors.amount = 'AMOUNT_EXCEEDS_DUE';
    }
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
      amountPaisa: parsedPaisa,
      dateEpochMillis: input.dateEpochMillis,
      note: input.note.trim(),
    },
  };
}
