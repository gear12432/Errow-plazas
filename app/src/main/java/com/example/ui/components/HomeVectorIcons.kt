package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight, razor-sharp glossy gaming vector icons matching the Errow Plaza reference art.
 */

@Composable
fun GlossyGoldCoinIcon(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        // Outer metallic rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFEA61), Color(0xFFFFB300), Color(0xFFE07A00)),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.3f
            ),
            radius = r,
            center = c
        )
        // Inner face
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF176), Color(0xFFFFCA28), Color(0xFFFF9800)),
                start = Offset(c.x - r * 0.6f, c.y - r * 0.6f),
                end = Offset(c.x + r * 0.6f, c.y + r * 0.6f)
            ),
            radius = r * 0.78f,
            center = c
        )
        drawCircle(
            color = Color(0xFFD97706).copy(alpha = 0.45f),
            radius = r * 0.78f,
            center = c,
            style = Stroke(width = r * 0.08f)
        )
        // 5-point star center
        drawStar(center = c, outerRadius = r * 0.44f, innerRadius = r * 0.2f, color = Color(0xFFFFFDE7))
        // Gloss highlight
        drawArc(
            color = Color.White.copy(alpha = 0.6f),
            startAngle = 200f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.64f, c.y - r * 0.64f),
            size = Size(r * 1.28f, r * 1.28f),
            style = Stroke(width = r * 0.1f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun GlossyCrownIcon(size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val crown = Path().apply {
            moveTo(w * 0.12f, h * 0.76f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.32f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.88f, h * 0.76f)
            close()
        }
        drawPath(
            path = crown,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFEE58), Color(0xFFFFB900), Color(0xFFEA8A00))
            )
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFFD54F), Color(0xFFD97706))),
            topLeft = Offset(w * 0.11f, h * 0.72f),
            size = Size(w * 0.78f, h * 0.15f),
            cornerRadius = CornerRadius(h * 0.06f, h * 0.06f)
        )
        drawCircle(Color(0xFFFFF59D), radius = w * 0.07f, center = Offset(w * 0.08f, h * 0.28f))
        drawCircle(Color(0xFFFFF59D), radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.14f))
        drawCircle(Color(0xFFFFF59D), radius = w * 0.07f, center = Offset(w * 0.92f, h * 0.28f))
    }
}

@Composable
fun GlossyTrophyIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val goldGrad = Brush.verticalGradient(
            listOf(Color(0xFFFFF176), Color(0xFFFFC107), Color(0xFFE68A00))
        )
        // Left & right handles
        drawArc(
            color = Color(0xFFFFB300),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.20f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFE68A00),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.66f, h * 0.20f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        )
        // Cup body
        val cup = Path().apply {
            moveTo(w * 0.22f, h * 0.14f)
            lineTo(w * 0.78f, h * 0.14f)
            quadraticTo(w * 0.78f, h * 0.60f, w * 0.50f, h * 0.62f)
            quadraticTo(w * 0.22f, h * 0.60f, w * 0.22f, h * 0.14f)
            close()
        }
        drawPath(cup, brush = goldGrad)
        // Stem & pedestal
        drawRect(
            color = Color(0xFFF59E0B),
            topLeft = Offset(w * 0.43f, h * 0.60f),
            size = Size(w * 0.14f, h * 0.18f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFE68A00), Color(0xFFFFD54F), Color(0xFFD97706))),
            topLeft = Offset(w * 0.26f, h * 0.76f),
            size = Size(w * 0.48f, h * 0.12f),
            cornerRadius = CornerRadius(h * 0.05f, h * 0.05f)
        )
        drawStar(Offset(w * 0.50f, h * 0.36f), outerRadius = w * 0.12f, innerRadius = w * 0.055f, color = Color.White.copy(alpha = 0.9f))
    }
}

@Composable
fun GlossyFireIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            cubicTo(w * 0.78f, h * 0.30f, w * 0.88f, h * 0.52f, w * 0.82f, h * 0.72f)
            cubicTo(w * 0.75f, h * 0.92f, w * 0.25f, h * 0.92f, w * 0.18f, h * 0.72f)
            cubicTo(w * 0.12f, h * 0.52f, w * 0.28f, h * 0.34f, w * 0.34f, h * 0.26f)
            cubicTo(w * 0.36f, h * 0.38f, w * 0.42f, h * 0.36f, w * 0.50f, h * 0.06f)
            close()
        }
        drawPath(
            outer,
            brush = Brush.verticalGradient(
                listOf(Color(0xFFFFB703), Color(0xFFFF5E00), Color(0xFFE62100))
            )
        )
        val inner = Path().apply {
            moveTo(w * 0.50f, h * 0.36f)
            cubicTo(w * 0.66f, h * 0.54f, w * 0.70f, h * 0.68f, w * 0.65f, h * 0.80f)
            cubicTo(w * 0.58f, h * 0.90f, w * 0.42f, h * 0.90f, w * 0.35f, h * 0.80f)
            cubicTo(w * 0.30f, h * 0.68f, w * 0.36f, h * 0.54f, w * 0.50f, h * 0.36f)
            close()
        }
        drawPath(
            inner,
            brush = Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFCA28), Color(0xFFFF7A00)))
        )
    }
}

