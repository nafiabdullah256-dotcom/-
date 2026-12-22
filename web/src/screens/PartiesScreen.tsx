import { useMemo, useState } from 'react';
import {
  AlertCircle,
  ChevronRight,
  Phone,
  Plus,
  Users,
} from 'lucide-react';
import {
  formatTaka,
  localizeNumber,
  normalizeDigits,
  normalizeForSearch,
} from '../domain/currency';
import type { DueDashboardSummary } from '../domain/dueManagementCalculator';
import type { PartySummary, PartyViewRecord } from '../domain/partyBalanceCalculator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type { PartyType } from '../types/sync';
import { EmptyState, SearchBar } from '../components/ui/CommonControls';

interface PartiesScreenProps {
  partyViews: readonly PartyViewRecord[];
  partySummary: PartySummary;
  dueSummary: DueDashboardSummary;
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onAddParty: (type: PartyType) => void;
  onSelectParty: (partySyncId: string) => void;
  onOpenDueManagement: () => void;
}

export function PartiesScreen({
  partyViews,
  partySummary,
  dueSummary,
  language,
  bStrings,
  guestWriteLocked,
  onAddParty,
  onSelectParty,
  onOpenDueManagement,
}: PartiesScreenProps) {
  const [selectedType, setSelectedType] = useState<PartyType>('CUSTOMER');
  const [searchQuery, setSearchQuery] = useState('');

  const filteredParties = useMemo(() => {
    const q = normalizeForSearch(searchQuery);
    return partyViews.filter((p) => {
      if (p.type !== selectedType) return false;
      if (!q) return true;
      return (
        normalizeForSearch(p.name).includes(q) || normalizeDigits(p.phone).includes(q)
      );
    });
  }, [partyViews, selectedType, searchQuery]);

  return (
    <div className="screen-stack">
      <div className="screen-title-row">
        <h1 className="screen-title">{bStrings.partiesTitle}</h1>
        <button
          type="button"
          className="btn-primary btn-sm"
          disabled={guestWriteLocked}
          onClick={() => onAddParty(selectedType)}
          data-testid="parties_add_btn"
        >
          <Plus size={16} aria-hidden="true" />
          {selectedType === 'CUSTOMER' ? bStrings.addCustomer : bStrings.addSupplier}
        </button>
      </div>

      <div className="metric-pair-grid">
        <div className="metric-card accent-emerald">
          <span className="metric-card-label">{bStrings.receivables}</span>
          <strong className="metric-card-value">
            {formatTaka(partySummary.totalReceivablesPaisa, language)}
          </strong>
          <span className="metric-card-sub">
            {localizeNumber(partySummary.customerCount, language)} {bStrings.customersTab}
          </span>
        </div>
        <div className="metric-card accent-rose">
          <span className="metric-card-label">{bStrings.payables}</span>
          <strong className="metric-card-value">
            {formatTaka(partySummary.totalPayablesPaisa, language)}
          </strong>
          <span className="metric-card-sub">
            {localizeNumber(partySummary.supplierCount, language)} {bStrings.suppliersTab}
          </span>
        </div>
      </div>

      <button
        type="button"
        className="feature-link-card"
        onClick={onOpenDueManagement}
        data-testid="parties_open_due_manager_btn"
      >
        <div className={`feature-link-icon ${dueSummary.overdueCount > 0 ? 'rose' : 'amber'}`}>
          <AlertCircle size={20} aria-hidden="true" />
        </div>
        <div className="feature-link-body">
          <p className="feature-link-title">{bStrings.dueManagerTitle}</p>
          <p className="feature-link-sub">
            {dueSummary.overdueCount > 0
              ? `${localizeNumber(dueSummary.overdueCount, language)} ${bStrings.overdueLabel} · ${formatTaka(dueSummary.totalOverduePaisa, language)}`
              : bStrings.dueManagerSubtitle}
          </p>
        </div>
        <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
      </button>

      <div className="segmented-tabs" role="tablist">
        <button
          type="button"
          role="tab"
          aria-selected={selectedType === 'CUSTOMER'}
          className={`segmented-tab ${selectedType === 'CUSTOMER' ? 'active' : ''}`}
          onClick={() => setSelectedType('CUSTOMER')}
          data-testid="parties_tab_customers"
        >
          {bStrings.customersTab} ({localizeNumber(partySummary.customerCount, language)})
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={selectedType === 'SUPPLIER'}
          className={`segmented-tab ${selectedType === 'SUPPLIER' ? 'active' : ''}`}
          onClick={() => setSelectedType('SUPPLIER')}
          data-testid="parties_tab_suppliers"
        >
          {bStrings.suppliersTab} ({localizeNumber(partySummary.supplierCount, language)})
        </button>
      </div>

      <SearchBar
        value={searchQuery}
        placeholder={bStrings.partySearchPlaceholder}
        clearLabel={bStrings.clearSearch}
        onChange={setSearchQuery}
        testId="parties_search_input"
      />

      {filteredParties.length === 0 ? (
        <div className="card">
          <EmptyState
            icon={<Users size={28} />}
            title={
              searchQuery.trim()
                ? bStrings.noResultsFound
                : selectedType === 'CUSTOMER'
                  ? bStrings.noPartiesCustomer
                  : bStrings.noPartiesSupplier
            }
            action={
              !searchQuery.trim() ? (
                <button
                  type="button"
                  className="btn-primary"
                  disabled={guestWriteLocked}
                  onClick={() => onAddParty(selectedType)}
                >
                  <Plus size={16} aria-hidden="true" />
                  {selectedType === 'CUSTOMER' ? bStrings.addCustomer : bStrings.addSupplier}
                </button>
              ) : undefined
            }
          />
        </div>
      ) : (
        <div className="list-card">
          {filteredParties.map((party) => {
            const hasDue = party.outstandingBalancePaisa > 0;
            const amountTone =
              !hasDue
                ? 'muted'
                : party.type === 'CUSTOMER'
                  ? 'income'
                  : 'expense';
            return (
              <button
                key={party.syncId}
                type="button"
                className="party-row"
                onClick={() => onSelectParty(party.syncId)}
                data-testid={`party_row_${party.syncId}`}
              >
                <div className={`party-avatar ${party.type === 'CUSTOMER' ? 'customer' : 'supplier'}`}>
                  {party.name.trim().charAt(0).toUpperCase() || '?'}
                </div>
                <div className="party-row-main">
                  <p className="party-row-name">{party.name}</p>
                  <p className="party-row-sub">
                    <Phone size={12} aria-hidden="true" />
                    <span>{party.phone}</span>
                  </p>
                </div>
                <div className="party-row-right">
                  {hasDue ? (
                    <>
                      <strong className={`party-row-amount ${amountTone}`}>
                        {formatTaka(party.outstandingBalancePaisa, language)}
                      </strong>
                      <span className="party-row-badge due">
                        {party.type === 'CUSTOMER' ? bStrings.receivables : bStrings.payables}
                      </span>
                    </>
                  ) : (
                    <span className="party-row-badge settled">{bStrings.partySettledBadge}</span>
                  )}
                </div>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
