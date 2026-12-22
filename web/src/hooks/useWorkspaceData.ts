import { liveQuery } from 'dexie';
import { useEffect, useMemo, useState } from 'react';
import { computeDueOverview } from '../domain/dueManagementCalculator';
import { computeInventorySummary } from '../domain/inventoryCalculator';
import { buildPartyViewRecords, computePartySummary } from '../domain/partyBalanceCalculator';
import { calculateFinancialSummary } from '../domain/transactionValidator';
import type { HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import type { WorkspaceManager } from '../sync/workspaceManager';
import type {
  LocalInventoryPurchase,
  LocalInventorySale,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalStockMovement,
  LocalTransaction,
  LocalUserProfile,
  SyncTombstoneRecord,
} from '../types/sync';

export interface WorkspaceSnapshot {
  loaded: boolean;
  db: HisabBondhuWorkspaceDb;
  profile: LocalUserProfile;
  transactions: LocalTransaction[];
  parties: LocalParty[];
  partyTransactions: LocalPartyTransaction[];
  products: LocalProduct[];
  purchases: LocalInventoryPurchase[];
  sales: LocalInventorySale[];
  stockMovements: LocalStockMovement[];
  tombstones: SyncTombstoneRecord[];
}

const EMPTY_PROFILE: LocalUserProfile = {
  key: 'main',
  personalName: '',
  businessType: '',
  businessName: '',
  businessAddress: '',
  defaultAvatar: 'NONE',
  updatedAtMillis: 0,
  localAvatarDataUrl: null,
};

/**
 * Subscribes reactively via Dexie `liveQuery` to the active workspace DB.
 * Resets cleanly whenever `workspaceKey` changes so zero cross-account flash occurs.
 */
export function useWorkspaceData(manager: WorkspaceManager, workspaceKey: string) {
  const activeDb = useMemo(() => {
    if (workspaceKey.startsWith('u:')) {
      return manager.openUserWorkspace(workspaceKey.slice(2));
    }
    return manager.openGuestWorkspace();
  }, [manager, workspaceKey]);

  const [snapshot, setSnapshot] = useState<WorkspaceSnapshot>(() => ({
    loaded: false,
    db: activeDb,
    profile: EMPTY_PROFILE,
    transactions: [],
    parties: [],
    partyTransactions: [],
    products: [],
    purchases: [],
    sales: [],
    stockMovements: [],
    tombstones: [],
  }));

  useEffect(() => {
    let active = true;
    setSnapshot((prev) =>
      prev.db.workspaceDbName === activeDb.workspaceDbName
        ? prev
        : {
            loaded: false,
            db: activeDb,
            profile: EMPTY_PROFILE,
            transactions: [],
            parties: [],
            partyTransactions: [],
            products: [],
            purchases: [],
            sales: [],
            stockMovements: [],
            tombstones: [],
          }
    );

    const subscription = liveQuery(async () => {
      const [
        profile,
        transactions,
        parties,
        partyTransactions,
        products,
        purchases,
        sales,
        stockMovements,
        tombstones,
      ] = await Promise.all([
        activeDb.profile.get('main'),
        activeDb.transactions.toArray(),
        activeDb.parties.toArray(),
        activeDb.partyTransactions.toArray(),
        activeDb.products.toArray(),
        activeDb.purchases.toArray(),
        activeDb.sales.toArray(),
        activeDb.stockMovements.toArray(),
        activeDb.syncTombstones.toArray(),
      ]);

      transactions.sort((a, b) =>
        a.dateEpochMillis !== b.dateEpochMillis
          ? b.dateEpochMillis - a.dateEpochMillis
          : b.syncId.localeCompare(a.syncId)
      );
      partyTransactions.sort((a, b) =>
        a.dateEpochMillis !== b.dateEpochMillis
          ? b.dateEpochMillis - a.dateEpochMillis
          : b.syncId.localeCompare(a.syncId)
      );
      products.sort((a, b) => a.name.localeCompare(b.name));
      purchases.sort((a, b) =>
        a.dateEpochMillis !== b.dateEpochMillis
          ? b.dateEpochMillis - a.dateEpochMillis
          : b.syncId.localeCompare(a.syncId)
      );
      sales.sort((a, b) =>
        a.dateEpochMillis !== b.dateEpochMillis
          ? b.dateEpochMillis - a.dateEpochMillis
          : b.syncId.localeCompare(a.syncId)
      );
      stockMovements.sort((a, b) =>
        a.dateEpochMillis !== b.dateEpochMillis
          ? b.dateEpochMillis - a.dateEpochMillis
          : b.syncId.localeCompare(a.syncId)
      );
      tombstones.sort((a, b) => b.deletedAtMillis - a.deletedAtMillis);

      return {
        profile: profile ?? EMPTY_PROFILE,
        transactions,
        parties,
        partyTransactions,
        products,
        purchases,
        sales,
        stockMovements,
        tombstones,
      };
    }).subscribe({
      next: (data) => {
        if (!active) return;
        setSnapshot({
          loaded: true,
          db: activeDb,
          ...data,
        });
      },
      error: (err) => {
        console.error('Workspace liveQuery error:', err);
      },
    });

    return () => {
      active = false;
      subscription.unsubscribe();
    };
  }, [activeDb]);

  const financialSummary = useMemo(
    () => calculateFinancialSummary(snapshot.transactions),
    [snapshot.transactions]
  );

  const partyViews = useMemo(
    () => buildPartyViewRecords(snapshot.parties, snapshot.partyTransactions),
    [snapshot.parties, snapshot.partyTransactions]
  );

  const partySummary = useMemo(() => computePartySummary(partyViews), [partyViews]);

  const dueOverview = useMemo(
    () => computeDueOverview(partyViews, snapshot.partyTransactions),
    [partyViews, snapshot.partyTransactions]
  );

  const inventorySummary = useMemo(
    () => computeInventorySummary(snapshot.products, snapshot.purchases, snapshot.sales),
    [snapshot.products, snapshot.purchases, snapshot.sales]
  );

  // Maps cashTransactionSyncId -> link source so UI can warn & block unsafe direct deletion
  const cashLinks = useMemo(() => {
    const map = new Map<
      string,
      | { kind: 'PARTY_PAYMENT'; partySyncId: string; partyTransactionSyncId: string }
      | { kind: 'INVENTORY_PURCHASE'; productSyncId: string; purchaseSyncId: string }
      | { kind: 'INVENTORY_SALE'; productSyncId: string; saleSyncId: string }
    >();
    for (const pt of snapshot.partyTransactions) {
      if (pt.cashTransactionSyncId) {
        map.set(pt.cashTransactionSyncId, {
          kind: 'PARTY_PAYMENT',
          partySyncId: pt.partySyncId,
          partyTransactionSyncId: pt.syncId,
        });
      }
    }
    for (const pr of snapshot.purchases) {
      if (pr.cashTransactionSyncId) {
        map.set(pr.cashTransactionSyncId, {
          kind: 'INVENTORY_PURCHASE',
          productSyncId: pr.productSyncId,
          purchaseSyncId: pr.syncId,
        });
      }
    }
    for (const sl of snapshot.sales) {
      if (sl.cashTransactionSyncId) {
        map.set(sl.cashTransactionSyncId, {
          kind: 'INVENTORY_SALE',
          productSyncId: sl.productSyncId,
          saleSyncId: sl.syncId,
        });
      }
    }
    return map;
  }, [snapshot.partyTransactions, snapshot.purchases, snapshot.sales]);

  const recoverableTombstones = useMemo(
    () => snapshot.tombstones.filter((t) => Boolean(t.previousSnapshotJson)),
    [snapshot.tombstones]
  );

  return {
    ...snapshot,
    financialSummary,
    partyViews,
    partySummary,
    dueOverview,
    inventorySummary,
    cashLinks,
    recoverableTombstones,
  };
}
