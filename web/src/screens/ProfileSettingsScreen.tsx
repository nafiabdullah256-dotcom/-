import { useRef, useState } from 'react';
import {
  Camera,
  ChevronDown,
  ChevronRight,
  ChevronUp,
  GraduationCap,
  Info,
  Languages,
  Pencil,
  ShieldCheck,
  Store,
  Trash2,
} from 'lucide-react';
import { AuthAccountCard } from '../components/AuthAccountCard';
import { ConfigStatusCard } from '../components/ConfigStatusCard';
import { InstallBanner } from '../components/InstallBanner';
import { OfflineFallback } from '../components/OfflineFallback';
import { ProfileAvatar } from '../components/ui/CommonControls';
import type { FirebaseEnvStatus } from '../config/env';
import { localizeNumber } from '../domain/currency';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage, ShellStrings } from '../i18n/strings';
import type { StudentStrings } from '../i18n/studentStrings';
import type { AppMode } from '../types/student';
import type {
  CloudSyncState,
  DefaultAvatar,
  GuestWorkspaceCounts,
  LocalUserProfile,
} from '../types/sync';

interface ProfileSettingsScreenProps {
  profile: LocalUserProfile;
  recoverableCount: number;
  language: AppLanguage;
  strings: ShellStrings;
  bStrings: BusinessStrings;
  syncState: CloudSyncState;
  envStatus: FirebaseEnvStatus;
  guestCounts: GuestWorkspaceCounts | null;
  guestWriteLocked: boolean;
  isOnline: boolean;
  isStandalone: boolean;
  canPromptInstall: boolean;
  onEditProfile: () => void;
  onSelectDefaultAvatar: (avatar: DefaultAvatar) => Promise<void>;
  onUploadAvatarFile: (file: File) => Promise<void>;
  onRemoveLocalAvatar: () => Promise<void>;
  onToggleLanguage: () => void;
  onOpenRecentlyDeleted: () => void;
  onSignIn: () => void;
  onSignOut: () => void;
  onSyncNow: () => void;
  onOpenMigration: () => void;
  onInstall: () => void;
  onRecheckNetwork: () => void;
  appMode?: AppMode;
  sStrings?: StudentStrings;
  onSelectMode?: (mode: AppMode) => void;
}

