import { deleteField, serverTimestamp } from 'firebase/firestore';
import { SchemaValidationError } from './errors';
import {
  assertAmountPaisa,
  assertBoolean,
  assertDefaultAvatar,
  assertEpochMillis,
  assertOptionalEpochMillis,
  assertOptionalFirestoreId,
  assertPartyEntryType,
  assertPartyType,
  assertPaymentMethod,
  assertQtyMilli,
  assertSignedQtyMilli,
  assertStockMovementType,
  assertTransactionType,
  assertValidFirestoreId,
  assertValidString,
} from './validation';
import type {
  LocalInventoryPurchase,
  LocalInventorySale,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalStockMovement,
  LocalTransaction,
  LocalUserProfile,
} from '../types/sync';

export interface SentinelFactory {
  serverTimestamp: () => unknown;
  deleteField: () => unknown;
}

export const FIRESTORE_SENTINELS: SentinelFactory = {
  serverTimestamp: () => serverTimestamp(),
  deleteField: () => deleteField(),
};

export interface RemoteDocResult<T> {
  syncId: string;
  deleted: boolean;
  updatedAtMillis: number;
  data: T | null;
}

function asRecord(value: unknown, label: string): Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) {
    throw new SchemaValidationError(`${label} must be an object`);
  }
  return value as Record<string, unknown>;
}

/**
 * Helper to distinguish an intentionally empty profile shell (matches Android `syncProfile`).
 */
export function hasProfileData(profile: LocalUserProfile | null | undefined): boolean {
  if (!profile) return false;
  return (
    profile.personalName.trim().length > 0 ||
    profile.businessName.trim().length > 0 ||
    profile.businessType.trim().length > 0 ||
    profile.businessAddress.trim().length > 0 ||
    profile.defaultAvatar !== 'NONE'
  );
}

// ============================================================
// 1. User Profile (`users/{uid}/profile/main`)
// ============================================================

