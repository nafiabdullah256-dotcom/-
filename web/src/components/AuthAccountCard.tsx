import {
  AlertTriangle,
  CheckCircle2,
  CloudOff,
  LogIn,
  LogOut,
  RefreshCw,
  ShieldCheck,
  UserCircle2,
} from 'lucide-react';
import type { ShellStrings } from '../i18n/strings';
import type { CloudSyncState, GuestWorkspaceCounts } from '../types/sync';

interface AuthAccountCardProps {
  strings: ShellStrings;
  syncState: CloudSyncState;
  envConfigured: boolean;
  guestCounts: GuestWorkspaceCounts | null;
  onSignIn: () => void;
  onSignOut: () => void;
  onSyncNow: () => void;
  onOpenMigration: () => void;
}

export function AuthAccountCard({
  strings,
  syncState,
  envConfigured,
  guestCounts,
  onSignIn,
  onSignOut,
  onSyncNow,
  onOpenMigration,
}: AuthAccountCardProps) {
  const { user, status, isAuthLoading, lastSyncedAtMillis, pendingTombstoneCount, errorMessage } =
    syncState;

  const formattedLastSync = lastSyncedAtMillis
    ? new Date(lastSyncedAtMillis).toLocaleString()
    : strings.authNeverSynced;

  return (
    <section className="card" aria-label={strings.authCardTitle} data-testid="auth_account_card">
      <div className="section-header" style={{ marginBottom: 14 }}>
        <h2 className="section-title">{strings.authCardTitle}</h2>
        <p className="section-subtitle">{strings.authScopeNotice}</p>
      </div>

      {!user ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div className="stat-card" style={{ boxShadow: 'none', background: 'var(--surface-muted)' }}>
            <div className="stat-icon teal" aria-hidden="true">
              <UserCircle2 size={22} />
            </div>
            <div>
              <h3 className="stat-label">{strings.authGuestMode}</h3>
              <p className="stat-value">{strings.authGuestHint}</p>
              {guestCounts && guestCounts.total > 0 && (
                <p className="stat-value" style={{ marginTop: 4, fontWeight: 600 }}>
                  {strings.migGuestCountLabel}: {guestCounts.total}
                </p>
              )}
            </div>
          </div>

          {!envConfigured && (
            <div className="alert-box warn" style={{ marginTop: 0 }}>
              <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
              <span>{strings.authEnvRequiredNotice}</span>
            </div>
          )}

          {errorMessage && (
            <div className="alert-box warn" style={{ marginTop: 0 }}>
              <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
              <span>{errorMessage}</span>
            </div>
          )}

          <button
            type="button"
            className="primary-button"
            disabled={!envConfigured || isAuthLoading}
            onClick={onSignIn}
            data-testid="google_sign_in_button"
            style={{ opacity: !envConfigured || isAuthLoading ? 0.6 : 1 }}
          >
            <LogIn size={18} aria-hidden="true" />
            <span>{strings.authSignInGoogle}</span>
          </button>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div className="stat-card" style={{ boxShadow: 'none', background: 'var(--emerald-wash)' }}>
            <div className="stat-icon emerald" aria-hidden="true">
              <ShieldCheck size={22} />
            </div>
            <div style={{ minWidth: 0 }}>
              <h3 className="stat-label">{user.displayName || user.email}</h3>
              <p className="stat-value" style={{ wordBreak: 'break-all' }}>
                {user.email}
              </p>
            </div>
          </div>

          <div
            className={`alert-box ${
              status === 'IDLE_SYNCED'
                ? 'ok'
                : status === 'ERROR' || status === 'OFFLINE_PENDING'
                  ? 'warn'
                  : 'ok'
            }`}
            style={{ marginTop: 0 }}
          >
            {status === 'OFFLINE_PENDING' ? (
              <CloudOff size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            ) : status === 'ERROR' ? (
              <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            ) : (
              <CheckCircle2 size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            )}
            <div>
              <strong>
                {status === 'SYNCING'
                  ? strings.authSyncing
                  : status === 'IDLE_SYNCED'
                    ? strings.authStatusSynced
                    : status === 'OFFLINE_PENDING'
                      ? strings.authStatusOfflinePending
                      : strings.authStatusError}
              </strong>
              <div style={{ fontSize: '0.8rem', marginTop: 4 }}>
                {strings.authLastSyncedLabel}: {formattedLastSync}
              </div>
              {pendingTombstoneCount > 0 && (
                <div style={{ fontSize: '0.8rem', marginTop: 2 }}>
                  {strings.authPendingTombstonesLabel}: {pendingTombstoneCount}
                </div>
              )}
              {errorMessage && (
                <div style={{ fontSize: '0.8rem', marginTop: 4 }}>{errorMessage}</div>
              )}
            </div>
          </div>

          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10 }}>
            <button
              type="button"
              className="primary-button"
              onClick={onSyncNow}
              disabled={status === 'SYNCING'}
              data-testid="sync_now_button"
            >
              <RefreshCw size={18} aria-hidden="true" />
              <span>{status === 'SYNCING' ? strings.authSyncing : strings.authSyncNow}</span>
            </button>

            {guestCounts && guestCounts.total > 0 && (
              <button
                type="button"
                className="secondary-button"
                onClick={onOpenMigration}
                data-testid="open_guest_migration_button"
              >
                <span>{strings.guestLockReviewBtn}</span>
              </button>
            )}

            <button
              type="button"
              className="secondary-button"
              onClick={onSignOut}
              data-testid="google_sign_out_button"
            >
              <LogOut size={18} aria-hidden="true" />
              <span>{strings.authSignOut}</span>
            </button>
          </div>
        </div>
      )}
    </section>
  );
}
