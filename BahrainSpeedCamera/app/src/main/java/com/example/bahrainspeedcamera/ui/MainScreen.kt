package com.example.bahrainspeedcamera.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bahrainspeedcamera.App
import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.service.LocationTrackingService
import com.example.bahrainspeedcamera.theme.Sign

enum class Tab(val label: String, val icon: ImageVector) {
    DRIVE("Drive", Icons.Filled.Speed),
    RADAR("Radar", Icons.Filled.Radar),
    CAMERAS("Cameras", Icons.Filled.Map),
    SETTINGS("Settings", Icons.Filled.Settings),
}

@Composable
fun MainScreen(app: App, tab: Tab, onTab: (Tab) -> Unit, onAllowLocation: () -> Unit) {
    val session = app.session
    val state by session.state.collectAsStateWithLifecycle()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val voice by session.voice.status.collectAsStateWithLifecycle()
    val update by app.updates.state.collectAsStateWithLifecycle()

    BackHandler(enabled = tab != Tab.DRIVE) { onTab(Tab.DRIVE) }
    val testDrive = { camera: SpeedCamera, speed: Float -> session.startTestDrive(camera, speed); onTab(Tab.DRIVE) }

    Scaffold(
        containerColor = Sign.Night,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(containerColor = Sign.Panel) {
                for (t in Tab.entries) NavigationBarItem(
                    selected = t == tab, onClick = { onTab(t) },
                    icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Sign.Ink, selectedTextColor = Sign.Ink, indicatorColor = Sign.Raised,
                        unselectedIconColor = Sign.Soft, unselectedTextColor = Sign.Soft,
                    ),
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            if (!state.isMoving && tab != Tab.SETTINGS) UpdateBanner(update) { app.updates.updateNow() }
            when (tab) {
                Tab.DRIVE -> DriveScreen(
                    state, settings,
                    onToggleVoice = {
                        app.settings.update { it.copy(voiceEnabled = !it.voiceEnabled) }
                        if (!app.settings.settings.value.voiceEnabled) session.voice.stopSpeaking()
                    },
                    onAllowLocation = onAllowLocation,
                    onStart = { session.start(); LocationTrackingService.start(app) },
                    onTestSpeed = session::setTestSpeed,
                    onEndTest = session::endTestDrive,
                )
                Tab.RADAR -> RadarScreen(state)
                Tab.CAMERAS -> CamerasScreen(session.cameras, state.fix) { testDrive(it, it.speedLimit + 15f) }
                Tab.SETTINGS -> SettingsScreen(
                    settings, voice, session.cameras,
                    onChange = app.settings::update,
                    onPreview = session::previewVoice,
                    onTestDrive = testDrive,
                ) {
                    UpdateSettings(
                        update, settings.autoUpdate, needsPermission = !app.updates.canInstall,
                        onAuto = { on -> app.settings.update { it.copy(autoUpdate = on) } },
                        onCheck = { app.updates.checkNow() },
                        onUpdate = { app.updates.updateNow() },
                        onAllow = { app.updates.openInstallPermission() },
                    )
                }
            }
        }
    }
}
