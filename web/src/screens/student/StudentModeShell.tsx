import { useCallback, useEffect, useState } from 'react';
import {
  clearPracticeEntries,
  deletePracticeEntry,
  loadSamplePracticeCycle,
  markLessonOpened,
  savePracticeEntry,
  saveQuizAttempt,
  setLessonCompleted,
} from '../../data/studentRepository';
import { useStudentWorkspace } from '../../hooks/useStudentWorkspace';
import type { AppLanguage } from '../../i18n/strings';
import { STUDENT_STRINGS } from '../../i18n/studentStrings';
import { GuestMigrationLockError } from '../../sync/errors';
import type { WorkspaceManager } from '../../sync/workspaceManager';
import type { AiTopicSeed } from '../../types/ai';
import type {
  CurriculumLevel,
  DifficultyTier,
  PracticeJournalEntry,
  StudentModuleId,
  StudentNavTab,
  WorkshopTab,
} from '../../types/student';
import { StudentCurriculumScreen } from './StudentCurriculumScreen';
import { StudentDashboardScreen } from './StudentDashboardScreen';
import { StudentLessonDetailScreen } from './StudentLessonDetailScreen';
import { StudentPracticeScreen } from './StudentPracticeScreen';
import { StudentQuizScreen } from './StudentQuizScreen';
import { StudentWorkshopScreen } from './StudentWorkshopScreen';

interface StudentModeShellProps {
  manager: WorkspaceManager;
  workspaceKey: string;
  language: AppLanguage;
  activeTab: StudentNavTab;
  guestWriteLocked: boolean;
  onSelectTab: (tab: StudentNavTab) => void;
  onToast: (message: string, tone?: 'success' | 'error' | 'info') => void;
  onAskAiTutor?: (seed: AiTopicSeed) => void;
}

type StudentSubView =
  | { kind: 'none' }
  | { kind: 'lesson'; lessonId: string }
  | { kind: 'practice' };

/**
 * Lazy-loaded root container for Student Mode inside `/web`.
 * Keeping all 74 lessons, 36 quiz questions, and 7 workshop tools behind this dynamic import
 * avoids bloating the initial Business Mode bundle.
 */
