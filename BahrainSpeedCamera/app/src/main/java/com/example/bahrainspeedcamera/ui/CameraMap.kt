package com.example.bahrainspeedcamera.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bahrainspeedcamera.BuildConfig
import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.location.Fix
import org.json.JSONArray
import org.json.JSONObject

private const val HOST = "appassets.androidplatform.net"

private class MapBridge(private val onTestDrive: (Int) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    /** The page calls this on a background thread. */
    @JavascriptInterface
    fun testDrive(id: Int) { main.post { onTestDrive(id) } }
}

/** Serves the bundled page from a normal https address. OpenStreetMap refuses requests from file:// pages. */
private class MapClient(private val onReady: () -> Unit) : WebViewClient() {
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        if (request.url.host != HOST) return null
        val name = request.url.lastPathSegment.orEmpty()
        val type = when (name.substringAfterLast('.')) {
            "html" -> "text/html"
            "css" -> "text/css"
            "js" -> "text/javascript"
            else -> return WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), null)
        }
        return WebResourceResponse(type, "utf-8", view.context.assets.open("leaflet/$name"))
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        runCatching { view.context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) }
        return true
    }

    override fun onPageFinished(view: WebView, url: String?) = onReady()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CameraMap(
    cameras: List<SpeedCamera>,
    fix: Fix?,
    focusId: Int?,
    onFocused: () -> Unit,
    onTestDrive: (SpeedCamera) -> Unit,
) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var ready by remember { mutableStateOf(false) }
    val currentCameras by rememberUpdatedState(cameras)
    val currentTestDrive by rememberUpdatedState(onTestDrive)

    LaunchedEffect(cameras, ready) {
        if (!ready) return@LaunchedEffect
        val json = JSONArray(cameras.map {
            JSONObject().put("id", it.id).put("lat", it.latitude).put("lon", it.longitude)
                .put("limit", it.speedLimit).put("road", it.road)
                .put("detail", listOfNotNull(it.facingName, it.area, it.code).joinToString(", "))
        })
        web?.evaluateJavascript("setCameras($json)", null)
    }
    LaunchedEffect(focusId, ready) {
        if (ready && focusId != null) {
            web?.evaluateJavascript("focusCamera($focusId)", null)
            onFocused()
        }
    }
    LaunchedEffect(fix, ready) {
        if (ready) web?.evaluateJavascript(
            if (fix == null) "setCar(null)" else "setCar([${fix.latitude},${fix.longitude}],${fix.heading})", null,
        )
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                // Without this the page gets a height of zero and stays blank.
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(0xFF08132B.toInt())
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.userAgentString += " BahrainSpeedCamera/${BuildConfig.VERSION_NAME}"
                addJavascriptInterface(MapBridge { id -> currentCameras.firstOrNull { it.id == id }?.let(currentTestDrive) }, "App")
                webViewClient = MapClient { ready = true }
                loadUrl("https://$HOST/map.html")
                web = this
            }
        },
        onRelease = { it.destroy() },
        modifier = Modifier.fillMaxSize(),
    )
}
