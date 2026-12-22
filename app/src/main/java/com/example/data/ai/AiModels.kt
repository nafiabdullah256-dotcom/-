package com.example.data.ai

import com.example.model.AppMode

enum class AiChatRole {
    USER,
    MODEL;

    companion object {
        fun fromStored(value: String?): AiChatRole {
            return if (value.equals("USER", ignoreCase = true)) USER else MODEL
        }
    }
}

enum class AiErrorKind {
    NONE,
    OFFLINE,
    TIMEOUT,
    QUOTA_EXCEEDED,
    APP_CHECK,
    PERMISSION_DENIED,
    EMPTY_RESPONSE,
    GENERIC
}

data class AiChatMessage(
    val id: Long = 0L,
    val ownerScope: String,
    val mode: AppMode,
    val role: AiChatRole,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class AiAssistantUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val inputText: String = "",
    val isLoading: Boolean = false,
    val streamingText: String = "",
    val errorKind: AiErrorKind = AiErrorKind.NONE,
    val errorDetail: String? = null,
    val lastFailedPrompt: String? = null,
    val ownerScope: String = GUEST_OWNER_SCOPE,
    val isReportContextAllowed: Boolean = true,
    val isContextBlockedByMismatch: Boolean = false
) {
    val isBusy: Boolean
        get() = isLoading || streamingText.isNotEmpty()

    companion object {
        const val GUEST_OWNER_SCOPE = "guest"

        fun ownerScopeForUid(uid: String?): String {
            return if (uid.isNullOrBlank()) GUEST_OWNER_SCOPE else "uid:$uid"
        }
    }
}

data class AiFinancialContext(
    val promptBlock: String,
    val isAllowed: Boolean,
    val isBlockedByMismatch: Boolean
)
