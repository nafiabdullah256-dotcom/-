import { describe, expect, it } from 'vitest';
import {
  ALL_STUDENT_LESSONS,
  TOTAL_LESSON_COUNT,
  filterStudentLessons,
  getAdjacentLessons,
  getLessonById,
  getLessonsForLevel,
} from '../../../src/data/student/studentCurriculumCatalog';
import {
  ALL_QUIZ_QUESTIONS,
  filterQuizQuestions,
  getQuestionsForChapter,
  getQuizQuestionById,
  selectBalancedQuestions,
} from '../../../src/data/student/studentQuizBank';
import {
  STUDENT_WORKSHOP_ACCOUNTS,
  getSampleBusinessCycle,
  getSampleInventoryEvents,
} from '../../../src/data/student/studentAccountsCatalog';
import {
  STUDENT_CLASSIC_MODULES,
  STUDENT_PRACTICE_EXERCISES,
} from '../../../src/data/student/studentPracticeSamples';
import {
  CURRICULUM_LEVELS,
  QuizPolicy,
  WORKSHOP_TABS,
} from '../../../src/types/student';

describe('Student Mode static catalogs & QuizPolicy parity', () => {
  it('preserves all 74 lessons across 6 levels with unique IDs and bilingual content', () => {
    expect(CURRICULUM_LEVELS).toHaveLength(6);
    expect(TOTAL_LESSON_COUNT).toBe(74);
    expect(ALL_STUDENT_LESSONS).toHaveLength(74);

    const ids = new Set(ALL_STUDENT_LESSONS.map((l) => l.id));
    expect(ids.size).toBe(74);

    for (const lesson of ALL_STUDENT_LESSONS) {
      expect(lesson.title.bn.trim().length).toBeGreaterThan(0);
      expect(lesson.title.en.trim().length).toBeGreaterThan(0);
      expect(lesson.summary.bn.trim().length).toBeGreaterThan(0);
      expect(lesson.summary.en.trim().length).toBeGreaterThan(0);
      expect(lesson.estimatedMinutes).toBeGreaterThan(0);
    }

    let levelSum = 0;
    for (const lvl of CURRICULUM_LEVELS) {
      const count = getLessonsForLevel(lvl.id).length;
      expect(count).toBeGreaterThan(0);
      levelSum += count;
    }
    expect(levelSum).toBe(74);

    const [prevFirst, nextFirst] = getAdjacentLessons(ALL_STUDENT_LESSONS[0].id);
    expect(prevFirst).toBeNull();
    expect(nextFirst?.id).toBe(ALL_STUDENT_LESSONS[1].id);
    expect(getLessonById('l1_equation')).toBeDefined();
    expect(getLessonById('l2_outstanding')?.workedExample.bn.length).toBeGreaterThan(0);
    expect(getLessonById('l6_manufacturing')?.keyConcepts[0]?.bn).toContain('ব্যবহৃত কাঁচামাল');
  });

  it('filters lessons accurately by search query, level, and difficulty', () => {
    const l1 = filterStudentLessons('', 'LEVEL_1_FUNDAMENTALS', null);
    expect(l1.length).toBe(getLessonsForLevel('LEVEL_1_FUNDAMENTALS').length);

    const fifo = filterStudentLessons('FIFO');
    expect(fifo.length).toBeGreaterThan(0);

    const beginner = filterStudentLessons('', null, 'BEGINNER');
    expect(beginner.every((l) => l.difficulty === 'BEGINNER')).toBe(true);
  });

  it('preserves all 25 workshop accounts, 7 workshop tabs, 5 classic modules, 3 exercises, and sample datasets', () => {
    expect(STUDENT_WORKSHOP_ACCOUNTS).toHaveLength(25);
    expect(new Set(STUDENT_WORKSHOP_ACCOUNTS.map((a) => a.code)).size).toBe(25);
    expect(WORKSHOP_TABS).toHaveLength(7);
    expect(STUDENT_CLASSIC_MODULES).toHaveLength(5);
    expect(STUDENT_PRACTICE_EXERCISES).toHaveLength(3);
    expect(getSampleBusinessCycle(0)).toHaveLength(8);
    expect(getSampleInventoryEvents()).toHaveLength(5);
  });

  it('preserves all 36 verified quiz questions with exact Android distribution', () => {
    expect(ALL_QUIZ_QUESTIONS).toHaveLength(36);
    expect(new Set(ALL_QUIZ_QUESTIONS.map((q) => q.id)).size).toBe(36);

    for (const lvl of CURRICULUM_LEVELS) {
      const count = ALL_QUIZ_QUESTIONS.filter((q) => q.level === lvl.id).length;
      expect(count).toBe(6);
    }

    expect(ALL_QUIZ_QUESTIONS.filter((q) => q.difficulty === 'BEGINNER')).toHaveLength(9);
    expect(ALL_QUIZ_QUESTIONS.filter((q) => q.difficulty === 'INTERMEDIATE')).toHaveLength(16);
    expect(ALL_QUIZ_QUESTIONS.filter((q) => q.difficulty === 'ADVANCED')).toHaveLength(11);

    for (const q of ALL_QUIZ_QUESTIONS) {
      if (q.type === 'NUMERICAL') {
        expect(Number.isSafeInteger(q.expectedNumericalTaka)).toBe(true);
      } else {
        expect(q.options && q.options.length >= 2).toBe(true);
        expect(
          typeof q.correctOptionIndex === 'number' &&
            q.correctOptionIndex >= 0 &&
            q.correctOptionIndex < (q.options?.length ?? 0)
        ).toBe(true);
      }
      expect(getQuizQuestionById(q.id)).toBeDefined();
    }
  });

  it('enforces QuizPolicy rules, strict chapter filtering, and round-robin difficulty balancing', () => {
    expect(QuizPolicy.PASS_PERCENTAGE).toBe(70);
    expect(QuizPolicy.QUESTION_COUNT_OPTIONS).toEqual([10, 20, 30, 40, 50]);
    expect(QuizPolicy.DEFAULT_QUESTION_COUNT).toBe(10);
    expect(QuizPolicy.scorePercent(7, 10)).toBe(70);
    expect(QuizPolicy.isPassing(70)).toBe(true);
    expect(QuizPolicy.isPassing(69)).toBe(false);
    expect(QuizPolicy.scorePercent(0, 0)).toBe(0);

    // Exact chapter filtering never mixes unrelated chapters
    const eqQuestions = getQuestionsForChapter('l1_equation');
    expect(eqQuestions.length).toBeGreaterThan(0);
    expect(eqQuestions.every((q) => q.topicId === 'l1_equation')).toBe(true);
    expect(getQuestionsForChapter('nonexistent_lesson')).toEqual([]);

    // Round-robin picks across all 3 difficulty tiers
    const selected = selectBalancedQuestions(ALL_QUIZ_QUESTIONS, 9);
    expect(selected).toHaveLength(9);
    expect(selected.filter((q) => q.difficulty === 'BEGINNER')).toHaveLength(3);
    expect(selected.filter((q) => q.difficulty === 'INTERMEDIATE')).toHaveLength(3);
    expect(selected.filter((q) => q.difficulty === 'ADVANCED')).toHaveLength(3);

    const combined = filterQuizQuestions({ level: 'LEVEL_1_FUNDAMENTALS', difficulty: 'BEGINNER' });
    expect(combined.every((q) => q.level === 'LEVEL_1_FUNDAMENTALS' && q.difficulty === 'BEGINNER')).toBe(true);
  });
});
