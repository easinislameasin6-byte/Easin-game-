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
        // Dirt path in cattle & residential neighborhood
        for (x in 1..6) {
            tiles[2 * cols + x] = TileType.DIRT_PATH
        }
        tiles[3 * cols + 3] = TileType.DIRT_PATH
        tiles[4 * cols + 3] = TileType.DIRT_PATH

        // Market plaza (x=9..14, y=1..4)
        for (y in 1..4) {
            for (x in 9..14) {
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
            MapStructure("str_shed_1", StructureType.YASIN_CATTLE_SHED, 2, 1, level = 1),
            MapStructure("str_house_1", StructureType.SMALL_HOUSE, 4, 1),
            MapStructure("str_house_2", StructureType.LARGE_HOUSE, 10, 8),
            MapStructure("str_house_3", StructureType.SMALL_HOUSE, 12, 8),
            MapStructure("str_park_1", StructureType.PARK_FOUNTAIN, 5, 8),
            MapStructure("str_bench_1", StructureType.BAMBOO_BENCH, 5, 9),
            MapStructure("str_tree_1", StructureType.BANYAN_TREE, 6, 1),
            MapStructure("str_tree_2", StructureType.BANYAN_TREE, 4, 9),
            MapStructure("str_haat_1", StructureType.HAAT_STALL, 10, 1),
            MapStructure("str_haat_2", StructureType.GROCERY_SHOP, 12, 1),
            MapStructure("str_tea_1", StructureType.TEA_STALL, 9, 4),
            MapStructure("str_stand_1", StructureType.RICKSHAW_STAND, 8, 6),
            MapStructure("str_lamp_1", StructureType.LAMP_POST, 6, 4),
            MapStructure("str_lamp_2", StructureType.LAMP_POST, 8, 4),
            MapStructure("str_lamp_3", StructureType.LAMP_POST, 6, 6)
        )

        return WorldMapState(
            cols = cols,
            rows = rows,
            tiles = tiles,
            structures = initialStructures
        )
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
        // Extend main East-West road (y = 5) and North-South road (x = 7) into new border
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
