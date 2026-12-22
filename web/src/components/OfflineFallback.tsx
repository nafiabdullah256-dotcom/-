import { RefreshCw, Wifi, WifiOff } from 'lucide-react';
import type { ShellStrings } from '../i18n/strings';

interface OfflineFallbackProps {
  strings: ShellStrings;
  isOnline: boolean;
  onRetry: () => void;
}

export function OfflineFallback({
  strings,
  isOnline,
  onRetry,
}: OfflineFallbackProps) {
  return (
    <section
      className="card offline-card"
      aria-label={strings.offlineTitle}
      data-testid="offline_fallback_screen"
    >
      <div
        className={`offline-icon-circle ${isOnline ? 'online' : ''}`}
        aria-hidden="true"
      >
        {isOnline ? <Wifi size={30} /> : <WifiOff size={30} />}
      </div>

      <h1 className="section-title">{strings.offlineTitle}</h1>
      <p className="section-subtitle">{strings.offlineSubtitle}</p>

      {isOnline ? (
        <div className="alert-box ok" style={{ width: '100%', textAlign: 'left' }}>
          <Wifi size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
          <span>{strings.offlineConnectedBanner}</span>
        </div>
      ) : (
        <p className="hero-body">{strings.offlineBody}</p>
      )}

      <div className="offline-note">
        <p style={{ margin: 0 }}>{strings.offlineCachedNote}</p>
        {isOnline && (
          <p style={{ margin: '8px 0 0', color: '#64748b' }}>
            {strings.offlineDemoHint}
          </p>
        )}
      </div>

      <button
        type="button"
        className="primary-button"
        onClick={onRetry}
        data-testid="offline_retry_button"
      >
        <RefreshCw size={18} aria-hidden="true" />
        <span>{strings.offlineRetry}</span>
      </button>
    </section>
  );
}
