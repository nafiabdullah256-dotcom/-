import { describe, expect, it } from 'vitest';
import {
  MAX_AMOUNT_PAISA,
  MAX_EPOCH_MILLIS,
  MAX_QTY_MILLI,
  MIN_SIGNED_QTY_MILLI,
  assertAmountPaisa,
  assertEpochMillis,
  assertQtyMilli,
  assertSafeIntegerInRange,
  assertSignedQtyMilli,
  assertValidFirestoreId,
  assertValidString,
  generateSyncId,
  utf8ByteLength,
} from '../../src/sync/validation';
import {
  serializePartyTransactionCreate,
  serializePartyTransactionUpdate,
  serializeProfileCreate,
  serializeStockMovementCreate,
  serializeTransactionCreate,
} from '../../src/sync/serializers';
import { SchemaValidationError } from '../../src/sync/errors';

const TEST_SENTINELS = {
  serverTimestamp: () => ({ __sentinel: 'serverTimestamp' }),
  deleteField: () => ({ __sentinel: 'deleteField' }),
};

describe('Strict safe-integer and schema validation (no silent truncation)', () => {
  it('accepts valid safe integers within bounds', () => {
    expect(assertAmountPaisa(0, 'amountPaisa')).toBe(0);
    expect(assertAmountPaisa(MAX_AMOUNT_PAISA, 'amountPaisa')).toBe(MAX_AMOUNT_PAISA);
    expect(assertQtyMilli(5000, 'stockQuantityMilli')).toBe(5000);
    expect(assertQtyMilli(MAX_QTY_MILLI, 'stockQuantityMilli')).toBe(MAX_QTY_MILLI);
    expect(assertSignedQtyMilli(MIN_SIGNED_QTY_MILLI, 'quantityDeltaMilli')).toBe(
      MIN_SIGNED_QTY_MILLI
    );
    expect(assertEpochMillis(MAX_EPOCH_MILLIS, 'updatedAtMillis')).toBe(MAX_EPOCH_MILLIS);
  });

  it('rejects floats, NaN, Infinity, -0, strings, null, and undefined without truncating', () => {
    const invalidValues: unknown[] = [
      100.5,
      0.01,
      -0.1,
      Number.NaN,
      Number.POSITIVE_INFINITY,
      Number.NEGATIVE_INFINITY,
      -0,
      '100',
      null,
      undefined,
      Number.MAX_SAFE_INTEGER + 1,
    ];

    for (const value of invalidValues) {
      expect(() => assertSafeIntegerInRange(value, 'testField', 0, MAX_AMOUNT_PAISA)).toThrow(
        SchemaValidationError
      );
    }
  });

  it('rejects negative unsigned amounts/quantities and out-of-bounds values', () => {
    expect(() => assertAmountPaisa(-1, 'amountPaisa')).toThrow(SchemaValidationError);
    expect(() => assertAmountPaisa(MAX_AMOUNT_PAISA + 1, 'amountPaisa')).toThrow(
      SchemaValidationError
    );
    expect(() => assertQtyMilli(-1, 'quantityMilli')).toThrow(SchemaValidationError);
    expect(() => assertSignedQtyMilli(MIN_SIGNED_QTY_MILLI - 1, 'quantityDeltaMilli')).toThrow(
      SchemaValidationError
    );
    expect(() => assertEpochMillis(-100, 'dateEpochMillis')).toThrow(SchemaValidationError);
    expect(() => assertEpochMillis(MAX_EPOCH_MILLIS + 1, 'dateEpochMillis')).toThrow(
      SchemaValidationError
    );
  });

  it('validates Bengali strings by Unicode code points matching Firestore rules string.size()', () => {
    const twentyBn = 'ক'.repeat(20); // 20 code points, 60 UTF-8 bytes
    expect(utf8ByteLength(twentyBn)).toBe(60);
    expect(assertValidString(twentyBn, 'phone', 40)).toBe(twentyBn);
    expect(() => assertValidString('ক'.repeat(41), 'phone', 40)).toThrow(SchemaValidationError);
  });

  it('generates Android-compatible syncIds and rejects invalid IDs', () => {
    const id = generateSyncId('TRANSACTION');
    expect(id).toMatch(/^tx_[a-f0-9]{16}$/);
    expect(assertValidFirestoreId(id, 'syncId')).toBe(id);
    expect(() => assertValidFirestoreId('', 'syncId')).toThrow(SchemaValidationError);
    expect(() => assertValidFirestoreId('bad/id', 'syncId')).toThrow(SchemaValidationError);
    expect(() => assertValidFirestoreId('a'.repeat(129), 'syncId')).toThrow(SchemaValidationError);
  });

  it('omits absent optional keys on create and emits deleteField() on update when clearing', () => {
    const created = serializePartyTransactionCreate(
      'alice_uid_123',
      {
        syncId: 'ptx_001',
        partySyncId: 'pty_001',
        entryType: 'PAYMENT_RECEIVED',
        amountPaisa: 25000,
        dateEpochMillis: 1_700_000_000_000,
        note: 'বিকাশ পেমেন্ট',
        createdAtMillis: 1_700_000_000_000,
        updatedAtMillis: 1_700_000_000_000,
      },
      TEST_SENTINELS
    );
    expect('cashTransactionSyncId' in created).toBe(false);
    expect('dueDateEpochMillis' in created).toBe(false);

    const updated = serializePartyTransactionUpdate(
      {
        syncId: 'ptx_001',
        partySyncId: 'pty_001',
        entryType: 'PAYMENT_RECEIVED',
        amountPaisa: 25000,
        dateEpochMillis: 1_700_000_000_000,
        note: 'সংশোধিত',
        createdAtMillis: 1_700_000_000_000,
        updatedAtMillis: 1_700_000_001_000,
      },
      { cashTransactionSyncId: true, dueDateEpochMillis: false },
      TEST_SENTINELS
    );
    expect(updated.cashTransactionSyncId).toEqual({ __sentinel: 'deleteField' });
    expect('dueDateEpochMillis' in updated).toBe(false);
  });

  it('rejects float amountPaisa in transaction serializer and omits referenceSyncId on stock movements', () => {
    expect(() =>
      serializeTransactionCreate(
        'alice_uid_123',
        {
          syncId: 'tx_float',
          type: 'INCOME',
          amountPaisa: 123.45,
          categoryKey: 'sales',
          dateEpochMillis: 1_700_000_000_000,
          description: 'float test',
          partyName: '',
          paymentMethod: 'CASH',
          referenceCode: 'INC-1',
          createdAtMillis: 1_700_000_000_000,
          updatedAtMillis: 1_700_000_000_000,
        },
        false,
        TEST_SENTINELS
      )
    ).toThrow(SchemaValidationError);

    const mov = serializeStockMovementCreate(
      'alice_uid_123',
      {
        syncId: 'mov_001',
        productSyncId: 'prd_001',
        movementType: 'SALE',
        quantityDeltaMilli: -2500,
        resultingStockMilli: 7500,
        unitCostPaisa: 5000,
        note: 'বিক্রি',
        dateEpochMillis: 1_700_000_000_000,
        createdAtMillis: 1_700_000_000_000,
        updatedAtMillis: 1_700_000_000_000,
      },
      TEST_SENTINELS
    );
    expect('referenceSyncId' in mov).toBe(false);
    expect(mov.quantityDeltaMilli).toBe(-2500);

    const prof = serializeProfileCreate(
      'alice_uid_123',
      {
        key: 'main',
        personalName: 'রহিমা',
        businessType: 'মুদি',
        businessName: 'রহিমা স্টোর',
        businessAddress: 'ঢাকা',
        defaultAvatar: 'FEMALE',
        updatedAtMillis: 1_700_000_000_000,
        localAvatarDataUrl: 'data:image/jpeg;base64,SECRET_LOCAL_ONLY',
      },
      TEST_SENTINELS
    );
    expect('localAvatarDataUrl' in prof).toBe(false);
    expect('profileImagePath' in prof).toBe(false);
  });
});
