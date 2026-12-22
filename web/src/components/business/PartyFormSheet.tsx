import { useEffect, useState } from 'react';
import { validatePartyForm, type PartyFormError } from '../../domain/partyValidator';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { LocalParty, PartyType } from '../../types/sync';
import { DateField } from '../ui/CommonControls';
import { ModalSheet } from '../ui/ModalSheet';

interface PartyFormSheetProps {
  open: boolean;
  partyType: PartyType;
  editingParty: LocalParty | null;
  bStrings: BusinessStrings;
  onClose: () => void;
  onSubmit: (data: {
    type: PartyType;
    name: string;
    phone: string;
    openingBalancePaisa: number;
    openingDueDateEpochMillis?: number;
  }) => Promise<void>;
}

function errorText(err: PartyFormError | undefined, bStrings: BusinessStrings): string | undefined {
  switch (err) {
    case 'NAME_REQUIRED':
      return bStrings.errNameRequired;
    case 'PHONE_REQUIRED':
      return bStrings.errPhoneRequired;
    case 'PHONE_INVALID':
      return bStrings.errPhoneInvalid;
    case 'OPENING_BALANCE_INVALID':
      return bStrings.errOpeningInvalid;
    default:
      return undefined;
  }
}

export function PartyFormSheet({
  open,
  partyType,
  editingParty,
  bStrings,
  onClose,
  onSubmit,
}: PartyFormSheetProps) {
  const isEditing = Boolean(editingParty);
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [openingInput, setOpeningInput] = useState('');
  const [openingDueDateMillis, setOpeningDueDateMillis] = useState<number | null>(null);
  const [errors, setErrors] = useState<{
    name?: PartyFormError;
    phone?: PartyFormError;
    openingBalance?: PartyFormError;
  }>({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setName(editingParty?.name ?? '');
    setPhone(editingParty?.phone ?? '');
    setOpeningInput('');
    setOpeningDueDateMillis(null);
    setErrors({});
    setSubmitting(false);
  }, [open, editingParty, partyType]);

  const title = isEditing
    ? bStrings.editParty
    : partyType === 'CUSTOMER'
      ? bStrings.addCustomer
      : bStrings.addSupplier;

  const handleSave = async () => {
    const res = validatePartyForm({
      isEditing,
      name,
      phone,
      openingBalanceInput: openingInput,
    });
    if (!res.valid) {
      setErrors(res.errors);
      return;
    }

    setErrors({});
    setSubmitting(true);
    try {
      await onSubmit({
        type: editingParty?.type ?? partyType,
        name: res.data.name,
        phone: res.data.phone,
        openingBalancePaisa: res.data.openingBalancePaisa,
        ...(res.data.openingBalancePaisa > 0 && openingDueDateMillis !== null
          ? { openingDueDateEpochMillis: openingDueDateMillis }
          : {}),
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
      testId="party_form_sheet"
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
            data-testid="party_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <label className="form-field">
          <span className="form-label">{bStrings.partyNameLabel}</span>
          <input
            type="text"
            className={`form-input ${errors.name ? 'has-error' : ''}`}
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={120}
            autoFocus
            data-testid="party_name_input"
          />
          {errors.name && <span className="form-error">{errorText(errors.name, bStrings)}</span>}
        </label>

        <label className="form-field">
          <span className="form-label">{bStrings.partyPhoneLabel}</span>
          <input
            type="tel"
            className={`form-input ${errors.phone ? 'has-error' : ''}`}
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            placeholder="01XXXXXXXXX"
            maxLength={24}
            data-testid="party_phone_input"
          />
          {errors.phone && <span className="form-error">{errorText(errors.phone, bStrings)}</span>}
        </label>

        {!isEditing && (
          <>
            <label className="form-field">
              <span className="form-label">{bStrings.partyOpeningBalanceLabel}</span>
              <input
                type="text"
                inputMode="decimal"
                className={`form-input ${errors.openingBalance ? 'has-error' : ''}`}
                value={openingInput}
                onChange={(e) => setOpeningInput(e.target.value)}
                placeholder="0"
                data-testid="party_opening_input"
              />
              {errors.openingBalance && (
                <span className="form-error">{errorText(errors.openingBalance, bStrings)}</span>
              )}
            </label>

            <DateField
              label={bStrings.partyOpeningDueDateLabel}
              valueMillis={openingDueDateMillis}
              onChangeMillis={setOpeningDueDateMillis}
              allowEmpty
              testId="party_opening_due_date_input"
            />
          </>
        )}
      </div>
    </ModalSheet>
  );
}
