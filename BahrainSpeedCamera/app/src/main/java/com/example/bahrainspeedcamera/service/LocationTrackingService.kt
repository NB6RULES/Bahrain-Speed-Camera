package com.example.bahrainspeedcamera.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.bahrainspeedcamera.MainActivity
import com.example.bahrainspeedcamera.R
import com.example.bahrainspeedcamera.audio.VoiceAlertManager
import com.example.bahrainspeedcamera.data.CameraProximityAlert
import com.example.bahrainspeedcamera.data.CameraRepository
import com.example.bahrainspeedcamera.engine.AlertEngine
import com.example.bahrainspeedcamera.location.LocationTracker
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

class LocationTrackingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var locationTracker: LocationTracker
    private lateinit var voiceAlertManager: VoiceAlertManager
    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onCreate() {
        super.onCreate()
        locationTracker = LocationTracker(this)
        voiceAlertManager = VoiceAlertManager(this)

        createNotificationChannel()
        startForegroundWithNotification("Monitoring Bahrain Speed Cameras", "GPS Active")

        val allCameras = CameraRepository.getCameras(this)

        serviceScope.launch {
            locationTracker.locationState.collectLatest { locState ->
                val alerts = AlertEngine.evaluateNearbyCameras(
                    userLat = locState.latitude,
                    userLon = locState.longitude,
                    userSpeedKmh = locState.speedKmh,
                    userBearing = locState.bearing,
                    cameras = allCameras
                )

                val closestAlert: CameraProximityAlert? = alerts.firstOrNull { it.isAhead }
                voiceAlertManager.processAlert(closestAlert, locState.speedKmh)

                updateNotification(locState.speedKmh, closestAlert)
            }
        }

        locationTracker.startGpsTracking()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Speed Camera Proximity Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live speed camera proximity alerts and radar tracking"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun startForegroundWithNotification(title: String, content: String) {
        val notification = buildNotification(title, content)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(title: String, content: String): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(speedKmh: Float, closestAlert: CameraProximityAlert?) {
        val title = "Current Speed: ${speedKmh.toInt()} km/h"
        val content = if (closestAlert != null && closestAlert.isAhead) {
            val dist = closestAlert.distanceMeters.toInt()
            val limit = closestAlert.camera.speedLimit
            if (closestAlert.isOverspeed) {
                "⚠️ SLOW DOWN! Camera in ${dist}m (Limit: $limit km/h)"
            } else {
                "Camera in ${dist}m (Limit: $limit km/h)"
            }
        } else {
            "Road Clear • Driving within limits"
        }

        notificationManager.notify(NOTIFICATION_ID, buildNotification(title, content))
    }

    override fun onDestroy() {
        super.onDestroy()
        locationTracker.cleanup()
        voiceAlertManager.destroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "bahrain_speed_camera_channel"
        const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java)
            context.stopService(intent)
        }
    }
}
