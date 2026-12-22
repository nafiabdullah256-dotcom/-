import type {
  CurriculumLevel,
  DifficultyTier,
  LessonContent,
} from '../../types/student';
import { STUDENT_CURRICULUM_PART_1 } from './studentCurriculumPart1';
import { STUDENT_CURRICULUM_PART_2 } from './studentCurriculumPart2';

/**
 * Unified catalog providing access to all 74 bilingual lessons across 6 progressive levels.
 * Mirrors Android `StudentCurriculumCatalog.kt`.
 */
export const ALL_STUDENT_LESSONS: readonly LessonContent[] = [
  ...STUDENT_CURRICULUM_PART_1,
  ...STUDENT_CURRICULUM_PART_2,
];

const LESSONS_BY_ID = new Map<string, LessonContent>(
  ALL_STUDENT_LESSONS.map((lesson) => [lesson.id, lesson])
);

export const TOTAL_LESSON_COUNT = ALL_STUDENT_LESSONS.length;

export function getLessonById(id: string): LessonContent | undefined {
  return LESSONS_BY_ID.get(id);
}

export function getLessonsForLevel(level: CurriculumLevel): LessonContent[] {
  return ALL_STUDENT_LESSONS.filter((lesson) => lesson.level === level);
}

export function getAdjacentLessons(
  lessonId: string
): [prev: LessonContent | null, next: LessonContent | null] {
  const idx = ALL_STUDENT_LESSONS.findIndex((lesson) => lesson.id === lessonId);
  if (idx === -1) return [null, null];
  const prev = idx > 0 ? ALL_STUDENT_LESSONS[idx - 1] : null;
  const next = idx < ALL_STUDENT_LESSONS.length - 1 ? ALL_STUDENT_LESSONS[idx + 1] : null;
  return [prev, next];
}

export function filterStudentLessons(
  query: string,
  level: CurriculumLevel | null = null,
  difficulty: DifficultyTier | null = null
): LessonContent[] {
  const needle = query.trim().toLowerCase();
  return ALL_STUDENT_LESSONS.filter((lesson) => {
    const matchesLevel = level === null || lesson.level === level;
    const matchesDifficulty = difficulty === null || lesson.difficulty === difficulty;
    const matchesQuery =
      needle.length === 0 ||
      lesson.title.bn.toLowerCase().includes(needle) ||
      lesson.title.en.toLowerCase().includes(needle) ||
      lesson.summary.bn.toLowerCase().includes(needle) ||
      lesson.summary.en.toLowerCase().includes(needle) ||
      lesson.keywords.toLowerCase().includes(needle);
    return matchesLevel && matchesDifficulty && matchesQuery;
  });
}
