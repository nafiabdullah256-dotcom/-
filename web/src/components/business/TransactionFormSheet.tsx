import { useEffect, useState } from 'react';
import {
  categoriesForType,
  paymentMethodLabel,
} from '../../domain/categories';
import { formatPaisaForInput } from '../../domain/currency';
import {
  validateTransactionForm,
  type TransactionFieldError,
} from '../../domain/transactionValidator';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import {
  PAYMENT_METHODS,
  type LocalTransaction,
  type PaymentMethod,
  type TransactionType,
} from '../../types/sync';
import { DateField } from '../ui/CommonControls';
import { ModalSheet } from '../ui/ModalSheet';

interface TransactionFormSheetProps {
  open: boolean;
  initialType: TransactionType;
  editingRecord: LocalTransaction | null;
  language: AppLanguage;
  bStrings: BusinessStrings;
  disabled?: boolean;
  onClose: () => void;
  onSubmit: (data: {
    syncId?: string;
    type: TransactionType;
    amountPaisa: number;
    categoryKey: string;
    dateEpochMillis: number;
    description: string;
    partyName: string;
    paymentMethod: PaymentMethod;
    referenceCode?: string;
  }) => Promise<void>;
}

export function TransactionFormSheet({
  open,
  initialType,
  editingRecord,
  language,
  bStrings,
  disabled = false,
  onClose,
  onSubmit,
}: TransactionFormSheetProps) {
  const [type, setType] = useState<TransactionType>(initialType);
  const [amountInput, setAmountInput] = useState('');
  const [categoryKey, setCategoryKey] = useState('');
  const [dateMillis, setDateMillis] = useState(Date.now());
  const [description, setDescription] = useState('');
  const [partyName, setPartyName] = useState('');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH');
  const [errors, setErrors] = useState<{
    amount?: TransactionFieldError;
    category?: TransactionFieldError;
    description?: TransactionFieldError;
    date?: TransactionFieldError;
  }>({});
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    const nextType = editingRecord?.type ?? initialType;
    setType(nextType);
    setAmountInput(editingRecord ? formatPaisaForInput(editingRecord.amountPaisa) : '');
    setCategoryKey(
      editingRecord?.categoryKey ?? categoriesForType(nextType)[0]?.key ?? ''
    );
    setDateMillis(editingRecord?.dateEpochMillis ?? Date.now());
    setDescription(editingRecord?.description ?? '');
    setPartyName(editingRecord?.partyName ?? '');
    setPaymentMethod(editingRecord?.paymentMethod ?? 'CASH');
    setErrors({});
    setSaving(false);
  }, [open, initialType, editingRecord]);

  const errorText = (err?: TransactionFieldError) => {
    if (!err) return undefined;
    switch (err) {
      case 'AMOUNT_REQUIRED':
        return bStrings.errAmountRequired;
      case 'AMOUNT_INVALID':
        return bStrings.errAmountInvalid;
      case 'CATEGORY_REQUIRED':
        return bStrings.errCategoryRequired;
      case 'DESCRIPTION_REQUIRED':
        return bStrings.errDescriptionRequired;
      case 'DATE_INVALID':
        return bStrings.errDateInvalid;
    }
  };

  const handleTypeChange = (nextType: TransactionType) => {
    setType(nextType);
    setCategoryKey(categoriesForType(nextType)[0]?.key ?? '');
    setErrors({});
  };

  const handleSave = async () => {
    const result = validateTransactionForm({
      type,
      amountInput,
      categoryKey,
      dateEpochMillis: dateMillis,
      description,
      partyName,
      paymentMethod,
    });
    if (!result.valid) {
      setErrors(result.errors);
      return;
    }
    setSaving(true);
    try {
      await onSubmit({
        syncId: editingRecord?.syncId,
        referenceCode: editingRecord?.referenceCode,
        ...result.data,
      });
      onClose();
    } finally {
      setSaving(false);
    }
  };

  const title = editingRecord
    ? bStrings.txFormEditTitle
    : type === 'INCOME'
      ? bStrings.txFormAddIncome
      : bStrings.txFormAddExpense;

  const categories = categoriesForType(type);

  return (
    <ModalSheet
      open={open}
      title={title}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="transaction_form_sheet"
      footer={
        <div className="sheet-footer-actions">
          <button type="button" className="btn-secondary" onClick={onClose}>
            {bStrings.cancel}
          </button>
          <button
            type="button"
            className="btn-primary"
            disabled={saving || disabled}
            onClick={() => void handleSave()}
            data-testid="tx_form_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <div className="segmented-control" role="radiogroup" aria-label={bStrings.txTypeLabel}>
          {(['INCOME', 'EXPENSE', 'DUE'] as const).map((t) => (
            <button
              key={t}
              type="button"
              role="radio"
              aria-checked={type === t}
              className={`seg-btn ${type === t ? `active seg-${t.toLowerCase()}` : ''}`}
              onClick={() => handleTypeChange(t)}
            >
              {t === 'INCOME'
                ? bStrings.filterIncome
                : t === 'EXPENSE'
                  ? bStrings.filterExpense
                  : bStrings.filterDue}
            </button>
          ))}
        </div>

        <label className="form-field">
          <span className="form-label">{bStrings.txAmountLabel}</span>
          <input
            type="text"
            inputMode="decimal"
            className={`form-input amount-input ${errors.amount ? 'has-error' : ''}`}
            placeholder="0"
            value={amountInput}
            onChange={(e) => {
              setAmountInput(e.target.value);
              if (errors.amount) setErrors((prev) => ({ ...prev, amount: undefined }));
            }}
            data-testid="tx_amount_input"
          />
          {errors.amount && <span className="form-error">{errorText(errors.amount)}</span>}
        </label>

        <label className="form-field">
          <span className="form-label">{bStrings.txCategoryLabel}</span>
          <select
            className={`form-input ${errors.category ? 'has-error' : ''}`}
            value={categoryKey}
            onChange={(e) => {
              setCategoryKey(e.target.value);
              if (errors.category) setErrors((prev) => ({ ...prev, category: undefined }));
            }}
            data-testid="tx_category_select"
          >
            {categories.map((cat) => (
              <option key={cat.key} value={cat.key}>
                {cat[language]}
              </option>
            ))}
          </select>
          {errors.category && <span className="form-error">{errorText(errors.category)}</span>}
        </label>

        <label className="form-field">
          <span className="form-label">{bStrings.txDescriptionLabel}</span>
          <input
            type="text"
            maxLength={600}
            className={`form-input ${errors.description ? 'has-error' : ''}`}
            value={description}
            onChange={(e) => {
              setDescription(e.target.value);
              if (errors.description) setErrors((prev) => ({ ...prev, description: undefined }));
            }}
            data-testid="tx_description_input"
          />
          {errors.description && (
            <span className="form-error">{errorText(errors.description)}</span>
          )}
        </label>

        <div className="form-grid-2">
          <DateField
            label={bStrings.dateLabel}
            valueMillis={dateMillis}
            onChangeMillis={(m) => m !== null && setDateMillis(m)}
            error={errorText(errors.date)}
            testId="tx_date_input"
          />

          <label className="form-field">
            <span className="form-label">{bStrings.txPaymentMethodLabel}</span>
            <select
              className="form-input"
              value={paymentMethod}
              onChange={(e) => setPaymentMethod(e.target.value as PaymentMethod)}
              data-testid="tx_method_select"
            >
              {PAYMENT_METHODS.map((m) => (
                <option key={m} value={m}>
                  {paymentMethodLabel(m, language)}
                </option>
              ))}
            </select>
          </label>
        </div>

        <label className="form-field">
          <span className="form-label">{bStrings.txPartyNameLabel}</span>
          <input
            type="text"
            maxLength={200}
            className="form-input"
            value={partyName}
            onChange={(e) => setPartyName(e.target.value)}
            data-testid="tx_party_input"
          />
        </label>
      </div>
    </ModalSheet>
  );
}
