package com.example.bahrainspeedcamera.data

import android.content.Context
import org.json.JSONArray

object CameraRepository {
    @Volatile private var cached: List<SpeedCamera>? = null

    fun getCameras(context: Context): List<SpeedCamera> = cached ?: synchronized(this) {
        cached ?: parse(context.assets.open("cameras.json").bufferedReader().use { it.readText() }).also { cached = it }
    }

    fun parse(json: String): List<SpeedCamera> {
        val array = JSONArray(json)
        return List(array.length()) { i ->
            val o = array.getJSONObject(i)
            // Description lines: Arabic name, limit, area, governorate, then repeats of the other fields.
            val lines = o.optString("description").split("<br>")
            SpeedCamera(
                id = o.getInt("id"),
                road = o.getString("road").trim().replace(Regex("\\s+"), " "),
                code = o.getString("code").trim(),
                speedLimit = o.getInt("speedLimit"),
                latitude = o.getDouble("latitude"),
                longitude = o.getDouble("longitude"),
                area = titleCase(lines.getOrElse(2) { "" }),
                governorate = lines.getOrElse(3) { "" }.trim(),
            )
        }
    }

    private fun titleCase(s: String) = s.trim().lowercase()
        .split(" ").filter { it.isNotEmpty() }.joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
}
