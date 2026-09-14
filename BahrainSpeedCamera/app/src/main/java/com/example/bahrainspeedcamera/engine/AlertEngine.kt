package com.example.bahrainspeedcamera.engine

import android.location.Location
import com.example.bahrainspeedcamera.data.AlertLevel
import com.example.bahrainspeedcamera.data.CameraProximityAlert
import com.example.bahrainspeedcamera.data.SpeedCamera
import kotlin.math.*

object AlertEngine {

    private const val EARTH_RADIUS_METERS = 6371000.0

    /**
     * Computes distance in meters between two GPS coordinates using Haversine formula.
     */
    fun distanceBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (EARTH_RADIUS_METERS * c).toFloat()
    }

    /**
     * Computes initial bearing from (lat1, lon1) towards (lat2, lon2) in degrees [0, 360).
     */
    fun bearingTo(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val lat1Rad = Math.toRadians(lat1)
        val lat2Rad = Math.toRadians(lat2)
        val dLonRad = Math.toRadians(lon2 - lon1)

        val y = sin(dLonRad) * cos(lat2Rad)
        val x = cos(lat1Rad) * sin(lat2Rad) - sin(lat1Rad) * cos(lat2Rad) * cos(dLonRad)
        val degrees = Math.toDegrees(atan2(y, x))
        return ((degrees + 360) % 360).toFloat()
    }

    /**
     * Checks if camera is in front of the vehicle heading.
     * If user speed is low (< 7 km/h) or bearing is unknown, default to true.
     */
    fun isCameraAhead(userBearing: Float, bearingToCamera: Float, userSpeedKmh: Float): Boolean {
        if (userSpeedKmh < 7f) return true
        val diff = abs(((bearingToCamera - userBearing + 180 + 360) % 360) - 180)
        return diff <= 85f // Within an 85-degree cone of the heading
    }

    /**
     * Analyzes all cameras against the current user position and speed.
     * Returns a list of nearby camera alerts sorted by distance.
     */
    fun evaluateNearbyCameras(
        userLat: Double,
        userLon: Double,
        userSpeedKmh: Float,
        userBearing: Float,
        cameras: List<SpeedCamera>,
        maxRadiusMeters: Float = 1000f
    ): List<CameraProximityAlert> {
        val alerts = mutableListOf<CameraProximityAlert>()

        for (camera in cameras) {
            val dist = distanceBetween(userLat, userLon, camera.latitude, camera.longitude)
            if (dist <= maxRadiusMeters) {
                val bearing = bearingTo(userLat, userLon, camera.latitude, camera.longitude)
                val ahead = isCameraAhead(userBearing, bearing, userSpeedKmh)

                val speedDelta = userSpeedKmh - camera.speedLimit
                val isOverspeed = speedDelta > 0f

                val alertLevel = when {
                    !ahead -> AlertLevel.NONE
                    dist <= 200f -> if (isOverspeed) AlertLevel.CRITICAL else AlertLevel.WARNING
                    dist <= 400f -> if (isOverspeed) AlertLevel.WARNING else AlertLevel.AWARENESS
                    dist <= 600f -> AlertLevel.AWARENESS
                    else -> AlertLevel.NONE
                }

                alerts.add(
                    CameraProximityAlert(
                        camera = camera,
                        distanceMeters = dist,
                        bearingToCamera = bearing,
                        isAhead = ahead,
                        isOverspeed = isOverspeed,
                        speedDelta = speedDelta,
                        alertLevel = alertLevel
                    )
                )
            }
        }

        // Sort by distance ascending
        return alerts.sortedBy { it.distanceMeters }
    }
}
