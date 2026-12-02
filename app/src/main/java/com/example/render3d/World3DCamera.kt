package com.example.render3d

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class ProjectedPoint(
    val sx: Float,
    val sy: Float,
    val depth: Float,
    val scale: Float
)

/**
 * True 3D perspective camera with orbit (yaw), tilt (pitch), zoom, and exact ray-to-ground unprojection.
 * World coordinate system:
 *   - wx in [0..14] (East-West)
 *   - wy in [0..10] (North-South)
 *   - wz >= 0       (Elevation / Height above ground)
 */
data class World3DCamera(
    val targetX: Float = 6.8f,
    val targetY: Float = 4.6f,
    val yawDeg: Float = 34f,
    val pitchDeg: Float = 44f,
    val zoom: Float = 1.18f
) {
    private val yawRad: Float get() = (yawDeg * PI / 180.0).toFloat()
    private val pitchRad: Float get() = (pitchDeg * PI / 180.0).toFloat()

    // Distance from camera to target in world units
    private val camDist: Float = 18.5f
    private val fovDist: Float = 17.5f

    fun project(
        wx: Float,
        wy: Float,
        wz: Float,
        viewportW: Float,
        viewportH: Float
    ): ProjectedPoint {
        val dx = wx - targetX
        val dy = wy - targetY
        val dz = wz

        val cy = cos(yawRad)
        val sy = sin(yawRad)
        // Rotate around vertical Z axis by yaw
        val rx = dx * cy - dy * sy
        val ry = dx * sy + dy * cy

        val cp = cos(pitchRad)
        val sp = sin(pitchRad)
        // Pitch tilts the world toward camera (+ry is closer to viewer)
        // Camera space: x = rx, y_screen = -(ry * sp - dz * cp), z_depth = camDist - (ry * cp + dz * sp)
        val camZ = (camDist - (ry * cp + dz * sp)).coerceAtLeast(2.0f)
        val persp = fovDist / camZ

        val basePixelsPerUnit = minOf(viewportW, viewportH) * 0.088f * zoom
        val scale = basePixelsPerUnit * persp

        val screenX = viewportW * 0.5f + rx * scale
        val screenY = viewportH * 0.54f + (ry * sp - dz * cp) * scale

        return ProjectedPoint(
            sx = screenX,
            sy = screenY,
            depth = camZ,
            scale = scale
        )
    }

    /**
     * Inverse ray-plane intersection against the ground plane (wz = 0).
     * Allows accurate tapping anywhere on the 3D world regardless of camera orbit, tilt, or zoom.
     */
    fun screenToWorldGround(
        sx: Float,
        sy: Float,
        viewportW: Float,
        viewportH: Float
    ): Pair<Float, Float>? {
        val basePixelsPerUnit = minOf(viewportW, viewportH) * 0.088f * zoom
        if (basePixelsPerUnit <= 0.001f) return null

        val nx = (sx - viewportW * 0.5f) / basePixelsPerUnit
        val ny = (sy - viewportH * 0.54f) / basePixelsPerUnit

        val cp = cos(pitchRad)
        val sp = sin(pitchRad)

        // From project() with dz = 0:
        //   camZ = camDist - ry * cp
        //   persp = fovDist / camZ
        //   nx = rx * persp
        //   ny = ry * sp * persp
        // Solve for ry from ny:
        //   ny * (camDist - ry * cp) = ry * sp * fovDist
        //   ny * camDist = ry * (sp * fovDist + ny * cp)
        val denom = sp * fovDist + ny * cp
        if (abs(denom) < 0.0001f) return null
        val ry = (ny * camDist) / denom
        val camZ = camDist - ry * cp
        if (camZ <= 1.5f) return null
        val persp = fovDist / camZ
        val rx = nx / persp

        // Inverse yaw rotation
        val cy = cos(yawRad)
        val syYaw = sin(yawRad)
        val dx = rx * cy + ry * syYaw
        val dy = -rx * syYaw + ry * cy

        return Pair(targetX + dx, targetY + dy)
    }

    fun projectOffset(wx: Float, wy: Float, wz: Float, viewportW: Float, viewportH: Float): Offset {
        val p = project(wx, wy, wz, viewportW, viewportH)
        return Offset(p.sx, p.sy)
    }
}
