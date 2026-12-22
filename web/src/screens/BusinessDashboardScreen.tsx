import {
  ArrowDownLeft,
  ArrowRight,
  ArrowUpRight,
  BarChart3,
  CalendarClock,
  Minus,
  Package,
  Plus,
  ReceiptText,
  TrendingDown,
  TrendingUp,
} from 'lucide-react';
import { TransactionRow } from '../components/business/TransactionRow';
import { EmptyState, ProfileAvatar } from '../components/ui/CommonControls';
import type { CashTransactionLinkInfo } from '../data/businessRepository';
import { formatTaka, localizeNumber } from '../domain/currency';
import type { InventorySummary } from '../domain/inventoryCalculator';
import type { PartySummary } from '../domain/partyBalanceCalculator';
import type { FinancialSummary } from '../domain/transactionValidator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type { LocalTransaction, LocalUserProfile, PartyType } from '../types/sync';

interface BusinessDashboardScreenProps {
  profile: LocalUserProfile;
  records: LocalTransaction[];
  summary: FinancialSummary;
  partySummary: PartySummary;
  overduePaisa: number;
  overdueCount: number;
  netProfitLossPaisa: number;
  inventorySummary: InventorySummary;
  cashLinks: Map<string, CashTransactionLinkInfo>;
  guestWriteLocked: boolean;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onAddIncome: () => void;
  onAddExpense: () => void;
  onRecordClick: (record: LocalTransaction) => void;
  onSeeAllTransactions: () => void;
  onOpenParties: (tab: PartyType) => void;
  onOpenDueManager: () => void;
  onOpenReports: () => void;
  onOpenInventory: () => void;
  onOpenProfile: () => void;
}

