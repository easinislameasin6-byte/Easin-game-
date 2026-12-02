package com.example.npcAI

import com.example.R
import com.example.businessSystem.BusinessPortfolio
import com.example.mapEditor.MapStructure
import com.example.mapEditor.StructureType
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

data class NpcChatMessage(
    val isPlayer: Boolean,
    val senderBn: String,
    val textBn: String
)

data class NpcStepOutcome(
    val npcs: List<NpcCharacter>,
    val structureVisits: Map<String, Int>
)

object NpcAiEngine {

    private val newbornNamesMale = listOf("তানভীর", "সাদমান", "আরিফ", "মাহিন", "রাফি", "নাঈম", "সাকিব", "ফাহিম")
    private val newbornNamesFemale = listOf("তানিয়া", "মীম", "নুসরাত", "সাদিয়া", "রাইসা", "তাসনিম", "জারা", "মিতু")
    private val residentColors = listOf(0xFF2E7D32L, 0xFF6A1B9AL, 0xFF00838FL, 0xFFD84315L, 0xFF3949ABL, 0xFFC2185BL)

    fun createInitialNpcs(): List<NpcCharacter> = listOf(
        NpcCharacter(
            id = "npc_rahim",
            nameBn = "রহিম চাচা",
            role = NpcRole.CATTLE_WORKER,
            portraitRes = R.drawable.img_rahim_human_1796248317599,
            shirtColorHex = 0xFFEFE6D5,
            accentColorHex = 0xFFB71C1C,
            hasBeard = true,
            homeStructureId = "str_house_1",
            assignedStructureId = "str_shed_1",
            x = 2.5f,
            y = 2.0f,
            targetX = 2.5f,
            targetY = 2.0f,
            activity = NpcActivityState.WORKING_AT_CATTLE_SHED
        ),
        NpcCharacter(
            id = "npc_karim",
            nameBn = "করিম ভাই",
            role = NpcRole.TEA_SELLER,
            portraitRes = R.drawable.img_karim_human_1796248317048,
            shirtColorHex = 0xFF00897B,
            accentColorHex = 0xFFFFCA28,
            homeStructureId = "str_house_4",
            assignedStructureId = "str_tea_1",
            x = 9.4f,
            y = 4.6f,
            targetX = 9.4f,
            targetY = 4.6f,
            activity = NpcActivityState.WORKING_AT_TEA_STALL
        ),
        NpcCharacter(
            id = "npc_nazmul_teacher",
            nameBn = "নাজমুল স্যার",
            role = NpcRole.TEACHER,
            portraitRes = R.drawable.img_rahim_human_1796248317599,
            shirtColorHex = 0xFFECEFF1,
            accentColorHex = 0xFF1565C0,
            hasBeard = true,
            homeStructureId = "str_house_1",
            assignedStructureId = "str_school_1",
            x = 1.6f,
            y = 3.8f,
            targetX = 1.6f,
            targetY = 3.8f,
            activity = NpcActivityState.TEACHING_AT_SCHOOL
        ),
        NpcCharacter(
            id = "npc_farhana_teacher",
            nameBn = "ফারহানা ম্যাডাম",
            role = NpcRole.TEACHER,
            portraitRes = R.drawable.img_fatema_human_1796248317322,
            shirtColorHex = 0xFF6A1B9A,
            accentColorHex = 0xFFFFD54F,
            isFemale = true,
            homeStructureId = "str_house_4",
            assignedStructureId = "str_school_1",
            x = 2.2f,
            y = 3.6f,
            targetX = 2.2f,
            targetY = 3.6f,
            activity = NpcActivityState.TEACHING_AT_SCHOOL
        ),
        NpcCharacter(
            id = "npc_sajid_student",
            nameBn = "সাজিদ",
            role = NpcRole.STUDENT,
            portraitRes = R.drawable.img_yasin_human_1796248316770,
            shirtColorHex = 0xFFFFFFFF,
            accentColorHex = 0xFF1565C0,
            isYouth = true,
            homeStructureId = "str_house_5",
            assignedStructureId = "str_school_1",
            x = 1.8f,
            y = 4.1f,
            targetX = 1.8f,
            targetY = 4.1f,
            activity = NpcActivityState.STUDYING_AT_SCHOOL
        ),
        NpcCharacter(
            id = "npc_tania_student",
            nameBn = "তানিয়া",
            role = NpcRole.STUDENT,
            portraitRes = R.drawable.img_fatema_human_1796248317322,
            shirtColorHex = 0xFFE3F2FD,
            accentColorHex = 0xFF00838F,
            isFemale = true,
            isYouth = true,
            homeStructureId = "str_house_2",
            assignedStructureId = "str_school_1",
            x = 2.6f,
            y = 4.2f,
            targetX = 2.6f,
            targetY = 4.2f,
            activity = NpcActivityState.STUDYING_AT_SCHOOL
        ),
        NpcCharacter(
            id = "npc_ashraf_office",
            nameBn = "আশরাফ সাহেব",
            role = NpcRole.OFFICE_WORKER,
            portraitRes = R.drawable.img_yasin_human_1796248316770,
            shirtColorHex = 0xFF90CAF9,
            accentColorHex = 0xFF1A237E,
            homeStructureId = "str_house_2",
            assignedStructureId = "str_office_1",
            x = 9.5f,
            y = 2.0f,
            targetX = 9.5f,
            targetY = 2.0f,
            activity = NpcActivityState.WORKING_AT_OFFICE
        ),
        NpcCharacter(
            id = "npc_hamid_court",
            nameBn = "বিচারক হামিদ",
            role = NpcRole.COURT_OFFICER,
            portraitRes = R.drawable.img_rahim_human_1796248317599,
            shirtColorHex = 0xFF212121,
            accentColorHex = 0xFFFFD54F,
            hasBeard = true,
            homeStructureId = "str_house_3",
            assignedStructureId = "str_court_1",
            x = 11.5f,
            y = 2.0f,
            targetX = 11.5f,
            targetY = 2.0f,
            activity = NpcActivityState.WORKING_AT_COURT
        ),
        NpcCharacter(
            id = "npc_rafiq_police",
            nameBn = "ইন্সপেক্টর রফিক",
            role = NpcRole.POLICE_OFFICER,
            portraitRes = R.drawable.img_karim_human_1796248317048,
            shirtColorHex = 0xFF1E3A5F,
            accentColorHex = 0xFFEF5350,
            homeStructureId = "str_house_3",
            assignedStructureId = "str_police_1",
            x = 13.4f,
            y = 2.0f,
            targetX = 13.4f,
            targetY = 2.0f,
            activity = NpcActivityState.PATROLLING_POLICE
        ),
        NpcCharacter(
            id = "npc_fatema",
            nameBn = "ফাতেমা খালা",
            role = NpcRole.SHOPKEEPER,
            portraitRes = R.drawable.img_fatema_human_1796248317322,
            shirtColorHex = 0xFFB8422B,
            accentColorHex = 0xFFE6A72E,
            isFemale = true,
            homeStructureId = "str_house_6",
            assignedStructureId = "str_haat_1",
            x = 11.4f,
            y = 3.8f,
            targetX = 11.4f,
            targetY = 3.8f,
            activity = NpcActivityState.WORKING_AT_SHOP
        )
    )

