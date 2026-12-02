package com.example.mapEditor

import com.example.banglaLocalization.BanglaStrings

sealed interface MapEditResult {
    data class Success(val mapState: WorldMapState, val cashDelta: Int, val messageBn: String) : MapEditResult
    data class Failure(val reasonBn: String) : MapEditResult
}

object MapEditorEngine {
    const val INITIAL_COLS = 16
    const val INITIAL_ROWS = 12
    const val MAX_COLS = 32
    const val MAX_ROWS = 24
    const val EXPAND_COST = 6000

    fun createDefaultWorldMap(): WorldMapState {
        val cols = INITIAL_COLS
        val rows = INITIAL_ROWS
        val tiles = MutableList(cols * rows) { TileType.GRASS }

        // Main East-West paved road at y = 5
        for (x in 0 until cols) {
            tiles[5 * cols + x] = TileType.PAVED_ROAD
        }
        // Main North-South paved road at x = 7
        for (y in 0 until rows) {
            tiles[y * cols + 7] = TileType.PAVED_ROAD
        }
        // Secondary civic & residential paths
        for (x in 1..6) {
            tiles[2 * cols + x] = TileType.DIRT_PATH
        }
        tiles[3 * cols + 3] = TileType.DIRT_PATH
        tiles[4 * cols + 3] = TileType.DIRT_PATH

        // Market & Civic Plaza (x=8..14, y=1..4)
        for (y in 1..4) {
            for (x in 8..14) {
                tiles[y * cols + x] = TileType.MARKET_PLAZA
            }
        }

        // Village pond (x=1..3, y=8..10)
        for (y in 8..10) {
            for (x in 1..3) {
                tiles[y * cols + x] = TileType.POND_WATER
            }
        }

        // Central Park lawn next to pond (x=4..6, y=7..10)
        for (y in 7..10) {
            for (x in 4..6) {
                tiles[y * cols + x] = TileType.PARK_LAWN
            }
        }

        // Residential & buildable plots (x=9..14, y=7..10)
        for (y in 7..10) {
            for (x in 9..14) {
                tiles[y * cols + x] = TileType.PLOT_AVAILABLE
            }
        }

        val initialStructures = listOf(
            // Northwest: Cattle farm, School & Homes
            MapStructure("str_shed_1", StructureType.YASIN_CATTLE_SHED, 2, 1, level = 1),
            MapStructure("str_house_1", StructureType.SMALL_HOUSE, 4, 1),
            MapStructure("str_tree_1", StructureType.BANYAN_TREE, 6, 1),
            MapStructure("str_school_1", StructureType.SCHOOL, 1, 3),
            MapStructure("str_house_4", StructureType.SMALL_HOUSE, 5, 3),
            MapStructure("str_lamp_1", StructureType.LAMP_POST, 6, 4),

            // Northeast: Office, Court, Police Station, Clinic & Market Shops
            MapStructure("str_office_1", StructureType.OFFICE, 9, 1),
            MapStructure("str_court_1", StructureType.COURT, 11, 1),
            MapStructure("str_police_1", StructureType.POLICE_STATION, 13, 1),
            MapStructure("str_tea_1", StructureType.TEA_STALL, 9, 4),
            MapStructure("str_haat_1", StructureType.HAAT_STALL, 11, 3),
            MapStructure("str_haat_2", StructureType.GROCERY_SHOP, 13, 3),
            MapStructure("str_hospital_1", StructureType.HOSPITAL, 14, 4),
            MapStructure("str_lamp_2", StructureType.LAMP_POST, 8, 4),

            // Southwest: Pond, Park & Lakeside Home
            MapStructure("str_house_5", StructureType.LARGE_HOUSE, 2, 7),
            MapStructure("str_park_1", StructureType.PARK_FOUNTAIN, 5, 8),
            MapStructure("str_bench_1", StructureType.BAMBOO_BENCH, 5, 9),
            MapStructure("str_tree_2", StructureType.BANYAN_TREE, 4, 9),
            MapStructure("str_lamp_3", StructureType.LAMP_POST, 6, 6),

            // Southeast: Homes & Rickshaw Stand (leaving (9,7) and (11,7) open)
            MapStructure("str_stand_1", StructureType.RICKSHAW_STAND, 8, 6),
            MapStructure("str_house_2", StructureType.LARGE_HOUSE, 10, 8),
            MapStructure("str_house_3", StructureType.LARGE_HOUSE, 12, 8),
            MapStructure("str_house_6", StructureType.SMALL_HOUSE, 13, 10)
        )

        return WorldMapState(
            cols = cols,
            rows = rows,
            tiles = tiles,
            structures = initialStructures
        )
    }

