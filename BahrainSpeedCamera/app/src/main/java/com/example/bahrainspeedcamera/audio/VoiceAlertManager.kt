package com.example.bahrainspeedcamera.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.bahrainspeedcamera.data.AppSettings
import com.example.bahrainspeedcamera.data.CameraProximityAlert
import com.example.bahrainspeedcamera.data.VoiceLanguage
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class VoiceAlertManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var toneGenerator: ToneGenerator? = null
    private val vibrator: Vibrator?

    var currentSettings: AppSettings = AppSettings()
        set(value) {
            field = value
            applyLanguage(value.language)
        }

    // Track announced interval steps for each camera: camId -> Set of interval steps announced
    private val cameraAnnouncedIntervals = ConcurrentHashMap<Int, MutableSet<Int>>()
    private val cameraMinDistance = ConcurrentHashMap<Int, Float>()

    init {
        tts = TextToSpeech(context.applicationContext, this)

        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            applyLanguage(currentSettings.language)
            tts?.setSpeechRate(1.05f)
        }
    }

    fun applyLanguage(language: VoiceLanguage) {
        if (!isTtsReady) return
        val res = tts?.setLanguage(language.locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Fallback to English if device TTS doesn't have Arabic or Hindi pack downloaded
            tts?.setLanguage(Locale.US)
        }
    }

    fun processAlert(alert: CameraProximityAlert?, currentSpeedKmh: Float) {
        if (alert == null || !alert.isAhead) {
            cleanupDistantCameras()
            return
        }

        val camId = alert.camera.id
        val dist = alert.distanceMeters
        val limit = alert.camera.speedLimit
        val isOverspeed = (currentSpeedKmh - limit) > currentSettings.overspeedBufferKmh

        val startDist = currentSettings.startDistanceMeters.toFloat()
        val interval = currentSettings.intervalMeters

        val prevMin = cameraMinDistance[camId] ?: Float.MAX_VALUE
        if (dist < prevMin) {
            cameraMinDistance[camId] = dist
        }

        // Camera passed detection: Was within 60m and now moving away (> 80m)
        val passedKey = -999
        val announcedSet = cameraAnnouncedIntervals.getOrPut(camId) { mutableSetOf() }
        if (prevMin <= 60f && dist > 80f && !announcedSet.contains(passedKey)) {
            announcedSet.add(passedKey)
            triggerAnnouncement(
                text = getPassedText(currentSettings.language),
                isUrgent = false
            )
            return
        }

        // Check if camera is within configured alert start distance
        if (dist <= startDist && dist >= 30f) {
            // Calculate interval step (e.g. for interval 75m, steps are: ... 3=225m, 2=150m, 1=75m)
            val step = (dist / interval).toInt()
            if (!announcedSet.contains(step)) {
                announcedSet.add(step)

                val roundedMeters = (step * interval).coerceAtLeast(interval)
                val isUrgent = isOverspeed || roundedMeters <= 150

                val announcementText = buildAlertText(
                    language = currentSettings.language,
                    distanceMeters = roundedMeters,
                    speedLimit = limit,
                    isOverspeed = isOverspeed
                )

                triggerAnnouncement(
                    text = announcementText,
                    isUrgent = isUrgent
                )
            }
        }
    }

    private fun buildAlertText(
        language: VoiceLanguage,
        distanceMeters: Int,
        speedLimit: Int,
        isOverspeed: Boolean
    ): String {
        return when (language) {
            VoiceLanguage.ENGLISH -> {
                if (isOverspeed) {
                    "Warning! Slow down! Speed camera in $distanceMeters meters, speed limit $speedLimit kilometers per hour!"
                } else {
                    "Speed camera in $distanceMeters meters, speed limit $speedLimit."
                }
            }
            VoiceLanguage.ARABIC -> {
                if (isOverspeed) {
                    "انتبه! خفف السرعة! كاميرا سرعة بعد $distanceMeters متر، السرعة المحددة $speedLimit كيلومتر في الساعة!"
                } else {
                    "كاميرا سرعة بعد $distanceMeters متر، السرعة المحددة $speedLimit."
                }
            }
            VoiceLanguage.HINDI -> {
                if (isOverspeed) {
                    "सावधान! गति धीमी करें! $distanceMeters मीटर में स्पीड कैमरा, गति सीमा $speedLimit किलोमीटर प्रति घंटा!"
                } else {
                    "$distanceMeters मीटर में स्पीड कैमरा, गति सीमा $speedLimit."
                }
            }
        }
    }

    private fun getPassedText(language: VoiceLanguage): String {
        return when (language) {
            VoiceLanguage.ENGLISH -> "Camera passed. Safe driving."
            VoiceLanguage.ARABIC -> "تم تجاوز الكاميرا. قيادة آمنة."
            VoiceLanguage.HINDI -> "स्पीड कैमरा पार हो गया। सुरक्षित यात्रा।"
        }
    }

    private fun triggerAnnouncement(text: String, isUrgent: Boolean) {
        if (currentSettings.soundEnabled) {
            if (isUrgent) {
                playUrgentAlarm()
            } else {
                playWarningBeep()
            }
        }

        if (currentSettings.vibrateEnabled) {
            vibrateAlert(isUrgent)
        }

        if (currentSettings.voiceEnabled) {
            speak(text, isUrgent)
        }
    }

    fun speak(text: String, flushCurrent: Boolean = false) {
        if (!isTtsReady || !currentSettings.voiceEnabled) return
        val queueMode = if (flushCurrent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(text, queueMode, null, "speed_cam_${System.currentTimeMillis()}")
    }

    fun playWarningBeep() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playUrgentAlarm() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun vibrateAlert(isUrgent: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isUrgent) {
                    VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 200, 100, 300), -1)
                } else {
                    VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator?.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(if (isUrgent) 500 else 200)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun cleanupDistantCameras() {
        if (cameraAnnouncedIntervals.size > 25) {
            cameraAnnouncedIntervals.clear()
            cameraMinDistance.clear()
        }
    }

    fun resetState() {
        cameraAnnouncedIntervals.clear()
        cameraMinDistance.clear()
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        toneGenerator?.release()
        toneGenerator = null
    }
}
