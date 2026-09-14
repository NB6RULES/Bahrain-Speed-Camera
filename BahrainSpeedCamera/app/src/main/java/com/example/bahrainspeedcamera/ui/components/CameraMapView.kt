package com.example.bahrainspeedcamera.ui.components

import android.annotation.SuppressLint
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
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

    LaunchedEffect(camerasJsonString, isMapLoaded) {
        if (isMapLoaded) {
            webViewRef?.evaluateJavascript(
                "if (window.loadCameras) { window.loadCameras($camerasJsonString); }",
                null
            )
        }
    }

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.allowFileAccessFromFileURLs = true
                settings.allowUniversalAccessFromFileURLs = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                settings.cacheMode = WebSettings.LOAD_DEFAULT
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(message: ConsoleMessage?): Boolean {
                        Log.d("CameraMapView", "JS: [${message?.messageLevel()}] ${message?.message()} (line ${message?.lineNumber()})")
                        return true
                    }
                }

                addJavascriptInterface(MapBridge { id ->
                    val cam = cameras.firstOrNull { it.id == id }
                    if (cam != null) {
                        onSimulateCamera(cam)
                    }
                }, "AndroidBridge")

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        Log.d("CameraMapView", "onPageFinished: $url")
                        isMapLoaded = true
                        view?.evaluateJavascript("if (window.loadCameras) { window.loadCameras($camerasJsonString); }", null)
                        view?.evaluateJavascript("if (window.updateUserPosition) { window.updateUserPosition($userLat, $userLon, $userBearing); }", null)
                        view?.evaluateJavascript("if (window.map) { window.map.invalidateSize(); }", null)
                    }
                }

                loadUrl("file:///android_asset/leaflet/map.html")
                webViewRef = this
            }
        },
        update = { webView ->
            if (isMapLoaded) {
                webView.evaluateJavascript("if (window.map) { window.map.invalidateSize(); }", null)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}

private fun generateMapHtml(leafletCss: String, leafletJs: String): String {
    return """
    <!DOCTYPE html>
    <html>
    <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
        <style>
            $leafletCss
            
            html, body {
                height: 100%;
                width: 100%;
                margin: 0;
                padding: 0;
                background-color: #0b151b;
                overflow: hidden;
            }
            #map {
                height: 100%;
                width: 100%;
                background: #0b151b;
            }
            .camera-marker {
                display: flex;
                align-items: center;
                justify-content: center;
                width: 26px;
                height: 26px;
                background: #ffffff;
                border-radius: 50%;
                border: 3px solid #e53935;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                font-size: 10px;
                font-weight: 900;
                color: #000000;
                box-shadow: 0 2px 8px rgba(0,0,0,0.6);
            }
            .camera-marker.limit-100 {
                border-color: #d50000;
            }
            .camera-marker.limit-120 {
                border-color: #b71c1c;
                background: #fff8e1;
            }
            .user-marker-dot {
                width: 16px;
                height: 16px;
                background: #00e5ff;
                border-radius: 50%;
                border: 3px solid #ffffff;
                box-shadow: 0 0 12px #00e5ff;
            }
            .leaflet-popup-content-wrapper {
                background: #13222b;
                color: #ffffff;
                border-radius: 12px;
                border: 1px solid #263d4d;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                box-shadow: 0 4px 16px rgba(0,0,0,0.8);
            }
            .leaflet-popup-tip { background: #13222b; }
            .btn-approach {
                display: block;
                width: 100%;
                box-sizing: border-box;
                margin-top: 8px;
                padding: 8px 12px;
                background: #00e5ff;
                color: #091319;
                font-weight: 900;
                border-radius: 6px;
                text-align: center;
                border: none;
                cursor: pointer;
                font-size: 11px;
                letter-spacing: 0.5px;
            }
            .map-ctrl-btn {
                position: absolute;
                right: 14px;
                z-index: 1000;
                background: #13222b;
                color: #00e5ff;
                border: 1.5px solid #263d4d;
                border-radius: 8px;
                width: 40px;
                height: 40px;
                font-size: 20px;
                font-weight: bold;
                display: flex;
                align-items: center;
                justify-content: center;
                cursor: pointer;
                box-shadow: 0 3px 10px rgba(0,0,0,0.6);
                user-select: none;
            }
            #btn-zoom-in { bottom: 125px; }
            #btn-zoom-out { bottom: 75px; }
            #btn-recenter { bottom: 25px; font-size: 16px; }
        </style>
    </head>
    <body>
        <div id="map"></div>
        <div id="btn-zoom-in" class="map-ctrl-btn" onclick="map.zoomIn()">+</div>
        <div id="btn-zoom-out" class="map-ctrl-btn" onclick="map.zoomOut()">−</div>
        <div id="btn-recenter" class="map-ctrl-btn" onclick="recenterMap()">🎯</div>

        <script>
            $leafletJs
        </script>
        <script>
            var map = L.map('map', { 
                zoomControl: false, 
                attributionControl: false,
                minZoom: 9,
                maxZoom: 18
            }).setView([26.15, 50.55], 11);

            // OpenStreetMap Standard Tiles (reliable and fast)
            var tileLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                maxZoom: 19
            }).addTo(map);

            tileLayer.on('tileerror', function() {
                if (!window.cartoFallback) {
                    window.cartoFallback = true;
                    L.tileLayer('https://a.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', { maxZoom: 19 }).addTo(map);
                }
            });

            var cameraLayer = L.layerGroup().addTo(map);
            var userMarker = null;
            var lastUserLat = null;
            var lastUserLon = null;

            window.loadCameras = function(cameras) {
                if (!map || !cameraLayer) return;
                cameraLayer.clearLayers();
                var bounds = [];
                cameras.forEach(function(cam) {
                    var icon = L.divIcon({
                        className: '',
                        html: '<div class="camera-marker limit-' + cam.limit + '">' + cam.limit + '</div>',
                        iconSize: [26, 26],
                        iconAnchor: [13, 13]
                    });

                    var popupContent = '<div style="min-width: 170px;">' +
                        '<div style="font-weight:900; color:#00e5ff; font-size:12px; letter-spacing:0.5px;">' + cam.code + ' • ' + cam.limit + ' KM/H</div>' +
                        '<div style="font-size:12px; font-weight:bold; margin-top:4px; color:#fff;">' + cam.road + '</div>' +
                        '<button class="btn-approach" onclick="window.AndroidBridge.selectCamera(' + cam.id + ')">▶ SIMULATE APPROACH</button>' +
                    '</div>';

                    L.marker([cam.lat, cam.lon], { icon: icon })
                        .bindPopup(popupContent)
                        .addTo(cameraLayer);

                    bounds.push([cam.lat, cam.lon]);
                });

                if (bounds.length > 0 && !window.hasFitBounds) {
                    window.hasFitBounds = true;
                    map.fitBounds(bounds, { padding: [30, 30] });
                }
                
                setTimeout(function() {
                    map.invalidateSize();
                }, 200);
            };

            window.updateUserPosition = function(lat, lon, bearing) {
                if (!map) return;
                lastUserLat = lat;
                lastUserLon = lon;
                if (!userMarker) {
                    var userIcon = L.divIcon({
                        className: '',
                        html: '<div class="user-marker-dot"></div>',
                        iconSize: [16, 16],
                        iconAnchor: [8, 8]
                    });
                    userMarker = L.marker([lat, lon], { icon: userIcon, zIndexOffset: 1000 }).addTo(map);
                } else {
                    userMarker.setLatLng([lat, lon]);
                }
            };

            function recenterMap() {
                if (!map) return;
                if (lastUserLat && lastUserLon && (lastUserLat !== 0 || lastUserLon !== 0)) {
                    map.setView([lastUserLat, lastUserLon], 14);
                } else {
                    map.setView([26.15, 50.55], 11);
                }
                map.invalidateSize();
            }

            // Invalidate size on load to ensure canvas renders in Compose
            setTimeout(function() {
                if (map) map.invalidateSize();
            }, 100);
            setTimeout(function() {
                if (map) map.invalidateSize();
            }, 500);
            setTimeout(function() {
                if (map) map.invalidateSize();
            }, 1200);
        </script>
    </body>
    </html>
    """.trimIndent()
}

