package com.example.render3d

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawQuad3D(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    p3: Offset,
    color: Color,
    strokeColor: Color? = null,
    strokeWidth: Float = 1f
) {
    val path = Path().apply {
        moveTo(p0.x, p0.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path, color = color)
    if (strokeColor != null) {
        drawPath(path, color = strokeColor, style = Stroke(width = strokeWidth))
    }
}

/**
 * Draws a true 3D axis-aligned prism (box) projected through [camera],
 * automatically culling invisible back faces based on face winding order and applying directional sunlight.
 */
fun DrawScope.drawBox3D(
    camera: World3DCamera,
    cx: Float,
    cy: Float,
    baseZ: Float,
    width: Float,
    depth: Float,
    height: Float,
    topColor: Color,
    frontColor: Color,
    sideColor: Color,
    outlineColor: Color? = Color(0x28000000)
) {
    val w = size.width
    val h = size.height
    val hx = width * 0.5f
    val hy = depth * 0.5f

    // Bottom corners
    val b0 = camera.projectOffset(cx - hx, cy - hy, baseZ, w, h)
    val b1 = camera.projectOffset(cx + hx, cy - hy, baseZ, w, h)
    val b2 = camera.projectOffset(cx + hx, cy + hy, baseZ, w, h)
    val b3 = camera.projectOffset(cx - hx, cy + hy, baseZ, w, h)

    // Top corners
    val t0 = camera.projectOffset(cx - hx, cy - hy, baseZ + height, w, h)
    val t1 = camera.projectOffset(cx + hx, cy - hy, baseZ + height, w, h)
    val t2 = camera.projectOffset(cx + hx, cy + hy, baseZ + height, w, h)
    val t3 = camera.projectOffset(cx - hx, cy + hy, baseZ + height, w, h)

    // Determine which side faces point toward viewer using 2D screen-space signed cross product
    // Face (a, b, c, d) is visible if cross((b-a), (d-a)) > 0 or < 0 consistently;
    // Since screen Y goes down, (a -> b -> c -> d) in CCW world order from outside:
    fun isFrontFacing(a: Offset, b: Offset, c: Offset): Boolean {
        val cross = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
        return cross > 0f
    }

    // South face (+y): b3 -> b2 -> t2 -> t3
    if (isFrontFacing(b3, b2, t2)) {
        drawQuad3D(b3, b2, t2, t3, frontColor, outlineColor, 1f)
    }
    // North face (-y): b1 -> b0 -> t0 -> t1
    if (isFrontFacing(b1, b0, t0)) {
        drawQuad3D(b1, b0, t0, t1, frontColor.darken(0.84f), outlineColor, 1f)
    }
    // East face (+x): b2 -> b1 -> t1 -> t2
    if (isFrontFacing(b2, b1, t1)) {
        drawQuad3D(b2, b1, t1, t2, sideColor, outlineColor, 1f)
    }
    // West face (-x): b0 -> b3 -> t3 -> t0
    if (isFrontFacing(b0, b3, t3)) {
        drawQuad3D(b0, b3, t3, t0, sideColor.lighten(1.08f), outlineColor, 1f)
    }

    // Top face: t0 -> t1 -> t2 -> t3
    drawQuad3D(t0, t1, t2, t3, topColor, outlineColor, 1.1f)
}

/**
 * Draws a 3D pitched corrugated roof with gable triangles and overhang eaves.
 */
fun DrawScope.drawPitchedRoof3D(
    camera: World3DCamera,
    cx: Float,
    cy: Float,
    eaveZ: Float,
    width: Float,
    depth: Float,
    ridgeHeight: Float,
    roofMainColor: Color,
    roofShadeColor: Color,
    gableColor: Color
) {
    val w = size.width
    val h = size.height
    val hx = width * 0.5f
    val hy = depth * 0.5f

    val e0 = camera.projectOffset(cx - hx, cy - hy, eaveZ, w, h) // NW
    val e1 = camera.projectOffset(cx + hx, cy - hy, eaveZ, w, h) // NE
    val e2 = camera.projectOffset(cx + hx, cy + hy, eaveZ, w, h) // SE
    val e3 = camera.projectOffset(cx - hx, cy + hy, eaveZ, w, h) // SW

    val rWest = camera.projectOffset(cx - hx, cy, eaveZ + ridgeHeight, w, h)
    val rEast = camera.projectOffset(cx + hx, cy, eaveZ + ridgeHeight, w, h)

    fun triVisible(a: Offset, b: Offset, c: Offset): Boolean =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x) > 0f

    // West gable (e0 -> e3 -> rWest)
    if (triVisible(e0, e3, rWest)) {
        val p = Path().apply {
            moveTo(e0.x, e0.y); lineTo(e3.x, e3.y); lineTo(rWest.x, rWest.y); close()
        }
        drawPath(p, gableColor)
    }
    // East gable (e2 -> e1 -> rEast)
    if (triVisible(e2, e1, rEast)) {
        val p = Path().apply {
            moveTo(e2.x, e2.y); lineTo(e1.x, e1.y); lineTo(rEast.x, rEast.y); close()
        }
        drawPath(p, gableColor.darken(0.85f))
    }

    // North roof slope: e0 -> rWest -> rEast -> e1
    val dNorth = camera.project(cx, cy - hy * 0.5f, eaveZ + ridgeHeight * 0.5f, w, h).depth
    // South roof slope: e3 -> e2 -> rEast -> rWest
    val dSouth = camera.project(cx, cy + hy * 0.5f, eaveZ + ridgeHeight * 0.5f, w, h).depth

    if (dNorth > dSouth) {
        drawQuad3D(e0, rWest, rEast, e1, roofShadeColor, Color(0x33000000), 1f)
        drawQuad3D(e3, e2, rEast, rWest, roofMainColor, Color(0x33000000), 1f)
    } else {
        drawQuad3D(e3, e2, rEast, rWest, roofMainColor, Color(0x33000000), 1f)
        drawQuad3D(e0, rWest, rEast, e1, roofShadeColor, Color(0x33000000), 1f)
    }

    // Ridge beam highlight
    drawLine(
        color = Color(0x66FFFFFF),
        start = rWest,
        end = rEast,
        strokeWidth = 2.5f,
        cap = StrokeCap.Round
    )
}

