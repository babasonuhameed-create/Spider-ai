package com.example.voice

import android.util.Log
import com.example.data.VoiceGender
import com.example.data.VoiceProfileSpec
import com.example.data.VoiceProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "ElevenLabsTtsEngine"

class ElevenLabsTtsEngine(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    suspend fun verifyAndFetchVoices(apiKey: String): Result<List<VoiceProfileSpec>> =
        withContext(Dispatchers.IO) {
            val cleaned = apiKey.trim()
            if (cleaned.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Enter your ElevenLabs API key first."))
            }
            try {
                val request = Request.Builder()
                    .url("https://api.elevenlabs.io/v1/voices")
                    .header("xi-api-key", cleaned)
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(formatHttpError(response.code, bodyStr))
                        )
                    }
                    val root = JSONObject(bodyStr)
                    val arr = root.optJSONArray("voices") ?: return@withContext Result.success(emptyList())
                    val voices = mutableListOf<VoiceProfileSpec>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("voice_id")
                        val name = obj.optString("name", "Voice")
                        val labels = obj.optJSONObject("labels")
                        val genderStr = labels?.optString("gender").orEmpty().lowercase()
                        val accent = labels?.optString("accent").orEmpty()
                        val desc = labels?.optString("description").orEmpty()
                        val gender = if (genderStr.contains("female")) VoiceGender.FEMALE else VoiceGender.MALE
                        if (id.isNotBlank()) {
                            voices.add(
                                VoiceProfileSpec(
                                    id = id,
                                    name = name,
                                    hindiName = accent.ifBlank { "EL" },
                                    gender = gender,
                                    tagline = obj.optString("category", "premade").replaceFirstChar { it.uppercase() },
                                    description = desc.ifBlank { "ElevenLabs neural TTS voice" },
                                    supportsLive = false,
                                    supportsTts = true,
                                    provider = VoiceProvider.ELEVENLABS
                                )
                            )
                        }
                    }
                    Result.success(voices)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "ElevenLabs verification failed", e)
                Result.failure(e)
            }
        }

    suspend fun synthesizeSpeech(
        apiKey: String,
        voiceId: String,
        text: String,
        modelId: String = "eleven_multilingual_v2"
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("EL_NOT_READY: Add ElevenLabs API key in Settings."))
        }
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), " [code block omitted] ")
            .replace(Regex("[*_#`]+"), "")
            .trim()
            .take(1800)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Nothing to speak."))
        }
        try {
            val payload = JSONObject().apply {
                put("text", cleanText)
                put("model_id", modelId.ifBlank { "eleven_multilingual_v2" })
                put(
                    "voice_settings",
                    JSONObject().apply {
                        put("stability", 0.5)
                        put("similarity_boost", 0.75)
                    }
                )
            }
            val safeVoiceId = voiceId.ifBlank { "21m00Tcm4TlvDq8ikWAM" }
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$safeVoiceId?output_format=mp3_44100_128")
                .header("xi-api-key", cleanedKey)
                .header("Content-Type", "application/json")
                .header("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(formatHttpError(response.code, err))
                    )
                }
                val bytes = response.body?.bytes()
                if (bytes == null || bytes.isEmpty()) {
                    Result.failure(IllegalStateException("ElevenLabs returned empty audio."))
                } else {
                    Result.success(bytes)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "ElevenLabs synthesis failed", e)
            Result.failure(e)
        }
    }

    private fun formatHttpError(code: Int, rawBody: String): String = when (code) {
        401 -> "HTTP_401: Invalid ElevenLabs API key."
        402 -> "HTTP_402: ElevenLabs quota or billing limit reached."
        429 -> "HTTP_429: ElevenLabs rate limit exceeded. Wait and retry."
        404 -> "HTTP_404: Selected ElevenLabs voice was not found."
        else -> {
            val detail = runCatching {
                JSONObject(rawBody).optJSONObject("detail")?.optString("message")
                    ?: JSONObject(rawBody).optString("detail")
            }.getOrNull().orEmpty()
            "HTTP_$code: ${detail.ifBlank { "ElevenLabs request failed." }}"
        }
    }
}
