import { useMemo } from 'react';
import {
  ArrowDownLeft,
  ArrowUpRight,
  Link2,
  Pencil,
  Phone,
  Plus,
  ReceiptText,
  Trash2,
} from 'lucide-react';
import { formatDateLabel, formatTaka } from '../domain/currency';
import type { PartyViewRecord } from '../domain/partyBalanceCalculator';
import { isPartyPaymentEntry } from '../domain/partyValidator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type { LocalPartyTransaction, PartyEntryType } from '../types/sync';
import { EmptyState, SubScreenHeader } from '../components/ui/CommonControls';

interface PartyDetailScreenProps {
  party: PartyViewRecord | null;
  entries: readonly LocalPartyTransaction[];
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onBack: () => void;
  onEditParty: (party: PartyViewRecord) => void;
  onDeleteParty: (party: PartyViewRecord) => void;
  onOpenEntrySheet: (party: PartyViewRecord, entryType: PartyEntryType) => void;
  onDeleteEntry: (entry: LocalPartyTransaction) => void;
}

export function PartyDetailScreen({
  party,
  entries,
  language,
  bStrings,
  guestWriteLocked,
  onBack,
  onEditParty,
  onDeleteParty,
  onOpenEntrySheet,
  onDeleteEntry,
}: PartyDetailScreenProps) {
  const partyEntries = useMemo(
    () =>
      party
        ? entries
            .filter((e) => e.partySyncId === party.syncId)
            .sort((a, b) =>
              a.dateEpochMillis !== b.dateEpochMillis
                ? b.dateEpochMillis - a.dateEpochMillis
                : b.syncId.localeCompare(a.syncId)
            )
        : [],
    [entries, party]
  );

  if (!party) {
    return (
      <div className="screen-stack">
        <SubScreenHeader title={bStrings.partiesTitle} backLabel={bStrings.back} onBack={onBack} />
        <div className="card">
          <EmptyState icon={<ReceiptText size={28} />} title={bStrings.noResultsFound} />
        </div>
      </div>
    );
  }

  const isCustomer = party.type === 'CUSTOMER';
  const paymentType: PartyEntryType = isCustomer ? 'PAYMENT_RECEIVED' : 'PAYMENT_MADE';
  const creditType: PartyEntryType = isCustomer ? 'CREDIT_SALE' : 'CREDIT_PURCHASE';

  return (
    <div className="screen-stack">
      <SubScreenHeader
        title={party.name}
        backLabel={bStrings.back}
        onBack={onBack}
        rightAction={
          <div className="header-icon-actions">
            <button
              type="button"
              className="icon-btn"
              disabled={guestWriteLocked}
              onClick={() => onEditParty(party)}
              aria-label={bStrings.editParty}
              data-testid="party_detail_edit_btn"
            >
              <Pencil size={18} />
            </button>
            <button
              type="button"
              className="icon-btn danger"
              disabled={guestWriteLocked}
              onClick={() => onDeleteParty(party)}
              aria-label={bStrings.delete}
              data-testid="party_detail_delete_btn"
            >
              <Trash2 size={18} />
            </button>
          </div>
        }
      />

      <section className={`balance-hero ${isCustomer ? 'emerald-hero' : 'rose-hero'}`}>
        <div className="balance-hero-top">
          <span className="pill-badge">
            {isCustomer ? bStrings.customersTab : bStrings.suppliersTab}
          </span>
          <a href={`tel:${party.phone}`} className="pill-badge phone-link">
            <Phone size={12} aria-hidden="true" />
            <span>{party.phone}</span>
          </a>
        </div>
        <p className="balance-hero-label">{bStrings.partyOutstandingLabel}</p>
        <p className="balance-hero-amount">
          {formatTaka(party.outstandingBalancePaisa, language)}
        </p>
        <div className="balance-hero-stats">
          <div>
            <span className="hero-stat-label">{bStrings.partyBilledLabel}</span>
            <strong className="hero-stat-value">
              {formatTaka(party.totalBilledPaisa, language)}
            </strong>
          </div>
          <div>
            <span className="hero-stat-label">{bStrings.partyPaidLabel}</span>
            <strong className="hero-stat-value">
              {formatTaka(party.totalPaidPaisa, language)}
            </strong>
          </div>
        </div>
      </section>

      <div className="quick-action-row">
        <button
          type="button"
          className="btn-primary"
          disabled={guestWriteLocked || party.outstandingBalancePaisa <= 0}
          onClick={() => onOpenEntrySheet(party, paymentType)}
          data-testid="party_record_payment_btn"
        >
          <ArrowDownLeft size={16} aria-hidden="true" />
          {bStrings.partyRecordPayment}
        </button>
        <button
          type="button"
          className="btn-secondary"
          disabled={guestWriteLocked}
          onClick={() => onOpenEntrySheet(party, creditType)}
          data-testid="party_add_credit_btn"
        >
          <Plus size={16} aria-hidden="true" />
          {bStrings.partyAddCredit}
        </button>
      </div>

      <section className="screen-section">
        <h2 className="section-heading">{bStrings.partyLedgerTitle}</h2>

        {partyEntries.length === 0 ? (
          <div className="card">
            <EmptyState icon={<ReceiptText size={26} />} title={bStrings.partyNoEntries} />
          </div>
        ) : (
          <div className="list-card">
            {partyEntries.map((entry) => {
              const isPayment = isPartyPaymentEntry(entry.entryType);
              return (
                <div
                  key={entry.syncId}
                  className="ledger-entry-row"
                  data-testid={`party_entry_row_${entry.syncId}`}
                >
                  <div className={`tx-row-icon ${isPayment ? 'income' : 'expense'}`}>
                    {isPayment ? <ArrowDownLeft size={18} /> : <ArrowUpRight size={18} />}
                  </div>
                  <div className="tx-row-main">
                    <div className="tx-row-title-line">
                      <span className="tx-row-title">
                        {bStrings.partyEntryLabels[entry.entryType] ?? entry.entryType}
                      </span>
                      {entry.cashTransactionSyncId && (
                        <span className="link-chip" title={bStrings.partyEntryCashLinkedBadge}>
                          <Link2 size={11} aria-hidden="true" />
                          {bStrings.partyEntryCashLinkedBadge}
                        </span>
                      )}
                    </div>
                    <div className="tx-row-meta">
                      <span>{formatDateLabel(entry.dateEpochMillis, language)}</span>
                      {entry.dueDateEpochMillis !== undefined && (
                        <span>
                          · {bStrings.dueDateFieldLabel}:{' '}
                          {formatDateLabel(entry.dueDateEpochMillis, language)}
                        </span>
                      )}
                    </div>
                    {entry.note && <p className="ledger-entry-note">{entry.note}</p>}
                  </div>
                  <div className="ledger-entry-right">
                    <strong className={`tx-row-amount ${isPayment ? 'income' : 'expense'}`}>
                      {formatTaka(entry.amountPaisa, language)}
                    </strong>
                    <button
                      type="button"
                      className="icon-btn icon-btn-subtle danger"
                      disabled={guestWriteLocked}
                      onClick={() => onDeleteEntry(entry)}
                      aria-label={bStrings.delete}
                      data-testid={`party_entry_delete_${entry.syncId}`}
                    >
                      <Trash2 size={16} />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
