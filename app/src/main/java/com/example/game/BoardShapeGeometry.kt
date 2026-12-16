package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Shared geometric definitions for all 11 Dynamic Puzzle Board Shapes.
 * Guarantees that both Canvas rendering (Path) and LevelGenerator cell masking
 * use the EXACT same boundaries so arrows stay 100% strictly inside every board shape.
 */
object BoardShapeGeometry {

    // Normalized polygon vertex lists in [-1, 1] x [-1, 1] (y increases downward)

    private val triangleVertices: List<Pair<Float, Float>> = listOf(
        0f to -0.88f,
        0.92f to 0.78f,
        -0.92f to 0.78f
    )

    private val diamondVertices: List<Pair<Float, Float>> = listOf(
        0f to -0.94f,
        0.92f to 0f,
        0f to 0.94f,
        -0.92f to 0f
    )

    private val pentagonVertices: List<Pair<Float, Float>> = regularPolygonVertices(
        sides = 5,
        radius = 0.94f,
        startAngleDeg = -90.0,
        yShift = 0.04f
    )

    private val hexagonVertices: List<Pair<Float, Float>> = regularPolygonVertices(
        sides = 6,
        radius = 0.94f,
        startAngleDeg = -90.0,
        yShift = 0f
    )

    private val octagonVertices: List<Pair<Float, Float>> = regularPolygonVertices(
        sides = 8,
        radius = 0.95f,
        startAngleDeg = -67.5,
        yShift = 0f
    )

    // Plump 5-point star so arrows fit cleanly inside the center and all 5 arms
    private val starVertices: List<Pair<Float, Float>> = buildList {
        val outerR = 0.96f
        val innerR = 0.50f
        for (i in 0 until 10) {
            val angle = Math.toRadians(-90.0 + i * 36.0)
            val r = if (i % 2 == 0) outerR else innerR
            add((cos(angle) * r).toFloat() to (sin(angle) * r).toFloat() + 0.04f)
        }
    }

    // Smooth sampled polygon for Heart so point-in-polygon and edge-margin math match the visual path identically
    private val heartPolygon: List<Pair<Float, Float>> = buildList {
        val samples = 72
        for (i in 0 until samples) {
            val t = (2.0 * PI * i) / samples
            val rawX = 16.0 * sin(t).pow(3.0)
            val rawY = -(13.0 * cos(t) - 5.0 * cos(2.0 * t) - 2.0 * cos(3.0 * t) - cos(4.0 * t))
            val nx = (rawX / 17.5).toFloat()
            val ny = ((rawY / 17.5) - 0.06).toFloat()
            add(nx to ny)
        }
    }

    /**
     * Approximate interior area fraction of the [-1, 1]^2 bounding box (used to size grid cleanly).
     */
    fun areaFraction(shape: MazeShape): Double = when (shape) {
        MazeShape.SQUARE -> 0.78
        MazeShape.CIRCLE -> 0.62
        MazeShape.SEMICIRCLE -> 0.44
        MazeShape.TRIANGLE -> 0.36
        MazeShape.STAR -> 0.36
        MazeShape.HEART -> 0.50
        MazeShape.DIAMOND -> 0.42
        MazeShape.PENTAGON -> 0.56
        MazeShape.HEXAGON -> 0.60
        MazeShape.SPEECH_BUBBLE -> 0.60
        MazeShape.OCTAGON -> 0.66
    }