    fun isNightHour(hourOfDay: Float): Boolean = hourOfDay >= 20.5f || hourOfDay < 5.5f

    fun isWorkHour(hourOfDay: Float): Boolean = hourOfDay in 7.0f..17.5f

    fun stepWithVisits(
        npcs: List<NpcCharacter>,
        mapState: WorldMapState,
        portfolio: BusinessPortfolio,
        hourOfDay: Float,
        dtSec: Float,
        random: Random = Random.Default
    ): NpcStepOutcome {
        val isNight = isNightHour(hourOfDay)
        val houses = mapState.structures.filter {
            it.type == StructureType.SMALL_HOUSE || it.type == StructureType.LARGE_HOUSE
        }
        val visits = mutableMapOf<String, Int>()

        val updated = npcs.map { npc ->
            // If tile underneath became water (player painted pond), gently relocate to nearest walkable ground
            val curGx = npc.x.toInt().coerceIn(0, mapState.cols - 1)
            val curGy = npc.y.toInt().coerceIn(0, mapState.rows - 1)
            var nx = npc.x
            var ny = npc.y
            if (!mapState.isWalkable(curGx, curGy)) {
                val safe = findNearestWalkableCell(mapState, curGx, curGy)
                if (safe != null) {
                    nx = safe.first + 0.5f
                    ny = safe.second + 0.5f
                }
            }

            var nextTargetX = npc.targetX
            var nextTargetY = npc.targetY
            var nextPath = npc.pathWaypoints
            var nextWait = npc.waitTimerSec
            var nextActivity = npc.activity
            var nextFacing = npc.facingRad
            var walking = false

            // Active intermediate waypoint or final target
            val activeGoal = if (nextPath.isNotEmpty()) {
                val wp = nextPath.first()
                Pair(wp.first + 0.5f, wp.second + 0.5f)
            } else {
                Pair(nextTargetX, nextTargetY)
            }

            val dx = activeGoal.first - nx
            val dy = activeGoal.second - ny
            val dist = hypot(dx, dy)

            if (dist > 0.14f) {
                val speed = (if (isNight) 1.45f else 1.10f) * dtSec
                val step = minOf(speed, dist)
                val candX = (nx + (dx / dist) * step).coerceIn(0.35f, mapState.cols - 0.35f)
                val candY = (ny + (dy / dist) * step).coerceIn(0.35f, mapState.rows - 0.35f)
                val candGx = candX.toInt().coerceIn(0, mapState.cols - 1)
                val candGy = candY.toInt().coerceIn(0, mapState.rows - 1)

                if (mapState.isWalkable(candGx, candGy)) {
                    nx = candX
                    ny = candY
                    nextFacing = atan2(dy, dx)
                    walking = true
                } else {
                    // Blocked by water! Recompute walkable path around pond
                    val reroute = findWalkablePath(mapState, nx, ny, nextTargetX, nextTargetY)
                    if (reroute.isNotEmpty()) {
                        nextPath = reroute
                    } else {
                        nextPath = emptyList()
                        nextTargetX = nx
                        nextTargetY = ny
                        nextWait = 0.2f
                    }
                }
            } else if (nextPath.isNotEmpty()) {
                // Reached intermediate road waypoint — advance to next road waypoint
                nextPath = nextPath.drop(1)
                walking = true
            } else {
                // Reached final destination
                if (isNight && houses.isNotEmpty()) {
                    val myHome = houses.firstOrNull { it.id == npc.homeStructureId } ?: houses.first()
                    val entrance = findWalkableSpotNearStructure(mapState, myHome)
                    val hx = entrance.first
                    val hy = entrance.second
                    if (hypot(hx - nx, hy - ny) > 0.45f) {
                        nextTargetX = hx
                        nextTargetY = hy
                        nextPath = findWalkablePath(mapState, nx, ny, hx, hy)
                    } else {
                        nextActivity = NpcActivityState.SLEEPING_AT_HOME
                    }
                } else {
                    if (npc.activity == NpcActivityState.SLEEPING_AT_HOME) {
                        nextActivity = NpcActivityState.WANDERING
                        nextWait = 0f
                    }
                    nextWait -= dtSec
                    if (nextWait <= 0f) {
                        val dest = pickRoleRoutineDestination(npc, mapState, hourOfDay, random)
                        nextTargetX = dest.x
                        nextTargetY = dest.y
                        nextPath = findWalkablePath(mapState, nx, ny, dest.x, dest.y)
                        nextActivity = dest.activity
                        dest.visitedStructureId?.let { sId ->
                            visits[sId] = (visits[sId] ?: 0) + 1
                        }
                        nextWait = if (dest.isWorkingAtPost) 4.5f + random.nextFloat() * 3.5f else 2.0f + random.nextFloat() * 2.5f
                    }
                }
            }

            npc.copy(
                x = nx,
                y = ny,
                targetX = nextTargetX,
                targetY = nextTargetY,
                facingRad = nextFacing,
                isWalking = walking,
                activity = nextActivity,
                waitTimerSec = nextWait,
                pathWaypoints = nextPath
            )
        }
        return NpcStepOutcome(updated, visits)
    }

