import {
  CATEGORY_INVENTORY_PURCHASE,
  CATEGORY_INVENTORY_SALE,
  generateReferenceCode,
} from '../domain/categories';
import {
  computeLineTotalPaisa,
  computeWeightedAverageCostPaisa,
} from '../domain/inventoryCalculator';
import { GUEST_DB_NAME, type HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import {
  serializePartyTransactionCreate,
  serializeProductCreate,
  serializePurchaseCreate,
  serializeSaleCreate,
  serializeStockMovementCreate,
  serializeTransactionCreate,
} from '../sync/serializers';
import { generateSyncId, nextMonotonicEpochMillis } from '../sync/validation';
import type { WorkspaceManager } from '../sync/workspaceManager';
import type {
  LocalInventoryPurchase,
  LocalInventorySale,
  LocalPartyTransaction,
  LocalProduct,
  LocalStockMovement,
  LocalTransaction,
  PaymentMethod,
} from '../types/sync';

const DRY_SENTINELS = { serverTimestamp: () => 0, deleteField: () => undefined };

async function runWrite<T>(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  fn: (targetDb: HisabBondhuWorkspaceDb) => Promise<T>
): Promise<T> {
  if (db.workspaceDbName === GUEST_DB_NAME) {
    return manager.mutateGuestWorkspace(fn);
  }
  return fn(db);
}

export type InventoryOpResult<T = string> =
  | { status: 'SUCCESS'; id: T }
  | { status: 'INSUFFICIENT_STOCK'; availableMilli: number }
  | { status: 'PRODUCT_NOT_FOUND' };

export async function createProductWithInitialStock(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: {
    name: string;
    sku: string;
    category: string;
    description: string;
    unit: string;
    purchasePricePaisa: number;
    sellingPricePaisa: number;
    initialStockMilli: number;
    lowStockThresholdMilli: number;
    initialStockNote: string;
  }
): Promise<LocalProduct> {
  return runWrite(manager, db, async (targetDb) => {
    const now = nextMonotonicEpochMillis(null);
    const product: LocalProduct = {
      syncId: generateSyncId('PRODUCT'),
      name: params.name.trim(),
      sku: params.sku.trim(),
      category: params.category.trim(),
      description: params.description.trim(),
      unit: params.unit,
      purchasePricePaisa: params.purchasePricePaisa,
      sellingPricePaisa: params.sellingPricePaisa,
      stockQuantityMilli: params.initialStockMilli,
      lowStockThresholdMilli: params.lowStockThresholdMilli,
      createdAtMillis: now,
      updatedAtMillis: now,
    };
    serializeProductCreate('schema_check_uid', product, false, DRY_SENTINELS);

    const movement: LocalStockMovement | null =
      params.initialStockMilli > 0
        ? {
            syncId: generateSyncId('STOCK_MOVEMENT'),
            productSyncId: product.syncId,
            movementType: 'INITIAL_STOCK',
            quantityDeltaMilli: params.initialStockMilli,
            resultingStockMilli: params.initialStockMilli,
            unitCostPaisa: params.purchasePricePaisa,
            note: params.initialStockNote.trim(),
            dateEpochMillis: now,
            createdAtMillis: now,
            updatedAtMillis: now,
          }
        : null;
    if (movement) {
      serializeStockMovementCreate('schema_check_uid', movement, DRY_SENTINELS);
    }

    await targetDb.transaction('rw', [targetDb.products, targetDb.stockMovements], async () => {
      await targetDb.products.put(product);
      if (movement) await targetDb.stockMovements.put(movement);
    });
    return product;
  });
}

export async function updateProductDetails(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  productSyncId: string,
  params: {
    name: string;
    sku: string;
    category: string;
    description: string;
    unit: string;
    purchasePricePaisa: number;
    sellingPricePaisa: number;
    lowStockThresholdMilli: number;
  }
): Promise<LocalProduct | null> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.products.get(productSyncId);
    if (!existing) return null;
    const updated: LocalProduct = {
      ...existing,
      name: params.name.trim(),
      sku: params.sku.trim(),
      category: params.category.trim(),
      description: params.description.trim(),
      unit: params.unit,
      purchasePricePaisa: params.purchasePricePaisa,
      sellingPricePaisa: params.sellingPricePaisa,
      lowStockThresholdMilli: params.lowStockThresholdMilli,
      updatedAtMillis: nextMonotonicEpochMillis(existing.updatedAtMillis),
    };
    serializeProductCreate('schema_check_uid', updated, false, DRY_SENTINELS);
    await targetDb.products.put(updated);
    return updated;
  });
}