    /**
     * Returns true if normalized cell center (nx, ny) in [-1, 1]^2 lies strictly inside `shape`
     * with at least `edgeMargin` clearance from the outer board border.
     */
    fun isPointStrictlyInside(
        nx: Float,
        ny: Float,
        shape: MazeShape,
        edgeMargin: Float
    ): Boolean {
        return when (shape) {
            MazeShape.SQUARE -> {
                val limit = 0.90f - edgeMargin
                val cornerR = 0.22f
                val ax = abs(nx)
                val ay = abs(ny)
                if (ax > limit || ay > limit) false
                else {
                    val inner = (limit - cornerR).coerceAtLeast(0f)
                    if (ax <= inner || ay <= inner) true
                    else hypot(ax - inner, ay - inner) <= cornerR
                }
            }

            MazeShape.CIRCLE -> {
                val r = 0.94f - edgeMargin
                nx * nx + ny * ny <= r * r
            }

            MazeShape.SEMICIRCLE -> {
                // Upper semicircle centered vertically so dome sits balanced in center of screen
                val centerY = 0.40f
                val r = 0.93f - edgeMargin
                if (ny > centerY - edgeMargin) false
                else {
                    val dx = nx
                    val dy = ny - centerY
                    dx * dx + dy * dy <= r * r
                }
            }

            MazeShape.TRIANGLE -> isInsidePolygonWithMargin(nx, ny, triangleVertices, edgeMargin)
            MazeShape.DIAMOND -> isInsidePolygonWithMargin(nx, ny, diamondVertices, edgeMargin)
            MazeShape.PENTAGON -> isInsidePolygonWithMargin(nx, ny, pentagonVertices, edgeMargin)
            MazeShape.HEXAGON -> isInsidePolygonWithMargin(nx, ny, hexagonVertices, edgeMargin)
            MazeShape.OCTAGON -> isInsidePolygonWithMargin(nx, ny, octagonVertices, edgeMargin)
            MazeShape.STAR -> isInsidePolygonWithMargin(nx, ny, starVertices, edgeMargin * 0.82f)
            MazeShape.HEART -> isInsidePolygonWithMargin(nx, ny, heartPolygon, edgeMargin * 0.92f)

            MazeShape.SPEECH_BUBBLE -> {
                // Arrows sit cleanly inside the main rounded bubble body above the tail
                val left = -0.92f + edgeMargin
                val right = 0.92f - edgeMargin
                val top = -0.82f + edgeMargin
                val bottom = 0.48f - edgeMargin
                if (nx < left || nx > right || ny < top || ny > bottom) false
                else {
                    val cr = 0.24f
                    val inL = left + cr
                    val inR = right - cr
                    val inT = top + cr
                    val inB = bottom - cr
                    when {
                        nx < inL && ny < inT -> hypot(nx - inL, ny - inT) <= cr
                        nx > inR && ny < inT -> hypot(nx - inR, ny - inT) <= cr
                        nx < inL && ny > inB -> hypot(nx - inL, ny - inB) <= cr
                        nx > inR && ny > inB -> hypot(nx - inR, ny - inB) <= cr
                        else -> true
                    }
                }
            }
        }
    }

