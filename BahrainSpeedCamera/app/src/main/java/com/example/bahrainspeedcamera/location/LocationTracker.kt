package com.example.bahrainspeedcamera.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.bahrainspeedcamera.engine.AlertEngine

data class Fix(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val heading: Float,
    val accuracyMeters: Float,
)

/** Reads the phone's GPS directly, so it also works on phones without Google services. */
class LocationTracker(context: Context, private val onFix: (Fix) -> Unit) {
    private val app = context.applicationContext
    private val manager = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var active = false
    private var heading = 0f
    private var anchor: Location? = null
    private var previous: Location? = null

    /** When the last usable fix arrived, on the elapsed-time clock. 0 before the first one. */
    var lastFixAt = 0L
        private set

    val hasPermission: Boolean
        get() = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    val isGpsOn: Boolean
        get() = runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = handle(location)
        // Android 10 and older call these, and crash if they're missing.
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (active) return true
        if (!hasPermission) return false
        active = runCatching {
            // No minimum distance: a parked car must still report that its speed dropped to zero.
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, listener, Looper.getMainLooper())
        }.isSuccess
        return active
    }

    fun stop() {
        if (active) manager.removeUpdates(listener)
        active = false
        anchor = null
        previous = null
        lastFixAt = 0L
    }

    private fun handle(loc: Location) {
        if (loc.hasAccuracy() && loc.accuracy > 100f) return
        val prev = previous
        val speed = when {
            loc.hasSpeed() -> loc.speed
            prev != null && loc.elapsedRealtimeNanos > prev.elapsedRealtimeNanos ->
                prev.distanceTo(loc) / ((loc.elapsedRealtimeNanos - prev.elapsedRealtimeNanos) / 1e9f)
            else -> 0f
        } * 3.6f
        previous = loc

        // Keep the last heading while slow: GPS heading is random when the car stands still.
        val from = anchor ?: loc.also { anchor = it }
        val moved = from.distanceTo(loc)
        if (moved > 12f) {
            heading = if (loc.hasBearing() && loc.bearing != 0f) loc.bearing
            else AlertEngine.bearingTo(from.latitude, from.longitude, loc.latitude, loc.longitude)
            anchor = loc
        } else if (loc.hasBearing() && loc.bearing != 0f && speed >= AlertEngine.MOVING_KMH) {
            heading = loc.bearing
        }

        lastFixAt = SystemClock.elapsedRealtime()
        onFix(Fix(loc.latitude, loc.longitude, if (speed < 2f) 0f else speed, heading, if (loc.hasAccuracy()) loc.accuracy else 0f))
    }
}
