import { useState } from 'react';
import { ArrowLeft, Eye, EyeOff, HelpCircle, Lightbulb, Wrench } from 'lucide-react';
import { STUDENT_PRACTICE_EXERCISES } from '../../data/student/studentPracticeSamples';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import { getLocalizedText } from '../../types/student';

interface StudentPracticeScreenProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  onBack: () => void;
  onOpenWorkshop: () => void;
  onOpenQuiz: () => void;
}

export function StudentPracticeScreen({
  language,
  sStrings,
  onBack,
  onOpenWorkshop,
  onOpenQuiz,
}: StudentPracticeScreenProps) {
  const [revealedIds, setRevealedIds] = useState<Set<string>>(() => new Set());

  const toggleAnswer = (id: string) => {
    setRevealedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        next.add(id);
      }
      return next;
    });
  };

  return (
    <div className="screen-stack">
      <div className="card-header-row">
        <button type="button" className="btn-secondary btn-sm" onClick={onBack}>
          <ArrowLeft size={16} aria-hidden="true" />
          {sStrings.backLabel}
        </button>
        <span className="status-pill paid">{sStrings.textbookExampleBadge}</span>
      </div>

      <div>
        <h1 className="screen-title" style={{ marginBottom: 4 }}>
          {sStrings.practiceScreenTitle}
        </h1>
        <p className="muted-meta">{sStrings.practiceScreenSubtitle}</p>
      </div>

      <div className="student-action-row">
        <button type="button" className="btn-secondary" onClick={onOpenQuiz}>
          <HelpCircle size={16} aria-hidden="true" />
          {sStrings.quizCardTitle}
        </button>
        <button type="button" className="btn-secondary" onClick={onOpenWorkshop}>
          <Wrench size={16} aria-hidden="true" />
          {sStrings.workshopCardTitle}
        </button>
      </div>

      <div className="student-stack">
        {STUDENT_PRACTICE_EXERCISES.map((ex) => {
          const isRevealed = revealedIds.has(ex.id);
          return (
            <article key={ex.id} className="card compact-card" data-testid={`practice_card_${ex.id}`}>
              <div className="student-level-top">
                <span className="student-level-pill">
                  {getLocalizedText(ex.topicTag, language)}
                </span>
                <span className="chip-tag">
                  {getLocalizedText(ex.difficulty, language)}
                </span>
              </div>

              <p className="student-lesson-summary" style={{ marginTop: 10 }}>
                {getLocalizedText(ex.question, language)}
              </p>

              <div className="student-hint-row">
                <Lightbulb size={16} aria-hidden="true" />
                <span>
                  {sStrings.hintPrefix} {getLocalizedText(ex.hint, language)}
                </span>
              </div>

              <button
                type="button"
                className={isRevealed ? 'btn-secondary btn-sm' : 'btn-primary btn-sm'}
                onClick={() => toggleAnswer(ex.id)}
                data-testid={`toggle_answer_${ex.id}`}
              >
                {isRevealed ? (
                  <EyeOff size={15} aria-hidden="true" />
                ) : (
                  <Eye size={15} aria-hidden="true" />
                )}
                {isRevealed ? sStrings.hideAnswerLabel : sStrings.showAnswerLabel}
              </button>

              {isRevealed && (
                <div className="student-solution-box">
                  <strong>{getLocalizedText(ex.solutionTitle, language)}</strong>
                  <p className="student-example-text" style={{ marginTop: 6 }}>
                    {getLocalizedText(ex.solutionDetail, language)}
                  </p>
                </div>
              )}
            </article>
          );
        })}
      </div>
    </div>
  );
}
