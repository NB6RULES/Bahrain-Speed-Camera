package com.example.bahrainspeedcamera.location

import com.example.bahrainspeedcamera.engine.AlertEngine

data class SimWaypoint(
    val latitude: Double,
    val longitude: Double
)

data class SimRoute(
    val id: String,
    val name: String,
    val description: String,
    val defaultSpeedKmh: Float,
    val speedLimit: Int,
    val waypoints: List<SimWaypoint>
)

object SimulationManager {

    val routes = listOf(
        SimRoute(
            id = "isa_causeway",
            name = "Sh Isa Bin Salman Causeway",
            description = "Muharraq towards Manama (Limit 100 km/h). Camera CW08-S.",
            defaultSpeedKmh = 115f, // Overspeed test
            speedLimit = 100,
            waypoints = listOf(
                SimWaypoint(26.2612, 50.6025), // ~1.2 km away
                SimWaypoint(26.2585, 50.5998), // ~800m away
                SimWaypoint(26.2550, 50.5963), // ~450m away (Milestone 1)
                SimWaypoint(26.2532, 50.5946), // ~250m away (Milestone 2)
                SimWaypoint(26.2520, 50.5934), // ~110m away (Milestone 3 Urgent)
                SimWaypoint(26.2513, 50.5927), // Passing Camera CW08-S
                SimWaypoint(26.2495, 50.5910), // Camera passed
                SimWaypoint(26.2460, 50.5875)
            )
        ),
        SimRoute(
            id = "december_ave",
            name = "16th December Avenue",
            description = "From CIO signal towards GDT (Limit 100 km/h). Camera X199-W.",
            defaultSpeedKmh = 112f,
            speedLimit = 100,
            waypoints = listOf(
                SimWaypoint(26.1578, 50.5600), // ~1 km away
                SimWaypoint(26.1577, 50.5552), // ~600m away
                SimWaypoint(26.1576, 50.5525), // ~330m away (Milestone 2)
                SimWaypoint(26.1575, 50.5505), // ~130m away (Milestone 3 Urgent)
                SimWaypoint(26.1575, 50.5492), // Passing Camera X199-W
                SimWaypoint(26.1574, 50.5450), // Camera passed
                SimWaypoint(26.1572, 50.5409)  // Approaching next camera
            )
        ),
        SimRoute(
            id = "khalifa_hwy",
            name = "Shaikh Khalifa Bin Salman Hwy",
            description = "Expressway driving towards Seef (Limit 120 km/h).",
            defaultSpeedKmh = 135f, // Overspeed test
            speedLimit = 120,
            waypoints = listOf(
                SimWaypoint(26.1950, 50.5250), // ~1.5 km
                SimWaypoint(26.2020, 50.5270), // ~700m
                SimWaypoint(26.2050, 50.5280), // ~400m
                SimWaypoint(26.2075, 50.5288), // ~160m (Urgent)
                SimWaypoint(26.2090, 50.5292), // Passing camera
                SimWaypoint(26.2130, 50.5305)  // Passed
            )
        ),
        SimRoute(
            id = "safe_cruise",
            name = "Safe Cruise (Under Limit)",
            description = "Driving at 85 km/h on 100 km/h highway (Informative alerts).",
            defaultSpeedKmh = 85f, // Safe test
            speedLimit = 100,
            waypoints = listOf(
                SimWaypoint(26.2612, 50.6025),
                SimWaypoint(26.2585, 50.5998),
                SimWaypoint(26.2550, 50.5963),
                SimWaypoint(26.2532, 50.5946),
                SimWaypoint(26.2520, 50.5934),
                SimWaypoint(26.2513, 50.5927),
                SimWaypoint(26.2495, 50.5910)
            )
        )
    )
}
