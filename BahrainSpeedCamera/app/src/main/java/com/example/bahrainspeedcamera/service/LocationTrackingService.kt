package com.example.bahrainspeedcamera.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.bahrainspeedcamera.App
import com.example.bahrainspeedcamera.MainActivity
import com.example.bahrainspeedcamera.Notifications
import com.example.bahrainspeedcamera.R
import com.example.bahrainspeedcamera.drive.DriveState
import com.example.bahrainspeedcamera.drive.DriveStatus
import com.example.bahrainspeedcamera.engine.AnnouncementPlanner
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Keeps the drive session alive with the screen off or another app open. All alert logic is in DriveSession. */
class LocationTrackingService : Service() {
    private val scope = MainScope()
    private val session get() = (application as App).session

    override fun onCreate() {
        super.onCreate()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        try {
            ServiceCompat.startForeground(this, Notifications.ID_DRIVE, build("Watching for speed cameras", ""), type)
        } catch (e: Exception) {
            // Android refuses without location permission or from the background. The open app still works.
            Log.w("SpeedCamera", "Background driving unavailable", e)
            stopSelf()
            return
        }
        scope.launch { session.state.first { it.status == DriveStatus.STOPPED }; quit() }
        scope.launch {
            session.state.map(::describe).distinctUntilChanged().collect { (title, text) ->
                Notifications.show(this@LocationTrackingService, Notifications.ID_DRIVE, build(title, text))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) quit()
        return START_NOT_STICKY
    }

    /** Swiping the app away ends the drive, so GPS doesn't keep draining the battery. */
    override fun onTaskRemoved(rootIntent: Intent?) = quit()

    private fun quit() {
        session.stop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun describe(s: DriveState): Pair<String, String> {
        val ahead = s.ahead
        return when {
            ahead != null -> {
                val distance = AnnouncementPlanner.spoken(ahead.distanceMeters)
                (if (ahead.isOverLimit) "Slow down: camera in $distance m" else "Camera in $distance m") to
                    "Limit ${ahead.camera.speedLimit}. ${ahead.camera.road}"
            }
            s.status == DriveStatus.GPS_OFF -> "Location is off" to "Turn it on to get camera alerts"
            s.status == DriveStatus.SEARCHING -> "Looking for GPS" to "Alerts start once there's a signal"
            else -> "Watching for speed cameras" to "No camera ahead"
        }
    }

    private fun build(title: String, text: String): Notification =
        NotificationCompat.Builder(this, Notifications.CHANNEL_DRIVE)
            .setSmallIcon(R.drawable.ic_stat_camera)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(MainActivity.pendingIntent(this))
            .addAction(
                0, "Stop",
                PendingIntent.getService(
                    this, 0, Intent(this, LocationTrackingService::class.java).setAction(ACTION_STOP),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    companion object {
        private const val ACTION_STOP = "stop"

        fun start(context: Context) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, LocationTrackingService::class.java)) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LocationTrackingService::class.java))
        }
    }
}
