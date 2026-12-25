package com.example.bahrainspeedcamera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.data.NearbyCamera
import com.example.bahrainspeedcamera.drive.DriveState
import com.example.bahrainspeedcamera.engine.AlertEngine
import com.example.bahrainspeedcamera.theme.NumberStyle
import com.example.bahrainspeedcamera.theme.Sign
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarScreen(state: DriveState) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        if (maxWidth > maxHeight) {
            Row {
                Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { Scope(state, Modifier.fillMaxHeight().aspectRatio(1f, true)) }
                Spacer(Modifier.width(20.dp))
                NearbyList(state, Modifier.weight(1f))
            }
        } else {
            val side = minOf(maxWidth, maxHeight * 0.55f)
            Column {
                Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), Alignment.Center) { Scope(state, Modifier.width(side).height(side)) }
                NearbyList(state, Modifier.weight(1f))
            }
        }
    }
}

/** Cameras within 1 km, with the direction of travel always pointing up. */
@Composable
private fun Scope(state: DriveState, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val ringStyle = remember { NumberStyle.copy(fontSize = 13.sp, color = Sign.Soft) }
    val blipStyle = remember { NumberStyle.copy(fontSize = 14.sp, color = Color.Black) }
    Canvas(modifier.semantics { contentDescription = "Radar. ${state.nearby.size} cameras within 1 km" }) {
        val r = size.minDimension / 2f - 2.dp.toPx()
        drawCircle(Sign.Panel, r)
        for (km in listOf(0.25f, 0.5f, 0.75f, 1f)) drawCircle(Sign.Line, r * km, style = Stroke(1.dp.toPx()))
        for (km in listOf(0.25f, 0.5f, 0.75f)) {
            val t = measurer.measure("${(km * 1000).toInt()} m", ringStyle)
            drawText(t, topLeft = Offset(center.x + 5.dp.toPx(), center.y + r * km - t.size.height))
        }
        // Car
        drawPath(Path().apply {
            val u = 9.dp.toPx()
            moveTo(center.x, center.y - u * 1.4f); lineTo(center.x + u, center.y + u)
            lineTo(center.x, center.y + u * 0.45f); lineTo(center.x - u, center.y + u); close()
        }, Sign.Link)

        val heading = state.fix?.heading ?: return@Canvas
        for (n in state.nearby.asReversed()) {
            val a = Math.toRadians((n.bearing - heading - 90f).toDouble())
            val d = r * (n.distanceMeters / AlertEngine.RADAR_RANGE_M).coerceIn(0f, 1f) * 0.92f
            val at = Offset(center.x + d * cos(a).toFloat(), center.y + d * sin(a).toFloat())
            val alpha = if (n.isAhead) 1f else 0.5f
            drawCircle(Sign.Red, 16.dp.toPx(), at, alpha)
            drawCircle(Color.White, 12.dp.toPx(), at, alpha)
            val t = measurer.measure("${n.camera.speedLimit}", blipStyle)
            drawText(t, topLeft = Offset(at.x - t.size.width / 2f, at.y - t.size.height / 2f), alpha = alpha)
        }
    }
}

@Composable
private fun NearbyList(state: DriveState, modifier: Modifier) {
    LazyColumn(modifier.fillMaxWidth()) {
        item {
            Text(
                when {
                    state.fix == null -> "Waiting for your position"
                    state.nearby.isEmpty() -> "No cameras within 1 km"
                    state.nearby.size == 1 -> "1 camera within 1 km"
                    else -> "${state.nearby.size} cameras within 1 km"
                },
                style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 10.dp),
            )
        }
        items(state.nearby, key = { it.camera.id }) { NearbyRow(it) }
    }
}

@Composable
private fun NearbyRow(n: NearbyCamera) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LimitSign(n.camera.speedLimit, 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(n.camera.road, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (n.isAhead) "Ahead of you" else n.camera.facingName ?: "Not ahead of you",
                    style = MaterialTheme.typography.bodyMedium, color = if (n.isAhead) Sign.Amber else Sign.Soft,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(distanceText(n.distanceMeters), style = NumberStyle, fontSize = 22.sp)
        }
        HorizontalDivider(color = Sign.Panel)
    }
}
