package com.example.bahrainspeedcamera.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CameraDataTest {
    private val cameras = CameraRepository.parse(File("src/main/assets/cameras.json").readText())

    @Test fun allCamerasLoad() {
        assertEquals(235, cameras.size)
        assertEquals(235, cameras.map { it.id }.toSet().size)
        assertTrue(cameras.all { it.latitude in 25.5..26.4 && it.longitude in 50.2..50.9 })
        assertTrue(cameras.all { it.governorate.endsWith("Governorate") && it.area.isNotBlank() && it.road.isNotBlank() })
    }

    @Test fun directionComesFromTheCode() {
        assertEquals(90f, SpeedCamera.facingFromCode("X177-E"))
        assertEquals(0f, SpeedCamera.facingFromCode("KH12-N"))
        assertEquals(90f, SpeedCamera.facingFromCode("M9-EL"))
        assertEquals(270f, SpeedCamera.facingFromCode("CW01-W1"))
        assertEquals(180f, SpeedCamera.facingFromCode("H036-S18"))
        for (unknown in listOf("WSTR", "H041", "H042-S16S", "H043-S17N")) assertNull(SpeedCamera.facingFromCode(unknown))
    }

    @Test fun searchLooksAtRealFieldsOnly() {
        assertTrue(cameras.first { it.code == "CW08-S" }.matches("cw08"))
        assertTrue(cameras.count { it.matches("Riffa") } > 5)
        // The old search matched the word "Latitude" inside every description.
        assertFalse(cameras.any { it.matches("latitude") })
    }
}