    fun step(
        npcs: List<NpcCharacter>,
        mapState: WorldMapState,
        portfolio: BusinessPortfolio,
        hourOfDay: Float,
        dtSec: Float,
        random: Random = Random.Default
    ): List<NpcCharacter> = stepWithVisits(npcs, mapState, portfolio, hourOfDay, dtSec, random).npcs

    /**
     * Weighted shortest-path grid router (Dijkstra) that strictly avoids POND_WATER
     * and strongly prefers PAVED_ROAD & DIRT_PATH over grass/plots.
     */
    fun findWalkablePath(
        mapState: WorldMapState,
        startX: Float,
        startY: Float,
        destX: Float,
        destY: Float
    ): List<Pair<Int, Int>> {
        val cols = mapState.cols
        val rows = mapState.rows
        val total = cols * rows
        if (total <= 0) return emptyList()

        val rawSx = startX.toInt().coerceIn(0, cols - 1)
        val rawSy = startY.toInt().coerceIn(0, rows - 1)
        val startCell = if (mapState.isWalkable(rawSx, rawSy)) {
            rawSx to rawSy
        } else {
            findNearestWalkableCell(mapState, rawSx, rawSy) ?: return emptyList()
        }

        val rawDx = destX.toInt().coerceIn(0, cols - 1)
        val rawDy = destY.toInt().coerceIn(0, rows - 1)
        val destCell = if (mapState.isWalkable(rawDx, rawDy)) {
            rawDx to rawDy
        } else {
            findNearestWalkableCell(mapState, rawDx, rawDy) ?: return emptyList()
        }

        if (startCell == destCell) return emptyList()

        val startIdx = startCell.second * cols + startCell.first
        val destIdx = destCell.second * cols + destCell.first

        val dist = IntArray(total) { Int.MAX_VALUE }
        val prev = IntArray(total) { -1 }
        val visited = BooleanArray(total)
        dist[startIdx] = 0

        // Compact min-scan over <= 768 cells avoids PriorityQueue allocations in 30fps loop
        for (iter in 0 until total) {
            var u = -1
            var best = Int.MAX_VALUE
            for (i in 0 until total) {
                if (!visited[i] && dist[i] < best) {
                    best = dist[i]
                    u = i
                }
            }
            if (u == -1 || u == destIdx) break
            visited[u] = true

            val ux = u % cols
            val uy = u / cols
            val neighbors = arrayOf(
                Pair(ux + 1, uy),
                Pair(ux - 1, uy),
                Pair(ux, uy + 1),
                Pair(ux, uy - 1)
            )
            for ((nx, ny) in neighbors) {
                if (nx !in 0 until cols || ny !in 0 until rows) continue
                val tile = mapState.tileAt(nx, ny) ?: continue
                if (!tile.walkable) continue // Strict water block

                val v = ny * cols + nx
                if (visited[v]) continue

                var stepCost = when (tile) {
                    TileType.PAVED_ROAD -> 1
                    TileType.DIRT_PATH -> 2
                    TileType.MARKET_PLAZA, TileType.PARK_LAWN -> 4
                    TileType.GRASS, TileType.PLOT_AVAILABLE -> 15
                    TileType.POND_WATER -> 10000
                }
                if (v != destIdx && mapState.structureAt(nx, ny) != null) {
                    stepCost += 10 // Walk around buildings along roads
                }

                val alt = dist[u] + stepCost
                if (alt < dist[v]) {
                    dist[v] = alt
                    prev[v] = u
                }
            }
        }

        if (dist[destIdx] == Int.MAX_VALUE) return emptyList()

        val reversed = ArrayList<Pair<Int, Int>>()
        var cur = destIdx
        while (cur != -1 && cur != startIdx) {
            reversed.add((cur % cols) to (cur / cols))
            cur = prev[cur]
        }
        reversed.reverse()
        return reversed
    }

