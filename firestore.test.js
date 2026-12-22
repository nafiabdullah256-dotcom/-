const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hisab_123";
const BOB_UID = "bob_hisab_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsPast(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = Date.now() - 1000;
  const past = tsPast();

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/profile/main`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/transactions/tx_1`).set({
      userId: ALICE_UID,
      type: "INCOME",
      amountPaisa: 10000,
      categoryKey: "sales",
      dateEpochMillis: now,
      description: "Unauthorized",
      partyName: "Karim",
      paymentMethod: "CASH",
      referenceCode: "INC-001",
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's records", async () => {
  const now = Date.now() - 5000;
  const past = tsPast(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/profile/main`).set({
      userId: ALICE_UID,
      personalName: "আব্দুল্লাহ",
      businessType: "মুদি দোকান",
      businessName: "আব্দুল্লাহ স্টোর",
      businessAddress: "ঢাকা",
      defaultAvatar: "MALE",
      updatedAtMillis: now,
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`users/${ALICE_UID}/transactions/tx_alice`).set({
      userId: ALICE_UID,
      type: "INCOME",
      amountPaisa: 50000,
      categoryKey: "sales",
      dateEpochMillis: now,
      description: "বিক্রয়",
      partyName: "রহিম",
      paymentMethod: "CASH",
      referenceCode: "INC-100",
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`users/${ALICE_UID}/parties/party_alice`).set({
      userId: ALICE_UID,
      type: "CUSTOMER",
      name: "করিম স্টোর",
      phone: "01711112222",
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/profile/main`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/transactions/tx_alice`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/parties`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/transactions/tx_alice`).update({
    description: "Hacked",
    updatedAtMillis: Date.now(),
    updatedAt: tsPast(1000),
  }));
  await assertFails(bobDb.doc(`users/${ALICE_UID}/transactions/tx_alice`).delete());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/transactions/tx_bob_inject`).set({
    userId: BOB_UID,
    type: "EXPENSE",
    amountPaisa: 100,
    categoryKey: "rent",
    dateEpochMillis: now,
    description: "Spoof",
    partyName: "",
    paymentMethod: "CASH",
    referenceCode: "EXP-1",
    deleted: false,
    createdAtMillis: now,
    updatedAtMillis: now,
    createdAt: past,
    updatedAt: past,
  }));
});

