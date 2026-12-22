import { useMemo, useState } from 'react';
import {
  CheckCircle2,
  Database,
  Plus,
  Trash2,
  TriangleAlert,
} from 'lucide-react';
import {
  AssetsAndDepreciationTool,
  FinancialStatementsTool,
  InventoryValuationTool,
  LoansAndCapitalTool,
} from '../../components/student/StudentWorkshopTools';
import { ConfirmDialog } from '../../components/ui/CommonControls';
import {
  STUDENT_ACCOUNTS_BY_CODE,
  STUDENT_WORKSHOP_ACCOUNTS,
} from '../../data/student/studentAccountsCatalog';
import {
  formatTaka,
  parseNonNegativeAmountToPaisa,
} from '../../domain/currency';
import {
  buildLedgers,
  buildTrialBalance,
  validateJournalEntry,
} from '../../domain/studentAccountingEngine';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  WORKSHOP_TABS,
  getLocalizedText,
  type PracticeJournalEntry,
  type PracticeJournalLine,
  type WorkshopTab,
} from '../../types/student';

interface StudentWorkshopScreenProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  activeTab: WorkshopTab;
  entries: PracticeJournalEntry[];
  guestWriteLocked: boolean;
  onSelectTab: (tab: WorkshopTab) => void;
  onSaveEntry: (entry: PracticeJournalEntry) => Promise<void>;
  onLoadSampleCycle: () => Promise<void>;
  onDeleteEntry: (id: number) => Promise<void>;
  onClearEntries: () => Promise<void>;
}

interface DraftLine {
  id: number;
  accountCode: string;
  debitInput: string;
  creditInput: string;
}

