package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.GameUiState
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import com.example.npcAI.NpcActivityState
import com.example.npcAI.NpcAiEngine
import com.example.render3d.World3DCamera
import com.example.render3d.darken
import com.example.render3d.drawBox3D
import com.example.render3d.drawLifelikeHuman3D
import com.example.render3d.drawQuad3D
import com.example.render3d.drawRadiusRing3D
import com.example.render3d.drawShadowEllipse3D
import com.example.render3d.drawStructure3D
import com.example.render3d.drawVehicle3D
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderItem3D(
    val depth: Float,
    val draw: DrawScope.() -> Unit
)

@Composable
fun TownMapCanvas(
    uiState: GameUiState,
    onWorldTap: (worldX: Float, worldY: Float) -> Unit,
    onOrbitCamera: (deltaYawDeg: Float, deltaPitchDeg: Float) -> Unit,
    onZoomCamera: (multiplier: Float) -> Unit,
    onPanCamera: (dxWorld: Float, dyWorld: Float) -> Unit,
    onResetCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val isNight = NpcAiEngine.isNightHour(uiState.hourOfDay)
    val isSunset = uiState.hourOfDay in 17.5f..20.5f || uiState.hourOfDay in 5.0f..6.5f
    val selectedStructure = uiState.selectedStructure()

    // Keep live state references inside pointerInput(Unit) so active drag/pinch gestures NEVER restart mid-touch!
    val currentCamera by rememberUpdatedState(uiState.camera)
    val currentOnWorldTap by rememberUpdatedState(onWorldTap)
    val currentOnOrbit by rememberUpdatedState(onOrbitCamera)
    val currentOnZoom by rememberUpdatedState(onZoomCamera)
    val currentOnPan by rememberUpdatedState(onPanCamera)

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val worldPos = currentCamera.screenToWorldGround(
                            sx = tapOffset.x,
                            sy = tapOffset.y,
                            viewportW = size.width.toFloat(),
                            viewportH = size.height.toFloat()
                        )
                        if (worldPos != null) {
                            currentOnWorldTap(worldPos.first, worldPos.second)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures(panZoomLock = false) { centroid, pan, zoom, rotation ->
                        val cam = currentCamera
                        if (zoom != 1f) {
                            currentOnZoom(zoom)
                        }
                        if (abs(rotation) > 0.45f) {
                            currentOnOrbit(rotation, 0f)
                        }
                        if (pan != Offset.Zero) {
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val startWorld = cam.screenToWorldGround(centroid.x - pan.x, centroid.y - pan.y, w, h)
                            val endWorld = cam.screenToWorldGround(centroid.x, centroid.y, w, h)
                            if (startWorld != null && endWorld != null) {
                                val rawDx = startWorld.first - endWorld.first
                                val rawDy = startWorld.second - endWorld.second
                                currentOnPan(rawDx.coerceIn(-1.6f, 1.6f), rawDy.coerceIn(-1.6f, 1.6f))
                            } else {
                                val yawRad = (cam.yawDeg * PI / 180.0).toFloat()
                                val pitchSin = sin((cam.pitchDeg * PI / 180.0).toFloat()).coerceAtLeast(0.35f)
                                val scale = 1f / (minOf(w, h) * 0.088f * cam.zoom).coerceAtLeast(1f)
                                val rx = -pan.x * scale
                                val ry = (-pan.y / pitchSin) * scale
                                val cy = cos(yawRad)
                                val sy = sin(yawRad)
                                val dx = rx * cy + ry * sy
                                val dy = -rx * sy + ry * cy
                                currentOnPan(dx.coerceIn(-1.6f, 1.6f), dy.coerceIn(-1.6f, 1.6f))
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val camera = uiState.camera
            val cols = uiState.mapState.cols
            val rows = uiState.mapState.rows

            // 1. Dynamic HD Day / Golden Sunset / Starlit Night Sky & Horizon Sea Tint
            val skyColors = when {
                isNight -> listOf(Color(0xFF070F22), Color(0xFF10203A), Color(0xFF12324F), Color(0xFF0B273F))
                isSunset -> listOf(Color(0xFF3F5E96), Color(0xFFE67E51), Color(0xFFF6C270), Color(0xFF1C6B8C))
                else -> listOf(Color(0xFF4AA4E8), Color(0xFF9CD9F7), Color(0xFF66BFE0), Color(0xFF197FB5))
            }
            drawRect(brush = Brush.verticalGradient(colors = skyColors))

            // 1b. Expansive 3D Animated Surrounding River / Sea Water World around the Island
            drawSurroundingWaterWorld3D(
                camera = camera,
                cols = cols,
                rows = rows,
                isNight = isNight,
                isSunset = isSunset,
                simTime = uiState.simTimeSec
            )

            // 2. Layered 3D Earth Island Embankment & Shoreline Rim sitting in the surrounding water
            drawBox3D(
                camera = camera,
                cx = cols * 0.5f,
                cy = rows * 0.5f,
                baseZ = -0.34f,
                width = cols + 0.36f,
                depth = rows + 0.36f,
                height = 0.24f,
                topColor = Color(0xFFD7BC8E), // Sandy riverbank berm
                frontColor = Color(0xFF7D6B5D),
                sideColor = Color(0xFF645448),
                outlineColor = Color(0x443E2723)
            )
            drawBox3D(
                camera = camera,
                cx = cols * 0.5f,
                cy = rows * 0.5f,
                baseZ = -0.10f,
                width = cols.toFloat(),
                depth = rows.toFloat(),
                height = 0.10f,
                topColor = Color(0xFF5D4037),
                frontColor = Color(0xFF4A312A),
                sideColor = Color(0xFF3A241E),
                outlineColor = null
            )

            // 3. HD 3D Ground Tiles sorted back-to-front
            val groundTiles = ArrayList<RenderItem3D>(cols * rows)
            for (gy in 0 until rows) {
                for (gx in 0 until cols) {
                    val tile = uiState.mapState.tileAt(gx, gy) ?: TileType.GRASS
                    val depth = camera.project(gx + 0.5f, gy + 0.5f, 0f, w, h).depth
                    groundTiles.add(
                        RenderItem3D(depth) {
                            drawTile3D(
                                camera = camera,
                                tile = tile,
                                gx = gx,
                                gy = gy,
                                isNight = isNight,
                                simTime = uiState.simTimeSec,
                                isEditMode = uiState.isEditMode
                            )
                        }
                    )
                }
            }
            groundTiles.sortByDescending { it.depth }
            groundTiles.forEach { it.draw(this) }

            // 4. HD Road Curbs, Crosswalks, Center Lane Lines & Night Reflectors
            drawHdRoadMarkings3D(camera, uiState.mapState, isNight)

            // 4b. Selected Building Influence Radius Ring
            if (selectedStructure != null) {
                drawRadiusRing3D(
                    camera = camera,
                    cx = selectedStructure.gridX + 0.5f,
                    cy = selectedStructure.gridY + 0.5f,
                    radiusTiles = selectedStructure.radiusTiles(),
                    simTime = uiState.simTimeSec
                )
            }

            // 5. Collect ALL 3D Entities & Depth-Sort
            val entities = ArrayList<RenderItem3D>()

            for (structure in uiState.mapState.structures) {
                val depth = camera.project(structure.gridX + 0.5f, structure.gridY + 0.5f, 0f, w, h).depth
                val isHighlighted = uiState.movingStructureId == structure.id || uiState.selectedStructureId == structure.id
                entities.add(
                    RenderItem3D(depth) {
                        drawStructure3D(
                            camera = camera,
                            structure = structure,
                            cattleCount = uiState.portfolio.livestock.size,
                            isHighlighted = isHighlighted,
                            isNight = isNight,
                            simTime = uiState.simTimeSec,
                            textMeasurer = textMeasurer
                        )
                    }
                )
            }

            for (vehicle in uiState.vehicles) {
                val depth = camera.project(vehicle.x, vehicle.y, 0f, w, h).depth
                entities.add(
                    RenderItem3D(depth) {
                        drawVehicle3D(camera, vehicle, isNight)
                    }
                )
            }

            // Yasin (Clean 3D Human without floating name/bubbles)
            val yasinDepth = camera.project(uiState.yasinX, uiState.yasinY, 0f, w, h).depth
            entities.add(
                RenderItem3D(yasinDepth) {
                    drawLifelikeHuman3D(
                        camera = camera,
                        x = uiState.yasinX,
                        y = uiState.yasinY,
                        facingRad = uiState.yasinFacingRad,
                        isWalking = uiState.isYasinWalking,
                        isSleeping = false,
                        isYouth = false,
                        shirtColor = Color(0xFF0E6B47),
                        lowerColor = Color(0xFF1F3A5F),
                        accentColor = Color(0xFFFFCA28),
                        isFemale = false,
                        hasBeard = false,
                        isPlayer = true,
                        role = null,
                        simTime = uiState.simTimeSec
                    )
                }
            )

            // City Workers, Teachers, Students, Officers & Residents (Clean 3D Humans!)
            for (npc in uiState.npcs) {
                val npcDepth = camera.project(npc.x, npc.y, 0f, w, h).depth
                entities.add(
                    RenderItem3D(npcDepth) {
                        drawLifelikeHuman3D(
                            camera = camera,
                            x = npc.x,
                            y = npc.y,
                            facingRad = npc.facingRad,
                            isWalking = npc.isWalking,
                            isSleeping = npc.activity == NpcActivityState.SLEEPING_AT_HOME,
                            isYouth = npc.isYouth,
                            shirtColor = Color(npc.shirtColorHex),
                            lowerColor = if (npc.isFemale) Color(npc.shirtColorHex).darken(0.85f) else Color(0xFF2B2420),
                            accentColor = Color(npc.accentColorHex),
                            isFemale = npc.isFemale,
                            hasBeard = npc.hasBeard,
                            isPlayer = false,
                            role = npc.role,
                            simTime = uiState.simTimeSec
                        )
                    }
                )
            }

            entities.sortByDescending { it.depth }
            entities.forEach { it.draw(this) }

            if (isNight) {
                drawRect(color = Color(0x26081028))
            }
        }

        // Premium Glassmorphic 3D Camera Control Pod
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 10.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(18.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { onOrbitCamera(-22f, 0f) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("camera_orbit_left")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "বামে ঘোরান", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { onOrbitCamera(22f, 0f) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("camera_orbit_right")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "ডানে ঘোরান", modifier = Modifier.size(20.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { onZoomCamera(1.18f) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("camera_zoom_in")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "জুম ইন", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { onZoomCamera(0.85f) },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("camera_zoom_out")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "জুম আউট", modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(
                    onClick = onResetCamera,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("camera_reset")
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "ক্যামেরা রিসেট", modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

private fun DrawScope.drawTile3D(
    camera: World3DCamera,
    tile: TileType,
    gx: Int,
    gy: Int,
    isNight: Boolean,
    simTime: Float,
    isEditMode: Boolean
) {
    val w = size.width
    val h = size.height
    val checker = (gx + gy) % 2 == 0

    val zElev = when (tile) {
        TileType.POND_WATER -> -0.07f
        TileType.PAVED_ROAD -> 0.03f
        TileType.MARKET_PLAZA -> 0.028f
        TileType.PARK_LAWN -> 0.018f
        else -> 0f
    }

    val color = when (tile) {
        TileType.GRASS -> if (checker) Color(0xFF6EC05E) else Color(0xFF61B252)
        TileType.POND_WATER -> if (isNight) Color(0xFF144B73) else Color(0xFF1D8EC2)
        TileType.PAVED_ROAD -> if (checker) Color(0xFF383F46) else Color(0xFF333A40)
        TileType.DIRT_PATH -> if (checker) Color(0xFFC9935B) else Color(0xFFBE8850)
        TileType.PARK_LAWN -> if (checker) Color(0xFF4BB550) else Color(0xFF42A447)
        TileType.MARKET_PLAZA -> if (checker) Color(0xFFEDE0D4) else Color(0xFFE3D3C3)
        TileType.PLOT_AVAILABLE -> if (checker) Color(0xFF9CCB6B) else Color(0xFF90BF60)
    }

    val p0 = camera.projectOffset(gx.toFloat(), gy.toFloat(), zElev, w, h)
    val p1 = camera.projectOffset(gx + 1f, gy.toFloat(), zElev, w, h)
    val p2 = camera.projectOffset(gx + 1f, gy + 1f, zElev, w, h)
    val p3 = camera.projectOffset(gx.toFloat(), gy + 1f, zElev, w, h)

    val stroke = if (isEditMode) {
        if (tile.buildable) Color(0x88FFFFFF) else Color(0x66E53935)
    } else {
        Color(0x16000000)
    }
    drawQuad3D(p0, p1, p2, p3, color, stroke, if (isEditMode) 1.5f else 0.7f)

    when (tile) {
        TileType.GRASS -> {
            if ((gx * 7 + gy * 13) % 4 == 0) {
                val center = camera.project(gx + 0.35f, gy + 0.68f, 0.04f, w, h)
                drawCircle(
                    color = Color(0xFFFBC02D),
                    radius = (center.scale * 0.055f).coerceAtLeast(2f),
                    center = Offset(center.sx, center.sy)
                )
            }
        }
        TileType.PARK_LAWN -> {
            if ((gx + gy) % 2 == 0) {
                val f1 = camera.project(gx + 0.25f, gy + 0.25f, 0.04f, w, h)
                val f2 = camera.project(gx + 0.75f, gy + 0.75f, 0.04f, w, h)
                drawCircle(Color(0xFFFF5252), radius = (f1.scale * 0.05f).coerceAtLeast(2f), center = Offset(f1.sx, f1.sy))
                drawCircle(Color(0xFFFFD740), radius = (f2.scale * 0.05f).coerceAtLeast(2f), center = Offset(f2.sx, f2.sy))
            }
        }
        TileType.MARKET_PLAZA -> {
            val inner0 = camera.projectOffset(gx + 0.08f, gy + 0.08f, zElev + 0.005f, w, h)
            val inner1 = camera.projectOffset(gx + 0.92f, gy + 0.08f, zElev + 0.005f, w, h)
            val inner2 = camera.projectOffset(gx + 0.92f, gy + 0.92f, zElev + 0.005f, w, h)
            val inner3 = camera.projectOffset(gx + 0.08f, gy + 0.92f, zElev + 0.005f, w, h)
            drawQuad3D(inner0, inner1, inner2, inner3, Color.Transparent, Color(0x288D6E63), 0.9f)
        }
        TileType.POND_WATER -> {
            val waveShift = sin(simTime * 2.4f + gx + gy) * 0.05f
            val a = camera.projectOffset(gx + 0.18f, gy + 0.40f + waveShift, zElev + 0.01f, w, h)
            val b = camera.projectOffset(gx + 0.78f, gy + 0.40f + waveShift, zElev + 0.01f, w, h)
            drawLine(Color(0xAAE1F5FE), a, b, strokeWidth = 2.4f, cap = StrokeCap.Round)
            val c = camera.projectOffset(gx + 0.28f, gy + 0.70f - waveShift, zElev + 0.01f, w, h)
            val d = camera.projectOffset(gx + 0.68f, gy + 0.70f - waveShift, zElev + 0.01f, w, h)
            drawLine(Color(0x66B3E5FC), c, d, strokeWidth = 1.8f, cap = StrokeCap.Round)
            if ((gx + gy) % 2 == 0) {
                val lily = camera.project(gx + 0.30f, gy + 0.30f, zElev + 0.02f, w, h)
                drawCircle(Color(0xFF43A047), radius = (lily.scale * 0.07f).coerceAtLeast(3f), center = Offset(lily.sx, lily.sy))
            }
        }
        TileType.DIRT_PATH -> {
            val pA = camera.project(gx + 0.15f, gy + 0.20f, 0.01f, w, h)
            val pB = camera.project(gx + 0.80f, gy + 0.78f, 0.01f, w, h)
            drawCircle(Color(0xFF8D6E63), radius = (pA.scale * 0.03f).coerceAtLeast(1.4f), center = Offset(pA.sx, pA.sy))
            drawCircle(Color(0xFF8D6E63), radius = (pB.scale * 0.03f).coerceAtLeast(1.4f), center = Offset(pB.sx, pB.sy))
        }
        TileType.PLOT_AVAILABLE -> {
            val inner0 = camera.projectOffset(gx + 0.1f, gy + 0.1f, 0.01f, w, h)
            val inner1 = camera.projectOffset(gx + 0.9f, gy + 0.1f, 0.01f, w, h)
            val inner2 = camera.projectOffset(gx + 0.9f, gy + 0.9f, 0.01f, w, h)
            val inner3 = camera.projectOffset(gx + 0.1f, gy + 0.9f, 0.01f, w, h)
            drawQuad3D(inner0, inner1, inner2, inner3, Color.Transparent, Color(0x5533691E), 1.3f)
        }
        else -> Unit
    }
}

private fun DrawScope.drawHdRoadMarkings3D(
    camera: World3DCamera,
    mapState: WorldMapState,
    isNight: Boolean
) {
    val w = size.width
    val h = size.height
    val curbColor = Color(0xFFB0BEC5)
    val dashColor = Color(0xEEFFF59D)
    val zebraColor = Color(0xDDECEFF1)

    for (y in 0 until mapState.rows) {
        for (x in 0 until mapState.cols) {
            if (mapState.tileAt(x, y) == TileType.PAVED_ROAD) {
                val hasEast = mapState.tileAt(x + 1, y) == TileType.PAVED_ROAD
                val hasWest = mapState.tileAt(x - 1, y) == TileType.PAVED_ROAD
                val hasNorth = mapState.tileAt(x, y - 1) == TileType.PAVED_ROAD
                val hasSouth = mapState.tileAt(x, y + 1) == TileType.PAVED_ROAD

                // Sidewalk concrete curbs on edges bordering non-paved tiles
                if (!hasNorth) {
                    val a = camera.projectOffset(x.toFloat(), y + 0.05f, 0.042f, w, h)
                    val b = camera.projectOffset(x + 1f, y + 0.05f, 0.042f, w, h)
                    drawLine(curbColor, a, b, strokeWidth = 3.2f, cap = StrokeCap.Round)
                }
                if (!hasSouth) {
                    val a = camera.projectOffset(x.toFloat(), y + 0.95f, 0.042f, w, h)
                    val b = camera.projectOffset(x + 1f, y + 0.95f, 0.042f, w, h)
                    drawLine(curbColor, a, b, strokeWidth = 3.2f, cap = StrokeCap.Round)
                }
                if (!hasWest) {
                    val a = camera.projectOffset(x + 0.05f, y.toFloat(), 0.042f, w, h)
                    val b = camera.projectOffset(x + 0.05f, y + 1f, 0.042f, w, h)
                    drawLine(curbColor, a, b, strokeWidth = 3.2f, cap = StrokeCap.Round)
                }
                if (!hasEast) {
                    val a = camera.projectOffset(x + 0.95f, y.toFloat(), 0.042f, w, h)
                    val b = camera.projectOffset(x + 0.95f, y + 1f, 0.042f, w, h)
                    drawLine(curbColor, a, b, strokeWidth = 3.2f, cap = StrokeCap.Round)
                }

                val isIntersection = (hasEast || hasWest) && (hasNorth || hasSouth)
                if (isIntersection) {
                    // Zebra Crosswalk stripes at intersection
                    for (stripe in listOf(0.24f, 0.42f, 0.58f, 0.76f)) {
                        val a = camera.projectOffset(x + stripe, y + 0.16f, 0.044f, w, h)
                        val b = camera.projectOffset(x + stripe, y + 0.34f, 0.044f, w, h)
                        drawLine(zebraColor, a, b, strokeWidth = 2.4f, cap = StrokeCap.Round)
                    }
                } else {
                    if (hasEast || hasWest) {
                        val a = camera.projectOffset(x + 0.22f, y + 0.5f, 0.044f, w, h)
                        val b = camera.projectOffset(x + 0.78f, y + 0.5f, 0.044f, w, h)
                        drawLine(dashColor, a, b, strokeWidth = 2.6f, cap = StrokeCap.Round)
                    }
                    if (hasNorth || hasSouth) {
                        val a = camera.projectOffset(x + 0.5f, y + 0.22f, 0.044f, w, h)
                        val b = camera.projectOffset(x + 0.5f, y + 0.78f, 0.044f, w, h)
                        drawLine(dashColor, a, b, strokeWidth = 2.6f, cap = StrokeCap.Round)
                    }
                }

                // Glowing road cat-eye studs at night
                if (isNight && (x + y) % 2 == 0) {
                    val stud = camera.projectOffset(x + 0.5f, y + 0.5f, 0.048f, w, h)
                    drawCircle(Color(0xAAFFD54F), radius = 2.4f, center = stud)
                }
            }
        }
    }
}

/**
 * Renders an expansive animated 3D river/sea surrounding the town island so map borders blend
 * seamlessly into shimmering water with shoreline foam and sailing Bangladeshi river boats.
 */
private fun DrawScope.drawSurroundingWaterWorld3D(
    camera: World3DCamera,
    cols: Int,
    rows: Int,
    isNight: Boolean,
    isSunset: Boolean,
    simTime: Float
) {
    val w = size.width
    val h = size.height
    val waterZ = -0.22f
    val pad = 12f
    val step = 3.0f

    val nearColor = when {
        isNight -> Color(0xFF0E3D60)
        isSunset -> Color(0xFF217CA3)
        else -> Color(0xFF239CD1)
    }
    val farColor = when {
        isNight -> Color(0xFF071E36)
        isSunset -> Color(0xFF154E70)
        else -> Color(0xFF126E9E)
    }
    val rippleColor = when {
        isNight -> Color(0x4481D4FA)
        isSunset -> Color(0x77FFE082)
        else -> Color(0x66E1F5FE)
    }

    val waterSectors = ArrayList<RenderItem3D>()
    val minX = -pad
    val maxX = cols + pad
    val minY = -pad
    val maxY = rows + pad

    var wx = minX
    while (wx < maxX - 0.01f) {
        val nx = (wx + step).coerceAtMost(maxX)
        var wy = minY
        while (wy < maxY - 0.01f) {
            val ny = (wy + step).coerceAtMost(maxY)
            val cx = (wx + nx) * 0.5f
            val cy = (wy + ny) * 0.5f

            // Skip sectors completely hidden under the earth island interior
            val insideInterior = wx >= 0.4f && nx <= cols - 0.4f && wy >= 0.4f && ny <= rows - 0.4f
            if (!insideInterior) {
                val distFromShore = maxOf(
                    0f,
                    maxOf(-cx, cx - cols),
                    maxOf(-cy, cy - rows)
                )
                val t = (distFromShore / 11f).coerceIn(0f, 1f)
                val shimmer = sin(simTime * 1.6f + cx * 0.6f + cy * 0.5f) * 0.03f
                val sectorColor = Color(
                    red = (nearColor.red + (farColor.red - nearColor.red) * t + shimmer).coerceIn(0f, 1f),
                    green = (nearColor.green + (farColor.green - nearColor.green) * t + shimmer).coerceIn(0f, 1f),
                    blue = (nearColor.blue + (farColor.blue - nearColor.blue) * t + shimmer).coerceIn(0f, 1f),
                    alpha = 1f
                )
                val depth = camera.project(cx, cy, waterZ, w, h).depth
                val sx0 = wx
                val sy0 = wy
                val sx1 = nx
                val sy1 = ny
                waterSectors.add(
                    RenderItem3D(depth) {
                        val p0 = camera.projectOffset(sx0, sy0, waterZ, w, h)
                        val p1 = camera.projectOffset(sx1, sy0, waterZ, w, h)
                        val p2 = camera.projectOffset(sx1, sy1, waterZ, w, h)
                        val p3 = camera.projectOffset(sx0, sy1, waterZ, w, h)
                        drawQuad3D(p0, p1, p2, p3, sectorColor, null, 0f)

                        // Animated wave crests
                        val waveDrift = sin(simTime * 1.9f + sx0 * 0.7f + sy0 * 0.9f) * 0.22f
                        val wA = camera.projectOffset(sx0 + 0.5f + waveDrift, cy, waterZ + 0.015f, w, h)
                        val wB = camera.projectOffset(sx1 - 0.5f + waveDrift, cy, waterZ + 0.015f, w, h)
                        drawLine(rippleColor, wA, wB, strokeWidth = 2.0f, cap = StrokeCap.Round)
                    }
                )
            }
            wy = ny
        }
        wx = nx
    }

    waterSectors.sortByDescending { it.depth }
    waterSectors.forEach { it.draw(this) }

    // Shoreline sea-foam collar lapping around all 4 coasts of the island
    val foamPulse = 0.08f * sin(simTime * 2.5f)
    val foamColor = if (isNight) Color(0x44B3E5FC) else Color(0x99E1F5FE)
    val margin = 0.42f + foamPulse
    val f0 = camera.projectOffset(-margin, -margin, waterZ + 0.02f, w, h)
    val f1 = camera.projectOffset(cols + margin, -margin, waterZ + 0.02f, w, h)
    val f2 = camera.projectOffset(cols + margin, rows + margin, waterZ + 0.02f, w, h)
    val f3 = camera.projectOffset(-margin, rows + margin, waterZ + 0.02f, w, h)
    drawLine(foamColor, f0, f1, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(foamColor, f1, f2, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(foamColor, f2, f3, strokeWidth = 4.2f, cap = StrokeCap.Round)
    drawLine(foamColor, f3, f0, strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Gently sailing traditional Bangladeshi wooden river boats (নৌকা) outside the town island
    val boat1X = ((simTime * 0.55f) % (cols + 6f)) - 3f
    val boat1Y = rows + 2.1f + sin(simTime * 1.4f) * 0.14f
    drawRiverBoat3D(camera, boat1X, boat1Y, waterZ + 0.03f, facingEast = true, isNight = isNight, simTime = simTime)

    val boat2X = cols + 2.4f + sin(simTime * 1.2f) * 0.14f
    val boat2Y = rows - (((simTime * 0.42f) % (rows + 5f)) - 2.5f)
    drawRiverBoat3D(camera, boat2X, boat2Y, waterZ + 0.03f, facingEast = false, isNight = isNight, simTime = simTime)
}

private fun DrawScope.drawRiverBoat3D(
    camera: World3DCamera,
    bx: Float,
    by: Float,
    waterZ: Float,
    facingEast: Boolean,
    isNight: Boolean,
    simTime: Float
) {
    val w = size.width
    val h = size.height
    val hullW = if (facingEast) 1.05f else 0.44f
    val hullD = if (facingEast) 0.44f else 1.05f
    drawShadowEllipse3D(camera, bx, by, 0.48f, 0.18f)
    drawBox3D(
        camera = camera,
        cx = bx,
        cy = by,
        baseZ = waterZ,
        width = hullW,
        depth = hullD,
        height = 0.16f,
        topColor = Color(0xFF8D6E63),
        frontColor = Color(0xFF5D4037),
        sideColor = Color(0xFF3E2723)
    )
    // Bamboo canopy (ছই) on the boat
    drawBox3D(
        camera = camera,
        cx = bx,
        cy = by,
        baseZ = waterZ + 0.16f,
        width = hullW * 0.46f,
        depth = hullD * 0.72f,
        height = 0.16f,
        topColor = Color(0xFFD7A86E),
        frontColor = Color(0xFFB5835A),
        sideColor = Color(0xFF8D6E63)
    )
    if (isNight) {
        val lantern = camera.projectOffset(bx, by, waterZ + 0.36f, w, h)
        drawCircle(Color(0x66FFE082), radius = 10f, center = lantern)
        drawCircle(Color(0xFFFFEE58), radius = 3.2f, center = lantern)
    }
    // Gentle water wake behind the boat
    val wakeShift = if (facingEast) -0.75f else 0f
    val wakeShiftY = if (facingEast) 0f else 0.75f
    val w1 = camera.projectOffset(bx + wakeShift, by + wakeShiftY, waterZ + 0.01f, w, h)
    val w2 = camera.projectOffset(bx + wakeShift * 1.5f + sin(simTime * 3f) * 0.1f, by + wakeShiftY * 1.5f, waterZ + 0.01f, w, h)
    drawLine(Color(0x88E1F5FE), w1, w2, strokeWidth = 2.6f, cap = StrokeCap.Round)
}
