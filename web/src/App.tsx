import { Suspense, lazy, useCallback, useEffect, useMemo, useState } from 'react';
import { WifiOff } from 'lucide-react';
import { AppHeader } from './components/AppHeader';
import { GuestMigrationModal } from './components/GuestMigrationModal';
import {
  BottomNav,
  SideRailNav,
  StudentBottomNav,
  StudentSideRailNav,
  type ShellTab,
} from './components/NavShell';
import { SyncStatusBanner } from './components/SyncStatusBanner';
import {
  PurchaseFormSheet,
  SaleFormSheet,
  StockAdjustmentSheet,
} from './components/business/InventoryOpSheets';
import { PartyFormSheet } from './components/business/PartyFormSheet';
import { PartyPaymentSheet } from './components/business/PartyPaymentSheet';
import { ProductFormSheet } from './components/business/ProductFormSheet';
import { TransactionDetailSheet } from './components/business/TransactionDetailSheet';
import { TransactionFormSheet } from './components/business/TransactionFormSheet';
import { ProfileEditSheet } from './components/profile/ProfileEditSheet';
import { RecentlyDeletedSheet } from './components/profile/RecentlyDeletedSheet';
import { ConfirmDialog, ToastHost } from './components/ui/CommonControls';
import { getFirebaseEnvStatus } from './config/env';
import {
  safeDeleteBusinessTransaction,
  saveBusinessTransaction,
} from './data/businessRepository';
import {
  adjustStockAtomically,
  createProductWithInitialStock,
  deleteProductWithCascadeSafely,
  recordPurchaseAtomically,
  recordSaleAtomically,
  updateProductDetails,
} from './data/inventoryRepository';
import {
  addPartyEntry,
  createPartyWithOpening,
  createQuickParty,
  deletePartyEntrySafely,
  deletePartyWithCascadeSafely,
  updatePartyDetails,
} from './data/partyRepository';
import {
  compressAvatarFile,
  removeLocalAvatar,
  saveLocalAvatar,
  saveProfileDetails,
  setDefaultAvatar,
} from './data/profileRepository';
import { computeFinancialReportsBundle } from './domain/financialReportsCalculator';
import { formatQuantity } from './domain/inventoryCalculator';
import { isPartyPaymentEntry } from './domain/partyValidator';
import { useAuthSync } from './hooks/useAuthSync';
import { useInstallPrompt } from './hooks/useInstallPrompt';
import { useNetworkStatus } from './hooks/useNetworkStatus';
import { useToast } from './hooks/useToast';
import { useWorkspaceData } from './hooks/useWorkspaceData';
import { AI_STRINGS } from './i18n/aiStrings';
import { BUSINESS_STRINGS } from './i18n/businessStrings';
import { STRINGS, type AppLanguage } from './i18n/strings';
import { STUDENT_STRINGS } from './i18n/studentStrings';
import { getFirebaseFoundationClient } from './lib/firebase';
import { BusinessDashboardScreen } from './screens/BusinessDashboardScreen';
import { DueManagementScreen } from './screens/DueManagementScreen';
import { FinancialReportsScreen } from './screens/FinancialReportsScreen';
import { InventoryScreen } from './screens/InventoryScreen';
import { PartiesScreen } from './screens/PartiesScreen';
import { PartyDetailScreen } from './screens/PartyDetailScreen';
import { ProductDetailScreen } from './screens/ProductDetailScreen';
import { ProfileSettingsScreen } from './screens/ProfileSettingsScreen';
import { TransactionsScreen } from './screens/TransactionsScreen';
import type { AiTopicSeed } from './types/ai';
import type { AppMode, StudentNavTab } from './types/student';
import type {
  DefaultAvatar,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalTransaction,
  PartyEntryType,
  PartyType,
  TransactionType,
} from './types/sync';

const StudentModeShell = lazy(() => import('./screens/student/StudentModeShell'));
const AiAssistantScreen = lazy(() => import('./screens/ai/AiAssistantScreen'));

interface AppProps {
  swReady: boolean;
}

type SubRoute =
  | { kind: 'due' }
  | { kind: 'reports' }
  | { kind: 'inventory' }
  | { kind: 'partyDetail'; partySyncId: string }
  | { kind: 'productDetail'; productSyncId: string };

type PendingConfirm =
  | { kind: 'deleteTx'; record: LocalTransaction }
  | { kind: 'deleteParty'; party: LocalParty }
  | { kind: 'deletePartyEntry'; entry: LocalPartyTransaction }
  | { kind: 'deleteProduct'; product: LocalProduct };

