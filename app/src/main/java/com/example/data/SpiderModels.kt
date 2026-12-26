package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrbState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    RECONNECTING
}

enum class VoiceProvider(val label: String) {
    GEMINI("Gemini Voice"),
    ELEVENLABS("ElevenLabs TTS"),
    GROK("Grok S2S");

    companion object {
        fun fromRaw(raw: String): VoiceProvider =
            entries.firstOrNull { it.name == raw.uppercase() } ?: GEMINI
    }
}

enum class VoiceGender(val label: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun fromRaw(raw: String): VoiceGender =
            entries.firstOrNull { it.name == raw.uppercase() } ?: MALE
    }
}

enum class MessageRole {
    USER,
    ASSISTANT;

    companion object {
        fun fromRaw(raw: String): MessageRole =
            entries.firstOrNull { it.name == raw.uppercase() } ?: ASSISTANT
    }
}

enum class MessageProvenance(val chipLabel: String) {
    GEMINI("GEMINI LIVE"),
    ELEVENLABS("EL ACTIVE"),
    GROK("GROK LIVE"),
    CODE("Code mode"),
    LOCAL("Local · on-device");

    companion object {
        fun fromRaw(raw: String): MessageProvenance =
            entries.firstOrNull { it.name == raw.uppercase() } ?: GEMINI
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val assistantName: String = "Spider AI",
    val onboardingComplete: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    val themeMode: String = "DARK",
    val accentId: String = "emerald",
    val fontScale: Double = 1.0,
    val animationLevel: String = "FULL",
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val voiceProvider: String = "GEMINI",
    val voiceGender: String = "MALE",
    val selectedVoiceId: String = "Charon",
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val elevenLabsModelId: String = "eleven_multilingual_v2",
    val grokVoiceName: String = "Ara",
    val hudPreset: String = "spider_core",
    val hudBgHex: String = "#060e0c",
    val hudGlowHex: String = "#2dd4bf",
    val hudGlow2Hex: String = "#8b5cf6",
    val hudRingHex: String = "#c8d2d7",
    val hudVoiceHex: String = "#34d399",
    val hudParticlesHex: String = "#5eead4",
    val hudTextHex: String = "#fbbf24",
    val hudSizeDp: Double = 52.0,
    val hudOpacity: Double = 1.0,
    val hudGlowIntensity: Double = 0.45,
    val hudSpeed: Double = 1.0,
    val hudShowStatusRing: Boolean = true,
    val hudShowBorder: Boolean = false,
    val hudShowOrbitalRings: Boolean = false,
    val hudRingCount: Long = 2L,
    val hudRingThickness: Double = 1.0,
    val hudParticleDensity: Long = 7L,
    val hudParticleBrightness: Double = 0.6,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val content: String = "",
    val provenance: String = "LOCAL",
    val codeMode: Boolean = false,
    val draftMode: Boolean = false,
    val hiddenFlag: Boolean = false,
    val errorCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class VoiceProfileSpec(
    val id: String,
    val name: String,
    val hindiName: String,
    val gender: VoiceGender,
    val tagline: String,
    val description: String,
    val supportsLive: Boolean,
    val supportsTts: Boolean,
    val provider: VoiceProvider
)

val GeminiVoices: List<VoiceProfileSpec> = listOf(
    VoiceProfileSpec("Charon", "Charon", "शेरॉन", VoiceGender.MALE, "Deep cinematic", "Calm J.A.R.V.I.S.-style command voice", true, true, VoiceProvider.GEMINI),
    VoiceProfileSpec("Fenrir", "Fenrir", "फेनरिर", VoiceGender.MALE, "Sharp & focused", "Crisp technical responses and code walkthroughs", true, true, VoiceProvider.GEMINI),
    VoiceProfileSpec("Puck", "Puck", "पक", VoiceGender.MALE, "Warm & energetic", "Friendly everyday companion voice", true, true, VoiceProvider.GEMINI),
    VoiceProfileSpec("Aoede", "Aoede", "आओइड", VoiceGender.FEMALE, "Smooth neural", "Balanced expressive storytelling & Hindi/English", true, true, VoiceProvider.GEMINI),
    VoiceProfileSpec("Kore", "Kore", "कोर", VoiceGender.FEMALE, "Clear & poised", "Precise executive assistant delivery", true, true, VoiceProvider.GEMINI),
    VoiceProfileSpec("Leda", "Leda", "लीडा", VoiceGender.FEMALE, "Soft ambient", "Calm late-night conversational tone", true, true, VoiceProvider.GEMINI)
)

val GrokVoices: List<VoiceProfileSpec> = listOf(
    VoiceProfileSpec("Rex", "Rex", "रेक्स", VoiceGender.MALE, "Low-latency S2S", "Direct real-time conversational voice", true, false, VoiceProvider.GROK),
    VoiceProfileSpec("Leo", "Leo", "लियो", VoiceGender.MALE, "Bold studio", "Expressive real-time speech-to-speech", true, false, VoiceProvider.GROK),
    VoiceProfileSpec("Ara", "Ara", "आरा", VoiceGender.FEMALE, "Warm realtime", "Natural emotional inflection for live talk", true, false, VoiceProvider.GROK),
    VoiceProfileSpec("Eve", "Eve", "ईव", VoiceGender.FEMALE, "Crisp modern", "Fast turn-taking voice companion", true, false, VoiceProvider.GROK)
)

val DefaultElevenLabsVoices: List<VoiceProfileSpec> = listOf(
    VoiceProfileSpec("ErXwobaYiN019PkySvjV", "Antoni", "एंटनी", VoiceGender.MALE, "Balanced male", "Well-rounded English & Hinglish narration", false, true, VoiceProvider.ELEVENLABS),
    VoiceProfileSpec("pNInz6obpgDQGcFmaJgB", "Adam", "एडम", VoiceGender.MALE, "Deep resonant", "Strong commanding studio tone", false, true, VoiceProvider.ELEVENLABS),
    VoiceProfileSpec("21m00Tcm4TlvDq8ikWAM", "Rachel", "रेचल", VoiceGender.FEMALE, "Calm expressive", "Natural assistant & narration clarity", false, true, VoiceProvider.ELEVENLABS),
    VoiceProfileSpec("EXAVITQu4vr4xnSDxMaL", "Bella", "बेला", VoiceGender.FEMALE, "Soft bright", "Friendly conversational tone", false, true, VoiceProvider.ELEVENLABS)
)

data class SpiderToast(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val code: String? = null,
    val kind: ToastKind = ToastKind.SYSTEM,
    val retryAction: (() -> Unit)? = null
)

enum class ToastKind {
    SYSTEM,
    OK,
    AMBER,
    ERROR
}
