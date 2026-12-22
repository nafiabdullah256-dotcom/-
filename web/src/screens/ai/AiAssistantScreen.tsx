import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertCircle,
  ArrowLeft,
  History,
  Lock,
  Plus,
  RotateCcw,
  Send,
  Sparkles,
  Square,
  Trash2,
} from 'lucide-react';
import { AiContextSelector } from '../../components/ai/AiContextSelector';
import { AiConversationDrawer } from '../../components/ai/AiConversationDrawer';
import { AiFormattedText } from '../../components/ai/AiFormattedText';
import { ConfirmDialog } from '../../components/ui/CommonControls';
import {
  appendAiMessage,
  buildTrimmedApiHistory,
  createConversation,
  deleteConversationSafely,
  deriveConversationTitle,
  getConversationMessages,
  listConversations,
} from '../../data/aiChatRepository';
import { aiErrorMessageFor, classifyAiThrownError } from '../../domain/aiErrorClassifier';
import { buildAiFinancialContext } from '../../domain/aiFinancialContextBuilder';
import { localizeNumber } from '../../domain/currency';
import type { DueOverview } from '../../domain/dueManagementCalculator';
import type { FinancialReportsBundle } from '../../domain/financialReportsCalculator';
import type { InventorySummary } from '../../domain/inventoryCalculator';
import type { PartySummary, PartyViewRecord } from '../../domain/partyBalanceCalculator';
import type { FinancialSummary } from '../../domain/transactionValidator';
import { AI_STRINGS } from '../../i18n/aiStrings';
import type { AppLanguage } from '../../i18n/strings';
import { sendAiChatStream } from '../../services/aiClient';
import { GuestMigrationLockError } from '../../sync/errors';
import type { WorkspaceManager } from '../../sync/workspaceManager';
import {
  AI_LIMITS,
  EMPTY_BUSINESS_CONTEXT_SELECTION,
  type AiBusinessContextSelection,
  type AiErrorKind,
  type AiTopicSeed,
  type LocalAiConversation,
  type LocalAiMessage,
} from '../../types/ai';
import type { AppMode } from '../../types/student';
import type { LocalProduct, LocalTransaction, LocalUserProfile } from '../../types/sync';

export interface AiAssistantScreenProps {
  manager: WorkspaceManager;
  workspaceKey: string;
  mode: AppMode;
  language: AppLanguage;
  isOnline: boolean;
  isAuthenticated: boolean;
  isAccountMismatch: boolean;
  guestWriteLocked: boolean;
  topicSeed: AiTopicSeed | null;
  profile: LocalUserProfile;
  summary: FinancialSummary;
  reportsBundle: FinancialReportsBundle;
  partySummary: PartySummary;
  dueOverview: DueOverview;
  inventorySummary: InventorySummary;
  transactions: readonly LocalTransaction[];
  partyViews: readonly PartyViewRecord[];
  products: readonly LocalProduct[];
  getIdToken: () => Promise<string | null>;
  onSignIn: () => void;
  onClose: () => void;
  onClearTopicSeed: () => void;
  onToast: (message: string, tone?: 'success' | 'error' | 'info') => void;
}

/**
 * Lazy-loaded AI Assistant screen serving both Business Mode and Student Mode.
 * Enforces strict mode isolation, workspace isolation, explicit opt-in Business
 * context sharing (all OFF by default), safe JSX rendering, and server-side proxy calls.
 */
