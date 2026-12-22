import { CheckCircle2, Download, Smartphone } from 'lucide-react';
import type { ShellStrings } from '../i18n/strings';

interface InstallBannerProps {
  strings: ShellStrings;
  isStandalone: boolean;
  canPromptInstall: boolean;
  onInstall: () => void;
}

export function InstallBanner({
  strings,
  isStandalone,
  canPromptInstall,
  onInstall,
}: InstallBannerProps) {
  if (isStandalone) {
    return (
      <div className="installed-chip" data-testid="pwa_installed_badge">
        <CheckCircle2 size={18} aria-hidden="true" />
        <span>{strings.installedBadge}</span>
      </div>
    );
  }

  return (
    <section className="install-card" aria-label={strings.installTitle}>
      <div className="install-card-row">
        <div className="install-icon-box" aria-hidden="true">
          <Smartphone size={22} />
        </div>
        <div>
          <h2 className="install-title">{strings.installTitle}</h2>
          <p className="install-body">{strings.installBody}</p>
        </div>
      </div>

      {canPromptInstall ? (
        <button
          type="button"
          className="install-btn"
          onClick={onInstall}
          data-testid="pwa_install_button"
        >
          <Download size={18} aria-hidden="true" />
          <span>{strings.installAction}</span>
        </button>
      ) : (
        <p className="install-manual-hint">{strings.installManualHint}</p>
      )}
    </section>
  );
}
