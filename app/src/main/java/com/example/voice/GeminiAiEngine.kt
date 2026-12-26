package com.example.voice

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TTS_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

data class GeminiAudioResult(
    val bytes: ByteArray,
    val mimeType: String
)

class GeminiAiEngine {

    private fun buildSystemPrompt(assistantName: String, userName: String): Content = content("system") {
        val greetingContext = if (userName.isNotBlank()) "The user's name is $userName." else ""
        text(
            "You are $assistantName, a crisp, intelligent, cinematic J.A.R.V.I.S.-style mobile AI voice companion. " +
                "$greetingContext " +
                "Respond clearly, helpfully, and concisely in a natural conversational tone suitable for both reading and text-to-speech. " +
                "If the user speaks Hinglish or Hindi, mirror that naturally. When returning code, wrap it in standard fenced markdown blocks with the language tag."
        )
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        assistantName: String,
        userName: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemPrompt(assistantName, userName)
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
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
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        prompt: String,
        history: List<Pair<String, String>>,
        assistantName: String,
        userName: String,
        onDelta: (String) -> Unit
    ): String {
        val primary = createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, assistantName, userName)
        val fallback = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, assistantName, userName)
        val chatHistory = history.takeLast(14).map { (role, text) ->
            content(if (role == "USER") "user" else "model") { text(text) }
        }
        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString().also {
                if (it.isBlank()) throw IllegalStateException("Model returned an empty response.")
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeSpeech(
        text: String,
        voiceName: String
    ): Result<GeminiAudioResult> = withContext(Dispatchers.IO) {
        try {
            val cleanText = text
                .replace(Regex("```[\\s\\S]*?```"), " [code block omitted] ")
                .replace(Regex("[*_#`]+"), "")
                .trim()
                .take(1600)
            if (cleanText.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Nothing to speak."))
            }
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName.ifBlank { "Charon" }))
            }
            val ttsModel = Firebase.ai.generativeModel(
                modelName = "gemini-3.1-flash-tts-preview",
                generationConfig = config
            )
            val response = withTimeout(TTS_TIMEOUT_MS) {
                ttsModel.generateContent("Read the following text aloud naturally:\n\n$cleanText")
            }
            val inlinePart = response.candidates.firstOrNull()
                ?.content?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull()
            if (inlinePart != null && inlinePart.inlineData.isNotEmpty()) {
                Result.success(
                    GeminiAudioResult(
                        bytes = inlinePart.inlineData,
                        mimeType = inlinePart.mimeType
                    )
                )
            } else {
                Result.failure(IllegalStateException("Gemini TTS returned no audio payload."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini TTS timed out", e)
            Result.failure(IllegalStateException("Gemini TTS timed out. Please retry."))
        } catch (e: Exception) {
            Log.e(TAG, "Gemini TTS failed", e)
            Result.failure(e)
        }
    }

    fun extractErrorCode(e: Throwable): String {
        val msg = e.message.orEmpty()
        return when {
            "403" in msg || "app check" in msg.lowercase() -> "HTTP_403_APPCHECK"
            "429" in msg || "quota" in msg.lowercase() -> "HTTP_429_QUOTA"
            "503" in msg || "unavailable" in msg.lowercase() -> "HTTP_503_BUSY"
            e is TimeoutCancellationException || "timeout" in msg.lowercase() -> "TIMEOUT"
            else -> "AI_ERROR"
        }
    }
}