export async function recordPurchaseAtomically(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: {
    productSyncId: string;
    supplierSyncId?: string;
    supplierName: string;
    quantityMilli: number;
    unitPricePaisa: number;
    totalPaisa: number;
    paymentMethod: PaymentMethod;
    dateEpochMillis: number;
    dueDateEpochMillis?: number;
    note: string;
    cashDescription: string;
  }
): Promise<InventoryOpResult<string>> {
  return runWrite(manager, db, async (targetDb) => {
    return targetDb.transaction(
      'rw',
      [
        targetDb.products,
        targetDb.purchases,
        targetDb.stockMovements,
        targetDb.transactions,
        targetDb.partyTransactions,
      ],
      async () => {
        const product = await targetDb.products.get(params.productSyncId);
        if (!product) return { status: 'PRODUCT_NOT_FOUND' as const };

        const now = nextMonotonicEpochMillis(product.updatedAtMillis);
        const newAvgCost = computeWeightedAverageCostPaisa(
          product.stockQuantityMilli,
          product.purchasePricePaisa,
          params.quantityMilli,
          params.unitPricePaisa
        );
        const newStockMilli = product.stockQuantityMilli + params.quantityMilli;

        let cashTx: LocalTransaction | null = null;
        let partyTx: LocalPartyTransaction | null = null;

        if (params.paymentMethod === 'CREDIT') {
          if (params.supplierSyncId) {
            partyTx = {
              syncId: generateSyncId('PARTY_TRANSACTION'),
              partySyncId: params.supplierSyncId,
              entryType: 'CREDIT_PURCHASE',
              amountPaisa: params.totalPaisa,
              dateEpochMillis: params.dateEpochMillis,
              note: params.note.trim() || params.cashDescription.trim(),
              ...(params.dueDateEpochMillis !== undefined
                ? { dueDateEpochMillis: params.dueDateEpochMillis }
                : {}),
              createdAtMillis: now,
              updatedAtMillis: now,
            };
            serializePartyTransactionCreate('schema_check_uid', partyTx, DRY_SENTINELS);
          }
        } else {
          cashTx = {
            syncId: generateSyncId('TRANSACTION'),
            type: 'EXPENSE',
            amountPaisa: params.totalPaisa,
            categoryKey: CATEGORY_INVENTORY_PURCHASE,
            dateEpochMillis: params.dateEpochMillis,
            description: params.cashDescription.trim(),
            partyName: params.supplierName.trim(),
            paymentMethod: params.paymentMethod,
            referenceCode: generateReferenceCode('EXPENSE'),
            createdAtMillis: now,
            updatedAtMillis: now,
          };
          serializeTransactionCreate('schema_check_uid', cashTx, false, DRY_SENTINELS);
        }

        const purchase: LocalInventoryPurchase = {
          syncId: generateSyncId('PURCHASE'),
          productSyncId: product.syncId,
          ...(params.supplierSyncId ? { supplierSyncId: params.supplierSyncId } : {}),
          supplierName: params.supplierName.trim(),
          quantityMilli: params.quantityMilli,
          unitPricePaisa: params.unitPricePaisa,
          totalPaisa: params.totalPaisa,
          paymentMethod: params.paymentMethod,
          ...(cashTx ? { cashTransactionSyncId: cashTx.syncId } : {}),
          ...(partyTx ? { partyTransactionSyncId: partyTx.syncId } : {}),
          dateEpochMillis: params.dateEpochMillis,
          note: params.note.trim(),
          createdAtMillis: now,
          updatedAtMillis: now,
        };
        serializePurchaseCreate('schema_check_uid', purchase, DRY_SENTINELS);

        const updatedProduct: LocalProduct = {
          ...product,
          purchasePricePaisa: newAvgCost,
          stockQuantityMilli: newStockMilli,
          updatedAtMillis: now,
        };
        serializeProductCreate('schema_check_uid', updatedProduct, false, DRY_SENTINELS);

        const movement: LocalStockMovement = {
          syncId: generateSyncId('STOCK_MOVEMENT'),
          productSyncId: product.syncId,
          movementType: 'PURCHASE',
          quantityDeltaMilli: params.quantityMilli,
          resultingStockMilli: newStockMilli,
          unitCostPaisa: params.unitPricePaisa,
          note: params.note.trim(),
          dateEpochMillis: params.dateEpochMillis,
          createdAtMillis: now,
          updatedAtMillis: now,
        };
        serializeStockMovementCreate('schema_check_uid', movement, DRY_SENTINELS);

        if (cashTx) await targetDb.transactions.put(cashTx);
        if (partyTx) await targetDb.partyTransactions.put(partyTx);
        await targetDb.purchases.put(purchase);
        await targetDb.products.put(updatedProduct);
        await targetDb.stockMovements.put(movement);

        return { status: 'SUCCESS' as const, id: purchase.syncId };
      }
    );
  });
}

