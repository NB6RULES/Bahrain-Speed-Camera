package com.example.bahrainspeedcamera.engine

import com.example.bahrainspeedcamera.data.CameraRepository
import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.location.TestDrive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AlertEngineTest {
    private val cameras = CameraRepository.parse(File("src/main/assets/cameras.json").readText())
    private val south = cameras.first { it.code == "CW08-S" }

    /** Drives past [camera] and returns everything that was said, with the distance it was said at. */
    private fun drive(
        camera: SpeedCamera, speed: Float, planner: AnnouncementPlanner = AnnouncementPlanner(),
        list: List<SpeedCamera> = listOf(camera), startMs: Long = 0, start: Int = 600, interval: Int = 150,
        reverse: Boolean = false, facingOnly: Boolean = true,
    ): List<Pair<Int, Announcement>> {
        val path = TestDrive(camera, 1500f, 1500f)
        val said = mutableListOf<Pair<Int, Announcement>>()
        val fixes = buildList { while (!path.finished) { add(path.fix(speed)); path.advance(speed, 1f) } }
        (if (reverse) fixes.reversed().map { it.copy(heading = (it.heading + 180) % 360) } else fixes).forEachIndexed { i, f ->
            val near = AlertEngine.nearby(f.latitude, f.longitude, f.speedKmh, f.heading, list, facingOnly = facingOnly, rangeMeters = 1300f)
            planner.next(near, start, interval, startMs + i * 1000L)?.let {
                said += (near.firstOrNull { n -> n.camera.id == camera.id }?.distanceMeters?.toInt() ?: Int.MAX_VALUE) to it
            }
        }
        return said
    }

    @Test fun distanceAndBearing() {
        assertEquals(1112f, AlertEngine.distanceBetween(26.0, 50.0, 26.01, 50.0), 2f)
        assertEquals(0f, AlertEngine.bearingTo(26.0, 50.0, 27.0, 50.0), 0.1f)
        assertEquals(90f, AlertEngine.bearingTo(26.0, 50.0, 26.0, 50.1), 0.1f)
        assertEquals(20f, AlertEngine.angleBetween(350f, 10f), 0.01f)
        assertEquals(180f, AlertEngine.angleBetween(0f, 180f), 0.01f)
    }

    @Test fun parkedCarGetsNoAlert() {
        val near = AlertEngine.nearby(south.latitude + 0.001, south.longitude, 0f, 180f, listOf(south))
        assertEquals(1, near.size)
        assertFalse(near[0].isAhead)
    }

    @Test fun crossStreetCameraIsNotAhead() {
        // Camera 300 m due east while driving north.
        assertFalse(AlertEngine.isAhead(0f, 90f, 300f))
        assertTrue(AlertEngine.isAhead(0f, 40f, 300f))
    }

    @Test fun speedBufferDelaysOverLimit() {
        val at = { speed: Float, buffer: Int ->
            AlertEngine.nearby(south.latitude + 0.002, south.longitude, speed, 180f, listOf(south), buffer)[0].isOverLimit
        }
        assertTrue(at(101f, 0)); assertFalse(at(105f, 5)); assertTrue(at(106f, 5))
    }

    @Test fun fullDriveSaysEachThingOnceAndInOrder() {
        val said = drive(south, 90f)
        assertEquals(Announcement.Approaching(600, 100, false), said.first().second)
        assertEquals(Announcement.Passed, said.last().second)
        val countdown = said.map { it.second }.filterIsInstance<Announcement.Countdown>().map { it.meters }
        assertEquals(countdown.sortedDescending().distinct(), countdown)
        assertEquals(3, countdown.size)
        // What is said matches where the car is.
        said.forEach { (d, a) -> if (a is Announcement.Countdown) assertEquals(d.toFloat(), a.meters.toFloat(), 25f) }
    }

    @Test fun secondTripWarnsAgain() {
        val planner = AnnouncementPlanner()
        val first = drive(south, 100f, planner)
        val second = drive(south, 100f, planner, startMs = 1_000_000)
        assertEquals(first, second)
    }

    @Test fun announcementsLeaveTimeToFinishSpeaking() {
        val planner = AnnouncementPlanner()
        val path = TestDrive(south, 1200f, 300f)
        var last = -10_000L; var hold = 0L; var t = 0L
        while (!path.finished) {
            val f = path.fix(130f)
            planner.next(AlertEngine.nearby(f.latitude, f.longitude, 130f, f.heading, listOf(south), rangeMeters = 1300f), 1000, 50, t)?.let {
                assertTrue("${t - last} ms after the last one", t - last >= hold)
                last = t; hold = if (it is Announcement.Approaching) 5000 else 2500
            }
            path.advance(130f, 0.5f); t += 500
        }
    }

    @Test fun oppositeCarriagewayIsSkippedUnlessAskedFor() {
        assertTrue(drive(south, 100f, reverse = true).isEmpty())
        assertTrue(drive(south, 100f, reverse = true, facingOnly = false).isNotEmpty())
    }

    @Test fun speedingUpAfterTheFirstWarningWarnsAgain() {
        val planner = AnnouncementPlanner()
        val say = { north: Double, speed: Float, t: Long ->
            planner.next(AlertEngine.nearby(south.latitude + north, south.longitude, speed, 180f, listOf(south)), 600, 150, t)
        }
        assertEquals(Announcement.Approaching(550, 100, false), say(0.0050, 90f, 0))
        assertEquals(Announcement.Approaching(500, 100, true), say(0.0045, 115f, 1000))
        assertNull(say(0.0044, 115f, 2000))
    }

    @Test fun everyCameraWarnsWhenDrivenPastInItsDirection() {
        val missed = cameras.filter { c -> drive(c, 80f).none { it.second is Announcement.Approaching } }
        assertEquals(emptyList<String>(), missed.map { it.code })
    }

    @Test fun camerasSharingAnApproachStillGetAWarningOnTheWay() {
        // With every camera loaded, something must be said within the last 700 m of each one.
        val missed = cameras.filter { c -> drive(c, 80f, list = cameras).none { it.first <= 700 && it.second !is Announcement.Passed } }
        assertEquals(emptyList<String>(), missed.map { it.code })
    }
}
