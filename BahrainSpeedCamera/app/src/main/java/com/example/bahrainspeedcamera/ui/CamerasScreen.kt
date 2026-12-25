package com.example.bahrainspeedcamera.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.data.SpeedCamera
import com.example.bahrainspeedcamera.engine.AlertEngine
import com.example.bahrainspeedcamera.location.Fix
import com.example.bahrainspeedcamera.theme.NumberStyle
import com.example.bahrainspeedcamera.theme.Sign

@Composable
fun CamerasScreen(cameras: List<SpeedCamera>, fix: Fix?, onTestDrive: (SpeedCamera) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var limit by rememberSaveable { mutableStateOf<Int?>(null) }
    var showMap by rememberSaveable { mutableStateOf(true) }
    var focusId by rememberSaveable { mutableStateOf<Int?>(null) }
    val focus = LocalFocusManager.current

    val limits = remember(cameras) { cameras.map { it.speedLimit }.distinct().sortedDescending() }
    val found = remember(cameras, query, limit) { cameras.filter { (limit == null || it.speedLimit == limit) && it.matches(query) } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                query, { query = it }, Modifier.weight(1f),
                placeholder = { Text("Search road, area or code") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = if (query.isEmpty()) null else {
                    { IconButton({ query = "" }) { Icon(Icons.Filled.Close, "Clear search") } }
                },
                singleLine = true, shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Sign.Link, unfocusedBorderColor = Sign.Line,
                    focusedContainerColor = Sign.Panel, unfocusedContainerColor = Sign.Panel,
                    unfocusedPlaceholderColor = Sign.Soft, focusedPlaceholderColor = Sign.Soft,
                    unfocusedLeadingIconColor = Sign.Soft, focusedLeadingIconColor = Sign.Soft,
                ),
            )
            IconButton({ showMap = !showMap; focus.clearFocus() }, Modifier.size(54.dp)) {
                Icon(if (showMap) Icons.AutoMirrored.Filled.List else Icons.Filled.Map, if (showMap) "Show list" else "Show map")
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (value in listOf<Int?>(null) + limits) {
                FilterChip(
                    limit == value, { limit = value },
                    { Text(value?.toString() ?: "All limits", style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Sign.Night, labelColor = Sign.Ink,
                        selectedContainerColor = Sign.Ink, selectedLabelColor = Sign.Night,
                    ),
                )
            }
        }
        Text(
            when (found.size) { 0 -> "No cameras match"; 1 -> "1 camera"; else -> "${found.size} cameras" },
            style = MaterialTheme.typography.bodyMedium, color = Sign.Soft, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (showMap) {
                CameraMap(found, fix, focusId, onFocused = { focusId = null }, onTestDrive)
            } else {
                // Re-sort only when the car has moved about 100 m, so rows don't jump while reading.
                val key = fix?.let { (it.latitude * 1000).toInt() to (it.longitude * 1000).toInt() }
                val rows = remember(found, key) {
                    found.map { c -> c to fix?.let { AlertEngine.distanceBetween(it.latitude, it.longitude, c.latitude, c.longitude) } }
                        .let { list -> if (fix == null) list else list.sortedBy { it.second } }
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
                    items(rows, key = { it.first.id }) { (camera, distance) ->
                        CameraRow(camera, distance) { focusId = camera.id; showMap = true; focus.clearFocus() }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraRow(camera: SpeedCamera, distance: Float?, onClick: () -> Unit) {
    Column(Modifier.clickable(onClickLabel = "Show on map", onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LimitSign(camera.speedLimit, 48.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(camera.road, style = MaterialTheme.typography.bodyLarge)
                Text(
                    listOfNotNull(camera.facingName, camera.area, camera.code).joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium, color = Sign.Soft,
                )
            }
            if (distance != null) {
                Spacer(Modifier.width(12.dp))
                Text(distanceText(distance), style = NumberStyle, fontSize = 18.sp, color = Sign.Soft)
            }
        }
        HorizontalDivider(color = Sign.Panel)
    }
}
