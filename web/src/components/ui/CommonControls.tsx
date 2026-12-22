import type { ReactNode } from 'react';
import { ArrowLeft, Search, UserRound, X } from 'lucide-react';
import { fromDateInputValue, toDateInputValue } from '../../domain/currency';
import type { ToastItem } from '../../hooks/useToast';
import type { DefaultAvatar } from '../../types/sync';

export function SubScreenHeader({
  title,
  backLabel,
  onBack,
  rightAction,
}: {
  title: string;
  backLabel: string;
  onBack: () => void;
  rightAction?: ReactNode;
}) {
  return (
    <div className="subscreen-header">
      <button
        type="button"
        className="icon-btn"
        onClick={onBack}
        aria-label={backLabel}
        data-testid="subscreen_back_button"
      >
        <ArrowLeft size={20} />
      </button>
      <h1 className="subscreen-title">{title}</h1>
      <div className="subscreen-right">{rightAction}</div>
    </div>
  );
}

export function SearchBar({
  value,
  placeholder,
  clearLabel,
  onChange,
  testId,
}: {
  value: string;
  placeholder: string;
  clearLabel: string;
  onChange: (next: string) => void;
  testId?: string;
}) {
  return (
    <div className="search-bar">
      <Search size={18} className="search-bar-icon" aria-hidden="true" />
      <input
        type="search"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="search-bar-input"
        data-testid={testId}
      />
      {value && (
        <button
          type="button"
          className="search-bar-clear"
          onClick={() => onChange('')}
          aria-label={clearLabel}
        >
          <X size={16} />
        </button>
      )}
    </div>
  );
}

export function DateField({
  label,
  valueMillis,
  onChangeMillis,
  allowEmpty = false,
  error,
  testId,
}: {
  label: string;
  valueMillis: number | null;
  onChangeMillis: (millis: number | null) => void;
  allowEmpty?: boolean;
  error?: string;
  testId?: string;
}) {
  return (
    <label className="form-field">
      <span className="form-label">{label}</span>
      <div className="date-input-row">
        <input
          type="date"
          className={`form-input ${error ? 'has-error' : ''}`}
          value={valueMillis !== null ? toDateInputValue(valueMillis) : ''}
          onChange={(e) => {
            const raw = e.target.value;
            if (!raw) {
              if (allowEmpty) onChangeMillis(null);
              return;
            }
            const parsed = fromDateInputValue(raw);
            if (parsed !== null) onChangeMillis(parsed);
          }}
          data-testid={testId}
        />
        {allowEmpty && valueMillis !== null && (
          <button
            type="button"
            className="btn-ghost btn-sm"
            onClick={() => onChangeMillis(null)}
            aria-label="Clear date"
          >
            <X size={16} />
          </button>
        )}
      </div>
      {error && <span className="form-error">{error}</span>}
    </label>
  );
}

export function EmptyState({
  icon,
  title,
  subtitle,
  action,
}: {
  icon: ReactNode;
  title: string;
  subtitle?: string;
  action?: ReactNode;
}) {
  return (
    <div className="empty-state">
      <div className="empty-state-icon" aria-hidden="true">
        {icon}
      </div>
      <p className="empty-state-title">{title}</p>
      {subtitle && <p className="empty-state-subtitle">{subtitle}</p>}
      {action && <div style={{ marginTop: 12 }}>{action}</div>}
    </div>
  );
}

export function ConfirmDialog({
  open,
  title,
  body,
  confirmLabel,
  cancelLabel,
  destructive = false,
  onConfirm,
  onCancel,
  testId,
}: {
  open: boolean;
  title: string;
  body: string;
  confirmLabel: string;
  cancelLabel: string;
  destructive?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
  testId?: string;
}) {
  if (!open) return null;
  return (
    <div
      className="sheet-backdrop center"
      role="alertdialog"
      aria-modal="true"
      aria-label={title}
      data-testid={testId}
      onClick={(e) => {
        if (e.target === e.currentTarget) onCancel();
      }}
    >
      <div className="dialog-card">
        <h3 className="dialog-title">{title}</h3>
        <p className="dialog-body">{body}</p>
        <div className="dialog-actions">
          <button type="button" className="btn-secondary" onClick={onCancel}>
            {cancelLabel}
          </button>
          <button
            type="button"
            className={destructive ? 'btn-danger' : 'btn-primary'}
            onClick={onConfirm}
            data-testid="confirm_dialog_ok"
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}

export function ToastHost({
  toast,
  onDismiss,
}: {
  toast: ToastItem | null;
  onDismiss: () => void;
}) {
  if (!toast) return null;
  return (
    <div className={`toast-host toast-${toast.tone ?? 'info'}`} role="status" aria-live="polite">
      <span className="toast-message">{toast.message}</span>
      {toast.actionLabel && toast.onAction && (
        <button
          type="button"
          className="toast-action"
          onClick={() => {
            toast.onAction?.();
            onDismiss();
          }}
        >
          {toast.actionLabel}
        </button>
      )}
    </div>
  );
}

export function ProfileAvatar({
  localAvatarDataUrl,
  defaultAvatar,
  displayName,
  size = 44,
}: {
  localAvatarDataUrl?: string | null;
  defaultAvatar: DefaultAvatar;
  displayName: string;
  size?: number;
}) {
  if (localAvatarDataUrl) {
    return (
      <img
        src={localAvatarDataUrl}
        alt={displayName}
        className="profile-avatar-img"
        style={{ width: size, height: size }}
      />
    );
  }
  const initial = displayName.trim().charAt(0).toUpperCase();
  const toneClass =
    defaultAvatar === 'MALE'
      ? 'avatar-male'
      : defaultAvatar === 'FEMALE'
        ? 'avatar-female'
        : 'avatar-default';
  return (
    <div
      className={`profile-avatar-fallback ${toneClass}`}
      style={{ width: size, height: size }}
      aria-hidden="true"
    >
      {initial ? (
        <span style={{ fontSize: Math.round(size * 0.42), fontWeight: 700 }}>{initial}</span>
      ) : (
        <UserRound size={Math.round(size * 0.5)} />
      )}
    </div>
  );
}
