import { CheckCircle2, Copy, RotateCcw, XCircle } from 'lucide-react';
import { getLessonById } from '../../data/student/studentCurriculumCatalog';
import { formatDateLabel, localizeNumber } from '../../domain/currency';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  CURRICULUM_LEVELS,
  CURRICULUM_LEVEL_BY_ID,
  QuizPolicy,
  getLocalizedText,
  type CurriculumLevel,
  type QuizAttemptSummary,
  type QuizQuestion,
} from '../../types/student';

export interface QuizAnswerRecord {
  question: QuizQuestion;
  isCorrect: boolean;
  userAnswerText: string;
}

interface QuizResultViewProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  records: QuizAnswerRecord[];
  onRetake: () => void;
  onCopyPrompt: (prompt: string) => void;
  onSwitchToHistory: () => void;
}

export function QuizResultSummaryView({
  language,
  sStrings,
  records,
  onRetake,
  onCopyPrompt,
  onSwitchToHistory,
}: QuizResultViewProps) {
  const total = records.length;
  const correct = records.filter((r) => r.isCorrect).length;
  const incorrect = total - correct;
  const pct = QuizPolicy.scorePercent(correct, total);
  const passed = QuizPolicy.isPassing(pct);
  const wrongRecords = records.filter((r) => !r.isCorrect);

  return (
    <div className="student-stack">
      <section className={`card compact-card student-result-hero ${passed ? 'pass' : 'fail'}`}>
        <div className="student-result-icon">
          {passed ? <CheckCircle2 size={34} aria-hidden="true" /> : <XCircle size={34} aria-hidden="true" />}
        </div>
        <h2 className="card-heading">{sStrings.quizCompleteTitle}</h2>
        <span className={`status-pill ${passed ? 'paid' : 'due'}`} data-testid="quiz_result_status">
          {passed ? sStrings.passStatusLabel : sStrings.failStatusLabel}
        </span>
        <p className="student-score-big" data-testid="quiz_result_percentage">
          {localizeNumber(pct, language)}%
        </p>
        <p className="muted-meta">
          {sStrings.passMarkNotePrefix} {localizeNumber(QuizPolicy.PASS_PERCENTAGE, language)}%
        </p>

        <div className="student-stat-grid">
          <div className="student-stat-chip">
            <span>{sStrings.totalQuestionsLabel}</span>
            <strong>{localizeNumber(total, language)}</strong>
          </div>
          <div className="student-stat-chip">
            <span>{sStrings.correctAnswersLabel}</span>
            <strong className="amt-in">{localizeNumber(correct, language)}</strong>
          </div>
          <div className="student-stat-chip">
            <span>{sStrings.incorrectAnswersLabel}</span>
            <strong className="amt-out">{localizeNumber(incorrect, language)}</strong>
          </div>
          <div className="student-stat-chip">
            <span>{sStrings.obtainedMarksLabel}</span>
            <strong>
              {localizeNumber(correct, language)} / {localizeNumber(total, language)}
            </strong>
          </div>
        </div>

        <div className="student-action-row">
          <button type="button" className="btn-primary" onClick={onRetake} data-testid="quiz_retake_btn">
            <RotateCcw size={16} aria-hidden="true" />
            {sStrings.retakeQuizLabel}
          </button>
          <button type="button" className="btn-secondary" onClick={onSwitchToHistory}>
            {sStrings.tabHistory}
          </button>
        </div>
      </section>

      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.reviewIncorrectHeading}</h3>
        {wrongRecords.length === 0 ? (
          <p className="amt-in" style={{ fontWeight: 600 }}>{sStrings.allCorrectReviewMessage}</p>
        ) : (
          <div className="student-stack">
            {wrongRecords.map(({ question: q, userAnswerText }) => {
              const correctText =
                q.type === 'NUMERICAL'
                  ? `৳ ${localizeNumber(q.expectedNumericalTaka ?? 0, language)}`
                  : q.options && q.correctOptionIndex !== undefined
                  ? getLocalizedText(q.options[q.correctOptionIndex], language)
                  : '—';

              const explainPrompt =
                language === 'bn'
                  ? `"${q.topicLabel.bn}" বিষয়ে এই প্রশ্নের সঠিক সমাধান ধাপে ধাপে বুঝিয়ে দাও: ${q.prompt.bn} (সঠিক উত্তর: ${correctText})`
                  : `Explain this "${q.topicLabel.en}" question step by step: ${q.prompt.en} (Correct answer: ${correctText})`;

              return (
                <article key={q.id} className="student-review-card">
                  <span className="chip-tag">{getLocalizedText(q.topicLabel, language)}</span>
                  <p className="student-review-prompt">{getLocalizedText(q.prompt, language)}</p>
                  <p className="student-review-line">
                    <span className="muted-meta">{sStrings.yourAnswerLabel}: </span>
                    <strong className="amt-out">{userAnswerText || sStrings.notAnsweredLabel}</strong>
                  </p>
                  <p className="student-review-line">
                    <span className="muted-meta">{sStrings.correctAnswerLabel}: </span>
                    <strong className="amt-in">{correctText}</strong>
                  </p>
                  <p className="student-explanation-box">
                    <strong>{sStrings.explanationLabel}: </strong>
                    {getLocalizedText(q.explanation, language)}
                  </p>
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    onClick={() => onCopyPrompt(explainPrompt)}
                  >
                    <Copy size={14} aria-hidden="true" />
                    {sStrings.copyExplainPromptLabel}
                  </button>
                </article>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}

interface QuizHistoryViewProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  attempts: QuizAttemptSummary[];
}

export function QuizHistoryView({ language, sStrings, attempts }: QuizHistoryViewProps) {
  if (attempts.length === 0) {
    return (
      <section className="card empty-state-card">
        <p className="muted-meta">{sStrings.noQuizHistory}</p>
      </section>
    );
  }

  const levelBuckets = new Map<
    string,
    { attempts: number; totalQ: number; correctQ: number }
  >();
  const chapterBuckets = new Map<
    string,
    { attempts: number; totalQ: number; correctQ: number }
  >();

  for (const a of attempts) {
    if (a.levelName && a.levelName in CURRICULUM_LEVEL_BY_ID) {
      const cur = levelBuckets.get(a.levelName) ?? { attempts: 0, totalQ: 0, correctQ: 0 };
      cur.attempts += 1;
      cur.totalQ += a.totalQuestions;
      cur.correctQ += a.correctCount;
      levelBuckets.set(a.levelName, cur);
    }
    if (a.topicId && a.topicId !== 'ALL') {
      const cur = chapterBuckets.get(a.topicId) ?? { attempts: 0, totalQ: 0, correctQ: 0 };
      cur.attempts += 1;
      cur.totalQ += a.totalQuestions;
      cur.correctQ += a.correctCount;
      chapterBuckets.set(a.topicId, cur);
    }
  }

  return (
    <div className="student-stack">
      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.topicPerformanceHeading}</h3>
        <div className="student-stack">
          {CURRICULUM_LEVELS.map((lvl) => {
            const stat = levelBuckets.get(lvl.id);
            if (!stat) return null;
            const acc = QuizPolicy.scorePercent(stat.correctQ, stat.totalQ);
            return (
              <div key={lvl.id} className="student-progress-row">
                <div className="student-kv-row">
                  <span>{getLocalizedText(lvl.title, language)}</span>
                  <strong>{localizeNumber(acc, language)}%</strong>
                </div>
                <div className="student-progress-track">
                  <div className="student-progress-fill" style={{ width: `${acc}%` }} />
                </div>
              </div>
            );
          })}
        </div>
      </section>

      {chapterBuckets.size > 0 && (
        <section className="card compact-card">
          <h3 className="card-heading">{sStrings.chapterPerformanceHeading}</h3>
          <div className="student-kv-list">
            {Array.from(chapterBuckets.entries()).map(([topicId, stat]) => {
              const lesson = getLessonById(topicId);
              const acc = QuizPolicy.scorePercent(stat.correctQ, stat.totalQ);
              return (
                <div key={topicId} className="student-kv-row">
                  <span>{lesson ? getLocalizedText(lesson.title, language) : topicId}</span>
                  <strong>
                    {localizeNumber(acc, language)}% ({localizeNumber(stat.attempts, language)})
                  </strong>
                </div>
              );
            })}
          </div>
        </section>
      )}

      <section className="card compact-card">
        <h3 className="card-heading">{sStrings.recentAttemptsHeading}</h3>
        <div className="student-stack">
          {attempts.map((a) => {
            const lvl = CURRICULUM_LEVEL_BY_ID[a.levelName as CurriculumLevel];
            const lesson = a.topicId !== 'ALL' ? getLessonById(a.topicId) : undefined;
            const passed = QuizPolicy.isPassing(a.scorePercent);
            const title = lesson
              ? getLocalizedText(lesson.title, language)
              : lvl
              ? getLocalizedText(lvl.shortTitle, language)
              : sStrings.allLevelsChip;
            return (
              <div key={a.id} className="student-attempt-row">
                <div>
                  <strong>{title}</strong>
                  <p className="muted-meta">
                    {formatDateLabel(a.completedAtMillis, language)} •{' '}
                    {localizeNumber(a.correctCount, language)}/{localizeNumber(a.totalQuestions, language)}
                  </p>
                </div>
                <span className={`status-pill ${passed ? 'paid' : 'due'}`}>
                  {localizeNumber(a.scorePercent, language)}%
                </span>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