export function BusinessDashboardScreen({
  profile,
  records,
  summary,
  partySummary,
  overduePaisa,
  overdueCount,
  netProfitLossPaisa,
  inventorySummary,
  cashLinks,
  guestWriteLocked,
  language,
  bStrings,
  onAddIncome,
  onAddExpense,
  onRecordClick,
  onSeeAllTransactions,
  onOpenParties,
  onOpenDueManager,
  onOpenReports,
  onOpenInventory,
  onOpenProfile,
}: BusinessDashboardScreenProps) {
  const headerTitle =
    profile.businessName.trim() ||
    profile.personalName.trim() ||
    bStrings.businessModeFallback;
  const recent = records.slice(0, 5);
  const isNeg = summary.balancePaisa < 0;

  return (
    <div className="screen-stack" data-testid="business_dashboard">
      <section className="dash-greeting">
        <button type="button" className="dash-profile-btn" onClick={onOpenProfile}>
          <ProfileAvatar
            localAvatarDataUrl={profile.localAvatarDataUrl}
            defaultAvatar={profile.defaultAvatar}
            displayName={headerTitle}
            size={46}
          />
          <div className="dash-greeting-text">
            <p className="dash-greeting-sub">{bStrings.greetingLabel}</p>
            <h1 className="dash-greeting-title">{headerTitle}</h1>
          </div>
        </button>
      </section>

      <section className={`balance-hero ${isNeg ? 'negative' : ''}`}>
        <div className="balance-hero-top">
          <span className="balance-label">{bStrings.cashBalanceLabel}</span>
          <span className="live-pill">{bStrings.liveBadge}</span>
        </div>
        <p className="balance-value" data-testid="dashboard_balance_value">
          {formatTaka(summary.balancePaisa, language)}
        </p>
        <p className="balance-formula">{bStrings.cashBalanceFormula}</p>
      </section>

      <div className="quick-actions-row">
        <button
          type="button"
          className="quick-action-btn income"
          disabled={guestWriteLocked}
          onClick={onAddIncome}
          data-testid="quick_add_income_btn"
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
          data-testid="quick_add_expense_btn"
        >
          <span className="qa-icon">
            <Minus size={18} />
          </span>
          <span>{bStrings.addExpense}</span>
        </button>
      </div>

      <div className="metric-grid-2">
        <button
          type="button"
          className="metric-card income"
          onClick={onSeeAllTransactions}
        >
          <div className="metric-card-top">
            <TrendingUp size={18} aria-hidden="true" />
            <span>{bStrings.totalIncome}</span>
          </div>
          <p className="metric-card-val">{formatTaka(summary.totalIncomePaisa, language)}</p>
        </button>

        <button
          type="button"
          className="metric-card expense"
          onClick={onSeeAllTransactions}
        >
          <div className="metric-card-top">
            <TrendingDown size={18} aria-hidden="true" />
            <span>{bStrings.totalExpense}</span>
          </div>
          <p className="metric-card-val">{formatTaka(summary.totalExpensePaisa, language)}</p>
        </button>
      </div>

      <div className="metric-grid-2">
        <button
          type="button"
          className="metric-card neutral"
          onClick={() => onOpenParties('CUSTOMER')}
          data-testid="dash_receivables_card"
        >
          <div className="metric-card-top teal">
            <ArrowDownLeft size={18} aria-hidden="true" />
            <span>{bStrings.receivables}</span>
          </div>
          <p className="metric-card-val">
            {formatTaka(partySummary.totalReceivablesPaisa, language)}
          </p>
          <p className="metric-card-sub">
            {localizeNumber(partySummary.activeReceivableCount, language)} {bStrings.customersTab}
          </p>
        </button>

        <button
          type="button"
          className="metric-card neutral"
          onClick={() => onOpenParties('SUPPLIER')}
          data-testid="dash_payables_card"
        >
          <div className="metric-card-top amber">
            <ArrowUpRight size={18} aria-hidden="true" />
            <span>{bStrings.payables}</span>
          </div>
          <p className="metric-card-val">
            {formatTaka(partySummary.totalPayablesPaisa, language)}
          </p>
          <p className="metric-card-sub">
            {localizeNumber(partySummary.activePayableCount, language)} {bStrings.suppliersTab}
          </p>
        </button>
      </div>

      <div className="feature-link-grid">
        <button
          type="button"
          className="feature-link-card"
          onClick={onOpenDueManager}
          data-testid="dash_open_due_btn"
        >
          <div className="feature-link-icon amber">
            <CalendarClock size={20} aria-hidden="true" />
          </div>
          <div className="feature-link-body">
            <h3>{bStrings.dueManagerTitle}</h3>
            <p>
              {overdueCount > 0
                ? `${bStrings.overdueLabel}: ${formatTaka(overduePaisa, language)} (${localizeNumber(overdueCount, language)})`
                : bStrings.dueManagerSubtitle}
            </p>
          </div>
          <ArrowRight size={18} className="muted-arrow" aria-hidden="true" />
        </button>

        <button
          type="button"
          className="feature-link-card"
          onClick={onOpenInventory}
          data-testid="dash_open_inventory_btn"
        >
          <div className="feature-link-icon teal">
            <Package size={20} aria-hidden="true" />
          </div>
          <div className="feature-link-body">
            <h3>{bStrings.inventoryTitle}</h3>
            <p>
              {bStrings.stockValueLabel}: {formatTaka(inventorySummary.totalStockValuePaisa, language)}
              {(inventorySummary.lowStockCount > 0 || inventorySummary.outOfStockCount > 0) &&
                ` • ${bStrings.lowStockShort}: ${localizeNumber(inventorySummary.lowStockCount, language)} / ${bStrings.outOfStockShort}: ${localizeNumber(inventorySummary.outOfStockCount, language)}`}
            </p>
          </div>
          <ArrowRight size={18} className="muted-arrow" aria-hidden="true" />
        </button>

        <button
          type="button"
          className="feature-link-card"
          onClick={onOpenReports}
          data-testid="dash_open_reports_btn"
        >
          <div className="feature-link-icon emerald">
            <BarChart3 size={20} aria-hidden="true" />
          </div>
          <div className="feature-link-body">
            <h3>{bStrings.reportsTitle}</h3>
            <p>
              {netProfitLossPaisa >= 0 ? bStrings.netProfitLabel : bStrings.netLossLabel}:{' '}
              {formatTaka(Math.abs(netProfitLossPaisa), language)}
            </p>
          </div>
          <ArrowRight size={18} className="muted-arrow" aria-hidden="true" />
        </button>
      </div>

      <section className="card">
        <div className="card-header-row">
          <h2 className="section-title">{bStrings.recentTransactions}</h2>
          {records.length > 0 && (
            <button
              type="button"
              className="btn-ghost btn-sm"
              onClick={onSeeAllTransactions}
            >
              {bStrings.viewAll}
            </button>
          )}
        </div>

        {recent.length === 0 ? (
          <EmptyState
            icon={<ReceiptText size={26} />}
            title={bStrings.noTransactionsYet}
            subtitle={bStrings.noTransactionsSubtitle}
          />
        ) : (
          <div className="tx-list">
            {recent.map((record) => (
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
