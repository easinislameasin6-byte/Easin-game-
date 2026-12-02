package com.example

import com.example.banglaLocalization.BanglaStrings
import com.example.businessSystem.BusinessActionResult
import com.example.businessSystem.BusinessEngine
import com.example.businessSystem.BusinessPortfolio
import com.example.businessSystem.BusinessType
import com.example.businessSystem.LivestockBreed
import com.example.mapEditor.MapEditResult
import com.example.mapEditor.MapEditorEngine
import com.example.mapEditor.StructureType
import com.example.mapEditor.TileType
import com.example.npcAI.NpcAiEngine
import com.example.render3d.World3DCamera
import com.example.vehicles.VehicleSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun banglaFormatting_formatsDigitsAndTakaCorrectly() {
        assertEquals("৪৫,০০০", BanglaStrings.formatTaka(45000).removePrefix("৳"))
        assertEquals("৳১,২৫,০০০", BanglaStrings.formatTaka(125000))
        assertEquals("১২", BanglaStrings.toBanglaDigits(12))
    }

    @Test
    fun businessEngine_buyFeedSellAndUnlockFlow() {
        var portfolio = BusinessPortfolio(cash = 50000)

        val buyRes = BusinessEngine.buyCattle(portfolio, LivestockBreed.LOCAL_GOAT) { "test_goat_1" }
        assertTrue(buyRes is BusinessActionResult.Success)
        portfolio = (buyRes as BusinessActionResult.Success).portfolio
        assertEquals(43500, portfolio.cash)
        assertEquals(2, portfolio.livestock.size)

        val dayRes = BusinessEngine.advanceDay(portfolio)
        assertTrue(dayRes is BusinessActionResult.Success)
        portfolio = (dayRes as BusinessActionResult.Success).portfolio
        assertEquals(2, portfolio.day)

        val sellRes = BusinessEngine.sellCattle(portfolio, "test_goat_1")
        assertTrue(sellRes is BusinessActionResult.Success)
        portfolio = (sellRes as BusinessActionResult.Success).portfolio
        assertEquals(1, portfolio.livestock.size)

        val unlockTea = BusinessEngine.unlockBusiness(portfolio, BusinessType.TEA_STALL)
        assertTrue(unlockTea is BusinessActionResult.Success)
        val unlockedPortfolio = (unlockTea as BusinessActionResult.Success).portfolio
        assertTrue(unlockedPortfolio.getBusiness(BusinessType.TEA_STALL).unlocked)
    }

    @Test
    fun mapEditorEngine_placeMoveRemovePaintAndExpand() {
        val map = MapEditorEngine.createDefaultWorldMap()
        assertEquals(16, map.cols)
        assertEquals(12, map.rows)

        // Road at y = 5 should reject structure placement
        val roadPlace = MapEditorEngine.placeStructure(
            mapState = map,
            type = StructureType.SMALL_HOUSE,
            gridX = 2,
            gridY = 5,
            playerCash = 20000,
            idGenerator = { "id1" }
        )
        assertTrue(roadPlace is MapEditResult.Failure)

        // Valid plot at (9, 7) -> place Small House
        val validPlace = MapEditorEngine.placeStructure(
            mapState = map,
            type = StructureType.SMALL_HOUSE,
            gridX = 9,
            gridY = 7,
            playerCash = 20000,
            idGenerator = { "custom_house_1" }
        )
        assertTrue(validPlace is MapEditResult.Success)
        val map2 = (validPlace as MapEditResult.Success).mapState
        assertEquals(-3500, validPlace.cashDelta)

        // Paint park lawn & paved road manually
        val paintRes = MapEditorEngine.paintTile(map2, TileType.PARK_LAWN, 11, 7, 20000)
        assertTrue(paintRes is MapEditResult.Success)
        val map3 = (paintRes as MapEditResult.Success).mapState
        assertEquals(TileType.PARK_LAWN, map3.tileAt(11, 7))

        // Expand map 16x12 -> 20x16
        val expandRes = MapEditorEngine.expandMap(map3, 20000)
        assertTrue(expandRes is MapEditResult.Success)
        val expanded = (expandRes as MapEditResult.Success).mapState
        assertEquals(20, expanded.cols)
        assertEquals(16, expanded.rows)
    }

    @Test
    fun npcAiEngine_birthSelfBuildAndNightSleepCycle() {
        val map = MapEditorEngine.createDefaultWorldMap()
        val npcs = NpcAiEngine.createInitialNpcs()
        assertTrue(NpcAiEngine.isNightHour(22.0f))
        assertFalse(NpcAiEngine.isNightHour(10.0f))

        // Verify civic buildings exist with positive radius
        val school = map.structures.firstOrNull { it.type == StructureType.SCHOOL }
        assertTrue(school != null)
        assertTrue(school!!.radiusTiles() > 3.0f)
        assertTrue(map.structures.any { it.type == StructureType.OFFICE })
        assertTrue(map.structures.any { it.type == StructureType.COURT })
        assertTrue(map.structures.any { it.type == StructureType.POLICE_STATION })

        // Verify teachers & students are linked to school
        val schoolFolks = NpcAiEngine.citizensForStructure(school, npcs)
        assertTrue(schoolFolks.any { it.role == com.example.npcAI.NpcRole.TEACHER })
        assertTrue(schoolFolks.any { it.role == com.example.npcAI.NpcRole.STUDENT })

        // Verify population & civic bonus increase daily business income
        val baseDay = BusinessEngine.advanceDay(BusinessPortfolio(cash = 50000), citizenCount = 5, civicBonusPercent = 0) as BusinessActionResult.Success
        val boomDay = BusinessEngine.advanceDay(BusinessPortfolio(cash = 50000), citizenCount = 16, civicBonusPercent = 40) as BusinessActionResult.Success
        assertTrue(boomDay.portfolio.cash > baseDay.portfolio.cash)

        val spawned = NpcAiEngine.trySpawnCitizen(npcs, map, { "new_npc_1" })
        assertTrue(spawned != null)

        val autoBuilt = NpcAiEngine.tryAutonomousVillageBuild(map, { "auto_str_1" })
        assertTrue(autoBuilt != null)
        assertEquals(map.structures.size + 1, autoBuilt!!.first.structures.size)
    }

    @Test
    fun vehicleSimulation_advancesVehiclesSmoothly() {
        val initial = VehicleSimulation.createInitialVehicles()
        val next = VehicleSimulation.step(initial, 1.0f)
        assertEquals(initial.size, next.size)
        assertTrue(next.first().x != initial.first().x || next.first().y != initial.first().y)
    }

    @Test
    fun world3DCamera_projectionAndUnprojectionRoundTrip() {
        val cam = World3DCamera(yawDeg = 52f, pitchDeg = 42f, zoom = 1.4f)
        val wx = 4.25f
        val wy = 6.75f
        val projected = cam.project(wx, wy, 0f, 1080f, 1920f)
        val picked = cam.screenToWorldGround(projected.sx, projected.sy, 1080f, 1920f)
        assertTrue(picked != null)
        assertEquals(wx, picked!!.first, 0.02f)
        assertEquals(wy, picked.second, 0.02f)
    }

    @Test
    fun npcAiEngine_roadPathfindingStrictlyAvoidsWaterAndSimulatesSafely() {
        val map = MapEditorEngine.createDefaultWorldMap()
        // Path from (0.5, 9.5) to (4.5, 9.5) across pond at x=1..3, y=8..10 must route around pond!
        val path = NpcAiEngine.findWalkablePath(map, 0.5f, 9.5f, 4.5f, 9.5f)
        assertTrue(path.isNotEmpty())
        assertTrue(path.none { (gx, gy) -> map.tileAt(gx, gy) == TileType.POND_WATER })

        var npcs = NpcAiEngine.createInitialNpcs()
        var portfolio = BusinessPortfolio(cash = 50000)
        repeat(60) {
            val outcome = NpcAiEngine.stepWithVisits(npcs, map, portfolio, 10.5f, 0.1f)
            npcs = outcome.npcs
            for (npc in npcs) {
                val tile = map.tileAt(npc.x.toInt(), npc.y.toInt())
                assertTrue(tile != null && tile.walkable)
            }
        }
    }
}