export function serializeProfileCreate(
  uid: string,
  profile: LocalUserProfile,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  return {
    userId: assertValidFirestoreId(uid, 'userId'),
    personalName: assertValidString(profile.personalName, 'personalName', 160),
    businessType: assertValidString(profile.businessType, 'businessType', 160),
    businessName: assertValidString(profile.businessName, 'businessName', 200),
    businessAddress: assertValidString(profile.businessAddress, 'businessAddress', 400),
    defaultAvatar: assertDefaultAvatar(profile.defaultAvatar),
    updatedAtMillis: assertEpochMillis(profile.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeProfileUpdate(
  profile: LocalUserProfile,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  return {
    personalName: assertValidString(profile.personalName, 'personalName', 160),
    businessType: assertValidString(profile.businessType, 'businessType', 160),
    businessName: assertValidString(profile.businessName, 'businessName', 200),
    businessAddress: assertValidString(profile.businessAddress, 'businessAddress', 400),
    defaultAvatar: assertDefaultAvatar(profile.defaultAvatar),
    updatedAtMillis: assertEpochMillis(profile.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function deserializeProfile(
  raw: unknown,
  existingLocalAvatar?: string | null
): LocalUserProfile {
  const d = asRecord(raw, 'profile');
  return {
    key: 'main',
    personalName: assertValidString(d.personalName, 'personalName', 160),
    businessType: assertValidString(d.businessType, 'businessType', 160),
    businessName: assertValidString(d.businessName, 'businessName', 200),
    businessAddress: assertValidString(d.businessAddress, 'businessAddress', 400),
    defaultAvatar: assertDefaultAvatar(d.defaultAvatar),
    updatedAtMillis: assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis'),
    // Preserve device-local avatar image; never overwrite from cloud
    localAvatarDataUrl: existingLocalAvatar ?? null,
  };
}

// ============================================================
// 2. Business Transactions (`users/{uid}/transactions/{syncId}`)
// ============================================================

export function serializeTransactionCreate(
  uid: string,
  tx: LocalTransaction,
  deleted = false,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(tx.syncId, 'syncId');
  return {
    userId: assertValidFirestoreId(uid, 'userId'),
    type: assertTransactionType(tx.type),
    amountPaisa: assertAmountPaisa(tx.amountPaisa, 'amountPaisa'),
    categoryKey: assertValidString(tx.categoryKey, 'categoryKey', 80),
    dateEpochMillis: assertEpochMillis(tx.dateEpochMillis, 'dateEpochMillis'),
    description: assertValidString(tx.description, 'description', 600),
    partyName: assertValidString(tx.partyName, 'partyName', 200),
    paymentMethod: assertPaymentMethod(tx.paymentMethod),
    referenceCode: assertValidString(tx.referenceCode, 'referenceCode', 80),
    deleted: assertBoolean(deleted, 'deleted'),
    createdAtMillis: assertEpochMillis(tx.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(tx.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeTransactionUpdate(
  tx: LocalTransaction,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(tx.syncId, 'syncId');
  return {
    type: assertTransactionType(tx.type),
    amountPaisa: assertAmountPaisa(tx.amountPaisa, 'amountPaisa'),
    categoryKey: assertValidString(tx.categoryKey, 'categoryKey', 80),
    dateEpochMillis: assertEpochMillis(tx.dateEpochMillis, 'dateEpochMillis'),
    description: assertValidString(tx.description, 'description', 600),
    partyName: assertValidString(tx.partyName, 'partyName', 200),
    paymentMethod: assertPaymentMethod(tx.paymentMethod),
    referenceCode: assertValidString(tx.referenceCode, 'referenceCode', 80),
    deleted: false,
    updatedAtMillis: assertEpochMillis(tx.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeSoftDeleteUpdate(
  deletedAtMillis: number,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  return {
    deleted: true,
    updatedAtMillis: assertEpochMillis(deletedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeDeletedTransactionPlaceholder(
  uid: string,
  syncId: string,
  deletedAtMillis: number,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  return serializeTransactionCreate(
    uid,
    {
      syncId,
      type: 'EXPENSE',
      amountPaisa: 0,
      categoryKey: 'other',
      dateEpochMillis: deletedAtMillis,
      description: '',
      partyName: '',
      paymentMethod: 'CASH',
      referenceCode: '',
      createdAtMillis: deletedAtMillis,
      updatedAtMillis: deletedAtMillis,
    },
    true,
    sentinels
  );
}

export function deserializeTransaction(
  syncId: string,
  raw: unknown
): RemoteDocResult<LocalTransaction> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `transactions/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      type: assertTransactionType(d.type),
      amountPaisa: assertAmountPaisa(d.amountPaisa, 'amountPaisa'),
      categoryKey: assertValidString(d.categoryKey, 'categoryKey', 80),
      dateEpochMillis: assertEpochMillis(d.dateEpochMillis, 'dateEpochMillis'),
      description: assertValidString(d.description, 'description', 600),
      partyName: assertValidString(d.partyName, 'partyName', 200),
      paymentMethod: assertPaymentMethod(d.paymentMethod),
      referenceCode: assertValidString(d.referenceCode, 'referenceCode', 80),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}

// ============================================================
// 3. Parties (`users/{uid}/parties/{syncId}`)
// ============================================================

export function serializePartyCreate(
  uid: string,
  party: LocalParty,
  deleted = false,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(party.syncId, 'syncId');
  return {
    userId: assertValidFirestoreId(uid, 'userId'),
    type: assertPartyType(party.type),
    name: assertValidString(party.name, 'name', 200),
    phone: assertValidString(party.phone, 'phone', 40),
    openingBalancePaisa: assertAmountPaisa(party.openingBalancePaisa, 'openingBalancePaisa'),
    deleted: assertBoolean(deleted, 'deleted'),
    createdAtMillis: assertEpochMillis(party.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(party.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializePartyUpdate(
  party: LocalParty,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(party.syncId, 'syncId');
  return {
    type: assertPartyType(party.type),
    name: assertValidString(party.name, 'name', 200),
    phone: assertValidString(party.phone, 'phone', 40),
    openingBalancePaisa: assertAmountPaisa(party.openingBalancePaisa, 'openingBalancePaisa'),
    deleted: false,
    updatedAtMillis: assertEpochMillis(party.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeDeletedPartyPlaceholder(
  uid: string,
  syncId: string,
  deletedAtMillis: number,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  return serializePartyCreate(
    uid,
    {
      syncId,
      type: 'CUSTOMER',
      name: '',
      phone: '',
      openingBalancePaisa: 0,
      createdAtMillis: deletedAtMillis,
      updatedAtMillis: deletedAtMillis,
    },
    true,
    sentinels
  );
}

export function deserializeParty(syncId: string, raw: unknown): RemoteDocResult<LocalParty> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `parties/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      type: assertPartyType(d.type),
      name: assertValidString(d.name, 'name', 200),
      phone: assertValidString(d.phone, 'phone', 40),
      openingBalancePaisa: assertAmountPaisa(d.openingBalancePaisa, 'openingBalancePaisa'),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}

// ============================================================
// 4. Party Transactions (`users/{uid}/party_transactions/{syncId}`)
// ============================================================

export function serializePartyTransactionCreate(
  uid: string,
  ptx: LocalPartyTransaction,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(ptx.syncId, 'syncId');
  const payload: Record<string, unknown> = {
    userId: assertValidFirestoreId(uid, 'userId'),
    partySyncId: assertValidFirestoreId(ptx.partySyncId, 'partySyncId'),
    entryType: assertPartyEntryType(ptx.entryType),
    amountPaisa: assertAmountPaisa(ptx.amountPaisa, 'amountPaisa'),
    dateEpochMillis: assertEpochMillis(ptx.dateEpochMillis, 'dateEpochMillis'),
    note: assertValidString(ptx.note, 'note', 600),
    deleted: false,
    createdAtMillis: assertEpochMillis(ptx.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(ptx.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
  const cashId = assertOptionalFirestoreId(ptx.cashTransactionSyncId, 'cashTransactionSyncId');
  if (cashId !== undefined) payload.cashTransactionSyncId = cashId;
  const dueDate = assertOptionalEpochMillis(ptx.dueDateEpochMillis, 'dueDateEpochMillis');
  if (dueDate !== undefined) payload.dueDateEpochMillis = dueDate;
  return payload;
}

export function serializePartyTransactionUpdate(
  ptx: LocalPartyTransaction,
  remoteHasKeys: { cashTransactionSyncId?: boolean; dueDateEpochMillis?: boolean } = {},
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(ptx.syncId, 'syncId');
  const payload: Record<string, unknown> = {
    partySyncId: assertValidFirestoreId(ptx.partySyncId, 'partySyncId'),
    entryType: assertPartyEntryType(ptx.entryType),
    amountPaisa: assertAmountPaisa(ptx.amountPaisa, 'amountPaisa'),
    dateEpochMillis: assertEpochMillis(ptx.dateEpochMillis, 'dateEpochMillis'),
    note: assertValidString(ptx.note, 'note', 600),
    deleted: false,
    updatedAtMillis: assertEpochMillis(ptx.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
  const cashId = assertOptionalFirestoreId(ptx.cashTransactionSyncId, 'cashTransactionSyncId');
  if (cashId !== undefined) payload.cashTransactionSyncId = cashId;
  else if (remoteHasKeys.cashTransactionSyncId) payload.cashTransactionSyncId = sentinels.deleteField();

  const dueDate = assertOptionalEpochMillis(ptx.dueDateEpochMillis, 'dueDateEpochMillis');
  if (dueDate !== undefined) payload.dueDateEpochMillis = dueDate;
  else if (remoteHasKeys.dueDateEpochMillis) payload.dueDateEpochMillis = sentinels.deleteField();
  return payload;
}

export function deserializePartyTransaction(
  syncId: string,
  raw: unknown
): RemoteDocResult<LocalPartyTransaction> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `party_transactions/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  const cashTransactionSyncId =
    'cashTransactionSyncId' in d
      ? assertValidFirestoreId(d.cashTransactionSyncId, 'cashTransactionSyncId')
      : undefined;
  const dueDateEpochMillis =
    'dueDateEpochMillis' in d
      ? assertEpochMillis(d.dueDateEpochMillis, 'dueDateEpochMillis')
      : undefined;
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      partySyncId: assertValidFirestoreId(d.partySyncId, 'partySyncId'),
      entryType: assertPartyEntryType(d.entryType),
      amountPaisa: assertAmountPaisa(d.amountPaisa, 'amountPaisa'),
      dateEpochMillis: assertEpochMillis(d.dateEpochMillis, 'dateEpochMillis'),
      note: assertValidString(d.note, 'note', 600),
      ...(cashTransactionSyncId !== undefined ? { cashTransactionSyncId } : {}),
      ...(dueDateEpochMillis !== undefined ? { dueDateEpochMillis } : {}),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}

// ============================================================
// 5. Products (`users/{uid}/products/{syncId}`)
// ============================================================

export function serializeProductCreate(
  uid: string,
  product: LocalProduct,
  deleted = false,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(product.syncId, 'syncId');
  const unit = product.unit.trim().length > 0 ? product.unit : 'PIECE';
  return {
    userId: assertValidFirestoreId(uid, 'userId'),
    name: assertValidString(product.name, 'name', 200),
    sku: assertValidString(product.sku, 'sku', 80),
    category: assertValidString(product.category, 'category', 120),
    description: assertValidString(product.description, 'description', 800),
    unit: assertValidString(unit, 'unit', 40),
    purchasePricePaisa: assertAmountPaisa(product.purchasePricePaisa, 'purchasePricePaisa'),
    sellingPricePaisa: assertAmountPaisa(product.sellingPricePaisa, 'sellingPricePaisa'),
    stockQuantityMilli: assertQtyMilli(product.stockQuantityMilli, 'stockQuantityMilli'),
    lowStockThresholdMilli: assertQtyMilli(
      product.lowStockThresholdMilli,
      'lowStockThresholdMilli'
    ),
    deleted: assertBoolean(deleted, 'deleted'),
    createdAtMillis: assertEpochMillis(product.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(product.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeProductUpdate(
  product: LocalProduct,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(product.syncId, 'syncId');
  const unit = product.unit.trim().length > 0 ? product.unit : 'PIECE';
  return {
    name: assertValidString(product.name, 'name', 200),
    sku: assertValidString(product.sku, 'sku', 80),
    category: assertValidString(product.category, 'category', 120),
    description: assertValidString(product.description, 'description', 800),
    unit: assertValidString(unit, 'unit', 40),
    purchasePricePaisa: assertAmountPaisa(product.purchasePricePaisa, 'purchasePricePaisa'),
    sellingPricePaisa: assertAmountPaisa(product.sellingPricePaisa, 'sellingPricePaisa'),
    stockQuantityMilli: assertQtyMilli(product.stockQuantityMilli, 'stockQuantityMilli'),
    lowStockThresholdMilli: assertQtyMilli(
      product.lowStockThresholdMilli,
      'lowStockThresholdMilli'
    ),
    deleted: false,
    updatedAtMillis: assertEpochMillis(product.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeDeletedProductPlaceholder(
  uid: string,
  syncId: string,
  deletedAtMillis: number,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  return serializeProductCreate(
    uid,
    {
      syncId,
      name: '',
      sku: '',
      category: '',
      description: '',
      unit: 'PIECE',
      purchasePricePaisa: 0,
      sellingPricePaisa: 0,
      stockQuantityMilli: 0,
      lowStockThresholdMilli: 5000,
      createdAtMillis: deletedAtMillis,
      updatedAtMillis: deletedAtMillis,
    },
    true,
    sentinels
  );
}

export function deserializeProduct(syncId: string, raw: unknown): RemoteDocResult<LocalProduct> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `products/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  const rawUnit = assertValidString(d.unit, 'unit', 40);
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      name: assertValidString(d.name, 'name', 200),
      sku: assertValidString(d.sku, 'sku', 80),
      category: assertValidString(d.category, 'category', 120),
      description: assertValidString(d.description, 'description', 800),
      unit: rawUnit.trim().length > 0 ? rawUnit : 'PIECE',
      purchasePricePaisa: assertAmountPaisa(d.purchasePricePaisa, 'purchasePricePaisa'),
      sellingPricePaisa: assertAmountPaisa(d.sellingPricePaisa, 'sellingPricePaisa'),
      stockQuantityMilli: assertQtyMilli(d.stockQuantityMilli, 'stockQuantityMilli'),
      lowStockThresholdMilli: assertQtyMilli(d.lowStockThresholdMilli, 'lowStockThresholdMilli'),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}

// ============================================================
// 6. Inventory Purchases (`users/{uid}/inventory_purchases/{syncId}`)
// ============================================================

export function serializePurchaseCreate(
  uid: string,
  purchase: LocalInventoryPurchase,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(purchase.syncId, 'syncId');
  const payload: Record<string, unknown> = {
    userId: assertValidFirestoreId(uid, 'userId'),
    productSyncId: assertValidFirestoreId(purchase.productSyncId, 'productSyncId'),
    supplierName: assertValidString(purchase.supplierName, 'supplierName', 200),
    quantityMilli: assertQtyMilli(purchase.quantityMilli, 'quantityMilli'),
    unitPricePaisa: assertAmountPaisa(purchase.unitPricePaisa, 'unitPricePaisa'),
    totalPaisa: assertAmountPaisa(purchase.totalPaisa, 'totalPaisa'),
    paymentMethod: assertPaymentMethod(purchase.paymentMethod),
    dateEpochMillis: assertEpochMillis(purchase.dateEpochMillis, 'dateEpochMillis'),
    note: assertValidString(purchase.note, 'note', 600),
    deleted: false,
    createdAtMillis: assertEpochMillis(purchase.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(purchase.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
  const supplierSyncId = assertOptionalFirestoreId(purchase.supplierSyncId, 'supplierSyncId');
  if (supplierSyncId !== undefined) payload.supplierSyncId = supplierSyncId;
  const cashId = assertOptionalFirestoreId(
    purchase.cashTransactionSyncId,
    'cashTransactionSyncId'
  );
  if (cashId !== undefined) payload.cashTransactionSyncId = cashId;
  const ptxId = assertOptionalFirestoreId(
    purchase.partyTransactionSyncId,
    'partyTransactionSyncId'
  );
  if (ptxId !== undefined) payload.partyTransactionSyncId = ptxId;
  return payload;
}

export function serializePurchaseUpdate(
  purchase: LocalInventoryPurchase,
  remoteHasKeys: {
    supplierSyncId?: boolean;
    cashTransactionSyncId?: boolean;
    partyTransactionSyncId?: boolean;
  } = {},
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(purchase.syncId, 'syncId');
  const payload: Record<string, unknown> = {
    productSyncId: assertValidFirestoreId(purchase.productSyncId, 'productSyncId'),
    supplierName: assertValidString(purchase.supplierName, 'supplierName', 200),
    quantityMilli: assertQtyMilli(purchase.quantityMilli, 'quantityMilli'),
    unitPricePaisa: assertAmountPaisa(purchase.unitPricePaisa, 'unitPricePaisa'),
    totalPaisa: assertAmountPaisa(purchase.totalPaisa, 'totalPaisa'),
    paymentMethod: assertPaymentMethod(purchase.paymentMethod),
    dateEpochMillis: assertEpochMillis(purchase.dateEpochMillis, 'dateEpochMillis'),
    note: assertValidString(purchase.note, 'note', 600),
    deleted: false,
    updatedAtMillis: assertEpochMillis(purchase.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
  const supplierSyncId = assertOptionalFirestoreId(purchase.supplierSyncId, 'supplierSyncId');
  if (supplierSyncId !== undefined) payload.supplierSyncId = supplierSyncId;
  else if (remoteHasKeys.supplierSyncId) payload.supplierSyncId = sentinels.deleteField();

  const cashId = assertOptionalFirestoreId(
    purchase.cashTransactionSyncId,
    'cashTransactionSyncId'
  );
  if (cashId !== undefined) payload.cashTransactionSyncId = cashId;
  else if (remoteHasKeys.cashTransactionSyncId)
    payload.cashTransactionSyncId = sentinels.deleteField();

  const ptxId = assertOptionalFirestoreId(
    purchase.partyTransactionSyncId,
    'partyTransactionSyncId'
  );
  if (ptxId !== undefined) payload.partyTransactionSyncId = ptxId;
  else if (remoteHasKeys.partyTransactionSyncId)
    payload.partyTransactionSyncId = sentinels.deleteField();
  return payload;
}

export function deserializePurchase(
  syncId: string,
  raw: unknown
): RemoteDocResult<LocalInventoryPurchase> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `inventory_purchases/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  const supplierSyncId =
    'supplierSyncId' in d ? assertValidFirestoreId(d.supplierSyncId, 'supplierSyncId') : undefined;
  const cashTransactionSyncId =
    'cashTransactionSyncId' in d
      ? assertValidFirestoreId(d.cashTransactionSyncId, 'cashTransactionSyncId')
      : undefined;
  const partyTransactionSyncId =
    'partyTransactionSyncId' in d
      ? assertValidFirestoreId(d.partyTransactionSyncId, 'partyTransactionSyncId')
      : undefined;
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      productSyncId: assertValidFirestoreId(d.productSyncId, 'productSyncId'),
      ...(supplierSyncId !== undefined ? { supplierSyncId } : {}),
      supplierName: assertValidString(d.supplierName, 'supplierName', 200),
      quantityMilli: assertQtyMilli(d.quantityMilli, 'quantityMilli'),
      unitPricePaisa: assertAmountPaisa(d.unitPricePaisa, 'unitPricePaisa'),
      totalPaisa: assertAmountPaisa(d.totalPaisa, 'totalPaisa'),
      paymentMethod: assertPaymentMethod(d.paymentMethod),
      ...(cashTransactionSyncId !== undefined ? { cashTransactionSyncId } : {}),
      ...(partyTransactionSyncId !== undefined ? { partyTransactionSyncId } : {}),
      dateEpochMillis: assertEpochMillis(d.dateEpochMillis, 'dateEpochMillis'),
      note: assertValidString(d.note, 'note', 600),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}

// ============================================================
// 7. Inventory Sales (`users/{uid}/inventory_sales/{syncId}`)
// ============================================================

export function serializeSaleCreate(
  uid: string,
  sale: LocalInventorySale,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(sale.syncId, 'syncId');
  const payload: Record<string, unknown> = {
    userId: assertValidFirestoreId(uid, 'userId'),
    productSyncId: assertValidFirestoreId(sale.productSyncId, 'productSyncId'),
    customerName: assertValidString(sale.customerName, 'customerName', 200),
    quantityMilli: assertQtyMilli(sale.quantityMilli, 'quantityMilli'),
    unitSalePricePaisa: assertAmountPaisa(sale.unitSalePricePaisa, 'unitSalePricePaisa'),
    unitCostPaisa: assertAmountPaisa(sale.unitCostPaisa, 'unitCostPaisa'),
    totalAmountPaisa: assertAmountPaisa(sale.totalAmountPaisa, 'totalAmountPaisa'),
    cogsPaisa: assertAmountPaisa(sale.cogsPaisa, 'cogsPaisa'),
    paymentMethod: assertPaymentMethod(sale.paymentMethod),
    dateEpochMillis: assertEpochMillis(sale.dateEpochMillis, 'dateEpochMillis'),
    note: assertValidString(sale.note, 'note', 600),
    deleted: false,
    createdAtMillis: assertEpochMillis(sale.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(sale.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
  const customerSyncId = assertOptionalFirestoreId(sale.customerSyncId, 'customerSyncId');
  if (customerSyncId !== undefined) payload.customerSyncId = customerSyncId;
  const cashId = assertOptionalFirestoreId(sale.cashTransactionSyncId, 'cashTransactionSyncId');
  if (cashId !== undefined) payload.cashTransactionSyncId = cashId;
  const ptxId = assertOptionalFirestoreId(sale.partyTransactionSyncId, 'partyTransactionSyncId');
  if (ptxId !== undefined) payload.partyTransactionSyncId = ptxId;
  return payload;
}

export function serializeSaleUpdate(
  sale: LocalInventorySale,
  remoteHasKeys: {
    customerSyncId?: boolean;
    cashTransactionSyncId?: boolean;
    partyTransactionSyncId?: boolean;
  } = {},
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(sale.syncId, 'syncId');
  const payload: Record<string, unknown> = {
    productSyncId: assertValidFirestoreId(sale.productSyncId, 'productSyncId'),
    customerName: assertValidString(sale.customerName, 'customerName', 200),
    quantityMilli: assertQtyMilli(sale.quantityMilli, 'quantityMilli'),
    unitSalePricePaisa: assertAmountPaisa(sale.unitSalePricePaisa, 'unitSalePricePaisa'),
    unitCostPaisa: assertAmountPaisa(sale.unitCostPaisa, 'unitCostPaisa'),
    totalAmountPaisa: assertAmountPaisa(sale.totalAmountPaisa, 'totalAmountPaisa'),
    cogsPaisa: assertAmountPaisa(sale.cogsPaisa, 'cogsPaisa'),
    paymentMethod: assertPaymentMethod(sale.paymentMethod),
    dateEpochMillis: assertEpochMillis(sale.dateEpochMillis, 'dateEpochMillis'),
    note: assertValidString(sale.note, 'note', 600),
    deleted: false,
    updatedAtMillis: assertEpochMillis(sale.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
  const customerSyncId = assertOptionalFirestoreId(sale.customerSyncId, 'customerSyncId');
  if (customerSyncId !== undefined) payload.customerSyncId = customerSyncId;
  else if (remoteHasKeys.customerSyncId) payload.customerSyncId = sentinels.deleteField();

  const cashId = assertOptionalFirestoreId(sale.cashTransactionSyncId, 'cashTransactionSyncId');
  if (cashId !== undefined) payload.cashTransactionSyncId = cashId;
  else if (remoteHasKeys.cashTransactionSyncId)
    payload.cashTransactionSyncId = sentinels.deleteField();

  const ptxId = assertOptionalFirestoreId(sale.partyTransactionSyncId, 'partyTransactionSyncId');
  if (ptxId !== undefined) payload.partyTransactionSyncId = ptxId;
  else if (remoteHasKeys.partyTransactionSyncId)
    payload.partyTransactionSyncId = sentinels.deleteField();
  return payload;
}

export function deserializeSale(
  syncId: string,
  raw: unknown
): RemoteDocResult<LocalInventorySale> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `inventory_sales/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  const customerSyncId =
    'customerSyncId' in d ? assertValidFirestoreId(d.customerSyncId, 'customerSyncId') : undefined;
  const cashTransactionSyncId =
    'cashTransactionSyncId' in d
      ? assertValidFirestoreId(d.cashTransactionSyncId, 'cashTransactionSyncId')
      : undefined;
  const partyTransactionSyncId =
    'partyTransactionSyncId' in d
      ? assertValidFirestoreId(d.partyTransactionSyncId, 'partyTransactionSyncId')
      : undefined;
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      productSyncId: assertValidFirestoreId(d.productSyncId, 'productSyncId'),
      ...(customerSyncId !== undefined ? { customerSyncId } : {}),
      customerName: assertValidString(d.customerName, 'customerName', 200),
      quantityMilli: assertQtyMilli(d.quantityMilli, 'quantityMilli'),
      unitSalePricePaisa: assertAmountPaisa(d.unitSalePricePaisa, 'unitSalePricePaisa'),
      unitCostPaisa: assertAmountPaisa(d.unitCostPaisa, 'unitCostPaisa'),
      totalAmountPaisa: assertAmountPaisa(d.totalAmountPaisa, 'totalAmountPaisa'),
      cogsPaisa: assertAmountPaisa(d.cogsPaisa, 'cogsPaisa'),
      paymentMethod: assertPaymentMethod(d.paymentMethod),
      ...(cashTransactionSyncId !== undefined ? { cashTransactionSyncId } : {}),
      ...(partyTransactionSyncId !== undefined ? { partyTransactionSyncId } : {}),
      dateEpochMillis: assertEpochMillis(d.dateEpochMillis, 'dateEpochMillis'),
      note: assertValidString(d.note, 'note', 600),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}

// ============================================================
// 8. Stock Movements (`users/{uid}/stock_movements/{syncId}`)
//    Note: Android CloudSyncRepository omits `referenceSyncId` on writes
//    and ignores it on pull; we match that exact parity.
// ============================================================

export function serializeStockMovementCreate(
  uid: string,
  mov: LocalStockMovement,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(mov.syncId, 'syncId');
  return {
    userId: assertValidFirestoreId(uid, 'userId'),
    productSyncId: assertValidFirestoreId(mov.productSyncId, 'productSyncId'),
    movementType: assertStockMovementType(mov.movementType),
    quantityDeltaMilli: assertSignedQtyMilli(mov.quantityDeltaMilli, 'quantityDeltaMilli'),
    resultingStockMilli: assertQtyMilli(mov.resultingStockMilli, 'resultingStockMilli'),
    unitCostPaisa: assertAmountPaisa(mov.unitCostPaisa, 'unitCostPaisa'),
    note: assertValidString(mov.note, 'note', 600),
    dateEpochMillis: assertEpochMillis(mov.dateEpochMillis, 'dateEpochMillis'),
    deleted: false,
    createdAtMillis: assertEpochMillis(mov.createdAtMillis, 'createdAtMillis'),
    updatedAtMillis: assertEpochMillis(mov.updatedAtMillis, 'updatedAtMillis'),
    createdAt: sentinels.serverTimestamp(),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function serializeStockMovementUpdate(
  mov: LocalStockMovement,
  sentinels: SentinelFactory = FIRESTORE_SENTINELS
): Record<string, unknown> {
  assertValidFirestoreId(mov.syncId, 'syncId');
  return {
    productSyncId: assertValidFirestoreId(mov.productSyncId, 'productSyncId'),
    movementType: assertStockMovementType(mov.movementType),
    quantityDeltaMilli: assertSignedQtyMilli(mov.quantityDeltaMilli, 'quantityDeltaMilli'),
    resultingStockMilli: assertQtyMilli(mov.resultingStockMilli, 'resultingStockMilli'),
    unitCostPaisa: assertAmountPaisa(mov.unitCostPaisa, 'unitCostPaisa'),
    note: assertValidString(mov.note, 'note', 600),
    dateEpochMillis: assertEpochMillis(mov.dateEpochMillis, 'dateEpochMillis'),
    deleted: false,
    updatedAtMillis: assertEpochMillis(mov.updatedAtMillis, 'updatedAtMillis'),
    updatedAt: sentinels.serverTimestamp(),
  };
}

export function deserializeStockMovement(
  syncId: string,
  raw: unknown
): RemoteDocResult<LocalStockMovement> {
  assertValidFirestoreId(syncId, 'syncId');
  const d = asRecord(raw, `stock_movements/${syncId}`);
  const deleted = assertBoolean(d.deleted, 'deleted');
  const updatedAtMillis = assertEpochMillis(d.updatedAtMillis, 'updatedAtMillis');
  if (deleted) {
    return { syncId, deleted: true, updatedAtMillis, data: null };
  }
  return {
    syncId,
    deleted: false,
    updatedAtMillis,
    data: {
      syncId,
      productSyncId: assertValidFirestoreId(d.productSyncId, 'productSyncId'),
      movementType: assertStockMovementType(d.movementType),
      quantityDeltaMilli: assertSignedQtyMilli(d.quantityDeltaMilli, 'quantityDeltaMilli'),
      resultingStockMilli: assertQtyMilli(d.resultingStockMilli, 'resultingStockMilli'),
      unitCostPaisa: assertAmountPaisa(d.unitCostPaisa, 'unitCostPaisa'),
      note: assertValidString(d.note, 'note', 600),
      dateEpochMillis: assertEpochMillis(d.dateEpochMillis, 'dateEpochMillis'),
      createdAtMillis: assertEpochMillis(d.createdAtMillis, 'createdAtMillis'),
      updatedAtMillis,
    },
  };
}
