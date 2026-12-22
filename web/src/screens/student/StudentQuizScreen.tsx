import { useMemo, useState } from 'react';
import { CheckCircle2, Copy, Lightbulb, Play, XCircle } from 'lucide-react';
import {
  QuizHistoryView,
  QuizResultSummaryView,
  type QuizAnswerRecord,
} from '../../components/student/StudentQuizResultsAndHistory';
import { getLessonById } from '../../data/student/studentCurriculumCatalog';
import {
  filterQuizQuestions,
  selectBalancedQuestions,
} from '../../data/student/studentQuizBank';
import { localizeNumber, normalizeDigits } from '../../domain/currency';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  CURRICULUM_LEVELS,
  DIFFICULTY_TIER_LABELS,
  DIFFICULTY_TIER_ORDER,
  QUIZ_QUESTION_TYPES,
  QUIZ_TYPE_LABELS,
  QuizPolicy,
  getLocalizedText,
  type CurriculumLevel,
  type DifficultyTier,
  type QuizAttemptSummary,
  type QuizQuestion,
  type QuizQuestionType,
} from '../../types/student';

interface StudentQuizScreenProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  attempts: QuizAttemptSummary[];
  initialLevel: CurriculumLevel | null;
  initialChapterId: string | null;
  guestWriteLocked: boolean;
  onSaveAttempt: (params: {
    levelName: string;
    topicId: string;
    difficulty: string;
    totalQuestions: number;
    correctCount: number;
  }) => Promise<void>;
  onCopyPrompt: (prompt: string) => void;
  onClearChapterFilter: () => void;
}

type QuizPhase = 'SETUP' | 'ACTIVE' | 'SUMMARY';

