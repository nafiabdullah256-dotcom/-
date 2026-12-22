package com.example.data.ai

import com.example.data.local.AiChatDao
import com.example.data.local.AiChatMessageEntity
import com.example.model.AppLanguage
import com.example.model.AppMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Coordinates owner- and mode-scoped persistent chat history in Room with the Gemini AI service.
 */
class AiAssistantRepository(
    private val aiChatDao: AiChatDao,
    private val aiService: AccountingAiService = FirebaseAccountingAiService()
) {
    fun observeMessages(ownerScope: String, mode: AppMode): Flow<List<AiChatMessage>> {
        return aiChatDao.observeMessages(ownerScope, mode.name).map { list ->
            list.map { entity -> entity.toModel() }
        }
    }

    suspend fun getMessages(ownerScope: String, mode: AppMode): List<AiChatMessage> {
        return aiChatDao.getMessages(ownerScope, mode.name).map { it.toModel() }
    }

    suspend fun saveUserMessage(
        ownerScope: String,
        mode: AppMode,
        content: String,
        createdAtMillis: Long = System.currentTimeMillis()
    ): AiChatMessage {
        val trimmed = content.trim()
        val id = aiChatDao.insertMessage(
            AiChatMessageEntity(
                ownerScope = ownerScope,
                mode = mode.name,
                role = AiChatRole.USER.name,
                content = trimmed,
                createdAtMillis = createdAtMillis
            )
        )
        return AiChatMessage(
            id = id,
            ownerScope = ownerScope,
            mode = mode,
            role = AiChatRole.USER,
            content = trimmed,
            createdAtMillis = createdAtMillis
        )
    }

    suspend fun saveModelMessage(
        ownerScope: String,
        mode: AppMode,
        content: String,
        createdAtMillis: Long = System.currentTimeMillis()
    ): AiChatMessage {
        val trimmed = content.trim()
        val id = aiChatDao.insertMessage(
            AiChatMessageEntity(
                ownerScope = ownerScope,
                mode = mode.name,
                role = AiChatRole.MODEL.name,
                content = trimmed,
                createdAtMillis = createdAtMillis
            )
        )
        return AiChatMessage(
            id = id,
            ownerScope = ownerScope,
            mode = mode,
            role = AiChatRole.MODEL,
            content = trimmed,
            createdAtMillis = createdAtMillis
        )
    }

    suspend fun clearConversation(ownerScope: String, mode: AppMode) {
        aiChatDao.clearConversation(ownerScope, mode.name)
    }

    suspend fun generateAndSaveReply(
        ownerScope: String,
        mode: AppMode,
        language: AppLanguage,
        historyBeforePrompt: List<AiChatMessage>,
        userPrompt: String,
        financialContextBlock: String,
        onChunk: (accumulatedText: String) -> Unit
    ): AiChatMessage {
        val replyText = aiService.streamReply(
            mode = mode,
            language = language,
            history = historyBeforePrompt,
            userPrompt = userPrompt,
            financialContextBlock = financialContextBlock,
            onChunk = onChunk
        )
        return saveModelMessage(
            ownerScope = ownerScope,
            mode = mode,
            content = replyText
        )
    }

    private fun AiChatMessageEntity.toModel(): AiChatMessage {
        return AiChatMessage(
            id = id,
            ownerScope = ownerScope,
            mode = if (mode == AppMode.STUDENT.name) AppMode.STUDENT else AppMode.BUSINESS,
            role = AiChatRole.fromStored(role),
            content = content,
            createdAtMillis = createdAtMillis
        )
    }
}
