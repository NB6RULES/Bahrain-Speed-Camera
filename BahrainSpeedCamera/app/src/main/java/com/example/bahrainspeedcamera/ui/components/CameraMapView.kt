package com.example.bahrainspeedcamera.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.bahrainspeedcamera.data.SpeedCamera
import org.json.JSONArray
import org.json.JSONObject

class MapBridge(private val onCameraSelected: (Int) -> Unit) {
    @JavascriptInterface
    fun selectCamera(id: Int) {
        onCameraSelected(id)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CameraMapView(
    cameras: List<SpeedCamera>,
    userLat: Double,
    userLon: Double,
    userBearing: Float,
    onSimulateCamera: (SpeedCamera) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isMapLoaded by remember { mutableStateOf(false) }

    val camerasJsonString = remember(cameras) {
        val array = JSONArray()
        for (cam in cameras) {
            val obj = JSONObject().apply {
                put("id", cam.id)
                put("lat", cam.latitude)
                put("lon", cam.longitude)
                put("limit", cam.speedLimit)
                put("road", cam.road)
                put("code", cam.code)
            }
            array.put(obj)
        }
        array.toString()
    }

    LaunchedEffect(userLat, userLon, userBearing, isMapLoaded) {
        if (isMapLoaded) {
            webViewRef?.evaluateJavascript(
                "if (window.updateUserPosition) { window.updateUserPosition($userLat, $userLon, $userBearing); }",
                null
            )
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true

                addJavascriptInterface(MapBridge { id ->
                    val cam = cameras.firstOrNull { it.id == id }
                    if (cam != null) {
                        onSimulateCamera(cam)
                    }
                }, "AndroidBridge")

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        isMapLoaded = true
                        view?.evaluateJavascript("window.loadCameras($camerasJsonString);", null)
                        view?.evaluateJavascript("window.updateUserPosition($userLat, $userLon, $userBearing);", null)
                    }
                }

                loadDataWithBaseURL(
                    "https://openstreetmap.org",
                    generateMapHtml(),
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        },
        update = { webView ->
            if (isMapLoaded) {
                webView.evaluateJavascript("if (window.loadCameras) { window.loadCameras($camerasJsonString); }", null)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

private fun generateMapHtml(): String {
    return """
    <!DOCTYPE html>
    <html>
    <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        <style>
            html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #0b151b; }
            .camera-marker {
                display: flex;
                align-items: center;
                justify-content: center;
                width: 28px;
                height: 28px;
                background: white;
                border-radius: 50%;
                border: 3px solid #d50000;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                font-size: 11px;
                font-weight: 900;
                color: #111;
                box-shadow: 0 2px 6px rgba(0,0,0,0.5);
                transform: translate(-50%, -50%);
            }
            .user-marker {
                width: 16px;
                height: 16px;
                background: #00e5ff;
                border-radius: 50%;
                border: 3px solid white;
                box-shadow: 0 0 12px #00e5ff;
                transform: translate(-50%, -50%);
            }
            .leaflet-popup-content-wrapper {
                background: #13222b;
                color: white;
                border-radius: 12px;
                border: 1px solid #263d4d;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            }
            .leaflet-popup-tip { background: #13222b; }
            .btn-approach {
                display: inline-block;
                margin-top: 8px;
                padding: 6px 12px;
                background: #00e5ff;
                color: #000;
                font-weight: bold;
                border-radius: 6px;
                text-decoration: none;
                font-size: 12px;
                cursor: pointer;
            }
        </style>
    </head>
    <body>
        <div id="map"></div>
        <script>
            var map = L.map('map', { zoomControl: false }).setView([26.18, 50.55], 11);

            L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
                maxZoom: 19,
                attribution: '© OpenStreetMap'
            }).addTo(map);

            var cameraLayer = L.layerGroup().addTo(map);
            var userMarker = null;

            window.loadCameras = function(cameras) {
                cameraLayer.clearLayers();
                cameras.forEach(function(cam) {
                    var icon = L.divIcon({
                        className: '',
                        html: '<div class="camera-marker">' + cam.limit + '</div>',
                        iconSize: [28, 28],
                        iconAnchor: [14, 14]
                    });

                    var popupContent = '<div style="min-width: 160px;">' +
                        '<div style="font-weight:900; color:#00e5ff; font-size:12px;">' + cam.code + ' • ' + cam.limit + ' km/h</div>' +
                        '<div style="font-size:12px; font-weight:bold; margin-top:4px;">' + cam.road + '</div>' +
                        '<button class="btn-approach" onclick="window.AndroidBridge.selectCamera(' + cam.id + ')">▶ Simulate Drive Here</button>' +
                    '</div>';

                    L.marker([cam.lat, cam.lon], { icon: icon })
                        .bindPopup(popupContent)
                        .addTo(cameraLayer);
                });
            };

            window.updateUserPosition = function(lat, lon, bearing) {
                if (!userMarker) {
                    var userIcon = L.divIcon({
                        className: '',
                        html: '<div class="user-marker"></div>',
                        iconSize: [16, 16],
                        iconAnchor: [8, 8]
                    });
                    userMarker = L.marker([lat, lon], { icon: userIcon }).addTo(map);
                } else {
                    userMarker.setLatLng([lat, lon]);
                }
            };
        </script>
    </body>
    </html>
    """.trimIndent()
}
