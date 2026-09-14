package com.example.bahrainspeedcamera.data

data class SpeedCamera(
    val id: Int,
    val name: String,
    val road: String,
    val code: String,
    val speedLimit: Int,
    val latitude: Double,
    val longitude: Double,
    val description: String
)

data class CameraProximityAlert(
    val camera: SpeedCamera,
    val distanceMeters: Float,
    val bearingToCamera: Float,
    val isAhead: Boolean,
    val isOverspeed: Boolean,
    val speedDelta: Float, // currentSpeed - speedLimit
    val alertLevel: AlertLevel
)

enum class AlertLevel {
    NONE,
    AWARENESS,    // 400m - 600m
    WARNING,      // 200m - 400m
    CRITICAL      // < 200m or overspeeding
}
