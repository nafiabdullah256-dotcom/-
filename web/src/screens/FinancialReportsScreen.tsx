import { useMemo, useState } from 'react';
import {
  BarChart3,
  ChevronLeft,
  ChevronRight,
  Users,
} from 'lucide-react';
import {
  addDaysLocal,
  formatDateLabel,
  formatMonthYearLabel,
  formatTaka,
  localizeNumber,
  shiftMonth,
} from '../domain/currency';
import {
  computeFinancialReportsBundle,
  type PartyDueReport,
  type ReportFilterState,
} from '../domain/financialReportsCalculator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type {
  LocalInventorySale,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalTransaction,
} from '../types/sync';
import { TransactionRow } from '../components/business/TransactionRow';
import { DateField, EmptyState, SubScreenHeader } from '../components/ui/CommonControls';

type ReportTab = 'OVERVIEW' | 'DAILY' | 'MONTHLY' | 'CUSTOMERS' | 'SUPPLIERS';

interface FinancialReportsScreenProps {
  transactions: readonly LocalTransaction[];
  parties: readonly LocalParty[];
  partyTransactions: readonly LocalPartyTransaction[];
  sales: readonly LocalInventorySale[];
  products: readonly LocalProduct[];
  linkedCashIds: ReadonlySet<string>;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onBack: () => void;
  onSelectTransaction: (record: LocalTransaction) => void;
  onOpenParty: (partySyncId: string) => void;
}

