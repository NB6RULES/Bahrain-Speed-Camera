package com.example.bahrainspeedcamera.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bahrainspeedcamera.data.AppSettings
import com.example.bahrainspeedcamera.data.NearbyCamera
import com.example.bahrainspeedcamera.drive.DriveState
import com.example.bahrainspeedcamera.drive.DriveStatus
import com.example.bahrainspeedcamera.theme.NumberStyle
import com.example.bahrainspeedcamera.theme.Sign
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DriveScreen(
    state: DriveState,
    settings: AppSettings,
    onToggleVoice: () -> Unit,
    onAllowLocation: () -> Unit,
    onStart: () -> Unit,
    onTestSpeed: (Float) -> Unit,
    onEndTest: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val dial: @Composable (Modifier) -> Unit = { SpeedDial(state, it) }
        val info: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (state.status) {
                    DriveStatus.NEEDS_PERMISSION -> Notice(
                        "Allow location to start",
                        "The app compares your position with the camera list on your phone. It never sends your location anywhere.",
                        "Allow location", onAllowLocation,
                    )
                    DriveStatus.GPS_OFF -> {
                        val context = LocalContext.current
                        Notice("Location is off", "Turn it on to get camera alerts.", "Turn on location") {
                            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }
                    }
                    DriveStatus.STOPPED -> Notice("Alerts are stopped", "Start again when you're ready to drive.", "Start", onStart)
                    else -> {
                        CameraPanel(state, settings)
                        if (state.status == DriveStatus.TEST) TestControls(state, onTestSpeed, onEndTest)
                    }
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                dial(Modifier.weight(0.9f).fillMaxHeight().padding(8.dp))
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1.1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    StatusRow(state, settings, onToggleVoice)
                    info()
                    Spacer(Modifier.height(12.dp))
                }
            }
        } else {
            val dialHeight = minOf(maxHeight * 0.44f, (maxWidth - 40.dp) * 0.88f).coerceIn(200.dp, 380.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                StatusRow(state, settings, onToggleVoice)
                dial(Modifier.fillMaxWidth().height(dialHeight))
                Spacer(Modifier.height(16.dp))
                info()
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StatusRow(state: DriveState, settings: AppSettings, onToggleVoice: () -> Unit) {
    val (text, color) = when (state.status) {
        DriveStatus.LIVE -> "GPS ready" to Sign.Clear
        DriveStatus.SEARCHING -> "Looking for GPS" to Sign.Amber
        DriveStatus.GPS_OFF -> "Location is off" to Sign.Amber
        DriveStatus.NEEDS_PERMISSION -> "Location not allowed" to Sign.Amber
        DriveStatus.TEST -> "Test drive" to Sign.Amber
        DriveStatus.STOPPED -> "Stopped" to Sign.Soft
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        IconButton(onToggleVoice, Modifier.size(52.dp)) {
            Icon(
                if (settings.voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (settings.voiceEnabled) "Turn voice off" else "Turn voice on",
                tint = if (settings.voiceEnabled) Sign.Ink else Sign.Amber, modifier = Modifier.size(28.dp),
            )
        }
    }
}

private const val DIAL_MAX = 180f
private const val DIAL_START = 140f
private const val DIAL_SWEEP = 260f

@Composable
private fun SpeedDial(state: DriveState, modifier: Modifier) {
    val fix = state.fix
    val ahead = state.ahead
    val over = ahead?.isOverLimit == true
    val speed = fix?.speedKmh ?: 0f
    val sweep by animateFloatAsState((speed / DIAL_MAX).coerceIn(0f, 1f), label = "speed")
    val arc by animateColorAsState(if (over) Sign.RedText else Sign.Link, label = "arc")

    BoxWithConstraints(
        modifier.clearAndSetSemantics {
            contentDescription = if (fix == null) "No speed yet" else "${speed.roundToInt()} kilometers per hour"
        },
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight * 1.12f)
        Box(Modifier.size(side), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.minDimension * 0.055f
                val r = size.minDimension / 2f - w * 1.6f
                val box = Size(r * 2, r * 2)
                val corner = Offset(center.x - r, center.y - r)
                drawArc(Sign.Panel, DIAL_START, DIAL_SWEEP, false, corner, box, style = Stroke(w, cap = StrokeCap.Round))
                if (sweep > 0.002f) {
                    drawArc(arc, DIAL_START, DIAL_SWEEP * sweep, false, corner, box, style = Stroke(w, cap = StrokeCap.Round))
                }
                fun at(kmh: Float, radius: Float): Offset {
                    val a = Math.toRadians((DIAL_START + DIAL_SWEEP * kmh / DIAL_MAX).toDouble())
                    return Offset(center.x + radius * cos(a).toFloat(), center.y + radius * sin(a).toFloat())
                }
                for (t in 0..DIAL_MAX.toInt() step 20) {
                    drawLine(Sign.Line, at(t.toFloat(), r - w * 1.25f), at(t.toFloat(), r - w * 1.9f), w * 0.16f, StrokeCap.Round)
                }
                // The next camera's limit, marked on the scale.
                ahead?.let {
                    val l = it.camera.speedLimit.toFloat()
                    drawLine(Color.White, at(l, r - w * 1.3f), at(l, r + w * 1.3f), w * 0.45f, StrokeCap.Round)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val big = with(LocalDensity.current) { (side * 0.37f).toSp() }
                Text(
                    if (fix == null) "--" else "${speed.roundToInt()}", style = NumberStyle, fontSize = big, lineHeight = big,
                    color = if (over) Sign.RedText else if (fix == null) Sign.Line else Sign.Ink, softWrap = false,
                )
                Text("km/h", style = MaterialTheme.typography.titleMedium, color = Sign.Soft)
            }
        }
    }
}

/** Built like a motorway sign. Over the limit it becomes the Bahrain flag: white hoist, five points, red field. */
@Composable
private fun CameraPanel(state: DriveState, settings: AppSettings) {
    val ahead = state.ahead
    val over = ahead?.isOverLimit == true
    val field by animateColorAsState(if (over) Sign.Red else Sign.Panel, label = "field")
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 148.dp).clip(shape).background(field)
            .drawBehind {
                if (!over) return@drawBehind
                val hoist = 14.dp.toPx()
                val point = 16.dp.toPx()
                val h = size.height / 5
                drawPath(Path().apply {
                    moveTo(0f, 0f); lineTo(hoist, 0f)
                    for (i in 0 until 5) { lineTo(hoist + point, h * (i + 0.5f)); lineTo(hoist, h * (i + 1)) }
                    lineTo(0f, size.height); close()
                }, Color.White)
            }
            .then(if (ahead != null && !over) Modifier.padding(5.dp).border(2.dp, Color.White, RoundedCornerShape(10.dp)) else Modifier)
            .padding(start = if (over) 44.dp else 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (ahead != null) AheadContent(ahead, over, state.fix?.speedKmh ?: 0f, settings.startDistanceMeters)
        else ClearContent(state)
    }
}

@Composable
private fun AheadContent(ahead: NearbyCamera, over: Boolean, speed: Float, startDistance: Int) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (over) "Slow down" else "Camera ahead", style = MaterialTheme.typography.titleLarge)
                Text(distanceText(ahead.distanceMeters), style = NumberStyle, fontSize = 44.dp.asSp(), lineHeight = 48.dp.asSp(), softWrap = false)
            }
            LimitSign(ahead.camera.speedLimit, 84.dp, outlined = over)
        }
        Spacer(Modifier.height(6.dp))
        Text(ahead.camera.road, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (over) {
            Text("${(speed - ahead.camera.speedLimit).roundToInt()} km/h over the limit", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(12.dp))
        val near = (1f - ahead.distanceMeters / startDistance).coerceIn(0f, 1f)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f))) {
            Box(Modifier.fillMaxWidth(near).fillMaxHeight().clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
private fun ClearContent(state: DriveState) {
    Column {
        if (state.fix == null) {
            Text("Waiting for your position", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text("This can take a minute with a clear view of the sky.", style = MaterialTheme.typography.bodyLarge, color = Sign.Soft)
        } else {
            Text("No camera ahead", style = MaterialTheme.typography.titleLarge)
            state.closest?.let { (camera, distance) ->
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LimitSign(camera.speedLimit, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Closest is ${distanceText(distance)} away", style = MaterialTheme.typography.bodyLarge)
                        Text(camera.road, style = MaterialTheme.typography.bodyMedium, color = Sign.Soft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun TestControls(state: DriveState, onSpeed: (Float) -> Unit, onEnd: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("Test speed ${state.testSpeedKmh.roundToInt()} km/h", style = MaterialTheme.typography.titleMedium)
        Slider(
            state.testSpeedKmh, { onSpeed((it / 5).roundToInt() * 5f) }, valueRange = 20f..180f,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Sign.Link, inactiveTrackColor = Sign.Raised),
        )
        SideButton("End test drive", Modifier.fillMaxWidth(), onClick = onEnd)
    }
}

@Composable
private fun Notice(title: String, text: String, action: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Sign.Panel).padding(18.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Sign.Soft)
        Spacer(Modifier.height(14.dp))
        MainButton(action, Modifier.fillMaxWidth(), onClick = onClick)
    }
}

/** Fixed-size text for the few numbers whose box can't grow with the font setting. */
@Composable
internal fun androidx.compose.ui.unit.Dp.asSp() = with(LocalDensity.current) { this@asSp.toSp() }
