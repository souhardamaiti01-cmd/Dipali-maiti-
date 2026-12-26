package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "kotha_settings_prefs"
private const val KEY_LANGUAGE = "language"
private const val KEY_AUTO_SPEAK = "auto_speak_replies"
private const val KEY_DIRECT_CALL = "direct_call_enabled"
private const val KEY_SPEECH_RATE = "speech_rate"

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readSettings(): AppSettings = AppSettings(
        language = AssistantLanguage.fromCode(
            prefs.getString(KEY_LANGUAGE, AssistantLanguage.BANGLISH.code)
                ?: AssistantLanguage.BANGLISH.code,
        ),
        autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, true),
        directCallEnabled = prefs.getBoolean(KEY_DIRECT_CALL, false),
        speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.75f, 1.4f),
    )

    fun setLanguage(language: AssistantLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setAutoSpeak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SPEAK, enabled).apply()
        _settings.value = _settings.value.copy(autoSpeakReplies = enabled)
    }

    fun setDirectCallEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DIRECT_CALL, enabled).apply()
        _settings.value = _settings.value.copy(directCallEnabled = enabled)
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.4f)
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.value = _settings.value.copy(speechRate = clamped)
    }
}
