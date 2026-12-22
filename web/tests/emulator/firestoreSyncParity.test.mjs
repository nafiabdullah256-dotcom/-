import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_RULES_PATH = path.resolve(__dirname, '../../../firestore.rules');

const PROJECT_ID = process.env.GCP_PROJECT || 'demo-hisab-web-p2';
const ALICE_UID = 'alice_web_p2_123';
const BOB_UID = 'bob_web_p2_456';

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085'
).split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync(ROOT_RULES_PATH, 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test('Unauthenticated access and cross-user isolation are strictly denied by unmodified rules', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/transactions`).get());

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = Date.now() - 5000;
  const ts = pastDate(5000);
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_alice_1`).set({
      userId: ALICE_UID,
      type: 'INCOME',
      amountPaisa: 50000,
      categoryKey: 'sales',
      dateEpochMillis: now,
      description: 'নগদ বিক্রি',
      partyName: 'রহিম',
      paymentMethod: 'CASH',
      referenceCode: 'INC-1',
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/transactions/tx_alice_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/transactions/tx_alice_1`).delete());
});

test('All 8 Web schemas pass unmodified firestore.rules including Bengali Unicode and deleteField()', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const createdMs = Date.now() - 10_000;
  const updatedMs = Date.now() - 2_000;
  const createdTs = pastDate(10_000);
  const updatedTs = pastDate(2_000);

  // 1. profile/main
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/main`).set({
      userId: ALICE_UID,
      personalName: 'আব্দুল্লাহ আল মামুন',
      businessType: 'মুদি দোকান',
      businessName: 'মামুন এন্টারপ্রাইজ',
      businessAddress: 'মিরপুর-১০, ঢাকা',
      defaultAvatar: 'MALE',
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // 2. transactions
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_p2_1`).set({
      userId: ALICE_UID,
      type: 'INCOME',
      amountPaisa: 125000,
      categoryKey: 'sales',
      dateEpochMillis: createdMs,
      description: 'বিকাশ বিক্রয়',
      partyName: 'করিম স্টোর',
      paymentMethod: 'BKASH',
      referenceCode: 'INC-101',
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // 3. parties
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/parties/pty_p2_1`).set({
      userId: ALICE_UID,
      type: 'CUSTOMER',
      name: 'করিম স্টোর',
      phone: '01711112222',
      openingBalancePaisa: 50000,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // 4. party_transactions create with optionals, then remove optional via FieldValue.delete()
  const ptxRef = aliceDb.doc(`users/${ALICE_UID}/party_transactions/ptx_p2_1`);
  await assertSucceeds(
    ptxRef.set({
      userId: ALICE_UID,
      partySyncId: 'pty_p2_1',
      entryType: 'PAYMENT_RECEIVED',
      amountPaisa: 25000,
      dateEpochMillis: createdMs,
      note: 'আংশিক পরিশোধ',
      cashTransactionSyncId: 'tx_p2_1',
      dueDateEpochMillis: createdMs + 86_400_000,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  // Test removing optional field via delete (mirrors modular deleteField()) and serverTimestamp()
  const { default: firebase } = await import('firebase/compat/app');
  await import('firebase/compat/firestore');
  await assertSucceeds(
    ptxRef.update({
      cashTransactionSyncId: firebase.firestore.FieldValue.delete(),
      updatedAtMillis: updatedMs,
      updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
    })
  );
  const afterClear = await ptxRef.get();
  assert.equal('cashTransactionSyncId' in afterClear.data(), false);

  // 5. products
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prd_p2_1`).set({
      userId: ALICE_UID,
      name: 'মিনিকেট চাল',
      sku: 'RICE-50KG',
      category: 'চাল',
      description: 'উন্নত মানের চাল',
      unit: 'KG',
      purchasePricePaisa: 6200,
      sellingPricePaisa: 7000,
      stockQuantityMilli: 50000,
      lowStockThresholdMilli: 5000,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // 6. inventory_purchases (optional keys omitted)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/inventory_purchases/pur_p2_1`).set({
      userId: ALICE_UID,
      productSyncId: 'prd_p2_1',
      supplierName: 'আল-আমিন ট্রেডার্স',
      quantityMilli: 10000,
      unitPricePaisa: 6200,
      totalPaisa: 62000,
      paymentMethod: 'CASH',
      dateEpochMillis: createdMs,
      note: 'নগদ ক্রয়',
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // 7. inventory_sales
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/inventory_sales/sal_p2_1`).set({
      userId: ALICE_UID,
      productSyncId: 'prd_p2_1',
      customerSyncId: 'pty_p2_1',
      customerName: 'করিম স্টোর',
      quantityMilli: 2000,
      unitSalePricePaisa: 7000,
      unitCostPaisa: 6200,
      totalAmountPaisa: 14000,
      cogsPaisa: 12400,
      paymentMethod: 'CREDIT',
      dateEpochMillis: createdMs,
      note: 'বাকি বিক্রয়',
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // 8. stock_movements (signed negative delta, no referenceSyncId)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/stock_movements/mov_p2_1`).set({
      userId: ALICE_UID,
      productSyncId: 'prd_p2_1',
      movementType: 'SALE',
      quantityDeltaMilli: -2000,
      resultingStockMilli: 48000,
      unitCostPaisa: 6200,
      note: 'বিক্রি',
      dateEpochMillis: createdMs,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // Soft delete update matches Android
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_p2_1`).update({
      deleted: true,
      updatedAtMillis: updatedMs,
      updatedAt: updatedTs,
    })
  );
});

test('Invalid payloads are rejected by unmodified firestore.rules', async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = Date.now() - 5000;
  const ts = pastDate(5000);

  // Float amountPaisa rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_float`).set({
      userId: ALICE_UID,
      type: 'INCOME',
      amountPaisa: 100.5,
      categoryKey: 'sales',
      dateEpochMillis: now,
      description: 'float',
      partyName: '',
      paymentMethod: 'CASH',
      referenceCode: '',
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Extra local field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_extra`).set({
      id: 1,
      userId: ALICE_UID,
      type: 'INCOME',
      amountPaisa: 1000,
      categoryKey: 'sales',
      dateEpochMillis: now,
      description: 'extra',
      partyName: '',
      paymentMethod: 'CASH',
      referenceCode: '',
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Null optional field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/party_transactions/ptx_null`).set({
      userId: ALICE_UID,
      partySyncId: 'pty_p2_1',
      entryType: 'OPENING_DUE',
      amountPaisa: 1000,
      dateEpochMillis: now,
      note: '',
      cashTransactionSyncId: null,
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Mutating immutable createdAtMillis rejected
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/parties/pty_imm`).set({
      userId: ALICE_UID,
      type: 'SUPPLIER',
      name: 'সাপ্লায়ার',
      phone: '01800000000',
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/parties/pty_imm`).update({
      createdAtMillis: now + 1000,
      updatedAtMillis: now + 1000,
      updatedAt: pastDate(1000),
    })
  );

  // Android placeholder soft-delete doc for transactions passes rules
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_placeholder`).set({
      userId: ALICE_UID,
      type: 'EXPENSE',
      amountPaisa: 0,
      categoryKey: 'other',
      dateEpochMillis: now,
      description: '',
      partyName: '',
      paymentMethod: 'CASH',
      referenceCode: '',
      deleted: true,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Verify Bengali 20 chars (60 UTF-8 bytes) against phone maxLen 40
  const twentyBengaliChars = 'ক'.repeat(20);
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/parties/pty_bn_len`).set({
      userId: ALICE_UID,
      type: 'CUSTOMER',
      name: 'রহিম স্টোর',
      phone: twentyBengaliChars,
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // 41 Bengali chars definitely rejected (> 40)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/parties/pty_bn_too_long`).set({
      userId: ALICE_UID,
      type: 'CUSTOMER',
      name: 'রহিম স্টোর',
      phone: 'ক'.repeat(41),
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
