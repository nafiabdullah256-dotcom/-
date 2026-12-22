import { ArrowDownLeft, ArrowUpRight, Clock, Link2 } from 'lucide-react';
import { categoryLabel, paymentMethodLabel } from '../../domain/categories';
import { formatShortDate, formatTaka } from '../../domain/currency';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { LocalTransaction } from '../../types/sync';

export function TransactionRow({
  record,
  language,
  bStrings,
  isLinked = false,
  onClick,
}: {
  record: LocalTransaction;
  language: AppLanguage;
  bStrings: BusinessStrings;
  isLinked?: boolean;
  onClick: () => void;
}) {
  const isIncome = record.type === 'INCOME';
  const isExpense = record.type === 'EXPENSE';
  const tone = isIncome ? 'income' : isExpense ? 'expense' : 'due';

  return (
    <button
      type="button"
      className="tx-row"
      onClick={onClick}
      data-testid={`tx_row_${record.syncId}`}
    >
      <div className={`tx-row-icon ${tone}`} aria-hidden="true">
        {isIncome ? (
          <ArrowDownLeft size={18} />
        ) : isExpense ? (
          <ArrowUpRight size={18} />
        ) : (
          <Clock size={18} />
        )}
      </div>

      <div className="tx-row-main">
        <p className="tx-row-desc">{record.description}</p>
        <p className="tx-row-meta">
          <span>{categoryLabel(record.categoryKey, record.type, language)}</span>
          <span aria-hidden="true">•</span>
          <span>{formatShortDate(record.dateEpochMillis, language)}</span>
          {record.partyName && (
            <>
              <span aria-hidden="true">•</span>
              <span>{record.partyName}</span>
            </>
          )}
          {isLinked && (
            <span className="pill-mini" title={bStrings.partyEntryCashLinkedBadge}>
              <Link2 size={11} aria-hidden="true" />
              {bStrings.partyEntryCashLinkedBadge}
            </span>
          )}
        </p>
      </div>

      <div className="tx-row-right">
        <p className={`tx-row-amount ${tone}`}>
          {formatTaka(record.amountPaisa, language, !isLinked && record.type !== 'DUE')}
        </p>
        <p className="tx-row-method">{paymentMethodLabel(record.paymentMethod, language)}</p>
      </div>
    </button>
  );
}
