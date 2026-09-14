package com.example.bahrainspeedcamera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.location.SimRoute
import com.example.bahrainspeedcamera.location.SimulationManager

@Composable
fun SimulationControls(
    isSimulating: Boolean,
    simSpeedKmh: Float,
    selectedRoute: SimRoute,
    onStartSimulation: (SimRoute, Float) -> Unit,
    onStopSimulation: () -> Unit,
    onSpeedChanged: (Float) -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13222B)),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF263D4D), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Navigation,
                        contentDescription = "Sim",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BAHRAIN DRIVE SIMULATOR",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF00E5FF),
                        letterSpacing = 0.5.sp
                    )
                }

                // Voice Test Button
                FilledTonalButton(
                    onClick = onTestVoice,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF1E3A47),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = "Test Voice", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Audio", fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Route selector chips
            Text(
                text = "Select Bahrain Route:",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (route in SimulationManager.routes) {
                    val isSelected = route.id == selectedRoute.id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSimulating) {
                                onStartSimulation(route, simSpeedKmh)
                            } else {
                                onStartSimulation(route, route.defaultSpeedKmh)
                            }
                        },
                        label = {
                            Text(
                                text = "${route.name} (${route.speedLimit} km/h)",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF00E5FF),
                            selectedLabelColor = Color.Black,
                            containerColor = Color(0xFF1E2E38),
                            labelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Speed Slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Drive Speed: ${simSpeedKmh.toInt()} km/h",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (simSpeedKmh > selectedRoute.speedLimit) Color(0xFFFF5252) else Color.White
                )
                Text(
                    text = if (simSpeedKmh > selectedRoute.speedLimit) "OVERSPEED (+${(simSpeedKmh - selectedRoute.speedLimit).toInt()})" else "SAFE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (simSpeedKmh > selectedRoute.speedLimit) Color(0xFFFF5252) else Color(0xFF00E676)
                )
            }

            Slider(
                value = simSpeedKmh,
                onValueChange = onSpeedChanged,
                valueRange = 30f..160f,
                steps = 26,
                colors = SliderDefaults.colors(
                    thumbColor = if (simSpeedKmh > selectedRoute.speedLimit) Color(0xFFFF1744) else Color(0xFF00E5FF),
                    activeTrackColor = if (simSpeedKmh > selectedRoute.speedLimit) Color(0xFFFF1744) else Color(0xFF00E5FF)
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Play / Stop Simulation Button
            Button(
                onClick = {
                    if (isSimulating) {
                        onStopSimulation()
                    } else {
                        onStartSimulation(selectedRoute, simSpeedKmh)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSimulating) Color(0xFFD50000) else Color(0xFF00E5FF),
                    contentColor = if (isSimulating) Color.White else Color.Black
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Icon(
                    imageVector = if (isSimulating) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSimulating) "STOP SIMULATION (Switch to GPS)" else "START SIMULATION DRIVE",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        }
    }
}