test("Owner can CRUD profile and all Bengali Unicode accounting & inventory collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const createdMs = Date.now() - 10000;
  const updatedMs = Date.now() - 2000;
  const createdTs = tsPast(10000);
  const updatedTs = tsPast(2000);

  // Profile create + partial update
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/main`).set({
      userId: ALICE_UID,
      personalName: "রহিমা খাতুন",
      businessType: "পাইকারি ব্যবসা",
      businessName: "রহিমা ট্রেডার্স",
      businessAddress: "মিরপুর-১০, ঢাকা",
      defaultAvatar: "FEMALE",
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/main`).update({
      businessName: "রহিমা এন্টারপ্রাইজ",
      updatedAtMillis: updatedMs,
      updatedAt: updatedTs,
    })
  );
  // Only profile/main allowed
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/profile/other`).set({
      userId: ALICE_UID,
      personalName: "Bad",
      businessType: "",
      businessName: "",
      businessAddress: "",
      defaultAvatar: "NONE",
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // Business transaction create + update (tombstone soft delete)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_01`).set({
      userId: ALICE_UID,
      type: "INCOME",
      amountPaisa: 125000,
      categoryKey: "sales",
      dateEpochMillis: createdMs,
      description: "নগদ বিক্রয়",
      partyName: "করিম স্টোর",
      paymentMethod: "BKASH",
      referenceCode: "INC-00001",
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_01`).update({
      deleted: true,
      updatedAtMillis: updatedMs,
      updatedAt: updatedTs,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/transactions`).get());

  // Party + Party transaction (with optional cashTransactionSyncId & dueDateEpochMillis)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/parties/party_01`).set({
      userId: ALICE_UID,
      type: "CUSTOMER",
      name: "মেসার্স করিম স্টোর",
      phone: "01712345678",
      openingBalancePaisa: 50000,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/party_transactions/ptx_01`).set({
      userId: ALICE_UID,
      partySyncId: "party_01",
      entryType: "PAYMENT_RECEIVED",
      amountPaisa: 20000,
      dateEpochMillis: createdMs,
      note: "বিকাশ পেমেন্ট",
      cashTransactionSyncId: "tx_01",
      dueDateEpochMillis: createdMs + 86400000,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  // Optional fields omitted
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/party_transactions/ptx_02`).set({
      userId: ALICE_UID,
      partySyncId: "party_01",
      entryType: "CREDIT_SALE",
      amountPaisa: 30000,
      dateEpochMillis: createdMs,
      note: "বাকি বিক্রয়",
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // Product + Purchase + Sale + Stock Movement
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/products/prod_01`).set({
      userId: ALICE_UID,
      name: "মিনিকেট চাল",
      sku: "RICE-01",
      category: "খাদ্য",
      description: "৫০ কেজি বস্তা",
      unit: "KG",
      purchasePricePaisa: 6500,
      sellingPricePaisa: 7500,
      stockQuantityMilli: 50000,
      lowStockThresholdMilli: 10000,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/inventory_purchases/pur_01`).set({
      userId: ALICE_UID,
      productSyncId: "prod_01",
      supplierSyncId: "party_01",
      supplierName: "সাপ্লায়ার ১",
      quantityMilli: 10000,
      unitPricePaisa: 6500,
      totalPaisa: 65000,
      paymentMethod: "CREDIT",
      partyTransactionSyncId: "ptx_02",
      dateEpochMillis: createdMs,
      note: "নতুন স্টক",
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/inventory_sales/sale_01`).set({
      userId: ALICE_UID,
      productSyncId: "prod_01",
      customerSyncId: "party_01",
      customerName: "করিম স্টোর",
      quantityMilli: 5000,
      unitSalePricePaisa: 7500,
      unitCostPaisa: 6500,
      totalAmountPaisa: 37500,
      cogsPaisa: 32500,
      paymentMethod: "CASH",
      cashTransactionSyncId: "tx_01",
      dateEpochMillis: createdMs,
      note: "খুচরা বিক্রয়",
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/stock_movements/mov_01`).set({
      userId: ALICE_UID,
      productSyncId: "prod_01",
      movementType: "ADJUST_OUT",
      quantityDeltaMilli: -2000,
      resultingStockMilli: 48000,
      unitCostPaisa: 6500,
      referenceSyncId: "sale_01",
      note: "ক্ষতিগ্রস্ত",
      dateEpochMillis: createdMs,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
});

test("Validation & security bounds: reject ghost fields, future timestamps, immutable mutations, and bad types", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const createdMs = Date.now() - 5000;
  const createdTs = tsPast(5000);

  // Reject ghost field ("id" or "isAdmin")
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/parties/party_ghost`).set({
      id: "party_ghost",
      userId: ALICE_UID,
      type: "CUSTOMER",
      name: "Ghost",
      phone: "",
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // Reject future server timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/parties/party_future`).set({
      userId: ALICE_UID,
      type: "CUSTOMER",
      name: "Future",
      phone: "",
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject negative amount
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/transactions/tx_neg`).set({
      userId: ALICE_UID,
      type: "INCOME",
      amountPaisa: -100,
      categoryKey: "sales",
      dateEpochMillis: createdMs,
      description: "Bad",
      partyName: "",
      paymentMethod: "CASH",
      referenceCode: "INC-NEG",
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );

  // Create valid doc then test immutable field lock
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/parties/party_lock`).set({
      userId: ALICE_UID,
      type: "SUPPLIER",
      name: "Valid Supplier",
      phone: "01800000000",
      openingBalancePaisa: 0,
      deleted: false,
      createdAtMillis: createdMs,
      updatedAtMillis: createdMs,
      createdAt: createdTs,
      updatedAt: createdTs,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/parties/party_lock`).update({
      createdAtMillis: createdMs + 1000,
      updatedAtMillis: Date.now() - 1000,
      updatedAt: tsPast(1000),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/parties/party_lock`).update({
      name: "x".repeat(250),
      updatedAtMillis: Date.now() - 1000,
      updatedAt: tsPast(1000),
    })
  );
});