    fun findNearestWalkableCell(mapState: WorldMapState, gx: Int, gy: Int): Pair<Int, Int>? {
        val sx = gx.coerceIn(0, mapState.cols - 1)
        val sy = gy.coerceIn(0, mapState.rows - 1)
        if (mapState.isWalkable(sx, sy)) return sx to sy

        var bestCell: Pair<Int, Int>? = null
        var bestDist = Int.MAX_VALUE
        for (y in 0 until mapState.rows) {
            for (x in 0 until mapState.cols) {
                if (mapState.isWalkable(x, y)) {
                    val d = kotlin.math.abs(x - sx) + kotlin.math.abs(y - sy)
                    if (d < bestDist) {
                        bestDist = d
                        bestCell = x to y
                    }
                }
            }
        }
        return bestCell
    }

    private fun findWalkableSpotNearStructure(
        mapState: WorldMapState,
        structure: MapStructure
    ): Pair<Float, Float> {
        val bx = structure.gridX
        val by = structure.gridY
        val candidates = listOf(
            Pair(bx, by + 1),
            Pair(bx, by - 1),
            Pair(bx - 1, by),
            Pair(bx + 1, by)
        )
        val bestNeighbor = candidates
            .filter { (x, y) -> mapState.isWalkable(x, y) }
            .minByOrNull { (x, y) ->
                when (mapState.tileAt(x, y)) {
                    TileType.PAVED_ROAD -> 0
                    TileType.DIRT_PATH -> 1
                    TileType.MARKET_PLAZA, TileType.PARK_LAWN -> 2
                    else -> 3
                }
            }
        return if (bestNeighbor != null) {
            (bestNeighbor.first + 0.5f) to (bestNeighbor.second + 0.5f)
        } else {
            val safe = findNearestWalkableCell(mapState, bx, by)
            if (safe != null) (safe.first + 0.5f) to (safe.second + 0.5f) else (bx + 0.5f) to (by + 0.5f)
        }
    }

