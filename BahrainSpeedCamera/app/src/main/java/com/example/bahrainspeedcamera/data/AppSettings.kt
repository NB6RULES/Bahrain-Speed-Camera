package com.example.bahrainspeedcamera.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoiceLanguage(val code: String, val displayName: String, val locale: Locale) {
    ENGLISH("en", "English", Locale.US),
    ARABIC("ar", "العربية (Arabic)", Locale("ar")),
    HINDI("hi", "हिन्दी (Hindi)", Locale("hi", "IN"))
}

data class AppSettings(
    val language: VoiceLanguage = VoiceLanguage.ENGLISH,
    val startDistanceMeters: Int = 600,
    val intervalMeters: Int = 75,
    val overspeedBufferKmh: Int = 0,
    val voiceEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val appVersion: String = "1.1.1 (Build 3)"
)

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("bahrain_speed_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val langCode = prefs.getString("lang_code", VoiceLanguage.ENGLISH.code) ?: VoiceLanguage.ENGLISH.code
        val lang = VoiceLanguage.values().firstOrNull { it.code == langCode } ?: VoiceLanguage.ENGLISH

        return AppSettings(
            language = lang,
            startDistanceMeters = prefs.getInt("start_distance", 600),
            intervalMeters = prefs.getInt("interval_meters", 75),
            overspeedBufferKmh = prefs.getInt("overspeed_buffer", 0),
            voiceEnabled = prefs.getBoolean("voice_enabled", true),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            vibrateEnabled = prefs.getBoolean("vibrate_enabled", true)
        )
    }

    fun setLanguage(language: VoiceLanguage) {
        prefs.edit().putString("lang_code", language.code).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setStartDistance(meters: Int) {
        prefs.edit().putInt("start_distance", meters).apply()
        _settings.value = _settings.value.copy(startDistanceMeters = meters)
    }

    fun setIntervalMeters(meters: Int) {
        prefs.edit().putInt("interval_meters", meters).apply()
        _settings.value = _settings.value.copy(intervalMeters = meters)
    }

    fun setOverspeedBuffer(bufferKmh: Int) {
        prefs.edit().putInt("overspeed_buffer", bufferKmh).apply()
        _settings.value = _settings.value.copy(overspeedBufferKmh = bufferKmh)
    }

    fun setVoiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("voice_enabled", enabled).apply()
        _settings.value = _settings.value.copy(voiceEnabled = enabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
        _settings.value = _settings.value.copy(soundEnabled = enabled)
    }

    fun setVibrateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("vibrate_enabled", enabled).apply()
        _settings.value = _settings.value.copy(vibrateEnabled = enabled)
    }
}
