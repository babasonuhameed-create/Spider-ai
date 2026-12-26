package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LocalSecretStore
import com.example.core.ThirdPartyKeyState
import com.example.data.ChatMessage
import com.example.data.DefaultElevenLabsVoices
import com.example.data.GeminiVoices
import com.example.data.GrokVoices
import com.example.data.MessageProvenance
import com.example.data.MessageRole
import com.example.data.OrbState
import com.example.data.SpiderRepository
import com.example.data.SpiderToast
import com.example.data.ToastKind
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.data.VoiceProfileSpec
import com.example.data.VoiceProvider
import com.example.voice.ElevenLabsTtsEngine
import com.example.voice.GeminiAiEngine
import com.example.voice.GrokRealtimeEngine
import com.example.voice.SpeechInputHelper
import com.example.voice.SpiderAudioPlayer
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SpiderViewModel"

sealed interface ProfileState {
    data object Loading : ProfileState
    data class Ready(val profile: UserProfile?) : ProfileState
    data class Error(val message: String) : ProfileState
}

class SpiderViewModel(
    private val uid: String,
    private val appContext: Application,
    private val repository: SpiderRepository,
    val secretStore: LocalSecretStore
) : ViewModel() {

    private val geminiEngine = GeminiAiEngine()
    private val elevenLabsEngine = ElevenLabsTtsEngine()
    private val grokEngine = GrokRealtimeEngine()
    private val audioPlayer = SpiderAudioPlayer(appContext)
    private val speechHelper = SpeechInputHelper(appContext)

    val profileState: StateFlow<ProfileState> = repository.observeProfile(uid)
        .map<UserProfile?, ProfileState> { ProfileState.Ready(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(ProfileState.Error((fsErr ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ProfileState.Loading)

    val settings: StateFlow<UserSettings> = repository.observeSettings(uid)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Settings observer error", fsErr ?: error)
            emit(UserSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())

    val messages: StateFlow<List<ChatMessage>> = repository.observeMessages(uid)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Messages observer error", fsErr ?: error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val thirdPartyKeys: StateFlow<ThirdPartyKeyState> = secretStore.state

    private val _orbState = MutableStateFlow(OrbState.IDLE)
    val orbState: StateFlow<OrbState> = _orbState.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _statusLine = MutableStateFlow("Ready")
    val statusLine: StateFlow<String> = _statusLine.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _previewingVoiceId = MutableStateFlow<String?>(null)
    val previewingVoiceId: StateFlow<String?> = _previewingVoiceId.asStateFlow()

    private val _elevenLabsVoices = MutableStateFlow(DefaultElevenLabsVoices)
    val elevenLabsVoices: StateFlow<List<VoiceProfileSpec>> = _elevenLabsVoices.asStateFlow()

    private val _isTestingKey = MutableStateFlow(false)
    val isTestingKey: StateFlow<Boolean> = _isTestingKey.asStateFlow()

    private val _volume = MutableStateFlow(0.9f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _toast = MutableStateFlow<SpiderToast?>(null)
    val toast: StateFlow<SpiderToast?> = _toast.asStateFlow()

    private val _lastErrorPrompt = MutableStateFlow<String?>(null)
    val lastErrorPrompt: StateFlow<String?> = _lastErrorPrompt.asStateFlow()

    private var generationJob: Job? = null
    private var speechJob: Job? = null
    private var toastJob: Job? = null
    private var speakingLevelJob: Job? = null

    fun currentAssistantName(): String =
        (profileState.value as? ProfileState.Ready)?.profile?.assistantName?.ifBlank { "Spider AI" }
            ?: "Spider AI"

    fun currentUserName(): String =
        (profileState.value as? ProfileState.Ready)?.profile?.displayName.orEmpty()

    fun activeProviderChip(s: UserSettings, keys: ThirdPartyKeyState): Pair<String, Boolean> {
        return when (VoiceProvider.fromRaw(s.voiceProvider)) {
            VoiceProvider.GEMINI -> "GEMINI LIVE" to true
            VoiceProvider.ELEVENLABS -> {
                if (keys.elevenLabsKey.isNotBlank() && keys.elevenLabsVerified) "EL ACTIVE" to true
                else "EL NOT READY" to false
            }
            VoiceProvider.GROK -> {
                if (keys.grokKey.isNotBlank() && keys.grokVerified) "GROK LIVE" to true
                else "GROK NOT READY" to false
            }
        }
    }

    fun showToast(
        message: String,
        kind: ToastKind = ToastKind.SYSTEM,
        code: String? = null,
        retryAction: (() -> Unit)? = null
    ) {
        toastJob?.cancel()
        val t = SpiderToast(
            message = message,
            code = code,
            kind = kind,
            retryAction = retryAction
        )
        _toast.value = t
        if (retryAction == null) {
            toastJob = viewModelScope.launch {
                delay(3800L)
                if (_toast.value?.id == t.id) _toast.value = null
            }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _toast.value = null
    }

    fun saveOnboarding(displayName: String, assistantName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.saveProfile(displayName, assistantName, onboardingComplete = true)
            if (res.isSuccess) {
                repository.saveSettings(settings.value)
                showToast("Spider AI ready — welcome, ${displayName.ifBlank { "Commander" }}!", ToastKind.OK)
                onDone()
            } else {
                showToast(
                    res.exceptionOrNull()?.localizedMessage ?: "Failed saving profile.",
                    ToastKind.ERROR,
                    code = "SYNC_ERROR"
                )
            }
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val next = transform(settings.value)
        val prevProvider = settings.value.voiceProvider
        if (next.voiceProvider != prevProvider) {
            stopAllVoiceActivity()
        }
        viewModelScope.launch {
            val res = repository.saveSettings(next)
            if (res.isFailure) {
                showToast(
                    res.exceptionOrNull()?.localizedMessage ?: "Could not save settings.",
                    ToastKind.ERROR,
                    code = "SYNC_ERROR"
                )
            }
        }
    }

    fun setVolumeLevel(level: Float) {
        _volume.value = level.coerceIn(0f, 1f)
        if (_volume.value > 0f && _isMuted.value) _isMuted.value = false
        val eff = if (_isMuted.value) 0f else _volume.value
        audioPlayer.setVolume(_volume.value, _isMuted.value)
        grokEngine.setVolume(eff)
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
        val eff = if (_isMuted.value) 0f else _volume.value
        audioPlayer.setVolume(_volume.value, _isMuted.value)
        grokEngine.setVolume(eff)
    }

    fun sendMessage(
        rawText: String,
        codeMode: Boolean = false,
        speakResponse: Boolean = false
    ) {
        val prompt = rawText.trim()
        if (prompt.isEmpty() || _isGenerating.value) return
        _lastErrorPrompt.value = null
        generationJob?.cancel()

        generationJob = viewModelScope.launch {
            _isGenerating.value = true
            _orbState.value = OrbState.PROCESSING
            _statusLine.value = "Thinking"
            _streamingReply.value = ""

            val saveUser = repository.addMessage(
                role = MessageRole.USER,
                content = prompt,
                provenance = if (codeMode) MessageProvenance.CODE else MessageProvenance.LOCAL,
                codeMode = codeMode
            )
            if (saveUser.isFailure) {
                Log.w(TAG, "User message sync warning: ${saveUser.exceptionOrNull()?.message}")
            }

            val history = messages.value
                .filter { !it.hiddenFlag && it.errorCode == null }
                .map { it.role to it.content }

            try {
                val reply = geminiEngine.streamReply(
                    prompt = prompt,
                    history = history,
                    assistantName = currentAssistantName(),
                    userName = currentUserName(),
                    onDelta = { accumulated -> _streamingReply.value = accumulated }
                )
                _streamingReply.value = null
                _isGenerating.value = false

                val saveAi = repository.addMessage(
                    role = MessageRole.ASSISTANT,
                    content = reply,
                    provenance = MessageProvenance.GEMINI,
                    codeMode = reply.contains("```")
                )
                val aiMsgId = saveAi.getOrNull()
                if (speakResponse) {
                    speakText(reply, messageId = aiMsgId)
                } else {
                    _orbState.value = OrbState.IDLE
                    _statusLine.value = "Ready"
                }
            } catch (e: CancellationException) {
                _streamingReply.value = null
                _isGenerating.value = false
                _orbState.value = OrbState.IDLE
                _statusLine.value = "Stopped"
                throw e
            } catch (e: Exception) {
                val code = geminiEngine.extractErrorCode(e)
                val msg = e.localizedMessage ?: "Gemini request failed."
                _streamingReply.value = null
                _isGenerating.value = false
                _orbState.value = OrbState.IDLE
                _statusLine.value = "Ready"
                _lastErrorPrompt.value = prompt
                repository.addMessage(
                    role = MessageRole.ASSISTANT,
                    content = msg,
                    provenance = MessageProvenance.GEMINI,
                    errorCode = code
                )
                showToast(
                    message = msg,
                    kind = ToastKind.ERROR,
                    code = code,
                    retryAction = { sendMessage(prompt, codeMode = codeMode, speakResponse = speakResponse) }
                )
            }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _streamingReply.value = null
        _isGenerating.value = false
        _orbState.value = OrbState.IDLE
        _statusLine.value = "Paused"
    }

    fun runCodeAction(action: String, code: String) {
        val prompt = when (action) {
            "Explain" -> "Explain this code clearly step by step:\n\n```\n$code\n```"
            "Fix" -> "Find and fix any bugs or edge cases in this code:\n\n```\n$code\n```"
            else -> "Improve this code for readability, safety, and performance:\n\n```\n$code\n```"
        }
        sendMessage(prompt, codeMode = true)
    }

    fun toggleMessageHidden(messageId: String, currentlyHidden: Boolean) {
        viewModelScope.launch {
            val res = repository.setMessageHidden(messageId, !currentlyHidden)
            if (res.isSuccess) {
                showToast(if (!currentlyHidden) "Message hidden" else "Message restored", ToastKind.OK)
            }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            val res = repository.deleteMessage(messageId)
            if (res.isSuccess) {
                showToast("Message removed", ToastKind.OK)
            } else {
                showToast("Could not remove message.", ToastKind.ERROR, code = "SYNC_ERROR")
            }
        }
    }

    fun toggleVoiceSession() {
        if (_isSessionActive.value || _orbState.value == OrbState.LISTENING) {
            stopAllVoiceActivity()
            return
        }
        val provider = VoiceProvider.fromRaw(settings.value.voiceProvider)
        if (provider == VoiceProvider.GROK) {
            startGrokSession()
        } else {
            startSpeechTurn()
        }
    }

    private fun startSpeechTurn() {
        stopSpeaking()
        _isSessionActive.value = true
        _orbState.value = OrbState.LISTENING
        _statusLine.value = "Listening"
        speechHelper.startListening(
            onReady = {
                _orbState.value = OrbState.LISTENING
                _statusLine.value = "Listening"
            },
            onRmsLevel = { lvl -> _audioLevel.value = lvl },
            onPartial = { partial -> _statusLine.value = partial.take(28) },
            onResult = { spokenText ->
                _isSessionActive.value = false
                _audioLevel.value = 0f
                sendMessage(spokenText, speakResponse = true)
            },
            onError = { err ->
                _isSessionActive.value = false
                _audioLevel.value = 0f
                _orbState.value = OrbState.IDLE
                _statusLine.value = "Ready"
                showToast(err, ToastKind.AMBER, code = "MIC")
            }
        )
    }

    private fun startGrokSession() {
        val key = thirdPartyKeys.value.grokKey
        if (key.isBlank()) {
            showToast(
                "Add your xAI Grok API key in Settings -> Voice & Audio to start Realtime S2S.",
                ToastKind.AMBER,
                code = "GROK_NOT_READY"
            )
            return
        }
        stopSpeaking()
        _isSessionActive.value = true
        _orbState.value = OrbState.RECONNECTING
        _statusLine.value = "Reconnecting"
        grokEngine.startSession(
            apiKey = key,
            voiceName = settings.value.grokVoiceName,
            assistantName = currentAssistantName(),
            userName = currentUserName(),
            volume = if (_isMuted.value) 0f else _volume.value,
            onConnected = {
                _orbState.value = OrbState.LISTENING
                _statusLine.value = "Grok Live"
                showToast("Grok Realtime S2S active", ToastKind.OK)
            },
            onSpeakingChanged = { speaking ->
                _orbState.value = if (speaking) OrbState.SPEAKING else OrbState.LISTENING
                _statusLine.value = if (speaking) "Speaking" else "Listening"
            },
            onTranscript = { role, text ->
                viewModelScope.launch {
                    repository.addMessage(
                        role = MessageRole.fromRaw(role),
                        content = text,
                        provenance = MessageProvenance.GROK
                    )
                }
            },
            onLevel = { lvl -> _audioLevel.value = lvl },
            onError = { err ->
                _isSessionActive.value = false
                _audioLevel.value = 0f
                _orbState.value = OrbState.IDLE
                _statusLine.value = "Unavailable"
                showToast(err, ToastKind.ERROR, code = "GROK_S2S")
            },
            onClosed = {
                _isSessionActive.value = false
                _audioLevel.value = 0f
                if (_orbState.value != OrbState.IDLE) {
                    _orbState.value = OrbState.IDLE
                    _statusLine.value = "Ready"
                }
            }
        )
    }

    fun speakText(text: String, messageId: String? = null) {
        if (messageId != null && _speakingMessageId.value == messageId) {
            stopSpeaking()
            return
        }
        stopSpeaking()
        speechJob = viewModelScope.launch {
            _speakingMessageId.value = messageId
            _orbState.value = OrbState.PROCESSING
            _statusLine.value = "Synthesizing"

            val provider = VoiceProvider.fromRaw(settings.value.voiceProvider)
            val result = if (provider == VoiceProvider.ELEVENLABS) {
                val elKey = thirdPartyKeys.value.elevenLabsKey
                if (elKey.isBlank()) {
                    Result.failure(IllegalStateException("EL_NOT_READY: Add ElevenLabs API key in Voice & Audio settings."))
                } else {
                    elevenLabsEngine.synthesizeSpeech(
                        apiKey = elKey,
                        voiceId = settings.value.elevenLabsVoiceId,
                        text = text,
                        modelId = settings.value.elevenLabsModelId
                    ).map { it to "audio/mpeg" }
                }
            } else {
                val voiceName = if (settings.value.selectedVoiceId in GeminiVoices.map { it.id }) {
                    settings.value.selectedVoiceId
                } else {
                    "Charon"
                }
                geminiEngine.synthesizeSpeech(text, voiceName).map { it.bytes to it.mimeType }
            }

            result.onSuccess { (bytes, mime) ->
                _orbState.value = OrbState.SPEAKING
                _statusLine.value = "Speaking"
                startSpeakingPulse()
                audioPlayer.setVolume(_volume.value, _isMuted.value)
                audioPlayer.playAudio(
                    bytes = bytes,
                    mimeType = mime,
                    onComplete = { finishSpeaking() },
                    onError = { err ->
                        finishSpeaking()
                        showToast(err, ToastKind.ERROR, code = "AUDIO_ERR")
                    }
                )
            }.onFailure { err ->
                finishSpeaking()
                showToast(
                    err.localizedMessage ?: "Voice synthesis failed.",
                    ToastKind.ERROR,
                    code = if (provider == VoiceProvider.ELEVENLABS) "EL_TTS" else "GEMINI_TTS",
                    retryAction = { speakText(text, messageId) }
                )
            }
        }
    }

    fun previewVoice(spec: VoiceProfileSpec) {
        if (_previewingVoiceId.value == spec.id) {
            stopSpeaking()
            return
        }
        stopSpeaking()
        speechJob = viewModelScope.launch {
            _previewingVoiceId.value = spec.id
            val sample = "Hello, I am ${spec.name} inside ${currentAssistantName()}. Ready when you are."
            val result = when (spec.provider) {
                VoiceProvider.GEMINI -> geminiEngine.synthesizeSpeech(sample, spec.id)
                    .map { it.bytes to it.mimeType }
                VoiceProvider.ELEVENLABS -> {
                    val key = thirdPartyKeys.value.elevenLabsKey
                    if (key.isBlank()) {
                        Result.failure(IllegalStateException("Add ElevenLabs API key first to preview ${spec.name}."))
                    } else {
                        elevenLabsEngine.synthesizeSpeech(key, spec.id, sample, settings.value.elevenLabsModelId)
                            .map { it to "audio/mpeg" }
                    }
                }
                VoiceProvider.GROK -> {
                    showToast("Grok Realtime voice (${spec.name}) streams live during mic sessions.", ToastKind.SYSTEM, code = "GROK_S2S")
                    _previewingVoiceId.value = null
                    return@launch
                }
            }

            result.onSuccess { (bytes, mime) ->
                startSpeakingPulse()
                audioPlayer.setVolume(_volume.value, _isMuted.value)
                audioPlayer.playAudio(
                    bytes = bytes,
                    mimeType = mime,
                    onComplete = { finishSpeaking() },
                    onError = { err ->
                        finishSpeaking()
                        showToast(err, ToastKind.ERROR, code = "PREVIEW_ERR")
                    }
                )
            }.onFailure { err ->
                finishSpeaking()
                showToast(err.localizedMessage ?: "Preview failed.", ToastKind.ERROR, code = "TTS_PREVIEW")
            }
        }
    }

    fun testAndSaveElevenLabsKey(key: String) {
        viewModelScope.launch {
            _isTestingKey.value = true
            val res = elevenLabsEngine.verifyAndFetchVoices(key)
            _isTestingKey.value = false
            res.onSuccess { voices ->
                secretStore.saveElevenLabsKey(key, verified = true, statusMessage = "${voices.size} voices synced.")
                if (voices.isNotEmpty()) {
                    _elevenLabsVoices.value = voices
                }
                showToast("ElevenLabs connected (${voices.size} voices)", ToastKind.OK)
            }.onFailure { err ->
                secretStore.saveElevenLabsKey(key, verified = false, statusMessage = err.localizedMessage ?: "Verification failed.")
                showToast(err.localizedMessage ?: "ElevenLabs check failed.", ToastKind.ERROR, code = "EL_AUTH")
            }
        }
    }

    fun testAndSaveGrokKey(key: String) {
        viewModelScope.launch {
            _isTestingKey.value = true
            val res = grokEngine.verifyConnection(key)
            _isTestingKey.value = false
            res.onSuccess { msg ->
                secretStore.saveGrokKey(key, verified = true, statusMessage = msg)
                showToast("Grok Realtime S2S verified", ToastKind.OK)
            }.onFailure { err ->
                secretStore.saveGrokKey(key, verified = false, statusMessage = err.localizedMessage ?: "Verification failed.")
                showToast(err.localizedMessage ?: "Grok check failed.", ToastKind.ERROR, code = "GROK_AUTH")
            }
        }
    }

    fun clearElevenLabsKey() {
        secretStore.clearElevenLabsKey()
        _elevenLabsVoices.value = DefaultElevenLabsVoices
        showToast("ElevenLabs key cleared from device.", ToastKind.SYSTEM)
    }

    fun clearGrokKey() {
        secretStore.clearGrokKey()
        showToast("Grok key cleared from device.", ToastKind.SYSTEM)
    }

    private fun startSpeakingPulse() {
        speakingLevelJob?.cancel()
        speakingLevelJob = viewModelScope.launch {
            var tick = 0
            while (true) {
                _audioLevel.value = 0.25f + (kotlin.math.sin(tick * 0.55).toFloat() * 0.5f + 0.5f) * 0.55f
                tick++
                delay(70L)
            }
        }
    }

    fun stopSpeaking() {
        speechJob?.cancel()
        speechJob = null
        speakingLevelJob?.cancel()
        speakingLevelJob = null
        audioPlayer.stop()
        _speakingMessageId.value = null
        _previewingVoiceId.value = null
        _audioLevel.value = 0f
        if (!_isGenerating.value && !_isSessionActive.value) {
            _orbState.value = OrbState.IDLE
            _statusLine.value = "Ready"
        }
    }

    private fun finishSpeaking() {
        speakingLevelJob?.cancel()
        speakingLevelJob = null
        _speakingMessageId.value = null
        _previewingVoiceId.value = null
        _audioLevel.value = 0f
        if (!_isGenerating.value && !_isSessionActive.value) {
            _orbState.value = OrbState.IDLE
            _statusLine.value = "Ready"
        }
    }

    fun stopAllVoiceActivity() {
        speechHelper.stop()
        grokEngine.stopSession()
        stopSpeaking()
        _isSessionActive.value = false
        _audioLevel.value = 0f
        if (!_isGenerating.value) {
            _orbState.value = OrbState.IDLE
            _statusLine.value = "Ready"
        }
    }

    fun voicesFor(provider: VoiceProvider): List<VoiceProfileSpec> = when (provider) {
        VoiceProvider.GEMINI -> GeminiVoices
        VoiceProvider.ELEVENLABS -> elevenLabsVoices.value
        VoiceProvider.GROK -> GrokVoices
    }

    override fun onCleared() {
        super.onCleared()
        stopAllVoiceActivity()
        generationJob?.cancel()
    }
}
