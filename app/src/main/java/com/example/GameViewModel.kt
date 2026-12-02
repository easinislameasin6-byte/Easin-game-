package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.banglaLocalization.BanglaStrings
import com.example.banglaLocalization.NpcAiDialogueProvider
import com.example.banglaLocalization.RuleBasedNpcDialogueProvider
import com.example.businessSystem.BusinessActionResult
import com.example.businessSystem.BusinessEngine
import com.example.businessSystem.BusinessPortfolio
import com.example.businessSystem.BusinessType
import com.example.businessSystem.LivestockBreed
import com.example.data.GameDatabase
import com.example.data.GameSaveRepository
import com.example.data.GameSnapshot
import com.example.mapEditor.MapEditResult
import com.example.mapEditor.MapEditTool
import com.example.mapEditor.MapEditorEngine
import com.example.mapEditor.StructureType
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import com.example.npcAI.NpcAiEngine
import com.example.npcAI.NpcCharacter
import com.example.npcAI.NpcChatMessage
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

data class GameUiState(
    val isLoaded: Boolean = false,
    val portfolio: BusinessPortfolio = BusinessPortfolio(),
    val mapState: WorldMapState = MapEditorEngine.createDefaultWorldMap(),
    val yasinX: Float = 4.2f,
    val yasinY: Float = 3.2f,
    val yasinTargetX: Float = 4.2f,
    val yasinTargetY: Float = 3.2f,
    val yasinFacingRad: Float = 0.5f,
    val isYasinWalking: Boolean = false,
    val hourOfDay: Float = 9.0f,
    val autoVillageGrowth: Boolean = true,
    val camera: World3DCamera = World3DCamera(targetX = 8.0f, targetY = 6.0f, zoom = 1.05f),
    val npcs: List<NpcCharacter> = NpcAiEngine.createInitialNpcs(),
    val vehicles: List<VehicleEntity> = VehicleSimulation.createInitialVehicles(),
    val isEditMode: Boolean = false,
    val activeEditTool: MapEditTool = MapEditTool.PLACE,
    val selectedBuildType: StructureType = StructureType.SMALL_HOUSE,
    val selectedPaintTile: TileType = TileType.PAVED_ROAD,
    val movingStructureId: String? = null,
    val showBusinessSheet: Boolean = false,
    val selectedNpc: NpcCharacter? = null,
    val npcChatMessages: List<NpcChatMessage> = emptyList(),
    val isAiReplying: Boolean = false,
    val statusBannerBn: String? = null,
    val simTimeSec: Float = 0f
) {
    fun timePeriodBn(): String = when {
        hourOfDay < 6.0f -> "ভোর"
        hourOfDay < 12.0f -> "সকাল"
        hourOfDay < 16.5f -> "দুপুর"
        hourOfDay < 19.0f -> "বিকাল"
        hourOfDay < 20.5f -> "সন্ধ্যা"
        else -> "রাত"
    }
}

class GameViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repository = GameSaveRepository(
        GameDatabase.getInstance(application).gameSaveDao()
    )
    private val dialogueProvider: NpcAiDialogueProvider = RuleBasedNpcDialogueProvider()

    val isCloudAiEnabled: Boolean
        get() = dialogueProvider.isCloudAiEnabled

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var lifeTickAccumulator = 0f

    init {
        viewModelScope.launch {
            val saved = repository.loadSnapshot()
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    portfolio = saved.portfolio,
                    mapState = syncStructureLevels(saved.mapState, saved.portfolio),
                    yasinX = saved.yasinX,
                    yasinY = saved.yasinY,
                    yasinTargetX = saved.yasinX,
                    yasinTargetY = saved.yasinY,
                    camera = World3DCamera(
                        targetX = saved.mapState.cols * 0.5f,
                        targetY = saved.mapState.rows * 0.5f,
                        zoom = 1.05f
                    )
                )
            }
            startSimulationLoop()
        }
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
                    val dx = state.yasinTargetX - state.yasinX
                    val dy = state.yasinTargetY - state.yasinY
                    val dist = hypot(dx, dy)
                    var nyX = state.yasinX
                    var nyY = state.yasinY
                    var facing = state.yasinFacingRad
                    var walking = false
                    if (dist > 0.06f) {
                        val speed = 2.8f * dt
                        val step = minOf(speed, dist)
                        nyX += (dx / dist) * step
                        nyY += (dy / dist) * step
                        facing = atan2(dy, dx)
                        walking = true
                    }

                    // Advance day/night clock (~1 game hour every 6 real seconds)
                    val nextHour = (state.hourOfDay + dt * 0.17f) % 24f

                    val nextNpcs = NpcAiEngine.step(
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
                    var updatedNpcs = nextNpcs
                    var banner = state.statusBannerBn

                    // Autonomous villager birth & self-building cycle every ~18 seconds if enabled
                    lifeTickAccumulator += dt
                    if (state.autoVillageGrowth && lifeTickAccumulator >= 18f) {
                        lifeTickAccumulator = 0f
                        val roll = Random.nextFloat()
                        if (roll < 0.58f) {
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
                        yasinX = nyX,
                        yasinY = nyY,
                        yasinFacingRad = facing,
                        isYasinWalking = walking,
                        hourOfDay = nextHour,
                        mapState = nextMap,
                        npcs = updatedNpcs,
                        vehicles = nextVehicles,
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
                    "স্বয়ংক্রিয় গ্রাম উন্নয়ন চালু: নাগরিকেরা নিজেই ঘর বানাবে ও বংশবিস্তার করবে!"
                } else {
                    "স্বয়ংক্রিয় গ্রাম উন্নয়ন সাময়িকভাবে বন্ধ করা হয়েছে।"
                }
            )
        }
    }

    fun expandMap() {
        val state = _uiState.value
        val res = MapEditorEngine.expandMap(state.mapState, state.portfolio.cash)
        applyMapEditResult(res)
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
            val nextZoom = (s.camera.zoom * multiplier).coerceIn(0.65f, 2.6f)
            s.copy(camera = s.camera.copy(zoom = nextZoom))
        }
    }

    fun panCamera(worldDx: Float, worldDy: Float) {
        _uiState.update { s ->
            val nx = (s.camera.targetX + worldDx).coerceIn(1.0f, s.mapState.cols - 1.0f)
            val ny = (s.camera.targetY + worldDy).coerceIn(1.0f, s.mapState.rows - 1.0f)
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
                StructureType.YASIN_CATTLE_SHED -> s.copy(level = farmLevel)
                StructureType.DAIRY_BOOTH -> s.copy(level = portfolio.getBusiness(BusinessType.DAIRY_SHOP).level)
                StructureType.AGRO_GODOWN -> s.copy(level = portfolio.getBusiness(BusinessType.AGRO_TRADING).level)
                StructureType.TEA_STALL -> s.copy(level = portfolio.getBusiness(BusinessType.TEA_STALL).level)
                else -> s
            }
        }
        return mapState.copy(structures = updated)
    }

    private fun persistCurrentState() {
        val s = _uiState.value
        viewModelScope.launch {
            repository.saveSnapshot(
                GameSnapshot(
                    portfolio = s.portfolio,
                    mapState = s.mapState,
                    yasinX = s.yasinX,
                    yasinY = s.yasinY
                )
            )
        }
    }

    fun onWorldTapped(worldX: Float, worldY: Float) {
        val state = _uiState.value
        val gridX = worldX.toInt().coerceIn(0, state.mapState.cols - 1)
        val gridY = worldY.toInt().coerceIn(0, state.mapState.rows - 1)

        if (state.isEditMode) {
            handleMapEditTap(gridX, gridY)
            return
        }

        val tappedNpc = state.npcs.minByOrNull { hypot(it.x - worldX, it.y - worldY) }
        if (tappedNpc != null && hypot(tappedNpc.x - worldX, tappedNpc.y - worldY) < 0.88f) {
            openNpcChat(tappedNpc)
            return
        }

        val tappedStructure = state.mapState.structureAt(gridX, gridY)
        if (tappedStructure != null && (
                tappedStructure.type == StructureType.YASIN_CATTLE_SHED ||
                    tappedStructure.type == StructureType.HAAT_STALL ||
                    tappedStructure.type == StructureType.DAIRY_BOOTH ||
                    tappedStructure.type == StructureType.AGRO_GODOWN ||
                    tappedStructure.type == StructureType.TEA_STALL
                )
        ) {
            _uiState.update {
                it.copy(
                    yasinTargetX = (gridX + 0.5f).coerceIn(0.4f, state.mapState.cols - 0.4f),
                    yasinTargetY = (gridY + 1.0f).coerceIn(0.4f, state.mapState.rows - 0.4f),
                    showBusinessSheet = true
                )
            }
            return
        }

        if (state.mapState.isWalkable(gridX, gridY)) {
            _uiState.update {
                it.copy(
                    yasinTargetX = worldX.coerceIn(0.4f, state.mapState.cols - 0.4f),
                    yasinTargetY = worldY.coerceIn(0.4f, state.mapState.rows - 0.4f)
                )
            }
        } else {
            showBanner("পানিতে নামা যাবে না! (ম্যাপ এডিট থেকে মাটি/রাস্তা তৈরি করতে পারেন)")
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
                    s.copy(
                        mapState = syncStructureLevels(result.mapState, nextPortfolio),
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
                selectedNpc = null,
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
        val result = BusinessEngine.advanceDay(_uiState.value.portfolio)
        applyBusinessResult(result)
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

    fun openNpcChat(npc: NpcCharacter) {
        val greeting = dialogueProvider.initialGreeting(npc, _uiState.value.portfolio)
        _uiState.update {
            it.copy(
                selectedNpc = npc,
                npcChatMessages = listOf(
                    NpcChatMessage(isPlayer = false, senderBn = npc.nameBn, textBn = greeting)
                )
            )
        }
    }

    fun closeNpcChat() {
        _uiState.update { it.copy(selectedNpc = null, npcChatMessages = emptyList()) }
    }

    fun sendNpcMessage(text: String) {
        val trimmed = text.trim()
        val npc = _uiState.value.selectedNpc ?: return
        if (trimmed.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                npcChatMessages = state.npcChatMessages + NpcChatMessage(
                    isPlayer = true,
                    senderBn = BanglaStrings.YASIN_NAME,
                    textBn = trimmed
                ),
                isAiReplying = true
            )
        }

        viewModelScope.launch {
            val state = _uiState.value
            val reply = dialogueProvider.generateReply(npc, trimmed, state.portfolio, state.mapState)
            _uiState.update { s ->
                val updatedNpcs = s.npcs.map {
                    if (it.id == npc.id) it.copy(speechBubbleBn = reply.take(44), bubbleTimerSec = 4.5f) else it
                }
                s.copy(
                    npcs = updatedNpcs,
                    npcChatMessages = s.npcChatMessages + NpcChatMessage(
                        isPlayer = false,
                        senderBn = npc.nameBn,
                        textBn = reply
                    ),
                    isAiReplying = false
                )
            }
        }
    }

    fun resetWorld() {
        viewModelScope.launch {
            val fresh = repository.resetGame()
            _uiState.update {
                GameUiState(
                    isLoaded = true,
                    portfolio = fresh.portfolio,
                    mapState = fresh.mapState,
                    yasinX = fresh.yasinX,
                    yasinY = fresh.yasinY,
                    yasinTargetX = fresh.yasinX,
                    yasinTargetY = fresh.yasinY,
                    camera = World3DCamera(
                        targetX = fresh.mapState.cols * 0.5f,
                        targetY = fresh.mapState.rows * 0.5f,
                        zoom = 1.05f
                    ),
                    statusBannerBn = "নতুন করে ইয়াসিনের ৩ডি গ্রাম-হাট শুরু হয়েছে!"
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
