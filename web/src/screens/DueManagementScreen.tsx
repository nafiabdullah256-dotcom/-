import { useMemo, useState } from 'react';
import { CalendarDays, ChevronRight, ClockAlert, HandCoins } from 'lucide-react';
import {
  formatDateLabel,
  formatTaka,
  localizeNumber,
} from '../domain/currency';
import {
  filterDueItems,
  type DueDateFilter,
  type DueOverview,
  type DuePartyScope,
  type DueStatusFilter,
  type PartyOutstandingReportRow,
} from '../domain/dueManagementCalculator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import { EmptyState, SearchBar, SubScreenHeader } from '../components/ui/CommonControls';

type DueTab = 'TRACKER' | 'CUSTOMERS' | 'SUPPLIERS' | 'BY_DATE';

interface DueManagementScreenProps {
  dueOverview: DueOverview;
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onBack: () => void;
  onOpenParty: (partySyncId: string) => void;
  onQuickSettle: (partySyncId: string, suggestedAmountPaisa: number) => void;
}

export function DueManagementScreen({
  dueOverview,
  language,
  bStrings,
  guestWriteLocked,
  onBack,
  onOpenParty,
  onQuickSettle,
}: DueManagementScreenProps) {
  const [activeTab, setActiveTab] = useState<DueTab>('TRACKER');
  const [partyScope, setPartyScope] = useState<DuePartyScope>('ALL');
  const [statusFilter, setStatusFilter] = useState<DueStatusFilter>('ALL');
  const [dateFilter, setDateFilter] = useState<DueDateFilter>('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const filteredItems = useMemo(
    () =>
      filterDueItems(dueOverview.items, {
        partyScope,
        statusFilter,
        dateFilter,
        searchQuery,
      }),
    [dueOverview.items, partyScope, statusFilter, dateFilter, searchQuery]
  );

  const renderPartyReportList = (rows: readonly PartyOutstandingReportRow[]) => {
    const q = searchQuery.trim().toLowerCase();
    const filtered = q
      ? rows.filter(
          (r) =>
            r.partyName.toLowerCase().includes(q) ||
            r.partyPhone.toLowerCase().includes(q)
        )
      : rows;
    if (filtered.length === 0) {
      return (
        <div className="card">
          <EmptyState icon={<HandCoins size={26} />} title={bStrings.dueNoItems} />
        </div>
      );
    }
    return (
      <div className="list-card">
        {filtered.map((row) => (
          <div key={row.partySyncId} className="due-report-row">
            <button
              type="button"
              className="due-report-main"
              onClick={() => onOpenParty(row.partySyncId)}
            >
              <div className="party-row-main">
                <p className="party-row-name">{row.partyName}</p>
                <p className="party-row-sub">
                  {row.overdueItemCount > 0 ? (
                    <span className="status-pill overdue">
                      {localizeNumber(row.overdueItemCount, language)} {bStrings.overdueLabel}
                    </span>
                  ) : row.status === 'PAID' ? (
                    <span className="status-pill paid">{bStrings.dueStatusPaid}</span>
                  ) : row.status === 'PARTIAL' ? (
                    <span className="status-pill partial">{bStrings.dueStatusPartial}</span>
                  ) : (
                    <span className="status-pill unpaid">{bStrings.dueStatusUnpaid}</span>
                  )}
                  {row.earliestOpenDueDateMillis !== null && (
                    <span>
                      · {formatDateLabel(row.earliestOpenDueDateMillis, language)}
                    </span>
                  )}
                </p>
              </div>
              <div className="party-row-right">
                <strong
                  className={`party-row-amount ${row.outstandingPaisa > 0 ? (row.partyType === 'CUSTOMER' ? 'income' : 'expense') : 'muted'}`}
                >
                  {formatTaka(row.outstandingPaisa, language)}
                </strong>
                <ChevronRight size={16} className="muted-icon" aria-hidden="true" />
              </div>
            </button>
            {row.outstandingPaisa > 0 && (
              <div className="due-report-actions">
                <button
                  type="button"
                  className="btn-secondary btn-sm"
                  disabled={guestWriteLocked}
                  onClick={() => onQuickSettle(row.partySyncId, row.outstandingPaisa)}
                >
                  {row.partyType === 'CUSTOMER'
                    ? bStrings.dueCollectAction
                    : bStrings.duePayAction}
                </button>
              </div>
            )}
          </div>
        ))}
      </div>
    );
  };

  return (
    <div className="screen-stack">
      <SubScreenHeader
        title={bStrings.dueScreenTitle}
        backLabel={bStrings.back}
        onBack={onBack}
      />

      <div className="summary-strip-3">
        <div className="mini-stat-card">
          <span className="mini-stat-label">{bStrings.receivables}</span>
          <strong className="mini-stat-value income">
            {formatTaka(dueOverview.summary.totalCustomerReceivablesPaisa, language)}
          </strong>
        </div>
        <div className="mini-stat-card">
          <span className="mini-stat-label">{bStrings.payables}</span>
          <strong className="mini-stat-value expense">
            {formatTaka(dueOverview.summary.totalSupplierPayablesPaisa, language)}
          </strong>
        </div>
        <div className="mini-stat-card">
          <span className="mini-stat-label">{bStrings.overdueLabel}</span>
          <strong className="mini-stat-value overdue">
            {formatTaka(dueOverview.summary.totalOverduePaisa, language)}
          </strong>
        </div>
      </div>

      <div className="segmented-tabs scroll" role="tablist">
        {(
          [
            ['TRACKER', bStrings.dueTabTracker],
            ['CUSTOMERS', bStrings.dueTabCustomers],
            ['SUPPLIERS', bStrings.dueTabSuppliers],
            ['BY_DATE', bStrings.dueTabByDate],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            role="tab"
            aria-selected={activeTab === id}
            className={`segmented-tab ${activeTab === id ? 'active' : ''}`}
            onClick={() => setActiveTab(id)}
            data-testid={`due_tab_${id.toLowerCase()}`}
          >
            {label}
          </button>
        ))}
      </div>

      {activeTab !== 'BY_DATE' && (
        <SearchBar
          value={searchQuery}
          placeholder={bStrings.partySearchPlaceholder}
          clearLabel={bStrings.clearSearch}
          onChange={setSearchQuery}
          testId="due_search_input"
        />
      )}

      {activeTab === 'TRACKER' && (
        <>
          <div className="filter-group">
            <div className="filter-chip-row">
              {(
                [
                  ['ALL', bStrings.dueScopeAll],
                  ['CUSTOMER', bStrings.dueTabCustomers],
                  ['SUPPLIER', bStrings.dueTabSuppliers],
                ] as const
              ).map(([id, label]) => (
                <button
                  key={id}
                  type="button"
                  className={`chip-btn ${partyScope === id ? 'active' : ''}`}
                  onClick={() => setPartyScope(id)}
                >
                  {label}
                </button>
              ))}
            </div>
            <div className="filter-chip-row">
              {(
                [
                  ['ALL', bStrings.allFilter],
                  ['OVERDUE', bStrings.dueStatusOverdue],
                  ['UNPAID', bStrings.dueStatusUnpaid],
                  ['PARTIAL', bStrings.dueStatusPartial],
                  ['PAID', bStrings.dueStatusPaid],
                ] as const
              ).map(([id, label]) => (
                <button
                  key={id}
                  type="button"
                  className={`chip-btn ${statusFilter === id ? 'active' : ''}`}
                  onClick={() => setStatusFilter(id)}
                >
                  {label}
                </button>
              ))}
            </div>
            <div className="filter-chip-row">
              {(
                [
                  ['ALL', bStrings.dueDateAll],
                  ['TODAY', bStrings.dueDateToday],
                  ['NEXT_7_DAYS', bStrings.dueDateNext7],
                  ['THIS_MONTH', bStrings.dueDateThisMonth],
                ] as const
              ).map(([id, label]) => (
                <button
                  key={id}
                  type="button"
                  className={`chip-btn ${dateFilter === id ? 'active' : ''}`}
                  onClick={() => setDateFilter(id)}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>

          {filteredItems.length === 0 ? (
            <div className="card">
              <EmptyState icon={<ClockAlert size={26} />} title={bStrings.dueNoItems} />
            </div>
          ) : (
            <div className="list-card">
              {filteredItems.map((item) => (
                <div key={item.entrySyncId} className="due-item-card">
                  <button
                    type="button"
                    className="due-item-top"
                    onClick={() => onOpenParty(item.partySyncId)}
                  >
                    <div className="party-row-main">
                      <p className="party-row-name">{item.partyName}</p>
                      <p className="party-row-sub">
                        {bStrings.partyEntryLabels[item.entryType] ?? item.entryType}
                        {item.dueDateEpochMillis !== undefined
                          ? ` · ${formatDateLabel(item.dueDateEpochMillis, language)}`
                          : ` · ${bStrings.dueUndatedLabel}`}
                      </p>
                    </div>
                    <div className="party-row-right">
                      {item.isOverdue ? (
                        <span className="status-pill overdue">
                          {localizeNumber(item.daysOverdue, language)}{' '}
                          {bStrings.dueDaysOverdueSuffix}
                        </span>
                      ) : item.status === 'PAID' ? (
                        <span className="status-pill paid">{bStrings.dueStatusPaid}</span>
                      ) : item.status === 'PARTIAL' ? (
                        <span className="status-pill partial">{bStrings.dueStatusPartial}</span>
                      ) : (
                        <span className="status-pill unpaid">{bStrings.dueStatusUnpaid}</span>
                      )}
                    </div>
                  </button>
                  <div className="due-item-bottom">
                    <div className="due-item-amounts">
                      <span>
                        {bStrings.dueOriginalLabel}:{' '}
                        <strong>{formatTaka(item.originalAmountPaisa, language)}</strong>
                      </span>
                      <span>
                        {bStrings.dueRemainingLabel}:{' '}
                        <strong
                          className={
                            item.remainingPaisa > 0
                              ? item.partyType === 'CUSTOMER'
                                ? 'income'
                                : 'expense'
                              : ''
                          }
                        >
                          {formatTaka(item.remainingPaisa, language)}
                        </strong>
                      </span>
                    </div>
                    {item.remainingPaisa > 0 && (
                      <button
                        type="button"
                        className="btn-primary btn-sm"
                        disabled={guestWriteLocked}
                        onClick={() => onQuickSettle(item.partySyncId, item.remainingPaisa)}
                        data-testid={`due_settle_${item.entrySyncId}`}
                      >
                        {item.partyType === 'CUSTOMER'
                          ? bStrings.dueCollectAction
                          : bStrings.duePayAction}
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </>
      )}

      {activeTab === 'CUSTOMERS' && renderPartyReportList(dueOverview.customerReport)}
      {activeTab === 'SUPPLIERS' && renderPartyReportList(dueOverview.supplierReport)}

      {activeTab === 'BY_DATE' &&
        (dueOverview.dateSummary.length === 0 ? (
          <div className="card">
            <EmptyState icon={<CalendarDays size={26} />} title={bStrings.dueNoItems} />
          </div>
        ) : (
          <div className="list-card">
            {dueOverview.dateSummary.map((row) => (
              <div key={row.dateKey} className="due-date-row">
                <div>
                  <p className="party-row-name">
                    {row.dateEpochMillis !== null
                      ? formatDateLabel(row.dateEpochMillis, language)
                      : bStrings.dueUndatedLabel}
                  </p>
                  <p className="party-row-sub">
                    {localizeNumber(row.itemCount, language)}{' '}
                    {language === 'bn' ? 'টি বকেয়া' : 'items'}
                    {row.overdueCount > 0 && (
                      <span className="status-pill overdue" style={{ marginLeft: 6 }}>
                        {localizeNumber(row.overdueCount, language)} {bStrings.overdueLabel}
                      </span>
                    )}
                  </p>
                </div>
                <div className="due-date-amounts">
                  {row.receivableRemainingPaisa > 0 && (
                    <span className="income">
                      {bStrings.receivables}: {formatTaka(row.receivableRemainingPaisa, language)}
                    </span>
                  )}
                  {row.payableRemainingPaisa > 0 && (
                    <span className="expense">
                      {bStrings.payables}: {formatTaka(row.payableRemainingPaisa, language)}
                    </span>
                  )}
                </div>
              </div>
            ))}
          </div>
        ))}
    </div>
  );
}
