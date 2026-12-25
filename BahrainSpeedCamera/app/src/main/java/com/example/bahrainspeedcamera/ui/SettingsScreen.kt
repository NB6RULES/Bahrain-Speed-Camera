package com.example.bahrainspeedcamera.ui

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.bahrainspeedcamera.audio.VoiceStatus
import com.example.bahrainspeedcamera.data.AppSettings
import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.data.VoiceLanguage
import com.example.bahrainspeedcamera.theme.Sign
import com.example.bahrainspeedcamera.update.UpdateManager

@Composable
fun SettingsScreen(
    settings: AppSettings,
    voice: VoiceStatus,
    cameras: List<SpeedCamera>,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onPreview: () -> Unit,
    onTestDrive: (SpeedCamera, Float) -> Unit,
    updates: @Composable () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Section("Voice", Modifier.padding(top = 0.dp)) {
            Choices(VoiceLanguage.entries.map { it to it.displayName }, settings.language, { v -> onChange { it.copy(language = v) } })
            when (voice) {
                VoiceStatus.LANGUAGE_MISSING -> {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "This phone has no ${settings.language.englishName} voice yet, so alerts are spoken in English.",
                        style = MaterialTheme.typography.bodyMedium, color = Sign.Amber,
                    )
                }
                VoiceStatus.UNAVAILABLE -> {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "This phone has no speech engine. You'll still get sounds and vibration.",
                        style = MaterialTheme.typography.bodyMedium, color = Sign.Amber,
                    )
                }
                else -> Unit
            }
            ButtonRow {
                SideButton("Play example", onClick = onPreview)
                if (voice == VoiceStatus.LANGUAGE_MISSING) SideButton("Get voice") {
                    runCatching {
                        context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            ToggleRow("Spoken alerts", null, settings.voiceEnabled) { v -> onChange { it.copy(voiceEnabled = v) } }
            ToggleRow("Alert sounds", null, settings.soundEnabled) { v -> onChange { it.copy(soundEnabled = v) } }
            ToggleRow("Vibration", null, settings.vibrateEnabled) { v -> onChange { it.copy(vibrateEnabled = v) } }
        }

        Section("Alerts") {
            SettingLabel("First warning", "Meters before the camera")
            Spacer(Modifier.height(8.dp))
            Choices(listOf(300, 500, 600, 800, 1000).map { it to "$it" }, settings.startDistanceMeters, { v -> onChange { it.copy(startDistanceMeters = v) } })
            Spacer(Modifier.height(18.dp))
            SettingLabel("Repeat every", "Meters between distance updates")
            Spacer(Modifier.height(8.dp))
            Choices(listOf(50, 75, 100, 150).map { it to "$it" }, settings.intervalMeters, { v -> onChange { it.copy(intervalMeters = v) } })
            Spacer(Modifier.height(18.dp))
            SettingLabel("Say “slow down” when over by", "km/h above the limit")
            Spacer(Modifier.height(8.dp))
            Choices(listOf(0, 3, 5, 10).map { it to "$it" }, settings.overspeedBufferKmh, { v -> onChange { it.copy(overspeedBufferKmh = v) } })
            Spacer(Modifier.height(10.dp))
            ToggleRow(
                "Only cameras for my direction", "Skips cameras that watch the opposite side of the road",
                settings.facingOnly,
            ) { v -> onChange { it.copy(facingOnly = v) } }
        }

        Section("Test drive") {
            Text(
                "Hear the alerts without driving. The app pretends to pass a real camera.",
                style = MaterialTheme.typography.bodyLarge, color = Sign.Soft,
            )
            Spacer(Modifier.height(4.dp))
            for ((code, speed, label) in TESTS) {
                val camera = cameras.firstOrNull { it.code == code } ?: continue
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LimitSign(camera.speedLimit, 44.dp)
                    Spacer(Modifier.width(14.dp))
                    SettingLabel(label, "$speed km/h", Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    SideButton("Start") { onTestDrive(camera, speed.toFloat()) }
                }
            }
        }

        Section("App updates") { updates() }

        Section("About") {
            Text(
                "${cameras.size} camera locations and limits, stored on this phone. Cameras can move or change, so always follow the signs on the road.",
                style = MaterialTheme.typography.bodyLarge, color = Sign.Soft,
            )
            ButtonRow {
                SideButton("Open GitHub page") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateManager.REPO_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

private val TESTS = listOf(
    Triple("CW08-S", 85, "Within the limit, Sheikh Isa Causeway"),
    Triple("X199-W", 115, "Too fast, 16th December Avenue"),
    Triple("SK10-N", 135, "Too fast, Sheikh Khalifa Highway"),
)
