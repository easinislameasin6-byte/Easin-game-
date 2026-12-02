package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.GameUiState
import com.example.R
import com.example.banglaLocalization.BanglaStrings
import com.example.mapEditor.TileType
import com.example.mapEditor.WorldMapState
import com.example.npcAI.NpcActivityState
import com.example.npcAI.NpcAiEngine
import com.example.render3d.World3DCamera
import com.example.render3d.darken
import com.example.render3d.drawBox3D
import com.example.render3d.drawLifelikeHuman3D
import com.example.render3d.drawQuad3D
import com.example.render3d.drawStructure3D
import com.example.render3d.drawVehicle3D
import kotlin.math.PI
import kotlin.math.cos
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

    val yasinPortrait = ImageBitmap.imageResource(R.drawable.img_yasin_human_1796248316770)
    val rahimPortrait = ImageBitmap.imageResource(R.drawable.img_rahim_human_1796248317599)
    val fatemaPortrait = ImageBitmap.imageResource(R.drawable.img_fatema_human_1796248317322)
    val karimPortrait = ImageBitmap.imageResource(R.drawable.img_karim_human_1796248317048)

    val npcPortraits = mapOf(
        R.drawable.img_yasin_human_1796248316770 to yasinPortrait,
        R.drawable.img_rahim_human_1796248317599 to rahimPortrait,
        R.drawable.img_fatema_human_1796248317322 to fatemaPortrait,
        R.drawable.img_karim_human_1796248317048 to karimPortrait
    )

    val isNight = NpcAiEngine.isNightHour(uiState.hourOfDay)
    val isSunset = uiState.hourOfDay in 17.5f..20.5f || uiState.hourOfDay in 5.0f..6.5f

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(uiState.camera, uiState.mapState.cols, uiState.mapState.rows) {
                    detectTapGestures { tapOffset ->
                        val worldPos = uiState.camera.screenToWorldGround(
                            sx = tapOffset.x,
                            sy = tapOffset.y,
                            viewportW = size.width.toFloat(),
                            viewportH = size.height.toFloat()
                        )
                        if (worldPos != null) {
                            val (wx, wy) = worldPos
                            if (wx in 0f..uiState.mapState.cols.toFloat() &&
                                wy in 0f..uiState.mapState.rows.toFloat()
                            ) {
                                onWorldTap(wx, wy)
                            }
                        }
                    }
                }
                .pointerInput(uiState.camera) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        if (zoom != 1f) onZoomCamera(zoom)
                        if (rotation != 0f) onOrbitCamera(rotation, 0f)
                        if (pan != Offset.Zero) {
                            val yawRad = (uiState.camera.yawDeg * PI / 180.0).toFloat()
                            val scale = 0.012f / uiState.camera.zoom
                            val dx = (-pan.x * cos(yawRad) - pan.y * sin(yawRad)) * scale
                            val dy = (pan.x * sin(yawRad) - pan.y * cos(yawRad)) * scale
                            onPanCamera(dx, dy)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val camera = uiState.camera
            val cols = uiState.mapState.cols
            val rows = uiState.mapState.rows

            // 1. Dynamic Day / Sunset / Night Sky Gradient
            val skyColors = when {
                isNight -> listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF283845), Color(0xFF1B3A2B))
                isSunset -> listOf(Color(0xFF4A6FA5), Color(0xFFF08A5D), Color(0xFFF9D56E), Color(0xFF3E6B48))
                else -> listOf(Color(0xFF64B5F6), Color(0xFFB3E5FC), Color(0xFFFFF3E0), Color(0xFF4A7C59))
            }
            drawRect(brush = Brush.verticalGradient(colors = skyColors))

            // 2. 3D Diorama Earth Slab
            drawBox3D(
                camera = camera,
                cx = cols * 0.5f,
                cy = rows * 0.5f,
                baseZ = -0.45f,
                width = cols.toFloat(),
                depth = rows.toFloat(),
                height = 0.45f,
                topColor = Color(0xFF5D4037),
                frontColor = Color(0xFF4E342E),
                sideColor = Color(0xFF3E2723),
                outlineColor = null
            )

            // 3. 3D Ground Tiles sorted back-to-front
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

            // 4. Dynamic Road Lane Markings for all player-painted paved roads!
            drawDynamicRoadMarkings3D(camera, uiState.mapState)

            // 5. Collect ALL 3D Entities & Depth-Sort
            val entities = ArrayList<RenderItem3D>()

            for (structure in uiState.mapState.structures) {
                val depth = camera.project(structure.gridX + 0.5f, structure.gridY + 0.5f, 0f, w, h).depth
                val isMovingSource = uiState.movingStructureId == structure.id
                entities.add(
                    RenderItem3D(depth) {
                        drawStructure3D(
                            camera = camera,
                            structure = structure,
                            cattleCount = uiState.portfolio.livestock.size,
                            isHighlighted = isMovingSource,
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
                        drawVehicle3D(camera, vehicle, textMeasurer)
                    }
                )
            }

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
                        labelBn = BanglaStrings.YASIN_NAME,
                        portraitBitmap = yasinPortrait,
                        speechBubbleBn = null,
                        simTime = uiState.simTimeSec,
                        textMeasurer = textMeasurer
                    )
                }
            )

            for (npc in uiState.npcs) {
                val npcDepth = camera.project(npc.x, npc.y, 0f, w, h).depth
                val portrait = npcPortraits[npc.portraitRes] ?: yasinPortrait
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
                            lowerColor = if (npc.isFemale) Color(npc.shirtColorHex).darken(0.85f) else Color(0xFF3E2723),
                            accentColor = Color(npc.accentColorHex),
                            isFemale = npc.isFemale,
                            hasBeard = npc.hasBeard,
                            isPlayer = false,
                            labelBn = npc.nameBn,
                            portraitBitmap = portrait,
                            speechBubbleBn = npc.speechBubbleBn,
                            simTime = uiState.simTimeSec,
                            textMeasurer = textMeasurer
                        )
                    }
                )
            }

            entities.sortByDescending { it.depth }
            entities.forEach { it.draw(this) }

            // Subtle ambient night tint over world
            if (isNight) {
                drawRect(color = Color(0x28081028))
            }
        }

        // 3D Camera Orbit & Zoom Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { onOrbitCamera(-22f, 0f) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("camera_orbit_left")
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "বামে ঘোরান")
                }
                FilledTonalIconButton(
                    onClick = { onOrbitCamera(22f, 0f) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("camera_orbit_right")
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "ডানে ঘোরান")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { onZoomCamera(1.18f) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("camera_zoom_in")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "জুম ইন")
                }
                FilledTonalIconButton(
                    onClick = { onZoomCamera(0.85f) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("camera_zoom_out")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "জুম আউট")
                }
            }
            FilledTonalIconButton(
                onClick = onResetCamera,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                ),
                modifier = Modifier
                    .align(Alignment.End)
                    .size(40.dp)
                    .testTag("camera_reset")
            ) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = "ক্যামেরা রিসেট")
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
        TileType.MARKET_PLAZA -> 0.025f
        TileType.PARK_LAWN -> 0.015f
        else -> 0f
    }

    val color = when (tile) {
        TileType.GRASS -> if (checker) Color(0xFF72BF62) else Color(0xFF67B457)
        TileType.POND_WATER -> if (isNight) Color(0xFF1A5E8A) else Color(0xFF2896C7)
        TileType.PAVED_ROAD -> Color(0xFF454C52)
        TileType.DIRT_PATH -> if (checker) Color(0xFFD5A66D) else Color(0xFFCB9B61)
        TileType.PARK_LAWN -> if (checker) Color(0xFF4CAF50) else Color(0xFF43A047)
        TileType.MARKET_PLAZA -> if (checker) Color(0xFFE7CFC0) else Color(0xFFDEC1B0)
        TileType.PLOT_AVAILABLE -> if (checker) Color(0xFFA2D273) else Color(0xFF97C868)
    }

    val p0 = camera.projectOffset(gx.toFloat(), gy.toFloat(), zElev, w, h)
    val p1 = camera.projectOffset(gx + 1f, gy.toFloat(), zElev, w, h)
    val p2 = camera.projectOffset(gx + 1f, gy + 1f, zElev, w, h)
    val p3 = camera.projectOffset(gx.toFloat(), gy + 1f, zElev, w, h)

    val stroke = if (isEditMode) {
        if (tile.buildable) Color(0x77FFFFFF) else Color(0x55E53935)
    } else {
        Color(0x14000000)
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
        TileType.POND_WATER -> {
            val waveShift = sin(simTime * 2.5f + gx + gy) * 0.05f
            val a = camera.projectOffset(gx + 0.22f, gy + 0.45f + waveShift, zElev + 0.01f, w, h)
            val b = camera.projectOffset(gx + 0.75f, gy + 0.45f + waveShift, zElev + 0.01f, w, h)
            drawLine(Color(0x99E1F5FE), a, b, strokeWidth = 2.2f, cap = StrokeCap.Round)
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

private fun DrawScope.drawDynamicRoadMarkings3D(
    camera: World3DCamera,
    mapState: WorldMapState
) {
    val w = size.width
    val h = size.height
    for (y in 0 until mapState.rows) {
        for (x in 0 until mapState.cols) {
            if (mapState.tileAt(x, y) == TileType.PAVED_ROAD) {
                val hasEast = mapState.tileAt(x + 1, y) == TileType.PAVED_ROAD
                val hasWest = mapState.tileAt(x - 1, y) == TileType.PAVED_ROAD
                val hasNorth = mapState.tileAt(x, y - 1) == TileType.PAVED_ROAD
                val hasSouth = mapState.tileAt(x, y + 1) == TileType.PAVED_ROAD
                if (hasEast || hasWest) {
                    val a = camera.projectOffset(x + 0.2f, y + 0.5f, 0.04f, w, h)
                    val b = camera.projectOffset(x + 0.8f, y + 0.5f, 0.04f, w, h)
                    drawLine(Color(0xCCFFF9C4), a, b, strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
                if (hasNorth || hasSouth) {
                    val a = camera.projectOffset(x + 0.5f, y + 0.2f, 0.04f, w, h)
                    val b = camera.projectOffset(x + 0.5f, y + 0.8f, 0.04f, w, h)
                    drawLine(Color(0xCCFFF9C4), a, b, strokeWidth = 2.2f, cap = StrokeCap.Round)
                }
            }
        }
    }
}