    /**
     * Ensures older saved maps receive the essential civic buildings (School, Office, Court, Police Station).
     */
    fun migrateOldSaveIfMissingCivic(savedMap: WorldMapState): WorldMapState {
        val needed = listOf(
            StructureType.SCHOOL to Pair(1, 3),
            StructureType.OFFICE to Pair(9, 1),
            StructureType.COURT to Pair(11, 1),
            StructureType.POLICE_STATION to Pair(13, 1)
        )
        var current = savedMap
        for ((type, preferred) in needed) {
            if (current.structures.none { it.type == type }) {
                val spot = findCleanSpot(current, preferred.first, preferred.second)
                if (spot != null) {
                    val tileIdx = spot.second * current.cols + spot.first
                    val updatedTiles = current.tiles.toMutableList()
                    if (!updatedTiles[tileIdx].buildable) {
                        updatedTiles[tileIdx] = TileType.MARKET_PLAZA
                    }
                    current = current.copy(
                        tiles = updatedTiles,
                        structures = current.structures + MapStructure(
                            id = "str_civic_${type.name.lowercase()}",
                            type = type,
                            gridX = spot.first,
                            gridY = spot.second
                        )
                    )
                }
            }
        }
        return current
    }

    private fun findCleanSpot(mapState: WorldMapState, prefX: Int, prefY: Int): Pair<Int, Int>? {
        val px = prefX.coerceIn(0, mapState.cols - 1)
        val py = prefY.coerceIn(0, mapState.rows - 1)
        if (mapState.tileAt(px, py)?.buildable == true && mapState.structureAt(px, py) == null) {
            return px to py
        }
        for (y in 0 until mapState.rows) {
            for (x in 0 until mapState.cols) {
                val t = mapState.tileAt(x, y)
                if (t != null && t.buildable && mapState.structureAt(x, y) == null) {
                    return x to y
                }
            }
        }
        return null
    }

    fun expandMap(
        mapState: WorldMapState,
        playerCash: Int,
        addCols: Int = 4,
        addRows: Int = 4
    ): MapEditResult {
        val nextCols = (mapState.cols + addCols).coerceAtMost(MAX_COLS)
        val nextRows = (mapState.rows + addRows).coerceAtMost(MAX_ROWS)
        if (nextCols == mapState.cols && nextRows == mapState.rows) {
            return MapEditResult.Failure("ম্যাপটি ইতোমধ্যে সর্বোচ্চ আকারে (${MAX_COLS}×${MAX_ROWS}) পৌঁছেছে!")
        }
        if (playerCash < EXPAND_COST) {
            return MapEditResult.Failure("ম্যাপ বড় করতে ${BanglaStrings.formatTaka(EXPAND_COST)} প্রয়োজন!")
        }

        val newTiles = MutableList(nextCols * nextRows) { TileType.PLOT_AVAILABLE }
        for (y in 0 until mapState.rows) {
            for (x in 0 until mapState.cols) {
                newTiles[y * nextCols + x] = mapState.tiles[y * mapState.cols + x]
            }
        }
        for (x in mapState.cols until nextCols) {
            newTiles[5 * nextCols + x] = TileType.PAVED_ROAD
        }
        for (y in mapState.rows until nextRows) {
            newTiles[y * nextCols + 7] = TileType.PAVED_ROAD
        }

        return MapEditResult.Success(
            mapState = mapState.copy(cols = nextCols, rows = nextRows, tiles = newTiles),
            cashDelta = -EXPAND_COST,
            messageBn = "ম্যাপ বড় হয়ে ${BanglaStrings.toBanglaDigits(nextCols)}×${BanglaStrings.toBanglaDigits(nextRows)} হয়েছে!"
        )
    }

    fun paintTile(
        mapState: WorldMapState,
        tileType: TileType,
        gridX: Int,
        gridY: Int,
        playerCash: Int
    ): MapEditResult {
        val current = mapState.tileAt(gridX, gridY)
            ?: return MapEditResult.Failure("ম্যাপের বাইরে পরিবর্তন করা যাবে না।")
        if (current == tileType) {
            return MapEditResult.Failure("এখানে আগে থেকেই ${tileType.labelBn} রয়েছে।")
        }
        if (!tileType.buildable && mapState.structureAt(gridX, gridY) != null) {
            return MapEditResult.Failure("এখানে স্থাপনা আছে! আগে স্থাপনাটি সরান বা তুলুন।")
        }
        if (playerCash < tileType.paintCost) {
            return MapEditResult.Failure(BanglaStrings.NOT_ENOUGH_MONEY)
        }
        val updatedTiles = mapState.tiles.toMutableList()
        updatedTiles[gridY * mapState.cols + gridX] = tileType
        return MapEditResult.Success(
            mapState = mapState.copy(tiles = updatedTiles),
            cashDelta = -tileType.paintCost,
            messageBn = "${tileType.labelBn} তৈরি করা হয়েছে (${BanglaStrings.formatTaka(tileType.paintCost)})"
        )
    }

