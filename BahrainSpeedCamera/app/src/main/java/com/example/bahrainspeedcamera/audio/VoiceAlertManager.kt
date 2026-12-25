package com.example.bahrainspeedcamera.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.bahrainspeedcamera.data.AppSettings
import com.example.bahrainspeedcamera.data.VoiceLanguage
import com.example.bahrainspeedcamera.engine.Announcement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class VoiceStatus { STARTING, READY, LANGUAGE_MISSING, UNAVAILABLE }

/** Plays an announcement: tone, vibration, then speech over ducked music. */
class VoiceAlertManager(context: Context) {
    private val app = context.applicationContext
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _status = MutableStateFlow(VoiceStatus.STARTING)
    /** LANGUAGE_MISSING means the phone has no voice for the chosen language, so alerts use English. */
    val status: StateFlow<VoiceStatus> = _status

    private var language = VoiceLanguage.ENGLISH
    private var spokenLanguage = VoiceLanguage.ENGLISH
    private var pending: Announcement? = null
    private var utterance = 0

    // The media stream keeps alerts audible when the ringer is silenced and follows the car's Bluetooth.
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 90) }.getOrNull()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAttributes).build()
    } else null

    private val tts: TextToSpeech = TextToSpeech(app) { onTtsInit(it) }

    private fun onTtsInit(result: Int) {
        if (result != TextToSpeech.SUCCESS) {
            _status.value = VoiceStatus.UNAVAILABLE
            return
        }
        tts.setAudioAttributes(speechAttributes)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) = finished(id)
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) = finished(id)
            override fun onError(id: String?, code: Int) = finished(id)
            // A newer utterance still owns the focus, so only the latest one gives it back.
            private fun finished(id: String?) { if (id == "alert-$utterance") releaseFocus() }
        })
        _status.value = VoiceStatus.READY
        applyLanguage()
        pending?.let { speak(it) }
        pending = null
    }

    fun setLanguage(value: VoiceLanguage) {
        language = value
        applyLanguage()
    }

    /** Also called when the app comes back, in case a voice was just installed. */
    fun applyLanguage() {
        if (_status.value == VoiceStatus.STARTING || _status.value == VoiceStatus.UNAVAILABLE) return
        val ok = tts.setLanguage(language.locale) >= TextToSpeech.LANG_AVAILABLE
        if (!ok) tts.setLanguage(VoiceLanguage.ENGLISH.locale)
        spokenLanguage = if (ok) language else VoiceLanguage.ENGLISH
        _status.value = if (ok) VoiceStatus.READY else VoiceStatus.LANGUAGE_MISSING
    }

    fun play(a: Announcement, settings: AppSettings) {
        val urgent = when (a) {
            is Announcement.Approaching -> a.overLimit
            is Announcement.Countdown -> a.overLimit
            Announcement.Passed -> false
        }
        val quiet = a is Announcement.Passed
        if (settings.soundEnabled && !quiet) {
            runCatching {
                if (urgent) tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
                else tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
            }
        }
        if (settings.vibrateEnabled && !quiet) vibrate(urgent)
        if (settings.voiceEnabled) speak(a)
    }

    private fun speak(a: Announcement) {
        when (_status.value) {
            VoiceStatus.STARTING -> { pending = a; return }
            VoiceStatus.UNAVAILABLE -> return
            else -> Unit
        }
        val text = Phrases.text(a, spokenLanguage)
        Log.i("SpeedCamera", "Say: $text")
        utterance++
        requestFocus()
        // The silence lets the tone finish. Flushing drops an older distance that's no longer true.
        tts.playSilentUtterance(400, TextToSpeech.QUEUE_FLUSH, "gap-$utterance")
        if (tts.speak(text, TextToSpeech.QUEUE_ADD, null, "alert-$utterance") != TextToSpeech.SUCCESS) releaseFocus()
    }

    fun stopSpeaking() {
        pending = null
        if (_status.value != VoiceStatus.STARTING) tts.stop()
        releaseFocus()
    }

    @Suppress("DEPRECATION")
    private fun requestFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) audio.requestAudioFocus(focusRequest!!)
        else audio.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
    }

    @Suppress("DEPRECATION")
    private fun releaseFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) audio.abandonAudioFocusRequest(focusRequest!!)
        else audio.abandonAudioFocus(null)
    }

    private fun vibrate(urgent: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    if (urgent) VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 200, 100, 300), -1)
                    else VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(if (urgent) 500L else 200L)
            }
        }
    }
}
