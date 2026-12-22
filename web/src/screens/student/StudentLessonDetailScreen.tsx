import {
  AlertTriangle,
  ArrowLeft,
  ArrowRight,
  CheckCircle2,
  Clock,
  Copy,
  HelpCircle,
  Sparkles,
} from 'lucide-react';
import {
  getAdjacentLessons,
  getLessonById,
} from '../../data/student/studentCurriculumCatalog';
import { getQuestionsForChapter } from '../../data/student/studentQuizBank';
import { localizeNumber } from '../../domain/currency';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  CURRICULUM_LEVEL_BY_ID,
  DIFFICULTY_TIER_LABELS,
  getLocalizedText,
  type CurriculumLevel,
} from '../../types/student';

import type { AiTopicSeed } from '../../types/ai';

interface StudentLessonDetailScreenProps {
  lessonId: string;
  language: AppLanguage;
  sStrings: StudentStrings;
  completed: boolean;
  guestWriteLocked: boolean;
  onBack: () => void;
  onToggleComplete: (lessonId: string, nextCompleted: boolean) => void;
  onNavigateLesson: (lessonId: string) => void;
  onStartChapterQuiz: (level: CurriculumLevel, lessonId: string) => void;
  onCopyStudyPrompt: (prompt: string) => void;
  onAskAiTutor?: (seed: AiTopicSeed) => void;
}