export async function recordSaleAtomically(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: {
    productSyncId: string;
    customerSyncId?: string;
    customerName: string;
    quantityMilli: number;
    unitSalePricePaisa: number;
    totalAmountPaisa: number;
    paymentMethod: PaymentMethod;
    dateEpochMillis: number;
    dueDateEpochMillis?: number;
    note: string;
    cashDescription: string;
  }
): Promise<InventoryOpResult<string>> {
  return runWrite(manager, db, async (targetDb) => {
    return targetDb.transaction(
      'rw',
      [
        targetDb.products,
        targetDb.sales,
        targetDb.stockMovements,
        targetDb.transactions,
        targetDb.partyTransactions,
      ],
      async () => {
        const product = await targetDb.products.get(params.productSyncId);
        if (!product) return { status: 'PRODUCT_NOT_FOUND' as const };
        if (params.quantityMilli > product.stockQuantityMilli) {
          return {
            status: 'INSUFFICIENT_STOCK' as const,
            availableMilli: product.stockQuantityMilli,
          };
        }

        const now = nextMonotonicEpochMillis(product.updatedAtMillis);
        const unitCostPaisa = product.purchasePricePaisa;
        const cogsPaisa = computeLineTotalPaisa(params.quantityMilli, unitCostPaisa);
        const newStockMilli = product.stockQuantityMilli - params.quantityMilli;

        let cashTx: LocalTransaction | null = null;
        let partyTx: LocalPartyTransaction | null = null;

        if (params.paymentMethod === 'CREDIT') {
          if (params.customerSyncId) {
            partyTx = {
              syncId: generateSyncId('PARTY_TRANSACTION'),
              partySyncId: params.customerSyncId,
              entryType: 'CREDIT_SALE',
              amountPaisa: params.totalAmountPaisa,
              dateEpochMillis: params.dateEpochMillis,
              note: params.note.trim() || params.cashDescription.trim(),
              ...(params.dueDateEpochMillis !== undefined
                ? { dueDateEpochMillis: params.dueDateEpochMillis }
                : {}),
              createdAtMillis: now,
              updatedAtMillis: now,
            };
            serializePartyTransactionCreate('schema_check_uid', partyTx, DRY_SENTINELS);
          }
        } else {
          cashTx = {
            syncId: generateSyncId('TRANSACTION'),
            type: 'INCOME',
            amountPaisa: params.totalAmountPaisa,
            categoryKey: CATEGORY_INVENTORY_SALE,
            dateEpochMillis: params.dateEpochMillis,
            description: params.cashDescription.trim(),
            partyName: params.customerName.trim(),
            paymentMethod: params.paymentMethod,
            referenceCode: generateReferenceCode('INCOME'),
            createdAtMillis: now,
            updatedAtMillis: now,
          };
          serializeTransactionCreate('schema_check_uid', cashTx, false, DRY_SENTINELS);
        }

        const sale: LocalInventorySale = {
          syncId: generateSyncId('SALE'),
          productSyncId: product.syncId,
          ...(params.customerSyncId ? { customerSyncId: params.customerSyncId } : {}),
          customerName: params.customerName.trim(),
          quantityMilli: params.quantityMilli,
          unitSalePricePaisa: params.unitSalePricePaisa,
          unitCostPaisa,
          totalAmountPaisa: params.totalAmountPaisa,
          cogsPaisa,
          paymentMethod: params.paymentMethod,
          ...(cashTx ? { cashTransactionSyncId: cashTx.syncId } : {}),
          ...(partyTx ? { partyTransactionSyncId: partyTx.syncId } : {}),
          dateEpochMillis: params.dateEpochMillis,
          note: params.note.trim(),
          createdAtMillis: now,
          updatedAtMillis: now,
        };
        serializeSaleCreate('schema_check_uid', sale, DRY_SENTINELS);

        const updatedProduct: LocalProduct = {
          ...product,
          stockQuantityMilli: newStockMilli,
          updatedAtMillis: now,
        };
        serializeProductCreate('schema_check_uid', updatedProduct, false, DRY_SENTINELS);

        const movement: LocalStockMovement = {
          syncId: generateSyncId('STOCK_MOVEMENT'),
          productSyncId: product.syncId,
          movementType: 'SALE',
          quantityDeltaMilli: -params.quantityMilli,
          resultingStockMilli: newStockMilli,
          unitCostPaisa,
          note: params.note.trim(),
          dateEpochMillis: params.dateEpochMillis,
          createdAtMillis: now,
          updatedAtMillis: now,
        };
        serializeStockMovementCreate('schema_check_uid', movement, DRY_SENTINELS);

        if (cashTx) await targetDb.transactions.put(cashTx);
        if (partyTx) await targetDb.partyTransactions.put(partyTx);
        await targetDb.sales.put(sale);
        await targetDb.products.put(updatedProduct);
        await targetDb.stockMovements.put(movement);

        return { status: 'SUCCESS' as const, id: sale.syncId };
      }
    );
  });
}

