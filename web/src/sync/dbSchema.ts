import Dexie, { type Table } from 'dexie';
import type {
  LocalAiConversation,
  LocalAiMessage,
} from '../types/ai';
import type {
  LocalStudentLessonProgress,
  LocalStudentPracticeEntry,
  LocalStudentQuizAttempt,
} from '../types/student';
import type {
  LocalInventoryPurchase,
  LocalInventorySale,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalStockMovement,
  LocalTransaction,
  LocalUserProfile,
  MigrationBackupRecord,
  MigrationJournalRecord,
  SyncTombstoneRecord,
} from '../types/sync';

export interface MetaRecord {
  key: string;
  value: string;
  updatedAt: number;
}

/**
 * Global metadata database (never stores user accounting rows).
 * Persists the crash-safe guest migration journal and active workspace metadata.
 */
export class HisabBondhuMetaDb extends Dexie {
  appMeta!: Table<MetaRecord, string>;
  migrationJournal!: Table<MigrationJournalRecord, string>;

  constructor(dbName = 'hisab_bondhu_web') {
    super(dbName);
    this.version(1).stores({
      appMeta: 'key, updatedAt',
    });
    this.version(2).stores({
      appMeta: 'key, updatedAt',
      migrationJournal: 'migrationId, targetUid, state, guestWriteLocked, updatedAtMillis',
    });
  }
}

/**
 * Isolated workspace database used separately for:
 * - Guest Mode: `hisab_bondhu_guest`
 * - Each authenticated Google UID: `hisab_bondhu_u_<uid>`
 *
 * Uses `syncId` as primary key and FK across all Business tables for exact Firestore parity.
 * Version 2 adds strictly device-local Student Mode tables (never synced to Firestore).
 */
export class HisabBondhuWorkspaceDb extends Dexie {
  profile!: Table<LocalUserProfile, 'main'>;
  transactions!: Table<LocalTransaction, string>;
  parties!: Table<LocalParty, string>;
  partyTransactions!: Table<LocalPartyTransaction, string>;
  products!: Table<LocalProduct, string>;
  purchases!: Table<LocalInventoryPurchase, string>;
  sales!: Table<LocalInventorySale, string>;
  stockMovements!: Table<LocalStockMovement, string>;
  syncTombstones!: Table<SyncTombstoneRecord, string>;
  migrationBackups!: Table<MigrationBackupRecord, string>;
  // Phase 4: Local-only Student Mode tables
  studentLessonProgress!: Table<LocalStudentLessonProgress, string>;
  studentQuizAttempts!: Table<LocalStudentQuizAttempt, number>;
  studentPracticeEntries!: Table<LocalStudentPracticeEntry, number>;
  // Phase 5: Local-only AI Assistant conversation tables
  aiConversations!: Table<LocalAiConversation, string>;
  aiMessages!: Table<LocalAiMessage, number>;

  readonly workspaceDbName: string;

  constructor(dbName: string) {
    super(dbName);
    this.workspaceDbName = dbName;
    this.version(1).stores({
      profile: 'key, updatedAtMillis',
      transactions: 'syncId, type, dateEpochMillis, updatedAtMillis',
      parties: 'syncId, type, updatedAtMillis',
      partyTransactions: 'syncId, partySyncId, cashTransactionSyncId, updatedAtMillis',
      products: 'syncId, updatedAtMillis',
      purchases:
        'syncId, productSyncId, supplierSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      sales:
        'syncId, productSyncId, customerSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      stockMovements: 'syncId, productSyncId, dateEpochMillis, updatedAtMillis',
      syncTombstones: 'syncId, entityType, synced, deletedAtMillis',
      migrationBackups: 'migrationId, targetUid, createdAtMillis',
    });
    this.version(2).stores({
      profile: 'key, updatedAtMillis',
      transactions: 'syncId, type, dateEpochMillis, updatedAtMillis',
      parties: 'syncId, type, updatedAtMillis',
      partyTransactions: 'syncId, partySyncId, cashTransactionSyncId, updatedAtMillis',
      products: 'syncId, updatedAtMillis',
      purchases:
        'syncId, productSyncId, supplierSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      sales:
        'syncId, productSyncId, customerSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      stockMovements: 'syncId, productSyncId, dateEpochMillis, updatedAtMillis',
      syncTombstones: 'syncId, entityType, synced, deletedAtMillis',
      migrationBackups: 'migrationId, targetUid, createdAtMillis',
      studentLessonProgress: 'lessonId, completed, lastOpenedAtMillis',
      studentQuizAttempts: '++id, completedAtMillis, levelName, topicId',
      studentPracticeEntries: '++id, createdAtMillis',
    });
    this.version(3).stores({
      profile: 'key, updatedAtMillis',
      transactions: 'syncId, type, dateEpochMillis, updatedAtMillis',
      parties: 'syncId, type, updatedAtMillis',
      partyTransactions: 'syncId, partySyncId, cashTransactionSyncId, updatedAtMillis',
      products: 'syncId, updatedAtMillis',
      purchases:
        'syncId, productSyncId, supplierSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      sales:
        'syncId, productSyncId, customerSyncId, cashTransactionSyncId, partyTransactionSyncId, updatedAtMillis',
      stockMovements: 'syncId, productSyncId, dateEpochMillis, updatedAtMillis',
      syncTombstones: 'syncId, entityType, synced, deletedAtMillis',
      migrationBackups: 'migrationId, targetUid, createdAtMillis',
      studentLessonProgress: 'lessonId, completed, lastOpenedAtMillis',
      studentQuizAttempts: '++id, completedAtMillis, levelName, topicId',
      studentPracticeEntries: '++id, createdAtMillis',
      aiConversations: 'id, mode, updatedAtMillis',
      aiMessages: '++id, conversationId, mode, createdAtMillis',
    });
  }
}

export const GUEST_DB_NAME = 'hisab_bondhu_guest';

export function userWorkspaceDbName(uid: string): string {
  const safe = uid.trim();
  if (!safe || !/^[a-zA-Z0-9_-]+$/.test(safe)) {
    throw new Error(`Invalid Firebase UID for workspace DB: ${uid}`);
  }
  return `hisab_bondhu_u_${safe}`;
}

export const metaDb = new HisabBondhuMetaDb();
