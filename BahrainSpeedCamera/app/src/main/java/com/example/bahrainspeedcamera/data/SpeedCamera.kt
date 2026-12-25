package com.example.bahrainspeedcamera.data

data class SpeedCamera(
    val id: Int,
    val road: String,
    val code: String,
    val speedLimit: Int,
    val latitude: Double,
    val longitude: Double,
    val area: String = "",
    val governorate: String = "",
) {
    /** Compass direction of the traffic this camera watches, or null when the code doesn't say. */
    val facing: Float? = facingFromCode(code)

    val facingName: String? = when (facing) {
        0f -> "Northbound"
        90f -> "Eastbound"
        180f -> "Southbound"
        270f -> "Westbound"
        else -> null
    }

    fun matches(query: String): Boolean =
        query.isBlank() || listOf(road, code, area, governorate).any { it.contains(query.trim(), ignoreCase = true) }

    companion object {
        private val SUFFIX = Regex("""-([NSEW])[LR]?\d*$""")

        /** "X177-E" is the eastbound camera. "H036-S18" is southbound; "WSTR" or "H042-S16S" are unknown. */
        fun facingFromCode(code: String): Float? =
            when (SUFFIX.find(code.trim().uppercase())?.groupValues?.get(1)) {
                "N" -> 0f
                "E" -> 90f
                "S" -> 180f
                "W" -> 270f
                else -> null
            }
    }
}

/** A camera near the car, measured against where the car is and where it's heading. */
data class NearbyCamera(
    val camera: SpeedCamera,
    val distanceMeters: Float,
    val bearing: Float,
    val isAhead: Boolean,
    val isOverLimit: Boolean,
)
