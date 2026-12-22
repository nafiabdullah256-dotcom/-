import { AlertTriangle, CheckCircle2, Database, ShieldCheck } from 'lucide-react';
import type { FirebaseEnvStatus } from '../config/env';
import type { ShellStrings } from '../i18n/strings';

interface ConfigStatusCardProps {
  strings: ShellStrings;
  envStatus: FirebaseEnvStatus;
}

export function ConfigStatusCard({ strings, envStatus }: ConfigStatusCardProps) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <section className="card">
        <div className="section-header">
          <h1 className="section-title">{strings.setupTitle}</h1>
          <p className="section-subtitle">{strings.setupSubtitle}</p>
        </div>

        <div className="config-kv-list">
          <div className="config-kv">
            <div className="config-kv-label">{strings.setupProjectLabel}</div>
            <div className="config-kv-value">{envStatus.projectId}</div>
          </div>

          <div className="config-kv">
            <div className="config-kv-label">{strings.setupDatabaseLabel}</div>
            <div className="config-kv-value">{envStatus.firestoreDatabaseId}</div>
          </div>
        </div>

        <div className={`alert-box ${envStatus.usesNamedDatabase ? 'ok' : 'warn'}`}>
          <Database size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
          <span>
            {envStatus.usesNamedDatabase
              ? strings.setupNamedDbOk
              : strings.setupNamedDbWarn}
          </span>
        </div>

        <div className={`alert-box ${envStatus.isConfigured ? 'ok' : 'warn'}`}>
          {envStatus.isConfigured ? (
            <CheckCircle2 size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
          ) : (
            <AlertTriangle size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
          )}
          <div>
            <strong>
              {envStatus.isConfigured
                ? strings.setupEnvConfigured
                : strings.setupEnvIncomplete}
            </strong>
            {envStatus.missingKeys.length > 0 && (
              <div style={{ marginTop: 4, fontSize: '0.8rem' }}>
                {strings.setupMissingLabel}: {envStatus.missingKeys.join(', ')}
              </div>
            )}
          </div>
        </div>

        <div className="alert-box ok">
          <ShieldCheck size={18} style={{ flexShrink: 0, marginTop: 2 }} aria-hidden="true" />
          <div>
            <div>{strings.setupNoWritesNote}</div>
            <div style={{ marginTop: 4 }}>{strings.setupAndroidSafeNote}</div>
          </div>
        </div>
      </section>

      <section className="card">
        <h2 className="section-title">{strings.setupManualStepsTitle}</h2>
        <ol className="checklist">
          {strings.setupManualSteps.map((step) => (
            <li key={step}>{step}</li>
          ))}
        </ol>
      </section>
    </div>
  );
}
