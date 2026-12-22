import {
  BookOpenCheck,
  ChevronRight,
  GraduationCap,
  HelpCircle,
  Play,
  Wrench,
} from 'lucide-react';
import {
  TOTAL_LESSON_COUNT,
  getLessonById,
  getLessonsForLevel,
} from '../../data/student/studentCurriculumCatalog';
import { STUDENT_CLASSIC_MODULES } from '../../data/student/studentPracticeSamples';
import { localizeNumber } from '../../domain/currency';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  CURRICULUM_LEVELS,
  DIFFICULTY_TIER_LABELS,
  getAverageQuizScore,
  getCompletionPercent,
  getLocalizedText,
  type CurriculumLevel,
  type StudentModuleId,
  type StudentProgressSnapshot,
  type WorkshopTab,
} from '../../types/student';

interface StudentDashboardScreenProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  progress: StudentProgressSnapshot;
  onOpenCurriculum: (level: CurriculumLevel | null) => void;
  onOpenLesson: (lessonId: string) => void;
  onOpenWorkshop: (tab: WorkshopTab) => void;
  onOpenQuiz: () => void;
  onOpenPractice: () => void;
  onModuleClick: (moduleId: StudentModuleId) => void;
}

export function StudentDashboardScreen({
  language,
  sStrings,
  progress,
  onOpenCurriculum,
  onOpenLesson,
  onOpenWorkshop,
  onOpenQuiz,
  onOpenPractice,
  onModuleClick,
}: StudentDashboardScreenProps) {
  const completedCount = progress.completedLessonIds.size;
  const pct = getCompletionPercent(completedCount, TOTAL_LESSON_COUNT);
  const avgScore = getAverageQuizScore(progress.quizAttempts);
  const resumeLesson = progress.lastOpenedLessonId
    ? getLessonById(progress.lastOpenedLessonId)
    : undefined;

  return (
    <div className="screen-stack">
      {/* Learning Progress Hero */}
      <section className="card student-hero-card">
        <div className="student-hero-top">
          <div className="student-hero-badge">
            <GraduationCap size={22} aria-hidden="true" />
          </div>
          <div className="student-hero-meta">
            <h1 className="screen-title" style={{ margin: 0 }}>
              {language === 'bn' ? 'ছাত্র শিক্ষা কেন্দ্র' : 'Student Learning Hub'}
            </h1>
            <p className="muted-meta">{sStrings.studentSubtitle}</p>
          </div>
          <span className="status-pill paid">{sStrings.localOnlyBadge}</span>
        </div>

        <div className="student-progress-row" style={{ marginTop: 12 }}>
          <div className="student-kv-row">
            <span>
              {localizeNumber(completedCount, language)} /{' '}
              {localizeNumber(TOTAL_LESSON_COUNT, language)}{' '}
              {sStrings.lessonsCompletedSuffix}
            </span>
            <strong>{localizeNumber(pct, language)}%</strong>
          </div>
          <div className="student-progress-track">
            <div className="student-progress-fill" style={{ width: `${pct}%` }} />
          </div>
        </div>

        <div className="student-stat-grid" style={{ marginTop: 12 }}>
          <div className="student-stat-chip">
            <span>{sStrings.quizzesTakenLabel}</span>
            <strong>{localizeNumber(progress.quizAttempts.length, language)}</strong>
          </div>
          <div className="student-stat-chip">
            <span>{sStrings.avgScoreLabel}</span>
            <strong>{localizeNumber(avgScore, language)}%</strong>
          </div>
          <div className="student-stat-chip">
            <span>{sStrings.practiceVouchersLabel}</span>
            <strong>{localizeNumber(progress.practiceEntryCount, language)}</strong>
          </div>
        </div>

        {resumeLesson && (
          <button
            type="button"
            className="btn-primary student-resume-btn"
            onClick={() => onOpenLesson(resumeLesson.id)}
            data-testid="student_resume_lesson_btn"
          >
            <Play size={16} aria-hidden="true" />
            <span>
              {sStrings.resumeLearningLabel}: {getLocalizedText(resumeLesson.title, language)}
            </span>
          </button>
        )}
      </section>

      {/* Primary 3 Action Hub */}
      <div className="student-quick-grid">
        <button
          type="button"
          className="feature-link-card"
          onClick={() => onOpenCurriculum(null)}
          data-testid="student_open_curriculum_btn"
        >
          <div className="feature-link-icon emerald">
            <BookOpenCheck size={20} aria-hidden="true" />
          </div>
          <div className="feature-link-body">
            <p className="feature-link-title">{sStrings.curriculumCardTitle}</p>
            <p className="feature-link-sub">{sStrings.curriculumCardSubtitle}</p>
          </div>
          <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
        </button>

        <button
          type="button"
          className="feature-link-card"
          onClick={() => onOpenWorkshop('JOURNAL')}
          data-testid="student_open_workshop_btn"
        >
          <div className="feature-link-icon teal">
            <Wrench size={20} aria-hidden="true" />
          </div>
          <div className="feature-link-body">
            <p className="feature-link-title">{sStrings.workshopCardTitle}</p>
            <p className="feature-link-sub">{sStrings.workshopCardSubtitle}</p>
          </div>
          <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
        </button>

        <button
          type="button"
          className="feature-link-card"
          onClick={onOpenQuiz}
          data-testid="student_open_quiz_btn"
        >
          <div className="feature-link-icon amber">
            <HelpCircle size={20} aria-hidden="true" />
          </div>
          <div className="feature-link-body">
            <p className="feature-link-title">{sStrings.quizCardTitle}</p>
            <p className="feature-link-sub">{sStrings.quizCardSubtitle}</p>
          </div>
          <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
        </button>
      </div>

      {/* 6 Progressive Curriculum Levels */}
      <section className="screen-section">
        <h2 className="section-heading">{sStrings.levelsHeading}</h2>
        <div className="student-stack">
          {CURRICULUM_LEVELS.map((lvl) => {
            const lessons = getLessonsForLevel(lvl.id);
            const done = lessons.filter((l) => progress.completedLessonIds.has(l.id)).length;
            const lvlPct = getCompletionPercent(done, lessons.length);
            return (
              <button
                key={lvl.id}
                type="button"
                className="card compact-card student-level-card"
                onClick={() => onOpenCurriculum(lvl.id)}
                data-testid={`student_level_card_${lvl.number}`}
              >
                <div className="student-level-top">
                  <span className="student-level-pill">
                    {getLocalizedText(lvl.shortTitle, language)}
                  </span>
                  <span className="chip-tag">
                    {getLocalizedText(DIFFICULTY_TIER_LABELS[lvl.tier], language)}
                  </span>
                </div>
                <p className="feature-link-title" style={{ marginTop: 6 }}>
                  {getLocalizedText(lvl.title, language)}
                </p>
                <p className="feature-link-sub">{getLocalizedText(lvl.subtitle, language)}</p>
                <div className="student-progress-row" style={{ marginTop: 8 }}>
                  <div className="student-kv-row">
                    <span className="muted-meta">
                      {localizeNumber(done, language)}/{localizeNumber(lessons.length, language)}{' '}
                      {sStrings.lessonsShort}
                    </span>
                    <strong>{localizeNumber(lvlPct, language)}%</strong>
                  </div>
                  <div className="student-progress-track">
                    <div className="student-progress-fill" style={{ width: `${lvlPct}%` }} />
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      </section>

      {/* Classic Quick-Reference Modules */}
      <section className="screen-section">
        <div className="card-header-row">
          <h2 className="section-heading" style={{ margin: 0 }}>
            {sStrings.classicModulesHeading}
          </h2>
          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={onOpenPractice}
            data-testid="student_open_practice_btn"
          >
            {sStrings.guidedExercisesTitle}
          </button>
        </div>
        <div className="student-stack">
          {STUDENT_CLASSIC_MODULES.map((mod) => (
            <button
              key={mod.id}
              type="button"
              className="feature-link-card"
              onClick={() => onModuleClick(mod.id)}
              data-testid={`student_module_${mod.id.toLowerCase()}`}
            >
              <div className="feature-link-body">
                <p className="feature-link-title">{getLocalizedText(mod.title, language)}</p>
                <p className="feature-link-sub">{getLocalizedText(mod.subtitle, language)}</p>
                <div className="student-progress-row" style={{ marginTop: 6 }}>
                  <div className="student-kv-row">
                    <span className="muted-meta">
                      {getLocalizedText(mod.lessonCount, language)}
                    </span>
                    <span className="muted-meta">
                      {getLocalizedText(mod.progressPercentLabel, language)}
                    </span>
                  </div>
                  <div className="student-progress-track">
                    <div
                      className="student-progress-fill"
                      style={{ width: `${Math.round(mod.progressFraction * 100)}%` }}
                    />
                  </div>
                </div>
              </div>
              <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
            </button>
          ))}
        </div>
      </section>
    </div>
  );
}
