package com.example.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ThirdPartyKeyState(
    val elevenLabsKey: String = "",
    val elevenLabsVerified: Boolean = false,
    val elevenLabsStatusMessage: String = "",
    val grokKey: String = "",
    val grokVerified: Boolean = false,
    val grokStatusMessage: String = ""
)

/**
 * Local device-only store for optional third-party API keys (ElevenLabs TTS & xAI Grok S2S).
 * Never synced to Firestore so external credentials remain isolated on the user's device.
 */
class LocalSecretStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "spider_local_voice_keys",
        Context.MODE_PRIVATE
    )

    private val _state = MutableStateFlow(load())
    val state: StateFlow<ThirdPartyKeyState> = _state.asStateFlow()

    private fun load(): ThirdPartyKeyState = ThirdPartyKeyState(
        elevenLabsKey = prefs.getString(KEY_ELEVENLABS, "").orEmpty(),
        elevenLabsVerified = prefs.getBoolean(KEY_ELEVENLABS_OK, false),
        elevenLabsStatusMessage = prefs.getString(KEY_ELEVENLABS_MSG, "").orEmpty(),
        grokKey = prefs.getString(KEY_GROK, "").orEmpty(),
        grokVerified = prefs.getBoolean(KEY_GROK_OK, false),
        grokStatusMessage = prefs.getString(KEY_GROK_MSG, "").orEmpty()
    )

    fun saveElevenLabsKey(key: String, verified: Boolean = false, statusMessage: String = "") {
        val cleaned = key.trim()
        prefs.edit()
            .putString(KEY_ELEVENLABS, cleaned)
            .putBoolean(KEY_ELEVENLABS_OK, verified)
            .putString(KEY_ELEVENLABS_MSG, statusMessage)
            .apply()
        _state.value = load()
    }

    fun saveGrokKey(key: String, verified: Boolean = false, statusMessage: String = "") {
        val cleaned = key.trim()
        prefs.edit()
            .putString(KEY_GROK, cleaned)
            .putBoolean(KEY_GROK_OK, verified)
            .putString(KEY_GROK_MSG, statusMessage)
            .apply()
        _state.value = load()
    }

    fun clearElevenLabsKey() {
        prefs.edit()
            .remove(KEY_ELEVENLABS)
            .putBoolean(KEY_ELEVENLABS_OK, false)
            .putString(KEY_ELEVENLABS_MSG, "")
            .apply()
        _state.value = load()
    }

    fun clearGrokKey() {
        prefs.edit()
            .remove(KEY_GROK)
            .putBoolean(KEY_GROK_OK, false)
            .putString(KEY_GROK_MSG, "")
            .apply()
        _state.value = load()
    }

    companion object {
        private const val KEY_ELEVENLABS = "elevenlabs_api_key"
        private const val KEY_ELEVENLABS_OK = "elevenlabs_verified"
        private const val KEY_ELEVENLABS_MSG = "elevenlabs_msg"
        private const val KEY_GROK = "grok_api_key"
        private const val KEY_GROK_OK = "grok_verified"
        private const val KEY_GROK_MSG = "grok_msg"
    }
}
