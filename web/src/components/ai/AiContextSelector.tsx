import { ChevronDown, ChevronUp, ShieldCheck, ShieldAlert, X, BookOpen } from 'lucide-react';
import { localizeNumber } from '../../domain/currency';
import type { AiStrings } from '../../i18n/aiStrings';
import type { AppLanguage } from '../../i18n/strings';
import {
  countSelectedContextSections,
  type AiBusinessContextSelection,
  type AiTopicSeed,
} from '../../types/ai';
import type { AppMode } from '../../types/student';

interface AiContextSelectorProps {
  mode: AppMode;
  language: AppLanguage;
  aStrings: AiStrings;
  selection: AiBusinessContextSelection;
  isAccountMismatch: boolean;
  expanded: boolean;
  topicSeed: AiTopicSeed | null;
  onToggleExpanded: () => void;
  onChangeSelection: (next: AiBusinessContextSelection) => void;
  onClearTopicSeed: () => void;
}

export function AiContextSelector({
  mode,
  language,
  aStrings,
  selection,
  isAccountMismatch,
  expanded,
  topicSeed,
  onToggleExpanded,
  onChangeSelection,
  onClearTopicSeed,
}: AiContextSelectorProps) {
  if (mode === 'student') {
    return (
      <div className="ai-context-bar" data-testid="ai_student_context_bar">
        <div className="ai-context-strip">
          <span className="ai-context-pill safe">
            <ShieldCheck size={14} aria-hidden="true" />
            <span>{aStrings.studentContextLabel}</span>
          </span>
        </div>
        {topicSeed && (
          <div className="ai-topic-chip" data-testid="ai_topic_seed_chip">
            <BookOpen size={14} aria-hidden="true" />
            <span className="ai-topic-chip-text">
              {aStrings.topicContextPrefix}: {topicSeed.label}
            </span>
            <button
              type="button"
              className="ai-topic-chip-clear"
              onClick={onClearTopicSeed}
              aria-label={aStrings.clearTopicContextLabel}
              data-testid="ai_clear_topic_seed_btn"
            >
              <X size={14} aria-hidden="true" />
            </button>
          </div>
        )}
      </div>
    );
  }

  if (isAccountMismatch) {
    return (
      <div className="ai-context-bar" data-testid="ai_mismatch_context_bar">
        <div className="ai-context-strip">
          <span className="ai-context-pill warn">
            <ShieldAlert size={14} aria-hidden="true" />
            <span>{aStrings.contextBlockedMismatchLabel}</span>
          </span>
        </div>
      </div>
    );
  }

  const selectedCount = countSelectedContextSections(selection);

  const toggleField = (key: keyof AiBusinessContextSelection) => {
    onChangeSelection({
      ...selection,
      [key]: !selection[key],
    });
  };

  const options: Array<{ key: keyof AiBusinessContextSelection; label: string }> = [
    { key: 'overview', label: aStrings.ctxOverviewLabel },
    { key: 'monthlyTrend', label: aStrings.ctxMonthlyTrendLabel },
    { key: 'partiesAndDues', label: aStrings.ctxPartiesAndDuesLabel },
    { key: 'inventory', label: aStrings.ctxInventoryLabel },
    { key: 'categoriesAndRecent', label: aStrings.ctxCategoriesAndRecentLabel },
  ];

  return (
    <div className="ai-context-bar" data-testid="ai_business_context_bar">
      <div className="ai-context-strip">
        <span className={`ai-context-pill ${selectedCount > 0 ? 'active' : 'neutral'}`}>
          <ShieldCheck size={14} aria-hidden="true" />
          <span>
            {selectedCount > 0
              ? `${aStrings.contextSelectedPrefix} (${localizeNumber(selectedCount, language)}/5)`
              : aStrings.contextOffLabel}
          </span>
        </span>
        <button
          type="button"
          className="ai-context-toggle-btn"
          onClick={onToggleExpanded}
          aria-expanded={expanded}
          data-testid="ai_context_toggle_btn"
        >
          <span>{aStrings.contextManageLabel}</span>
          {expanded ? <ChevronUp size={15} aria-hidden="true" /> : <ChevronDown size={15} aria-hidden="true" />}
        </button>
      </div>

      {expanded && (
        <div className="ai-context-panel" data-testid="ai_context_panel">
          <p className="ai-context-panel-title">{aStrings.contextPanelTitle}</p>
          <p className="ai-context-panel-note">{aStrings.contextPanelNote}</p>
          <div className="ai-context-checklist">
            {options.map((opt) => (
              <label key={opt.key} className="ai-context-check-row">
                <input
                  type="checkbox"
                  checked={selection[opt.key]}
                  onChange={() => toggleField(opt.key)}
                  data-testid={`ai_ctx_${opt.key}`}
                />
                <span>{opt.label}</span>
              </label>
            ))}
          </div>
          <p className="ai-readonly-note">{aStrings.readOnlySafetyNote}</p>
        </div>
      )}
    </div>
  );
}