export function StudentQuizScreen({
  language,
  sStrings,
  attempts,
  initialLevel,
  initialChapterId,
  guestWriteLocked,
  onSaveAttempt,
  onCopyPrompt,
  onClearChapterFilter,
}: StudentQuizScreenProps) {
  const [subTab, setSubTab] = useState<'TAKE' | 'HISTORY'>('TAKE');
  const [selectedLevel, setSelectedLevel] = useState<CurriculumLevel | null>(initialLevel);
  const [selectedChapterId, setSelectedChapterId] = useState<string | null>(initialChapterId);
  const [selectedType, setSelectedType] = useState<QuizQuestionType | null>(null);
  const [selectedDifficulty, setSelectedDifficulty] = useState<DifficultyTier | null>(null);
  const [requestedCount, setRequestedCount] = useState<number>(QuizPolicy.DEFAULT_QUESTION_COUNT);

  const [phase, setPhase] = useState<QuizPhase>('SETUP');
  const [sessionQuestions, setSessionQuestions] = useState<QuizQuestion[]>([]);
  const [currentIndex, setCurrentIndex] = useState(0);
  const [selectedOption, setSelectedOption] = useState<number | null>(null);
  const [numericalInput, setNumericalInput] = useState('');
  const [checked, setChecked] = useState(false);
  const [showHint, setShowHint] = useState(false);
  const [records, setRecords] = useState<QuizAnswerRecord[]>([]);

  const pool = useMemo(
    () =>
      filterQuizQuestions({
        level: selectedLevel,
        type: selectedType,
        difficulty: selectedDifficulty,
        chapterId: selectedChapterId,
      }),
    [selectedLevel, selectedType, selectedDifficulty, selectedChapterId]
  );

  const chapterLesson = selectedChapterId ? getLessonById(selectedChapterId) : undefined;
  const activeQuestion = sessionQuestions[currentIndex];
  const lastRecord = checked ? records[records.length - 1] : undefined;

  const startQuiz = () => {
    const selected = selectBalancedQuestions(pool, requestedCount);
    if (selected.length === 0) return;
    setSessionQuestions(selected);
    setCurrentIndex(0);
    setSelectedOption(null);
    setNumericalInput('');
    setChecked(false);
    setShowHint(false);
    setRecords([]);
    setPhase('ACTIVE');
  };

  const handleCheckAnswer = () => {
    if (!activeQuestion || checked) return;
    let isCorrect = false;
    let userAnswerText = '';

    if (activeQuestion.type === 'NUMERICAL') {
      const cleaned = normalizeDigits(numericalInput)
        .replace(/৳/g, '')
        .replace(/,/g, '')
        .replace(/\s+/g, '')
        .trim();
      const parsed = /^-?\d+$/.test(cleaned) ? Number.parseInt(cleaned, 10) : null;
      isCorrect =
        parsed !== null &&
        Number.isSafeInteger(parsed) &&
        parsed === activeQuestion.expectedNumericalTaka;
      userAnswerText = numericalInput.trim();
    } else {
      if (selectedOption === null) return;
      isCorrect = selectedOption === activeQuestion.correctOptionIndex;
      const opt = activeQuestion.options?.[selectedOption];
      userAnswerText = opt ? getLocalizedText(opt, language) : '';
    }

    setRecords((prev) => [...prev, { question: activeQuestion, isCorrect, userAnswerText }]);
    setChecked(true);
  };

  const handleNextOrFinish = async () => {
    if (currentIndex + 1 < sessionQuestions.length) {
      setCurrentIndex((i) => i + 1);
      setSelectedOption(null);
      setNumericalInput('');
      setChecked(false);
      setShowHint(false);
      return;
    }

    const total = records.length;
    const correctCount = records.filter((r) => r.isCorrect).length;
    setPhase('SUMMARY');

    if (!guestWriteLocked && total > 0) {
      await onSaveAttempt({
        levelName: selectedLevel ?? 'ALL',
        topicId: selectedChapterId ?? 'ALL',
        difficulty: selectedDifficulty ?? 'MIXED',
        totalQuestions: total,
        correctCount,
      });
    }
  };

  return (
    <div className="screen-stack">
      <div className="screen-title-row">
        <h1 className="screen-title">{sStrings.quizTitle}</h1>
      </div>

      {/* Sub-tabs */}
      <div className="filter-chip-row">
        <button
          type="button"
          className={`chip-btn ${subTab === 'TAKE' ? 'active' : ''}`}
          onClick={() => setSubTab('TAKE')}
          data-testid="quiz_tab_take"
        >
          {sStrings.tabTakeQuiz}
        </button>
        <button
          type="button"
          className={`chip-btn ${subTab === 'HISTORY' ? 'active' : ''}`}
          onClick={() => setSubTab('HISTORY')}
          data-testid="quiz_tab_history"
        >
          {sStrings.tabHistory}
        </button>
      </div>

      {subTab === 'HISTORY' ? (
        <QuizHistoryView language={language} sStrings={sStrings} attempts={attempts} />
      ) : phase === 'SUMMARY' ? (
        <QuizResultSummaryView
          language={language}
          sStrings={sStrings}
          records={records}
          onRetake={startQuiz}
          onCopyPrompt={onCopyPrompt}
          onSwitchToHistory={() => setSubTab('HISTORY')}
        />
      ) : phase === 'ACTIVE' && activeQuestion ? (
        <section className="card compact-card">
          <div className="card-header-row">
            <span className="student-level-pill">
              {sStrings.questionProgressPrefix} {localizeNumber(currentIndex + 1, language)} /{' '}
              {localizeNumber(sessionQuestions.length, language)}
            </span>
            <span className="chip-tag">
              {getLocalizedText(QUIZ_TYPE_LABELS[activeQuestion.type], language)}
            </span>
          </div>

          <div className="student-progress-track" style={{ marginTop: 8, marginBottom: 14 }}>
            <div
              className="student-progress-fill"
              style={{ width: `${Math.round(((currentIndex + 1) / sessionQuestions.length) * 100)}%` }}
            />
          </div>

          <p className="student-lesson-summary" data-testid="quiz_active_prompt">
            {getLocalizedText(activeQuestion.prompt, language)}
          </p>

          {activeQuestion.type === 'NUMERICAL' ? (
            <div className="form-field" style={{ marginTop: 12 }}>
              <input
                className="text-input"
                value={numericalInput}
                disabled={checked}
                inputMode="numeric"
                placeholder={sStrings.numericalPlaceholder}
                onChange={(e) => setNumericalInput(e.target.value)}
                data-testid="quiz_numerical_input"
              />
            </div>
          ) : (
            <div className="student-option-list">
              {(activeQuestion.options ?? []).map((opt, idx) => {
                let cls = 'student-option-btn';
                if (checked) {
                  if (idx === activeQuestion.correctOptionIndex) cls += ' correct';
                  else if (idx === selectedOption) cls += ' wrong';
                } else if (idx === selectedOption) {
                  cls += ' selected';
                }
                return (
                  <button
                    key={idx}
                    type="button"
                    className={cls}
                    disabled={checked}
                    onClick={() => setSelectedOption(idx)}
                    data-testid={`quiz_option_${idx}`}
                  >
                    {getLocalizedText(opt, language)}
                  </button>
                );
              })}
            </div>
          )}

          {!checked && (
            <div className="student-action-row" style={{ marginTop: 12 }}>
              <button
                type="button"
                className="btn-secondary btn-sm"
                onClick={() => setShowHint((h) => !h)}
              >
                <Lightbulb size={15} aria-hidden="true" />
                {sStrings.hintPrefix}
              </button>
              <button
                type="button"
                className="btn-primary"
                disabled={
                  activeQuestion.type === 'NUMERICAL'
                    ? numericalInput.trim().length === 0
                    : selectedOption === null
                }
                onClick={handleCheckAnswer}
                data-testid="quiz_check_answer_btn"
              >
                {sStrings.checkAnswerLabel}
              </button>
            </div>
          )}

          {showHint && !checked && (
            <p className="student-note-box" style={{ marginTop: 10 }}>
              {getLocalizedText(activeQuestion.hint, language)}
            </p>
          )}

          {checked && lastRecord && (
            <div className="student-stack" style={{ marginTop: 14 }}>
              <div className={`student-banner ${lastRecord.isCorrect ? 'ok' : 'warn'}`}>
                {lastRecord.isCorrect ? (
                  <CheckCircle2 size={16} aria-hidden="true" />
                ) : (
                  <XCircle size={16} aria-hidden="true" />
                )}
                <strong>
                  {lastRecord.isCorrect ? sStrings.correctBadge : sStrings.incorrectBadge}
                </strong>
              </div>

              <p className="student-explanation-box">
                <strong>{sStrings.explanationLabel}: </strong>
                {getLocalizedText(activeQuestion.explanation, language)}
              </p>

              <div className="student-action-row">
                {!lastRecord.isCorrect && (
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    onClick={() =>
                      onCopyPrompt(
                        language === 'bn'
                          ? `"${activeQuestion.topicLabel.bn}" বিষয়ে এই প্রশ্নটি সহজভাবে বুঝিয়ে দাও: ${activeQuestion.prompt.bn}`
                          : `Explain this "${activeQuestion.topicLabel.en}" question simply: ${activeQuestion.prompt.en}`
                      )
                    }
                  >
                    <Copy size={14} aria-hidden="true" />
                    {sStrings.copyExplainPromptLabel}
                  </button>
                )}
                <button
                  type="button"
                  className="btn-primary"
                  onClick={() => void handleNextOrFinish()}
                  data-testid="quiz_next_btn"
                >
                  {currentIndex + 1 < sessionQuestions.length
                    ? sStrings.nextQuestionLabel
                    : sStrings.finishQuizLabel}
                </button>
              </div>
            </div>
          )}
        </section>
      ) : (
        /* SETUP PHASE */
        <section className="card compact-card">
          {selectedChapterId && (
            <div className="student-banner ok" style={{ marginBottom: 12 }}>
              <span>
                {sStrings.chapterQuizModeBanner}:{' '}
                {chapterLesson ? getLocalizedText(chapterLesson.title, language) : selectedChapterId}
              </span>
              <button
                type="button"
                className="btn-secondary btn-sm"
                onClick={() => {
                  setSelectedChapterId(null);
                  onClearChapterFilter();
                }}
              >
                {sStrings.switchToAllQuestionsLabel}
              </button>
            </div>
          )}

          <div className="student-stack">
            <div>
              <span className="form-label">{sStrings.allLevelsChip}</span>
              <div className="filter-chip-row">
                <button
                  type="button"
                  className={`chip-btn ${selectedLevel === null ? 'active' : ''}`}
                  onClick={() => setSelectedLevel(null)}
                >
                  {sStrings.allLevelsChip}
                </button>
                {CURRICULUM_LEVELS.map((lvl) => (
                  <button
                    key={lvl.id}
                    type="button"
                    className={`chip-btn ${selectedLevel === lvl.id ? 'active' : ''}`}
                    onClick={() => setSelectedLevel(lvl.id)}
                  >
                    {getLocalizedText(lvl.shortTitle, language)}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <span className="form-label">{sStrings.allTypesChip}</span>
              <div className="filter-chip-row">
                <button
                  type="button"
                  className={`chip-btn ${selectedType === null ? 'active' : ''}`}
                  onClick={() => setSelectedType(null)}
                >
                  {sStrings.allTypesChip}
                </button>
                {QUIZ_QUESTION_TYPES.map((t) => (
                  <button
                    key={t}
                    type="button"
                    className={`chip-btn ${selectedType === t ? 'active' : ''}`}
                    onClick={() => setSelectedType(t)}
                  >
                    {getLocalizedText(QUIZ_TYPE_LABELS[t], language)}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <span className="form-label">{sStrings.allTiersChip}</span>
              <div className="filter-chip-row">
                <button
                  type="button"
                  className={`chip-btn ${selectedDifficulty === null ? 'active' : ''}`}
                  onClick={() => setSelectedDifficulty(null)}
                >
                  {sStrings.allTiersChip}
                </button>
                {DIFFICULTY_TIER_ORDER.map((tier) => (
                  <button
                    key={tier}
                    type="button"
                    className={`chip-btn ${selectedDifficulty === tier ? 'active' : ''}`}
                    onClick={() => setSelectedDifficulty(tier)}
                  >
                    {getLocalizedText(DIFFICULTY_TIER_LABELS[tier], language)}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <span className="form-label">{sStrings.questionCountHeading}</span>
              <div className="filter-chip-row">
                {QuizPolicy.QUESTION_COUNT_OPTIONS.map((cnt) => (
                  <button
                    key={cnt}
                    type="button"
                    className={`chip-btn ${requestedCount === cnt ? 'active' : ''}`}
                    onClick={() => setRequestedCount(cnt)}
                    data-testid={`quiz_count_${cnt}`}
                  >
                    {localizeNumber(cnt, language)}
                  </button>
                ))}
              </div>
            </div>

            {pool.length > 0 && pool.length < requestedCount && (
              <div className="student-note-box">
                <strong>{sStrings.limitedVerifiedNoticeTitle}: </strong>
                {localizeNumber(pool.length, language)} / {localizeNumber(requestedCount, language)}
              </div>
            )}

            {pool.length === 0 ? (
              <p className="muted-meta">{sStrings.noQuestionsMatchFilter}</p>
            ) : (
              <button
                type="button"
                className="btn-primary"
                onClick={startQuiz}
                data-testid="quiz_start_btn"
              >
                <Play size={16} aria-hidden="true" />
                {sStrings.startQuizLabel} ({localizeNumber(Math.min(pool.length, requestedCount), language)})
              </button>
            )}
          </div>
        </section>
      )}
    </div>
  );
}
