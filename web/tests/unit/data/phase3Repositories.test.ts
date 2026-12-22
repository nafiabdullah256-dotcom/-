import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
  safeDeleteBusinessTransaction,
  saveBusinessTransaction,
} from '../../../src/data/businessRepository';
import {
  adjustStockAtomically,
  createProductWithInitialStock,
  deleteProductWithCascadeSafely,
  recordPurchaseAtomically,
  recordSaleAtomically,
} from '../../../src/data/inventoryRepository';
import {
  addPartyEntry,
  createPartyWithOpening,
  createQuickParty,
  deletePartyEntrySafely,
  deletePartyWithCascadeSafely,
} from '../../../src/data/partyRepository';
import { GuestMigrationLockError } from '../../../src/sync/errors';
import { HisabBondhuMetaDb } from '../../../src/sync/dbSchema';
import { WorkspaceManager } from '../../../src/sync/workspaceManager';

const NOW = new Date(2026, 5, 15, 12, 0, 0, 0).getTime();

describe('Phase 3 Atomic Repositories & Safety Guards', () => {
  let manager: WorkspaceManager;
  let metaDb: HisabBondhuMetaDb;

  beforeEach(async () => {
    metaDb = new HisabBondhuMetaDb(`hisab_bondhu_meta_p3_test_${Date.now()}_${Math.random()}`);
    manager = new WorkspaceManager(metaDb);
    const guestDb = manager.openGuestWorkspace();
    await guestDb.open();
    await guestDb.transaction(
      'rw',
      [
        guestDb.profile,
        guestDb.transactions,
        guestDb.parties,
        guestDb.partyTransactions,
        guestDb.products,
        guestDb.purchases,
        guestDb.sales,
        guestDb.stockMovements,
        guestDb.syncTombstones,
      ],
      async () => {
        await Promise.all([
          guestDb.profile.clear(),
          guestDb.transactions.clear(),
          guestDb.parties.clear(),
          guestDb.partyTransactions.clear(),
          guestDb.products.clear(),
          guestDb.purchases.clear(),
          guestDb.sales.clear(),
          guestDb.stockMovements.clear(),
          guestDb.syncTombstones.clear(),
        ]);
      }
    );
  });

  afterEach(async () => {
    manager.closeAll();
    await metaDb.delete();
  });

  it('blocks direct deletion of cash transactions linked to party payments, then deletes atomically from party side and restores via group Undo', async () => {
    const db = manager.openGuestWorkspace();
    const party = await createPartyWithOpening(manager, db, {
      type: 'CUSTOMER',
      name: 'কামাল ট্রেডার্স',
      phone: '01711112222',
      openingBalancePaisa: 100000,
    });

    const payEntry = await addPartyEntry(manager, db, {
      partySyncId: party.syncId,
      partyName: party.name,
      entryType: 'PAYMENT_RECEIVED',
      amountPaisa: 40000,
      dateEpochMillis: NOW,
      note: 'Cash collected',
      alsoRecordInCashLedger: true,
      cashPaymentMethod: 'CASH',
    });
    expect(payEntry.cashTransactionSyncId).toBeTruthy();

    // Direct cash delete must be blocked
    const blocked = await safeDeleteBusinessTransaction(
      manager,
      db,
      payEntry.cashTransactionSyncId!
    );
    expect(blocked.status).toBe('BLOCKED_LINKED');
    expect(await db.transactions.get(payEntry.cashTransactionSyncId!)).toBeTruthy();

    // Deleting the opening due entry below total paid (0 < 400) must be blocked
    const entries = await db.partyTransactions.where('partySyncId').equals(party.syncId).toArray();
    const opening = entries.find((e) => e.entryType === 'OPENING_DUE')!;
    const belowGuard = await deletePartyEntrySafely(manager, db, opening.syncId);
    expect(belowGuard.status).toBe('BLOCKED_BELOW_PAYMENTS');

    // Deleting payment entry from Party side deletes linked cash row atomically
    const delRes = await deletePartyEntrySafely(manager, db, payEntry.syncId);
    expect(delRes.status).toBe('DELETED');
    if (delRes.status === 'DELETED') {
      expect(delRes.deletedSyncIds.length).toBe(2);
      expect(await db.partyTransactions.get(payEntry.syncId)).toBeUndefined();
      expect(await db.transactions.get(payEntry.cashTransactionSyncId!)).toBeUndefined();

      // Grouped Undo restores both records atomically
      const restored = await manager.restoreTombstoneGroup(db, delRes.deletedSyncIds);
      expect(restored).toBe(2);
      expect(await db.partyTransactions.get(payEntry.syncId)).toBeTruthy();
      expect(await db.transactions.get(payEntry.cashTransactionSyncId!)).toBeTruthy();
    }
  });

  it('prevents duplicate quick-party creation', async () => {
    const db = manager.openGuestWorkspace();
    const first = await createQuickParty(manager, db, {
      type: 'SUPPLIER',
      name: 'আল-আমিন',
      phone: '01811223344',
    });
    expect(first.status).toBe('CREATED');

    const dup = await createQuickParty(manager, db, {
      type: 'SUPPLIER',
      name: 'অন্য নাম',
      phone: '০১৮১১-২২৩৩৪৪',
    });
    expect(dup.status).toBe('DUPLICATE');
  });

  it('handles atomic purchase weighted-avg cost, sale COGS + stock guard, adjustment, and cascade delete/restore', async () => {
    const db = manager.openGuestWorkspace();
    const product = await createProductWithInitialStock(manager, db, {
      name: 'মিনিকেট চাল',
      sku: 'RICE-1',
      category: 'চাল',
      description: '',
      unit: 'KG',
      purchasePricePaisa: 6000,
      sellingPricePaisa: 7500,
      initialStockMilli: 10000, // 10 kg @ 60 BDT
      lowStockThresholdMilli: 5000,
      initialStockNote: 'Opening',
    });

    // Purchase 10 kg @ 80 BDT => weighted avg = 70 BDT (7000 paisa), stock = 20 kg
    const purRes = await recordPurchaseAtomically(manager, db, {
      productSyncId: product.syncId,
      supplierName: 'Cash Supplier',
      quantityMilli: 10000,
      unitPricePaisa: 8000,
      totalPaisa: 80000,
      paymentMethod: 'CASH',
      dateEpochMillis: NOW,
      note: '',
      cashDescription: 'Buy Rice',
    });
    expect(purRes.status).toBe('SUCCESS');

    const afterPur = (await db.products.get(product.syncId))!;
    expect(afterPur.stockQuantityMilli).toBe(20000);
    expect(afterPur.purchasePricePaisa).toBe(7000);

    // Oversell blocked
    const oversell = await recordSaleAtomically(manager, db, {
      productSyncId: product.syncId,
      customerName: '',
      quantityMilli: 25000,
      unitSalePricePaisa: 7500,
      totalAmountPaisa: 187500,
      paymentMethod: 'CASH',
      dateEpochMillis: NOW,
      note: '',
      cashDescription: 'Too big',
    });
    expect(oversell.status).toBe('INSUFFICIENT_STOCK');

    // Valid sale of 5 kg @ 75 BDT => COGS = 5 * 70 = 350 BDT (35000 paisa), stock = 15 kg
    const saleRes = await recordSaleAtomically(manager, db, {
      productSyncId: product.syncId,
      customerName: '',
      quantityMilli: 5000,
      unitSalePricePaisa: 7500,
      totalAmountPaisa: 37500,
      paymentMethod: 'CASH',
      dateEpochMillis: NOW,
      note: '',
      cashDescription: 'Sell Rice',
    });
    expect(saleRes.status).toBe('SUCCESS');
    if (saleRes.status === 'SUCCESS') {
      const sale = (await db.sales.get(saleRes.id))!;
      expect(sale.unitCostPaisa).toBe(7000);
      expect(sale.cogsPaisa).toBe(35000);
      // Direct deletion of inventory-linked cash tx must be blocked
      const blockedSaleTx = await safeDeleteBusinessTransaction(
        manager,
        db,
        sale.cashTransactionSyncId!
      );
      expect(blockedSaleTx.status).toBe('BLOCKED_LINKED');
    }

    // Adjustment decrease beyond stock blocked
    const badAdj = await adjustStockAtomically(manager, db, {
      productSyncId: product.syncId,
      isIncrease: false,
      quantityMilli: 20000,
      note: 'Too much',
      dateEpochMillis: NOW,
    });
    expect(badAdj.status).toBe('INSUFFICIENT_STOCK');

    // Cascade delete & restore
    const deletedIds = await deleteProductWithCascadeSafely(manager, db, product.syncId);
    expect(deletedIds.length).toBeGreaterThanOrEqual(5); // product + pur + sal + 3 movements
    expect(await db.products.get(product.syncId)).toBeUndefined();

    const restoredCount = await manager.restoreTombstoneGroup(db, deletedIds);
    expect(restoredCount).toBe(deletedIds.length);
    expect(await db.products.get(product.syncId)).toBeTruthy();
  });

  it('cascade-deletes and restores a party cleanly', async () => {
    const db = manager.openGuestWorkspace();
    const party = await createPartyWithOpening(manager, db, {
      type: 'SUPPLIER',
      name: 'Supplier X',
      phone: '01911000000',
      openingBalancePaisa: 50000,
    });
    const ids = await deletePartyWithCascadeSafely(manager, db, party.syncId);
    expect(ids.length).toBe(2);
    expect(await db.parties.get(party.syncId)).toBeUndefined();
    await manager.restoreTombstoneGroup(db, ids);
    expect(await db.parties.get(party.syncId)).toBeTruthy();
  });

  it('rejects guest business writes while guest migration write lock is active', async () => {
    const db = manager.openGuestWorkspace();
    await manager.meta.migrationJournal.put({
      migrationId: 'mig_test_1',
      targetUid: 'uid_target',
      targetEmail: 'test@example.com',
      state: 'COPYING_RECORDS',
      guestWriteLocked: true,
      backupId: 'bak_1',
      expectedCounts: {
        profile: false,
        transactions: 0,
        parties: 0,
        partyTransactions: 0,
        products: 0,
        purchases: 0,
        sales: 0,
        stockMovements: 0,
        tombstones: 0,
        total: 0,
      },
      copiedCounts: {
        profile: false,
        transactions: 0,
        parties: 0,
        partyTransactions: 0,
        products: 0,
        purchases: 0,
        sales: 0,
        stockMovements: 0,
        tombstones: 0,
        total: 0,
      },
      copiedSyncIds: [],
      integrityVerified: false,
      cloudSyncVerified: false,
      guestClearConfirmed: false,
      lastError: null,
      startedAtMillis: NOW,
      updatedAtMillis: NOW,
    });

    await expect(
      saveBusinessTransaction(manager, db, {
        type: 'INCOME',
        amountPaisa: 10000,
        categoryKey: 'sales',
        dateEpochMillis: NOW,
        description: 'Blocked during migration',
        partyName: '',
        paymentMethod: 'CASH',
      })
    ).rejects.toBeInstanceOf(GuestMigrationLockError);

    await manager.meta.migrationJournal.update('mig_test_1', {
      state: 'COMPLETED',
      guestWriteLocked: false,
      updatedAtMillis: NOW + 1000,
    });

    const saved = await saveBusinessTransaction(manager, db, {
      type: 'INCOME',
      amountPaisa: 10000,
      categoryKey: 'sales',
      dateEpochMillis: NOW,
      description: 'Allowed after unlock',
      partyName: '',
      paymentMethod: 'CASH',
    });
    expect(saved.syncId).toBeTruthy();
  });
});
