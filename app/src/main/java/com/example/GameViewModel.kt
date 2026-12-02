package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.banglaLocalization.BanglaStrings
import com.example.businessSystem.BusinessActionResult
import com.example.businessSystem.BusinessEngine
import com.example.businessSystem.BusinessPortfolio
import com.example.businessSystem.BusinessType
import com.example.businessSystem.LivestockBreed
import com.example.cloud.CloudSaveRepository
import com.example.data.GameDatabase
import com.example.data.GameSaveRepository
import com.example.data.GameSnapshot
import com.example.mapEditor.MapEditResult
import com.example.mapEditor.MapEditTool
import com.example.mapEditor.MapEditorEngine
import com.example.mapEditor.MapStructure
import com.example.mapEditor.StructureType
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import com.example.npcAI.NpcAiEngine
import com.example.npcAI.NpcCharacter
import com.example.render3d.World3DCamera
import com.example.vehicles.VehicleEntity
import com.example.vehicles.VehicleSimulation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

data class BuildingDailyStats(
    val customersOrCupsToday: Int = 0,
    val incomeToday: Int = 0
)

data class GameUiState(
    val isLoaded: Boolean = false,
    val portfolio: BusinessPortfolio = BusinessPortfolio(),
    val mapState: WorldMapState = MapEditorEngine.createDefaultWorldMap(),
    val yasinX: Float = 4.2f,
    val yasinY: Float = 3.2f,
    val yasinTargetX: Float = 4.2f,
    val yasinTargetY: Float = 3.2f,
    val yasinPathWaypoints: List<Pair<Int, Int>> = emptyList(),
    val yasinFacingRad: Float = 0.5f,
    val isYasinWalking: Boolean = false,
    val hourOfDay: Float = 9.0f,
    val autoVillageGrowth: Boolean = true,
    val camera: World3DCamera = World3DCamera(targetX = 8.0f, targetY = 6.0f, zoom = 1.05f),
    val npcs: List<NpcCharacter> = NpcAiEngine.createInitialNpcs(),
    val vehicles: List<VehicleEntity> = VehicleSimulation.createInitialVehicles(),
    val buildingStats: Map<String, BuildingDailyStats> = emptyMap(),
    val selectedStructureId: String? = null,
    val isEditMode: Boolean = false,
    val activeEditTool: MapEditTool = MapEditTool.PLACE,
    val selectedBuildType: StructureType = StructureType.SMALL_HOUSE,
    val selectedPaintTile: TileType = TileType.PAVED_ROAD,
    val movingStructureId: String? = null,
    val showBusinessSheet: Boolean = false,
    val statusBannerBn: String? = null,
    val cloudSyncErrorBn: String? = null,
    val simTimeSec: Float = 0f
) {
    fun selectedStructure(): MapStructure? =
        selectedStructureId?.let { id -> mapState.structures.firstOrNull { it.id == id } }

    fun totalBusinessBonusPercent(): Int =
        BusinessEngine.populationGrowthBonusPercent(npcs.size) + mapState.civicBusinessBonusPercent()

    fun timePeriodBn(): String = when {
        hourOfDay < 6.0f -> "ভোর"
        hourOfDay < 12.0f -> "সকাল"
        hourOfDay < 16.5f -> "দুপুর"
        hourOfDay < 19.0f -> "বিকাল"
        hourOfDay < 20.5f -> "সন্ধ্যা"
        else -> "রাত"
    }
}