    /**
     * Builds the exact Compose Path for the shaped board inside `bounds` (square Rect).
     */
    fun buildShapePath(shape: MazeShape, bounds: Rect): Path {
        val cx = bounds.center.x
        val cy = bounds.center.y
        val half = min(bounds.width, bounds.height) / 2f

        fun toOffset(nx: Float, ny: Float) = Offset(cx + nx * half, cy + ny * half)

        return when (shape) {
            MazeShape.SQUARE -> {
                val inset = half * 0.10f
                val r = half * 0.26f
                Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = bounds.left + inset,
                            top = bounds.top + inset,
                            right = bounds.right - inset,
                            bottom = bounds.bottom - inset,
                            cornerRadius = CornerRadius(r, r)
                        )
                    )
                }
            }

            MazeShape.CIRCLE -> {
                val r = half * 0.94f
                Path().apply {
                    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                }
            }

            MazeShape.SEMICIRCLE -> {
                val r = half * 0.93f
                val baseY = cy + 0.40f * half
                val cornerR = half * 0.12f
                Path().apply {
                    // Left rounded bottom corner -> flat bottom -> right rounded corner -> top arc
                    moveTo(cx - r + cornerR, baseY)
                    lineTo(cx + r - cornerR, baseY)
                    quadraticTo(cx + r, baseY, cx + r, baseY - cornerR)
                    arcTo(
                        rect = Rect(cx - r, baseY - r, cx + r, baseY + r),
                        startAngleDegrees = -5f,
                        sweepAngleDegrees = -170f,
                        forceMoveTo = false
                    )
                    quadraticTo(cx - r, baseY, cx - r + cornerR, baseY)
                    close()
                }
            }

            MazeShape.TRIANGLE -> buildRoundedPolygonPath(
                triangleVertices.map { toOffset(it.first, it.second) },
                cornerRadiusPx = half * 0.18f
            )

            MazeShape.DIAMOND -> buildRoundedPolygonPath(
                diamondVertices.map { toOffset(it.first, it.second) },
                cornerRadiusPx = half * 0.16f
            )

            MazeShape.PENTAGON -> buildRoundedPolygonPath(
                pentagonVertices.map { toOffset(it.first, it.second) },
                cornerRadiusPx = half * 0.16f
            )

            MazeShape.HEXAGON -> buildRoundedPolygonPath(
                hexagonVertices.map { toOffset(it.first, it.second) },
                cornerRadiusPx = half * 0.15f
            )

            MazeShape.OCTAGON -> buildRoundedPolygonPath(
                octagonVertices.map { toOffset(it.first, it.second) },
                cornerRadiusPx = half * 0.12f
            )

            MazeShape.STAR -> buildRoundedPolygonPath(
                starVertices.map { toOffset(it.first, it.second) },
                cornerRadiusPx = half * 0.09f
            )

            MazeShape.HEART -> Path().apply {
                val pts = heartPolygon.map { toOffset(it.first, it.second) }
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    lineTo(pts[i].x, pts[i].y)
                }
                close()
            }

            MazeShape.SPEECH_BUBBLE -> {
                val left = cx - 0.92f * half
                val right = cx + 0.92f * half
                val top = cy - 0.82f * half
                val bottom = cy + 0.48f * half
                val cr = half * 0.28f

                Path().apply {
                    // Top-left corner clockwise
                    moveTo(left + cr, top)
                    lineTo(right - cr, top)
                    quadraticTo(right, top, right, top + cr)
                    lineTo(right, bottom - cr)
                    quadraticTo(right, bottom, right - cr, bottom)
                    // Bottom edge toward speech tail
                    lineTo(cx - 0.16f * half, bottom)
                    // Crisp speech-bubble tail pointing down-left
                    lineTo(cx - 0.56f * half, cy + 0.86f * half)
                    quadraticTo(
                        cx - 0.64f * half, cy + 0.91f * half,
                        cx - 0.62f * half, cy + 0.80f * half
                    )
                    lineTo(cx - 0.48f * half, bottom)
                    lineTo(left + cr, bottom)
                    quadraticTo(left, bottom, left, bottom - cr)
                    lineTo(left, top + cr)
                    quadraticTo(left, top, left + cr, top)
                    close()
                }
            }
        }
    }

    private fun regularPolygonVertices(
        sides: Int,
        radius: Float,
        startAngleDeg: Double,
        yShift: Float
    ): List<Pair<Float, Float>> = buildList {
        val step = 360.0 / sides
        for (i in 0 until sides) {
            val a = Math.toRadians(startAngleDeg + i * step)
            add((cos(a) * radius).toFloat() to ((sin(a) * radius).toFloat() + yShift))
        }
    }

    private fun buildRoundedPolygonPath(
        vertices: List<Offset>,
        cornerRadiusPx: Float
    ): Path {
        val path = Path()
        val n = vertices.size
        if (n < 3) return path

        for (i in 0 until n) {
            val prev = vertices[(i - 1 + n) % n]
            val curr = vertices[i]
            val next = vertices[(i + 1) % n]

            val d1x = curr.x - prev.x
            val d1y = curr.y - prev.y
            val len1 = hypot(d1x, d1y).coerceAtLeast(1f)

            val d2x = next.x - curr.x
            val d2y = next.y - curr.y
            val len2 = hypot(d2x, d2y).coerceAtLeast(1f)

            val r = min(cornerRadiusPx, min(len1, len2) * 0.40f)
            val before = Offset(curr.x - (d1x / len1) * r, curr.y - (d1y / len1) * r)
            val after = Offset(curr.x + (d2x / len2) * r, curr.y + (d2y / len2) * r)

            if (i == 0) {
                path.moveTo(before.x, before.y)
            } else {
                path.lineTo(before.x, before.y)
            }
            path.quadraticTo(curr.x, curr.y, after.x, after.y)
        }
        path.close()
        return path
    }

    private fun isInsidePolygonWithMargin(
        px: Float,
        py: Float,
        poly: List<Pair<Float, Float>>,
        margin: Float
    ): Boolean {
        // 1. Standard ray-casting point-in-polygon test
        var inside = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val (xi, yi) = poly[i]
            val (xj, yj) = poly[j]
            val intersects = ((yi > py) != (yj > py)) &&
                (px < (xj - xi) * (py - yi) / ((yj - yi) + 1e-7f) + xi)
            if (intersects) inside = !inside
            j = i
        }
        if (!inside) return false

        // 2. Ensure minimum Euclidean distance from every polygon edge >= margin
        for (i in poly.indices) {
            val (ax, ay) = poly[i]
            val (bx, by) = poly[(i + 1) % poly.size]
            val dist = pointToSegmentDist(px, py, ax, ay, bx, by)
            if (dist < margin) return false
        }
        return true
    }

    private fun pointToSegmentDist(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float
    ): Float {
        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (ax + t * dx), py - (ay + t * dy))
    }
}