export function StudentLessonDetailScreen({
  lessonId,
  language,
  sStrings,
  completed,
  guestWriteLocked,
  onBack,
  onToggleComplete,
  onNavigateLesson,
  onStartChapterQuiz,
  onCopyStudyPrompt,
  onAskAiTutor,
}: StudentLessonDetailScreenProps) {
  const lesson = getLessonById(lessonId);
  if (!lesson) {
    return (
      <div className="screen-stack">
        <button type="button" className="btn-secondary btn-sm" onClick={onBack}>
          <ArrowLeft size={16} aria-hidden="true" />
          {sStrings.backLabel}
        </button>
        <section className="card empty-state-card">
          <p className="muted-meta">{sStrings.noLessonsFound}</p>
        </section>
      </div>
    );
  }

  const lvl = CURRICULUM_LEVEL_BY_ID[lesson.level];
  const [prevLesson, nextLesson] = getAdjacentLessons(lesson.id);
  const chapterQuestions = getQuestionsForChapter(lesson.id);

  return (
    <div className="screen-stack">
      <div className="card-header-row">
        <button
          type="button"
          className="btn-secondary btn-sm"
          onClick={onBack}
          data-testid="lesson_back_btn"
        >
          <ArrowLeft size={16} aria-hidden="true" />
          {sStrings.backLabel}
        </button>
        <span className="student-duration-pill">
          <Clock size={13} aria-hidden="true" />
          {localizeNumber(lesson.estimatedMinutes, language)} {sStrings.minReadSuffix}
        </span>
      </div>

      <section className="card compact-card">
        <div className="student-level-top">
          <span className="student-level-pill">
            {getLocalizedText(lvl.title, language)}
          </span>
          <span className="chip-tag">
            {getLocalizedText(DIFFICULTY_TIER_LABELS[lesson.difficulty], language)}
          </span>
        </div>
        <h1 className="screen-title" style={{ marginTop: 10, marginBottom: 6 }}>
          {getLocalizedText(lesson.title, language)}
        </h1>
        <p className="student-lesson-summary">{getLocalizedText(lesson.summary, language)}</p>
      </section>

      <section className="card compact-card">
        <h2 className="card-heading">{sStrings.keyConceptsHeading}</h2>
        <ul className="student-concept-list">
          {lesson.keyConcepts.map((c, idx) => (
            <li key={idx}>{getLocalizedText(c, language)}</li>
          ))}
        </ul>
      </section>

      {lesson.formulaOrRule && (
        <section className="card compact-card student-formula-card">
          <h2 className="card-heading">{sStrings.ruleFormulaHeading}</h2>
          <p className="student-formula-text">
            {getLocalizedText(lesson.formulaOrRule, language)}
          </p>
        </section>
      )}

      <section className="card compact-card">
        <h2 className="card-heading">{sStrings.workedExampleHeading}</h2>
        <p className="student-example-text">
          {getLocalizedText(lesson.workedExample, language)}
        </p>
      </section>

      {lesson.bangladeshNote && (
        <section className="card compact-card student-bd-note">
          <div className="info-card-row">
            <AlertTriangle size={18} aria-hidden="true" />
            <div>
              <p className="feature-link-title">{sStrings.bdDisclaimerTitle}</p>
              <p className="feature-link-sub">
                {getLocalizedText(lesson.bangladeshNote, language)}
              </p>
            </div>
          </div>
        </section>
      )}

      {/* Chapter Quiz Card */}
      <section className="card compact-card">
        <div className="card-header-row">
          <div>
            <h2 className="card-heading" style={{ marginBottom: 2 }}>
              {sStrings.chapterQuizSectionTitle}
            </h2>
            <p className="muted-meta">
              {chapterQuestions.length > 0
                ? `${localizeNumber(chapterQuestions.length, language)} ${language === 'bn' ? 'টি যাচাইকৃত প্রশ্ন' : 'verified question(s)'}`
                : sStrings.chapterQuizNoQuestionsYet}
            </p>
          </div>
          {chapterQuestions.length > 0 && (
            <button
              type="button"
              className="btn-secondary btn-sm"
              onClick={() => onStartChapterQuiz(lesson.level, lesson.id)}
              data-testid="lesson_take_chapter_quiz_btn"
            >
              <HelpCircle size={15} aria-hidden="true" />
              {sStrings.takeChapterQuizLabel}
            </button>
          )}
        </div>
      </section>

      {/* Complete Toggle & Copy Study Prompt */}
      <section className="card compact-card">
        <div className="student-action-row">
          <button
            type="button"
            className={completed ? 'btn-secondary' : 'btn-primary'}
            disabled={guestWriteLocked}
            onClick={() => onToggleComplete(lesson.id, !completed)}
            data-testid="lesson_toggle_complete_btn"
          >
            <CheckCircle2 size={16} aria-hidden="true" />
            {completed ? sStrings.completedLabel : sStrings.markCompleteLabel}
          </button>

          <button
            type="button"
            className="btn-secondary"
            onClick={() => onCopyStudyPrompt(getLocalizedText(lesson.aiTutorPrompt, language))}
            data-testid="lesson_copy_prompt_btn"
          >
            <Copy size={16} aria-hidden="true" />
            {sStrings.copyStudyPromptLabel}
          </button>

          {onAskAiTutor && (
            <button
              type="button"
              className="btn-secondary"
              onClick={() => {
                const title = getLocalizedText(lesson.title, language);
                const levelTitle = getLocalizedText(lvl.title, language);
                onAskAiTutor({
                  label: title,
                  prompt: getLocalizedText(lesson.aiTutorPrompt, language),
                  topicContext: `Level: ${levelTitle}\nLesson: ${title}\nSummary: ${getLocalizedText(lesson.summary, language)}`.slice(
                    0,
                    900
                  ),
                });
              }}
              data-testid="lesson_ask_ai_tutor_btn"
            >
              <Sparkles size={16} aria-hidden="true" />
              {language === 'bn' ? 'AI টিউটরকে জিজ্ঞাসা করুন' : 'Ask AI Tutor'}
            </button>
          )}
        </div>
        <p className="info-footnote" style={{ marginTop: 8 }}>
          {sStrings.studyPromptHint}
        </p>
      </section>

      {/* Prev / Next Navigation */}
      <div className="student-nav-pair">
        <button
          type="button"
          className="btn-secondary"
          disabled={!prevLesson}
          onClick={() => prevLesson && onNavigateLesson(prevLesson.id)}
          data-testid="lesson_prev_btn"
        >
          <ArrowLeft size={16} aria-hidden="true" />
          <span>{sStrings.prevLessonLabel}</span>
        </button>
        <button
          type="button"
          className="btn-secondary"
          disabled={!nextLesson}
          onClick={() => nextLesson && onNavigateLesson(nextLesson.id)}
          data-testid="lesson_next_btn"
        >
          <span>{sStrings.nextLessonLabel}</span>
          <ArrowRight size={16} aria-hidden="true" />
        </button>
      </div>
    </div>
  );
}