class GameViewModel(
    application: Application,
    private val userId: String? = null
) : AndroidViewModel(application) {

    companion object {
        fun factory(application: Application, userId: String?): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(application, userId) as T
                }
            }
    }

    private val repository = GameSaveRepository(
        GameDatabase.getInstance(application).gameSaveDao()
    )
    private val cloudRepository = CloudSaveRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lifeTickAccumulator = 0f

    init {
        viewModelScope.launch {
            val cloudResult = userId?.let { uid -> cloudRepository.loadCloudSnapshot(uid) }
            val cloudSaved = cloudResult?.getOrNull()
            val saved = cloudSaved ?: repository.loadSnapshot()
            val syncedMap = syncStructureLevels(saved.mapState, saved.portfolio)
            val safeCell = NpcAiEngine.findNearestWalkableCell(
                syncedMap,
                saved.yasinX.toInt(),
                saved.yasinY.toInt()
            )
            val safeYasinX = if (syncedMap.isWalkable(saved.yasinX.toInt(), saved.yasinY.toInt())) {
                saved.yasinX
            } else {
                (safeCell?.first ?: 4) + 0.5f
            }
            val safeYasinY = if (syncedMap.isWalkable(saved.yasinX.toInt(), saved.yasinY.toInt())) {
                saved.yasinY
            } else {
                (safeCell?.second ?: 5) + 0.5f
            }

            _uiState.update {
                it.copy(
                    isLoaded = true,
                    portfolio = saved.portfolio,
                    mapState = syncedMap,
                    buildingStats = createSeedBuildingStats(syncedMap),
                    yasinX = safeYasinX,
                    yasinY = safeYasinY,
                    yasinTargetX = safeYasinX,
                    yasinTargetY = safeYasinY,
                    cloudSyncErrorBn = cloudResult?.exceptionOrNull()?.let { "ক্লাউড সিঙ্ক অফলাইনে: লোকাল ডেটা লোড হয়েছে" },
                    camera = World3DCamera(
                        targetX = syncedMap.cols * 0.5f,
                        targetY = syncedMap.rows * 0.5f,
                        zoom = 1.05f
                    )
                )
            }
            if (userId != null && cloudSaved == null) {
                cloudRepository.saveCloudSnapshot(userId, saved, _uiState.value.npcs.size)
            }
            startSimulationLoop()
        }
    }

    private fun createSeedBuildingStats(mapState: WorldMapState): Map<String, BuildingDailyStats> {
        val seeded = mutableMapOf<String, BuildingDailyStats>()
        for (s in mapState.structures) {
            seeded[s.id] = when (s.type) {
                StructureType.TEA_STALL -> BuildingDailyStats(customersOrCupsToday = 14 * s.level, incomeToday = 350 * s.level)
                StructureType.YASIN_CATTLE_SHED -> BuildingDailyStats(customersOrCupsToday = 3 * s.level, incomeToday = 1200 * s.level)
                StructureType.HAAT_STALL -> BuildingDailyStats(customersOrCupsToday = 9 * s.level, incomeToday = 540 * s.level)
                StructureType.GROCERY_SHOP -> BuildingDailyStats(customersOrCupsToday = 11 * s.level, incomeToday = 660 * s.level)
                StructureType.DAIRY_BOOTH -> BuildingDailyStats(customersOrCupsToday = 8 * s.level, incomeToday = 720 * s.level)
                StructureType.PHARMACY_SHOP -> BuildingDailyStats(customersOrCupsToday = 6 * s.level, incomeToday = 480 * s.level)
                StructureType.AGRO_GODOWN -> BuildingDailyStats(customersOrCupsToday = 5 * s.level, incomeToday = 950 * s.level)
                else -> BuildingDailyStats()
            }
        }
        return seeded
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            var lastTime = System.nanoTime()
            while (isActive) {
                delay(33L)
                val now = System.nanoTime()
                val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0.01f, 0.08f)
                lastTime = now

                var shouldPersist = false
                _uiState.update { state ->
                    var nyX = state.yasinX
                    var nyY = state.yasinY
                    var nyPath = state.yasinPathWaypoints
                    var nyTargetX = state.yasinTargetX
                    var nyTargetY = state.yasinTargetY
                    var facing = state.yasinFacingRad
                    var walking = false

                    val activeGoal = if (nyPath.isNotEmpty()) {
                        val wp = nyPath.first()
                        Pair(wp.first + 0.5f, wp.second + 0.5f)
                    } else {
                        Pair(nyTargetX, nyTargetY)
                    }

                    val dx = activeGoal.first - nyX
                    val dy = activeGoal.second - nyY
                    val dist = hypot(dx, dy)
                    if (dist > 0.12f) {
                        val speed = 2.9f * dt
                        val step = minOf(speed, dist)
                        val candX = (nyX + (dx / dist) * step).coerceIn(0.35f, state.mapState.cols - 0.35f)
                        val candY = (nyY + (dy / dist) * step).coerceIn(0.35f, state.mapState.rows - 0.35f)
                        if (state.mapState.isWalkable(candX.toInt(), candY.toInt())) {
                            nyX = candX
                            nyY = candY
                            facing = atan2(dy, dx)
                            walking = true
                        } else {
                            nyPath = NpcAiEngine.findWalkablePath(state.mapState, nyX, nyY, nyTargetX, nyTargetY)
                            if (nyPath.isEmpty()) {
                                nyTargetX = nyX
                                nyTargetY = nyY
                            }
                        }
                    } else if (nyPath.isNotEmpty()) {
                        nyPath = nyPath.drop(1)
                        walking = true
                    }

                    val nextHour = (state.hourOfDay + dt * 0.17f) % 24f

                    val npcOutcome = NpcAiEngine.stepWithVisits(
                        npcs = state.npcs,
                        mapState = state.mapState,
                        portfolio = state.portfolio,
                        hourOfDay = nextHour,
                        dtSec = dt
                    )
                    val nextVehicles = VehicleSimulation.step(
                        vehicles = state.vehicles,
                        dtSec = dt,
                        mapState = state.mapState
                    )

                    var nextMap = state.mapState
                    var updatedNpcs = npcOutcome.npcs
                    var banner = state.statusBannerBn
                    var nextCash = state.portfolio.cash
                    val updatedStats = state.buildingStats.toMutableMap()

                    // Update live today's customers/tea cups & income when citizens visit shops & stalls
                    if (npcOutcome.structureVisits.isNotEmpty()) {
                        for ((sId, visitsCount) in npcOutcome.structureVisits) {
                            val struct = nextMap.structures.firstOrNull { it.id == sId } ?: continue
                            val prev = updatedStats[sId] ?: BuildingDailyStats()
                            val perVisitEarn = when (struct.type) {
                                StructureType.TEA_STALL -> 30 * struct.level
                                StructureType.HAAT_STALL -> 65 * struct.level
                                StructureType.GROCERY_SHOP -> 55 * struct.level
                                StructureType.DAIRY_BOOTH -> 80 * struct.level
                                StructureType.PHARMACY_SHOP -> 70 * struct.level
                                StructureType.AGRO_GODOWN -> 110 * struct.level
                                StructureType.YASIN_CATTLE_SHED -> 90 * struct.level
                                else -> 0
                            }
                            val addedUnits = when (struct.type) {
                                StructureType.TEA_STALL -> visitsCount * 2
                                else -> visitsCount
                            }
                            val earned = visitsCount * perVisitEarn
                            updatedStats[sId] = prev.copy(
                                customersOrCupsToday = prev.customersOrCupsToday + addedUnits,
                                incomeToday = prev.incomeToday + earned
                            )
                            if (earned > 0) {
                                nextCash += earned / 3
                            }
                        }
                    }

                    // Autonomous citizen birth & city building growth every ~18 seconds
                    lifeTickAccumulator += dt
                    if (state.autoVillageGrowth && lifeTickAccumulator >= 18f) {
                        lifeTickAccumulator = 0f
                        val roll = Random.nextFloat()
                        if (roll < 0.60f) {
                            val born = NpcAiEngine.trySpawnCitizen(
                                currentNpcs = updatedNpcs,
                                mapState = nextMap,
                                idGenerator = { "npc_auto_${UUID.randomUUID().toString().take(6)}" }
                            )
                            if (born != null) {
                                updatedNpcs = updatedNpcs + born.first
                                banner = born.second
                            }
                        } else {
                            val built = NpcAiEngine.tryAutonomousVillageBuild(
                                mapState = nextMap,
                                idGenerator = { "str_auto_${UUID.randomUUID().toString().take(6)}" }
                            )
                            if (built != null) {
                                nextMap = built.first
                                banner = built.second
                                shouldPersist = true
                            }
                        }
                    }

                    state.copy(
                        portfolio = if (nextCash != state.portfolio.cash) state.portfolio.copy(cash = nextCash) else state.portfolio,
                        yasinX = nyX,
                        yasinY = nyY,
                        yasinTargetX = nyTargetX,
                        yasinTargetY = nyTargetY,
                        yasinPathWaypoints = nyPath,
                        yasinFacingRad = facing,
                        isYasinWalking = walking,
                        hourOfDay = nextHour,
                        mapState = nextMap,
                        npcs = updatedNpcs,
                        vehicles = nextVehicles,
                        buildingStats = updatedStats,
                        statusBannerBn = banner,
                        simTimeSec = state.simTimeSec + dt
                    )
                }
                if (shouldPersist) {
                    persistCurrentState()
                }
            }
        }
    }

    fun toggleAutoVillageGrowth() {
        _uiState.update { s ->
            val next = !s.autoVillageGrowth
            s.copy(
                autoVillageGrowth = next,
                statusBannerBn = if (next) {
                    "স্বয়ংক্রিয় শহর বৃদ্ধি চালু: জনসংখ্যা বাড়লে ব্যবসা ও আয়ও বাড়বে!"
                } else {
                    "স্বয়ংক্রিয় শহর বৃদ্ধি সাময়িকভাবে বন্ধ করা হয়েছে।"
                }
            )
        }
    }

    fun expandMap() {
        val state = _uiState.value
        val res = MapEditorEngine.expandMap(state.mapState, state.portfolio.cash)
        applyMapEditResult(res)
    }

    fun upgradeStructure(structureId: String) {
        val state = _uiState.value
        val res = MapEditorEngine.upgradeStructure(state.mapState, structureId, state.portfolio.cash)
        applyMapEditResult(res)
    }

    fun dismissBuildingInspector() {
        _uiState.update { it.copy(selectedStructureId = null) }
    }

    fun openBusinessFromInspector() {
        _uiState.update { it.copy(selectedStructureId = null, showBusinessSheet = true) }
    }

    fun orbitCamera(deltaYawDeg: Float, deltaPitchDeg: Float = 0f) {
        _uiState.update { s ->
            val nextYaw = (s.camera.yawDeg + deltaYawDeg + 360f) % 360f
            val nextPitch = (s.camera.pitchDeg + deltaPitchDeg).coerceIn(28f, 66f)
            s.copy(camera = s.camera.copy(yawDeg = nextYaw, pitchDeg = nextPitch))
        }
    }

    fun zoomCamera(multiplier: Float) {
        _uiState.update { s ->
            val nextZoom = (s.camera.zoom * multiplier).coerceIn(0.50f, 2.85f)
            s.copy(camera = s.camera.copy(zoom = nextZoom))
        }
    }

    fun panCamera(worldDx: Float, worldDy: Float) {
        _uiState.update { s ->
            val nx = (s.camera.targetX + worldDx).coerceIn(-1.2f, s.mapState.cols + 1.2f)
            val ny = (s.camera.targetY + worldDy).coerceIn(-1.2f, s.mapState.rows + 1.2f)
            s.copy(camera = s.camera.copy(targetX = nx, targetY = ny))
        }
    }

    fun resetCamera() {
        _uiState.update { s ->
            s.copy(
                camera = World3DCamera(
                    targetX = s.mapState.cols * 0.5f,
                    targetY = s.mapState.rows * 0.5f,
                    zoom = 1.05f
                )
            )
        }
    }

    private fun syncStructureLevels(mapState: WorldMapState, portfolio: BusinessPortfolio): WorldMapState {
        val farmLevel = portfolio.getBusiness(BusinessType.CATTLE_FARM).level
        val updated = mapState.structures.map { s ->
            when (s.type) {
                StructureType.YASIN_CATTLE_SHED -> s.copy(level = maxOf(s.level, farmLevel))
                StructureType.DAIRY_BOOTH -> s.copy(level = maxOf(s.level, portfolio.getBusiness(BusinessType.DAIRY_SHOP).level))
                StructureType.AGRO_GODOWN -> s.copy(level = maxOf(s.level, portfolio.getBusiness(BusinessType.AGRO_TRADING).level))
                StructureType.TEA_STALL -> s.copy(level = maxOf(s.level, portfolio.getBusiness(BusinessType.TEA_STALL).level))
                else -> s
            }
        }
        return mapState.copy(structures = updated)
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        val snapshot = GameSnapshot(
            portfolio = s.portfolio,
            mapState = s.mapState,
            yasinX = s.yasinX,
            yasinY = s.yasinY
        )
        viewModelScope.launch {
            repository.saveSnapshot(snapshot)
            userId?.let { uid ->
                val res = cloudRepository.saveCloudSnapshot(uid, snapshot, s.npcs.size)
                if (res.isFailure) {
                    _uiState.update { it.copy(cloudSyncErrorBn = "ক্লাউড সিঙ্কে সাময়িক সমস্যা") }
                } else if (_uiState.value.cloudSyncErrorBn != null) {
                    _uiState.update { it.copy(cloudSyncErrorBn = null) }
                }
            }
        }
    }

    fun onWorldTapped(worldX: Float, worldY: Float) {
        val state = _uiState.value
        if (worldX < 0f || worldX >= state.mapState.cols.toFloat() ||
            worldY < 0f || worldY >= state.mapState.rows.toFloat()
        ) {
            showBanner(
                if (state.isEditMode) "ম্যাপের ভেতরের ঘরে ট্যাপ করুন (অথবা ম্যাপ বড় করুন)"
                else "চারপাশে গভীর নদী ও পানি! পানিতে নামা যাবে না।"
            )
            return
        }

        val gridX = worldX.toInt().coerceIn(0, state.mapState.cols - 1)
        val gridY = worldY.toInt().coerceIn(0, state.mapState.rows - 1)

        if (state.isEditMode) {
            handleMapEditTap(gridX, gridY)
            return
        }

        val tappedStructure = state.mapState.structureAt(gridX, gridY)
        if (tappedStructure != null) {
            val standX = (gridX + 0.5f).coerceIn(0.4f, state.mapState.cols - 0.4f)
            val standY = (gridY + 0.95f).coerceIn(0.4f, state.mapState.rows - 0.4f)
            val safeStand = if (state.mapState.isWalkable(standX.toInt(), standY.toInt())) {
                standX to standY
            } else {
                val cell = NpcAiEngine.findNearestWalkableCell(state.mapState, gridX, gridY)
                if (cell != null) (cell.first + 0.5f) to (cell.second + 0.5f) else standX to standY
            }
            val path = NpcAiEngine.findWalkablePath(
                state.mapState,
                state.yasinX,
                state.yasinY,
                safeStand.first,
                safeStand.second
            )
            _uiState.update {
                it.copy(
                    yasinTargetX = safeStand.first,
                    yasinTargetY = safeStand.second,
                    yasinPathWaypoints = path,
                    selectedStructureId = tappedStructure.id
                )
            }
            return
        }

        if (state.mapState.isWalkable(gridX, gridY)) {
            val destX = worldX.coerceIn(0.4f, state.mapState.cols - 0.4f)
            val destY = worldY.coerceIn(0.4f, state.mapState.rows - 0.4f)
            val path = NpcAiEngine.findWalkablePath(
                state.mapState,
                state.yasinX,
                state.yasinY,
                destX,
                destY
            )
            _uiState.update {
                it.copy(
                    selectedStructureId = null,
                    yasinTargetX = destX,
                    yasinTargetY = destY,
                    yasinPathWaypoints = path
                )
            }
        } else {
            showBanner("পানিতে নামা যাবে না! রাস্তা বা সবুজ জমি দিয়ে চলাচল করুন।")
        }
    }

    private fun handleMapEditTap(gridX: Int, gridY: Int) {
        val state = _uiState.value
        when (state.activeEditTool) {
            MapEditTool.PLACE -> {
                val res = MapEditorEngine.placeStructure(
                    mapState = state.mapState,
                    type = state.selectedBuildType,
                    gridX = gridX,
                    gridY = gridY,
                    playerCash = state.portfolio.cash,
                    idGenerator = { "str_${UUID.randomUUID().toString().take(6)}" }
                )
                applyMapEditResult(res)
            }
            MapEditTool.PAINT_TILE -> {
                val res = MapEditorEngine.paintTile(
                    mapState = state.mapState,
                    tileType = state.selectedPaintTile,
                    gridX = gridX,
                    gridY = gridY,
                    playerCash = state.portfolio.cash
                )
                applyMapEditResult(res)
            }
            MapEditTool.MOVE -> {
                val movingId = state.movingStructureId
                if (movingId == null) {
                    val found = state.mapState.structureAt(gridX, gridY)
                    if (found == null) {
                        showBanner(BanglaStrings.SELECT_MOVE_SOURCE)
                    } else {
                        _uiState.update {
                            it.copy(
                                movingStructureId = found.id,
                                statusBannerBn = "'${found.type.titleBn}' নির্বাচিত হয়েছে — ${BanglaStrings.SELECT_MOVE_DEST}"
                            )
                        }
                    }
                } else {
                    val res = MapEditorEngine.moveStructure(
                        mapState = state.mapState,
                        structureId = movingId,
                        targetX = gridX,
                        targetY = gridY
                    )
                    _uiState.update { it.copy(movingStructureId = null) }
                    applyMapEditResult(res)
                }
            }
            MapEditTool.REMOVE -> {
                val res = MapEditorEngine.removeStructure(state.mapState, gridX, gridY)
                applyMapEditResult(res)
            }
            MapEditTool.NONE -> Unit
        }
    }

    private fun applyMapEditResult(result: MapEditResult) {
        when (result) {
            is MapEditResult.Success -> {
                _uiState.update { s ->
                    val nextPortfolio = s.portfolio.copy(
                        cash = (s.portfolio.cash + result.cashDelta).coerceAtLeast(0)
                    )
                    val synced = syncStructureLevels(result.mapState, nextPortfolio)
                    s.copy(
                        mapState = synced,
                        portfolio = nextPortfolio,
                        statusBannerBn = result.messageBn
                    )
                }
                persistCurrentState()
            }
            is MapEditResult.Failure -> showBanner(result.reasonBn)
        }
    }

    fun toggleEditMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isEditMode = enabled,
                activeEditTool = if (enabled) MapEditTool.PLACE else MapEditTool.NONE,
                movingStructureId = null,
                showBusinessSheet = false,
                selectedStructureId = null,
                statusBannerBn = if (enabled) BanglaStrings.EDIT_MODE_TITLE else null
            )
        }
    }

    fun selectEditTool(tool: MapEditTool) {
        _uiState.update {
            it.copy(
                activeEditTool = tool,
                movingStructureId = null,
                statusBannerBn = when (tool) {
                    MapEditTool.PLACE -> "বসানোর জন্য খালি জমি বা পার্ক/বাজারের জায়গায় ট্যাপ করুন"
                    MapEditTool.PAINT_TILE -> "রাস্তা, পানি, পার্ক বা জমি বানাতে ম্যাপের যেকোনো ঘরে ট্যাপ করুন"
                    MapEditTool.MOVE -> BanglaStrings.SELECT_MOVE_SOURCE
                    MapEditTool.REMOVE -> BanglaStrings.SELECT_REMOVE_TARGET
                    MapEditTool.NONE -> null
                }
            )
        }
    }

    fun selectBuildStructure(type: StructureType) {
        _uiState.update {
            it.copy(
                selectedBuildType = type,
                activeEditTool = MapEditTool.PLACE,
                movingStructureId = null
            )
        }
    }

    fun selectPaintTile(tileType: TileType) {
        _uiState.update {
            it.copy(
                selectedPaintTile = tileType,
                activeEditTool = MapEditTool.PAINT_TILE,
                movingStructureId = null
            )
        }
    }

    fun setBusinessSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showBusinessSheet = visible) }
    }

    fun buyCattle(breed: LivestockBreed) {
        val result = BusinessEngine.buyCattle(_uiState.value.portfolio, breed) {
            "lot_${UUID.randomUUID().toString().take(6)}"
        }
        applyBusinessResult(result)
    }

    fun feedAllLivestock() {
        applyBusinessResult(BusinessEngine.feedAllLivestock(_uiState.value.portfolio))
    }

    fun sellCattle(lotId: String) {
        applyBusinessResult(BusinessEngine.sellCattle(_uiState.value.portfolio, lotId))
    }

    fun unlockOrSelectBusiness(type: BusinessType) {
        val portfolio = _uiState.value.portfolio
        val unit = portfolio.getBusiness(type)
        if (unit.unlocked) {
            _uiState.update {
                it.copy(
                    portfolio = BusinessEngine.switchActiveBusiness(it.portfolio, type),
                    statusBannerBn = "${type.titleBn} এখন সক্রিয় ব্যবসা!"
                )
            }
            persistCurrentState()
        } else {
            applyBusinessResult(BusinessEngine.unlockBusiness(portfolio, type))
        }
    }

    fun upgradeBusiness(type: BusinessType) {
        applyBusinessResult(BusinessEngine.upgradeBusiness(_uiState.value.portfolio, type))
    }

    fun advanceDay() {
        val currentState = _uiState.value
        val result = BusinessEngine.advanceDay(
            portfolio = currentState.portfolio,
            citizenCount = currentState.npcs.size,
            civicBonusPercent = currentState.mapState.civicBusinessBonusPercent()
        )
        applyBusinessResult(result)

        _uiState.update { s ->
            s.copy(buildingStats = createSeedBuildingStats(s.mapState))
        }

        if (_uiState.value.autoVillageGrowth) {
            val state = _uiState.value
            val born = NpcAiEngine.trySpawnCitizen(
                currentNpcs = state.npcs,
                mapState = state.mapState,
                idGenerator = { "npc_auto_${UUID.randomUUID().toString().take(6)}" }
            )
            if (born != null) {
                _uiState.update {
                    it.copy(
                        npcs = it.npcs + born.first,
                        statusBannerBn = "${it.statusBannerBn.orEmpty()} • ${born.second}"
                    )
                }
            }
        }
    }

    private fun applyBusinessResult(result: BusinessActionResult) {
        when (result) {
            is BusinessActionResult.Success -> {
                _uiState.update { s ->
                    s.copy(
                        portfolio = result.portfolio,
                        mapState = syncStructureLevels(s.mapState, result.portfolio),
                        statusBannerBn = result.feedbackBn
                    )
                }
                persistCurrentState()
            }
            is BusinessActionResult.Failure -> showBanner(result.reasonBn)
        }
    }

    fun resetWorld() {
        viewModelScope.launch {
            val fresh = repository.resetGame()
            userId?.let { uid ->
                cloudRepository.saveCloudSnapshot(uid, fresh, NpcAiEngine.createInitialNpcs().size)
            }
            _uiState.update {
                GameUiState(
                    isLoaded = true,
                    portfolio = fresh.portfolio,
                    mapState = fresh.mapState,
                    buildingStats = createSeedBuildingStats(fresh.mapState),
                    yasinX = fresh.yasinX,
                    yasinY = fresh.yasinY,
                    yasinTargetX = fresh.yasinX,
                    yasinTargetY = fresh.yasinY,
                    camera = World3DCamera(
                        targetX = fresh.mapState.cols * 0.5f,
                        targetY = fresh.mapState.rows * 0.5f,
                        zoom = 1.05f
                    ),
                    statusBannerBn = "নতুন করে ইয়াসিনের থ্রিডি শহর ও ব্যবসা শুরু হয়েছে!"
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerBn = null) }
    }

    private fun showBanner(messageBn: String) {
        _uiState.update { it.copy(statusBannerBn = messageBn) }
    }
}
