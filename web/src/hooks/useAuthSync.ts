import { useCallback, useEffect, useRef, useState } from 'react';
import {
  consumeRedirectSignIn,
  signInWithGoogle,
  signOutGoogle,
  subscribeToAuthState,
} from '../auth/authService';
import { getFirebaseFoundationClient } from '../lib/firebase';
import { classifySyncError } from '../sync/errors';
import {
  confirmClearGuestDatabase,
  findPendingMigrationJournal,
  getMigrationBackup,
  keepGuestSeparateAndUnlock,
  runGuestMigration,
} from '../sync/guestMigration';
import { FirestoreRemoteSyncStore } from '../sync/remoteStore';
import { SyncEngine, nextBackoffDelayMs } from '../sync/syncEngine';
import { WorkspaceManager } from '../sync/workspaceManager';
import type {
  AuthUserInfo,
  CloudSyncState,
  GuestWorkspaceCounts,
  MigrationJournalRecord,
} from '../types/sync';

const VISIBILITY_THROTTLE_MS = 60_000;

export interface UseAuthSyncResult {
  manager: WorkspaceManager;
  workspaceKey: string;
  syncState: CloudSyncState;
  guestCounts: GuestWorkspaceCounts | null;
  activeMigration: MigrationJournalRecord | null;
  migrationPromptOpen: boolean;
  guestWriteLocked: boolean;
  isAccountSwitchedNotice: boolean;
  dismissAccountSwitchedNotice: () => void;
  loginWithGoogle: () => Promise<void>;
  logout: () => Promise<void>;
  syncNow: () => Promise<void>;
  scheduleAutoSync: () => void;
  startGuestMigration: () => Promise<void>;
  resumeGuestMigration: () => Promise<void>;
  confirmClearGuest: () => Promise<void>;
  keepGuestSeparate: () => Promise<void>;
  downloadMigrationBackup: () => Promise<void>;
  closeMigrationModal: () => void;
  openMigrationModal: () => void;
}

