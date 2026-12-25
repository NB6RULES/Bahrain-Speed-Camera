package com.example.bahrainspeedcamera.engine

import com.example.bahrainspeedcamera.data.NearbyCamera
import com.example.bahrainspeedcamera.data.SpeedCamera
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object AlertEngine {
    const val RADAR_RANGE_M = 1000f

    /** Below this the GPS heading means nothing, so no camera counts as ahead. */
    const val MOVING_KMH = 10f

    private const val EARTH_RADIUS_M = 6371000.0

    fun distanceBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return (2 * EARTH_RADIUS_M * asin(sqrt(a.coerceIn(0.0, 1.0)))).toFloat()
    }

    /** Initial bearing in degrees, 0 to 360. */
    fun bearingTo(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dLon)
        return ((Math.toDegrees(atan2(y, x)) + 360) % 360).toFloat()
    }

    /** Smallest angle between two headings, 0 to 180. */
    fun angleBetween(a: Float, b: Float): Float = abs(((b - a + 540f) % 360f) - 180f)

    /**
     * A camera is ahead when it's within 50 degrees of the heading. Close to it the angle opens up,
     * because a camera beside the road swings sideways just before you pass it.
     */
    fun isAhead(heading: Float, bearingToCamera: Float, distanceMeters: Float): Boolean {
        val limit = if (distanceMeters < 120f) 80f else 50f
        return angleBetween(heading, bearingToCamera) <= limit
    }

    /** True when the camera clearly watches traffic going the other way. Unknown directions are never skipped. */
    fun watchesOtherDirection(camera: SpeedCamera, heading: Float): Boolean =
        camera.facing?.let { angleBetween(heading, it) > 115f } ?: false

    /** Cameras in range, nearest first. */
    fun nearby(
        latitude: Double,
        longitude: Double,
        speedKmh: Float,
        heading: Float,
        cameras: List<SpeedCamera>,
        overspeedBufferKmh: Int = 0,
        facingOnly: Boolean = true,
        rangeMeters: Float = RADAR_RANGE_M,
    ): List<NearbyCamera> = cameras.mapNotNull { camera ->
        val distance = distanceBetween(latitude, longitude, camera.latitude, camera.longitude)
        if (distance > rangeMeters) return@mapNotNull null
        val bearing = bearingTo(latitude, longitude, camera.latitude, camera.longitude)
        NearbyCamera(
            camera = camera,
            distanceMeters = distance,
            bearing = bearing,
            isAhead = speedKmh >= MOVING_KMH &&
                isAhead(heading, bearing, distance) &&
                !(facingOnly && watchesOtherDirection(camera, heading)),
            isOverLimit = speedKmh > camera.speedLimit + overspeedBufferKmh,
        )
    }.sortedBy { it.distanceMeters }
}