    fun trySpawnCitizen(
        currentNpcs: List<NpcCharacter>,
        mapState: WorldMapState,
        idGenerator: () -> String,
        random: Random = Random.Default
    ): Pair<NpcCharacter, String>? {
        val capacity = mapState.totalHousingCapacity()
        if (currentNpcs.size >= capacity) return null

        val houses = mapState.structures.filter {
            it.type == StructureType.SMALL_HOUSE || it.type == StructureType.LARGE_HOUSE
        }
        val home = houses.randomOrNull(random)
        val isFemale = random.nextBoolean()
        val name = if (isFemale) {
            newbornNamesFemale[random.nextInt(newbornNamesFemale.size)]
        } else {
            newbornNamesMale[random.nextInt(newbornNamesMale.size)]
        }

        val availableRoles = mutableListOf<Pair<NpcRole, StructureType?>>()
        if (mapState.structures.any { it.type == StructureType.SCHOOL }) {
            availableRoles.add(NpcRole.STUDENT to StructureType.SCHOOL)
            if (currentNpcs.count { it.role == NpcRole.TEACHER } < 3) {
                availableRoles.add(NpcRole.TEACHER to StructureType.SCHOOL)
            }
        }
        if (mapState.structures.any { it.type == StructureType.OFFICE }) {
            availableRoles.add(NpcRole.OFFICE_WORKER to StructureType.OFFICE)
        }
        if (mapState.structures.any { it.type == StructureType.COURT }) {
            availableRoles.add(NpcRole.COURT_OFFICER to StructureType.COURT)
        }
        if (mapState.structures.any { it.type == StructureType.POLICE_STATION }) {
            availableRoles.add(NpcRole.POLICE_OFFICER to StructureType.POLICE_STATION)
        }
        if (mapState.structures.any { it.type == StructureType.YASIN_CATTLE_SHED }) {
            availableRoles.add(NpcRole.CATTLE_WORKER to StructureType.YASIN_CATTLE_SHED)
        }
        if (mapState.structures.any { it.type == StructureType.TEA_STALL }) {
            availableRoles.add(NpcRole.TEA_SELLER to StructureType.TEA_STALL)
        }
        availableRoles.add(NpcRole.SHOPKEEPER to StructureType.HAAT_STALL)
        availableRoles.add(NpcRole.TOWN_RESIDENT to null)

        val picked = availableRoles[random.nextInt(availableRoles.size)]
        val role = picked.first
        val assignedStructure = picked.second?.let { sType ->
            mapState.structures.filter { it.type == sType }.randomOrNull(random)
        }

        val portrait = if (isFemale) {
            R.drawable.img_fatema_human_1796248317322
        } else if (random.nextBoolean()) {
            R.drawable.img_karim_human_1796248317048
        } else {
            R.drawable.img_yasin_human_1796248316770
        }
        val spawnPos = if (home != null) {
            findWalkableSpotNearStructure(mapState, home)
        } else {
            findRandomWalkableTile(mapState, random, preferRoad = true) ?: (4.5f to 5.5f)
        }
        val walkDest = findRandomWalkableTile(mapState, random, preferRoad = true) ?: spawnPos
        val citizen = NpcCharacter(
            id = idGenerator(),
            nameBn = name,
            role = role,
            portraitRes = portrait,
            shirtColorHex = when (role) {
                NpcRole.POLICE_OFFICER -> 0xFF1E3A5F
                NpcRole.COURT_OFFICER -> 0xFF212121
                NpcRole.TEACHER -> 0xFFECEFF1
                NpcRole.STUDENT -> 0xFFFFFFFF
                else -> residentColors[random.nextInt(residentColors.size)]
            },
            accentColorHex = 0xFFFFCA28,
            isFemale = isFemale,
            isYouth = role == NpcRole.STUDENT,
            homeStructureId = home?.id,
            assignedStructureId = assignedStructure?.id,
            x = spawnPos.first,
            y = spawnPos.second,
            targetX = walkDest.first,
            targetY = walkDest.second,
            pathWaypoints = findWalkablePath(mapState, spawnPos.first, spawnPos.second, walkDest.first, walkDest.second)
        )
        return citizen to "নতুন ${role.labelBn} '$name' শহরে যুক্ত হয়েছে — ব্যবসা ও জনশক্তি বেড়েছে!"
    }

