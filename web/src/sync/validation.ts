import { SchemaValidationError } from './errors';
import {
  DEFAULT_AVATARS,
  PARTY_ENTRY_TYPES,
  PARTY_TYPES,
  PAYMENT_METHODS,
  STOCK_MOVEMENT_TYPES,
  SYNC_ID_PREFIX_MAP,
  TRANSACTION_TYPES,
  type DefaultAvatar,
  type PartyEntryType,
  type PartyType,
  type PaymentMethod,
  type StockMovementType,
  type SyncEntityType,
  type TransactionType,
} from '../types/sync';

export const MIN_EPOCH_MILLIS = 0;
export const MAX_EPOCH_MILLIS = 4_102_444_800_000;
export const MAX_AMOUNT_PAISA = 100_000_000_000_000;
export const MAX_QTY_MILLI = 1_000_000_000_000;
export const MIN_SIGNED_QTY_MILLI = -1_000_000_000_000;

const VALID_ID_REGEX = /^[a-zA-Z0-9_-]+$/;
const UTF8_ENCODER = new TextEncoder();

export function utf8ByteLength(value: string): number {
  return UTF8_ENCODER.encode(value).length;
}

/**
 * Generates an Android-compatible syncId matching `SyncIds.newId(prefix)`
 * (`${prefix}_${16 hex chars}`).
 */
export function generateSyncId(entityType: SyncEntityType): string {
  const prefix = SYNC_ID_PREFIX_MAP[entityType];
  const raw =
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID().replace(/-/g, '').slice(0, 16)
      : Array.from({ length: 16 }, () => Math.floor(Math.random() * 16).toString(16)).join('');
  return `${prefix}_${raw}`;
}

/**
 * Strict safe-integer validator. NEVER truncates, rounds, or coerces values.
 * Rejects floats, NaN, +/-Infinity, -0, numeric strings, null, and undefined.
 */
export function assertSafeIntegerInRange(
  value: unknown,
  field: string,
  min: number,
  max: number
): number {
  if (typeof value !== 'number' || !Number.isSafeInteger(value) || Object.is(value, -0)) {
    throw new SchemaValidationError(
      `${field} must be a safe integer (received ${String(value)})`
    );
  }
  if (value < min || value > max) {
    throw new SchemaValidationError(
      `${field} out of bounds [${min}, ${max}] (received ${value})`
    );
  }
  return value;
}

export function assertAmountPaisa(value: unknown, field: string): number {
  return assertSafeIntegerInRange(value, field, 0, MAX_AMOUNT_PAISA);
}

export function assertQtyMilli(value: unknown, field: string): number {
  return assertSafeIntegerInRange(value, field, 0, MAX_QTY_MILLI);
}

export function assertSignedQtyMilli(value: unknown, field: string): number {
  return assertSafeIntegerInRange(value, field, MIN_SIGNED_QTY_MILLI, MAX_QTY_MILLI);
}

export function assertEpochMillis(value: unknown, field: string): number {
  return assertSafeIntegerInRange(value, field, MIN_EPOCH_MILLIS, MAX_EPOCH_MILLIS);
}

export function assertBoolean(value: unknown, field: string): boolean {
  if (typeof value !== 'boolean') {
    throw new SchemaValidationError(`${field} must be a boolean (received ${String(value)})`);
  }
  return value;
}

export function assertValidFirestoreId(value: unknown, field: string): string {
  if (
    typeof value !== 'string' ||
    value.length < 1 ||
    value.length > 128 ||
    !VALID_ID_REGEX.test(value)
  ) {
    throw new SchemaValidationError(
      `${field} is not a valid Firestore ID (received ${String(value)})`
    );
  }
  return value;
}

/**
 * Validates string type and Unicode code-point length.
 * Verified empirically against the Firestore Emulator: rules `string.size()`
 * counts Unicode code points (not UTF-8 bytes), matching Android Bengali text.
 */
export function assertValidString(value: unknown, field: string, maxChars: number): string {
  if (typeof value !== 'string') {
    throw new SchemaValidationError(`${field} must be a string (received ${String(value)})`);
  }
  const codePointLength = Array.from(value).length;
  if (codePointLength > maxChars) {
    throw new SchemaValidationError(
      `${field} exceeds max length ${maxChars} characters (received ${codePointLength})`
    );
  }
  return value;
}

function assertEnum<T extends string>(
  value: unknown,
  field: string,
  allowed: readonly T[]
): T {
  if (typeof value !== 'string' || !allowed.includes(value as T)) {
    throw new SchemaValidationError(
      `${field} must be one of [${allowed.join(', ')}] (received ${String(value)})`
    );
  }
  return value as T;
}

export function assertDefaultAvatar(value: unknown, field = 'defaultAvatar'): DefaultAvatar {
  return assertEnum(value, field, DEFAULT_AVATARS);
}

export function assertTransactionType(value: unknown, field = 'type'): TransactionType {
  return assertEnum(value, field, TRANSACTION_TYPES);
}

export function assertPaymentMethod(value: unknown, field = 'paymentMethod'): PaymentMethod {
  return assertEnum(value, field, PAYMENT_METHODS);
}

export function assertPartyType(value: unknown, field = 'type'): PartyType {
  return assertEnum(value, field, PARTY_TYPES);
}

export function assertPartyEntryType(value: unknown, field = 'entryType'): PartyEntryType {
  return assertEnum(value, field, PARTY_ENTRY_TYPES);
}

export function assertStockMovementType(
  value: unknown,
  field = 'movementType'
): StockMovementType {
  return assertEnum(value, field, STOCK_MOVEMENT_TYPES);
}

/**
 * Monotonic timestamp generator to prevent same-device clock regressions.
 */
export function nextMonotonicEpochMillis(previousMillis: number | null | undefined): number {
  const now = Date.now();
  const prev =
    typeof previousMillis === 'number' && Number.isSafeInteger(previousMillis)
      ? previousMillis
      : 0;
  const candidate = Math.max(now, prev + 1);
  return assertEpochMillis(candidate, 'updatedAtMillis');
}

/**
 * Optional ID helper: returns undefined when omitted, rejects null/invalid strings.
 */
export function assertOptionalFirestoreId(
  value: unknown,
  field: string
): string | undefined {
  if (value === undefined) return undefined;
  return assertValidFirestoreId(value, field);
}

export function assertOptionalEpochMillis(
  value: unknown,
  field: string
): number | undefined {
  if (value === undefined) return undefined;
  return assertEpochMillis(value, field);
}
