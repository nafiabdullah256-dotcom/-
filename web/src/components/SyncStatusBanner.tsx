import { Info, Lock } from 'lucide-react';
import type { ShellStrings } from '../i18n/strings';

interface SyncStatusBannerProps {
  strings: ShellStrings;
  guestWriteLocked: boolean;
  isAccountSwitchedNotice: boolean;
  onReviewMigration: () => void;
  onDismissSwitchNotice: () => void;
}

export function SyncStatusBanner({
  strings,
  guestWriteLocked,
  isAccountSwitchedNotice,
  onReviewMigration,
  onDismissSwitchNotice,
}: SyncStatusBannerProps) {
  return (
    <>
      {guestWriteLocked && (
        <div className="offline-banner" role="alert" data-testid="guest_write_lock_banner">
          <div className="offline-banner-left">
            <Lock size={18} style={{ flexShrink: 0 }} aria-hidden="true" />
            <span>{strings.guestLockBanner}</span>
          </div>
          <button
            type="button"
            className="inline-link-button"
            onClick={onReviewMigration}
          >
            {strings.guestLockReviewBtn}
          </button>
        </div>
      )}

      {isAccountSwitchedNotice && (
        <div className="alert-box ok" style={{ marginTop: 0, justifyContent: 'space-between' }}>
          <div style={{ display: 'flex', alignItems: 'flex-start', gap: 10 }}>
            <Info size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            <span>{strings.authAccountSwitchedNotice}</span>
          </div>
          <button
            type="button"
            className="inline-link-button"
            onClick={onDismissSwitchNotice}
          >
            {strings.authDismiss}
          </button>
        </div>
      )}
    </>
  );
}