    fun placeStructure(
        mapState: WorldMapState,
        type: StructureType,
        gridX: Int,
        gridY: Int,
        playerCash: Int,
        idGenerator: () -> String
    ): MapEditResult {
        val tile = mapState.tileAt(gridX, gridY)
            ?: return MapEditResult.Failure("ম্যাপের বাইরে স্থাপনা বসানো যাবে না।")
        if (!tile.buildable) {
            return MapEditResult.Failure(BanglaStrings.CANNOT_BUILD_ON_ROAD)
        }
        if (mapState.structureAt(gridX, gridY) != null) {
            return MapEditResult.Failure("এই জায়গায় আগে থেকেই একটি স্থাপনা আছে!")
        }
        if (playerCash < type.buildCost) {
            return MapEditResult.Failure(BanglaStrings.NOT_ENOUGH_MONEY)
        }
        val newStructure = MapStructure(
            id = idGenerator(),
            type = type,
            gridX = gridX,
            gridY = gridY
        )
        return MapEditResult.Success(
            mapState = mapState.copy(structures = mapState.structures + newStructure),
            cashDelta = -type.buildCost,
            messageBn = "${type.titleBn} বসানো হয়েছে! (${BanglaStrings.formatTaka(type.buildCost)})"
        )
    }

    fun upgradeStructure(
        mapState: WorldMapState,
        structureId: String,
        playerCash: Int
    ): MapEditResult {
        val existing = mapState.structures.find { it.id == structureId }
            ?: return MapEditResult.Failure("ভবনটি খুঁজে পাওয়া যায়নি।")
        if (existing.level >= 3) {
            return MapEditResult.Failure("${existing.type.titleBn} সর্বোচ্চ ধাপ (৩) এ রয়েছে!")
        }
        val cost = (existing.type.buildCost * 0.7f * existing.level).toInt().coerceAtLeast(1000)
        if (playerCash < cost) {
            return MapEditResult.Failure("আপগ্রেডের জন্য ${BanglaStrings.formatTaka(cost)} প্রয়োজন!")
        }
        val updated = mapState.structures.map {
            if (it.id == structureId) it.copy(level = it.level + 1) else it
        }
        return MapEditResult.Success(
            mapState = mapState.copy(structures = updated),
            cashDelta = -cost,
            messageBn = "${existing.type.titleBn} ধাপ ${BanglaStrings.toBanglaDigits(existing.level + 1)}-এ উন্নীত!"
        )
    }

    fun moveStructure(
        mapState: WorldMapState,
        structureId: String,
        targetX: Int,
        targetY: Int
    ): MapEditResult {
        val existing = mapState.structures.find { it.id == structureId }
            ?: return MapEditResult.Failure("স্থাপনাটি খুঁজে পাওয়া যায়নি।")
        val tile = mapState.tileAt(targetX, targetY)
            ?: return MapEditResult.Failure("ম্যাপের বাইরে সরানো যাবে না।")
        if (!tile.buildable) {
            return MapEditResult.Failure(BanglaStrings.CANNOT_BUILD_ON_ROAD)
        }
        if (mapState.structureAt(targetX, targetY) != null) {
            return MapEditResult.Failure("নতুন জায়গাটি খালি নয়!")
        }
        val updated = mapState.structures.map {
            if (it.id == structureId) it.copy(gridX = targetX, gridY = targetY) else it
        }
        return MapEditResult.Success(
            mapState = mapState.copy(structures = updated),
            cashDelta = 0,
            messageBn = BanglaStrings.MOVED_SUCCESS
        )
    }

    fun removeStructure(
        mapState: WorldMapState,
        gridX: Int,
        gridY: Int
    ): MapEditResult {
        val existing = mapState.structureAt(gridX, gridY)
            ?: return MapEditResult.Failure("এখানে কোনো স্থাপনা নেই।")
        if (existing.type == StructureType.YASIN_CATTLE_SHED &&
            mapState.structures.count { it.type == StructureType.YASIN_CATTLE_SHED } <= 1
        ) {
            return MapEditResult.Failure("ইয়াসিনের প্রধান গরুর গোয়ালটি পুরোপুরি তুলে ফেলা যাবে না!")
        }
        val refund = existing.type.buildCost / 2
        return MapEditResult.Success(
            mapState = mapState.copy(structures = mapState.structures.filterNot { it.id == existing.id }),
            cashDelta = refund,
            messageBn = "${existing.type.titleBn} সরানো হয়েছে (+${BanglaStrings.formatTaka(refund)})"
        )
    }
}
