package com.example.bahrainspeedcamera.data

import android.content.Context
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader

object CameraRepository {
    private var cachedCameras: List<SpeedCamera>? = null

    fun getCameras(context: Context): List<SpeedCamera> {
        cachedCameras?.let { return it }

        val list = mutableListOf<SpeedCamera>()
        try {
            val inputStream = context.assets.open("cameras.json")
            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
            val jsonString = reader.use { it.readText() }
            val jsonArray = JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    SpeedCamera(
                        id = obj.optInt("id", i + 1),
                        name = obj.optString("name", ""),
                        road = obj.optString("road", ""),
                        code = obj.optString("code", ""),
                        speedLimit = obj.optInt("speedLimit", 80),
                        latitude = obj.optDouble("latitude", 0.0),
                        longitude = obj.optDouble("longitude", 0.0),
                        description = obj.optString("description", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        cachedCameras = list
        return list
    }

    fun getCameraById(context: Context, id: Int): SpeedCamera? {
        return getCameras(context).firstOrNull { it.id == id }
    }

    fun searchCameras(context: Context, query: String, speedFilter: Int? = null): List<SpeedCamera> {
        val all = getCameras(context)
        return all.filter { cam ->
            val matchesSpeed = speedFilter == null || cam.speedLimit == speedFilter
            val matchesQuery = query.isBlank() ||
                    cam.name.contains(query, ignoreCase = true) ||
                    cam.road.contains(query, ignoreCase = true) ||
                    cam.code.contains(query, ignoreCase = true) ||
                    cam.description.contains(query, ignoreCase = true)
            matchesSpeed && matchesQuery
        }
    }
}
