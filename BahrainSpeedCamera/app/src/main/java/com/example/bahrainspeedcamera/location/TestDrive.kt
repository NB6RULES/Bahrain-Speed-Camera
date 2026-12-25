package com.example.bahrainspeedcamera.location

import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.engine.AlertEngine
import kotlin.math.cos
import kotlin.math.sin

/** A pretend straight-line drive past one camera, in the direction it watches. */
class TestDrive(val camera: SpeedCamera, private val approachMeters: Float = 850f, private val beyondMeters: Float = 250f) {
    private val heading = camera.facing ?: 0f
    private var travelled = 0f

    val finished: Boolean get() = travelled >= approachMeters + beyondMeters

    fun advance(speedKmh: Float, seconds: Float) {
        travelled = (travelled + speedKmh / 3.6f * seconds).coerceAtMost(approachMeters + beyondMeters)
    }

    fun fix(speedKmh: Float): Fix {
        val along = travelled - approachMeters
        val rad = Math.toRadians(heading.toDouble())
        val north = along * cos(rad)
        val east = along * sin(rad)
        return Fix(
            latitude = camera.latitude + north / METERS_PER_DEGREE,
            longitude = camera.longitude + east / (METERS_PER_DEGREE * cos(Math.toRadians(camera.latitude))),
            speedKmh = speedKmh,
            heading = heading,
            accuracyMeters = 0f,
        )
    }

    companion object {
        private val METERS_PER_DEGREE =
            AlertEngine.distanceBetween(26.0, 50.5, 26.1, 50.5) * 10.0
    }
}