export function ProfileSettingsScreen({
  profile,
  recoverableCount,
  language,
  strings,
  bStrings,
  syncState,
  envStatus,
  guestCounts,
  guestWriteLocked,
  isOnline,
  isStandalone,
  canPromptInstall,
  onEditProfile,
  onSelectDefaultAvatar,
  onUploadAvatarFile,
  onRemoveLocalAvatar,
  onToggleLanguage,
  onOpenRecentlyDeleted,
  onSignIn,
  onSignOut,
  onSyncNow,
  onOpenMigration,
  onInstall,
  onRecheckNetwork,
  appMode = 'business',
  sStrings,
  onSelectMode,
}: ProfileSettingsScreenProps) {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [showDiagnostics, setShowDiagnostics] = useState(false);

  const displayName =
    profile.personalName.trim() ||
    syncState.user?.displayName ||
    bStrings.profSetupPrompt;

  return (
    <div className="screen-stack">
      <div className="screen-title-row">
        <h1 className="screen-title">{bStrings.profTitle}</h1>
      </div>

      {/* Business ↔ Student Mode Switcher */}
      {sStrings && onSelectMode && (
        <section className="card compact-card student-mode-switcher" data-testid="mode_switcher_card">
          <div className="section-header" style={{ marginBottom: 10 }}>
            <h2 className="section-heading">{sStrings.modeSectionTitle}</h2>
          </div>
          <div className="student-mode-grid">
            <button
              type="button"
              className={`mode-option-card ${appMode === 'business' ? 'active' : ''}`}
              onClick={() => onSelectMode('business')}
              aria-pressed={appMode === 'business'}
              data-testid="switch_mode_business_btn"
            >
              <div className="feature-link-icon emerald">
                <Store size={20} aria-hidden="true" />
              </div>
              <div className="feature-link-body">
                <p className="feature-link-title">
                  {sStrings.modeBusinessTitle}
                  {appMode === 'business' && (
                    <span className="status-pill paid" style={{ marginLeft: 6 }}>
                      {sStrings.modeActiveBadge}
                    </span>
                  )}
                </p>
                <p className="feature-link-sub">{sStrings.modeBusinessSubtitle}</p>
              </div>
            </button>

            <button
              type="button"
              className={`mode-option-card ${appMode === 'student' ? 'active' : ''}`}
              onClick={() => onSelectMode('student')}
              aria-pressed={appMode === 'student'}
              data-testid="switch_mode_student_btn"
            >
              <div className="feature-link-icon teal">
                <GraduationCap size={20} aria-hidden="true" />
              </div>
              <div className="feature-link-body">
                <p className="feature-link-title">
                  {sStrings.modeStudentTitle}
                  {appMode === 'student' && (
                    <span className="status-pill paid" style={{ marginLeft: 6 }}>
                      {sStrings.modeActiveBadge}
                    </span>
                  )}
                </p>
                <p className="feature-link-sub">{sStrings.modeStudentSubtitle}</p>
              </div>
            </button>
          </div>
          {appMode === 'student' && (
            <p className="info-footnote" style={{ marginTop: 10 }}>
              <strong>{sStrings.localOnlyBadge}:</strong> {sStrings.localOnlyNote}
            </p>
          )}
        </section>
      )}

      {/* Business Profile Hero Card */}
      <section className="card profile-hero-card">
        <div className="profile-hero-top">
          <ProfileAvatar
            localAvatarDataUrl={profile.localAvatarDataUrl}
            defaultAvatar={profile.defaultAvatar}
            displayName={displayName}
            size={64}
          />
          <div className="profile-hero-meta">
            <h2 className="profile-hero-name">{displayName}</h2>
            {profile.businessName && (
              <p className="profile-hero-sub">{profile.businessName}</p>
            )}
            {profile.businessType && (
              <span className="status-pill paid">{profile.businessType}</span>
            )}
          </div>
          <button
            type="button"
            className="btn-secondary btn-sm"
            disabled={guestWriteLocked}
            onClick={onEditProfile}
            data-testid="profile_edit_btn"
          >
            <Pencil size={15} aria-hidden="true" />
            {bStrings.edit}
          </button>
        </div>

        {profile.businessAddress && (
          <p className="profile-address-text">{profile.businessAddress}</p>
        )}

        <div className="profile-avatar-controls">
          <span className="form-label">{bStrings.profAvatarSection}</span>
          <div className="filter-chip-row">
            {(
              [
                ['NONE', bStrings.profAvatarNone],
                ['MALE', bStrings.profAvatarMale],
                ['FEMALE', bStrings.profAvatarFemale],
              ] as const
            ).map(([val, label]) => (
              <button
                key={val}
                type="button"
                className={`chip-btn ${profile.defaultAvatar === val ? 'active' : ''}`}
                disabled={guestWriteLocked}
                onClick={() => void onSelectDefaultAvatar(val)}
              >
                {label}
              </button>
            ))}
            <button
              type="button"
              className="chip-btn"
              disabled={guestWriteLocked}
              onClick={() => fileInputRef.current?.click()}
            >
              <Camera size={14} aria-hidden="true" />
              {bStrings.profUploadPhoto}
            </button>
            {profile.localAvatarDataUrl && (
              <button
                type="button"
                className="chip-btn"
                disabled={guestWriteLocked}
                onClick={() => void onRemoveLocalAvatar()}
              >
                {bStrings.profRemovePhoto}
              </button>
            )}
          </div>
          <input
            ref={fileInputRef}
            type="file"
            accept="image/*"
            style={{ display: 'none' }}
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) {
                void onUploadAvatarFile(file);
              }
              e.target.value = '';
            }}
          />
          <p className="info-footnote">{bStrings.profLocalPhotoNote}</p>
        </div>
      </section>

      {/* Google Sign-In & Cloud Sync (Phase 2 preserved intact) */}
      <AuthAccountCard
        strings={strings}
        syncState={syncState}
        envConfigured={envStatus.isConfigured}
        guestCounts={guestCounts}
        onSignIn={onSignIn}
        onSignOut={onSignOut}
        onSyncNow={onSyncNow}
        onOpenMigration={onOpenMigration}
      />

      {/* Recently Deleted & Recovery */}
      <button
        type="button"
        className="feature-link-card"
        onClick={onOpenRecentlyDeleted}
        data-testid="profile_recently_deleted_btn"
      >
        <div className="feature-link-icon rose">
          <Trash2 size={20} aria-hidden="true" />
        </div>
        <div className="feature-link-body">
          <p className="feature-link-title">
            {bStrings.profRecentlyDeletedTitle}
            {recoverableCount > 0 && (
              <span className="count-badge" style={{ marginLeft: 8 }}>
                {localizeNumber(recoverableCount, language)}
              </span>
            )}
          </p>
          <p className="feature-link-sub">{bStrings.profRecentlyDeletedSubtitle}</p>
        </div>
        <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
      </button>

      {/* Language Toggle */}
      <button
        type="button"
        className="feature-link-card"
        onClick={onToggleLanguage}
        data-testid="profile_language_toggle_btn"
      >
        <div className="feature-link-icon teal">
          <Languages size={20} aria-hidden="true" />
        </div>
        <div className="feature-link-body">
          <p className="feature-link-title">{bStrings.profLanguageSection}</p>
          <p className="feature-link-sub">
            {language === 'bn' ? 'বাংলা (সক্রিয়)' : 'English (Active)'}
          </p>
        </div>
        <span className="status-pill paid">{strings.langToggleLabel}</span>
      </button>

      {/* Data Isolation & Android Preservation Notes */}
      <section className="card compact-card">
        <div className="info-card-row">
          <ShieldCheck size={18} className="accent-icon-emerald" aria-hidden="true" />
          <div>
            <p className="feature-link-title">{bStrings.profDataScopeTitle}</p>
            <p className="feature-link-sub">{bStrings.profDataScopeBody}</p>
          </div>
        </div>
        <div className="info-card-row" style={{ marginTop: 12 }}>
          <Info size={18} className="accent-icon-teal" aria-hidden="true" />
          <div>
            <p className="feature-link-title">{bStrings.profAboutApp}</p>
            <p className="feature-link-sub">{bStrings.profAboutDesc}</p>
            <p className="info-footnote" style={{ marginTop: 6 }}>
              {bStrings.preservedAndroidNote}
            </p>
          </div>
        </div>
      </section>

      {/* Collapsible PWA & Firebase Diagnostics */}
      <section className="card compact-card">
        <button
          type="button"
          className="collapsible-header"
          onClick={() => setShowDiagnostics((v) => !v)}
          aria-expanded={showDiagnostics}
          data-testid="profile_diagnostics_toggle"
        >
          <span className="feature-link-title">{bStrings.profDiagnosticsToggle}</span>
          {showDiagnostics ? <ChevronUp size={18} /> : <ChevronDown size={18} />}
        </button>

        {showDiagnostics && (
          <div className="diagnostics-body">
            <InstallBanner
              strings={strings}
              isStandalone={isStandalone}
              canPromptInstall={canPromptInstall}
              onInstall={onInstall}
            />
            <ConfigStatusCard strings={strings} envStatus={envStatus} />
            <OfflineFallback
              strings={strings}
              isOnline={isOnline}
              onRetry={() => {
                onRecheckNetwork();
                if (!navigator.onLine) window.location.reload();
              }}
            />
          </div>
        )}
      </section>
    </div>
  );
}
