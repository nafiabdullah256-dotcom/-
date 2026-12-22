import { useMemo, useState } from 'react';
import { Minus, Plus, ReceiptText } from 'lucide-react';
import { TransactionRow } from '../components/business/TransactionRow';
import { EmptyState, SearchBar } from '../components/ui/CommonControls';
import type { CashTransactionLinkInfo } from '../data/businessRepository';
import { categoryLabel } from '../domain/categories';
import { localizeNumber, normalizeForSearch } from '../domain/currency';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type { LocalTransaction, TransactionType } from '../types/sync';

type TxFilter = 'ALL' | TransactionType;

interface TransactionsScreenProps {
  records: LocalTransaction[];
  cashLinks: Map<string, CashTransactionLinkInfo>;
  guestWriteLocked: boolean;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onAddIncome: () => void;
  onAddExpense: () => void;
  onRecordClick: (record: LocalTransaction) => void;
}

export function TransactionsScreen({
  records,
  cashLinks,
  guestWriteLocked,
  language,
  bStrings,
  onAddIncome,
  onAddExpense,
  onRecordClick,
}: TransactionsScreenProps) {
  const [filter, setFilter] = useState<TxFilter>('ALL');
  const [query, setQuery] = useState('');

  const filtered = useMemo(() => {
    const norm = normalizeForSearch(query);
    return records.filter((r) => {
      if (filter !== 'ALL' && r.type !== filter) return false;
      if (!norm) return true;
      return (
        normalizeForSearch(r.description).includes(norm) ||
        normalizeForSearch(r.partyName).includes(norm) ||
        normalizeForSearch(r.referenceCode).includes(norm) ||
        normalizeForSearch(categoryLabel(r.categoryKey, r.type, language)).includes(norm)
      );
    });
  }, [records, filter, query, language]);

  return (
    <div className="screen-stack" data-testid="transactions_screen">
      <div className="screen-title-row">
        <h1 className="screen-title">{bStrings.transactionsTitle}</h1>
        <span className="count-pill">
          {localizeNumber(filtered.length, language)}
          {bStrings.txCountSuffix}
        </span>
      </div>

      <div className="quick-actions-row">
        <button
          type="button"
          className="quick-action-btn income"
          disabled={guestWriteLocked}
          onClick={onAddIncome}
          data-testid="tx_screen_add_income"
        >
          <span className="qa-icon">
            <Plus size={18} />
          </span>
          <span>{bStrings.addIncome}</span>
        </button>
        <button
          type="button"
          className="quick-action-btn expense"
          disabled={guestWriteLocked}
          onClick={onAddExpense}
          data-testid="tx_screen_add_expense"
        >
          <span className="qa-icon">
            <Minus size={18} />
          </span>
          <span>{bStrings.addExpense}</span>
        </button>
      </div>

      <SearchBar
        value={query}
        placeholder={bStrings.searchPlaceholder}
        clearLabel={bStrings.clearSearch}
        onChange={setQuery}
        testId="tx_search_input"
      />

      <div className="chip-row" role="tablist" aria-label={bStrings.txTypeLabel}>
        {(['ALL', 'INCOME', 'EXPENSE', 'DUE'] as const).map((item) => (
          <button
            key={item}
            type="button"
            role="tab"
            aria-selected={filter === item}
            className={`filter-chip ${filter === item ? 'active' : ''}`}
            onClick={() => setFilter(item)}
            data-testid={`tx_filter_${item.toLowerCase()}`}
          >
            {item === 'ALL'
              ? bStrings.allFilter
              : item === 'INCOME'
                ? bStrings.filterIncome
                : item === 'EXPENSE'
                  ? bStrings.filterExpense
                  : bStrings.filterDue}
          </button>
        ))}
      </div>

      <section className="card">
        {filtered.length === 0 ? (
          <EmptyState
            icon={<ReceiptText size={26} />}
            title={records.length === 0 ? bStrings.noTransactionsYet : bStrings.noResultsFound}
            subtitle={records.length === 0 ? bStrings.noTransactionsSubtitle : undefined}
          />
        ) : (
          <div className="tx-list">
            {filtered.map((record) => (
              <TransactionRow
                key={record.syncId}
                record={record}
                language={language}
                bStrings={bStrings}
                isLinked={cashLinks.has(record.syncId)}
                onClick={() => onRecordClick(record)}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
