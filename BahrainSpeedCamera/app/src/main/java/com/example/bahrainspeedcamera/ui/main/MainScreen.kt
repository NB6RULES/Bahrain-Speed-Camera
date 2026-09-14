package com.example.bahrainspeedcamera.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import com.example.bahrainspeedcamera.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bahrainspeedcamera.location.UserLocationState
import com.example.bahrainspeedcamera.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = viewModel()
) {
    val context = LocalContext.current
    val locationState by viewModel.locationState.collectAsStateWithLifecycle()
    val activeAlert by viewModel.activeAlert.collectAsStateWithLifecycle()
    val nearbyAlerts by viewModel.nearbyAlerts.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedRoute by viewModel.selectedRoute.collectAsStateWithLifecycle()
    val simSpeedKmh by viewModel.simSpeedKmh.collectAsStateWithLifecycle()
    val latestRelease by viewModel.latestRelease.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val voiceEnabled = settings.voiceEnabled
    val soundEnabled = settings.soundEnabled

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = fineGranted || coarseGranted
        if (hasLocationPermission) {
            viewModel.startGpsMode()
        }
    }

    LaunchedEffect(Unit) {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    Scaffold(
        containerColor = Color(0xFF091319),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "Bahrain Speed Camera Logo",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (locationState.isSimulated) Color(0xFFFF9800) else Color(0xFF00E676))
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "BAHRAIN RADAR",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF1E3A47)
                                ) {
                                    Text(
                                        text = "v1.1.0",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF00E5FF),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (locationState.isSimulated) "SIMULATION ACTIVE • ${settings.language.displayName}" else "GPS ACTIVE • ${settings.language.displayName}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (locationState.isSimulated) Color(0xFFFF9800) else Color(0xFF00E676)
                            )
                        }
                    }
                },
                actions = {
                    // Voice Mute Toggle
                    IconButton(onClick = { viewModel.toggleVoice() }) {
                        Icon(
                            imageVector = if (voiceEnabled) Icons.Filled.RecordVoiceOver else Icons.Filled.VoiceOverOff,
                            contentDescription = "Voice Alert",
                            tint = if (voiceEnabled) Color(0xFF00E5FF) else Color.Gray
                        )
                    }

                    // Settings quick access
                    IconButton(onClick = { viewModel.selectTab(if (selectedTab == 4) 0 else 4) }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = if (selectedTab == 4) Color(0xFF00E5FF) else Color.White
                        )
                    }
                },
                navigationIcon = if (selectedTab == 4) {
                    {
                        IconButton(onClick = { viewModel.selectTab(0) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to HUD",
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    {}
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF091319)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0E1A22),
                contentColor = Color.White
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = { Icon(Icons.Filled.Speed, contentDescription = "HUD") },
                    label = { Text("HUD", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00E5FF),
                        selectedTextColor = Color(0xFF00E5FF),
                        indicatorColor = Color(0xFF1E3A47)
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = { Icon(Icons.Filled.Radar, contentDescription = "Radar") },
                    label = { Text("Radar", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00E5FF),
                        selectedTextColor = Color(0xFF00E5FF),
                        indicatorColor = Color(0xFF1E3A47)
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = { Icon(Icons.Filled.Map, contentDescription = "Map & Cameras") },
                    label = { Text("Cameras", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00E5FF),
                        selectedTextColor = Color(0xFF00E5FF),
                        indicatorColor = Color(0xFF1E3A47)
                    )
                )

                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { viewModel.selectTab(3) },
                    icon = { Icon(Icons.Filled.PlayCircle, contentDescription = "Simulator") },
                    label = { Text("Sim", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF00E5FF),
                        selectedTextColor = Color(0xFF00E5FF),
                        indicatorColor = Color(0xFF1E3A47)
                    )
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HudScreen(
                    locationState = locationState,
                    activeAlert = activeAlert,
                    onSwitchToSimulator = { viewModel.selectTab(3) },
                    onTestVoice = { viewModel.testVoiceSpeech() }
                )
                1 -> RadarScreen(
                    userBearing = locationState.bearing,
                    nearbyAlerts = nearbyAlerts,
                    currentSpeedKmh = locationState.speedKmh
                )
                2 -> CameraExplorer(
                    cameras = viewModel.allCameras,
                    userLat = locationState.latitude,
                    userLon = locationState.longitude,
                    userBearing = locationState.bearing,
                    onSimulateCamera = { viewModel.simulateNearCamera(it) }
                )
                3 -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    SimulationControls(
                        isSimulating = locationState.isSimulated,
                        simSpeedKmh = simSpeedKmh,
                        selectedRoute = selectedRoute,
                        onStartSimulation = { route, speed -> viewModel.startSimulation(route, speed) },
                        onStopSimulation = { viewModel.stopSimulation() },
                        onSpeedChanged = { viewModel.updateSimSpeed(it) },
                        onTestVoice = { viewModel.testVoiceSpeech() }
                    )
                }
                4 -> com.example.bahrainspeedcamera.ui.settings.SettingsScreen(
                    settings = settings,
                    latestRelease = latestRelease,
                    isCheckingUpdate = isCheckingUpdate,
                    onCheckForUpdates = { viewModel.checkForUpdatesManually() },
                    onOpenUpdateDialog = { viewModel.openUpdateDialog() },
                    onLanguageSelected = { viewModel.setLanguage(it) },
                    onStartDistanceSelected = { viewModel.setStartDistance(it) },
                    onIntervalSelected = { viewModel.setIntervalMeters(it) },
                    onOverspeedBufferSelected = { viewModel.setOverspeedBuffer(it) },
                    onSoundToggled = { viewModel.setSoundEnabled(it) },
                    onVibrateToggled = { viewModel.setVibrateEnabled(it) },
                    onTestVoice = { viewModel.testVoiceSpeech() }
                )
            }

            // In-app update dialog prompt
            if (showUpdateDialog && latestRelease != null) {
                UpdateDialog(
                    releaseInfo = latestRelease!!,
                    downloadState = downloadState,
                    onDownloadAndInstall = { url -> viewModel.downloadAndInstallUpdate(url) },
                    onDismiss = { viewModel.dismissUpdateDialog() }
                )
            }
        }
    }
}

