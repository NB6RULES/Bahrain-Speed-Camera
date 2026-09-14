package com.example.bahrainspeedcamera.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.data.CameraProximityAlert

@Composable
fun AlertBanner(
    alert: CameraProximityAlert?,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = alert,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "alert_banner",
        modifier = modifier.fillMaxWidth()
    ) { currentAlert ->
        if (currentAlert != null && currentAlert.isAhead) {
            val isOverspeed = currentAlert.isOverspeed
            val dist = currentAlert.distanceMeters.toInt()
            val limit = currentAlert.camera.speedLimit

            // Flashing animation for critical overspeed
            val infiniteTransition = rememberInfiniteTransition(label = "banner_flash")
            val flashAlpha by infiniteTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(350, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "flashAlpha"
            )

            val bgBrush = if (isOverspeed) {
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFB71C1C).copy(alpha = flashAlpha),
                        Color(0xFFD50000).copy(alpha = flashAlpha)
                    )
                )
            } else {
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF0D47A1),
                        Color(0xFF00695C)
                    )
                )
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgBrush, RoundedCornerShape(16.dp))
                    .border(
                        width = 2.dp,
                        color = if (isOverspeed) Color(0xFFFF5252) else Color(0xFF00E5FF).copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isOverspeed) Icons.Filled.Warning else Icons.Filled.Videocam,
                                contentDescription = "Camera Alert",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOverspeed) "SLOW DOWN! CAMERA AHEAD" else "CAMERA APPROACHING",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = Color.White,
                                letterSpacing = 0.8.sp
                            )
                        }

                        // Remaining distance in large bold
                        Text(
                            text = "${dist}m",
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Road name & code
                    Text(
                        text = "${currentAlert.camera.code} • ${currentAlert.camera.road}",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Distance progress bar (0 to 600m)
                    val progress = (1f - (currentAlert.distanceMeters / 600f)).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (isOverspeed) Color.White else Color(0xFF00E5FF),
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )

                    if (isOverspeed) {
                        val delta = currentAlert.speedDelta.toInt()
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Speed limit $limit km/h • Exceeding by +$delta km/h",
                            color = Color.Yellow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Idle / Safe state
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF102027)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF1E3A47), RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Safe",
                        tint = Color(0xFF00E676),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ROAD CLEAR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Monitoring 235 Bahrain speed cameras",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}
