package com.example.bahrainspeedcamera.engine

import com.example.bahrainspeedcamera.data.NearbyCamera
import kotlin.math.roundToInt

sealed interface Announcement {
    /** First warning for a camera: distance and limit. */
    data class Approaching(val meters: Int, val limit: Int, val overLimit: Boolean) : Announcement

    /** Short distance update on the way to it. */
    data class Countdown(val meters: Int, val overLimit: Boolean) : Announcement

    data object Passed : Announcement
}

/**
 * Decides what to say and when. Holds what has been said for each camera, forgets a camera once it's
 * well behind so the next trip past it warns again, and leaves enough time for a sentence to finish.
 */
class AnnouncementPlanner {
    private class Track(
        var lastSaidAt: Float,
        var closest: Float,
        var warnedOver: Boolean,
        var done: Boolean = false,
        var groupedWith: Int? = null,
    )

    private val tracks = HashMap<Int, Track>()
    private var quietUntil = 0L

    fun reset() {
        tracks.clear()
        quietUntil = 0L
    }

    /** [nearby] must reach further than [startDistance]; cameras missing from it are forgotten. */
    fun next(nearby: List<NearbyCamera>, startDistance: Int, interval: Int, nowMs: Long): Announcement? {
        val forgetBeyond = maxOf(startDistance, 400) + 100f
        val byId = nearby.associateBy { it.camera.id }
        tracks.keys.retainAll { id ->
            val n = byId[id] ?: return@retainAll false
            n.distanceMeters <= forgetBeyond || n.isAhead
        }

        var passed = false
        for ((id, t) in tracks) {
            val n = byId.getValue(id)
            t.closest = minOf(t.closest, n.distanceMeters)
            if (!t.done && !n.isAhead && t.closest <= 90f && n.distanceMeters > t.closest + 25f) {
                t.done = true
                if (t.groupedWith == null) passed = true
            }
        }

        val target = nearby.firstOrNull { it.isAhead && it.distanceMeters <= startDistance && tracks[it.camera.id]?.done != true }
            ?: return if (passed && nowMs >= quietUntil) say(Announcement.Passed, nowMs, 2500) else null

        val track = tracks[target.camera.id]
        if (track == null) {
            // Two cameras on the same gantry or junction get one warning.
            nearby.filter { it.isAhead && it.camera.id !in tracks && it.distanceMeters - target.distanceMeters < 60f }
                .forEach {
                    tracks[it.camera.id] = Track(
                        lastSaidAt = it.distanceMeters,
                        closest = it.distanceMeters,
                        warnedOver = target.isOverLimit,
                        groupedWith = target.camera.id.takeIf { id -> id != it.camera.id },
                    )
                }
            return say(
                Announcement.Approaching(spoken(target.distanceMeters), target.camera.speedLimit, target.isOverLimit),
                nowMs, 5000,
            )
        }

        // Going over the limit after the first warning can't wait for the next countdown step.
        if (target.isOverLimit && !track.warnedOver && target.distanceMeters >= 30f) {
            track.warnedOver = true
            track.lastSaidAt = target.distanceMeters
            return say(Announcement.Approaching(spoken(target.distanceMeters), target.camera.speedLimit, true), nowMs, 5000)
        }
        if (!target.isOverLimit) track.warnedOver = false

        if (track.groupedWith == null && target.distanceMeters >= 40f &&
            track.lastSaidAt - target.distanceMeters >= interval && nowMs >= quietUntil
        ) {
            track.lastSaidAt = target.distanceMeters
            return say(Announcement.Countdown(spoken(target.distanceMeters), target.isOverLimit), nowMs, 2500)
        }
        return null
    }

    private fun say(a: Announcement, nowMs: Long, holdMs: Long): Announcement {
        quietUntil = nowMs + holdMs
        return a
    }

    companion object {
        /** 587 is said as 600, 87 as 90. */
        fun spoken(meters: Float): Int =
            if (meters >= 100f) (meters / 50f).roundToInt() * 50 else maxOf(10, (meters / 10f).roundToInt() * 10)
    }
}
