import { useEffect, useState } from 'react';
import { SUGGESTED_BUSINESS_TYPES } from '../../domain/categories';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { LocalUserProfile } from '../../types/sync';
import { ModalSheet } from '../ui/ModalSheet';

interface ProfileEditSheetProps {
  open: boolean;
  profile: LocalUserProfile;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onClose: () => void;
  onSave: (data: {
    personalName: string;
    businessType: string;
    businessName: string;
    businessAddress: string;
  }) => Promise<void>;
}

export function ProfileEditSheet({
  open,
  profile,
  language,
  bStrings,
  onClose,
  onSave,
}: ProfileEditSheetProps) {
  const [personalName, setPersonalName] = useState('');
  const [businessName, setBusinessName] = useState('');
  const [businessType, setBusinessType] = useState('');
  const [businessAddress, setBusinessAddress] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setPersonalName(profile.personalName);
    setBusinessName(profile.businessName);
    setBusinessType(profile.businessType);
    setBusinessAddress(profile.businessAddress);
    setError(null);
    setSaving(false);
  }, [open, profile]);

  const handleSave = async () => {
    if (!personalName.trim()) {
      setError(bStrings.errPersonalNameRequired);
      return;
    }
    setError(null);
    setSaving(true);
    try {
      await onSave({
        personalName: personalName.trim(),
        businessName: businessName.trim(),
        businessType: businessType.trim(),
        businessAddress: businessAddress.trim(),
      });
      onClose();
    } finally {
      setSaving(false);
    }
  };

  return (
    <ModalSheet
      open={open}
      title={bStrings.profEditAll}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="profile_edit_sheet"
      footer={
        <div className="sheet-footer-actions">
          <button type="button" className="btn-secondary" onClick={onClose} disabled={saving}>
            {bStrings.cancel}
          </button>
          <button
            type="button"
            className="btn-primary"
            onClick={() => void handleSave()}
            disabled={saving}
            data-testid="profile_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <label className="form-field">
          <span className="form-label">{bStrings.profPersonalName}</span>
          <input
            type="text"
            className={`form-input ${error ? 'has-error' : ''}`}
            value={personalName}
            onChange={(e) => setPersonalName(e.target.value)}
            maxLength={120}
            autoFocus
            data-testid="profile_personal_name_input"
          />
          {error && <span className="form-error">{error}</span>}
        </label>

        <label className="form-field">
          <span className="form-label">
            {bStrings.profBusinessName} ({bStrings.optionalLabel})
          </span>
          <input
            type="text"
            className="form-input"
            value={businessName}
            onChange={(e) => setBusinessName(e.target.value)}
            maxLength={120}
            data-testid="profile_business_name_input"
          />
        </label>

        <div className="form-field">
          <span className="form-label">
            {bStrings.profBusinessType} ({bStrings.optionalLabel})
          </span>
          <input
            type="text"
            className="form-input"
            value={businessType}
            onChange={(e) => setBusinessType(e.target.value)}
            maxLength={80}
            data-testid="profile_business_type_input"
          />
          <div className="filter-chip-row" style={{ marginTop: 8 }}>
            {SUGGESTED_BUSINESS_TYPES.map((item) => {
              const label = item[language];
              return (
                <button
                  key={item.en}
                  type="button"
                  className={`chip-btn ${businessType === label ? 'active' : ''}`}
                  onClick={() => setBusinessType(label)}
                >
                  {label}
                </button>
              );
            })}
          </div>
        </div>

        <label className="form-field">
          <span className="form-label">
            {bStrings.profBusinessAddress} ({bStrings.optionalLabel})
          </span>
          <textarea
            className="form-input"
            rows={2}
            value={businessAddress}
            onChange={(e) => setBusinessAddress(e.target.value)}
            maxLength={240}
            data-testid="profile_address_input"
          />
        </label>
      </div>
    </ModalSheet>
  );
}