export function StudentWorkshopScreen({
  language,
  sStrings,
  activeTab,
  entries,
  guestWriteLocked,
  onSelectTab,
  onSaveEntry,
  onLoadSampleCycle,
  onDeleteEntry,
  onClearEntries,
}: StudentWorkshopScreenProps) {
  const [dateLabel, setDateLabel] = useState('01 Feb');
  const [narration, setNarration] = useState('');
  const [draftLines, setDraftLines] = useState<DraftLine[]>([
    { id: 1, accountCode: '1010', debitInput: '', creditInput: '' },
    { id: 2, accountCode: '3010', debitInput: '', creditInput: '' },
  ]);
  const [nextLineId, setNextLineId] = useState(3);
  const [selectedLedgerCode, setSelectedLedgerCode] = useState<string>('');
  const [confirmClearOpen, setConfirmClearOpen] = useState(false);

  const ledgers = useMemo(
    () => buildLedgers(entries, STUDENT_ACCOUNTS_BY_CODE),
    [entries]
  );
  const trialBalance = useMemo(() => buildTrialBalance(ledgers), [ledgers]);

  const parsedLines: PracticeJournalLine[] = useMemo(
    () =>
      draftLines.map((row) => ({
        accountCode: row.accountCode,
        debitPaisa: parseNonNegativeAmountToPaisa(row.debitInput, true) ?? 0,
        creditPaisa: parseNonNegativeAmountToPaisa(row.creditInput, true) ?? 0,
      })),
    [draftLines]
  );

  const validation = useMemo(
    () => validateJournalEntry(parsedLines, STUDENT_ACCOUNTS_BY_CODE),
    [parsedLines]
  );

  const totalDraftDr = parsedLines.reduce((acc, l) => acc + l.debitPaisa, 0);
  const totalDraftCr = parsedLines.reduce((acc, l) => acc + l.creditPaisa, 0);

  const effectiveLedger =
    ledgers.find((l) => l.account.code === selectedLedgerCode) ?? ledgers[0] ?? null;

  const handleSave = async () => {
    if (!validation.valid || guestWriteLocked) return;
    await onSaveEntry({
      dateLabel: dateLabel.trim() || '01 Feb',
      narration: narration.trim() || 'Practice voucher',
      entryTag: 'JOURNAL',
      lines: parsedLines.filter((l) => l.debitPaisa > 0 || l.creditPaisa > 0),
      createdAtMillis: Date.now(),
    });
    setNarration('');
    setDraftLines([
      { id: nextLineId, accountCode: '1010', debitInput: '', creditInput: '' },
      { id: nextLineId + 1, accountCode: '3010', debitInput: '', creditInput: '' },
    ]);
    setNextLineId((n) => n + 2);
  };

  return (
    <div className="screen-stack">
      <div>
        <h1 className="screen-title" style={{ marginBottom: 4 }}>
          {sStrings.workshopTitle}
        </h1>
        <span className="status-pill paid">{sStrings.workshopIsolatedBadge}</span>
      </div>

      {/* 7-Tab Switcher */}
      <div className="filter-chip-row" role="tablist" aria-label={sStrings.workshopTitle}>
        {WORKSHOP_TABS.map((tab) => (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={activeTab === tab.id}
            className={`chip-btn ${activeTab === tab.id ? 'active' : ''}`}
            onClick={() => onSelectTab(tab.id)}
            data-testid={`workshop_tab_${tab.id.toLowerCase()}`}
          >
            {getLocalizedText(tab.label, language)}
          </button>
        ))}
      </div>

      {/* Tab 1: Journal Voucher Builder */}
      {activeTab === 'JOURNAL' && (
        <div className="student-stack">
          <section className="card compact-card">
            <div className="student-action-row" style={{ marginBottom: 12 }}>
              <button
                type="button"
                className="btn-secondary btn-sm"
                disabled={guestWriteLocked}
                onClick={() => void onLoadSampleCycle()}
                data-testid="workshop_load_sample_btn"
              >
                <Database size={15} aria-hidden="true" />
                {sStrings.loadSampleCycleLabel}
              </button>
              {entries.length > 0 && (
                <button
                  type="button"
                  className="btn-secondary btn-sm danger-text"
                  disabled={guestWriteLocked}
                  onClick={() => setConfirmClearOpen(true)}
                  data-testid="workshop_clear_btn"
                >
                  <Trash2 size={15} aria-hidden="true" />
                  {sStrings.clearVouchersLabel}
                </button>
              )}
            </div>

            <div className="student-field-grid">
              <label className="form-field">
                <span className="form-label">{sStrings.dateLabel}</span>
                <input
                  className="text-input"
                  value={dateLabel}
                  onChange={(e) => setDateLabel(e.target.value)}
                />
              </label>
              <label className="form-field">
                <span className="form-label">{sStrings.narrationLabel}</span>
                <input
                  className="text-input"
                  value={narration}
                  onChange={(e) => setNarration(e.target.value)}
                  placeholder={sStrings.narrationPlaceholder}
                />
              </label>
            </div>

            <div className="student-stack" style={{ marginTop: 10 }}>
              {draftLines.map((row, idx) => (
                <div key={row.id} className="student-journal-line-row">
                  <select
                    className="text-input"
                    aria-label={`${sStrings.selectAccountLabel} ${idx + 1}`}
                    value={row.accountCode}
                    onChange={(e) =>
                      setDraftLines((prev) =>
                        prev.map((l) =>
                          l.id === row.id ? { ...l, accountCode: e.target.value } : l
                        )
                      )
                    }
                  >
                    {STUDENT_WORKSHOP_ACCOUNTS.map((acct) => (
                      <option key={acct.code} value={acct.code}>
                        {acct.code} — {getLocalizedText(acct.name, language)}
                      </option>
                    ))}
                  </select>
                  <div className="student-dr-cr-pair">
                    <input
                      className="text-input"
                      placeholder={sStrings.debitLabel}
                      value={row.debitInput}
                      inputMode="decimal"
                      onChange={(e) =>
                        setDraftLines((prev) =>
                          prev.map((l) =>
                            l.id === row.id
                              ? {
                                  ...l,
                                  debitInput: e.target.value,
                                  creditInput: e.target.value ? '' : l.creditInput,
                                }
                              : l
                          )
                        )
                      }
                    />
                    <input
                      className="text-input"
                      placeholder={sStrings.creditLabel}
                      value={row.creditInput}
                      inputMode="decimal"
                      onChange={(e) =>
                        setDraftLines((prev) =>
                          prev.map((l) =>
                            l.id === row.id
                              ? {
                                  ...l,
                                  creditInput: e.target.value,
                                  debitInput: e.target.value ? '' : l.debitInput,
                                }
                              : l
                          )
                        )
                      }
                    />
                    {draftLines.length > 2 && (
                      <button
                        type="button"
                        className="icon-btn"
                        aria-label={sStrings.removeLineLabel}
                        onClick={() =>
                          setDraftLines((prev) => prev.filter((l) => l.id !== row.id))
                        }
                      >
                        <Trash2 size={16} aria-hidden="true" />
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>

            <div className="student-action-row" style={{ marginTop: 10 }}>
              <button
                type="button"
                className="btn-secondary btn-sm"
                onClick={() => {
                  setDraftLines((prev) => [
                    ...prev,
                    { id: nextLineId, accountCode: '5110', debitInput: '', creditInput: '' },
                  ]);
                  setNextLineId((n) => n + 1);
                }}
              >
                <Plus size={15} aria-hidden="true" />
                {sStrings.addLineLabel}
              </button>
            </div>

            <div className="student-kv-list" style={{ marginTop: 12 }}>
              <div className="student-kv-row">
                <span>{sStrings.debitLabel}</span>
                <strong>{formatTaka(totalDraftDr, language)}</strong>
              </div>
              <div className="student-kv-row">
                <span>{sStrings.creditLabel}</span>
                <strong>{formatTaka(totalDraftCr, language)}</strong>
              </div>
            </div>

            <div
              className={`student-banner ${validation.valid ? 'ok' : 'warn'}`}
              style={{ marginTop: 10 }}
              data-testid="workshop_validation_banner"
            >
              {validation.valid ? (
                <>
                  <CheckCircle2 size={16} aria-hidden="true" />
                  <span>{sStrings.balancedLabel}</span>
                </>
              ) : (
                <>
                  <TriangleAlert size={16} aria-hidden="true" />
                  <span>{getLocalizedText(validation.reasons[0], language)}</span>
                </>
              )}
            </div>

            <button
              type="button"
              className="btn-primary"
              style={{ width: '100%', marginTop: 10 }}
              disabled={!validation.valid || guestWriteLocked}
              onClick={() => void handleSave()}
              data-testid="workshop_save_voucher_btn"
            >
              {sStrings.saveVoucherLabel}
            </button>
          </section>

          <section className="card compact-card">
            <h3 className="card-heading">{sStrings.savedVouchersHeading}</h3>
            {entries.length === 0 ? (
              <p className="muted-meta">{sStrings.noVouchersYet}</p>
            ) : (
              <div className="student-stack">
                {entries.map((entry) => (
                  <article key={entry.id ?? entry.createdAtMillis} className="student-voucher-card">
                    <div className="card-header-row">
                      <div>
                        <span className="chip-tag">{entry.dateLabel}</span>
                        <span className="muted-meta" style={{ marginLeft: 8 }}>
                          {entry.entryTag}
                        </span>
                      </div>
                      {entry.id !== undefined && (
                        <button
                          type="button"
                          className="icon-btn"
                          disabled={guestWriteLocked}
                          aria-label={sStrings.deleteVoucherLabel}
                          onClick={() => void onDeleteEntry(entry.id!)}
                        >
                          <Trash2 size={16} aria-hidden="true" />
                        </button>
                      )}
                    </div>
                    <p className="student-voucher-narration">{entry.narration}</p>
                    <div className="student-kv-list">
                      {entry.lines.map((line, i) => {
                        const acct = STUDENT_ACCOUNTS_BY_CODE[line.accountCode];
                        const isDr = line.debitPaisa > 0;
                        return (
                          <div key={`${line.accountCode}-${i}`} className="student-kv-row">
                            <span style={{ paddingLeft: isDr ? 0 : 14 }}>
                              {acct ? getLocalizedText(acct.name, language) : line.accountCode} (
                              {isDr
                                ? language === 'bn'
                                  ? 'ডে.'
                                  : 'Dr.'
                                : language === 'bn'
                                ? 'ক্রে.'
                                : 'Cr.'}
                              )
                            </span>
                            <strong>
                              {formatTaka(isDr ? line.debitPaisa : line.creditPaisa, language)}
                            </strong>
                          </div>
                        );
                      })}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        </div>
      )}

      {/* Tab 2: Ledger T-Account */}
      {activeTab === 'LEDGER' && (
        <section className="card compact-card">
          {ledgers.length === 0 ? (
            <p className="muted-meta">{sStrings.noLedgerDataYet}</p>
          ) : (
            <div className="student-stack">
              <label className="form-field">
                <span className="form-label">{sStrings.ledgerSelectAccount}</span>
                <select
                  className="text-input"
                  value={effectiveLedger?.account.code ?? ''}
                  onChange={(e) => setSelectedLedgerCode(e.target.value)}
                  data-testid="ledger_account_select"
                >
                  {ledgers.map((l) => (
                    <option key={l.account.code} value={l.account.code}>
                      {l.account.code} — {getLocalizedText(l.account.name, language)}
                    </option>
                  ))}
                </select>
              </label>

              {effectiveLedger && (
                <div className="student-t-account">
                  <div className="student-t-col">
                    <h4 className="student-t-head">{sStrings.debitLabel}</h4>
                    {effectiveLedger.debitPostings.map((p, i) => (
                      <div key={i} className="student-t-row">
                        <span>
                          {p.dateLabel} • {p.counterParticular}
                        </span>
                        <strong>{formatTaka(p.amountPaisa, language)}</strong>
                      </div>
                    ))}
                    <div className="student-t-total">
                      <span>Total</span>
                      <strong>{formatTaka(effectiveLedger.totalDebitPaisa, language)}</strong>
                    </div>
                  </div>
                  <div className="student-t-col">
                    <h4 className="student-t-head">{sStrings.creditLabel}</h4>
                    {effectiveLedger.creditPostings.map((p, i) => (
                      <div key={i} className="student-t-row">
                        <span>
                          {p.dateLabel} • {p.counterParticular}
                        </span>
                        <strong>{formatTaka(p.amountPaisa, language)}</strong>
                      </div>
                    ))}
                    <div className="student-t-total">
                      <span>Total</span>
                      <strong>{formatTaka(effectiveLedger.totalCreditPaisa, language)}</strong>
                    </div>
                  </div>
                </div>
              )}

              {effectiveLedger && (
                <div className="student-summary-line">
                  <span>{sStrings.balanceCdLabel}</span>
                  <strong>
                    {formatTaka(effectiveLedger.closingBalancePaisa, language)}{' '}
                    {effectiveLedger.closingSide
                      ? effectiveLedger.closingSide === 'DEBIT'
                        ? language === 'bn'
                          ? '(ডেবিট)'
                          : '(Dr.)'
                        : language === 'bn'
                        ? '(ক্রেডিট)'
                        : '(Cr.)'
                      : ''}
                  </strong>
                </div>
              )}
            </div>
          )}
        </section>
      )}

      {/* Tab 3: Trial Balance */}
      {activeTab === 'TRIAL_BALANCE' && (
        <section className="card compact-card">
          {trialBalance.rows.length === 0 ? (
            <p className="muted-meta">{sStrings.noLedgerDataYet}</p>
          ) : (
            <div className="student-stack">
              <div
                className={`student-banner ${trialBalance.isBalanced ? 'ok' : 'warn'}`}
                data-testid="trial_balance_status"
              >
                <span>
                  {trialBalance.isBalanced
                    ? sStrings.trialBalanceBalanced
                    : `${sStrings.trialBalanceUnbalanced} (${sStrings.trialBalanceDifferenceLabel}: ${formatTaka(trialBalance.differencePaisa, language)})`}
                </span>
              </div>
              <div className="student-table-wrap">
                <table className="student-table">
                  <thead>
                    <tr>
                      <th>{language === 'bn' ? 'হিসাব' : 'Account'}</th>
                      <th>{sStrings.debitLabel}</th>
                      <th>{sStrings.creditLabel}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {trialBalance.rows.map((row) => (
                      <tr key={row.account.code}>
                        <td>
                          {row.account.code} — {getLocalizedText(row.account.name, language)}
                        </td>
                        <td>
                          {row.debitBalancePaisa > 0
                            ? formatTaka(row.debitBalancePaisa, language)
                            : '—'}
                        </td>
                        <td>
                          {row.creditBalancePaisa > 0
                            ? formatTaka(row.creditBalancePaisa, language)
                            : '—'}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                  <tfoot>
                    <tr>
                      <th>{language === 'bn' ? 'মোট' : 'Total'}</th>
                      <th>{formatTaka(trialBalance.totalDebitPaisa, language)}</th>
                      <th>{formatTaka(trialBalance.totalCreditPaisa, language)}</th>
                    </tr>
                  </tfoot>
                </table>
              </div>
            </div>
          )}
        </section>
      )}

      {/* Tabs 4–7: Interactive Accounting Tools */}
      {activeTab === 'ASSETS_DEP' && (
        <AssetsAndDepreciationTool language={language} sStrings={sStrings} />
      )}
      {activeTab === 'LOANS_CAPITAL' && (
        <LoansAndCapitalTool language={language} sStrings={sStrings} />
      )}
      {activeTab === 'STATEMENTS' && (
        <FinancialStatementsTool language={language} sStrings={sStrings} />
      )}
      {activeTab === 'INVENTORY' && (
        <InventoryValuationTool language={language} sStrings={sStrings} />
      )}

      <ConfirmDialog
        open={confirmClearOpen}
        title={sStrings.clearVouchersConfirmTitle}
        body={sStrings.clearVouchersConfirmBody}
        confirmLabel={sStrings.clearVouchersLabel}
        cancelLabel={sStrings.backLabel}
        destructive
        onCancel={() => setConfirmClearOpen(false)}
        onConfirm={() => {
          setConfirmClearOpen(false);
          void onClearEntries();
        }}
        testId="student_clear_vouchers_dialog"
      />
    </div>
  );
}
