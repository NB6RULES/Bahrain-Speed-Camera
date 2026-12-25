package com.example.bahrainspeedcamera.update

import org.json.JSONObject

data class Release(
    val version: String,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
    /** Lowercase hex, or null when GitHub didn't give one. */
    val sha256: String?,
) {
    companion object {
        /** Null when the release has no APK attached yet. */
        fun parse(json: String): Release? {
            val o = JSONObject(json)
            val assets = o.optJSONArray("assets") ?: return null
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) && it.optString("state", "uploaded") == "uploaded" }
                ?: return null
            return Release(
                version = o.getString("tag_name").trim().removePrefix("v"),
                notes = plainText(if (o.isNull("body")) "" else o.optString("body")),
                apkUrl = apk.getString("browser_download_url"),
                sizeBytes = apk.optLong("size", -1),
                sha256 = (if (apk.isNull("digest")) "" else apk.optString("digest"))
                    .takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
            )
        }

        fun fromPageAddress(address: String, repo: String): Release? {
            val tag = address.substringAfter("/releases/tag/", "").takeIf { it.isNotEmpty() } ?: return null
            return Release(tag.removePrefix("v"), "", "$repo/releases/download/$tag/BahrainSpeedCamera.apk", -1, null)
        }

        /** Release notes are Markdown; the app shows them as plain lines. */
        fun plainText(markdown: String): String = markdown.lines()
            .map { it.trim().replace(Regex("^#+\\s*"), "").replace(Regex("^[-*]\\s+"), "• ").replace("**", "").replace("`", "") }
            .joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()

        fun isNewer(candidate: String, current: String): Boolean {
            val a = parts(candidate)
            val b = parts(current)
            for (i in 0 until maxOf(a.size, b.size)) {
                val d = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
                if (d != 0) return d > 0
            }
            return false
        }

        private fun parts(v: String) = v.trim().removePrefix("v").substringBefore('-').split(".")
            .map { p -> p.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    }
}

sealed interface UpdateState {
    data object Unknown : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: Release) : UpdateState
    data class Downloading(val release: Release, val percent: Int) : UpdateState
    data class Ready(val release: Release) : UpdateState
    data class Installing(val release: Release) : UpdateState
    data class Failed(val message: String, val release: Release?) : UpdateState

    val pending: Release?
        get() = when (this) {
            is Available -> release
            is Downloading -> release
            is Ready -> release
            is Installing -> release
            is Failed -> release
            else -> null
        }
}
