package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

private const val TAG = "GrokRealtimeEngine"
private const val SAMPLE_RATE = 24000

/**
 * xAI Grok Realtime Speech-to-Speech WebSocket client (`wss://api.x.ai/v1/realtime?model=grok-voice-latest`).
 * Streams PCM16 24kHz microphone audio up and plays streamed PCM16 audio deltas down.
 */
class GrokRealtimeEngine(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
) {
    private var webSocket: WebSocket? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var recordThread: Thread? = null
    private val active = AtomicBoolean(false)

    suspend fun verifyConnection(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Enter your xAI Grok API key first."))
        }
        val resultDeferred = CompletableDeferred<Result<String>>()
        val req = Request.Builder()
            .url("wss://api.x.ai/v1/realtime?model=grok-voice-latest")
            .header("Authorization", "Bearer $cleaned")
            .build()

        val ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.close(1000, "Verified")
                resultDeferred.complete(Result.success("Grok Realtime S2S connected (grok-voice-latest)."))
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val code = response?.code
                val msg = when (code) {
                    401 -> "HTTP_401: Invalid xAI Grok API key."
                    403 -> "HTTP_403: xAI Grok Realtime access denied."
                    429 -> "HTTP_429: Grok rate limit exceeded."
                    else -> t.localizedMessage ?: "Unable to connect to Grok Realtime."
                }
                resultDeferred.complete(Result.failure(IllegalStateException(msg)))
            }
        })

        return@withContext try {
            withTimeout(12_000L) { resultDeferred.await() }
        } catch (e: Exception) {
            ws.cancel()
            Result.failure(IllegalStateException("Grok verification timed out."))
        }
    }

    @SuppressLint("MissingPermission")
    fun startSession(
        apiKey: String,
        voiceName: String,
        assistantName: String,
        userName: String,
        volume: Float,
        onConnected: () -> Unit,
        onSpeakingChanged: (Boolean) -> Unit,
        onTranscript: (role: String, text: String) -> Unit,
        onLevel: (Float) -> Unit,
        onError: (String) -> Unit,
        onClosed: () -> Unit
    ) {
        stopSession()
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            onError("GROK_NOT_READY: Add xAI Grok API key in Settings -> Voice & Audio.")
            return
        }
        active.set(true)

        val minBufOut = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4800)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufOut * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track.setVolume(volume.coerceIn(0f, 1f))
        track.play()
        audioTrack = track

        val req = Request.Builder()
            .url("wss://api.x.ai/v1/realtime?model=grok-voice-latest")
            .header("Authorization", "Bearer $cleaned")
            .build()

        val assistantTranscript = StringBuilder()

        webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val userCtx = if (userName.isNotBlank()) "The user is $userName." else ""
                val sessionUpdate = JSONObject().apply {
                    put("type", "session.update")
                    put(
                        "session",
                        JSONObject().apply {
                            put(
                                "instructions",
                                "You are $assistantName, a crisp cinematic voice AI companion. $userCtx Keep replies natural and concise."
                            )
                            put("voice", voiceName.ifBlank { "Ara" })
                            put("turn_detection", JSONObject().put("type", "server_vad"))
                            put(
                                "audio",
                                JSONObject().apply {
                                    put(
                                        "input",
                                        JSONObject().put(
                                            "format",
                                            JSONObject().put("type", "audio/pcm").put("rate", SAMPLE_RATE)
                                        )
                                    )
                                    put(
                                        "output",
                                        JSONObject().put(
                                            "format",
                                            JSONObject().put("type", "audio/pcm").put("rate", SAMPLE_RATE)
                                        )
                                    )
                                }
                            )
                        }
                    )
                }
                ws.send(sessionUpdate.toString())
                onConnected()
                startMicCapture(ws, onLevel, onError)
            }

            override fun onMessage(ws: WebSocket, text: String) {
                runCatching {
                    val event = JSONObject(text)
                    when (event.optString("type")) {
                        "response.output_audio.delta", "response.audio.delta" -> {
                            val b64 = event.optString("delta")
                            if (b64.isNotEmpty()) {
                                onSpeakingChanged(true)
                                val pcm = Base64.decode(b64, Base64.DEFAULT)
                                audioTrack?.write(pcm, 0, pcm.size)
                                onLevel(computePcmLevel(pcm))
                            }
                        }
                        "response.output_audio_transcript.delta", "response.audio_transcript.delta" -> {
                            assistantTranscript.append(event.optString("delta"))
                        }
                        "response.output_audio.done", "response.audio.done", "response.done" -> {
                            onSpeakingChanged(false)
                            val finalText = assistantTranscript.toString().trim()
                            if (finalText.isNotEmpty()) {
                                onTranscript("ASSISTANT", finalText)
                                assistantTranscript.clear()
                            }
                        }
                        "conversation.item.input_audio_transcription.completed" -> {
                            val userText = event.optString("transcript").trim()
                            if (userText.isNotEmpty()) onTranscript("USER", userText)
                        }
                        "error" -> {
                            val errMsg = event.optJSONObject("error")?.optString("message")
                                ?: "Grok Realtime session error."
                            onError(errMsg)
                        }
                    }
                }.onFailure { Log.w(TAG, "Failed parsing Grok event", it) }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                if (active.get()) {
                    val code = response?.code
                    val msg = if (code == 401) "HTTP_401: Invalid xAI Grok API key."
                    else t.localizedMessage ?: "Grok Realtime disconnected."
                    onError(msg)
                }
                stopSession()
                onClosed()
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                stopSession()
                onClosed()
            }
        })
    }

    @SuppressLint("MissingPermission")
    private fun startMicCapture(
        ws: WebSocket,
        onLevel: (Float) -> Unit,
        onError: (String) -> Unit
    ) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            onError("Microphone unavailable for Grok S2S: ${e.localizedMessage}")
            return
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Unable to initialize microphone recorder.")
            return
        }
        audioRecord = recorder
        recorder.startRecording()

        recordThread = Thread {
            val buffer = ByteArray(2400)
            while (active.get()) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    val chunk = if (read == buffer.size) buffer else buffer.copyOf(read)
                    val b64 = Base64.encodeToString(chunk, Base64.NO_WRAP)
                    val evt = JSONObject().apply {
                        put("type", "input_audio_buffer.append")
                        put("audio", b64)
                    }
                    ws.send(evt.toString())
                    onLevel(computePcmLevel(chunk))
                }
            }
        }.apply {
            name = "GrokMicStream"
            start()
        }
    }

    fun setVolume(volume: Float) {
        runCatching { audioTrack?.setVolume(volume.coerceIn(0f, 1f)) }
    }

    fun stopSession() {
        active.set(false)
        runCatching { recordThread?.interrupt() }
        recordThread = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        runCatching { webSocket?.close(1000, "Session ended") }
        webSocket = null
    }

    private fun computePcmLevel(pcm: ByteArray): Float {
        if (pcm.size < 2) return 0f
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < pcm.size) {
            val lo = pcm[i].toInt() and 0xFF
            val hi = pcm[i + 1].toInt()
            val sample = (hi shl 8) or lo
            sum += sample.toDouble() * sample.toDouble()
            count++
            i += 2
        }
        if (count == 0) return 0f
        val rms = sqrt(sum / count) / 32768.0
        return (rms * 5.0).toFloat().coerceIn(0f, 1f)
    }
}
