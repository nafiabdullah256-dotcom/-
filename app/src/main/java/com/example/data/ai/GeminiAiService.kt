package com.example.data.ai

import android.util.Log
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_OUTPUT_TOKENS = 2048
private const val MAX_HISTORY_TURNS = 12

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiServiceException(
    val kind: AiErrorKind,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

interface AccountingAiService {
    suspend fun streamReply(
        mode: AppMode,
        language: AppLanguage,
        history: List<AiChatMessage>,
        userPrompt: String,
        financialContextBlock: String,
        onChunk: (accumulatedText: String) -> Unit
    ): String
}

/**
 * Classifies exceptions into actionable user-facing categories without exposing secrets.
 */
object AiErrorClassifier {
    fun isTransientServerMessage(rawMessage: String): Boolean {
        val message = rawMessage.lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
    }

    fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            return isTransientServerMessage(e.message.orEmpty())
        }
        return false
    }

    fun classify(e: Throwable): AiErrorKind {
        if (e is AiServiceException) return e.kind
        if (e is TimeoutCancellationException || e is RequestTimeoutException) return AiErrorKind.TIMEOUT
        if (e is QuotaExceededException) return AiErrorKind.QUOTA_EXCEEDED
        val message = e.message.orEmpty().lowercase()
        val className = e::class.java.simpleName.lowercase()
        return when {
            "app check" in message || "appcheck" in message -> AiErrorKind.APP_CHECK
            "unable to resolve host" in message ||
                "unknownhost" in className ||
                "connectexception" in className ||
                "network" in message ||
                "offline" in message ||
                "failed to connect" in message -> AiErrorKind.OFFLINE
            "429" in message || "quota" in message || "resource exhausted" in message || "resource_exhausted" in message -> AiErrorKind.QUOTA_EXCEEDED
            "403" in message || "401" in message || "permission" in message || "unauthenticated" in message -> AiErrorKind.PERMISSION_DENIED
            "timeout" in message || "deadline exceeded" in message -> AiErrorKind.TIMEOUT
            else -> AiErrorKind.GENERIC
        }
    }
}

/**
 * Real Firebase AI Logic implementation using gemini-4-hydrogen (ThinkingLevel.LOW)
 * with automatic split-timeout failover to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 * Zero client-side API keys required.
 */
class FirebaseAccountingAiService : AccountingAiService {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(systemInstructionText)
            }
        )
    }

    // Lazily cached models per mode + language so Firebase.ai is only evaluated on first use.
    private val modelCache = mutableMapOf<Pair<AppMode, AppLanguage>, Pair<GenerativeModel, GenerativeModel>>()

    private fun getModels(mode: AppMode, language: AppLanguage): Pair<GenerativeModel, GenerativeModel> {
        val key = mode to language
        synchronized(modelCache) {
            return modelCache.getOrPut(key) {
                val instruction = AiSystemPrompts.forMode(mode, language)
                val primary = buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, instruction)
                val fallback = buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, instruction)
                primary to fallback
            }
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!AiErrorClassifier.isTransient(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun streamReply(
        mode: AppMode,
        language: AppLanguage,
        history: List<AiChatMessage>,
        userPrompt: String,
        financialContextBlock: String,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val (primaryModel, fallbackModel) = getModels(mode, language)

        val trimmedHistory: List<Content> = history
            .takeLast(MAX_HISTORY_TURNS)
            .filter { it.content.isNotBlank() }
            .map { msg ->
                val role = if (msg.role == AiChatRole.USER) "user" else "model"
                content(role) { text(msg.content) }
            }

        val effectivePrompt = if (financialContextBlock.isNotBlank()) {
            """
            $financialContextBlock

            User question:
            $userPrompt
            """.trimIndent()
        } else {
            userPrompt
        }

        return try {
            val fullText = runWithFallback(primaryModel, fallbackModel) { model ->
                val chat = model.startChat(history = trimmedHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(effectivePrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            if (fullText.isBlank()) {
                throw AiServiceException(
                    kind = AiErrorKind.EMPTY_RESPONSE,
                    message = "Model returned an empty response."
                )
            }
            fullText
        } catch (e: AiServiceException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini request timed out after fallback", e)
            throw AiServiceException(
                kind = AiErrorKind.TIMEOUT,
                message = e.localizedMessage ?: "Request timed out.",
                cause = e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming failed", e)
            throw AiServiceException(
                kind = AiErrorClassifier.classify(e),
                message = e.localizedMessage ?: "AI request failed.",
                cause = e
            )
        }
    }
}
