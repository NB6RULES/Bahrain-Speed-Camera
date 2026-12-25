package com.example.bahrainspeedcamera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.bahrainspeedcamera.BuildConfig
import com.example.bahrainspeedcamera.theme.Sign
import com.example.bahrainspeedcamera.update.UpdateState

private fun title(s: UpdateState): String = when (s) {
    UpdateState.Unknown -> "Version ${BuildConfig.VERSION_NAME}"
    UpdateState.Checking -> "Checking for updates"
    UpdateState.UpToDate -> "You have the latest version"
    is UpdateState.Available -> "Version ${s.release.version} is available"
    is UpdateState.Downloading -> "Downloading version ${s.release.version}, ${s.percent}%"
    is UpdateState.Ready -> "Version ${s.release.version} is ready to install"
    is UpdateState.Installing -> "Installing version ${s.release.version}"
    is UpdateState.Failed -> s.message
}

/** Strip at the top of every tab. The caller hides it while the car is moving. */
@Composable
fun UpdateBanner(state: UpdateState, onUpdate: () -> Unit) {
    if (state.pending == null) return
    Row(
        Modifier.fillMaxWidth().background(Sign.Raised).padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title(state), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        if (state !is UpdateState.Downloading && state !is UpdateState.Installing) {
            Spacer(Modifier.width(12.dp))
            MainButton(if (state is UpdateState.Failed) "Try again" else "Update", onClick = onUpdate)
        }
    }
}

@Composable
fun UpdateSettings(
    state: UpdateState, auto: Boolean, needsPermission: Boolean,
    onAuto: (Boolean) -> Unit, onCheck: () -> Unit, onUpdate: () -> Unit, onAllow: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        SettingLabel(title(state), "Installed version ${BuildConfig.VERSION_NAME}".takeIf { state != UpdateState.Unknown })
        if (state is UpdateState.Downloading) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator({ state.percent / 100f }, Modifier.fillMaxWidth(), color = Color.White, trackColor = Sign.Raised)
        }
        state.pending?.notes?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Sign.Soft, maxLines = 14)
        }
        val busy = state is UpdateState.Checking || state is UpdateState.Downloading || state is UpdateState.Installing
        ButtonRow {
            if (state.pending != null) {
                MainButton(if (state is UpdateState.Failed) "Try again" else "Update", enabled = !busy, onClick = onUpdate)
            } else {
                SideButton("Check for updates", enabled = !busy, onClick = onCheck)
            }
        }
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            "Update automatically", "Downloads on Wi-Fi and installs when you're not using the app", auto, onAuto,
        )
        if (auto && needsPermission) {
            Text(
                "Allow this app to install its own updates. Without that, Android asks you to confirm each one.",
                style = MaterialTheme.typography.bodyMedium, color = Sign.Amber,
            )
            ButtonRow { SideButton("Allow installs", onClick = onAllow) }
        }
    }
}