export function AiAssistantScreen({
  manager,
  workspaceKey,
  mode,
  language,
  isOnline,
  isAuthenticated,
  isAccountMismatch,
  guestWriteLocked,
  topicSeed,
  profile,
  summary,
  reportsBundle,
  partySummary,
  dueOverview,
  inventorySummary,
  transactions,
  partyViews,
  products,
  getIdToken,
  onSignIn,
  onClose,
  onClearTopicSeed,
  onToast,
}: AiAssistantScreenProps) {
  const aStrings = AI_STRINGS[language];

  const [conversations, setConversations] = useState<LocalAiConversation[]>([]);
  const [activeConversationId, setActiveConversationId] = useState<string | null>(null);
  const [messages, setMessages] = useState<LocalAiMessage[]>([]);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<LocalAiConversation | null>(null);

  const [contextSelection, setContextSelection] = useState<AiBusinessContextSelection>(
    EMPTY_BUSINESS_CONTEXT_SELECTION
  );
  const [contextPanelExpanded, setContextPanelExpanded] = useState(false);

  const [inputText, setInputText] = useState('');
  const [isSending, setIsSending] = useState(false);
  const [streamingText, setStreamingText] = useState('');
  const [errorKind, setErrorKind] = useState<AiErrorKind>('NONE');
  const [lastFailedPrompt, setLastFailedPrompt] = useState<string | null>(null);

  const abortRef = useRef<AbortController | null>(null);
  const messagesEndRef = useRef<HTMLDivElement | null>(null);
  const scopeTokenRef = useRef<string>(`${workspaceKey}::${mode}`);

  // Reset per-mode/workspace state strictly whenever workspace or mode changes.
  useEffect(() => {
    abortRef.current?.abort();
    abortRef.current = null;
    scopeTokenRef.current = `${workspaceKey}::${mode}`;

    setContextSelection(EMPTY_BUSINESS_CONTEXT_SELECTION);
    setContextPanelExpanded(false);
    setErrorKind('NONE');
    setLastFailedPrompt(null);
    setStreamingText('');
    setIsSending(false);
    setActiveConversationId(null);
    setMessages([]);

    let cancelled = false;
    void listConversations(manager, workspaceKey, mode)
      .then((list) => {
        if (cancelled) return;
        setConversations(list);
      })
      .catch(() => {
        if (cancelled) return;
        setConversations([]);
      });

    return () => {
      cancelled = true;
    };
  }, [manager, workspaceKey, mode]);

  // Reset Business context toggles if account mismatch appears
  useEffect(() => {
    if (isAccountMismatch) {
      setContextSelection(EMPTY_BUSINESS_CONTEXT_SELECTION);
      setContextPanelExpanded(false);
    }
  }, [isAccountMismatch]);

  // Prefill composer when launched from a Student lesson with a topicSeed
  useEffect(() => {
    if (mode === 'student' && topicSeed?.prompt) {
      setInputText((prev) => (prev.trim() ? prev : topicSeed.prompt.slice(0, AI_LIMITS.MAX_PROMPT_CHARS)));
    }
  }, [mode, topicSeed]);

  // Cancel any streaming request on unmount
  useEffect(() => {
    return () => {
      abortRef.current?.abort();
    };
  }, []);

  // Load messages when activeConversationId changes
  useEffect(() => {
    if (!activeConversationId) {
      setMessages([]);
      return;
    }
    let cancelled = false;
    void getConversationMessages(manager, workspaceKey, mode, activeConversationId)
      .then((rows) => {
        if (cancelled) return;
        setMessages(rows);
      })
      .catch(() => {
        if (cancelled) return;
        setMessages([]);
      });
    return () => {
      cancelled = true;
    };
  }, [manager, workspaceKey, mode, activeConversationId]);

  // Auto-scroll to newest content
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [messages.length, streamingText, isSending]);

  // Escape closes drawer first, then AI screen
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (drawerOpen) {
          setDrawerOpen(false);
        } else if (!pendingDelete) {
          onClose();
        }
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [drawerOpen, pendingDelete, onClose]);

  const financialContext = useMemo(
    () =>
      buildAiFinancialContext({
        mode,
        language,
        selection: contextSelection,
        isAccountMismatch,
        isAuthenticated,
        profile,
        summary,
        reportsBundle,
        partySummary,
        dueOverview,
        inventorySummary,
        transactions,
        partyViews,
        products,
      }),
    [
      mode,
      language,
      contextSelection,
      isAccountMismatch,
      isAuthenticated,
      profile,
      summary,
      reportsBundle,
      partySummary,
      dueOverview,
      inventorySummary,
      transactions,
      partyViews,
      products,
    ]
  );

  const handleStop = useCallback(() => {
    abortRef.current?.abort();
    abortRef.current = null;
    setIsSending(false);
    setStreamingText('');
  }, []);

  const handleNewChat = useCallback(() => {
    handleStop();
    setActiveConversationId(null);
    setMessages([]);
    setErrorKind('NONE');
    setLastFailedPrompt(null);
    setStreamingText('');
  }, [handleStop]);

  const handleDeleteConfirmed = useCallback(async () => {
    const target = pendingDelete;
    setPendingDelete(null);
    if (!target) return;

    try {
      const deleted = await deleteConversationSafely(manager, workspaceKey, mode, target.id);
      if (deleted) {
        setConversations((prev) => prev.filter((c) => c.id !== target.id));
        if (activeConversationId === target.id) {
          setActiveConversationId(null);
          setMessages([]);
        }
        onToast(aStrings.clearedToast, 'info');
      }
    } catch (err) {
      if (err instanceof GuestMigrationLockError) {
        onToast(err.message, 'error');
      } else {
        onToast(aStrings.errorGeneric, 'error');
      }
    }
  }, [pendingDelete, manager, workspaceKey, mode, activeConversationId, onToast, aStrings]);

  const sendPrompt = useCallback(
    async (rawPrompt: string, opts?: { isRetry?: boolean }) => {
      const prompt = rawPrompt.trim();
      if (!prompt || isSending) return;
      if (prompt.length > AI_LIMITS.MAX_PROMPT_CHARS) {
        setErrorKind('GENERIC');
        onToast(aStrings.charLimitError, 'error');
        return;
      }

      if (!isOnline) {
        setErrorKind('OFFLINE');
        setLastFailedPrompt(prompt);
        return;
      }

      const activeScopeToken = scopeTokenRef.current;
      setErrorKind('NONE');
      setLastFailedPrompt(null);
      setStreamingText('');

      let convId = activeConversationId;
      let priorHistory = messages;

      // Ensure conversation & persist user message (unless retrying the exact last user turn).
      try {
        if (!guestWriteLocked) {
          if (!convId) {
            const title = deriveConversationTitle(prompt, aStrings.untitledConversation);
            const created = await createConversation(manager, workspaceKey, mode, title);
            if (scopeTokenRef.current !== activeScopeToken) return;
            convId = created.id;
            setActiveConversationId(created.id);
            setConversations((prev) => [created, ...prev]);
          }
          if (!opts?.isRetry) {
            const userMsg = await appendAiMessage(manager, workspaceKey, {
              conversationId: convId,
              mode,
              role: 'USER',
              content: prompt,
              titleIfFirst: prompt,
            });
            if (scopeTokenRef.current !== activeScopeToken) return;
            setMessages((prev) => [...prev, userMsg]);
            setConversations((prev) =>
              prev
                .map((c) => (c.id === convId ? { ...c, updatedAtMillis: userMsg.createdAtMillis } : c))
                .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis)
            );
            setInputText('');
          } else {
            // Avoid duplicating the failed prompt in history sent to Gemini
            const lastMsg = messages[messages.length - 1];
            if (lastMsg && lastMsg.role === 'USER' && lastMsg.content.trim() === prompt) {
              priorHistory = messages.slice(0, -1);
            }
          }
        } else {
          // Guest Write Lock: allow transient clear notice instead of failing silently
          setErrorKind('NONE');
          onToast('Guest workspace is locked during migration.', 'error');
          return;
        }
      } catch (err) {
        if (err instanceof GuestMigrationLockError) {
          onToast(err.message, 'error');
          return;
        }
        setErrorKind('GENERIC');
        setLastFailedPrompt(prompt);
        return;
      }

      const apiHistory = buildTrimmedApiHistory(priorHistory);
      const controller = new AbortController();
      abortRef.current = controller;
      setIsSending(true);

      try {
        const idToken = isAuthenticated ? await getIdToken().catch(() => null) : null;
        if (scopeTokenRef.current !== activeScopeToken || controller.signal.aborted) return;

        const reply = await sendAiChatStream({
          payload: {
            mode,
            language,
            prompt,
            history: apiHistory,
            financialContextBlock:
              mode === 'business' && financialContext.isAllowed
                ? financialContext.promptBlock
                : undefined,
            topicContext: mode === 'student' ? topicSeed?.topicContext : undefined,
          },
          idToken,
          isOnline,
          signal: controller.signal,
          onChunk: (accumulated) => {
            if (scopeTokenRef.current === activeScopeToken) {
              setStreamingText(accumulated);
            }
          },
        });

        if (scopeTokenRef.current !== activeScopeToken || controller.signal.aborted) return;

        if (convId && !guestWriteLocked) {
          const modelMsg = await appendAiMessage(manager, workspaceKey, {
            conversationId: convId,
            mode,
            role: 'MODEL',
            content: reply,
          });
          if (scopeTokenRef.current !== activeScopeToken) return;
          setMessages((prev) => [...prev, modelMsg]);
          setConversations((prev) =>
            prev
              .map((c) => (c.id === convId ? { ...c, updatedAtMillis: modelMsg.createdAtMillis } : c))
              .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis)
          );
        }
        setStreamingText('');
      } catch (err) {
        if (err instanceof DOMException && err.name === 'AbortError') {
          setStreamingText('');
          return;
        }
        if (scopeTokenRef.current !== activeScopeToken) return;
        const kind = classifyAiThrownError(err, isOnline);
        setErrorKind(kind);
        setLastFailedPrompt(prompt);
        setStreamingText('');
      } finally {
        if (abortRef.current === controller) {
          abortRef.current = null;
        }
        if (scopeTokenRef.current === activeScopeToken) {
          setIsSending(false);
        }
      }
    },
    [
      isSending,
      isOnline,
      activeConversationId,
      messages,
      guestWriteLocked,
      manager,
      workspaceKey,
      mode,
      language,
      isAuthenticated,
      getIdToken,
      financialContext,
      topicSeed,
      aStrings.untitledConversation,
      aStrings.charLimitError,
      onToast,
    ]
  );

  const starterPrompts = mode === 'student' ? aStrings.studentPrompts : aStrings.businessPrompts;
  const activeConversation = conversations.find((c) => c.id === activeConversationId) ?? null;
  const overLimit = inputText.length > AI_LIMITS.MAX_PROMPT_CHARS;

  return (
    <div className="ai-overlay" role="dialog" aria-modal="true" data-testid="ai_assistant_screen">
      {/* Top Bar */}
      <header className="ai-header">
        <div className="ai-header-left">
          <button
            type="button"
            className="ai-icon-btn"
            onClick={onClose}
            aria-label={aStrings.backLabel}
            data-testid="ai_back_btn"
          >
            <ArrowLeft size={20} aria-hidden="true" />
          </button>
          <div className="ai-header-titles">
            <div className="ai-title-row">
              <Sparkles size={16} className="ai-title-icon" aria-hidden="true" />
              <h1 className="ai-header-title">
                {mode === 'student' ? aStrings.studentTutorTitle : aStrings.businessAssistantTitle}
              </h1>
            </div>
            <span className={`ai-mode-badge ${mode}`}>
              {mode === 'student' ? aStrings.studentModeBadge : aStrings.businessModeBadge}
            </span>
          </div>
        </div>

        <div className="ai-header-actions">
          <button
            type="button"
            className="ai-icon-btn"
            onClick={() => setDrawerOpen(true)}
            aria-label={aStrings.historyLabel}
            data-testid="ai_history_btn"
          >
            <History size={20} aria-hidden="true" />
          </button>
          <button
            type="button"
            className="ai-icon-btn"
            onClick={handleNewChat}
            aria-label={aStrings.newChatLabel}
            data-testid="ai_new_chat_btn"
          >
            <Plus size={20} aria-hidden="true" />
          </button>
          {activeConversation && (
            <button
              type="button"
              className="ai-icon-btn"
              disabled={guestWriteLocked}
              onClick={() => setPendingDelete(activeConversation)}
              aria-label={aStrings.deleteChatLabel}
              data-testid="ai_delete_active_chat_btn"
            >
              <Trash2 size={18} aria-hidden="true" />
            </button>
          )}
        </div>
      </header>

      {/* Context & Consent Strip */}
      <AiContextSelector
        mode={mode}
        language={language}
        aStrings={aStrings}
        selection={contextSelection}
        isAccountMismatch={isAccountMismatch}
        expanded={contextPanelExpanded}
        topicSeed={topicSeed}
        onToggleExpanded={() => setContextPanelExpanded((prev) => !prev)}
        onChangeSelection={setContextSelection}
        onClearTopicSeed={onClearTopicSeed}
      />

      {/* Scrollable Chat Stream */}
      <div className="ai-messages-scroll" data-testid="ai_messages_scroll">
        {/* Guest Mode Notice */}
        {!isAuthenticated && (
          <div className="ai-notice-card warn" data-testid="ai_guest_notice">
            <Lock size={18} className="ai-notice-icon" aria-hidden="true" />
            <div className="ai-notice-body">
              <p className="ai-notice-title">{aStrings.guestNoticeTitle}</p>
              <p className="ai-notice-text">{aStrings.guestNoticeBody}</p>
              <button
                type="button"
                className="btn-secondary btn-sm ai-notice-action"
                onClick={onSignIn}
                data-testid="ai_guest_signin_btn"
              >
                {aStrings.guestSignInAction}
              </button>
            </div>
          </div>
        )}

        {/* Server Not Configured Notice */}
        {errorKind === 'SERVER_NOT_CONFIGURED' && (
          <div className="ai-notice-card info" data-testid="ai_server_config_notice">
            <AlertCircle size={18} className="ai-notice-icon" aria-hidden="true" />
            <div className="ai-notice-body">
              <p className="ai-notice-title">{aStrings.serverNotConfiguredTitle}</p>
              <p className="ai-notice-text">{aStrings.serverNotConfiguredBody}</p>
            </div>
          </div>
        )}

        {/* Empty State & Starter Prompts */}
        {messages.length === 0 && !isSending && (
          <div className="ai-empty-state" data-testid="ai_empty_state">
            <div className="ai-empty-icon-wrap" aria-hidden="true">
              <Sparkles size={28} />
            </div>
            <h2 className="ai-empty-title">
              {mode === 'student' ? aStrings.studentWelcomeTitle : aStrings.businessWelcomeTitle}
            </h2>
            <p className="ai-empty-body">
              {mode === 'student' ? aStrings.studentWelcomeBody : aStrings.businessWelcomeBody}
            </p>
            <p className="ai-starter-heading">{aStrings.starterPromptsHeading}</p>
            <div className="ai-starter-grid">
              {starterPrompts.map((promptText, idx) => (
                <button
                  key={idx}
                  type="button"
                  className="ai-starter-chip"
                  disabled={guestWriteLocked}
                  onClick={() => void sendPrompt(promptText)}
                  data-testid={`ai_starter_prompt_${idx}`}
                >
                  {promptText}
                </button>
              ))}
            </div>
          </div>
        )}

        {/* Message List */}
        {messages.map((msg, idx) => {
          const isUser = msg.role === 'USER';
          return (
            <div
              key={msg.id ?? `m-${idx}`}
              className={`ai-msg-row ${isUser ? 'user' : 'model'}`}
              data-testid={isUser ? 'ai_msg_user' : 'ai_msg_model'}
            >
              <div className={`ai-bubble ${isUser ? 'user' : 'model'}`}>
                <span className="ai-bubble-role">
                  {isUser ? aStrings.youLabel : aStrings.assistantLabel}
                </span>
                {isUser ? (
                  <p className="ai-user-text">{msg.content}</p>
                ) : (
                  <AiFormattedText text={msg.content} />
                )}
              </div>
            </div>
          );
        })}

        {/* Streaming / Thinking Bubble */}
        {isSending && (
          <div className="ai-msg-row model" data-testid="ai_streaming_bubble">
            <div className="ai-bubble model streaming">
              <span className="ai-bubble-role ai-thinking-row">
                <span className="ai-pulse-dot" aria-hidden="true" />
                {streamingText ? aStrings.streamingLabel : aStrings.thinkingLabel}
              </span>
              {streamingText && <AiFormattedText text={streamingText} />}
            </div>
          </div>
        )}

        {/* Error & Retry Banner */}
        {errorKind !== 'NONE' && errorKind !== 'SERVER_NOT_CONFIGURED' && (
          <div className="ai-error-banner" role="alert" data-testid="ai_error_banner">
            <AlertCircle size={18} aria-hidden="true" />
            <div className="ai-error-content">
              <p className="ai-error-text">{aiErrorMessageFor(errorKind, aStrings)}</p>
              <div className="ai-error-actions">
                {errorKind === 'AUTH_REQUIRED' && (
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    onClick={onSignIn}
                    data-testid="ai_error_signin_btn"
                  >
                    {aStrings.guestSignInAction}
                  </button>
                )}
                {lastFailedPrompt && (
                  <button
                    type="button"
                    className="btn-secondary btn-sm"
                    onClick={() => void sendPrompt(lastFailedPrompt, { isRetry: true })}
                    data-testid="ai_retry_btn"
                  >
                    <RotateCcw size={14} aria-hidden="true" />
                    <span>{aStrings.retryAction}</span>
                  </button>
                )}
              </div>
            </div>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      {/* Composer */}
      <footer className="ai-composer">
        <p className="ai-history-note">{aStrings.historyLimitNote}</p>
        <div className="ai-composer-row">
          <textarea
            className={`ai-input ${overLimit ? 'over-limit' : ''}`}
            rows={1}
            value={inputText}
            onChange={(e) => setInputText(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === 'Enter' && !e.shiftKey) {
                e.preventDefault();
                if (!isSending && inputText.trim() && !overLimit && !guestWriteLocked) {
                  void sendPrompt(inputText);
                }
              }
            }}
            placeholder={
              mode === 'student'
                ? aStrings.inputPlaceholderStudent
                : aStrings.inputPlaceholderBusiness
            }
            aria-label={
              mode === 'student'
                ? aStrings.inputPlaceholderStudent
                : aStrings.inputPlaceholderBusiness
            }
            maxLength={AI_LIMITS.MAX_PROMPT_CHARS + 200}
            disabled={isSending || guestWriteLocked}
            data-testid="ai_prompt_input"
          />
          {isSending ? (
            <button
              type="button"
              className="ai-send-btn stop"
              onClick={handleStop}
              aria-label={aStrings.stopLabel}
              data-testid="ai_stop_btn"
            >
              <Square size={18} aria-hidden="true" />
            </button>
          ) : (
            <button
              type="button"
              className="ai-send-btn"
              disabled={!inputText.trim() || overLimit || guestWriteLocked}
              onClick={() => void sendPrompt(inputText)}
              aria-label={aStrings.sendLabel}
              data-testid="ai_send_btn"
            >
              <Send size={18} aria-hidden="true" />
            </button>
          )}
        </div>
        {(inputText.length > 0 || overLimit) && (
          <p className={`ai-char-counter ${overLimit ? 'error' : ''}`}>
            {overLimit
              ? aStrings.charLimitError
              : `${localizeNumber(inputText.length, language)} / ${localizeNumber(
                  AI_LIMITS.MAX_PROMPT_CHARS,
                  language
                )}`}
          </p>
        )}
      </footer>

      <AiConversationDrawer
        open={drawerOpen}
        language={language}
        aStrings={aStrings}
        conversations={conversations}
        activeConversationId={activeConversationId}
        guestWriteLocked={guestWriteLocked}
        onClose={() => setDrawerOpen(false)}
        onNewChat={handleNewChat}
        onSelectConversation={(id) => {
          handleStop();
          setErrorKind('NONE');
          setLastFailedPrompt(null);
          setActiveConversationId(id);
        }}
        onRequestDelete={(conv) => setPendingDelete(conv)}
      />

      <ConfirmDialog
        open={Boolean(pendingDelete)}
        title={aStrings.deleteConversationTitle}
        body={aStrings.deleteConversationBody}
        confirmLabel={aStrings.deleteConfirmLabel}
        cancelLabel={aStrings.cancelLabel}
        destructive
        onConfirm={() => void handleDeleteConfirmed()}
        onCancel={() => setPendingDelete(null)}
        testId="ai_delete_confirm_dialog"
      />
    </div>
  );
}

export default AiAssistantScreen;