export function useAuthSync(isOnline: boolean): UseAuthSyncResult {
  const managerRef = useRef<WorkspaceManager | null>(null);
  if (!managerRef.current) {
    managerRef.current = new WorkspaceManager();
  }

  const syncEngineRef = useRef<SyncEngine | null>(null);
  const currentUserRef = useRef<AuthUserInfo | null>(null);
  const abortControllerRef = useRef<AbortController | null>(null);
  const retryTimerRef = useRef<number | null>(null);
  const autoSyncTimerRef = useRef<number | null>(null);
  const retryAttemptRef = useRef(0);
  const lastVisibilitySyncRef = useRef(0);

  const [workspaceKey, setWorkspaceKey] = useState<string>('guest');

  const [syncState, setSyncState] = useState<CloudSyncState>({
    user: null,
    status: 'GUEST_LOCAL_ONLY',
    isOnline,
    isAuthLoading: false,
    lastSyncedAtMillis: null,
    pendingTombstoneCount: 0,
    previousOwnerEmail: null,
    errorKind: 'NONE',
    errorMessage: null,
    lastSummary: null,
  });

  const [guestCounts, setGuestCounts] = useState<GuestWorkspaceCounts | null>(null);
  const [activeMigration, setActiveMigration] = useState<MigrationJournalRecord | null>(null);
  const [migrationPromptOpen, setMigrationPromptOpen] = useState(false);
  const [isAccountSwitchedNotice, setIsAccountSwitchedNotice] = useState(false);

  const clearRetryTimer = useCallback(() => {
    if (retryTimerRef.current !== null) {
      window.clearTimeout(retryTimerRef.current);
      retryTimerRef.current = null;
    }
    if (autoSyncTimerRef.current !== null) {
      window.clearTimeout(autoSyncTimerRef.current);
      autoSyncTimerRef.current = null;
    }
  }, []);

  const getOrCreateSyncEngine = useCallback((): SyncEngine | null => {
    const client = getFirebaseFoundationClient();
    if (!client || !managerRef.current) return null;
    if (!syncEngineRef.current) {
      syncEngineRef.current = new SyncEngine({
        remoteStore: new FirestoreRemoteSyncStore(client.firestore),
        workspaceManager: managerRef.current,
        getCurrentAuthUid: () => client.auth.currentUser?.uid ?? null,
        getCurrentAuthEmail: () => client.auth.currentUser?.email ?? '',
      });
    }
    return syncEngineRef.current;
  }, []);

  const refreshGuestAndPending = useCallback(async (uid?: string) => {
    const manager = managerRef.current!;
    const [counts, pending] = await Promise.all([
      manager.countWorkspaceRecords(manager.getGuestDb()),
      findPendingMigrationJournal(manager, uid),
    ]);
    setGuestCounts(counts);
    setActiveMigration(pending);
    return { counts, pending };
  }, []);

  const syncNow = useCallback(async () => {
    const user = currentUserRef.current;
    if (!user) return;
    if (!navigator.onLine) {
      setSyncState((prev) => ({
        ...prev,
        isOnline: false,
        status: 'OFFLINE_PENDING',
        errorKind: 'OFFLINE',
      }));
      return;
    }

    const engine = getOrCreateSyncEngine();
    if (!engine) {
      setSyncState((prev) => ({
        ...prev,
        status: 'ERROR',
        errorKind: 'AUTH_CONFIG_MISSING',
        errorMessage: 'Firebase Web App environment variables are missing.',
      }));
      return;
    }

    clearRetryTimer();
    abortControllerRef.current?.abort();
    const controller = new AbortController();
    abortControllerRef.current = controller;

    setSyncState((prev) => ({
      ...prev,
      status: 'SYNCING',
      errorKind: 'NONE',
      errorMessage: null,
    }));

    try {
      const summary = await engine.syncAll(user.uid, controller.signal);
      retryAttemptRef.current = 0;
      const manager = managerRef.current!;
      const pendingTombstoneCount = await manager
        .openUserWorkspace(user.uid)
        .syncTombstones.filter((t) => !t.synced)
        .count();

      setSyncState((prev) => ({
        ...prev,
        status: 'IDLE_SYNCED',
        lastSyncedAtMillis: summary.syncedAtMillis,
        pendingTombstoneCount,
        lastSummary: summary,
        errorKind: 'NONE',
        errorMessage: null,
      }));
    } catch (error) {
      if ((error as DOMException)?.name === 'AbortError') return;
      const classified = classifySyncError(error);
      setSyncState((prev) => ({
        ...prev,
        status: classified.kind === 'OFFLINE' ? 'OFFLINE_PENDING' : 'ERROR',
        errorKind: classified.kind,
        errorMessage: classified.message,
      }));
      if (classified.transient && navigator.onLine) {
        const delay = nextBackoffDelayMs(retryAttemptRef.current);
        retryAttemptRef.current += 1;
        retryTimerRef.current = window.setTimeout(() => {
          void syncNow();
        }, delay);
      }
    }
  }, [clearRetryTimer, getOrCreateSyncEngine]);

  // Reflect online state changes
  useEffect(() => {
    setSyncState((prev) => ({
      ...prev,
      isOnline,
      status:
        !isOnline && prev.user && prev.status === 'IDLE_SYNCED'
          ? 'OFFLINE_PENDING'
          : prev.status,
    }));
    if (isOnline && currentUserRef.current) {
      void syncNow();
    }
  }, [isOnline, syncNow]);

  // Throttled foreground sync
  useEffect(() => {
    const onVisibility = () => {
      if (document.visibilityState !== 'visible') return;
      if (!currentUserRef.current || !navigator.onLine) return;
      const now = Date.now();
      if (now - lastVisibilitySyncRef.current < VISIBILITY_THROTTLE_MS) return;
      lastVisibilitySyncRef.current = now;
      void syncNow();
    };
    document.addEventListener('visibilitychange', onVisibility);
    return () => document.removeEventListener('visibilitychange', onVisibility);
  }, [syncNow]);

  // Initial auth bootstrap, redirect result, and crash-safe journal recovery
  useEffect(() => {
    let active = true;
    void consumeRedirectSignIn().catch(() => {
      // Errors surface in login flow if user retries
    });

    void refreshGuestAndPending().catch(() => {
      // Keep UI responsive if IndexedDB unavailable
    });

    const unsubscribe = subscribeToAuthState((user) => {
      if (!active) return;
      const manager = managerRef.current!;
      const prevUser = currentUserRef.current;
      currentUserRef.current = user;

      if (!user) {
        clearRetryTimer();
        abortControllerRef.current?.abort();
        manager.openGuestWorkspace();
        setWorkspaceKey('guest');
        setIsAccountSwitchedNotice(false);
        setSyncState((prev) => ({
          ...prev,
          user: null,
          status: 'GUEST_LOCAL_ONLY',
          isAuthLoading: false,
          lastSyncedAtMillis: null,
          errorKind: 'NONE',
          errorMessage: null,
        }));
        void refreshGuestAndPending();
        return;
      }

      // Request durable storage once signed in (best effort)
      void navigator.storage?.persist?.().catch(() => {});

      void (async () => {
        const lastOwner = await manager.getLastBoundOwner();
        const switchedAccount = Boolean(lastOwner.uid && lastOwner.uid !== user.uid);
        if (prevUser && prevUser.uid !== user.uid) {
          manager.closeActiveUserWorkspace();
        }
        manager.openUserWorkspace(user.uid);
        if (active) {
          setWorkspaceKey(`u:${user.uid}`);
        }
        const lastSynced = await manager.getLastSyncedAtMillis(user.uid);
        const { counts, pending } = await refreshGuestAndPending(user.uid);

        if (!active) return;
        setIsAccountSwitchedNotice(switchedAccount);
        setSyncState((prev) => ({
          ...prev,
          user,
          isAuthLoading: false,
          lastSyncedAtMillis: lastSynced,
          previousOwnerEmail: switchedAccount ? lastOwner.email : null,
          status: navigator.onLine ? 'IDLE_SYNCED' : 'OFFLINE_PENDING',
        }));

        if (pending && pending.state !== 'COMPLETED' && pending.state !== 'IDLE') {
          setMigrationPromptOpen(true);
          return;
        }
        if (counts.total > 0) {
          setMigrationPromptOpen(true);
          return;
        }
        if (navigator.onLine) {
          void syncNow();
        }
      })();
    });

    return () => {
      active = false;
      clearRetryTimer();
      abortControllerRef.current?.abort();
      unsubscribe();
    };
  }, [clearRetryTimer, refreshGuestAndPending, syncNow]);

  const loginWithGoogle = useCallback(async () => {
    setSyncState((prev) => ({
      ...prev,
      isAuthLoading: true,
      errorKind: 'NONE',
      errorMessage: null,
    }));
    try {
      const result = await signInWithGoogle();
      if (result === 'REDIRECT_STARTED') {
        return;
      }
    } catch (error) {
      const classified = classifySyncError(error);
      setSyncState((prev) => ({
        ...prev,
        isAuthLoading: false,
        status: 'ERROR',
        errorKind: classified.kind,
        errorMessage: classified.message,
      }));
    }
  }, []);

  const logout = useCallback(async () => {
    clearRetryTimer();
    abortControllerRef.current?.abort();
    await signOutGoogle();
    managerRef.current?.openGuestWorkspace();
    setWorkspaceKey('guest');
    setMigrationPromptOpen(false);
    setIsAccountSwitchedNotice(false);
  }, [clearRetryTimer]);

  const scheduleAutoSync = useCallback(() => {
    const user = currentUserRef.current;
    if (!user) {
      void refreshGuestAndPending();
      return;
    }
    if (!navigator.onLine) {
      setSyncState((prev) => ({
        ...prev,
        status: 'OFFLINE_PENDING',
        errorKind: 'OFFLINE',
      }));
      return;
    }
    if (autoSyncTimerRef.current !== null) {
      window.clearTimeout(autoSyncTimerRef.current);
    }
    autoSyncTimerRef.current = window.setTimeout(() => {
      autoSyncTimerRef.current = null;
      if (currentUserRef.current && navigator.onLine) {
        void syncNow();
      }
    }, 2500);
  }, [refreshGuestAndPending, syncNow]);

  const runMigrationFlow = useCallback(async () => {
    const user = currentUserRef.current;
    const manager = managerRef.current;
    if (!user || !manager) return;

    const result = await runGuestMigration(manager, {
      targetUid: user.uid,
      targetEmail: user.email,
      syncCloud: async () => {
        const engine = getOrCreateSyncEngine();
        if (!engine) {
          throw new Error('Firebase Web App environment variables are missing.');
        }
        await engine.syncAll(user.uid);
      },
      onProgress: (journal) => {
        setActiveMigration({ ...journal });
      },
    });
    setActiveMigration(result);
    await refreshGuestAndPending(user.uid);
  }, [getOrCreateSyncEngine, refreshGuestAndPending]);

  const confirmClearGuest = useCallback(async () => {
    const manager = managerRef.current;
    if (!manager || !activeMigration) return;
    const done = await confirmClearGuestDatabase(
      manager,
      activeMigration.migrationId,
      true,
      (journal) => setActiveMigration({ ...journal })
    );
    setActiveMigration(done);
    await refreshGuestAndPending(done.targetUid);
    setMigrationPromptOpen(false);
  }, [activeMigration, refreshGuestAndPending]);

  const keepGuestSeparate = useCallback(async () => {
    const manager = managerRef.current;
    if (!manager) return;
    if (activeMigration) {
      await keepGuestSeparateAndUnlock(manager, activeMigration.migrationId);
    }
    setActiveMigration(null);
    setMigrationPromptOpen(false);
    await refreshGuestAndPending(currentUserRef.current?.uid);
    if (currentUserRef.current && navigator.onLine) {
      void syncNow();
    }
  }, [activeMigration, refreshGuestAndPending, syncNow]);

  const downloadMigrationBackup = useCallback(async () => {
    const user = currentUserRef.current;
    const manager = managerRef.current;
    if (!user || !manager || !activeMigration) return;
    const backup = await getMigrationBackup(manager, user.uid, activeMigration.migrationId);
    if (!backup) return;
    const blob = new Blob([backup.snapshotJson], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `hisab-bondhu-guest-backup-${activeMigration.migrationId}.json`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  }, [activeMigration]);

  const guestWriteLocked = Boolean(
    activeMigration &&
      activeMigration.guestWriteLocked &&
      activeMigration.state !== 'COMPLETED' &&
      activeMigration.state !== 'IDLE'
  );

  return {
    manager: managerRef.current,
    workspaceKey,
    syncState,
    guestCounts,
    activeMigration,
    migrationPromptOpen,
    guestWriteLocked,
    isAccountSwitchedNotice,
    dismissAccountSwitchedNotice: () => setIsAccountSwitchedNotice(false),
    loginWithGoogle,
    logout,
    syncNow,
    scheduleAutoSync,
    startGuestMigration: runMigrationFlow,
    resumeGuestMigration: runMigrationFlow,
    confirmClearGuest,
    keepGuestSeparate,
    downloadMigrationBackup,
    closeMigrationModal: () => setMigrationPromptOpen(false),
    openMigrationModal: () => setMigrationPromptOpen(true),
  };
}
