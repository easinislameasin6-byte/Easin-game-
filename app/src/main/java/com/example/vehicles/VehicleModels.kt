package com.example.vehicles

enum class VehicleType(val labelBn: String, val speedTilesPerSec: Float) {
    RICKSHAW("রিকশা", 1.55f),
    VAN("ভ্যানগাড়ি", 1.25f),
    CNG("সিএনজি অটোরিকশা", 2.25f),
    PICKUP_TRUCK("পিকআপ ভ্যান", 1.95f)
}

enum class VehicleDirection {
    EAST, WEST, NORTH, SOUTH
}

data class VehicleEntity(
    val id: String,
    val type: VehicleType,
    val x: Float,
    val y: Float,
    val direction: VehicleDirection,
    val routeAxis: RouteAxis,
    val primaryColorHex: Long,
    val calloutBn: String? = null,
    val calloutTimer: Float = 0f
)

enum class RouteAxis {
    HORIZONTAL_MAIN_ROAD, // y = 4.0f, x = -0.8f..14.8f
    VERTICAL_MAIN_ROAD    // x = 6.0f, y = -0.8f..10.8f
}
