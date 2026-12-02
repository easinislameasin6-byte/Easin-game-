package com.example.render3d

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.banglaLocalization.BanglaStrings
import com.example.mapEditor.MapStructure
import com.example.mapEditor.StructureType
import com.example.ui.theme.BanglaDisplayFont
import com.example.vehicles.VehicleDirection
import com.example.vehicles.VehicleEntity
import com.example.vehicles.VehicleType
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawStructure3D(
    camera: World3DCamera,
    structure: MapStructure,
    cattleCount: Int,
    isHighlighted: Boolean,
    isNight: Boolean,
    simTime: Float,
    textMeasurer: TextMeasurer
) {
    val cx = structure.gridX + 0.5f
    val cy = structure.gridY + 0.5f
    val w = size.width
    val h = size.height

    if (isHighlighted) {
        val c0 = camera.projectOffset(cx - 0.48f, cy - 0.48f, 0.03f, w, h)
        val c1 = camera.projectOffset(cx + 0.48f, cy - 0.48f, 0.03f, w, h)
        val c2 = camera.projectOffset(cx + 0.48f, cy + 0.48f, 0.03f, w, h)
        val c3 = camera.projectOffset(cx - 0.48f, cy + 0.48f, 0.03f, w, h)
        drawQuad3D(c0, c1, c2, c3, Color(0x44FFD54F), Color(0xFFFFD54F), 3.5f)
    }

    when (structure.type) {
        StructureType.SMALL_HOUSE -> {
            drawShadowEllipse3D(camera, cx, cy, 0.45f, 0.25f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.74f, depth = 0.68f, height = 0.42f,
                topColor = Color(0xFFFFF3E0),
                frontColor = Color(0xFFEED8B8),
                sideColor = Color(0xFFD7BE9B)
            )
            // Door & glowing night window
            val winColor = if (isNight) Color(0xFFFFEB3B) else Color(0xFF64B5F6)
            val winPos = camera.projectOffset(cx - 0.16f, cy + 0.35f, 0.24f, w, h)
            drawCircle(winColor, radius = 4.5f, center = winPos)
            val doorPos = camera.projectOffset(cx + 0.12f, cy + 0.35f, 0.16f, w, h)
            drawCircle(Color(0xFF5D4037), radius = 5f, center = doorPos)

            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy, eaveZ = 0.42f,
                width = 0.84f, depth = 0.78f, ridgeHeight = 0.26f,
                roofMainColor = Color(0xFFC84B31),
                roofShadeColor = Color(0xFF9C351F),
                gableColor = Color(0xFFFFF3E0)
            )
        }
        StructureType.LARGE_HOUSE -> {
            drawShadowEllipse3D(camera, cx, cy, 0.54f, 0.28f)
            // Ground floor
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.86f, depth = 0.82f, height = 0.46f,
                topColor = Color(0xFFE0F2F1),
                frontColor = Color(0xFFDCE7E5),
                sideColor = Color(0xFFB8C7C4)
            )
            // Upper second floor
            drawBox3D(
                camera = camera, cx = cx, cy = cy - 0.04f, baseZ = 0.46f,
                width = 0.80f, depth = 0.72f, height = 0.42f,
                topColor = Color(0xFFCFD8DC),
                frontColor = Color(0xFFE8EFEF),
                sideColor = Color(0xFFBAC9C8)
            )
            // Rooftop parapet & water tank
            drawBox3D(
                camera = camera, cx = cx - 0.2f, cy = cy - 0.12f, baseZ = 0.88f,
                width = 0.22f, depth = 0.22f, height = 0.18f,
                topColor = Color(0xFF1E88E5),
                frontColor = Color(0xFF1565C0),
                sideColor = Color(0xFF0D47A1)
            )
            // Glowing windows on both floors at night
            val winCol = if (isNight) Color(0xFFFFEE58) else Color(0xFF4FC3F7)
            for (zLvl in listOf(0.26f, 0.68f)) {
                for (xOff in listOf(-0.22f, 0.22f)) {
                    val wp = camera.projectOffset(cx + xOff, cy + 0.41f, zLvl, w, h)
                    drawCircle(winCol, radius = 4.5f, center = wp)
                }
            }
        }
        StructureType.YASIN_CATTLE_SHED -> {
            drawShadowEllipse3D(camera, cx, cy, 0.55f, 0.25f)
            val posts = listOf(
                Pair(cx - 0.42f, cy - 0.42f), Pair(cx + 0.42f, cy - 0.42f),
                Pair(cx - 0.42f, cy + 0.42f), Pair(cx + 0.42f, cy + 0.42f)
            )
            for ((px, py) in posts) {
                val b = camera.projectOffset(px, py, 0f, w, h)
                val t = camera.projectOffset(px, py, 0.28f, w, h)
                drawLine(Color(0xFF8D6E63), b, t, strokeWidth = 3f)
            }
            drawBox3D(
                camera = camera, cx = cx, cy = cy - 0.14f, baseZ = 0f,
                width = 0.84f, depth = 0.50f, height = 0.44f,
                topColor = Color(0xFFD7CCC8),
                frontColor = Color(0xFFBCAAA4),
                sideColor = Color(0xFFA1887F)
            )
            val roofColor = if (structure.level >= 3) Color(0xFF1976D2) else Color(0xFFC84B31)
            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy - 0.14f, eaveZ = 0.44f,
                width = 0.94f, depth = 0.62f, ridgeHeight = 0.30f,
                roofMainColor = roofColor,
                roofShadeColor = roofColor.darken(0.75f),
                gableColor = Color(0xFFD7CCC8)
            )
            val shownCows = cattleCount.coerceIn(1, 3)
            for (i in 0 until shownCows) {
                drawCow3D(camera, cx - 0.24f + i * 0.24f, cy + 0.26f, simTime, i)
            }
        }
        StructureType.HAAT_STALL -> {
            drawShadowEllipse3D(camera, cx, cy, 0.46f, 0.25f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy - 0.08f, baseZ = 0f,
                width = 0.78f, depth = 0.56f, height = 0.42f,
                topColor = Color(0xFFFFECB3),
                frontColor = Color(0xFFD7A86E),
                sideColor = Color(0xFFB5835A)
            )
            drawBox3D(
                camera = camera, cx = cx, cy = cy + 0.26f, baseZ = 0f,
                width = 0.68f, depth = 0.18f, height = 0.22f,
                topColor = Color(0xFFFFCA28),
                frontColor = Color(0xFF8D6E63),
                sideColor = Color(0xFF6D4C41)
            )
            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy, eaveZ = 0.42f,
                width = 0.90f, depth = 0.80f, ridgeHeight = 0.24f,
                roofMainColor = Color(0xFFD84315),
                roofShadeColor = Color(0xFFBF360C),
                gableColor = Color(0xFFFFE0B2)
            )
        }
        StructureType.GROCERY_SHOP -> {
            drawShadowEllipse3D(camera, cx, cy, 0.46f, 0.24f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.80f, depth = 0.70f, height = 0.48f,
                topColor = Color(0xFFFFF8E1),
                frontColor = Color(0xFFFFE0B2),
                sideColor = Color(0xFFE6C28F)
            )
            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy, eaveZ = 0.48f,
                width = 0.88f, depth = 0.78f, ridgeHeight = 0.22f,
                roofMainColor = Color(0xFF2E7D32),
                roofShadeColor = Color(0xFF1B5E20),
                gableColor = Color(0xFFFFF8E1)
            )
        }
        StructureType.PHARMACY_SHOP -> {
            drawShadowEllipse3D(camera, cx, cy, 0.46f, 0.24f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.80f, depth = 0.72f, height = 0.50f,
                topColor = Color(0xFFFFFFFF),
                frontColor = Color(0xFFE8F5E9),
                sideColor = Color(0xFFC8E6C9)
            )
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0.50f,
                width = 0.86f, depth = 0.78f, height = 0.08f,
                topColor = Color(0xFF2E7D32),
                frontColor = Color(0xFF1B5E20),
                sideColor = Color(0xFF1B5E20)
            )
            // Red medical cross sign
            val crossCenter = camera.projectOffset(cx, cy + 0.37f, 0.36f, w, h)
            drawLine(Color(0xFFD32F2F), Offset(crossCenter.x - 6f, crossCenter.y), Offset(crossCenter.x + 6f, crossCenter.y), strokeWidth = 3f)
            drawLine(Color(0xFFD32F2F), Offset(crossCenter.x, crossCenter.y - 6f), Offset(crossCenter.x, crossCenter.y + 6f), strokeWidth = 3f)
        }
        StructureType.TEA_STALL -> {
            drawShadowEllipse3D(camera, cx, cy, 0.42f, 0.24f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.68f, depth = 0.62f, height = 0.40f,
                topColor = Color(0xFF80CBC4),
                frontColor = Color(0xFF00796B),
                sideColor = Color(0xFF004D40)
            )
            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy, eaveZ = 0.40f,
                width = 0.82f, depth = 0.74f, ridgeHeight = 0.22f,
                roofMainColor = Color(0xFF00897B),
                roofShadeColor = Color(0xFF00695C),
                gableColor = Color(0xFFB2DFDB)
            )
            val kettle = camera.projectOffset(cx + 0.1f, cy + 0.35f, 0.26f, w, h)
            drawCircle(Color(0xFFFFD54F), radius = 5f, center = kettle)
            val steamY = (simTime * 14f) % 16f
            drawCircle(Color(0x77FFFFFF), radius = 3.5f, center = Offset(kettle.x, kettle.y - 6f - steamY))
        }
        StructureType.DAIRY_BOOTH -> {
            drawShadowEllipse3D(camera, cx, cy, 0.44f, 0.24f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.74f, depth = 0.64f, height = 0.48f,
                topColor = Color(0xFFFFFBF0),
                frontColor = Color(0xFFECE5D5),
                sideColor = Color(0xFFD5CCB8)
            )
            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy, eaveZ = 0.48f,
                width = 0.84f, depth = 0.76f, ridgeHeight = 0.24f,
                roofMainColor = Color(0xFF009688),
                roofShadeColor = Color(0xFF00796B),
                gableColor = Color(0xFFFFFFFF)
            )
        }
        StructureType.AGRO_GODOWN -> {
            drawShadowEllipse3D(camera, cx, cy, 0.50f, 0.28f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.84f, depth = 0.76f, height = 0.56f,
                topColor = Color(0xFFFFE082),
                frontColor = Color(0xFFF5B041),
                sideColor = Color(0xFFD68910)
            )
            drawPitchedRoof3D(
                camera = camera, cx = cx, cy = cy, eaveZ = 0.56f,
                width = 0.92f, depth = 0.84f, ridgeHeight = 0.28f,
                roofMainColor = Color(0xFF5D4037),
                roofShadeColor = Color(0xFF3E2723),
                gableColor = Color(0xFFFFE082)
            )
        }
        StructureType.PARK_FOUNTAIN -> {
            drawShadowEllipse3D(camera, cx, cy, 0.44f, 0.20f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.76f, depth = 0.76f, height = 0.14f,
                topColor = Color(0xFF4FC3F7),
                frontColor = Color(0xFFB0BEC5),
                sideColor = Color(0xFF90A4AE)
            )
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0.14f,
                width = 0.20f, depth = 0.20f, height = 0.30f,
                topColor = Color(0xFFCFD8DC),
                frontColor = Color(0xFF90A4AE),
                sideColor = Color(0xFF78909C)
            )
            val sprayZ = 0.48f + abs(sin(simTime * 5f)) * 0.18f
            val jet = camera.projectOffset(cx, cy, sprayZ, w, h)
            drawCircle(Color(0xAAE1F5FE), radius = 6f, center = jet)
        }
        StructureType.BANYAN_TREE -> {
            drawBanyanTree3D(camera, cx, cy, simTime)
        }
        StructureType.RICKSHAW_STAND -> {
            drawShadowEllipse3D(camera, cx, cy, 0.44f, 0.22f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0f,
                width = 0.80f, depth = 0.65f, height = 0.06f,
                topColor = Color(0xFF546E7A),
                frontColor = Color(0xFF37474F),
                sideColor = Color(0xFF263238)
            )
            drawBox3D(
                camera = camera, cx = cx - 0.32f, cy = cy - 0.24f, baseZ = 0.06f,
                width = 0.06f, depth = 0.06f, height = 0.42f,
                topColor = Color(0xFFE53935), frontColor = Color(0xFFC62828), sideColor = Color(0xFFB71C1C)
            )
            drawBox3D(
                camera = camera, cx = cx + 0.32f, cy = cy - 0.24f, baseZ = 0.06f,
                width = 0.06f, depth = 0.06f, height = 0.42f,
                topColor = Color(0xFFE53935), frontColor = Color(0xFFC62828), sideColor = Color(0xFFB71C1C)
            )
            drawBox3D(
                camera = camera, cx = cx, cy = cy - 0.14f, baseZ = 0.48f,
                width = 0.84f, depth = 0.42f, height = 0.07f,
                topColor = Color(0xFFEF5350), frontColor = Color(0xFFD32F2F), sideColor = Color(0xFFB71C1C)
            )
        }
        StructureType.BAMBOO_BENCH -> {
            drawShadowEllipse3D(camera, cx, cy, 0.26f, 0.18f)
            drawBox3D(
                camera = camera, cx = cx, cy = cy, baseZ = 0.08f,
                width = 0.52f, depth = 0.22f, height = 0.08f,
                topColor = Color(0xFFD7A86E), frontColor = Color(0xFFA1887F), sideColor = Color(0xFF8D6E63)
            )
        }
        StructureType.LAMP_POST -> {
            drawShadowEllipse3D(camera, cx, cy, 0.16f, 0.15f)
            val basePt = camera.projectOffset(cx, cy, 0f, w, h)
            val topPt = camera.projectOffset(cx, cy, 0.85f, w, h)
            val lampPt = camera.projectOffset(cx + 0.12f, cy, 0.82f, w, h)
            drawLine(Color(0xFF37474F), basePt, topPt, strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(Color(0xFF37474F), topPt, lampPt, strokeWidth = 3f, cap = StrokeCap.Round)
            if (isNight) {
                val groundGlow = camera.projectOffset(cx + 0.1f, cy, 0.02f, w, h)
                drawCircle(Color(0x33FFEE58), radius = 34f, center = groundGlow)
                drawCircle(Color(0x66FFE082), radius = 24f, center = lampPt)
            } else {
                drawCircle(Color(0x33FFD54F), radius = 14f, center = lampPt)
            }
            drawCircle(Color(0xFFFFEE58), radius = 5.5f, center = lampPt)
        }
    }

    if (structure.type != StructureType.LAMP_POST && structure.type != StructureType.BAMBOO_BENCH) {
        val label = if (structure.level > 1) {
            "${structure.type.shortCode} ${BanglaStrings.toBanglaDigits(structure.level)}"
        } else {
            structure.type.shortCode
        }
        val tagZ = if (structure.type == StructureType.LARGE_HOUSE) 1.15f else 0.92f
        val tagAnchor = camera.projectOffset(cx, cy, tagZ, w, h)
        val measured = textMeasurer.measure(
            text = label,
            style = TextStyle(
                fontFamily = BanglaDisplayFont,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
        val bx = tagAnchor.x - measured.size.width / 2f
        val by = tagAnchor.y - measured.size.height
        drawRoundRect(
            color = Color(0xBB16211A),
            topLeft = Offset(bx - 5f, by - 2f),
            size = Size(measured.size.width + 10f, measured.size.height + 4f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawText(measured, topLeft = Offset(bx, by))
    }
}

private fun abs(v: Float): Float = if (v < 0f) -v else v

fun DrawScope.drawVehicle3D(
    camera: World3DCamera,
    vehicle: VehicleEntity,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height
    val isHorizontal = vehicle.direction == VehicleDirection.EAST || vehicle.direction == VehicleDirection.WEST

    val bodyW = if (isHorizontal) 0.62f else 0.36f
    val bodyD = if (isHorizontal) 0.36f else 0.62f

    drawShadowEllipse3D(camera, vehicle.x, vehicle.y, 0.36f, 0.32f)

    val wxOff = if (isHorizontal) 0.20f else 0.14f
    val wyOff = if (isHorizontal) 0.14f else 0.20f
    val wheelSpots = listOf(
        Pair(-wxOff, -wyOff), Pair(wxOff, -wyOff),
        Pair(-wxOff, wyOff), Pair(wxOff, wyOff)
    )
    for ((lx, ly) in wheelSpots) {
        val wp = camera.project(vehicle.x + lx, vehicle.y + ly, 0.07f, w, h)
        drawCircle(Color(0xFF1C1C1C), radius = (wp.scale * 0.065f).coerceAtLeast(3f), center = Offset(wp.sx, wp.sy))
        drawCircle(Color(0xFFBDBDBD), radius = (wp.scale * 0.025f).coerceAtLeast(1.2f), center = Offset(wp.sx, wp.sy))
    }

    val mainCol = Color(vehicle.primaryColorHex)
    when (vehicle.type) {
        VehicleType.RICKSHAW -> {
            drawBox3D(
                camera = camera, cx = vehicle.x, cy = vehicle.y, baseZ = 0.07f,
                width = bodyW, depth = bodyD, height = 0.14f,
                topColor = mainCol.lighten(1.1f), frontColor = mainCol, sideColor = mainCol.darken(0.8f)
            )
            val hoodShiftX = when (vehicle.direction) {
                VehicleDirection.EAST -> -0.10f
                VehicleDirection.WEST -> 0.10f
                else -> 0f
            }
            val hoodShiftY = when (vehicle.direction) {
                VehicleDirection.SOUTH -> -0.10f
                VehicleDirection.NORTH -> 0.10f
                else -> 0f
            }
            drawBox3D(
                camera = camera,
                cx = vehicle.x + hoodShiftX,
                cy = vehicle.y + hoodShiftY,
                baseZ = 0.21f,
                width = bodyW * 0.56f,
                depth = bodyD * 0.88f,
                height = 0.22f,
                topColor = Color(0xFFFFD54F),
                frontColor = Color(0xFFD32F2F),
                sideColor = Color(0xFF0E6B47)
            )
        }
        VehicleType.VAN -> {
            drawBox3D(
                camera = camera, cx = vehicle.x, cy = vehicle.y, baseZ = 0.08f,
                width = bodyW, depth = bodyD, height = 0.12f,
                topColor = Color(0xFF8D6E63), frontColor = mainCol, sideColor = mainCol.darken(0.8f)
            )
            drawBox3D(
                camera = camera, cx = vehicle.x, cy = vehicle.y, baseZ = 0.20f,
                width = bodyW * 0.65f, depth = bodyD * 0.65f, height = 0.12f,
                topColor = Color(0xFF66BB6A), frontColor = Color(0xFF43A047), sideColor = Color(0xFF2E7D32)
            )
        }
        VehicleType.CNG -> {
            drawBox3D(
                camera = camera, cx = vehicle.x, cy = vehicle.y, baseZ = 0.08f,
                width = bodyW, depth = bodyD, height = 0.20f,
                topColor = mainCol, frontColor = mainCol.darken(0.9f), sideColor = mainCol.darken(0.75f)
            )
            drawBox3D(
                camera = camera, cx = vehicle.x, cy = vehicle.y, baseZ = 0.28f,
                width = bodyW * 0.85f, depth = bodyD * 0.82f, height = 0.16f,
                topColor = Color(0xFFFBC02D), frontColor = Color(0xFF4FC3F7), sideColor = Color(0xFF263238)
            )
        }
        VehicleType.PICKUP_TRUCK -> {
            drawBox3D(
                camera = camera, cx = vehicle.x, cy = vehicle.y, baseZ = 0.09f,
                width = bodyW, depth = bodyD, height = 0.18f,
                topColor = mainCol.lighten(1.05f), frontColor = mainCol, sideColor = mainCol.darken(0.82f)
            )
            val cabOffX = if (vehicle.direction == VehicleDirection.EAST) 0.14f else if (vehicle.direction == VehicleDirection.WEST) -0.14f else 0f
            val cabOffY = if (vehicle.direction == VehicleDirection.SOUTH) 0.14f else if (vehicle.direction == VehicleDirection.NORTH) -0.14f else 0f
            drawBox3D(
                camera = camera, cx = vehicle.x + cabOffX, cy = vehicle.y + cabOffY, baseZ = 0.27f,
                width = if (isHorizontal) 0.26f else bodyW * 0.92f,
                depth = if (isHorizontal) bodyD * 0.92f else 0.26f,
                height = 0.16f,
                topColor = mainCol, frontColor = Color(0xFF81D4FA), sideColor = mainCol.darken(0.8f)
            )
        }
    }

    vehicle.calloutBn?.let { bubble ->
        val anchor = camera.projectOffset(vehicle.x, vehicle.y, 0.62f, w, h)
        drawSpeechBubble3D(bubble, anchor, Color(0xFFFFFDE7), Color(0xFF3E2723), textMeasurer)
    }
}

fun DrawScope.drawLifelikeHuman3D(
    camera: World3DCamera,
    x: Float,
    y: Float,
    facingRad: Float,
    isWalking: Boolean,
    isSleeping: Boolean,
    isYouth: Boolean,
    shirtColor: Color,
    lowerColor: Color,
    accentColor: Color,
    isFemale: Boolean,
    hasBeard: Boolean,
    isPlayer: Boolean,
    labelBn: String,
    portraitBitmap: ImageBitmap?,
    speechBubbleBn: String?,
    simTime: Float,
    textMeasurer: TextMeasurer
) {
    val w = size.width
    val h = size.height
    val baseProj = camera.project(x, y, 0f, w, h)
    val s = baseProj.scale
    val scaleFactor = if (isYouth) 0.80f else 1.0f
    val stride = if (isWalking && !isSleeping) sin(simTime * 8.5f + x) * 0.08f else 0f
    val armSwing = if (isWalking && !isSleeping) sin(simTime * 8.5f + x) * 0.10f else 0f

    if (isPlayer) {
        val ringRx = s * 0.34f
        val ringRy = ringRx * 0.55f
        drawOval(
            color = Color(0xAAFFD54F),
            topLeft = Offset(baseProj.sx - ringRx, baseProj.sy - ringRy),
            size = Size(ringRx * 2f, ringRy * 2f),
            style = Stroke(width = 3f)
        )
    }

    drawShadowEllipse3D(camera, x, y, 0.21f * scaleFactor, 0.30f)

    if (!isSleeping) {
        val perpX = -sin(facingRad)
        val perpY = cos(facingRad)
        val fwdX = cos(facingRad)
        val fwdY = sin(facingRad)

        val hipZ = 0.24f * scaleFactor
        val leftHip = camera.projectOffset(x + perpX * 0.06f * scaleFactor, y + perpY * 0.06f * scaleFactor, hipZ, w, h)
        val rightHip = camera.projectOffset(x - perpX * 0.06f * scaleFactor, y - perpY * 0.06f * scaleFactor, hipZ, w, h)
        val leftFoot = camera.projectOffset(x + perpX * 0.06f * scaleFactor + fwdX * stride, y + perpY * 0.06f * scaleFactor + fwdY * stride, 0.02f, w, h)
        val rightFoot = camera.projectOffset(x - perpX * 0.06f * scaleFactor - fwdX * stride, y - perpY * 0.06f * scaleFactor - fwdY * stride, 0.02f, w, h)

        val legStroke = (s * 0.065f * scaleFactor).coerceAtLeast(2.5f)
        drawLine(lowerColor, leftHip, leftFoot, strokeWidth = legStroke, cap = StrokeCap.Round)
        drawLine(lowerColor.darken(0.85f), rightHip, rightFoot, strokeWidth = legStroke, cap = StrokeCap.Round)
        drawCircle(Color(0xFF212121), radius = (s * 0.034f * scaleFactor).coerceAtLeast(1.8f), center = leftFoot)
        drawCircle(Color(0xFF212121), radius = (s * 0.034f * scaleFactor).coerceAtLeast(1.8f), center = rightFoot)

        drawBox3D(
            camera = camera,
            cx = x,
            cy = y,
            baseZ = 0.22f * scaleFactor,
            width = 0.22f * scaleFactor,
            depth = 0.16f * scaleFactor,
            height = 0.30f * scaleFactor,
            topColor = shirtColor.lighten(1.08f),
            frontColor = shirtColor,
            sideColor = shirtColor.darken(0.82f),
            outlineColor = Color(0x22000000)
        )
        val sashStart = camera.projectOffset(x + perpX * 0.09f * scaleFactor, y + perpY * 0.09f * scaleFactor, 0.50f * scaleFactor, w, h)
        val sashEnd = camera.projectOffset(x - perpX * 0.09f * scaleFactor, y - perpY * 0.09f * scaleFactor, 0.26f * scaleFactor, w, h)
        drawLine(accentColor, sashStart, sashEnd, strokeWidth = (s * 0.042f).coerceAtLeast(2f), cap = StrokeCap.Round)

        val shoulderZ = 0.49f * scaleFactor
        val handZ = 0.26f * scaleFactor
        val lShoulder = camera.projectOffset(x + perpX * 0.14f * scaleFactor, y + perpY * 0.14f * scaleFactor, shoulderZ, w, h)
        val rShoulder = camera.projectOffset(x - perpX * 0.14f * scaleFactor, y - perpY * 0.14f * scaleFactor, shoulderZ, w, h)
        val lHand = camera.projectOffset(x + perpX * 0.15f * scaleFactor - fwdX * armSwing, y + perpY * 0.15f * scaleFactor - fwdY * armSwing, handZ, w, h)
        val rHand = camera.projectOffset(x - perpX * 0.15f * scaleFactor + fwdX * armSwing, y - perpY * 0.15f * scaleFactor + fwdY * armSwing, handZ, w, h)

        val armStroke = (s * 0.050f * scaleFactor).coerceAtLeast(2.2f)
        drawLine(shirtColor.darken(0.9f), lShoulder, lHand, strokeWidth = armStroke, cap = StrokeCap.Round)
        drawLine(shirtColor.darken(0.9f), rShoulder, rHand, strokeWidth = armStroke, cap = StrokeCap.Round)
        val skinTone = Color(0xFFC6865C)
        drawCircle(skinTone, radius = (s * 0.030f * scaleFactor).coerceAtLeast(1.6f), center = lHand)
        drawCircle(skinTone, radius = (s * 0.030f * scaleFactor).coerceAtLeast(1.6f), center = rHand)

        val neckPos = camera.projectOffset(x, y, 0.54f * scaleFactor, w, h)
        val headPos = camera.projectOffset(x, y, 0.64f * scaleFactor, w, h)
        val headR = (s * 0.102f * scaleFactor).coerceAtLeast(5.5f)
        drawLine(skinTone.darken(0.88f), neckPos, headPos, strokeWidth = (s * 0.048f).coerceAtLeast(2f))

        drawCircle(Color(0xFF1A1412), radius = headR * (if (isFemale) 1.15f else 1.06f), center = Offset(headPos.x, headPos.y - headR * 0.15f))
        drawCircle(skinTone.darken(0.88f), radius = headR, center = headPos)
        drawCircle(skinTone, radius = headR * 0.92f, center = Offset(headPos.x - headR * 0.05f, headPos.y - headR * 0.05f))

        if (headR >= 5.5f) {
            val eyeY = headPos.y - headR * 0.12f
            val eyeDX = headR * 0.34f
            drawCircle(Color.White, radius = (headR * 0.17f).coerceAtLeast(1.2f), center = Offset(headPos.x - eyeDX, eyeY))
            drawCircle(Color.White, radius = (headR * 0.17f).coerceAtLeast(1.2f), center = Offset(headPos.x + eyeDX, eyeY))
            drawCircle(Color(0xFF1B1410), radius = (headR * 0.10f).coerceAtLeast(0.8f), center = Offset(headPos.x - eyeDX, eyeY))
            drawCircle(Color(0xFF1B1410), radius = (headR * 0.10f).coerceAtLeast(0.8f), center = Offset(headPos.x + eyeDX, eyeY))
            if (hasBeard) {
                drawArc(
                    color = Color(0xFF5D5D5D),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(headPos.x - headR * 0.65f, headPos.y - headR * 0.1f),
                    size = Size(headR * 1.3f, headR * 0.95f),
                    style = Stroke(width = (headR * 0.22f).coerceAtLeast(1.5f))
                )
            }
            drawLine(
                color = Color(0xFF5D291C),
                start = Offset(headPos.x - headR * 0.22f, headPos.y + headR * 0.36f),
                end = Offset(headPos.x + headR * 0.22f, headPos.y + headR * 0.36f),
                strokeWidth = (headR * 0.12f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }
    }

    val tagZ = if (isSleeping) 0.62f else 0.96f * scaleFactor
    val tagAnchor = camera.projectOffset(x, y, tagZ, w, h)
    val displayText = if (isSleeping) "$labelBn 💤" else labelBn
    val measuredName = textMeasurer.measure(
        text = displayText,
        style = TextStyle(
            fontFamily = BanglaDisplayFont,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isPlayer) Color(0xFFFFF59D) else Color.White
        )
    )
    val avatarSize = if (portraitBitmap != null) 26f else 0f
    val gap = if (portraitBitmap != null) 4f else 0f
    val pillW = avatarSize + gap + measuredName.size.width + 12f
    val pillH = maxOf(avatarSize + 4f, measuredName.size.height + 6f)
    val px = tagAnchor.x - pillW / 2f
    val py = tagAnchor.y - pillH

    drawRoundRect(
        color = if (isPlayer) Color(0xE60E6B47) else Color(0xD91A231D),
        topLeft = Offset(px, py),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
    )
    drawRoundRect(
        color = if (isPlayer) Color(0xFFFFD54F) else Color(0x88FFFFFF),
        topLeft = Offset(px, py),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
        style = Stroke(width = 1.4f)
    )

    if (portraitBitmap != null) {
        val ax = px + 3f
        val ay = py + (pillH - avatarSize) / 2f
        val circlePath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(ax, ay, ax + avatarSize, ay + avatarSize))
        }
        clipPath(circlePath) {
            drawImage(
                image = portraitBitmap,
                dstOffset = IntOffset(ax.toInt(), ay.toInt()),
                dstSize = IntSize(avatarSize.toInt(), avatarSize.toInt())
            )
        }
    }

    drawText(
        measuredName,
        topLeft = Offset(
            px + 6f + avatarSize + gap,
            py + (pillH - measuredName.size.height) / 2f
        )
    )

    speechBubbleBn?.let { bubble ->
        drawSpeechBubble3D(
            text = bubble,
            anchor = Offset(tagAnchor.x, py - 4f),
            bgColor = Color.White,
            textColor = Color(0xFF1B241E),
            textMeasurer = textMeasurer
        )
    }
}

fun DrawScope.drawSpeechBubble3D(
    text: String,
    anchor: Offset,
    bgColor: Color,
    textColor: Color,
    textMeasurer: TextMeasurer
) {
    val measured = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontFamily = BanglaDisplayFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    )
    val padH = 8f
    val padV = 4f
    val bw = measured.size.width + padH * 2
    val bh = measured.size.height + padV * 2
    val bx = (anchor.x - bw / 2f).coerceIn(4f, size.width - bw - 4f)
    val by = (anchor.y - bh - 4f).coerceAtLeast(4f)

    drawRoundRect(
        color = bgColor,
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0x44000000),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.4f)
    )
    drawText(measured, topLeft = Offset(bx + padH, by + padV))
}
