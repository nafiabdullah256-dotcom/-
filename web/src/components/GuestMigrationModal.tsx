import {
  AlertTriangle,
  CheckCircle2,
  Download,
  Lock,
  ShieldCheck,
  Trash2,
} from 'lucide-react';
import type { ShellStrings } from '../i18n/strings';
import type { GuestWorkspaceCounts, MigrationJournalRecord } from '../types/sync';

interface GuestMigrationModalProps {
  open: boolean;
  strings: ShellStrings;
  guestCounts: GuestWorkspaceCounts | null;
  journal: MigrationJournalRecord | null;
  onMerge: () => void;
  onResume: () => void;
  onConfirmClear: () => void;
  onKeepSeparate: () => void;
  onDownloadBackup: () => void;
  onClose: () => void;
}

export function GuestMigrationModal({
  open,
  strings,
  guestCounts,
  journal,
  onMerge,
  onResume,
  onConfirmClear,
  onKeepSeparate,
  onDownloadBackup,
  onClose,
}: GuestMigrationModalProps) {
  if (!open) return null;

  const state = journal?.state ?? 'IDLE';
  const totalCount = journal?.sourceCounts.total ?? guestCounts?.total ?? 0;

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={strings.migTitle}
      data-testid="guest_migration_modal"
    >
      <div className="modal-panel">
        <div className="section-header">
          <h2 className="section-title">{strings.migTitle}</h2>
          <p className="section-subtitle">{strings.migSubtitle}</p>
        </div>

        <div className="alert-box warn">
          <Lock size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
          <span>{strings.migWriteLockNotice}</span>
        </div>

        <div className="config-kv-list">
          <div className="config-kv">
            <div className="config-kv-label">{strings.migGuestCountLabel}</div>
            <div className="config-kv-value">{totalCount}</div>
          </div>
          <div className="config-kv">
            <div className="config-kv-label">{strings.migStateLabel}</div>
            <div className="config-kv-value">{strings.migStateNames[state] ?? state}</div>
          </div>
        </div>

        {journal?.verifiedAtMillis && state !== 'FAILED_RECOVERABLE' && (
          <div className="alert-box ok">
            <CheckCircle2 size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            <span>{strings.migVerifyOk}</span>
          </div>
        )}

        {state === 'READY_TO_CLEAR_GUEST' && (
          <div className="alert-box ok">
            <ShieldCheck size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            <span>{strings.migReadyToClearNotice}</span>
          </div>
        )}

        {journal?.errorMessage && (
          <div className="alert-box warn">
            <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
            <div>
              <div>{journal.errorMessage}</div>
              {journal.orphanKeys.length > 0 && (
                <div style={{ fontSize: '0.78rem', marginTop: 4 }}>
                  {journal.orphanKeys.slice(0, 5).join(', ')}
                </div>
              )}
            </div>
          </div>
        )}

        <div className="modal-actions">
          {state === 'IDLE' && (
            <button
              type="button"
              className="primary-button"
              onClick={onMerge}
              data-testid="migration_merge_button"
            >
              <span>{strings.migMergeButton}</span>
            </button>
          )}

          {(state === 'FAILED_RECOVERABLE' ||
            state === 'BACKUP_CREATED' ||
            state === 'COPYING_RECORDS' ||
            state === 'VERIFYING_INTEGRITY' ||
            state === 'AWAITING_CLOUD_SYNC') && (
            <button
              type="button"
              className="primary-button"
              onClick={onResume}
              data-testid="migration_resume_button"
            >
              <span>{strings.migResumeButton}</span>
            </button>
          )}

          {state === 'READY_TO_CLEAR_GUEST' && (
            <button
              type="button"
              className="primary-button"
              onClick={onConfirmClear}
              data-testid="migration_confirm_clear_button"
            >
              <Trash2 size={18} aria-hidden="true" />
              <span>{strings.migConfirmClearButton}</span>
            </button>
          )}

          {journal && (
            <button
              type="button"
              className="secondary-button"
              onClick={onDownloadBackup}
              data-testid="migration_download_backup_button"
            >
              <Download size={18} aria-hidden="true" />
              <span>{strings.migDownloadBackupButton}</span>
            </button>
          )}

          <button
            type="button"
            className="secondary-button"
            onClick={onKeepSeparate}
            data-testid="migration_keep_separate_button"
          >
            <span>{strings.migKeepSeparateButton}</span>
          </button>

          <button
            type="button"
            className="secondary-button"
            onClick={onClose}
            data-testid="migration_close_button"
          >
            <span>{strings.migCloseButton}</span>
          </button>
        </div>
      </div>
    </div>
  );
}
