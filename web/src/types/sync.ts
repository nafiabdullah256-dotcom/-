export const DEFAULT_AVATARS = ['NONE', 'MALE', 'FEMALE'] as const;
export type DefaultAvatar = (typeof DEFAULT_AVATARS)[number];

export const TRANSACTION_TYPES = ['INCOME', 'EXPENSE', 'DUE'] as const;
export type TransactionType = (typeof TRANSACTION_TYPES)[number];

export const PAYMENT_METHODS = ['CASH', 'BKASH', 'NAGAD', 'BANK', 'CREDIT'] as const;
export type PaymentMethod = (typeof PAYMENT_METHODS)[number];

export const PARTY_TYPES = ['CUSTOMER', 'SUPPLIER'] as const;
export type PartyType = (typeof PARTY_TYPES)[number];

export const PARTY_ENTRY_TYPES = [
  'OPENING_DUE',
  'CREDIT_SALE',
  'PAYMENT_RECEIVED',
  'OPENING_PAYABLE',
  'CREDIT_PURCHASE',
  'PAYMENT_MADE',
] as const;
export type PartyEntryType = (typeof PARTY_ENTRY_TYPES)[number];

export const STOCK_MOVEMENT_TYPES = [
  'INITIAL_STOCK',
  'PURCHASE',
  'SALE',
  'ADJUST_IN',
  'ADJUST_OUT',
] as const;
export type StockMovementType = (typeof STOCK_MOVEMENT_TYPES)[number];

export const SYNC_ENTITY_TYPES = [
  'TRANSACTION',
  'PARTY',
  'PARTY_TRANSACTION',
  'PRODUCT',
  'PURCHASE',
  'SALE',
  'STOCK_MOVEMENT',
] as const;
export type SyncEntityType = (typeof SYNC_ENTITY_TYPES)[number];

export const SYNC_COLLECTION_MAP: Record<SyncEntityType, string> = {
  TRANSACTION: 'transactions',
  PARTY: 'parties',
  PARTY_TRANSACTION: 'party_transactions',
  PRODUCT: 'products',
  PURCHASE: 'inventory_purchases',
  SALE: 'inventory_sales',
  STOCK_MOVEMENT: 'stock_movements',
};

export const SYNC_ID_PREFIX_MAP: Record<SyncEntityType, string> = {
  TRANSACTION: 'tx',
  PARTY: 'pty',
  PARTY_TRANSACTION: 'ptx',
  PRODUCT: 'prd',
  PURCHASE: 'pur',
  SALE: 'sal',
  STOCK_MOVEMENT: 'mov',
};

// --- Local Workspace Records (keyed by syncId, matching Firestore parity) ---

export interface LocalUserProfile {
  key: 'main';
  personalName: string;
  businessType: string;
  businessName: string;
  businessAddress: string;
  defaultAvatar: DefaultAvatar;
  updatedAtMillis: number;
  /** Device-local only — never uploaded to Firestore */
  localAvatarDataUrl?: string | null;
}

