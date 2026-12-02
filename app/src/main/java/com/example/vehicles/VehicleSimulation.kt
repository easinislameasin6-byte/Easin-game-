package com.example.vehicles

import com.example.mapEditor.MapEditorEngine
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import kotlin.math.abs
import kotlin.random.Random

object VehicleSimulation {
    private val callouts = mapOf(
        VehicleType.RICKSHAW to listOf("টুং টুং!", "সাইড দেন ভাই!", "মামা যাবেন নাকি?"),
        VehicleType.VAN to listOf("গরুর ঘাস-খৈল নিবেন?", "তাজা সবজি আছে!"),
        VehicleType.CNG to listOf("ভোঁ ভোঁ!", "হাটের মোড়ে নামবেন?"),
        VehicleType.PICKUP_TRUCK to listOf("গরু পরিবহন চলছে", "নতুন রাস্তায় যাচ্ছি!")
    )

    fun createInitialVehicles(): List<VehicleEntity> = listOf(
        VehicleEntity(
            id = "veh_rickshaw_1",
            type = VehicleType.RICKSHAW,
            x = 2.5f,
            y = 5.5f,
            direction = VehicleDirection.EAST,
            routeAxis = RouteAxis.HORIZONTAL_MAIN_ROAD,
            primaryColorHex = 0xFFD93829
        ),
        VehicleEntity(
            id = "veh_van_1",
            type = VehicleType.VAN,
            x = 12.5f,
            y = 5.5f,
            direction = VehicleDirection.WEST,
            routeAxis = RouteAxis.HORIZONTAL_MAIN_ROAD,
            primaryColorHex = 0xFF1E88E5
        ),
        VehicleEntity(
            id = "veh_cng_1",
            type = VehicleType.CNG,
            x = 7.5f,
            y = 1.5f,
            direction = VehicleDirection.SOUTH,
            routeAxis = RouteAxis.VERTICAL_MAIN_ROAD,
            primaryColorHex = 0xFF1B8E4D
        ),
        VehicleEntity(
            id = "veh_pickup_1",
            type = VehicleType.PICKUP_TRUCK,
            x = 7.5f,
            y = 9.5f,
            direction = VehicleDirection.NORTH,
            routeAxis = RouteAxis.VERTICAL_MAIN_ROAD,
            primaryColorHex = 0xFFEF6C00
        )
    )

    fun step(
        vehicles: List<VehicleEntity>,
        dtSec: Float,
        mapState: WorldMapState = MapEditorEngine.createDefaultWorldMap(),
        random: Random = Random.Default
    ): List<VehicleEntity> {
        return vehicles.map { v ->
            val delta = v.type.speedTilesPerSec * dtSec
            var nx = v.x
            var ny = v.y
            var dir = v.direction

            when (dir) {
                VehicleDirection.EAST -> nx += delta
                VehicleDirection.WEST -> nx -= delta
                VehicleDirection.SOUTH -> ny += delta
                VehicleDirection.NORTH -> ny -= delta
            }

            // Check if vehicle crossed tile center or exited bounds -> pick next connected road!
            val gx = nx.toInt().coerceIn(0, mapState.cols - 1)
            val gy = ny.toInt().coerceIn(0, mapState.rows - 1)
            val centerX = gx + 0.5f
            val centerY = gy + 0.5f

            val outOfBounds = nx < 0.2f || nx > mapState.cols - 0.2f || ny < 0.2f || ny > mapState.rows - 0.2f
            val nearCenter = abs(nx - centerX) < delta * 1.15f && abs(ny - centerY) < delta * 1.15f

            if (outOfBounds) {
                dir = opposite(dir)
                nx = nx.coerceIn(0.5f, mapState.cols - 0.5f)
                ny = ny.coerceIn(0.5f, mapState.rows - 0.5f)
            } else if (nearCenter) {
                val nextDir = chooseRoadDirection(gx, gy, dir, mapState, random)
                if (nextDir != dir) {
                    nx = centerX
                    ny = centerY
                    dir = nextDir
                }
            }

            var nextCallout = v.calloutBn
            var nextTimer = (v.calloutTimer - dtSec).coerceAtLeast(0f)
            if (nextTimer <= 0f) {
                nextCallout = null
                if (random.nextFloat() < 0.007f) {
                    val options = callouts[v.type].orEmpty()
                    if (options.isNotEmpty()) {
                        nextCallout = options[random.nextInt(options.size)]
                        nextTimer = 2.6f
                    }
                }
            }

            v.copy(x = nx, y = ny, direction = dir, calloutBn = nextCallout, calloutTimer = nextTimer)
        }
    }

    private fun chooseRoadDirection(
        gx: Int,
        gy: Int,
        current: VehicleDirection,
        mapState: WorldMapState,
        random: Random
    ): VehicleDirection {
        fun isRoad(x: Int, y: Int): Boolean {
            val t = mapState.tileAt(x, y)
            return t == TileType.PAVED_ROAD || t == TileType.DIRT_PATH
        }

        val candidates = mutableListOf<VehicleDirection>()
        if (isRoad(gx + 1, gy)) candidates.add(VehicleDirection.EAST)
        if (isRoad(gx - 1, gy)) candidates.add(VehicleDirection.WEST)
        if (isRoad(gx, gy + 1)) candidates.add(VehicleDirection.SOUTH)
        if (isRoad(gx, gy - 1)) candidates.add(VehicleDirection.NORTH)

        if (candidates.isEmpty()) return current
        val nonReverse = candidates.filter { it != opposite(current) }
        if (nonReverse.isEmpty()) return candidates.first()

        // Prefer staying straight 70% of the time if straight is available, otherwise turn onto newly built roads!
        return if (current in nonReverse && (nonReverse.size == 1 || random.nextFloat() < 0.70f)) {
            current
        } else {
            nonReverse[random.nextInt(nonReverse.size)]
        }
    }

    private fun opposite(dir: VehicleDirection): VehicleDirection = when (dir) {
        VehicleDirection.EAST -> VehicleDirection.WEST
        VehicleDirection.WEST -> VehicleDirection.EAST
        VehicleDirection.SOUTH -> VehicleDirection.NORTH
        VehicleDirection.NORTH -> VehicleDirection.SOUTH
    }
}
