package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "SpiderAudioPlayer"

class SpiderAudioPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var tempAudioFile: File? = null
    private var gain: Float = 0.9f
    private var muted: Boolean = false

    fun setVolume(volume: Float, isMuted: Boolean) {
        gain = volume.coerceIn(0f, 1f)
        muted = isMuted
        val level = if (muted) 0f else gain
        runCatching { player?.setVolume(level, level) }
    }

    suspend fun playAudio(
        bytes: ByteArray,
        mimeType: String,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        val normalized = mimeType.lowercase()
        val isRawPcm = normalized.contains("pcm") || normalized.contains("l16")
        val playableBytes = if (isRawPcm && !hasWavSignature(bytes)) {
            encodePcmAsWave(bytes, extractRate(normalized) ?: 24000)
        } else {
            bytes
        }
        val suffix = when {
            isRawPcm || normalized.contains("wav") -> ".wav"
            normalized.contains("ogg") -> ".ogg"
            else -> ".mp3"
        }

        val audioFile = try {
            withContext(Dispatchers.IO) {
                File.createTempFile("spider_voice_", suffix, context.cacheDir).also { file ->
                    file.writeBytes(playableBytes)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to buffer voice audio", e)
            onError(e.localizedMessage ?: "Unable to prepare audio.")
            return
        }

        tempAudioFile = audioFile
        withContext(Dispatchers.Main) {
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mp.setDataSource(audioFile.absolutePath)
                val level = if (muted) 0f else gain
                mp.setVolume(level, level)
                mp.setOnPreparedListener { it.start() }
                mp.setOnCompletionListener {
                    stop()
                    onComplete()
                }
                mp.setOnErrorListener { _, what, extra ->
                    stop()
                    onError("Playback error ($what/$extra)")
                    true
                }
                player = mp
                mp.prepareAsync()
            } catch (e: Exception) {
                Log.e(TAG, "MediaPlayer failed", e)
                stop()
                onError(e.localizedMessage ?: "Audio playback failed.")
            }
        }
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        runCatching { tempAudioFile?.delete() }
        tempAudioFile = null
    }

    private fun hasWavSignature(data: ByteArray): Boolean =
        data.size >= 4 &&
            data[0] == 'R'.code.toByte() &&
            data[1] == 'I'.code.toByte() &&
            data[2] == 'F'.code.toByte() &&
            data[3] == 'F'.code.toByte()

    private fun extractRate(mime: String): Int? =
        Regex("rate=(\\d+)").find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull()

    private fun encodePcmAsWave(pcm: ByteArray, sampleRate: Int): ByteArray {
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        val byteRate = sampleRate * 2
        header.put(byteArrayOf(0x52, 0x49, 0x46, 0x46)) // RIFF
        header.putInt(pcm.size + 36)
        header.put(byteArrayOf(0x57, 0x41, 0x56, 0x45)) // WAVE
        header.put(byteArrayOf(0x66, 0x6D, 0x74, 0x20)) // fmt 
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(2)
        header.putShort(16)
        header.put(byteArrayOf(0x64, 0x61, 0x74, 0x61)) // data
        header.putInt(pcm.size)
        return header.array() + pcm
    }
}
