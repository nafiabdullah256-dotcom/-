import { AlertTriangle, ExternalLink, Pencil, Trash2 } from 'lucide-react';
import type { CashTransactionLinkInfo } from '../../data/businessRepository';
import { categoryLabel, paymentMethodLabel } from '../../domain/categories';
import { formatDateLabel, formatTaka } from '../../domain/currency';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { LocalTransaction } from '../../types/sync';
import { ModalSheet } from '../ui/ModalSheet';

interface TransactionDetailSheetProps {
  record: LocalTransaction | null;
  linkInfo: CashTransactionLinkInfo | null;
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onClose: () => void;
  onEdit: (record: LocalTransaction) => void;
  onRequestDelete: (record: LocalTransaction) => void;
  onOpenParty: (partySyncId: string) => void;
  onOpenProduct: (productSyncId: string) => void;
}

export function TransactionDetailSheet({
  record,
  linkInfo,
  language,
  bStrings,
  guestWriteLocked,
  onClose,
  onEdit,
  onRequestDelete,
  onOpenParty,
  onOpenProduct,
}: TransactionDetailSheetProps) {
  if (!record) return null;

  const tone =
    record.type === 'INCOME' ? 'income' : record.type === 'EXPENSE' ? 'expense' : 'due';

  const linkNotice = linkInfo
    ? linkInfo.kind === 'PARTY_PAYMENT'
      ? bStrings.txLinkedBannerParty
      : linkInfo.kind === 'INVENTORY_PURCHASE'
        ? bStrings.txLinkedBannerPurchase
        : bStrings.txLinkedBannerSale
    : null;

  return (
    <ModalSheet
      open={Boolean(record)}
      title={bStrings.txDetailTitle}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="transaction_detail_sheet"
      footer={
        <div className="sheet-footer-actions">
          {!linkInfo ? (
            <>
              <button
                type="button"
                className="btn-danger-outline"
                disabled={guestWriteLocked}
                onClick={() => onRequestDelete(record)}
                data-testid="tx_detail_delete_btn"
              >
                <Trash2 size={16} aria-hidden="true" />
                {bStrings.delete}
              </button>
              <button
                type="button"
                className="btn-primary"
                disabled={guestWriteLocked}
                onClick={() => onEdit(record)}
                data-testid="tx_detail_edit_btn"
              >
                <Pencil size={16} aria-hidden="true" />
                {bStrings.edit}
              </button>
            </>
          ) : linkInfo.kind === 'PARTY_PAYMENT' ? (
            <button
              type="button"
              className="btn-primary"
              onClick={() => {
                onClose();
                onOpenParty(linkInfo.partySyncId);
              }}
              data-testid="tx_open_linked_party_btn"
            >
              <ExternalLink size={16} aria-hidden="true" />
              {bStrings.txOpenLinkedParty}
            </button>
          ) : (
            <button
              type="button"
              className="btn-primary"
              onClick={() => {
                onClose();
                onOpenProduct(linkInfo.productSyncId);
              }}
              data-testid="tx_open_linked_product_btn"
            >
              <ExternalLink size={16} aria-hidden="true" />
              {bStrings.txOpenLinkedProduct}
            </button>
          )}
        </div>
      }
    >
      <div className="detail-stack">
        <div className={`detail-amount-hero ${tone}`}>
          <span className="detail-type-badge">
            {record.type === 'INCOME'
              ? bStrings.filterIncome
              : record.type === 'EXPENSE'
                ? bStrings.filterExpense
                : bStrings.filterDue}
          </span>
          <p className="detail-amount-value">{formatTaka(record.amountPaisa, language)}</p>
        </div>

        {linkNotice && linkInfo && (
          <div className="alert-box warning" role="alert">
            <AlertTriangle size={18} aria-hidden="true" style={{ flexShrink: 0 }} />
            <div>
              <p className="alert-title">{bStrings.txCannotDirectDeleteTitle}</p>
              <p className="alert-body">
                {linkNotice}{' '}
                {linkInfo.kind === 'PARTY_PAYMENT'
                  ? bStrings.txCannotDirectDeleteBodyParty
                  : bStrings.txCannotDirectDeleteBodyInventory}
              </p>
            </div>
          </div>
        )}

        <dl className="detail-list">
          <div className="detail-item">
            <dt>{bStrings.txDescriptionLabel}</dt>
            <dd>{record.description}</dd>
          </div>
          <div className="detail-item">
            <dt>{bStrings.txCategoryLabel}</dt>
            <dd>{categoryLabel(record.categoryKey, record.type, language)}</dd>
          </div>
          <div className="detail-item">
            <dt>{bStrings.dateLabel}</dt>
            <dd>{formatDateLabel(record.dateEpochMillis, language)}</dd>
          </div>
          <div className="detail-item">
            <dt>{bStrings.txPaymentMethodLabel}</dt>
            <dd>{paymentMethodLabel(record.paymentMethod, language)}</dd>
          </div>
          {record.partyName && (
            <div className="detail-item">
              <dt>{bStrings.txPartyNameLabel}</dt>
              <dd>{record.partyName}</dd>
            </div>
          )}
          <div className="detail-item">
            <dt>{bStrings.txRefLabel}</dt>
            <dd className="mono">{record.referenceCode}</dd>
          </div>
        </dl>
      </div>
    </ModalSheet>
  );
}
