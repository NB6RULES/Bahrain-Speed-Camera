package com.example.bahrainspeedcamera.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.data.CameraProximityAlert
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RadarSweepView(
    userBearing: Float,
    nearbyAlerts: List<CameraProximityAlert>,
    maxRangeMeters: Float = 1000f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    Box(
        modifier = modifier
            .size(280.dp)
            .clip(CircleShape)
            .background(Color(0xFF07121A))
            .border(2.dp, Color(0xFF00E5FF).copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Range rings: 250m, 500m, 750m, 1000m
            val rings = listOf(0.25f to "250m", 0.5f to "500m", 0.75f to "750m", 1.0f to "1000m")
            for ((fraction, _) in rings) {
                val r = maxRadius * fraction
                drawCircle(
                    color = Color(0xFF00E5FF).copy(alpha = 0.15f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Crosshair lines
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                start = Offset(center.x - maxRadius, center.y),
                end = Offset(center.x + maxRadius, center.y),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                start = Offset(center.x, center.y - maxRadius),
                end = Offset(center.x, center.y + maxRadius),
                strokeWidth = 1.dp.toPx()
            )

            // Rotating sweep gradient beam
            val sweepRad = Math.toRadians(sweepAngle.toDouble())
            val beamEnd = Offset(
                center.x + (maxRadius * cos(sweepRad)).toFloat(),
                center.y + (maxRadius * sin(sweepRad)).toFloat()
            )
            drawLine(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.8f), Color.Transparent),
                    center = center,
                    radius = maxRadius
                ),
                start = center,
                end = beamEnd,
                strokeWidth = 2.dp.toPx()
            )

            // Draw Camera Blips
            for (alert in nearbyAlerts) {
                val distFraction = (alert.distanceMeters / maxRangeMeters).coerceIn(0f, 1f)
                val blipRadius = maxRadius * distFraction

                // Angle relative to vehicle heading: 0 is straight ahead (upwards)
                val relativeHeading = alert.bearingToCamera - userBearing
                val mathRad = Math.toRadians((relativeHeading - 90).toDouble())

                val blipX = center.x + (blipRadius * cos(mathRad)).toFloat()
                val blipY = center.y + (blipRadius * sin(mathRad)).toFloat()

                val blipColor = when {
                    alert.isOverspeed -> Color(0xFFFF1744)
                    alert.camera.speedLimit >= 120 -> Color(0xFFFF5252)
                    alert.camera.speedLimit >= 100 -> Color(0xFFFF9800)
                    alert.camera.speedLimit >= 80 -> Color(0xFF00E5FF)
                    else -> Color(0xFFFFEB3B)
                }

                // Outer glow ring
                drawCircle(
                    color = blipColor.copy(alpha = 0.35f),
                    radius = 8.dp.toPx(),
                    center = Offset(blipX, blipY)
                )
                // Center point
                drawCircle(
                    color = blipColor,
                    radius = 4.dp.toPx(),
                    center = Offset(blipX, blipY)
                )
            }

            // Center Vehicle Heading Arrow (Pointing up because radar is oriented to vehicle heading)
            val arrowPath = Path().apply {
                moveTo(center.x, center.y - 12.dp.toPx())
                lineTo(center.x - 7.dp.toPx(), center.y + 8.dp.toPx())
                lineTo(center.x, center.y + 4.dp.toPx())
                lineTo(center.x + 7.dp.toPx(), center.y + 8.dp.toPx())
                close()
            }
            drawPath(arrowPath, color = Color(0xFF00E5FF))
        }

        // Radar Range Label
        Text(
            text = "1 KM RADAR",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00E5FF).copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        )
    }
}
