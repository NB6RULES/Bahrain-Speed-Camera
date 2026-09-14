package com.example.bahrainspeedcamera.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bahrainspeedcamera.audio.VoiceAlertManager
import com.example.bahrainspeedcamera.data.*
import com.example.bahrainspeedcamera.engine.AlertEngine
import com.example.bahrainspeedcamera.location.*
import com.example.bahrainspeedcamera.service.LocationTrackingService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainScreenViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    val locationTracker = LocationTracker(context)
    val voiceAlertManager = VoiceAlertManager(context)
    val settingsManager = SettingsManager(context)
    val updateManager = com.example.bahrainspeedcamera.update.UpdateManager(context)

    val settings: StateFlow<AppSettings> = settingsManager.settings
    val latestRelease: StateFlow<com.example.bahrainspeedcamera.update.ReleaseInfo?> = updateManager.latestRelease
    val downloadState: StateFlow<com.example.bahrainspeedcamera.update.UpdateDownloadState> = updateManager.downloadState

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    val allCameras: List<SpeedCamera> = CameraRepository.getCameras(context)

    val locationState: StateFlow<UserLocationState> = locationTracker.locationState

    private val _selectedRoute = MutableStateFlow(SimulationManager.routes[0])
    val selectedRoute: StateFlow<SimRoute> = _selectedRoute.asStateFlow()

    private val _simSpeedKmh = MutableStateFlow(SimulationManager.routes[0].defaultSpeedKmh)
    val simSpeedKmh: StateFlow<Float> = _simSpeedKmh.asStateFlow()

    private val _selectedTab = MutableStateFlow(0) // 0: HUD, 1: Radar, 2: Cameras, 3: Simulator, 4: Settings
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Calculated alerts flow
    val nearbyAlerts: StateFlow<List<CameraProximityAlert>> = locationState
        .map { loc ->
            AlertEngine.evaluateNearbyCameras(
                userLat = loc.latitude,
                userLon = loc.longitude,
                userSpeedKmh = loc.speedKmh,
                userBearing = loc.bearing,
                cameras = allCameras,
                maxRadiusMeters = settings.value.startDistanceMeters.toFloat().coerceAtLeast(1000f)
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeAlert: StateFlow<CameraProximityAlert?> = nearbyAlerts
        .map { alerts -> alerts.firstOrNull { it.isAhead } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Sync settings with voice manager
        viewModelScope.launch {
            settings.collectLatest { s ->
                voiceAlertManager.currentSettings = s
            }
        }

        // Collect active alert and process voice/sound announcements
        viewModelScope.launch {
            combine(activeAlert, locationState) { alert, loc ->
                Pair(alert, loc.speedKmh)
            }.collectLatest { (alert, speedKmh) ->
                voiceAlertManager.processAlert(alert, speedKmh)
            }
        }

        // Start real GPS by default
        locationTracker.startGpsTracking()

        // Check for updates on startup
        viewModelScope.launch {
            val info = updateManager.checkForUpdates()
            if (info != null && info.isUpdateAvailable) {
                _showUpdateDialog.value = true
            }
        }
    }

    fun checkForUpdatesManually() {
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            val info = updateManager.checkForUpdates()
            _isCheckingUpdate.value = false
            if (info != null && info.isUpdateAvailable) {
                _showUpdateDialog.value = true
            }
        }
    }

    fun downloadAndInstallUpdate(url: String) {
        viewModelScope.launch {
            updateManager.downloadAndInstall(url)
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun openUpdateDialog() {
        _showUpdateDialog.value = true
    }

    fun selectTab(tab: Int) {
        _selectedTab.value = tab
    }

    fun startGpsMode() {
        locationTracker.startGpsTracking()
        LocationTrackingService.start(context)
    }

    fun startSimulation(route: SimRoute = _selectedRoute.value, speed: Float = _simSpeedKmh.value) {
        _selectedRoute.value = route
        _simSpeedKmh.value = speed
        voiceAlertManager.resetState()
        locationTracker.startSimulation(route, speed)
    }

    fun stopSimulation() {
        locationTracker.stopSimulation()
        locationTracker.startGpsTracking()
    }

    fun updateSimSpeed(newSpeed: Float) {
        _simSpeedKmh.value = newSpeed
        if (locationState.value.isSimulated) {
            locationTracker.setSimulatedSpeed(newSpeed)
        }
    }

    fun simulateNearCamera(camera: SpeedCamera) {
        val startLat = camera.latitude - 0.0035
        val startLon = camera.longitude - 0.0035

        val customRoute = SimRoute(
            id = "custom_${camera.id}",
            name = "Approach ${camera.code}",
            description = "Simulated approach to ${camera.road}",
            defaultSpeedKmh = (camera.speedLimit + 15).toFloat(),
            speedLimit = camera.speedLimit,
            waypoints = listOf(
                SimWaypoint(startLat, startLon),
                SimWaypoint(startLat + 0.0015, startLon + 0.0015),
                SimWaypoint(camera.latitude, camera.longitude),
                SimWaypoint(camera.latitude + 0.002, camera.longitude + 0.002)
            )
        )

        startSimulation(customRoute, customRoute.defaultSpeedKmh)
        _selectedTab.value = 0 // Switch to HUD
    }

    fun testVoiceSpeech() {
        voiceAlertManager.playUrgentAlarm()
        val lang = settings.value.language
        val sample = when (lang) {
            VoiceLanguage.ENGLISH ->
                "Warning! Slow down! Speed camera approaching in 150 meters, speed limit 100 kilometers per hour!"
            VoiceLanguage.ARABIC ->
                "انتبه! خفف السرعة! كاميرا سرعة بعد 150 متر، السرعة المحددة 100 كيلومتر في الساعة!"
            VoiceLanguage.HINDI ->
                "सावधान! गति धीमी करें! 150 मीटर में स्पीड कैमरा है, गति सीमा 100 किलोमीटर प्रति घंटा!"
        }
        voiceAlertManager.speak(sample, flushCurrent = true)
    }

    fun setLanguage(lang: VoiceLanguage) {
        settingsManager.setLanguage(lang)
    }

    fun setStartDistance(meters: Int) {
        settingsManager.setStartDistance(meters)
    }

    fun setIntervalMeters(meters: Int) {
        settingsManager.setIntervalMeters(meters)
    }

    fun setOverspeedBuffer(bufferKmh: Int) {
        settingsManager.setOverspeedBuffer(bufferKmh)
    }

    fun toggleVoice() {
        settingsManager.setVoiceEnabled(!settings.value.voiceEnabled)
    }

    fun toggleSound() {
        settingsManager.setSoundEnabled(!settings.value.soundEnabled)
    }

    fun setSoundEnabled(enabled: Boolean) {
        settingsManager.setSoundEnabled(enabled)
    }

    fun setVibrateEnabled(enabled: Boolean) {
        settingsManager.setVibrateEnabled(enabled)
    }

    override fun onCleared() {
        super.onCleared()
        locationTracker.cleanup()
        voiceAlertManager.destroy()
    }
}