export function FinancialReportsScreen({
  transactions,
  parties,
  partyTransactions,
  sales,
  products,
  linkedCashIds,
  language,
  bStrings,
  onBack,
  onSelectTransaction,
  onOpenParty,
}: FinancialReportsScreenProps) {
  const [activeTab, setActiveTab] = useState<ReportTab>('OVERVIEW');
  const [filterState, setFilterState] = useState<ReportFilterState>(() => {
    const now = new Date();
    return {
      dateRange: { startDateEpochMillis: null, endDateEpochMillis: null },
      selectedDailyDateMillis: now.getTime(),
      selectedYear: now.getFullYear(),
      selectedMonth: now.getMonth(),
    };
  });

  const bundle = useMemo(
    () =>
      computeFinancialReportsBundle(
        transactions,
        parties,
        partyTransactions,
        filterState,
        sales,
        products
      ),
    [transactions, parties, partyTransactions, filterState, sales, products]
  );

  const renderPartyDueReport = (report: PartyDueReport) => (
    <div className="screen-stack">
      <div className="metric-pair-grid">
        <div className="metric-card">
          <span className="metric-card-label">
            {report.partyType === 'CUSTOMER' ? bStrings.receivables : bStrings.payables}
          </span>
          <strong
            className={`metric-card-value ${report.partyType === 'CUSTOMER' ? 'income' : 'expense'}`}
          >
            {formatTaka(report.totalOutstandingPaisa, language)}
          </strong>
        </div>
        <div className="metric-card">
          <span className="metric-card-label">{bStrings.repPeriodPayments}</span>
          <strong className="metric-card-value">
            {formatTaka(report.totalPaidInPeriodPaisa, language)}
          </strong>
        </div>
      </div>

      {report.entries.length === 0 ? (
        <div className="card">
          <EmptyState icon={<Users size={26} />} title={bStrings.repNoPeriodData} />
        </div>
      ) : (
        <div className="list-card">
          {report.entries.map((entry) => (
            <button
              key={entry.party.syncId}
              type="button"
              className="party-row"
              onClick={() => onOpenParty(entry.party.syncId)}
            >
              <div
                className={`party-avatar ${report.partyType === 'CUSTOMER' ? 'customer' : 'supplier'}`}
              >
                {entry.party.name.trim().charAt(0).toUpperCase() || '?'}
              </div>
              <div className="party-row-main">
                <p className="party-row-name">{entry.party.name}</p>
                <p className="party-row-sub">
                  {bStrings.repAllTimePaid}: {formatTaka(entry.totalPaidAllTimePaisa, language)}
                </p>
              </div>
              <div className="party-row-right">
                <strong
                  className={`party-row-amount ${entry.outstandingPaisa > 0 ? (report.partyType === 'CUSTOMER' ? 'income' : 'expense') : 'muted'}`}
                >
                  {formatTaka(entry.outstandingPaisa, language)}
                </strong>
                {entry.periodPaymentsPaisa > 0 && (
                  <span className="tx-row-meta">
                    {bStrings.repPeriodPayments}: {formatTaka(entry.periodPaymentsPaisa, language)}
                  </span>
                )}
              </div>
            </button>
          ))}
        </div>
      )}
    </div>
  );

  const ov = bundle.overview;

  return (
    <div className="screen-stack">
      <SubScreenHeader
        title={bStrings.repScreenTitle}
        backLabel={bStrings.back}
        onBack={onBack}
      />

      <div className="segmented-tabs scroll" role="tablist">
        {(
          [
            ['OVERVIEW', bStrings.repTabOverview],
            ['DAILY', bStrings.repTabDaily],
            ['MONTHLY', bStrings.repTabMonthly],
            ['CUSTOMERS', bStrings.repTabCustomers],
            ['SUPPLIERS', bStrings.repTabSuppliers],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            role="tab"
            aria-selected={activeTab === id}
            className={`segmented-tab ${activeTab === id ? 'active' : ''}`}
            onClick={() => setActiveTab(id)}
            data-testid={`reports_tab_${id.toLowerCase()}`}
          >
            {label}
          </button>
        ))}
      </div>

      {activeTab === 'OVERVIEW' && (
        <>
          <div className="card compact-card">
            <div className="form-row-2">
              <DateField
                label={bStrings.repStartDate}
                valueMillis={filterState.dateRange.startDateEpochMillis}
                onChangeMillis={(val) =>
                  setFilterState((prev) => ({
                    ...prev,
                    dateRange: { ...prev.dateRange, startDateEpochMillis: val },
                  }))
                }
                allowEmpty
              />
              <DateField
                label={bStrings.repEndDate}
                valueMillis={filterState.dateRange.endDateEpochMillis}
                onChangeMillis={(val) =>
                  setFilterState((prev) => ({
                    ...prev,
                    dateRange: { ...prev.dateRange, endDateEpochMillis: val },
                  }))
                }
                allowEmpty
              />
            </div>
            {ov.isFilteredByRange && (
              <button
                type="button"
                className="btn-ghost btn-sm"
                style={{ marginTop: 8 }}
                onClick={() =>
                  setFilterState((prev) => ({
                    ...prev,
                    dateRange: { startDateEpochMillis: null, endDateEpochMillis: null },
                  }))
                }
              >
                {bStrings.repClearRange}
              </button>
            )}
          </div>

          <section
            className={`balance-hero ${ov.netProfitLossPaisa >= 0 ? 'emerald-hero' : 'rose-hero'}`}
          >
            <p className="balance-hero-label">
              {ov.netProfitLossPaisa >= 0 ? bStrings.netProfitLabel : bStrings.netLossLabel}
            </p>
            <p className="balance-hero-amount">
              {formatTaka(ov.netProfitLossPaisa, language, true)}
            </p>
            <div className="balance-hero-stats">
              <div>
                <span className="hero-stat-label">{bStrings.repOperatingRevenue}</span>
                <strong className="hero-stat-value">
                  {formatTaka(ov.totalIncomePaisa, language)}
                </strong>
              </div>
              <div>
                <span className="hero-stat-label">{bStrings.repOperatingExpense}</span>
                <strong className="hero-stat-value">
                  {formatTaka(ov.totalExpensePaisa, language)}
                </strong>
              </div>
            </div>
          </section>

          <div className="metric-pair-grid">
            <div className="metric-card">
              <span className="metric-card-label">{bStrings.repCogsLabel}</span>
              <strong className="metric-card-value expense">
                {formatTaka(ov.costOfGoodsSoldPaisa, language)}
              </strong>
            </div>
            <div className="metric-card">
              <span className="metric-card-label">{bStrings.repGrossProfit}</span>
              <strong
                className={`metric-card-value ${ov.grossProfitPaisa >= 0 ? 'income' : 'expense'}`}
              >
                {formatTaka(ov.grossProfitPaisa, language, true)}
              </strong>
            </div>
          </div>

          <div className="card">
            <h2 className="section-heading" style={{ marginBottom: 10 }}>
              {bStrings.repCashVsProfitTitle}
            </h2>
            <dl className="detail-list">
              <div className="detail-item">
                <dt>{bStrings.repCashInflow}</dt>
                <dd className="income">{formatTaka(ov.cashInflowPaisa, language)}</dd>
              </div>
              <div className="detail-item">
                <dt>{bStrings.repCashOutflow}</dt>
                <dd className="expense">{formatTaka(ov.cashOutflowPaisa, language)}</dd>
              </div>
              <div className="detail-item">
                <dt>{bStrings.repNetCashFlow}</dt>
                <dd className={ov.netCashFlowPaisa >= 0 ? 'income' : 'expense'}>
                  {formatTaka(ov.netCashFlowPaisa, language, true)}
                </dd>
              </div>
              <div className="detail-item">
                <dt>{bStrings.repStockPurchaseAsset}</dt>
                <dd>{formatTaka(ov.inventoryPurchasesCashOutflowPaisa, language)}</dd>
              </div>
              <div className="detail-item">
                <dt>{bStrings.repCreditSalesRev}</dt>
                <dd>{formatTaka(ov.creditInventorySalesRevenuePaisa, language)}</dd>
              </div>
            </dl>
            <p className="info-footnote">{bStrings.repSettlementsNote}</p>
          </div>
        </>
      )}

      {activeTab === 'DAILY' && (
        <>
          <div className="period-navigator">
            <button
              type="button"
              className="icon-btn"
              onClick={() =>
                setFilterState((prev) => ({
                  ...prev,
                  selectedDailyDateMillis: addDaysLocal(prev.selectedDailyDateMillis, -1),
                }))
              }
              aria-label="Previous day"
            >
              <ChevronLeft size={20} />
            </button>
            <div style={{ flex: 1, maxWidth: 220 }}>
              <DateField
                label=""
                valueMillis={filterState.selectedDailyDateMillis}
                onChangeMillis={(v) => {
                  if (v !== null) {
                    setFilterState((prev) => ({ ...prev, selectedDailyDateMillis: v }));
                  }
                }}
              />
            </div>
            <button
              type="button"
              className="icon-btn"
              onClick={() =>
                setFilterState((prev) => ({
                  ...prev,
                  selectedDailyDateMillis: addDaysLocal(prev.selectedDailyDateMillis, 1),
                }))
              }
              aria-label="Next day"
            >
              <ChevronRight size={20} />
            </button>
          </div>

          <div className="summary-strip-3">
            <div className="mini-stat-card">
              <span className="mini-stat-label">{bStrings.filterIncome}</span>
              <strong className="mini-stat-value income">
                {formatTaka(bundle.dailyReport.totalIncomePaisa, language)}
              </strong>
            </div>
            <div className="mini-stat-card">
              <span className="mini-stat-label">{bStrings.filterExpense}</span>
              <strong className="mini-stat-value expense">
                {formatTaka(bundle.dailyReport.totalExpensePaisa, language)}
              </strong>
            </div>
            <div className="mini-stat-card">
              <span className="mini-stat-label">{bStrings.repNetCashFlow}</span>
              <strong
                className={`mini-stat-value ${bundle.dailyReport.netCashFlowPaisa >= 0 ? 'income' : 'expense'}`}
              >
                {formatTaka(bundle.dailyReport.netCashFlowPaisa, language, true)}
              </strong>
            </div>
          </div>

          {bundle.dailyReport.transactions.length === 0 ? (
            <div className="card">
              <EmptyState icon={<BarChart3 size={26} />} title={bStrings.repNoPeriodData} />
            </div>
          ) : (
            <div className="list-card">
              {bundle.dailyReport.transactions.map((item) => (
                <TransactionRow
                  key={item.record.syncId}
                  record={item.record}
                  language={language}
                  bStrings={bStrings}
                  isLinked={linkedCashIds.has(item.record.syncId)}
                  onClick={() => onSelectTransaction(item.record)}
                />
              ))}
            </div>
          )}
        </>
      )}

      {activeTab === 'MONTHLY' && (
        <>
          <div className="period-navigator">
            <button
              type="button"
              className="icon-btn"
              onClick={() =>
                setFilterState((prev) => {
                  const next = shiftMonth(prev.selectedYear, prev.selectedMonth, -1);
                  return { ...prev, selectedYear: next.year, selectedMonth: next.month };
                })
              }
              aria-label="Previous month"
            >
              <ChevronLeft size={20} />
            </button>
            <strong className="period-label">
              {formatMonthYearLabel(
                filterState.selectedYear,
                filterState.selectedMonth,
                language
              )}
            </strong>
            <button
              type="button"
              className="icon-btn"
              onClick={() =>
                setFilterState((prev) => {
                  const next = shiftMonth(prev.selectedYear, prev.selectedMonth, 1);
                  return { ...prev, selectedYear: next.year, selectedMonth: next.month };
                })
              }
              aria-label="Next month"
            >
              <ChevronRight size={20} />
            </button>
          </div>

          <div className="summary-strip-3">
            <div className="mini-stat-card">
              <span className="mini-stat-label">{bStrings.filterIncome}</span>
              <strong className="mini-stat-value income">
                {formatTaka(bundle.monthlyReport.totalIncomePaisa, language)}
              </strong>
            </div>
            <div className="mini-stat-card">
              <span className="mini-stat-label">{bStrings.filterExpense}</span>
              <strong className="mini-stat-value expense">
                {formatTaka(bundle.monthlyReport.totalExpensePaisa, language)}
              </strong>
            </div>
            <div className="mini-stat-card">
              <span className="mini-stat-label">{bStrings.netProfitLabel}</span>
              <strong
                className={`mini-stat-value ${bundle.monthlyReport.netProfitLossPaisa >= 0 ? 'income' : 'expense'}`}
              >
                {formatTaka(bundle.monthlyReport.netProfitLossPaisa, language, true)}
              </strong>
            </div>
          </div>

          <h2 className="section-heading">{bStrings.repDailyBreakdown}</h2>
          {bundle.monthlyReport.dailyBreakdown.length === 0 ? (
            <div className="card">
              <EmptyState icon={<BarChart3 size={26} />} title={bStrings.repNoPeriodData} />
            </div>
          ) : (
            <div className="list-card">
              {bundle.monthlyReport.dailyBreakdown.map((row) => (
                <button
                  key={row.dateKey}
                  type="button"
                  className="breakdown-row"
                  onClick={() => {
                    setFilterState((prev) => ({
                      ...prev,
                      selectedDailyDateMillis: row.dateEpochMillis,
                    }));
                    setActiveTab('DAILY');
                  }}
                >
                  <div>
                    <p className="party-row-name">
                      {formatDateLabel(row.dateEpochMillis, language)}
                    </p>
                    <p className="party-row-sub">
                      {localizeNumber(row.entryCount, language)}
                      {bStrings.txCountSuffix}
                    </p>
                  </div>
                  <div className="breakdown-amounts">
                    <span className="income">+{formatTaka(row.incomePaisa, language)}</span>
                    <span className="expense">−{formatTaka(row.expensePaisa, language)}</span>
                    <strong className={row.netPaisa >= 0 ? 'income' : 'expense'}>
                      {formatTaka(row.netPaisa, language, true)}
                    </strong>
                  </div>
                </button>
              ))}
            </div>
          )}
        </>
      )}

      {activeTab === 'CUSTOMERS' && renderPartyDueReport(bundle.customerReport)}
      {activeTab === 'SUPPLIERS' && renderPartyDueReport(bundle.supplierReport)}
    </div>
  );
}