@Composable
fun GlossyLightbulbIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Glow rays
        val rayColor = Color(0xFFFFB900)
        val rayAngles = listOf(-145f, -115f, -90f, -65f, -35f)
        rayAngles.forEach { deg ->
            rotate(degrees = deg + 90f, pivot = Offset(w * 0.50f, h * 0.38f)) {
                drawLine(
                    color = rayColor,
                    start = Offset(w * 0.50f, h * 0.04f),
                    end = Offset(w * 0.50f, h * 0.13f),
                    strokeWidth = w * 0.06f,
                    cap = StrokeCap.Round
                )
            }
        }
        // Bulb glass
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFDE7), Color(0xFFFFE033), Color(0xFFFF9800)),
                center = Offset(w * 0.44f, h * 0.32f),
                radius = w * 0.34f
            ),
            radius = w * 0.27f,
            center = Offset(w * 0.50f, h * 0.39f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFCA28), Color(0xFFF59E0B))),
            topLeft = Offset(w * 0.37f, h * 0.57f),
            size = Size(w * 0.26f, h * 0.17f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Metallic base
        drawRoundRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(w * 0.38f, h * 0.72f),
            size = Size(w * 0.24f, h * 0.15f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(w * 0.40f, h * 0.77f),
            end = Offset(w * 0.60f, h * 0.77f),
            strokeWidth = h * 0.03f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF475569),
            start = Offset(w * 0.43f, h * 0.89f),
            end = Offset(w * 0.57f, h * 0.89f),
            strokeWidth = h * 0.05f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun GlossySpinWheelIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val rect = Rect(c.x - r * 0.92f, c.y - r * 0.92f, c.x + r * 0.92f, c.y + r * 0.92f)
        val slices = listOf(
            Color(0xFF16B86A), Color(0xFFB9F6CA),
            Color(0xFF009B4D), Color(0xFF69F0AE),
            Color(0xFF16B86A), Color(0xFFC8F7DC)
        )
        slices.forEachIndexed { idx, color ->
            drawArc(
                color = color,
                startAngle = idx * 60f,
                sweepAngle = 60f,
                useCenter = true,
                topLeft = rect.topLeft,
                size = rect.size
            )
        }
        drawCircle(
            color = Color(0xFF0D9252),
            radius = r * 0.92f,
            center = c,
            style = Stroke(width = r * 0.14f)
        )
        drawCircle(Color.White, radius = r * 0.24f, center = c)
        drawCircle(Color(0xFF0D9252), radius = r * 0.13f, center = c)
    }
}

