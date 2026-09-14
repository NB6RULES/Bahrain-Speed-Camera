package com.example.bahrainspeedcamera.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.example.bahrainspeedcamera.engine.AlertEngine
import com.google.android.gms.location.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserLocationState(
    val latitude: Double = 26.2285,   // Default to Manama center
    val longitude: Double = 50.5860,
    val speedKmh: Float = 0f,
    val bearing: Float = 0f,
    val accuracyMeters: Float = 0f,
    val isSimulated: Boolean = false,
    val isGpsActive: Boolean = false
)

class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private val _locationState = MutableStateFlow(UserLocationState())
    val locationState: StateFlow<UserLocationState> = _locationState.asStateFlow()

    private var locationCallback: LocationCallback? = null
    private var simulationJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Simulation state
    private var simRoute: SimRoute = SimulationManager.routes[0]
    private var simCurrentSpeed: Float = simRoute.defaultSpeedKmh
    private var simWaypointIndex: Int = 0
    private var simProgress: Float = 0f

    @SuppressLint("MissingPermission")
    fun startGpsTracking() {
        stopSimulation()

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMinUpdateIntervalMillis(500L)
            .setMinUpdateDistanceMeters(0.5f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc: Location = result.lastLocation ?: return
                val speedKmh = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
                val bearing = if (loc.hasBearing()) loc.bearing else _locationState.value.bearing

                _locationState.value = UserLocationState(
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    speedKmh = speedKmh,
                    bearing = bearing,
                    accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 5f,
                    isSimulated = false,
                    isGpsActive = true
                )
            }
        }

        try {
            fusedClient.requestLocationUpdates(request, locationCallback!!, Looper.getMainLooper())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopGpsTracking() {
        locationCallback?.let {
            fusedClient.removeLocationUpdates(it)
            locationCallback = null
        }
        _locationState.value = _locationState.value.copy(isGpsActive = false)
    }

    fun startSimulation(route: SimRoute = SimulationManager.routes[0], speedKmh: Float? = null) {
        stopGpsTracking()
        stopSimulation()

        simRoute = route
        simCurrentSpeed = speedKmh ?: route.defaultSpeedKmh
        simWaypointIndex = 0
        simProgress = 0f

        simulationJob = scope.launch {
            while (isActive) {
                stepSimulation()
                delay(1000L) // 1 second update cycle matching vehicle navigation
            }
        }
    }

    fun setSimulatedSpeed(newSpeedKmh: Float) {
        simCurrentSpeed = newSpeedKmh.coerceIn(0f, 200f)
        _locationState.value = _locationState.value.copy(speedKmh = simCurrentSpeed)
    }

    fun stopSimulation() {
        simulationJob?.cancel()
        simulationJob = null
        _locationState.value = _locationState.value.copy(isSimulated = false)
    }

    private fun stepSimulation() {
        val waypoints = simRoute.waypoints
        if (waypoints.size < 2) return

        val from = waypoints[simWaypointIndex]
        val nextIdx = (simWaypointIndex + 1) % waypoints.size
        val to = waypoints[nextIdx]

        // Calculate segment distance
        val segmentDistMeters = AlertEngine.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude)
        val bearing = AlertEngine.bearingTo(from.latitude, from.longitude, to.latitude, to.longitude)

        // Speed in m/s
        val speedMps = (simCurrentSpeed * 1000f) / 3600f
        val progressDelta = if (segmentDistMeters > 0) speedMps / segmentDistMeters else 1f

        simProgress += progressDelta
        if (simProgress >= 1f) {
            simProgress = 0f
            simWaypointIndex = nextIdx
        }

        val curFrom = waypoints[simWaypointIndex]
        val curTo = waypoints[(simWaypointIndex + 1) % waypoints.size]

        val lat = curFrom.latitude + (curTo.latitude - curFrom.latitude) * simProgress
        val lon = curFrom.longitude + (curTo.longitude - curFrom.longitude) * simProgress

        _locationState.value = UserLocationState(
            latitude = lat,
            longitude = lon,
            speedKmh = simCurrentSpeed,
            bearing = bearing,
            accuracyMeters = 2f,
            isSimulated = true,
            isGpsActive = false
        )
    }

    fun cleanup() {
        stopGpsTracking()
        stopSimulation()
        scope.cancel()
    }
}
