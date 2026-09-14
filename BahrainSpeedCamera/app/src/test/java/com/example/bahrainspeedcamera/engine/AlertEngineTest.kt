package com.example.bahrainspeedcamera.engine

import com.example.bahrainspeedcamera.data.AlertLevel
import com.example.bahrainspeedcamera.data.SpeedCamera
import org.junit.Assert.*
import org.junit.Test

class AlertEngineTest {

    @Test
    fun testDistanceCalculation() {
        // Known coordinates in Bahrain:
        // Point A: Shaikh Isa Causeway Camera (26.251301, 50.592755)
        // Point B: ~500m north-east (26.2550, 50.5963)
        val dist = AlertEngine.distanceBetween(26.251301, 50.592755, 26.2550, 50.5963)
        assertTrue("Distance should be around 500m", dist in 450f..600f)
    }

    @Test
    fun testBearingCalculation() {
        // Due North
        val bearingNorth = AlertEngine.bearingTo(26.0, 50.0, 27.0, 50.0)
        assertEquals(0f, bearingNorth, 1.0f)

        // Due East
        val bearingEast = AlertEngine.bearingTo(26.0, 50.0, 26.0, 51.0)
        assertEquals(90f, bearingEast, 2.0f)

        // Due South
        val bearingSouth = AlertEngine.bearingTo(26.0, 50.0, 25.0, 50.0)
        assertEquals(180f, bearingSouth, 1.0f)
    }

    @Test
    fun testIsCameraAhead() {
        // Vehicle heading North (0 degrees)
        // Camera bearing North (5 degrees) -> Ahead
        assertTrue(AlertEngine.isCameraAhead(0f, 5f, 80f))

        // Camera bearing South (180 degrees) -> Behind
        assertFalse(AlertEngine.isCameraAhead(0f, 180f, 80f))

        // Stationary or very low speed -> Should consider ahead
        assertTrue(AlertEngine.isCameraAhead(0f, 180f, 2f))
    }

    @Test
    fun testCriticalOverspeedAlert() {
        val camera = SpeedCamera(
            id = 1,
            name = "100 km/h | CW08-S",
            road = "Shaikh Isa Causeway",
            code = "CW08-S",
            speedLimit = 100,
            latitude = 26.251301,
            longitude = 50.592755,
            description = "Test camera"
        )

        // User is 150m away, driving towards camera at 115 km/h (overspeed)
        // Place user 150m North: approx +0.00135 degrees latitude
        val userLat = 26.251301 + 0.00135
        val userLon = 50.592755

        // Bearing to camera from north is South (180 degrees)
        val alerts = AlertEngine.evaluateNearbyCameras(
            userLat = userLat,
            userLon = userLon,
            userSpeedKmh = 115f,
            userBearing = 180f, // heading south towards camera
            cameras = listOf(camera)
        )

        assertEquals(1, alerts.size)
        val alert = alerts[0]
        assertTrue("Distance should be around 150m", alert.distanceMeters in 100f..200f)
        assertTrue("Should be ahead", alert.isAhead)
        assertTrue("Should be overspeed", alert.isOverspeed)
        assertEquals(15f, alert.speedDelta, 1.0f)
        assertEquals(AlertLevel.CRITICAL, alert.alertLevel)
    }

    @Test
    fun testNormalSpeedWarningAlert() {
        val camera = SpeedCamera(
            id = 1,
            name = "100 km/h | CW08-S",
            road = "Shaikh Isa Causeway",
            code = "CW08-S",
            speedLimit = 100,
            latitude = 26.251301,
            longitude = 50.592755,
            description = "Test camera"
        )

        // User is 150m away, driving at 85 km/h (safe speed under limit)
        val userLat = 26.251301 + 0.00135
        val userLon = 50.592755

        val alerts = AlertEngine.evaluateNearbyCameras(
            userLat = userLat,
            userLon = userLon,
            userSpeedKmh = 85f,
            userBearing = 180f,
            cameras = listOf(camera)
        )

        assertEquals(1, alerts.size)
        val alert = alerts[0]
        assertFalse("Should not be overspeed", alert.isOverspeed)
        assertEquals(AlertLevel.WARNING, alert.alertLevel)
    }
}