@Composable
fun HudScreen(
    locationState: UserLocationState,
    activeAlert: com.example.bahrainspeedcamera.data.CameraProximityAlert?,
    onSwitchToSimulator: () -> Unit,
    onTestVoice: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Proximity Alert Banner
        AlertBanner(alert = activeAlert)

        Spacer(modifier = Modifier.height(18.dp))

        // Big HUD Speedometer Gauge
        SpeedometerGauge(
            currentSpeedKmh = locationState.speedKmh,
            speedLimit = activeAlert?.camera?.speedLimit,
            isOverspeed = activeAlert?.isOverspeed == true
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Driving telemetry cards row
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TelemetryCard(
                title = "HEADING",
                value = "${locationState.bearing.toInt()}°",
                subtitle = getCompassDirection(locationState.bearing),
                modifier = Modifier.weight(1f)
            )

            TelemetryCard(
                title = "NEXT CAMERA",
                value = if (activeAlert != null) "${activeAlert.distanceMeters.toInt()}m" else "--",
                subtitle = activeAlert?.camera?.code ?: "None within 1km",
                modifier = Modifier.weight(1f)
            )

            TelemetryCard(
                title = "LIMIT",
                value = if (activeAlert != null) "${activeAlert.camera.speedLimit}" else "--",
                subtitle = if (activeAlert != null) "km/h" else "Safe",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Bottom quick test row
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            OutlinedButton(
                onClick = onTestVoice,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF00E5FF)),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test Alert Voice", fontSize = 12.sp)
            }

            Button(
                onClick = onSwitchToSimulator,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3A47), contentColor = Color.White),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Test Simulator", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun RadarScreen(
    userBearing: Float,
    nearbyAlerts: List<com.example.bahrainspeedcamera.data.CameraProximityAlert>,
    currentSpeedKmh: Float
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        RadarSweepView(
            userBearing = userBearing,
            nearbyAlerts = nearbyAlerts
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "NEARBY CAMERAS IN RANGE (${nearbyAlerts.size})",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00E5FF)
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (nearbyAlerts.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(Color(0xFF102027), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = "No speed cameras within 1000m range",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp
                )
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(nearbyAlerts.size) { index ->
                    val alert = nearbyAlerts[index]
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF13222B)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            SpeedLimitBadge(limit = alert.camera.speedLimit, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${alert.camera.code} • ${alert.camera.road}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = if (alert.isAhead) "Ahead in travel direction" else "Behind / Cross direction",
                                    fontSize = 11.sp,
                                    color = if (alert.isAhead) Color(0xFF00E676) else Color.Gray
                                )
                            }
                            Text(
                                text = "${alert.distanceMeters.toInt()}m",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = if (alert.isOverspeed) Color(0xFFFF1744) else Color(0xFF00E5FF)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TelemetryCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF13222B)),
        modifier = modifier.border(1.dp, Color(0xFF263D4D), RoundedCornerShape(12.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(10.dp).fillMaxWidth()
        ) {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF00E5FF)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.5f),
                maxLines = 1
            )
        }
    }
}

fun getCompassDirection(bearing: Float): String {
    val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((bearing + 22.5f) % 360) / 45f).toInt()
    return directions[index.coerceIn(0, 7)]
}
