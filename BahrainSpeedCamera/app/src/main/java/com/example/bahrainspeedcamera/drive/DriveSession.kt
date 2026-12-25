package com.example.bahrainspeedcamera.drive

import android.content.Context
import android.os.SystemClock
import com.example.bahrainspeedcamera.audio.VoiceAlertManager
import com.example.bahrainspeedcamera.data.CameraRepository
import com.example.bahrainspeedcamera.data.NearbyCamera
import com.example.bahrainspeedcamera.data.SettingsManager
import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.engine.AlertEngine
import com.example.bahrainspeedcamera.engine.Announcement
import com.example.bahrainspeedcamera.engine.AnnouncementPlanner
import com.example.bahrainspeedcamera.location.Fix
import com.example.bahrainspeedcamera.location.LocationTracker
import com.example.bahrainspeedcamera.location.TestDrive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class DriveStatus { STOPPED, NEEDS_PERMISSION, GPS_OFF, SEARCHING, LIVE, TEST }

data class DriveState(
    val status: DriveStatus = DriveStatus.STOPPED,
    /** Null until there is a current position. Never a made-up default. */
    val fix: Fix? = null,
    val nearby: List<NearbyCamera> = emptyList(),
    /** Closest camera whatever the distance or direction. */
    val closest: Pair<SpeedCamera, Float>? = null,
    val testCamera: SpeedCamera? = null,
    val testSpeedKmh: Float = 0f,
) {
    val ahead: NearbyCamera? get() = nearby.firstOrNull { it.isAhead }
    val isMoving: Boolean get() = status == DriveStatus.LIVE && (fix?.speedKmh ?: 0f) >= AlertEngine.MOVING_KMH
}

/**
 * The one place that turns positions into alerts. The screens and the background service both read
 * from it, so a camera is only ever announced once.
 */
class DriveSession(
    context: Context,
    private val settings: SettingsManager,
    private val isOnScreen: () -> Boolean,
) {
    private val app = context.applicationContext
    private val scope: CoroutineScope = MainScope()
    private val planner = AnnouncementPlanner()
    private val tracker = LocationTracker(app, ::onGpsFix)
    val voice = VoiceAlertManager(app)
    val cameras: List<SpeedCamera> = CameraRepository.getCameras(app)

    private val _state = MutableStateFlow(DriveState())
    val state: StateFlow<DriveState> = _state

    private var running = false
    private var lastActiveAt = 0L
    private var watchdog: Job? = null
    private var testJob: Job? = null

    init {
        scope.launch {
            settings.settings.map { it.language }.distinctUntilChanged().collect { voice.setLanguage(it) }
        }
    }

    fun start() {
        if (running) return
        running = true
        lastActiveAt = SystemClock.elapsedRealtime()
        watchdog = scope.launch {
            while (isActive) {
                if (testJob == null) checkGps()
                delay(1000)
            }
        }
    }

    fun stop() {
        running = false
        watchdog?.cancel()
        testJob?.cancel()
        testJob = null
        tracker.stop()
        planner.reset()
        voice.stopSpeaking()
        _state.value = DriveState()
    }

    /** Runs every second: starts GPS when it becomes possible and notices when the signal is lost. */
    private fun checkGps() {
        val status = when {
            !tracker.hasPermission -> { tracker.stop(); DriveStatus.NEEDS_PERMISSION }
            !tracker.isGpsOn -> DriveStatus.GPS_OFF
            !tracker.start() -> DriveStatus.GPS_OFF
            tracker.lastFixAt == 0L || SystemClock.elapsedRealtime() - tracker.lastFixAt > 6000 -> DriveStatus.SEARCHING
            else -> DriveStatus.LIVE
        }
        val shown = _state.value.status
        if (status != DriveStatus.LIVE && shown != status) _state.value = DriveState(status = status)
        // A fix is due any moment; STOPPED would close the background service.
        if (status == DriveStatus.LIVE && shown == DriveStatus.STOPPED) _state.value = DriveState(status = DriveStatus.SEARCHING)

        val now = SystemClock.elapsedRealtime()
        if (_state.value.isMoving || isOnScreen()) lastActiveAt = now
        else if (now - lastActiveAt > PARKED_TIMEOUT_MS) stop()
    }

    private fun onGpsFix(fix: Fix) {
        if (running && testJob == null) publish(fix, DriveStatus.LIVE)
    }

    fun startTestDrive(camera: SpeedCamera, speedKmh: Float) {
        testJob?.cancel()
        planner.reset()
        _state.value = DriveState(status = DriveStatus.TEST, testCamera = camera, testSpeedKmh = speedKmh)
        testJob = scope.launch {
            val drive = TestDrive(camera)
            while (isActive && !drive.finished) {
                val speed = _state.value.testSpeedKmh
                publish(drive.fix(speed), DriveStatus.TEST)
                delay(500)
                drive.advance(speed, 0.5f)
            }
            endTestDrive()
        }
    }

    fun setTestSpeed(speedKmh: Float) {
        if (testJob != null) _state.value = _state.value.copy(testSpeedKmh = speedKmh)
    }

    fun endTestDrive() {
        val job = testJob ?: return
        testJob = null
        planner.reset()
        // Drop the pretend position and speed straight away instead of leaving them on screen.
        _state.value = DriveState()
        if (running) checkGps()
        job.cancel()
    }

    fun previewVoice() {
        voice.play(Announcement.Approaching(300, 100, overLimit = true), settings.settings.value.copy(voiceEnabled = true))
    }

    private fun publish(fix: Fix, status: DriveStatus) {
        val s = settings.settings.value
        val nearby = AlertEngine.nearby(
            fix.latitude, fix.longitude, fix.speedKmh, fix.heading, cameras,
            overspeedBufferKmh = s.overspeedBufferKmh,
            facingOnly = s.facingOnly,
            // Wider than the longest alert distance, so a passed camera is still tracked on the way out.
            rangeMeters = 1300f,
        )
        _state.value = _state.value.copy(
            status = status,
            fix = fix,
            nearby = nearby.filter { it.distanceMeters <= AlertEngine.RADAR_RANGE_M },
            closest = cameras.map { it to AlertEngine.distanceBetween(fix.latitude, fix.longitude, it.latitude, it.longitude) }
                .minByOrNull { it.second },
        )
        planner.next(nearby, s.startDistanceMeters, s.intervalMeters, SystemClock.elapsedRealtime())
            ?.let { voice.play(it, s) }
    }

    private companion object {
        /** Parked in the background for this long ends the drive, to save battery. */
        const val PARKED_TIMEOUT_MS = 30 * 60 * 1000L
    }
}