export function App({ swReady: _swReady }: AppProps) {
  const [language, setLanguage] = useState<AppLanguage>(() => {
    const saved = window.localStorage.getItem('hisab_web_lang');
    return saved === 'en' ? 'en' : 'bn';
  });
  const [appMode, setAppMode] = useState<AppMode>(() => {
    const saved = window.localStorage.getItem('hisab_web_mode');
    return saved === 'student' ? 'student' : 'business';
  });
  const [activeTab, setActiveTab] = useState<ShellTab>('dashboard');
  const [studentTab, setStudentTab] = useState<StudentNavTab>('dashboard');
  const [subStack, setSubStack] = useState<SubRoute[]>([]);

  // Sheets & dialogs state
  const [txFormState, setTxFormState] = useState<{
    open: boolean;
    initialType: TransactionType;
    editing: LocalTransaction | null;
  }>({ open: false, initialType: 'INCOME', editing: null });
  const [selectedTx, setSelectedTx] = useState<LocalTransaction | null>(null);

  const [partyFormState, setPartyFormState] = useState<{
    open: boolean;
    type: PartyType;
    editing: LocalParty | null;
  }>({ open: false, type: 'CUSTOMER', editing: null });
  const [partyEntrySheet, setPartyEntrySheet] = useState<{
    open: boolean;
    partySyncId: string | null;
    entryType: PartyEntryType;
    prefillAmountPaisa?: number;
  }>({ open: false, partySyncId: null, entryType: 'PAYMENT_RECEIVED' });

  const [productFormState, setProductFormState] = useState<{
    open: boolean;
    editing: LocalProduct | null;
  }>({ open: false, editing: null });
  const [purchaseSheet, setPurchaseSheet] = useState<{
    open: boolean;
    initialProductSyncId: string | null;
  }>({ open: false, initialProductSyncId: null });
  const [saleSheet, setSaleSheet] = useState<{
    open: boolean;
    initialProductSyncId: string | null;
  }>({ open: false, initialProductSyncId: null });
  const [adjustSheet, setAdjustSheet] = useState<{
    open: boolean;
    product: LocalProduct | null;
  }>({ open: false, product: null });

  const [profileEditOpen, setProfileEditOpen] = useState(false);
  const [recentlyDeletedOpen, setRecentlyDeletedOpen] = useState(false);
  const [pendingConfirm, setPendingConfirm] = useState<PendingConfirm | null>(null);
  const [aiOpen, setAiOpen] = useState(false);
  const [aiTopicSeed, setAiTopicSeed] = useState<AiTopicSeed | null>(null);

  const { isOnline, recheck } = useNetworkStatus();
  const { isStandalone, canPromptInstall, triggerInstall } = useInstallPrompt();
  const authSync = useAuthSync(isOnline);
  const workspace = useWorkspaceData(authSync.manager, authSync.workspaceKey);
  const { toast, showToast, dismissToast } = useToast();

  const strings = STRINGS[language];
  const aStrings = AI_STRINGS[language];
  const bStrings = BUSINESS_STRINGS[language];
  const sStrings = STUDENT_STRINGS[language];
  const envStatus = useMemo(() => getFirebaseEnvStatus(), []);

  useEffect(() => {
    document.documentElement.lang = language;
    document.title = strings.appName;
    window.localStorage.setItem('hisab_web_lang', language);
  }, [language, strings.appName]);

  useEffect(() => {
    window.localStorage.setItem('hisab_web_mode', appMode);
  }, [appMode]);

  // History API integration for Android hardware Back button / edge gesture
  const pushSubRoute = useCallback((route: SubRoute) => {
    setSubStack((prev) => [...prev, route]);
    window.history.pushState({ hisabSub: true }, '');
  }, []);

  const popSubRoute = useCallback(() => {
    setSubStack((prev) => (prev.length > 0 ? prev.slice(0, -1) : prev));
  }, []);

  useEffect(() => {
    const onPopState = () => {
      if (aiOpen) {
        setAiOpen(false);
        return;
      }
      setSubStack((prev) => (prev.length > 0 ? prev.slice(0, -1) : prev));
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, [aiOpen]);

  const openAiAssistant = useCallback((seed: AiTopicSeed | null = null) => {
    setAiTopicSeed(seed);
    setAiOpen(true);
    window.history.pushState({ hisabAi: true }, '');
  }, []);

  const closeAiAssistant = useCallback(() => {
    setAiOpen(false);
  }, []);

  const getFirebaseIdToken = useCallback(async (): Promise<string | null> => {
    const client = getFirebaseFoundationClient();
    const currentUser = client?.auth.currentUser;
    if (!currentUser) return null;
    return currentUser.getIdToken();
  }, []);

  const selectMainTab = useCallback((tab: ShellTab) => {
    setActiveTab(tab);
    setSubStack([]);
  }, []);

  const handleSelectMode = useCallback((nextMode: AppMode) => {
    setAppMode(nextMode);
    setAiTopicSeed(null);
    setSubStack([]);
    if (nextMode === 'student') {
      setStudentTab('dashboard');
    } else {
      setActiveTab('dashboard');
    }
  }, []);

  const toggleLanguage = useCallback(() => {
    setLanguage((prev) => (prev === 'bn' ? 'en' : 'bn'));
  }, []);

  const reportsBundle = useMemo(() => {
    const now = new Date();
    return computeFinancialReportsBundle(
      workspace.transactions,
      workspace.parties,
      workspace.partyTransactions,
      {
        dateRange: { startDateEpochMillis: null, endDateEpochMillis: null },
        selectedDailyDateMillis: now.getTime(),
        selectedYear: now.getFullYear(),
        selectedMonth: now.getMonth(),
      },
      workspace.sales,
      workspace.products
    );
  }, [
    workspace.transactions,
    workspace.parties,
    workspace.partyTransactions,
    workspace.sales,
    workspace.products,
  ]);
  const reportOverview = reportsBundle.overview;

  const linkedCashIds = useMemo(
    () => new Set(workspace.cashLinks.keys()),
    [workspace.cashLinks]
  );

  const customers = useMemo(
    () => workspace.parties.filter((p) => p.type === 'CUSTOMER'),
    [workspace.parties]
  );
  const suppliers = useMemo(
    () => workspace.parties.filter((p) => p.type === 'SUPPLIER'),
    [workspace.parties]
  );

  const restoreIdsWithToast = useCallback(
    async (syncIds: readonly string[]) => {
      try {
        const count = await authSync.manager.restoreTombstoneGroup(workspace.db, syncIds);
        if (count > 0) {
          authSync.scheduleAutoSync();
          showToast(bStrings.msgRestored, { tone: 'success' });
        }
      } catch (err) {
        showToast((err as Error)?.message || bStrings.guestLockedActionHint, { tone: 'error' });
      }
    },
    [authSync, workspace.db, showToast, bStrings.msgRestored, bStrings.guestLockedActionHint]
  );

  const handleWriteError = useCallback(
    (err: unknown) => {
      const msg = (err as Error)?.message || bStrings.guestLockedActionHint;
      showToast(msg, { tone: 'error' });
    },
    [showToast, bStrings.guestLockedActionHint]
  );

  // Guard helper for confirm dialogs
  const handleConfirmAction = async () => {
    if (!pendingConfirm) return;
    const action = pendingConfirm;
    setPendingConfirm(null);

    try {
      if (action.kind === 'deleteTx') {
        const res = await safeDeleteBusinessTransaction(
          authSync.manager,
          workspace.db,
          action.record.syncId
        );
        if (res.status === 'BLOCKED_LINKED') {
          showToast(bStrings.txCannotDirectDeleteTitle, { tone: 'warning' });
          return;
        }
        if (res.status === 'DELETED') {
          setSelectedTx(null);
          authSync.scheduleAutoSync();
          showToast(bStrings.msgTransactionDeleted, {
            tone: 'info',
            actionLabel: bStrings.undo,
            onAction: () => void restoreIdsWithToast([res.deletedSyncId]),
          });
        }
      } else if (action.kind === 'deleteParty') {
        const deletedIds = await deletePartyWithCascadeSafely(
          authSync.manager,
          workspace.db,
          action.party.syncId
        );
        if (deletedIds.length > 0) {
          popSubRoute();
          authSync.scheduleAutoSync();
          showToast(bStrings.msgPartyDeleted, {
            tone: 'info',
            actionLabel: bStrings.undo,
            onAction: () => void restoreIdsWithToast(deletedIds),
          });
        }
      } else if (action.kind === 'deletePartyEntry') {
        const res = await deletePartyEntrySafely(
          authSync.manager,
          workspace.db,
          action.entry.syncId
        );
        if (res.status === 'BLOCKED_BELOW_PAYMENTS') {
          showToast(bStrings.msgCannotDeleteBelowPayments, { tone: 'warning', durationMs: 5000 });
          return;
        }
        if (res.status === 'DELETED') {
          authSync.scheduleAutoSync();
          showToast(bStrings.msgPartyEntryDeleted, {
            tone: 'info',
            actionLabel: bStrings.undo,
            onAction: () => void restoreIdsWithToast(res.deletedSyncIds),
          });
        }
      } else if (action.kind === 'deleteProduct') {
        const deletedIds = await deleteProductWithCascadeSafely(
          authSync.manager,
          workspace.db,
          action.product.syncId
        );
        if (deletedIds.length > 0) {
          popSubRoute();
          authSync.scheduleAutoSync();
          showToast(bStrings.msgProductDeleted, {
            tone: 'info',
            actionLabel: bStrings.undo,
            onAction: () => void restoreIdsWithToast(deletedIds),
          });
        }
      }
    } catch (err) {
      handleWriteError(err);
    }
  };

  const currentSubRoute = subStack.length > 0 ? subStack[subStack.length - 1] : null;
  const activePartyForSheet = partyEntrySheet.partySyncId
    ? workspace.partyViews.find((p) => p.syncId === partyEntrySheet.partySyncId) ?? null
    : null;

  const confirmDialogProps = useMemo(() => {
    if (!pendingConfirm) return null;
    switch (pendingConfirm.kind) {
      case 'deleteTx':
        return { title: bStrings.txDeleteTitle, body: bStrings.txDeleteBody };
      case 'deleteParty':
        return { title: bStrings.partyDeleteTitle, body: bStrings.partyDeleteBody };
      case 'deletePartyEntry':
        return { title: bStrings.partyEntryDeleteTitle, body: bStrings.partyEntryDeleteBody };
      case 'deleteProduct':
        return { title: bStrings.invDeleteProductTitle, body: bStrings.invDeleteProductBody };
    }
  }, [pendingConfirm, bStrings]);

  const renderProfileScreen = () => (
    <ProfileSettingsScreen
      profile={workspace.profile}
      recoverableCount={workspace.recoverableTombstones.length}
      language={language}
      strings={strings}
      bStrings={bStrings}
      syncState={authSync.syncState}
      envStatus={envStatus}
      guestCounts={authSync.guestCounts}
      guestWriteLocked={authSync.guestWriteLocked}
      isOnline={isOnline}
      isStandalone={isStandalone}
      canPromptInstall={canPromptInstall}
      appMode={appMode}
      sStrings={sStrings}
      onSelectMode={handleSelectMode}
      onEditProfile={() => setProfileEditOpen(true)}
      onSelectDefaultAvatar={async (avatar: DefaultAvatar) => {
        try {
          await setDefaultAvatar(authSync.manager, workspace.db, avatar);
          authSync.scheduleAutoSync();
          showToast(bStrings.msgAvatarUpdated, { tone: 'success' });
        } catch (err) {
          handleWriteError(err);
        }
      }}
      onUploadAvatarFile={async (file: File) => {
        try {
          const dataUrl = await compressAvatarFile(file);
          await saveLocalAvatar(authSync.manager, workspace.db, dataUrl);
          showToast(bStrings.msgAvatarUpdated, { tone: 'success' });
        } catch {
          showToast(bStrings.msgPhotoFailed, { tone: 'error' });
        }
      }}
      onRemoveLocalAvatar={async () => {
        try {
          await removeLocalAvatar(authSync.manager, workspace.db);
          showToast(bStrings.msgAvatarUpdated, { tone: 'info' });
        } catch (err) {
          handleWriteError(err);
        }
      }}
      onToggleLanguage={toggleLanguage}
      onOpenRecentlyDeleted={() => setRecentlyDeletedOpen(true)}
      onSignIn={() => void authSync.loginWithGoogle()}
      onSignOut={() => void authSync.logout()}
      onSyncNow={() => void authSync.syncNow()}
      onOpenMigration={authSync.openMigrationModal}
      onInstall={() => void triggerInstall()}
      onRecheckNetwork={recheck}
    />
  );

  const renderMainContent = () => {
    if (appMode === 'student') {
      if (studentTab === 'profile') {
        return renderProfileScreen();
      }
      return (
        <Suspense
          fallback={
            <div className="card student-loading-card" role="status">
              <p className="feature-link-sub" style={{ margin: 0 }}>
                {language === 'bn' ? 'স্টুডেন্ট মোড লোড হচ্ছে...' : 'Loading Student Mode...'}
              </p>
            </div>
          }
        >
          <StudentModeShell
            manager={authSync.manager}
            workspaceKey={authSync.workspaceKey}
            language={language}
            activeTab={studentTab}
            guestWriteLocked={authSync.guestWriteLocked}
            onSelectTab={setStudentTab}
            onToast={(message, tone) => showToast(message, { tone })}
            onAskAiTutor={(seed) => openAiAssistant(seed)}
          />
        </Suspense>
      );
    }

    if (currentSubRoute) {
      switch (currentSubRoute.kind) {
        case 'due':
          return (
            <DueManagementScreen
              dueOverview={workspace.dueOverview}
              language={language}
              bStrings={bStrings}
              guestWriteLocked={authSync.guestWriteLocked}
              onBack={popSubRoute}
              onOpenParty={(partySyncId) => pushSubRoute({ kind: 'partyDetail', partySyncId })}
              onQuickSettle={(partySyncId, suggestedAmountPaisa) => {
                const party = workspace.partyViews.find((p) => p.syncId === partySyncId);
                if (!party) return;
                setPartyEntrySheet({
                  open: true,
                  partySyncId,
                  entryType: party.type === 'CUSTOMER' ? 'PAYMENT_RECEIVED' : 'PAYMENT_MADE',
                  prefillAmountPaisa: suggestedAmountPaisa,
                });
              }}
            />
          );
        case 'reports':
          return (
            <FinancialReportsScreen
              transactions={workspace.transactions}
              parties={workspace.parties}
              partyTransactions={workspace.partyTransactions}
              sales={workspace.sales}
              products={workspace.products}
              linkedCashIds={linkedCashIds}
              language={language}
              bStrings={bStrings}
              onBack={popSubRoute}
              onSelectTransaction={setSelectedTx}
              onOpenParty={(partySyncId) => pushSubRoute({ kind: 'partyDetail', partySyncId })}
            />
          );
        case 'inventory':
          return (
            <InventoryScreen
              products={workspace.products}
              purchases={workspace.purchases}
              sales={workspace.sales}
              summary={workspace.inventorySummary}
              language={language}
              bStrings={bStrings}
              guestWriteLocked={authSync.guestWriteLocked}
              onBack={popSubRoute}
              onAddProduct={() => setProductFormState({ open: true, editing: null })}
              onQuickPurchase={() =>
                setPurchaseSheet({ open: true, initialProductSyncId: null })
              }
              onQuickSale={() => setSaleSheet({ open: true, initialProductSyncId: null })}
              onSelectProduct={(productSyncId) =>
                pushSubRoute({ kind: 'productDetail', productSyncId })
              }
            />
          );
        case 'partyDetail': {
          const party =
            workspace.partyViews.find((p) => p.syncId === currentSubRoute.partySyncId) ?? null;
          return (
            <PartyDetailScreen
              party={party}
              entries={workspace.partyTransactions}
              language={language}
              bStrings={bStrings}
              guestWriteLocked={authSync.guestWriteLocked}
              onBack={popSubRoute}
              onEditParty={(p) => setPartyFormState({ open: true, type: p.type, editing: p })}
              onDeleteParty={(p) => setPendingConfirm({ kind: 'deleteParty', party: p })}
              onOpenEntrySheet={(p, entryType) =>
                setPartyEntrySheet({
                  open: true,
                  partySyncId: p.syncId,
                  entryType,
                })
              }
              onDeleteEntry={(entry) =>
                setPendingConfirm({ kind: 'deletePartyEntry', entry })
              }
            />
          );
        }
        case 'productDetail': {
          const product =
            workspace.products.find((p) => p.syncId === currentSubRoute.productSyncId) ?? null;
          return (
            <ProductDetailScreen
              product={product}
              movements={workspace.stockMovements}
              language={language}
              bStrings={bStrings}
              guestWriteLocked={authSync.guestWriteLocked}
              onBack={popSubRoute}
              onEdit={(prod) => setProductFormState({ open: true, editing: prod })}
              onDelete={(prod) => setPendingConfirm({ kind: 'deleteProduct', product: prod })}
              onPurchase={(prod) =>
                setPurchaseSheet({ open: true, initialProductSyncId: prod.syncId })
              }
              onSale={(prod) => setSaleSheet({ open: true, initialProductSyncId: prod.syncId })}
              onAdjustStock={(prod) => setAdjustSheet({ open: true, product: prod })}
            />
          );
        }
      }
    }

    switch (activeTab) {
      case 'dashboard':
        return (
          <BusinessDashboardScreen
            profile={workspace.profile}
            records={workspace.transactions}
            summary={workspace.financialSummary}
            partySummary={workspace.partySummary}
            overduePaisa={workspace.dueOverview.summary.totalOverduePaisa}
            overdueCount={workspace.dueOverview.summary.overdueCount}
            netProfitLossPaisa={reportOverview.netProfitLossPaisa}
            inventorySummary={workspace.inventorySummary}
            cashLinks={workspace.cashLinks}
            guestWriteLocked={authSync.guestWriteLocked}
            language={language}
            bStrings={bStrings}
            onAddIncome={() =>
              setTxFormState({ open: true, initialType: 'INCOME', editing: null })
            }
            onAddExpense={() =>
              setTxFormState({ open: true, initialType: 'EXPENSE', editing: null })
            }
            onRecordClick={setSelectedTx}
            onSeeAllTransactions={() => selectMainTab('transactions')}
            onOpenParties={() => selectMainTab('parties')}
            onOpenDueManager={() => pushSubRoute({ kind: 'due' })}
            onOpenReports={() => pushSubRoute({ kind: 'reports' })}
            onOpenInventory={() => pushSubRoute({ kind: 'inventory' })}
            onOpenProfile={() => selectMainTab('profile')}
          />
        );
      case 'transactions':
        return (
          <TransactionsScreen
            records={workspace.transactions}
            cashLinks={workspace.cashLinks}
            guestWriteLocked={authSync.guestWriteLocked}
            language={language}
            bStrings={bStrings}
            onAddIncome={() =>
              setTxFormState({ open: true, initialType: 'INCOME', editing: null })
            }
            onAddExpense={() =>
              setTxFormState({ open: true, initialType: 'EXPENSE', editing: null })
            }
            onRecordClick={setSelectedTx}
          />
        );
      case 'parties':
        return (
          <PartiesScreen
            partyViews={workspace.partyViews}
            partySummary={workspace.partySummary}
            dueSummary={workspace.dueOverview.summary}
            language={language}
            bStrings={bStrings}
            guestWriteLocked={authSync.guestWriteLocked}
            onAddParty={(type) => setPartyFormState({ open: true, type, editing: null })}
            onSelectParty={(partySyncId) =>
              pushSubRoute({ kind: 'partyDetail', partySyncId })
            }
            onOpenDueManagement={() => pushSubRoute({ kind: 'due' })}
          />
        );
      case 'profile':
        return renderProfileScreen();
    }
  };

  return (
    <div className="app-layout">
      {appMode === 'student' ? (
        <StudentSideRailNav
          appName={strings.appName}
          subtitle={sStrings.studentSubtitle}
          sStrings={sStrings}
          activeTab={studentTab}
          onSelectTab={setStudentTab}
        />
      ) : (
        <SideRailNav
          appName={strings.appName}
          subtitle={strings.phaseBadge}
          bStrings={bStrings}
          activeTab={activeTab}
          onSelectTab={selectMainTab}
        />
      )}

      <div className="app-main-column">
        <AppHeader
          strings={strings}
          language={language}
          isOnline={isOnline}
          onToggleLanguage={toggleLanguage}
          onOpenAi={() => openAiAssistant(null)}
          aiLabel={aStrings.openAssistantLabel}
        />

        <main className="content-container">
          {!isOnline && (
            <div className="offline-banner" role="alert">
              <div className="offline-banner-left">
                <WifiOff size={18} aria-hidden="true" />
                <span>
                  {strings.statusOffline} — {strings.offlineSubtitle}
                </span>
              </div>
            </div>
          )}

          <SyncStatusBanner
            strings={strings}
            guestWriteLocked={authSync.guestWriteLocked}
            isAccountSwitchedNotice={authSync.isAccountSwitchedNotice}
            onReviewMigration={authSync.openMigrationModal}
            onDismissSwitchNotice={authSync.dismissAccountSwitchedNotice}
          />

          {renderMainContent()}

          <footer className="footer-note">{strings.footerNote}</footer>
        </main>
      </div>

      {/* Bottom Navigation */}
      {appMode === 'student' ? (
        <StudentBottomNav
          appName={strings.appName}
          sStrings={sStrings}
          activeTab={studentTab}
          onSelectTab={setStudentTab}
        />
      ) : (
        <BottomNav
          appName={strings.appName}
          bStrings={bStrings}
          activeTab={activeTab}
          onSelectTab={selectMainTab}
        />
      )}

      {/* Phase 2 Guest Migration Modal */}
      <GuestMigrationModal
        open={authSync.migrationPromptOpen}
        strings={strings}
        guestCounts={authSync.guestCounts}
        journal={authSync.activeMigration}
        onMerge={() => void authSync.startGuestMigration()}
        onResume={() => void authSync.resumeGuestMigration()}
        onConfirmClear={() => void authSync.confirmClearGuest()}
        onKeepSeparate={() => void authSync.keepGuestSeparate()}
        onDownloadBackup={() => void authSync.downloadMigrationBackup()}
        onClose={authSync.closeMigrationModal}
      />

      {/* Phase 3 Modals & Sheets */}
      <TransactionFormSheet
        open={txFormState.open}
        initialType={txFormState.initialType}
        editingRecord={txFormState.editing}
        language={language}
        bStrings={bStrings}
        disabled={authSync.guestWriteLocked}
        onClose={() => setTxFormState((prev) => ({ ...prev, open: false, editing: null }))}
        onSubmit={async (data) => {
          try {
            await saveBusinessTransaction(authSync.manager, workspace.db, data);
            authSync.scheduleAutoSync();
            showToast(
              data.syncId
                ? bStrings.msgTransactionUpdated
                : data.type === 'INCOME'
                  ? bStrings.msgIncomeAdded
                  : bStrings.msgExpenseAdded,
              { tone: 'success' }
            );
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <TransactionDetailSheet
        record={selectedTx}
        linkInfo={selectedTx ? workspace.cashLinks.get(selectedTx.syncId) ?? null : null}
        language={language}
        bStrings={bStrings}
        guestWriteLocked={authSync.guestWriteLocked}
        onClose={() => setSelectedTx(null)}
        onEdit={(rec) => {
          setSelectedTx(null);
          setTxFormState({ open: true, initialType: rec.type, editing: rec });
        }}
        onRequestDelete={(rec) => setPendingConfirm({ kind: 'deleteTx', record: rec })}
        onOpenParty={(partySyncId) => pushSubRoute({ kind: 'partyDetail', partySyncId })}
        onOpenProduct={(productSyncId) =>
          pushSubRoute({ kind: 'productDetail', productSyncId })
        }
      />

      <PartyFormSheet
        open={partyFormState.open}
        partyType={partyFormState.type}
        editingParty={partyFormState.editing}
        bStrings={bStrings}
        onClose={() => setPartyFormState((prev) => ({ ...prev, open: false, editing: null }))}
        onSubmit={async (data) => {
          try {
            if (partyFormState.editing) {
              await updatePartyDetails(
                authSync.manager,
                workspace.db,
                partyFormState.editing.syncId,
                data.name,
                data.phone
              );
              showToast(bStrings.msgPartyUpdated, { tone: 'success' });
            } else {
              await createPartyWithOpening(authSync.manager, workspace.db, data);
              showToast(
                data.type === 'CUSTOMER'
                  ? bStrings.msgCustomerAdded
                  : bStrings.msgSupplierAdded,
                { tone: 'success' }
              );
            }
            authSync.scheduleAutoSync();
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <PartyPaymentSheet
        open={partyEntrySheet.open}
        party={activePartyForSheet}
        entryType={partyEntrySheet.entryType}
        prefillAmountPaisa={partyEntrySheet.prefillAmountPaisa}
        language={language}
        bStrings={bStrings}
        onClose={() => setPartyEntrySheet((prev) => ({ ...prev, open: false }))}
        onSubmit={async (data) => {
          try {
            await addPartyEntry(authSync.manager, workspace.db, data);
            authSync.scheduleAutoSync();
            showToast(
              isPartyPaymentEntry(data.entryType)
                ? bStrings.msgPaymentRecorded
                : bStrings.msgCreditAdded,
              { tone: 'success' }
            );
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <ProductFormSheet
        open={productFormState.open}
        editingProduct={productFormState.editing}
        language={language}
        bStrings={bStrings}
        onClose={() => setProductFormState({ open: false, editing: null })}
        onSubmit={async (data) => {
          try {
            if (productFormState.editing) {
              await updateProductDetails(
                authSync.manager,
                workspace.db,
                productFormState.editing.syncId,
                data
              );
              showToast(bStrings.msgProductUpdated, { tone: 'success' });
            } else {
              await createProductWithInitialStock(authSync.manager, workspace.db, {
                ...data,
                initialStockNote: bStrings.invInitialStockLabel,
              });
              showToast(bStrings.msgProductAdded, { tone: 'success' });
            }
            authSync.scheduleAutoSync();
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <PurchaseFormSheet
        open={purchaseSheet.open}
        products={workspace.products}
        suppliers={suppliers}
        initialProductSyncId={purchaseSheet.initialProductSyncId}
        language={language}
        bStrings={bStrings}
        onClose={() => setPurchaseSheet({ open: false, initialProductSyncId: null })}
        onQuickCreateSupplier={(params) =>
          createQuickParty(authSync.manager, workspace.db, params)
        }
        onSubmit={async (data) => {
          try {
            const prod = workspace.products.find((p) => p.syncId === data.productSyncId);
            await recordPurchaseAtomically(authSync.manager, workspace.db, {
              ...data,
              cashDescription: prod
                ? `${bStrings.invQuickPurchase}: ${prod.name}`
                : bStrings.invQuickPurchase,
            });
            authSync.scheduleAutoSync();
            showToast(bStrings.msgPurchaseRecorded, { tone: 'success' });
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <SaleFormSheet
        open={saleSheet.open}
        products={workspace.products}
        customers={customers}
        initialProductSyncId={saleSheet.initialProductSyncId}
        language={language}
        bStrings={bStrings}
        onClose={() => setSaleSheet({ open: false, initialProductSyncId: null })}
        onQuickCreateCustomer={(params) =>
          createQuickParty(authSync.manager, workspace.db, params)
        }
        onSubmit={async (data) => {
          try {
            const prod = workspace.products.find((p) => p.syncId === data.productSyncId);
            const res = await recordSaleAtomically(authSync.manager, workspace.db, {
              ...data,
              cashDescription: prod
                ? `${bStrings.invQuickSale}: ${prod.name}`
                : bStrings.invQuickSale,
            });
            if (res.status === 'INSUFFICIENT_STOCK') {
              return {
                ok: false,
                errorMessage: `${bStrings.errInsufficientStock} (${bStrings.invAvailableLabel}: ${formatQuantity(res.availableMilli, language)})`,
              };
            }
            if (res.status === 'PRODUCT_NOT_FOUND') {
              return { ok: false, errorMessage: bStrings.noResultsFound };
            }
            authSync.scheduleAutoSync();
            showToast(bStrings.msgSaleRecorded, { tone: 'success' });
            return { ok: true };
          } catch (err) {
            handleWriteError(err);
            return { ok: false, errorMessage: (err as Error)?.message };
          }
        }}
      />

      <StockAdjustmentSheet
        open={adjustSheet.open}
        product={adjustSheet.product}
        language={language}
        bStrings={bStrings}
        onClose={() => setAdjustSheet({ open: false, product: null })}
        onSubmit={async (data) => {
          try {
            const res = await adjustStockAtomically(authSync.manager, workspace.db, data);
            if (res.status === 'INSUFFICIENT_STOCK') {
              showToast(bStrings.errInsufficientStock, { tone: 'warning' });
              return;
            }
            authSync.scheduleAutoSync();
            showToast(bStrings.msgStockAdjusted, { tone: 'success' });
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <ProfileEditSheet
        open={profileEditOpen}
        profile={workspace.profile}
        language={language}
        bStrings={bStrings}
        onClose={() => setProfileEditOpen(false)}
        onSave={async (data) => {
          try {
            await saveProfileDetails(authSync.manager, workspace.db, data);
            authSync.scheduleAutoSync();
            showToast(bStrings.msgProfileUpdated, { tone: 'success' });
          } catch (err) {
            handleWriteError(err);
            throw err;
          }
        }}
      />

      <RecentlyDeletedSheet
        open={recentlyDeletedOpen}
        tombstones={workspace.recoverableTombstones}
        language={language}
        bStrings={bStrings}
        guestWriteLocked={authSync.guestWriteLocked}
        onClose={() => setRecentlyDeletedOpen(false)}
        onRestore={(syncId) => restoreIdsWithToast([syncId])}
      />

      <ConfirmDialog
        open={Boolean(pendingConfirm && confirmDialogProps)}
        title={confirmDialogProps?.title ?? ''}
        body={confirmDialogProps?.body ?? ''}
        confirmLabel={bStrings.confirmDelete}
        cancelLabel={bStrings.cancel}
        destructive
        onConfirm={() => void handleConfirmAction()}
        onCancel={() => setPendingConfirm(null)}
        testId="phase3_confirm_dialog"
      />

      <ToastHost toast={toast} onDismiss={dismissToast} />

      {aiOpen && (
        <Suspense
          fallback={
            <div className="ai-overlay ai-loading-overlay" role="status">
              <p className="feature-link-sub">
                {language === 'bn' ? 'AI সহায়ক লোড হচ্ছে...' : 'Loading AI Assistant...'}
              </p>
            </div>
          }
        >
          <AiAssistantScreen
            manager={authSync.manager}
            workspaceKey={authSync.workspaceKey}
            mode={appMode}
            language={language}
            isOnline={isOnline}
            isAuthenticated={Boolean(authSync.syncState.user)}
            isAccountMismatch={authSync.isAccountSwitchedNotice}
            guestWriteLocked={authSync.guestWriteLocked}
            topicSeed={appMode === 'student' ? aiTopicSeed : null}
            profile={workspace.profile}
            summary={workspace.financialSummary}
            reportsBundle={reportsBundle}
            partySummary={workspace.partySummary}
            dueOverview={workspace.dueOverview}
            inventorySummary={workspace.inventorySummary}
            transactions={workspace.transactions}
            partyViews={workspace.partyViews}
            products={workspace.products}
            getIdToken={getFirebaseIdToken}
            onSignIn={() => void authSync.loginWithGoogle()}
            onClose={closeAiAssistant}
            onClearTopicSeed={() => setAiTopicSeed(null)}
            onToast={(message, tone) => showToast(message, { tone })}
          />
        </Suspense>
      )}
    </div>
  );
}