export async function adjustStockAtomically(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: {
    productSyncId: string;
    isIncrease: boolean;
    quantityMilli: number;
    note: string;
    dateEpochMillis: number;
  }
): Promise<InventoryOpResult<string>> {
  return runWrite(manager, db, async (targetDb) => {
    return targetDb.transaction('rw', [targetDb.products, targetDb.stockMovements], async () => {
      const product = await targetDb.products.get(params.productSyncId);
      if (!product) return { status: 'PRODUCT_NOT_FOUND' as const };
      if (!params.isIncrease && params.quantityMilli > product.stockQuantityMilli) {
        return {
          status: 'INSUFFICIENT_STOCK' as const,
          availableMilli: product.stockQuantityMilli,
        };
      }

      const now = nextMonotonicEpochMillis(product.updatedAtMillis);
      const delta = params.isIncrease ? params.quantityMilli : -params.quantityMilli;
      const newStockMilli = product.stockQuantityMilli + delta;

      const updatedProduct: LocalProduct = {
        ...product,
        stockQuantityMilli: newStockMilli,
        updatedAtMillis: now,
      };
      serializeProductCreate('schema_check_uid', updatedProduct, false, DRY_SENTINELS);

      const movement: LocalStockMovement = {
        syncId: generateSyncId('STOCK_MOVEMENT'),
        productSyncId: product.syncId,
        movementType: params.isIncrease ? 'ADJUST_IN' : 'ADJUST_OUT',
        quantityDeltaMilli: delta,
        resultingStockMilli: newStockMilli,
        unitCostPaisa: product.purchasePricePaisa,
        note: params.note.trim(),
        dateEpochMillis: params.dateEpochMillis,
        createdAtMillis: now,
        updatedAtMillis: now,
      };
      serializeStockMovementCreate('schema_check_uid', movement, DRY_SENTINELS);

      await targetDb.products.put(updatedProduct);
      await targetDb.stockMovements.put(movement);

      return { status: 'SUCCESS' as const, id: movement.syncId };
    });
  });
}

export async function deleteProductWithCascadeSafely(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  productSyncId: string
): Promise<string[]> {
  return runWrite(manager, db, async (targetDb) => {
    return manager.softDeleteProductWithCascadeIds(targetDb, productSyncId);
  });
}