fun DrawScope.drawShadowEllipse3D(
    camera: World3DCamera,
    cx: Float,
    cy: Float,
    radiusWorld: Float,
    alpha: Float = 0.28f
) {
    val p = camera.project(cx + 0.08f, cy + 0.08f, 0.01f, size.width, size.height)
    val rx = radiusWorld * p.scale
    val ry = rx * 0.52f
    drawOval(
        color = Color.Black.copy(alpha = alpha),
        topLeft = Offset(p.sx - rx, p.sy - ry),
        size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f)
    )
}

fun DrawScope.drawCow3D(
    camera: World3DCamera,
    cx: Float,
    cy: Float,
    simTime: Float,
    index: Int
) {
    val w = size.width
    val h = size.height
    val base = camera.project(cx, cy, 0f, w, h)
    val s = base.scale
    val bob = sin(simTime * 2.4f + index * 1.7f) * 0.015f

    drawShadowEllipse3D(camera, cx, cy, 0.22f, 0.25f)

    // 4 legs
    val legOffsets = listOf(
        Pair(-0.10f, -0.05f),
        Pair(0.10f, -0.05f),
        Pair(-0.10f, 0.05f),
        Pair(0.10f, 0.05f)
    )
    for ((lx, ly) in legOffsets) {
        val top = camera.projectOffset(cx + lx, cy + ly, 0.14f, w, h)
        val bot = camera.projectOffset(cx + lx, cy + ly, 0f, w, h)
        drawLine(Color(0xFF5D4037), top, bot, strokeWidth = (s * 0.045f).coerceAtLeast(2f), cap = StrokeCap.Round)
    }

    // 3D Torso
    val bodyColor = if (index % 2 == 0) Color(0xFF8D4E2A) else Color(0xFFD7CCC8)
    drawBox3D(
        camera = camera,
        cx = cx,
        cy = cy,
        baseZ = 0.12f,
        width = 0.28f,
        depth = 0.14f,
        height = 0.16f,
        topColor = bodyColor.lighten(1.1f),
        frontColor = bodyColor,
        sideColor = bodyColor.darken(0.82f),
        outlineColor = Color(0x33000000)
    )

    // Head + horns
    val head = camera.projectOffset(cx + 0.17f, cy, 0.24f + bob, w, h)
    drawCircle(color = bodyColor.darken(0.9f), radius = (s * 0.075f).coerceAtLeast(3f), center = head)
    // Snout
    val snout = camera.projectOffset(cx + 0.22f, cy, 0.21f + bob, w, h)
    drawCircle(color = Color(0xFFE6B8A2), radius = (s * 0.04f).coerceAtLeast(2f), center = snout)
    // Tiny horns
    val hL = camera.projectOffset(cx + 0.16f, cy - 0.04f, 0.32f + bob, w, h)
    val hR = camera.projectOffset(cx + 0.16f, cy + 0.04f, 0.32f + bob, w, h)
    drawLine(Color(0xFFFFF8E1), head, hL, strokeWidth = 2f)
    drawLine(Color(0xFFFFF8E1), head, hR, strokeWidth = 2f)
}