export function StudentModeShell({
  manager,
  workspaceKey,
  language,
  activeTab,
  guestWriteLocked,
  onSelectTab,
  onToast,
  onAskAiTutor,
}: StudentModeShellProps) {
  const sStrings = STUDENT_STRINGS[language];
  const studentState = useStudentWorkspace(manager, workspaceKey);

  const [subView, setSubView] = useState<StudentSubView>({ kind: 'none' });
  const [curriculumLevel, setCurriculumLevel] = useState<CurriculumLevel | null>(null);
  const [curriculumDifficulty, setCurriculumDifficulty] = useState<DifficultyTier | null>(null);
  const [curriculumSearch, setCurriculumSearch] = useState('');
  const [workshopTab, setWorkshopTab] = useState<WorkshopTab>('JOURNAL');
  const [quizLevel, setQuizLevel] = useState<CurriculumLevel | null>(null);
  const [quizChapterId, setQuizChapterId] = useState<string | null>(null);

  // Reset sub-view when switching top-level Student nav tabs
  useEffect(() => {
    setSubView({ kind: 'none' });
  }, [activeTab]);

  // Android hardware back / browser back handling for Student sub-views
  useEffect(() => {
    if (subView.kind === 'none') return;
    window.history.pushState({ hisabStudentSub: subView.kind }, '');
    const handlePop = () => setSubView({ kind: 'none' });
    window.addEventListener('popstate', handlePop);
    return () => window.removeEventListener('popstate', handlePop);
  }, [subView.kind]);

  const handleWriteError = useCallback(
    (err: unknown) => {
      if (err instanceof GuestMigrationLockError) {
        onToast(sStrings.guestLockNotice, 'error');
      } else {
        onToast(err instanceof Error ? err.message : String(err), 'error');
      }
    },
    [onToast, sStrings.guestLockNotice]
  );

  const handleOpenLesson = useCallback(
    (lessonId: string) => {
      setSubView({ kind: 'lesson', lessonId });
      if (!guestWriteLocked) {
        void markLessonOpened(manager, workspaceKey, lessonId).catch(handleWriteError);
      }
    },
    [guestWriteLocked, manager, workspaceKey, handleWriteError]
  );

  const handleToggleComplete = useCallback(
    (lessonId: string, nextCompleted: boolean) => {
      void setLessonCompleted(manager, workspaceKey, lessonId, nextCompleted).catch(handleWriteError);
    },
    [manager, workspaceKey, handleWriteError]
  );

  const handleCopyPrompt = useCallback(
    (prompt: string) => {
      if (navigator.clipboard?.writeText) {
        void navigator.clipboard
          .writeText(prompt)
          .then(() => onToast(sStrings.studyPromptCopiedToast, 'success'))
          .catch(() => onToast(sStrings.studyPromptCopiedToast, 'info'));
      } else {
        onToast(sStrings.studyPromptCopiedToast, 'info');
      }
    },
    [onToast, sStrings.studyPromptCopiedToast]
  );

  const handleModuleClick = useCallback(
    (moduleId: StudentModuleId) => {
      switch (moduleId) {
        case 'DEBIT_CREDIT':
          handleOpenLesson('l1_dr_cr');
          break;
        case 'JOURNAL_ENTRIES':
          setWorkshopTab('JOURNAL');
          onSelectTab('workshop');
          break;
        case 'LEDGER':
          setWorkshopTab('LEDGER');
          onSelectTab('workshop');
          break;
        case 'TRIAL_BALANCE':
          setWorkshopTab('TRIAL_BALANCE');
          onSelectTab('workshop');
          break;
        case 'PRACTICE_EXERCISES':
          setSubView({ kind: 'practice' });
          break;
      }
    },
    [handleOpenLesson, onSelectTab]
  );

  const handleSaveEntry = useCallback(
    async (entry: PracticeJournalEntry) => {
      try {
        await savePracticeEntry(manager, workspaceKey, entry);
      } catch (err) {
        handleWriteError(err);
      }
    },
    [manager, workspaceKey, handleWriteError]
  );

  const handleLoadSampleCycle = useCallback(async () => {
    try {
      await loadSamplePracticeCycle(manager, workspaceKey);
    } catch (err) {
      handleWriteError(err);
    }
  }, [manager, workspaceKey, handleWriteError]);

  const handleDeleteEntry = useCallback(
    async (id: number) => {
      try {
        await deletePracticeEntry(manager, workspaceKey, id);
      } catch (err) {
        handleWriteError(err);
      }
    },
    [manager, workspaceKey, handleWriteError]
  );

  const handleClearEntries = useCallback(async () => {
    try {
      await clearPracticeEntries(manager, workspaceKey);
    } catch (err) {
      handleWriteError(err);
    }
  }, [manager, workspaceKey, handleWriteError]);

  const handleSaveQuizAttempt = useCallback(
    async (params: {
      levelName: string;
      topicId: string;
      difficulty: string;
      totalQuestions: number;
      correctCount: number;
    }) => {
      try {
        await saveQuizAttempt(manager, workspaceKey, params);
      } catch (err) {
        handleWriteError(err);
      }
    },
    [manager, workspaceKey, handleWriteError]
  );

  if (guestWriteLocked) {
    // Notice shown non-blocking above screens; writes are disabled and guarded at repository level
  }

  return (
    <div className="student-mode-root" data-testid="student_mode_root">
      {guestWriteLocked && (
        <div className="student-banner warn" style={{ marginBottom: 12 }}>
          <span>{sStrings.guestLockNotice}</span>
        </div>
      )}

      {subView.kind === 'lesson' ? (
        <StudentLessonDetailScreen
          lessonId={subView.lessonId}
          language={language}
          sStrings={sStrings}
          completed={studentState.progress.completedLessonIds.has(subView.lessonId)}
          guestWriteLocked={guestWriteLocked}
          onBack={() => setSubView({ kind: 'none' })}
          onToggleComplete={handleToggleComplete}
          onNavigateLesson={handleOpenLesson}
          onStartChapterQuiz={(level, lessonId) => {
            setQuizLevel(level);
            setQuizChapterId(lessonId);
            setSubView({ kind: 'none' });
            onSelectTab('quiz');
          }}
          onCopyStudyPrompt={handleCopyPrompt}
          onAskAiTutor={onAskAiTutor}
        />
      ) : subView.kind === 'practice' ? (
        <StudentPracticeScreen
          language={language}
          sStrings={sStrings}
          onBack={() => setSubView({ kind: 'none' })}
          onOpenWorkshop={() => {
            setSubView({ kind: 'none' });
            setWorkshopTab('JOURNAL');
            onSelectTab('workshop');
          }}
          onOpenQuiz={() => {
            setSubView({ kind: 'none' });
            onSelectTab('quiz');
          }}
        />
      ) : activeTab === 'curriculum' ? (
        <StudentCurriculumScreen
          language={language}
          sStrings={sStrings}
          completedLessonIds={studentState.progress.completedLessonIds}
          searchQuery={curriculumSearch}
          activeLevel={curriculumLevel}
          activeDifficulty={curriculumDifficulty}
          onSearchChange={setCurriculumSearch}
          onLevelChange={setCurriculumLevel}
          onDifficultyChange={setCurriculumDifficulty}
          onOpenLesson={handleOpenLesson}
        />
      ) : activeTab === 'workshop' ? (
        <StudentWorkshopScreen
          language={language}
          sStrings={sStrings}
          activeTab={workshopTab}
          entries={studentState.practiceEntries}
          guestWriteLocked={guestWriteLocked}
          onSelectTab={setWorkshopTab}
          onSaveEntry={handleSaveEntry}
          onLoadSampleCycle={handleLoadSampleCycle}
          onDeleteEntry={handleDeleteEntry}
          onClearEntries={handleClearEntries}
        />
      ) : activeTab === 'quiz' ? (
        <StudentQuizScreen
          key={`${quizLevel ?? 'all'}_${quizChapterId ?? 'all'}`}
          language={language}
          sStrings={sStrings}
          attempts={studentState.progress.quizAttempts}
          initialLevel={quizLevel}
          initialChapterId={quizChapterId}
          guestWriteLocked={guestWriteLocked}
          onSaveAttempt={handleSaveQuizAttempt}
          onCopyPrompt={handleCopyPrompt}
          onClearChapterFilter={() => {
            setQuizChapterId(null);
            setQuizLevel(null);
          }}
        />
      ) : (
        <StudentDashboardScreen
          language={language}
          sStrings={sStrings}
          progress={studentState.progress}
          onOpenCurriculum={(lvl) => {
            setCurriculumLevel(lvl);
            onSelectTab('curriculum');
          }}
          onOpenLesson={handleOpenLesson}
          onOpenWorkshop={(tab) => {
            setWorkshopTab(tab);
            onSelectTab('workshop');
          }}
          onOpenQuiz={() => {
            setQuizChapterId(null);
            onSelectTab('quiz');
          }}
          onOpenPractice={() => setSubView({ kind: 'practice' })}
          onModuleClick={handleModuleClick}
        />
      )}
    </div>
  );
}

export default StudentModeShell;