@Composable
fun GlossyScratchTicketIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        rotate(degrees = -12f, pivot = Offset(w * 0.45f, h * 0.48f)) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF7C3AED))),
                topLeft = Offset(w * 0.14f, h * 0.18f),
                size = Size(w * 0.66f, h * 0.56f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(w * 0.22f, h * 0.26f),
                size = Size(w * 0.50f, h * 0.40f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = Stroke(width = w * 0.04f)
            )
            drawStar(Offset(w * 0.47f, h * 0.46f), outerRadius = w * 0.14f, innerRadius = w * 0.055f, color = Color.White)
        }
        // Small pointer hand accent
        drawCircle(Color.White, radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.74f))
        drawCircle(Color(0xFF1E293B), radius = w * 0.12f, center = Offset(w * 0.72f, h * 0.74f), style = Stroke(width = w * 0.04f))
        drawLine(
            color = Color(0xFF1E293B),
            start = Offset(w * 0.66f, h * 0.67f),
            end = Offset(w * 0.58f, h * 0.56f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(w * 0.66f, h * 0.67f),
            end = Offset(w * 0.58f, h * 0.56f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun GlossyGiftBoxIcon(
    boxColorStart: Color = Color(0xFFFF9800),
    boxColorEnd: Color = Color(0xFFFF6D00),
    ribbonColor: Color = Color(0xFFFFE57F),
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Bow loops
        val leftBow = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            cubicTo(w * 0.22f, h * 0.04f, w * 0.14f, h * 0.24f, w * 0.44f, h * 0.30f)
            close()
        }
        val rightBow = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            cubicTo(w * 0.78f, h * 0.04f, w * 0.86f, h * 0.24f, w * 0.56f, h * 0.30f)
            close()
        }
        drawPath(leftBow, color = ribbonColor)
        drawPath(rightBow, color = ribbonColor)
        // Box body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(boxColorStart, boxColorEnd)),
            topLeft = Offset(w * 0.18f, h * 0.42f),
            size = Size(w * 0.64f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // Lid
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(boxColorStart.copy(alpha = 0.95f), boxColorEnd)),
            topLeft = Offset(w * 0.12f, h * 0.28f),
            size = Size(w * 0.76f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        // Vertical ribbon
        drawRect(
            color = ribbonColor,
            topLeft = Offset(w * 0.44f, h * 0.28f),
            size = Size(w * 0.12f, h * 0.60f)
        )
        // Horizontal seam shadow
        drawRect(
            color = Color.Black.copy(alpha = 0.12f),
            topLeft = Offset(w * 0.18f, h * 0.44f),
            size = Size(w * 0.64f, h * 0.04f)
        )
    }
}

@Composable
fun GlossyFriendsIcon(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val backGrad = Brush.verticalGradient(listOf(Color(0xFFFF7AA8), Color(0xFFE11D6D)))
        val frontGrad = Brush.verticalGradient(listOf(Color(0xFFFF5C93), Color(0xFFDB2777)))
        // Left person
        drawCircle(backGrad, radius = w * 0.11f, center = Offset(w * 0.26f, h * 0.36f))
        drawRoundRect(
            backGrad,
            topLeft = Offset(w * 0.10f, h * 0.49f),
            size = Size(w * 0.30f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        // Right person
        drawCircle(backGrad, radius = w * 0.11f, center = Offset(w * 0.74f, h * 0.36f))
        drawRoundRect(
            backGrad,
            topLeft = Offset(w * 0.60f, h * 0.49f),
            size = Size(w * 0.30f, h * 0.30f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        // Center foreground person
        drawCircle(frontGrad, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.30f))
        drawRoundRect(
            frontGrad,
            topLeft = Offset(w * 0.29f, h * 0.47f),
            size = Size(w * 0.42f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
    }
}

@Composable
fun GlossyMegaphoneIcon(size: Dp = 42.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Sound waves
        val waveColor = Color(0xFF087BFF)
        drawLine(waveColor, Offset(w * 0.80f, h * 0.24f), Offset(w * 0.92f, h * 0.16f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        drawLine(Color(0xFFFF7A18), Offset(w * 0.84f, h * 0.40f), Offset(w * 0.95f, h * 0.40f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
        drawLine(waveColor, Offset(w * 0.80f, h * 0.56f), Offset(w * 0.92f, h * 0.64f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)

        rotate(degrees = -16f, pivot = Offset(w * 0.46f, h * 0.48f)) {
            // Handle
            drawRoundRect(
                color = Color(0xFF64748B),
                topLeft = Offset(w * 0.24f, h * 0.52f),
                size = Size(w * 0.13f, h * 0.30f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )
            // White body cone
            val cone = Path().apply {
                moveTo(w * 0.18f, h * 0.40f)
                lineTo(w * 0.72f, h * 0.20f)
                lineTo(w * 0.72f, h * 0.68f)
                lineTo(w * 0.18f, h * 0.52f)
                close()
            }
            drawPath(
                cone,
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0)))
            )
            drawPath(
                cone,
                color = Color(0xFFCBD5E1),
                style = Stroke(width = w * 0.025f, join = StrokeJoin.Round)
            )
            // Red back cap
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFF3D5A), Color(0xFFD91E36))),
                topLeft = Offset(w * 0.10f, h * 0.36f),
                size = Size(w * 0.14f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            // Red mouth oval
            drawOval(
                color = Color(0xFFE11D48),
                topLeft = Offset(w * 0.64f, h * 0.20f),
                size = Size(w * 0.14f, h * 0.48f)
            )
            drawOval(
                color = Color(0xFF9F1239),
                topLeft = Offset(w * 0.67f, h * 0.26f),
                size = Size(w * 0.08f, h * 0.36f)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 5
    for (i in 0 until points * 2) {
        val angle = Math.toRadians((i * 36.0) - 90.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (kotlin.math.cos(angle) * r).toFloat()
        val y = center.y + (kotlin.math.sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