fun DrawScope.drawBanyanTree3D(
    camera: World3DCamera,
    cx: Float,
    cy: Float,
    simTime: Float
) {
    val w = size.width
    val h = size.height
    drawShadowEllipse3D(camera, cx, cy, 0.62f, 0.30f)

    // Trunk
    drawBox3D(
        camera = camera,
        cx = cx,
        cy = cy,
        baseZ = 0f,
        width = 0.22f,
        depth = 0.22f,
        height = 0.65f,
        topColor = Color(0xFF6D4C41),
        frontColor = Color(0xFF5D4037),
        sideColor = Color(0xFF4E342E),
        outlineColor = null
    )

    // Hanging banyan aerial roots
    val rootOffsets = listOf(Pair(-0.24f, 0.1f), Pair(0.24f, -0.08f), Pair(0.05f, 0.25f))
    for ((rx, ry) in rootOffsets) {
        val top = camera.projectOffset(cx + rx, cy + ry, 0.68f, w, h)
        val bot = camera.projectOffset(cx + rx, cy + ry, 0.05f, w, h)
        drawLine(Color(0xFF6D4C41), top, bot, strokeWidth = 2f)
    }

    // Layered volumetric 3D canopy spheres
    val sway = sin(simTime * 1.4f + cx) * 0.02f
    val puffs = listOf(
        Triple(-0.22f, -0.14f, 0.78f) to Color(0xFF1B5E20),
        Triple(0.22f, -0.12f, 0.80f) to Color(0xFF2E7D32),
        Triple(-0.18f, 0.18f, 0.82f) to Color(0xFF2E7D32),
        Triple(0.20f, 0.16f, 0.84f) to Color(0xFF388E3C),
        Triple(0.0f, 0.0f, 1.02f) to Color(0xFF43A047)
    )
    for ((pos, col) in puffs) {
        val p = camera.project(cx + pos.first + sway, cy + pos.second, pos.third, w, h)
        val rad = p.scale * 0.36f
        drawCircle(color = col.darken(0.85f), radius = rad, center = Offset(p.sx, p.sy + rad * 0.1f))
        drawCircle(color = col, radius = rad * 0.94f, center = Offset(p.sx, p.sy))
        drawCircle(color = col.lighten(1.18f), radius = rad * 0.45f, center = Offset(p.sx - rad * 0.2f, p.sy - rad * 0.25f))
    }
}

fun Color.darken(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha
)

fun Color.lighten(factor: Float): Color = Color(
    red = (red * factor).coerceIn(0f, 1f),
    green = (green * factor).coerceIn(0f, 1f),
    blue = (blue * factor).coerceIn(0f, 1f),
    alpha = alpha
)
