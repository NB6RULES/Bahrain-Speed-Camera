package com.example.bahrainspeedcamera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.data.SpeedCamera

@Composable
fun CameraExplorer(
    cameras: List<SpeedCamera>,
    userLat: Double,
    userLon: Double,
    userBearing: Float,
    onSimulateCamera: (SpeedCamera) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSpeedFilter by remember { mutableStateOf<Int?>(null) }
    var isMapView by remember { mutableStateOf(true) } // Default to Map View

    val speedFilterOptions = listOf(null, 120, 100, 80, 70, 50)

    val filteredCameras = remember(cameras, searchQuery, selectedSpeedFilter) {
        cameras.filter { cam ->
            val matchesSpeed = selectedSpeedFilter == null || cam.speedLimit == selectedSpeedFilter
            val matchesQuery = searchQuery.isBlank() ||
                    cam.name.contains(searchQuery, ignoreCase = true) ||
                    cam.road.contains(searchQuery, ignoreCase = true) ||
                    cam.code.contains(searchQuery, ignoreCase = true) ||
                    cam.description.contains(searchQuery, ignoreCase = true)
            matchesSpeed && matchesQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Mode Switch (Map View vs List View) & Search Bar Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // View Mode Segmented Toggle
            Row(
                modifier = Modifier
                    .background(Color(0xFF102027), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF263D4D), RoundedCornerShape(10.dp))
                    .padding(2.dp)
            ) {
                IconButton(
                    onClick = { isMapView = true },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isMapView) Color(0xFF00E5FF) else Color.Transparent,
                        contentColor = if (isMapView) Color.Black else Color.White
                    ),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.Map, contentDescription = "Map View", modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = { isMapView = false },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (!isMapView) Color(0xFF00E5FF) else Color.Transparent,
                        contentColor = if (!isMapView) Color.Black else Color.White
                    ),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.List, contentDescription = "List View", modifier = Modifier.size(20.dp))
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search 235 cameras...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp)) },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color(0xFF263D4D),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF102027),
                    unfocusedContainerColor = Color(0xFF102027)
                ),
                singleLine = true,
                modifier = Modifier.weight(1f).height(44.dp)
            )
        }

        // Speed Filter horizontal chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (speed in speedFilterOptions) {
                val isSelected = selectedSpeedFilter == speed
                val label = if (speed == null) "All (${filteredCameras.size})" else "$speed km/h"
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedSpeedFilter = speed },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF00E5FF),
                        selectedLabelColor = Color.Black,
                        containerColor = Color(0xFF13222B),
                        labelColor = Color.White
                    )
                )
            }
        }

        // Main Content Area: Map View or List View
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (isMapView) {
                CameraMapView(
                    cameras = filteredCameras,
                    userLat = userLat,
                    userLon = userLon,
                    userBearing = userBearing,
                    onSimulateCamera = onSimulateCamera,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredCameras, key = { it.id }) { cam ->
                        CameraCard(
                            camera = cam,
                            onSimulate = { onSimulateCamera(cam) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CameraCard(
    camera: SpeedCamera,
    onSimulate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13222B)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF263D4D), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Speed Limit Badge
            SpeedLimitBadge(limit = camera.speedLimit)

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (camera.code.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFF00E5FF).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = camera.code,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "ID: ${camera.id}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = camera.road,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "GPS: ${String.format("%.5f", camera.latitude)}, ${String.format("%.5f", camera.longitude)}",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onSimulate,
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF00E5FF).copy(alpha = 0.15f), RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.Filled.Navigation,
                    contentDescription = "Simulate near here",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
