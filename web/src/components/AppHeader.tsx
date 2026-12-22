import { Languages, Sparkles } from 'lucide-react';
import type { AppLanguage, ShellStrings } from '../i18n/strings';

interface AppHeaderProps {
  strings: ShellStrings;
  language: AppLanguage;
  isOnline: boolean;
  onToggleLanguage: () => void;
  onOpenAi?: () => void;
  aiLabel?: string;
}

export function AppHeader({
  strings,
  language,
  isOnline,
  onToggleLanguage,
  onOpenAi,
  aiLabel,
}: AppHeaderProps) {
  return (
    <header className="app-header">
      <div className="app-header-inner">
        <div className="brand-group">
          <img
            src="/icons/icon-192.png"
            alt={strings.appName}
            className="brand-logo"
            width={40}
            height={40}
          />
          <div className="brand-text">
            <p className="brand-title">{strings.appName}</p>
            <p className="brand-subtitle">{strings.phaseBadge}</p>
          </div>
        </div>

        <div className="header-actions">
          <span
            className={`status-pill ${isOnline ? 'online' : 'offline'}`}
            role="status"
            aria-live="polite"
            data-testid="network_status_pill"
          >
            <span className="status-dot" aria-hidden="true" />
            {isOnline ? strings.statusOnline : strings.statusOffline}
          </span>

          {onOpenAi && (
            <button
              type="button"
              className="ai-header-button"
              onClick={onOpenAi}
              aria-label={aiLabel || 'AI Assistant'}
              data-testid="header_open_ai_btn"
            >
              <Sparkles size={16} aria-hidden="true" />
              <span className="ai-header-button-label">{aiLabel || 'AI'}</span>
            </button>
          )}

          <button
            type="button"
            className="lang-button"
            onClick={onToggleLanguage}
            aria-label={language === 'bn' ? 'Switch to English' : 'বাংলায় দেখুন'}
            data-testid="language_toggle_button"
          >
            <Languages size={16} aria-hidden="true" />
            <span>{strings.langToggleLabel}</span>
          </button>
        </div>
      </div>
    </header>
  );
}
