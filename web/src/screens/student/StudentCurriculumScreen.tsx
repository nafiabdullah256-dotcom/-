import { useMemo } from 'react';
import { CheckCircle2, ChevronRight, Clock, Search } from 'lucide-react';
import { filterStudentLessons } from '../../data/student/studentCurriculumCatalog';
import { localizeNumber } from '../../domain/currency';
import type { AppLanguage } from '../../i18n/strings';
import type { StudentStrings } from '../../i18n/studentStrings';
import {
  CURRICULUM_LEVELS,
  CURRICULUM_LEVEL_BY_ID,
  DIFFICULTY_TIER_LABELS,
  DIFFICULTY_TIER_ORDER,
  getLocalizedText,
  type CurriculumLevel,
  type DifficultyTier,
} from '../../types/student';

interface StudentCurriculumScreenProps {
  language: AppLanguage;
  sStrings: StudentStrings;
  completedLessonIds: Set<string>;
  searchQuery: string;
  activeLevel: CurriculumLevel | null;
  activeDifficulty: DifficultyTier | null;
  onSearchChange: (q: string) => void;
  onLevelChange: (level: CurriculumLevel | null) => void;
  onDifficultyChange: (tier: DifficultyTier | null) => void;
  onOpenLesson: (lessonId: string) => void;
}

export function StudentCurriculumScreen({
  language,
  sStrings,
  completedLessonIds,
  searchQuery,
  activeLevel,
  activeDifficulty,
  onSearchChange,
  onLevelChange,
  onDifficultyChange,
  onOpenLesson,
}: StudentCurriculumScreenProps) {
  const lessons = useMemo(
    () => filterStudentLessons(searchQuery, activeLevel, activeDifficulty),
    [searchQuery, activeLevel, activeDifficulty]
  );

  return (
    <div className="screen-stack">
      <div className="screen-title-row">
        <h1 className="screen-title">{sStrings.curriculumCardTitle}</h1>
        <span className="count-badge">{localizeNumber(lessons.length, language)}</span>
      </div>

      {/* Search */}
      <div className="search-input-wrap">
        <Search size={18} className="search-icon" aria-hidden="true" />
        <input
          type="search"
          className="text-input search-input"
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          placeholder={sStrings.searchPlaceholder}
          data-testid="curriculum_search_input"
        />
      </div>

      {/* Level Filter Chips */}
      <div className="filter-chip-row">
        <button
          type="button"
          className={`chip-btn ${activeLevel === null ? 'active' : ''}`}
          onClick={() => onLevelChange(null)}
          data-testid="curriculum_level_all"
        >
          {sStrings.allLevelsChip}
        </button>
        {CURRICULUM_LEVELS.map((lvl) => (
          <button
            key={lvl.id}
            type="button"
            className={`chip-btn ${activeLevel === lvl.id ? 'active' : ''}`}
            onClick={() => onLevelChange(lvl.id)}
            data-testid={`curriculum_level_${lvl.number}`}
          >
            {getLocalizedText(lvl.shortTitle, language)}
          </button>
        ))}
      </div>

      {/* Difficulty Filter Chips */}
      <div className="filter-chip-row">
        <button
          type="button"
          className={`chip-btn ${activeDifficulty === null ? 'active' : ''}`}
          onClick={() => onDifficultyChange(null)}
        >
          {sStrings.allTiersChip}
        </button>
        {DIFFICULTY_TIER_ORDER.map((tier) => (
          <button
            key={tier}
            type="button"
            className={`chip-btn ${activeDifficulty === tier ? 'active' : ''}`}
            onClick={() => onDifficultyChange(tier)}
          >
            {getLocalizedText(DIFFICULTY_TIER_LABELS[tier], language)}
          </button>
        ))}
      </div>

      {/* Lesson List */}
      {lessons.length === 0 ? (
        <section className="card empty-state-card">
          <p className="muted-meta">{sStrings.noLessonsFound}</p>
        </section>
      ) : (
        <div className="student-stack">
          {lessons.map((lesson) => {
            const done = completedLessonIds.has(lesson.id);
            const lvl = CURRICULUM_LEVEL_BY_ID[lesson.level];
            return (
              <button
                key={lesson.id}
                type="button"
                className="feature-link-card"
                onClick={() => onOpenLesson(lesson.id)}
                data-testid={`lesson_row_${lesson.id}`}
              >
                <div className="feature-link-body">
                  <div className="student-level-top">
                    <span className="student-level-pill">
                      {getLocalizedText(lvl.shortTitle, language)}
                    </span>
                    <span className="chip-tag">
                      {getLocalizedText(DIFFICULTY_TIER_LABELS[lesson.difficulty], language)}
                    </span>
                    <span className="student-duration-pill">
                      <Clock size={12} aria-hidden="true" />
                      {localizeNumber(lesson.estimatedMinutes, language)} {sStrings.minReadSuffix}
                    </span>
                    {done && (
                      <span className="student-done-pill">
                        <CheckCircle2 size={13} aria-hidden="true" />
                        {sStrings.completedLabel}
                      </span>
                    )}
                  </div>
                  <p className="feature-link-title" style={{ marginTop: 6 }}>
                    {getLocalizedText(lesson.title, language)}
                  </p>
                  <p className="feature-link-sub">{getLocalizedText(lesson.summary, language)}</p>
                </div>
                <ChevronRight size={18} className="muted-icon" aria-hidden="true" />
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
