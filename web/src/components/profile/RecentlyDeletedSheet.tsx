import { RotateCcw, Trash2 } from 'lucide-react';
import { formatDateLabel, formatTaka } from '../../domain/currency';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { SyncTombstoneRecord } from '../../types/sync';
import { EmptyState } from '../ui/CommonControls';
import { ModalSheet } from '../ui/ModalSheet';

interface RecentlyDeletedSheetProps {
  open: boolean;
  tombstones: readonly SyncTombstoneRecord[];
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onClose: () => void;
  onRestore: (syncId: string) => Promise<void>;
}

function summarizeSnapshot(
  tomb: SyncTombstoneRecord,
  language: AppLanguage
): string {
  if (!tomb.previousSnapshotJson) return tomb.syncId;
  try {
    const obj = JSON.parse(tomb.previousSnapshotJson) as Record<string, unknown>;
    if (tomb.entityType === 'TRANSACTION') {
      const desc = typeof obj.description === 'string' ? obj.description : '';
      const amt = typeof obj.amountPaisa === 'number' ? formatTaka(obj.amountPaisa, language) : '';
      return [desc, amt].filter(Boolean).join(' · ') || tomb.syncId;
    }
    if (tomb.entityType === 'PARTY') {
      const name = typeof obj.name === 'string' ? obj.name : '';
      const phone = typeof obj.phone === 'string' ? obj.phone : '';
      return [name, phone].filter(Boolean).join(' · ') || tomb.syncId;
    }
    if (tomb.entityType === 'PARTY_TRANSACTION') {
      const note = typeof obj.note === 'string' ? obj.note : '';
      const amt = typeof obj.amountPaisa === 'number' ? formatTaka(obj.amountPaisa, language) : '';
      return [amt, note].filter(Boolean).join(' · ') || tomb.syncId;
    }
    if (tomb.entityType === 'PRODUCT') {
      const name = typeof obj.name === 'string' ? obj.name : '';
      const sku = typeof obj.sku === 'string' ? obj.sku : '';
      return [name, sku].filter(Boolean).join(' · ') || tomb.syncId;
    }
    if (tomb.entityType === 'PURCHASE') {
      const sup = typeof obj.supplierName === 'string' ? obj.supplierName : '';
      const amt = typeof obj.totalPaisa === 'number' ? formatTaka(obj.totalPaisa, language) : '';
      return [amt, sup].filter(Boolean).join(' · ') || tomb.syncId;
    }
    if (tomb.entityType === 'SALE') {
      const cust = typeof obj.customerName === 'string' ? obj.customerName : '';
      const amt =
        typeof obj.totalAmountPaisa === 'number' ? formatTaka(obj.totalAmountPaisa, language) : '';
      return [amt, cust].filter(Boolean).join(' · ') || tomb.syncId;
    }
    if (tomb.entityType === 'STOCK_MOVEMENT') {
      const note = typeof obj.note === 'string' ? obj.note : '';
      return note || tomb.syncId;
    }
    return tomb.syncId;
  } catch {
    return tomb.syncId;
  }
}

export function RecentlyDeletedSheet({
  open,
  tombstones,
  language,
  bStrings,
  guestWriteLocked,
  onClose,
  onRestore,
}: RecentlyDeletedSheetProps) {
  return (
    <ModalSheet
      open={open}
      title={bStrings.profRecentlyDeletedTitle}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="recently_deleted_sheet"
    >
      {tombstones.length === 0 ? (
        <EmptyState
          icon={<Trash2 size={28} />}
          title={bStrings.profNoDeletedItems}
        />
      ) : (
        <div className="list-card">
          {tombstones.map((tomb) => (
            <div
              key={tomb.syncId}
              className="recovery-row"
              data-testid={`recovery_row_${tomb.syncId}`}
            >
              <div className="recovery-main">
                <span className="status-pill unpaid">
                  {bStrings.profEntityLabels[tomb.entityType] ?? tomb.entityType}
                </span>
                <p className="recovery-title">{summarizeSnapshot(tomb, language)}</p>
                <p className="party-row-sub">
                  {formatDateLabel(tomb.deletedAtMillis, language)}
                </p>
              </div>
              <button
                type="button"
                className="btn-secondary btn-sm"
                disabled={guestWriteLocked}
                onClick={() => void onRestore(tomb.syncId)}
                data-testid={`recovery_restore_${tomb.syncId}`}
              >
                <RotateCcw size={14} aria-hidden="true" />
                {bStrings.profRestoreBtn}
              </button>
            </div>
          ))}
        </div>
      )}
    </ModalSheet>
  );
}
