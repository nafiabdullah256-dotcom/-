import { useEffect, useState } from 'react';
import { paymentMethodLabel } from '../../domain/categories';
import { formatPaisaForInput, formatTaka } from '../../domain/currency';
import type { PartyViewRecord } from '../../domain/partyBalanceCalculator';
import {
  isPartyPaymentEntry,
  validatePartyPaymentForm,
  type PartyFormError,
} from '../../domain/partyValidator';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { PartyEntryType, PaymentMethod } from '../../types/sync';
import { DateField } from '../ui/CommonControls';
import { ModalSheet } from '../ui/ModalSheet';

interface PartyPaymentSheetProps {
  open: boolean;
  party: PartyViewRecord | null;
  entryType: PartyEntryType;
  prefillAmountPaisa?: number;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onClose: () => void;
  onSubmit: (data: {
    partySyncId: string;
    partyName: string;
    entryType: PartyEntryType;
    amountPaisa: number;
    dateEpochMillis: number;
    note: string;
    dueDateEpochMillis?: number;
    alsoRecordInCashLedger: boolean;
    cashPaymentMethod: PaymentMethod;
  }) => Promise<void>;
}

const CASH_METHODS: readonly PaymentMethod[] = ['CASH', 'BKASH', 'NAGAD', 'BANK'];

function errorText(err: PartyFormError | undefined, bStrings: BusinessStrings): string | undefined {
  switch (err) {
    case 'AMOUNT_REQUIRED':
      return bStrings.errAmountRequired;
    case 'AMOUNT_INVALID':
      return bStrings.errAmountInvalid;
    case 'AMOUNT_EXCEEDS_DUE':
      return bStrings.errAmountExceedsDue;
    case 'DATE_INVALID':
      return bStrings.errDateInvalid;
    default:
      return undefined;
  }
}

export function PartyPaymentSheet({
  open,
  party,
  entryType,
  prefillAmountPaisa,
  language,
  bStrings,
  onClose,
  onSubmit,
}: PartyPaymentSheetProps) {
  const isPayment = isPartyPaymentEntry(entryType);
  const [amountInput, setAmountInput] = useState('');
  const [dateMillis, setDateMillis] = useState<number>(() => Date.now());
  const [dueDateMillis, setDueDateMillis] = useState<number | null>(null);
  const [note, setNote] = useState('');
  const [alsoRecordCash, setAlsoRecordCash] = useState(true);
  const [cashMethod, setCashMethod] = useState<PaymentMethod>('CASH');
  const [errors, setErrors] = useState<{ amount?: PartyFormError; date?: PartyFormError }>({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !party) return;
    setAmountInput(
      prefillAmountPaisa && prefillAmountPaisa > 0 ? formatPaisaForInput(prefillAmountPaisa) : ''
    );
    setDateMillis(Date.now());
    setDueDateMillis(null);
    setNote('');
    setAlsoRecordCash(true);
    setCashMethod('CASH');
    setErrors({});
    setSubmitting(false);
  }, [open, party, entryType, prefillAmountPaisa]);

  if (!party) return null;

  const title = isPayment ? bStrings.partyRecordPayment : bStrings.partyAddCredit;
  const entryLabel = bStrings.partyEntryLabels[entryType] ?? entryType;

  const handleSave = async () => {
    const res = validatePartyPaymentForm({
      entryType,
      currentOutstandingPaisa: party.outstandingBalancePaisa,
      amountInput,
      dateEpochMillis: dateMillis,
      note,
    });
    if (!res.valid) {
      setErrors(res.errors);
      return;
    }

    setErrors({});
    setSubmitting(true);
    try {
      await onSubmit({
        partySyncId: party.syncId,
        partyName: party.name,
        entryType,
        amountPaisa: res.data.amountPaisa,
        dateEpochMillis: res.data.dateEpochMillis,
        note: res.data.note,
        ...(!isPayment && dueDateMillis !== null ? { dueDateEpochMillis: dueDateMillis } : {}),
        alsoRecordInCashLedger: isPayment && alsoRecordCash,
        cashPaymentMethod: cashMethod,
      });
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <ModalSheet
      open={open}
      title={title}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="party_payment_sheet"
      footer={
        <div className="sheet-footer-actions">
          <button type="button" className="btn-secondary" onClick={onClose} disabled={submitting}>
            {bStrings.cancel}
          </button>
          <button
            type="button"
            className="btn-primary"
            onClick={() => void handleSave()}
            disabled={submitting}
            data-testid="party_payment_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <div className="mini-summary-banner">
          <div>
            <p className="mini-banner-title">{party.name}</p>
            <p className="mini-banner-sub">{entryLabel}</p>
          </div>
          <div style={{ textAlign: 'right' }}>
            <p className="mini-banner-sub">{bStrings.partyOutstandingLabel}</p>
            <p className="mini-banner-amount">
              {formatTaka(party.outstandingBalancePaisa, language)}
            </p>
          </div>
        </div>

        <label className="form-field">
          <span className="form-label">{bStrings.txAmountLabel}</span>
          <input
            type="text"
            inputMode="decimal"
            className={`form-input ${errors.amount ? 'has-error' : ''}`}
            value={amountInput}
            onChange={(e) => setAmountInput(e.target.value)}
            placeholder="0"
            autoFocus
            data-testid="party_entry_amount_input"
          />
          {errors.amount && (
            <span className="form-error">{errorText(errors.amount, bStrings)}</span>
          )}
        </label>

        {isPayment && party.outstandingBalancePaisa > 0 && (
          <div className="inline-helper-row">
            <button
              type="button"
              className="chip-btn"
              onClick={() => setAmountInput(formatPaisaForInput(party.outstandingBalancePaisa))}
            >
              {bStrings.partyOutstandingLabel}: {formatTaka(party.outstandingBalancePaisa, language)}
            </button>
          </div>
        )}

        <DateField
          label={bStrings.dateLabel}
          valueMillis={dateMillis}
          onChangeMillis={(v) => {
            if (v !== null) setDateMillis(v);
          }}
          error={errorText(errors.date, bStrings)}
          testId="party_entry_date_input"
        />

        {!isPayment && (
          <DateField
            label={`${bStrings.dueDateFieldLabel} (${bStrings.optionalLabel})`}
            valueMillis={dueDateMillis}
            onChangeMillis={setDueDateMillis}
            allowEmpty
            testId="party_entry_due_date_input"
          />
        )}

        <label className="form-field">
          <span className="form-label">
            {bStrings.noteLabel} ({bStrings.optionalLabel})
          </span>
          <input
            type="text"
            className="form-input"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            maxLength={240}
            data-testid="party_entry_note_input"
          />
        </label>

        {isPayment && (
          <div className="checkbox-card">
            <label className="checkbox-row">
              <input
                type="checkbox"
                checked={alsoRecordCash}
                onChange={(e) => setAlsoRecordCash(e.target.checked)}
                data-testid="party_sync_cash_checkbox"
              />
              <span>{bStrings.partyAlsoRecordCash}</span>
            </label>

            {alsoRecordCash && (
              <div className="method-chips" style={{ marginTop: 10 }}>
                {CASH_METHODS.map((m) => (
                  <button
                    key={m}
                    type="button"
                    className={`chip-btn ${cashMethod === m ? 'active' : ''}`}
                    onClick={() => setCashMethod(m)}
                  >
                    {paymentMethodLabel(m, language)}
                  </button>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </ModalSheet>
  );
}
