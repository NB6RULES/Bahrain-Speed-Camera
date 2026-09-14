package com.example.bahrainspeedcamera.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpeedometerGauge(
    currentSpeedKmh: Float,
    speedLimit: Int?,
    isOverspeed: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedSpeed by animateFloatAsState(
        targetValue = currentSpeedKmh,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "speed"
    )

    // Pulse animation for overspeed warning
    val infiniteTransition = rememberInfiniteTransition(label = "overspeed_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val gaugeColor by animateColorAsState(
        targetValue = when {
            isOverspeed -> Color(0xFFFF2A4B)
            speedLimit != null && currentSpeedKmh > speedLimit - 10 -> Color(0xFFFF9800)
            else -> Color(0xFF00E5FF)
        },
        label = "gaugeColor"
    )

    Box(
        modifier = modifier
            .size(260.dp)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 16.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            val startAngle = 135f
            val totalSweep = 270f
            val maxDisplaySpeed = 160f

            // Background track arc
            drawArc(
                color = Color(0x33FFFFFF),
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active speed arc
            val speedFraction = (animatedSpeed / maxDisplaySpeed).coerceIn(0f, 1f)
            val currentSweep = totalSweep * speedFraction

            if (currentSweep > 0) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color(0xFF00E5FF),
                        0.7f to Color(0xFFFFB300),
                        1.0f to Color(0xFFFF1744)
                    ),
                    startAngle = startAngle,
                    sweepAngle = currentSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(diameter, diameter),
                    style = Stroke(
                        width = if (isOverspeed) strokeWidth * 1.15f else strokeWidth,
                        cap = StrokeCap.Round
                    )
                )
            }

            // Tick marks
            for (speedTick in 0..160 step 20) {
                val tickFraction = speedTick / maxDisplaySpeed
                val tickAngle = Math.toRadians((startAngle + totalSweep * tickFraction).toDouble())
                val outerR = radius - strokeWidth / 2f - 4.dp.toPx()
                val innerR = outerR - 8.dp.toPx()

                val startTick = Offset(
                    center.x + (innerR * cos(tickAngle)).toFloat(),
                    center.y + (innerR * sin(tickAngle)).toFloat()
                )
                val endTick = Offset(
                    center.x + (outerR * cos(tickAngle)).toFloat(),
                    center.y + (outerR * sin(tickAngle)).toFloat()
                )

                drawLine(
                    color = Color(0x88FFFFFF),
                    start = startTick,
                    end = endTick,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Center Digital Display
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${animatedSpeed.toInt()}",
                fontSize = 58.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = if (isOverspeed) gaugeColor.copy(alpha = pulseAlpha) else Color.White
            )
            Text(
                text = "KM / H",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isOverspeed) Color(0xFFFF5252) else Color(0xFF00E5FF)
            )

            if (isOverspeed && speedLimit != null) {
                val delta = (currentSpeedKmh - speedLimit).toInt()
                Text(
                    text = "+$delta KM/H",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFF1744)
                )
            }
        }

        // Speed Limit Sign (Bahrain Standard circular red border)
        if (speedLimit != null) {
            SpeedLimitBadge(
                limit = speedLimit,
                isPulsing = isOverspeed,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 12.dp)
            )
        }
    }
}

@Composable
fun SpeedLimitBadge(
    limit: Int,
    isPulsing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "badge_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPulsing) 1.15f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(5.dp, Color(0xFFD50000), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$limit",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            color = Color.Black
        )
    }
}