export interface LocalTransaction {
  syncId: string;
  type: TransactionType;
  amountPaisa: number;
  categoryKey: string;
  dateEpochMillis: number;
  description: string;
  partyName: string;
  paymentMethod: PaymentMethod;
  referenceCode: string;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LocalParty {
  syncId: string;
  type: PartyType;
  name: string;
  phone: string;
  openingBalancePaisa: number;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LocalPartyTransaction {
  syncId: string;
  partySyncId: string;
  entryType: PartyEntryType;
  amountPaisa: number;
  dateEpochMillis: number;
  note: string;
  cashTransactionSyncId?: string;
  dueDateEpochMillis?: number;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LocalProduct {
  syncId: string;
  name: string;
  sku: string;
  category: string;
  description: string;
  unit: string;
  purchasePricePaisa: number;
  sellingPricePaisa: number;
  stockQuantityMilli: number;
  lowStockThresholdMilli: number;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LocalInventoryPurchase {
  syncId: string;
  productSyncId: string;
  supplierSyncId?: string;
  supplierName: string;
  quantityMilli: number;
  unitPricePaisa: number;
  totalPaisa: number;
  paymentMethod: PaymentMethod;
  cashTransactionSyncId?: string;
  partyTransactionSyncId?: string;
  dateEpochMillis: number;
  note: string;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LocalInventorySale {
  syncId: string;
  productSyncId: string;
  customerSyncId?: string;
  customerName: string;
  quantityMilli: number;
  unitSalePricePaisa: number;
  unitCostPaisa: number;
  totalAmountPaisa: number;
  cogsPaisa: number;
  paymentMethod: PaymentMethod;
  cashTransactionSyncId?: string;
  partyTransactionSyncId?: string;
  dateEpochMillis: number;
  note: string;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface LocalStockMovement {
  syncId: string;
  productSyncId: string;
  movementType: StockMovementType;
  quantityDeltaMilli: number;
  resultingStockMilli: number;
  unitCostPaisa: number;
  note: string;
  dateEpochMillis: number;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface SyncTombstoneRecord {
  syncId: string;
  entityType: SyncEntityType;
  deletedAtMillis: number;
  synced: boolean;
  /** Local-only snapshot for undo/recovery; never uploaded to Firestore */
  previousSnapshotJson?: string;
}

export interface AuthUserInfo {
  uid: string;
  displayName: string;
  email: string;
  photoUrl: string | null;
}

export type SyncStatus =
  | 'GUEST_LOCAL_ONLY'
  | 'IDLE_SYNCED'
  | 'SYNCING'
  | 'OFFLINE_PENDING'
  | 'ACCOUNT_MISMATCH'
  | 'ERROR';

export type SyncErrorKind =
  | 'NONE'
  | 'OFFLINE'
  | 'QUOTA_EXCEEDED'
  | 'PERMISSION_DENIED'
  | 'AUTH_FAILED'
  | 'AUTH_CONFIG_MISSING'
  | 'VALIDATION_ERROR'
  | 'GENERIC';

export interface SyncSummary {
  pushedCount: number;
  pulledCount: number;
  deletedCount: number;
  skippedInvalidCount: number;
  skippedOrphanCount: number;
  syncedAtMillis: number;
}

export interface CloudSyncState {
  user: AuthUserInfo | null;
  status: SyncStatus;
  isOnline: boolean;
  isAuthLoading: boolean;
  lastSyncedAtMillis: number | null;
  pendingTombstoneCount: number;
  previousOwnerEmail: string | null;
  errorKind: SyncErrorKind;
  errorMessage: string | null;
  lastSummary: SyncSummary | null;
}

// --- Guest Migration Journal ---

export type MigrationState =
  | 'IDLE'
  | 'BACKUP_CREATED'
  | 'COPYING_RECORDS'
  | 'VERIFYING_INTEGRITY'
  | 'AWAITING_CLOUD_SYNC'
  | 'READY_TO_CLEAR_GUEST'
  | 'COMPLETED'
  | 'FAILED_RECOVERABLE';

export interface GuestWorkspaceCounts {
  hasProfile: boolean;
  transactions: number;
  parties: number;
  partyTransactions: number;
  products: number;
  purchases: number;
  sales: number;
  stockMovements: number;
  tombstones: number;
  total: number;
}

export interface GuestSnapshotPayload {
  schemaVersion: 1;
  createdAtMillis: number;
  counts: GuestWorkspaceCounts;
  profile: LocalUserProfile | null;
  transactions: LocalTransaction[];
  parties: LocalParty[];
  partyTransactions: LocalPartyTransaction[];
  products: LocalProduct[];
  purchases: LocalInventoryPurchase[];
  sales: LocalInventorySale[];
  stockMovements: LocalStockMovement[];
  tombstones: SyncTombstoneRecord[];
}

export interface MigrationBackupRecord {
  migrationId: string;
  targetUid: string;
  createdAtMillis: number;
  checksumSha256: string;
  counts: GuestWorkspaceCounts;
  snapshotJson: string;
}

export interface MigrationJournalRecord {
  migrationId: string;
  targetUid: string;
  targetEmail: string;
  state: MigrationState;
  guestWriteLocked: boolean;
  checksumSha256: string;
  sourceCounts: GuestWorkspaceCounts;
  copiedCounts: GuestWorkspaceCounts;
  lastCopiedEntity: string | null;
  lastCopiedKey: string | null;
  orphanKeys: string[];
  createdAtMillis: number;
  updatedAtMillis: number;
  verifiedAtMillis: number | null;
  cloudSyncedAtMillis: number | null;
  completedAtMillis: number | null;
  failedState: MigrationState | null;
  failedEntity: string | null;
  failedSyncId: string | null;
  errorKind: SyncErrorKind | null;
  errorMessage: string | null;
}
