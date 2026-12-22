import { liveQuery } from 'dexie';
import { useEffect, useMemo, useState } from 'react';
import {
  decodePracticeLines,
  type StudentWorkspaceSnapshot,
} from '../data/studentRepository';
import type { WorkspaceManager } from '../sync/workspaceManager';
import type {
  PracticeJournalEntry,
  QuizAttemptSummary,
  StudentProgressSnapshot,
} from '../types/student';

const EMPTY_PROGRESS: StudentProgressSnapshot = {
  completedLessonIds: new Set<string>(),
  lastOpenedLessonId: null,
  quizAttempts: [],
  practiceEntryCount: 0,
};

export interface StudentWorkspaceState extends StudentWorkspaceSnapshot {
  loaded: boolean;
  error: string | null;
}

/**
 * Subscribes reactively via Dexie `liveQuery` strictly to the 3 local-only Student tables
 * inside the active workspace DB (`hisab_bondhu_guest` or `hisab_bondhu_u_<uid>`).
 * Resets immediately on `workspaceKey` change to avoid any cross-account leakage.
 */
export function useStudentWorkspace(
  manager: WorkspaceManager,
  workspaceKey: string
): StudentWorkspaceState {
  const activeDb = useMemo(() => {
    if (workspaceKey.startsWith('u:')) {
      return manager.openUserWorkspace(workspaceKey.slice(2));
    }
    return manager.openGuestWorkspace();
  }, [manager, workspaceKey]);

  const [state, setState] = useState<StudentWorkspaceState>({
    loaded: false,
    progress: EMPTY_PROGRESS,
    practiceEntries: [],
    error: null,
  });

  useEffect(() => {
    let active = true;
    setState({
      loaded: false,
      progress: EMPTY_PROGRESS,
      practiceEntries: [],
      error: null,
    });

    const observable = liveQuery(async () => {
      const [lessons, attempts, entries] = await Promise.all([
        activeDb.studentLessonProgress.toArray(),
        activeDb.studentQuizAttempts.orderBy('completedAtMillis').reverse().toArray(),
        activeDb.studentPracticeEntries.orderBy('id').toArray(),
      ]);

      const completedLessonIds = new Set<string>();
      let lastOpenedLessonId: string | null = null;
      let lastOpenedAt = 0;

      for (const row of lessons) {
        if (row.completed) completedLessonIds.add(row.lessonId);
        if (row.lastOpenedAtMillis > lastOpenedAt) {
          lastOpenedAt = row.lastOpenedAtMillis;
          lastOpenedLessonId = row.lessonId;
        }
      }

      const quizAttempts: QuizAttemptSummary[] = attempts.map((a) => ({
        id: a.id ?? 0,
        levelName: a.levelName,
        topicId: a.topicId,
        difficulty: a.difficulty,
        totalQuestions: a.totalQuestions,
        correctCount: a.correctCount,
        scorePercent: a.scorePercent,
        completedAtMillis: a.completedAtMillis,
      }));

      const practiceEntries: PracticeJournalEntry[] = entries.map((row) => ({
        id: row.id,
        dateLabel: row.dateLabel,
        narration: row.narration,
        entryTag: row.entryTag,
        lines: decodePracticeLines(row.linesJson),
        createdAtMillis: row.createdAtMillis,
      }));

      return {
        progress: {
          completedLessonIds,
          lastOpenedLessonId,
          quizAttempts,
          practiceEntryCount: practiceEntries.length,
        },
        practiceEntries,
      };
    });

    const sub = observable.subscribe({
      next: (data) => {
        if (!active) return;
        setState({
          loaded: true,
          progress: data.progress,
          practiceEntries: data.practiceEntries,
          error: null,
        });
      },
      error: (err) => {
        if (!active) return;
        setState({
          loaded: true,
          progress: EMPTY_PROGRESS,
          practiceEntries: [],
          error: err instanceof Error ? err.message : String(err),
        });
      },
    });

    return () => {
      active = false;
      sub.unsubscribe();
    };
  }, [activeDb]);

  return state;
}
