import { MessageSquare, Plus, Trash2, X } from 'lucide-react';
import type { AiStrings } from '../../i18n/aiStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { LocalAiConversation } from '../../types/ai';

interface AiConversationDrawerProps {
  open: boolean;
  language: AppLanguage;
  aStrings: AiStrings;
  conversations: LocalAiConversation[];
  activeConversationId: string | null;
  guestWriteLocked: boolean;
  onClose: () => void;
  onNewChat: () => void;
  onSelectConversation: (conversationId: string) => void;
  onRequestDelete: (conversation: LocalAiConversation) => void;
}

function formatShortDate(millis: number, language: AppLanguage): string {
  try {
    return new Intl.DateTimeFormat(language === 'bn' ? 'bn-BD' : 'en-GB', {
      day: 'numeric',
      month: 'short',
      hour: '2-digit',
      minute: '2-digit',
    }).format(new Date(millis));
  } catch {
    return '';
  }
}

export function AiConversationDrawer({
  open,
  language,
  aStrings,
  conversations,
  activeConversationId,
  guestWriteLocked,
  onClose,
  onNewChat,
  onSelectConversation,
  onRequestDelete,
}: AiConversationDrawerProps) {
  if (!open) return null;

  return (
    <div
      className="ai-drawer-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={aStrings.conversationsHeading}
      onClick={onClose}
      data-testid="ai_conversation_drawer"
    >
      <div className="ai-drawer-panel" onClick={(e) => e.stopPropagation()}>
        <div className="ai-drawer-header">
          <h2 className="ai-drawer-title">{aStrings.conversationsHeading}</h2>
          <button
            type="button"
            className="ai-icon-btn"
            onClick={onClose}
            aria-label={aStrings.closeLabel}
            data-testid="ai_drawer_close_btn"
          >
            <X size={20} aria-hidden="true" />
          </button>
        </div>

        <div className="ai-drawer-new-wrap">
          <button
            type="button"
            className="btn-primary ai-drawer-new-btn"
            onClick={() => {
              onNewChat();
              onClose();
            }}
            data-testid="ai_drawer_new_chat_btn"
          >
            <Plus size={18} aria-hidden="true" />
            <span>{aStrings.newChatLabel}</span>
          </button>
        </div>

        <div className="ai-drawer-list">
          {conversations.length === 0 ? (
            <p className="ai-drawer-empty">{aStrings.noConversationsYet}</p>
          ) : (
            conversations.map((conv) => {
              const isActive = conv.id === activeConversationId;
              return (
                <div
                  key={conv.id}
                  className={`ai-conv-item ${isActive ? 'active' : ''}`}
                  data-testid={`ai_conv_item_${conv.id}`}
                >
                  <button
                    type="button"
                    className="ai-conv-select-btn"
                    onClick={() => {
                      onSelectConversation(conv.id);
                      onClose();
                    }}
                  >
                    <MessageSquare size={16} className="ai-conv-icon" aria-hidden="true" />
                    <span className="ai-conv-meta">
                      <span className="ai-conv-title">
                        {conv.title || aStrings.untitledConversation}
                      </span>
                      <span className="ai-conv-time">
                        {formatShortDate(conv.updatedAtMillis, language)}
                      </span>
                    </span>
                  </button>
                  <button
                    type="button"
                    className="ai-icon-btn ai-conv-delete-btn"
                    disabled={guestWriteLocked}
                    onClick={() => onRequestDelete(conv)}
                    aria-label={aStrings.deleteChatLabel}
                    data-testid={`ai_conv_delete_${conv.id}`}
                  >
                    <Trash2 size={16} aria-hidden="true" />
                  </button>
                </div>
              );
            })
          )}
        </div>
      </div>
    </div>
  );
}