    /**
     * Intelligent citizen urban planning:
     * 1) Builds connecting roads (PAVED_ROAD / DIRT_PATH) toward isolated buildings/plots.
     * 2) Creates new parks (PARK_LAWN + PARK_FOUNTAIN / BAMBOO_BENCH / BANYAN_TREE) where houses lack green spaces.
     * 3) Builds scenic houses (SMALL_HOUSE / LARGE_HOUSE) in top-scoring locations near roads, parks, and water.
     */
    fun tryAutonomousVillageBuild(
        mapState: WorldMapState,
        idGenerator: () -> String,
        random: Random = Random.Default
    ): Pair<WorldMapState, String>? {
        val emptyBuildable = mutableListOf<Pair<Int, Int>>()
        for (y in 0 until mapState.rows) {
            for (x in 0 until mapState.cols) {
                val tile = mapState.tileAt(x, y)
                if (tile != null && tile.buildable && mapState.structureAt(x, y) == null) {
                    emptyBuildable.add(x to y)
                }
            }
        }
        if (emptyBuildable.isEmpty()) return null

        fun isRoadTile(x: Int, y: Int): Boolean {
            val t = mapState.tileAt(x, y)
            return t == TileType.PAVED_ROAD || t == TileType.DIRT_PATH
        }

        fun hasRoadNeighbor(x: Int, y: Int): Boolean =
            isRoadTile(x + 1, y) || isRoadTile(x - 1, y) || isRoadTile(x, y + 1) || isRoadTile(x, y - 1)

        fun hasNearbyPark(x: Int, y: Int, radius: Int = 3): Boolean {
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    if (mapState.tileAt(x + dx, y + dy) == TileType.PARK_LAWN) return true
                    val st = mapState.structureAt(x + dx, y + dy)
                    if (st != null && (st.type == StructureType.PARK_FOUNTAIN || st.type == StructureType.BANYAN_TREE)) {
                        return true
                    }
                }
            }
            return false
        }

        fun hasNearbyPondOrCoast(x: Int, y: Int): Boolean {
            if (x == 0 || y == 0 || x == mapState.cols - 1 || y == mapState.rows - 1) return true
            for (dy in -2..2) {
                for (dx in -2..2) {
                    if (mapState.tileAt(x + dx, y + dy) == TileType.POND_WATER) return true
                }
            }
            return false
        }

        // Priority 1: Build road + street furniture if any building/neighborhood lacks road connection
        val roadBridgeTiles = emptyBuildable.filter { (x, y) ->
            val tile = mapState.tileAt(x, y)
            (tile == TileType.GRASS || tile == TileType.PLOT_AVAILABLE) &&
                hasRoadNeighbor(x, y) &&
                mapState.structures.any { st ->
                    !hasRoadNeighbor(st.gridX, st.gridY) &&
                        kotlin.math.abs(st.gridX - x) + kotlin.math.abs(st.gridY - y) <= 3
                }
        }
        if (roadBridgeTiles.isNotEmpty() && random.nextFloat() < 0.55f) {
            val roadCell = roadBridgeTiles[random.nextInt(roadBridgeTiles.size)]
            val updatedTiles = mapState.tiles.toMutableList()
            val nearPaved = mapState.tileAt(roadCell.first + 1, roadCell.second) == TileType.PAVED_ROAD ||
                mapState.tileAt(roadCell.first - 1, roadCell.second) == TileType.PAVED_ROAD ||
                mapState.tileAt(roadCell.first, roadCell.second + 1) == TileType.PAVED_ROAD ||
                mapState.tileAt(roadCell.first, roadCell.second - 1) == TileType.PAVED_ROAD
            updatedTiles[roadCell.second * mapState.cols + roadCell.first] =
                if (nearPaved) TileType.PAVED_ROAD else TileType.DIRT_PATH

            // Place a roadside lamp post or bench next to the new road
            val lampSpot = emptyBuildable.firstOrNull { (lx, ly) ->
                (lx != roadCell.first || ly != roadCell.second) &&
                    kotlin.math.abs(lx - roadCell.first) + kotlin.math.abs(ly - roadCell.second) <= 2
            } ?: emptyBuildable.first()
            val roadFeature = if (nearPaved) StructureType.LAMP_POST else StructureType.BAMBOO_BENCH
            val newStruct = MapStructure(
                id = idGenerator(),
                type = roadFeature,
                gridX = lampSpot.first,
                gridY = lampSpot.second
            )
            return mapState.copy(
                tiles = updatedTiles,
                structures = mapState.structures + newStruct
            ) to "নাগরিকেরা নিজেরাই সংযোগকারী নতুন রাস্তা ও ${roadFeature.titleBn} তৈরি করেছে!"
        }

        // Priority 2: Create a Park where houses lack nearby park greenery
        val housesNeedingPark = mapState.structures.filter {
            (it.type == StructureType.SMALL_HOUSE || it.type == StructureType.LARGE_HOUSE) &&
                !hasNearbyPark(it.gridX, it.gridY, radius = 3)
        }
        if (housesNeedingPark.isNotEmpty() && random.nextFloat() < 0.50f) {
            val targetHouse = housesNeedingPark.first()
            val parkSpot = emptyBuildable.minByOrNull { (px, py) ->
                kotlin.math.abs(px - targetHouse.gridX) + kotlin.math.abs(py - targetHouse.gridY)
            }
            if (parkSpot != null) {
                val updatedTiles = mapState.tiles.toMutableList()
                updatedTiles[parkSpot.second * mapState.cols + parkSpot.first] = TileType.PARK_LAWN
                val parkFeature = when (random.nextInt(3)) {
                    0 -> StructureType.PARK_FOUNTAIN
                    1 -> StructureType.BANYAN_TREE
                    else -> StructureType.BAMBOO_BENCH
                }
                val newStruct = MapStructure(
                    id = idGenerator(),
                    type = parkFeature,
                    gridX = parkSpot.first,
                    gridY = parkSpot.second
                )
                return mapState.copy(
                    tiles = updatedTiles,
                    structures = mapState.structures + newStruct
                ) to "এলাকার সৌন্দর্য বাড়াতে নাগরিকেরা নিজেরাই নতুন পার্ক ও ${parkFeature.titleBn} গড়ে তুলেছে!"
            }
        }

        // Priority 3: Build House or Tea/Shop in top-scored scenic plot (road access + park + water view)
        val scoredSpots = emptyBuildable.map { (x, y) ->
            var score = 0
            val tile = mapState.tileAt(x, y)
            if (hasRoadNeighbor(x, y)) score += 35
            if (hasNearbyPark(x, y, radius = 3)) score += 25
            if (hasNearbyPondOrCoast(x, y)) score += 20
            if (tile == TileType.PLOT_AVAILABLE) score += 15
            if (tile == TileType.PARK_LAWN) score -= 25 // Prefer preserving existing parks for trees/fountains
            Triple(x, y, score)
        }.sortedByDescending { it.third }

        val topPool = scoredSpots.take(3)
        val picked = topPool[random.nextInt(topPool.size)]
        val bx = picked.first
        val by = picked.second
        val chosenTile = mapState.tileAt(bx, by)

        val buildType = when (chosenTile) {
            TileType.PARK_LAWN -> if (random.nextBoolean()) StructureType.BAMBOO_BENCH else StructureType.BANYAN_TREE
            TileType.MARKET_PLAZA -> if (random.nextBoolean()) StructureType.HAAT_STALL else StructureType.TEA_STALL
            else -> if (hasRoadNeighbor(bx, by) && random.nextFloat() < 0.35f) StructureType.LARGE_HOUSE else StructureType.SMALL_HOUSE
        }

        // If house has no direct road adjacent, citizens also lay a dirt path beside it!
        val updatedTiles = mapState.tiles.toMutableList()
        var laidConnectorRoad = false
        if ((buildType == StructureType.SMALL_HOUSE || buildType == StructureType.LARGE_HOUSE) &&
            !hasRoadNeighbor(bx, by)
        ) {
            val connector = listOf(bx to (by + 1), bx to (by - 1), (bx + 1) to by, (bx - 1) to by)
                .firstOrNull { (cx, cy) ->
                    val ct = mapState.tileAt(cx, cy)
                    (ct == TileType.GRASS || ct == TileType.PLOT_AVAILABLE) && mapState.structureAt(cx, cy) == null
                }
            if (connector != null) {
                updatedTiles[connector.second * mapState.cols + connector.first] = TileType.DIRT_PATH
                laidConnectorRoad = true
            }
        }

        val structure = MapStructure(
            id = idGenerator(),
            type = buildType,
            gridX = bx,
            gridY = by
        )
        val msg = if (laidConnectorRoad) {
            "নাগরিকেরা মনোরম স্থানে নতুন '${buildType.titleBn}' ও সংযোগ রাস্তা নির্মাণ করেছে!"
        } else {
            "নাগরিকেরা রাস্তা ও পার্কের পাশে সুন্দর জায়গায় '${buildType.titleBn}' তৈরি করেছে!"
        }
        return mapState.copy(tiles = updatedTiles, structures = mapState.structures + structure) to msg
    }

    /**
     * Returns citizens who work, study, or live in the given [structure].
     */
    fun citizensForStructure(structure: MapStructure, npcs: List<NpcCharacter>): List<NpcCharacter> {
        val direct = npcs.filter { npc ->
            npc.assignedStructureId == structure.id ||
                ((structure.type == StructureType.SMALL_HOUSE || structure.type == StructureType.LARGE_HOUSE) &&
                    npc.homeStructureId == structure.id)
        }
        if (direct.isNotEmpty()) return direct

        return npcs.filter { npc ->
            when (structure.type) {
                StructureType.SCHOOL -> npc.role == NpcRole.TEACHER || npc.role == NpcRole.STUDENT
                StructureType.OFFICE -> npc.role == NpcRole.OFFICE_WORKER
                StructureType.COURT -> npc.role == NpcRole.COURT_OFFICER
                StructureType.POLICE_STATION -> npc.role == NpcRole.POLICE_OFFICER
                StructureType.YASIN_CATTLE_SHED -> npc.role == NpcRole.CATTLE_WORKER
                StructureType.TEA_STALL -> npc.role == NpcRole.TEA_SELLER
                StructureType.HAAT_STALL,
                StructureType.GROCERY_SHOP,
                StructureType.DAIRY_BOOTH,
                StructureType.PHARMACY_SHOP,
                StructureType.AGRO_GODOWN -> npc.role == NpcRole.SHOPKEEPER
                else -> false
            }
        }
    }

    private data class RoutineDest(
        val x: Float,
        val y: Float,
        val activity: NpcActivityState,
        val isWorkingAtPost: Boolean = false,
        val visitedStructureId: String? = null
    )

    private fun pickRoleRoutineDestination(
        npc: NpcCharacter,
        mapState: WorldMapState,
        hourOfDay: Float,
        random: Random
    ): RoutineDest {
        val workingHours = isWorkHour(hourOfDay)

        if (workingHours) {
            val workplaceType = when (npc.role) {
                NpcRole.TEACHER, NpcRole.STUDENT -> StructureType.SCHOOL
                NpcRole.OFFICE_WORKER -> StructureType.OFFICE
                NpcRole.COURT_OFFICER -> StructureType.COURT
                NpcRole.POLICE_OFFICER -> StructureType.POLICE_STATION
                NpcRole.CATTLE_WORKER -> StructureType.YASIN_CATTLE_SHED
                NpcRole.TEA_SELLER -> StructureType.TEA_STALL
                NpcRole.SHOPKEEPER -> StructureType.HAAT_STALL
                NpcRole.TOWN_RESIDENT -> null
            }

            if (workplaceType != null) {
                if (npc.role == NpcRole.POLICE_OFFICER && random.nextFloat() < 0.40f) {
                    val roadSpot = findRandomWalkableTile(mapState, random, preferRoad = true)
                    if (roadSpot != null) {
                        return RoutineDest(
                            roadSpot.first,
                            roadSpot.second,
                            NpcActivityState.PATROLLING_POLICE
                        )
                    }
                }

                val targetBuilding = mapState.structures.firstOrNull { it.id == npc.assignedStructureId }
                    ?: mapState.structures.firstOrNull { it.type == workplaceType }
                if (targetBuilding != null) {
                    val spot = findWalkableSpotNearStructure(mapState, targetBuilding)
                    val act = when (npc.role) {
                        NpcRole.TEACHER -> NpcActivityState.TEACHING_AT_SCHOOL
                        NpcRole.STUDENT -> NpcActivityState.STUDYING_AT_SCHOOL
                        NpcRole.OFFICE_WORKER -> NpcActivityState.WORKING_AT_OFFICE
                        NpcRole.COURT_OFFICER -> NpcActivityState.WORKING_AT_COURT
                        NpcRole.POLICE_OFFICER -> NpcActivityState.PATROLLING_POLICE
                        NpcRole.CATTLE_WORKER -> NpcActivityState.WORKING_AT_CATTLE_SHED
                        NpcRole.TEA_SELLER -> NpcActivityState.WORKING_AT_TEA_STALL
                        NpcRole.SHOPKEEPER -> NpcActivityState.WORKING_AT_SHOP
                        NpcRole.TOWN_RESIDENT -> NpcActivityState.WANDERING
                    }
                    return RoutineDest(
                        x = spot.first,
                        y = spot.second,
                        activity = act,
                        isWorkingAtPost = true,
                        visitedStructureId = targetBuilding.id
                    )
                }
            }
        }

        val tea = mapState.structures.filter { it.type == StructureType.TEA_STALL }.randomOrNull(random)
        val park = mapState.structures.filter {
            it.type == StructureType.PARK_FOUNTAIN || it.type == StructureType.BAMBOO_BENCH || it.type == StructureType.BANYAN_TREE
        }.randomOrNull(random)
        val shop = mapState.structures.filter {
            it.type == StructureType.HAAT_STALL ||
                it.type == StructureType.GROCERY_SHOP ||
                it.type == StructureType.PHARMACY_SHOP ||
                it.type == StructureType.DAIRY_BOOTH ||
                it.type == StructureType.AGRO_GODOWN
        }.randomOrNull(random)

        val roll = random.nextFloat()
        if (roll < 0.34f && tea != null) {
            val spot = findWalkableSpotNearStructure(mapState, tea)
            return RoutineDest(
                x = spot.first,
                y = spot.second,
                activity = NpcActivityState.DRINKING_TEA,
                visitedStructureId = tea.id
            )
        }
        if (roll < 0.62f && shop != null) {
            val spot = findWalkableSpotNearStructure(mapState, shop)
            return RoutineDest(
                x = spot.first,
                y = spot.second,
                activity = NpcActivityState.BROWSING_HAAT,
                visitedStructureId = shop.id
            )
        }
        if (roll < 0.82f && park != null) {
            val spot = findWalkableSpotNearStructure(mapState, park)
            return RoutineDest(
                x = spot.first,
                y = spot.second,
                activity = NpcActivityState.RELAXING_AT_PARK
            )
        }

        val walk = findRandomWalkableTile(mapState, random, preferRoad = true)
            ?: findRandomWalkableTile(mapState, random, preferRoad = false)
        return if (walk != null) {
            RoutineDest(walk.first, walk.second, NpcActivityState.WANDERING)
        } else {
            RoutineDest(npc.x, npc.y, NpcActivityState.WANDERING)
        }
    }

    private fun findRandomWalkableTile(
        mapState: WorldMapState,
        random: Random,
        preferRoad: Boolean
    ): Pair<Float, Float>? {
        repeat(24) {
            val gx = random.nextInt(mapState.cols)
            val gy = random.nextInt(mapState.rows)
            val t = mapState.tileAt(gx, gy)
            if (t != null && t.walkable) {
                if (!preferRoad || t == TileType.PAVED_ROAD || t == TileType.DIRT_PATH) {
                    return (gx + 0.5f) to (gy + 0.5f)
                }
            }
        }
        return null
    }
}
