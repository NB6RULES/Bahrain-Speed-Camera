package com.example.bahrainspeedcamera.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class VoiceLanguage(val code: String, val displayName: String, val englishName: String, val locale: Locale) {
    ENGLISH("en", "English", "English", Locale.US),
    ARABIC("ar", "العربية", "Arabic", Locale("ar")),
    HINDI("hi", "हिन्दी", "Hindi", Locale("hi", "IN")),
}

data class AppSettings(
    val language: VoiceLanguage = VoiceLanguage.ENGLISH,
    val startDistanceMeters: Int = 600,
    val intervalMeters: Int = 150,
    val overspeedBufferKmh: Int = 0,
    val facingOnly: Boolean = true,
    val voiceEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val autoUpdate: Boolean = true,
)

class SettingsManager(context: Context) {
    private val prefs = context.getSharedPreferences("bahrain_speed_prefs", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            language = VoiceLanguage.entries.firstOrNull { it.code == prefs.getString("lang_code", null) } ?: d.language,
            startDistanceMeters = prefs.getInt("start_distance", d.startDistanceMeters),
            intervalMeters = prefs.getInt("interval_meters", d.intervalMeters),
            overspeedBufferKmh = prefs.getInt("overspeed_buffer", d.overspeedBufferKmh),
            facingOnly = prefs.getBoolean("facing_only", d.facingOnly),
            voiceEnabled = prefs.getBoolean("voice_enabled", d.voiceEnabled),
            soundEnabled = prefs.getBoolean("sound_enabled", d.soundEnabled),
            vibrateEnabled = prefs.getBoolean("vibrate_enabled", d.vibrateEnabled),
            autoUpdate = prefs.getBoolean("auto_update", d.autoUpdate),
        )
    }

    fun update(change: (AppSettings) -> AppSettings) {
        val s = change(_settings.value)
        _settings.value = s
        prefs.edit {
            putString("lang_code", s.language.code)
            putInt("start_distance", s.startDistanceMeters)
            putInt("interval_meters", s.intervalMeters)
            putInt("overspeed_buffer", s.overspeedBufferKmh)
            putBoolean("facing_only", s.facingOnly)
            putBoolean("voice_enabled", s.voiceEnabled)
            putBoolean("sound_enabled", s.soundEnabled)
            putBoolean("vibrate_enabled", s.vibrateEnabled)
            putBoolean("auto_update", s.autoUpdate)
        }
    }
}
