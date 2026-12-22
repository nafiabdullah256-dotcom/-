import type { HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import type { WorkspaceManager } from '../sync/workspaceManager';
import { getSampleBusinessCycle } from './student/studentAccountsCatalog';
import {
  QuizPolicy,
  type PracticeJournalEntry,
  type PracticeJournalLine,
  type QuizAttemptSummary,
  type StudentProgressSnapshot,
} from '../types/student';

/**
 * Persists Student Mode curriculum progress, quiz history, and practice vouchers in Dexie.
 * Strictly isolated per workspace (`hisab_bondhu_guest` / `hisab_bondhu_u_<uid>`),
 * enforces the Guest Write Lock during migration, and NEVER touches Firestore sync.
 * Mirrors Android `StudentLearningRepository.kt`.
 */

function isGuestKey(workspaceKey: string): boolean {
  return !workspaceKey || workspaceKey === 'guest';
}

function resolveUserUid(workspaceKey: string): string {
  return workspaceKey.startsWith('u:') ? workspaceKey.slice(2) : workspaceKey;
}

async function runStudentWrite<T>(
  manager: WorkspaceManager,
  workspaceKey: string,
  operation: (db: HisabBondhuWorkspaceDb) => Promise<T>
): Promise<T> {
  if (isGuestKey(workspaceKey)) {
    return manager.mutateGuestWorkspace(operation);
  }
  const db = manager.openUserWorkspace(resolveUserUid(workspaceKey));
  return operation(db);
}

function getWorkspaceDb(manager: WorkspaceManager, workspaceKey: string): HisabBondhuWorkspaceDb {
  return isGuestKey(workspaceKey)
    ? manager.openGuestWorkspace()
    : manager.openUserWorkspace(resolveUserUid(workspaceKey));
}

export function encodePracticeLines(lines: PracticeJournalLine[]): string {
  const payload = lines.map((line) => ({
    code: line.accountCode,
    dr: line.debitPaisa,
    cr: line.creditPaisa,
  }));
  return JSON.stringify(payload);
}

export function decodePracticeLines(json: string): PracticeJournalLine[] {
  try {
    const parsed: unknown = JSON.parse(json);
    if (!Array.isArray(parsed)) return [];
    const lines: PracticeJournalLine[] = [];
    for (const item of parsed) {
      if (typeof item !== 'object' || item === null) continue;
      const obj = item as Record<string, unknown>;
      const code = typeof obj.code === 'string' ? obj.code : '';
      const dr = typeof obj.dr === 'number' && Number.isSafeInteger(obj.dr) ? obj.dr : 0;
      const cr = typeof obj.cr === 'number' && Number.isSafeInteger(obj.cr) ? obj.cr : 0;
      lines.push({ accountCode: code, debitPaisa: dr, creditPaisa: cr });
    }
    return lines;
  } catch {
    return [];
  }
}

export interface StudentWorkspaceSnapshot {
  progress: StudentProgressSnapshot;
  practiceEntries: PracticeJournalEntry[];
}

export async function readStudentWorkspaceSnapshot(
  manager: WorkspaceManager,
  workspaceKey: string
): Promise<StudentWorkspaceSnapshot> {
  const db = getWorkspaceDb(manager, workspaceKey);
  const [lessons, attempts, entries] = await Promise.all([
    db.studentLessonProgress.toArray(),
    db.studentQuizAttempts.orderBy('completedAtMillis').reverse().toArray(),
    db.studentPracticeEntries.orderBy('id').toArray(),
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
}

export async function markLessonOpened(
  manager: WorkspaceManager,
  workspaceKey: string,
  lessonId: string,
  now = Date.now()
): Promise<void> {
  await runStudentWrite(manager, workspaceKey, async (db) => {
    const existing = await db.studentLessonProgress.get(lessonId);
    await db.studentLessonProgress.put({
      lessonId,
      completed: existing?.completed ?? false,
      lastOpenedAtMillis: now,
      completedAtMillis: existing?.completedAtMillis ?? 0,
    });
  });
}

export async function setLessonCompleted(
  manager: WorkspaceManager,
  workspaceKey: string,
  lessonId: string,
  completed: boolean,
  now = Date.now()
): Promise<void> {
  await runStudentWrite(manager, workspaceKey, async (db) => {
    const existing = await db.studentLessonProgress.get(lessonId);
    await db.studentLessonProgress.put({
      lessonId,
      completed,
      lastOpenedAtMillis: Math.max(existing?.lastOpenedAtMillis ?? 0, now),
      completedAtMillis: completed ? now : 0,
    });
  });
}

export async function saveQuizAttempt(
  manager: WorkspaceManager,
  workspaceKey: string,
  params: {
    levelName: string;
    topicId: string;
    difficulty: string;
    totalQuestions: number;
    correctCount: number;
    now?: number;
  }
): Promise<number> {
  const { levelName, topicId, difficulty, totalQuestions, correctCount, now = Date.now() } = params;
  const scorePercent = QuizPolicy.scorePercent(correctCount, totalQuestions);
  return runStudentWrite(manager, workspaceKey, async (db) => {
    const id = await db.studentQuizAttempts.add({
      levelName,
      topicId,
      difficulty,
      totalQuestions,
      correctCount,
      scorePercent,
      completedAtMillis: now,
    });
    return id;
  });
}

export async function savePracticeEntry(
  manager: WorkspaceManager,
  workspaceKey: string,
  entry: PracticeJournalEntry
): Promise<number> {
  const totalDebitPaisa = entry.lines.reduce((acc, l) => acc + BigInt(l.debitPaisa), 0n);
  const totalAmountPaisa = Number(totalDebitPaisa);
  if (!Number.isSafeInteger(totalAmountPaisa) || totalAmountPaisa < 0) {
    throw new Error('Practice voucher total must be a non-negative safe integer.');
  }

  return runStudentWrite(manager, workspaceKey, async (db) => {
    const id = await db.studentPracticeEntries.add({
      dateLabel: entry.dateLabel,
      narration: entry.narration,
      entryTag: entry.entryTag,
      linesJson: encodePracticeLines(entry.lines),
      totalAmountPaisa,
      createdAtMillis: entry.createdAtMillis,
    });
    return id;
  });
}

export async function loadSamplePracticeCycle(
  manager: WorkspaceManager,
  workspaceKey: string,
  baseTimeMillis = Date.now()
): Promise<void> {
  const cycle = getSampleBusinessCycle(baseTimeMillis);
  await runStudentWrite(manager, workspaceKey, async (db) => {
    await db.transaction('rw', db.studentPracticeEntries, async () => {
      await db.studentPracticeEntries.clear();
      for (const entry of cycle) {
        const totalDebit = entry.lines.reduce((acc, l) => acc + l.debitPaisa, 0);
        await db.studentPracticeEntries.add({
          dateLabel: entry.dateLabel,
          narration: entry.narration,
          entryTag: entry.entryTag,
          linesJson: encodePracticeLines(entry.lines),
          totalAmountPaisa: totalDebit,
          createdAtMillis: entry.createdAtMillis,
        });
      }
    });
  });
}

export async function deletePracticeEntry(
  manager: WorkspaceManager,
  workspaceKey: string,
  id: number
): Promise<void> {
  await runStudentWrite(manager, workspaceKey, async (db) => {
    await db.studentPracticeEntries.delete(id);
  });
}

export async function clearPracticeEntries(
  manager: WorkspaceManager,
  workspaceKey: string
): Promise<void> {
  await runStudentWrite(manager, workspaceKey, async (db) => {
    await db.studentPracticeEntries.clear();
  });
}
