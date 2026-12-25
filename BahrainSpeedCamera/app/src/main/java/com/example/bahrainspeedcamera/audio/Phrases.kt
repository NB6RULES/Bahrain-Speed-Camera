package com.example.bahrainspeedcamera.audio

import com.example.bahrainspeedcamera.data.VoiceLanguage
import com.example.bahrainspeedcamera.engine.Announcement

object Phrases {
    fun text(a: Announcement, language: VoiceLanguage): String = when (language) {
        VoiceLanguage.ENGLISH -> when (a) {
            is Announcement.Approaching ->
                (if (a.overLimit) "Slow down! " else "") + "Speed camera in ${a.meters} meters. Limit ${a.limit}."
            is Announcement.Countdown -> (if (a.overLimit) "Slow down! " else "") + "${a.meters} meters."
            Announcement.Passed -> "Camera passed."
        }
        VoiceLanguage.ARABIC -> when (a) {
            is Announcement.Approaching ->
                (if (a.overLimit) "خفف السرعة! " else "") + "كاميرا سرعة بعد ${a.meters} متر. السرعة المحددة ${a.limit}."
            is Announcement.Countdown -> (if (a.overLimit) "خفف السرعة! " else "") + "${a.meters} متر."
            Announcement.Passed -> "تم تجاوز الكاميرا."
        }
        VoiceLanguage.HINDI -> when (a) {
            is Announcement.Approaching ->
                (if (a.overLimit) "गति धीमी करें! " else "") + "${a.meters} मीटर में स्पीड कैमरा। गति सीमा ${a.limit}।"
            is Announcement.Countdown -> (if (a.overLimit) "गति धीमी करें! " else "") + "${a.meters} मीटर।"
            Announcement.Passed -> "कैमरा पार हो गया।"
        }
    }
}
