package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.BlockedPulse
import com.example.game.BoardShapeGeometry
import com.example.game.FloatingCoinEvent
import com.example.game.GridCell
import com.example.game.MazeShape
import com.example.game.SnakeArrow
import com.example.ui.theme.LocalPlazaPalette
import com.example.ui.theme.PlazaColorPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.min

private data class GridMetrics(
    val cellPx: Float,
    val originX: Float,
    val originY: Float,
    val gridWidth: Float,
    val gridHeight: Float
) {
    val boardRect: Rect
        get() = Rect(originX, originY, originX + gridWidth, originY + gridHeight)
}

private const val DEFAULT_FIT_ZOOM = 0.94f
private const val MIN_ZOOM = 0.62f

private fun maxZoomForGrid(rows: Int, cols: Int): Float {
    val dim = maxOf(rows, cols)
    return (dim * 0.135f).coerceIn(3.2f, 16.0f)
}

private fun doubleTapZoomForGrid(rows: Int, cols: Int): Float {
    val dim = maxOf(rows, cols)
    return when {
        dim <= 24 -> 1.85f
        dim <= 46 -> 2.6f
        dim <= 75 -> 4.0f
        else -> 6.0f
    }
}

/**
 * Shared arrow launch motion timing (~40% slower than previous speed with true ease-in-out)
 * so canvas rendering and ViewModel puzzle-completion logic remain perfectly synchronized.
 */
object ArrowMotionSpec {
    val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    fun computeExitCells(arrow: SnakeArrow, rows: Int, cols: Int): Float {
        val cellsToBorder = when (arrow.headDirection) {
            com.example.game.ArrowDirection.UP -> arrow.head.row + 1
            com.example.game.ArrowDirection.DOWN -> rows - arrow.head.row
            com.example.game.ArrowDirection.LEFT -> arrow.head.col + 1
            com.example.game.ArrowDirection.RIGHT -> cols - arrow.head.col
        }.coerceAtLeast(1)
        return (cellsToBorder + arrow.cells.size + 2).toFloat()
    }

    fun computeLaunchDurationMs(arrow: SnakeArrow, rows: Int, cols: Int): Int {
        val exitCells = computeExitCells(arrow, rows, cols)
        // ~65ms per cell (~10% faster than prior 72ms/cell) while preserving smooth ease-in-out glide
        return (exitCells * 65f).toInt().coerceIn(400, 1070)
    }
}

@Composable
fun SnakeArrowMazeBoard(
    rows: Int,
    cols: Int,
    shape: MazeShape,
    maskCells: List<GridCell>,
    arrows: List<SnakeArrow>,
    layerGenerationId: Long,
    showGridGuides: Boolean,
    hintArrowId: Long?,
    blockedPulse: BlockedPulse?,
    floatingCoins: List<FloatingCoinEvent>,
    onArrowTap: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlazaPalette.current
    val scope = rememberCoroutineScope()
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val maxZoom = remember(rows, cols) { maxZoomForGrid(rows, cols) }
    val doubleTapZoom = remember(rows, cols) { doubleTapZoomForGrid(rows, cols) }
    val zoomScaleAnim = remember(layerGenerationId) { Animatable(DEFAULT_FIT_ZOOM) }
    val panXAnim = remember(layerGenerationId) { Animatable(0f) }
    val panYAnim = remember(layerGenerationId) { Animatable(0f) }

    // Smooth board entrance scale & fade on new level / new shape / new layer
    val boardEntrance = remember(layerGenerationId) { Animatable(0.86f) }
    val boardAlpha = remember(layerGenerationId) { Animatable(0f) }
    LaunchedEffect(layerGenerationId) {
        launch { boardAlpha.animateTo(1f, tween(320)) }
        boardEntrance.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    // Per-arrow smooth ease-in-out slither-out animation (~40% slower, natural motion)
    val launchProgressMap = remember(layerGenerationId) { mutableStateMapOf<Long, Float>() }
    arrows.forEach { arrow ->
        if (arrow.isLaunching) {
            LaunchedEffect(arrow.id, arrow.isLaunching) {
                val exitCells = ArrowMotionSpec.computeExitCells(arrow, rows, cols)
                val smoothDurationMs = ArrowMotionSpec.computeLaunchDurationMs(arrow, rows, cols)
                val anim = Animatable(0f)
                anim.animateTo(
                    targetValue = exitCells,
                    animationSpec = tween(
                        durationMillis = smoothDurationMs,
                        easing = ArrowMotionSpec.EaseInOut
                    )
                ) {
                    launchProgressMap[arrow.id] = value
                }
            }
        }
    }

    // Blocked recoil & red flash animation (smooth, tactile rebound)
    val blockedSlideAnim = remember { Animatable(0f) }
    val blockedFlashAnim = remember { Animatable(0f) }
    var activeBlockedId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(blockedPulse?.nonce) {
        if (blockedPulse != null) {
            activeBlockedId = blockedPulse.arrowId
            launch {
                blockedFlashAnim.snapTo(1f)
                delay(180)
                blockedFlashAnim.animateTo(0f, tween(280))
            }
            blockedSlideAnim.snapTo(0f)
            blockedSlideAnim.animateTo(blockedPulse.bumpCells, tween(110))
            blockedSlideAnim.animateTo(-0.08f, tween(90))
            blockedSlideAnim.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
            if (blockedFlashAnim.value <= 0.01f) {
                activeBlockedId = null
            }
        }
    }

    // Pulsing hint glow
    val infinite = rememberInfiniteTransition(label = "hintGlow")
    val hintPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(580),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hintPulse"
    )

    val latestArrows by rememberUpdatedState(arrows)
    val latestOnTap by rememberUpdatedState(onArrowTap)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { canvasSize = it }
            .testTag("snake_maze_canvas")
            .pointerInput(rows, cols, layerGenerationId) {
                // Smooth pinch zoom-in / zoom-out AND smooth single-finger pan/swipe left-right-up-down at ANY zoom level
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (zoomScaleAnim.value * zoom).coerceIn(MIN_ZOOM, maxZoom)
                    val panFactor = if (newScale > 1.0f) 0.50f else 0.35f
                    val maxPanX = (canvasSize.width * panFactor) * newScale.coerceAtLeast(0.85f)
                    val maxPanY = (canvasSize.height * panFactor) * newScale.coerceAtLeast(0.85f)
                    val targetX = (panXAnim.value + pan.x).coerceIn(-maxPanX, maxPanX)
                    val targetY = (panYAnim.value + pan.y).coerceIn(-maxPanY, maxPanY)
                    scope.launch {
                        zoomScaleAnim.snapTo(newScale)
                        panXAnim.snapTo(targetX)
                        panYAnim.snapTo(targetY)
                    }
                }
            }
            .pointerInput(rows, cols, layerGenerationId) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        scope.launch {
                            val springSpec = spring<Float>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                            if (zoomScaleAnim.value > DEFAULT_FIT_ZOOM * 1.25f) {
                                launch { zoomScaleAnim.animateTo(DEFAULT_FIT_ZOOM, springSpec) }
                                launch { panXAnim.animateTo(0f, springSpec) }
                                launch { panYAnim.animateTo(0f, springSpec) }
                            } else {
                                val targetScale = doubleTapZoom.coerceAtMost(maxZoom)
                                val cx = canvasSize.width / 2f
                                val cy = canvasSize.height / 2f
                                val maxPanX = (canvasSize.width * 0.50f) * targetScale
                                val maxPanY = (canvasSize.height * 0.50f) * targetScale
                                val focusPanX = ((cx - tapOffset.x) * (targetScale - 1f)).coerceIn(-maxPanX, maxPanX)
                                val focusPanY = ((cy - tapOffset.y) * (targetScale - 1f)).coerceIn(-maxPanY, maxPanY)
                                launch { zoomScaleAnim.animateTo(targetScale, springSpec) }
                                launch { panXAnim.animateTo(focusPanX, springSpec) }
                                launch { panYAnim.animateTo(focusPanY, springSpec) }
                            }
                        }
                    },
                    onTap = { tapOffset ->
                        if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                        val cx = canvasSize.width / 2f
                        val cy = canvasSize.height / 2f
                        val effectiveScale = zoomScaleAnim.value * boardEntrance.value
                        val boardPt = Offset(
                            x = (tapOffset.x - cx - panXAnim.value) / effectiveScale + cx,
                            y = (tapOffset.y - cy - panYAnim.value) / effectiveScale + cy
                        )
                        val metrics = computeMetrics(
                            width = canvasSize.width.toFloat(),
                            height = canvasSize.height.toFloat(),
                            rows = rows,
                            cols = cols
                        )
                        val hitArrow = findTappedArrow(
                            tapPt = boardPt,
                            arrows = latestArrows,
                            metrics = metrics
                        )
                        if (hitArrow != null) {
                            latestOnTap(hitArrow.id)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = boardEntrance.value * zoomScaleAnim.value
                    scaleY = boardEntrance.value * zoomScaleAnim.value
                    translationX = panXAnim.value
                    translationY = panYAnim.value
                    alpha = boardAlpha.value
                }
        ) {
            val metrics = computeMetrics(size.width, size.height, rows, cols)
            val boardRect = metrics.boardRect
            val shapePath = BoardShapeGeometry.buildShapePath(shape, boardRect)

            // 1. Soft shaped drop shadow beneath the dynamic board
            translate(left = 0f, top = 7.dp.toPx()) {
                drawPath(
                    path = shapePath,
                    color = Color.Black.copy(alpha = 0.22f)
                )
            }

            // 2. Theme-reactive shaped board fill matching the player's selected Settings & Themes palette
            val boardTopColor = palette.bgColor
            val boardBottomColor = if (palette.option.isDark) palette.surfaceCard else palette.pillSurface
            val boardOuterBorder = if (palette.option.isDark) {
                palette.primaryBlue.copy(alpha = 0.78f)
            } else {
                palette.primaryBlue.copy(alpha = 0.48f)
            }
            val boardInnerBorder = if (palette.option.isDark) {
                palette.pillBorder.copy(alpha = 0.90f)
            } else {
                Color.White.copy(alpha = 0.88f)
            }

            drawPath(
                path = shapePath,
                brush = Brush.verticalGradient(
                    colors = listOf(boardTopColor, boardBottomColor),
                    startY = boardRect.top,
                    endY = boardRect.bottom
                )
            )

            // 3. Crisp themed outer & inner borders framing the exact puzzle shape
            drawPath(
                path = shapePath,
                color = palette.pillBorder,
                style = Stroke(width = 4.2.dp.toPx(), join = StrokeJoin.Round)
            )
            drawPath(
                path = shapePath,
                color = boardOuterBorder,
                style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round)
            )
            drawPath(
                path = shapePath,
                color = boardInnerBorder,
                style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
            )

            // High-contrast arrow ink color directly from the active theme palette (proportional scaling prevents overlap at any arrow count)
            val idleInkColor = palette.arrowStroke
            val strokePx = (metrics.cellPx * 0.175f).coerceIn(1.05f, 10.2f)

            val normalArrows = ArrayList<SnakeArrow>(arrows.size)
            val hintedArrows = ArrayList<SnakeArrow>(2)
            val launchingArrows = ArrayList<SnakeArrow>(8)
            for (arrow in arrows) {
                when {
                    arrow.isLaunching -> launchingArrows.add(arrow)
                    arrow.id == hintArrowId -> hintedArrows.add(arrow)
                    else -> normalArrows.add(arrow)
                }
            }

            // 4. Everything stationary (guides, dot grid, idle & hinted arrows) is strictly inside the shape path!
            clipPath(path = shapePath) {
                if (showGridGuides && rows <= 65 && cols <= 65) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(7f, 7f), 0f)
                    for (r in 0 until rows) {
                        val y = metrics.originY + (r + 0.5f) * metrics.cellPx
                        drawLine(
                            color = palette.guideLineColor,
                            start = Offset(metrics.originX, y),
                            end = Offset(metrics.originX + cols * metrics.cellPx, y),
                            strokeWidth = (metrics.cellPx * 0.04f).coerceIn(0.6f, 2.2f),
                            pathEffect = dash
                        )
                    }
                    for (c in 0 until cols) {
                        val x = metrics.originX + (c + 0.5f) * metrics.cellPx
                        drawLine(
                            color = palette.guideLineColor,
                            start = Offset(x, metrics.originY),
                            end = Offset(x, metrics.originY + rows * metrics.cellPx),
                            strokeWidth = (metrics.cellPx * 0.04f).coerceIn(0.6f, 2.2f),
                            pathEffect = dash
                        )
                    }
                }

                // Theme-matched dot matrix strictly inside the shape (auto-hidden on very dense boards for crisp 60fps legibility)
                if (rows <= 44 && cols <= 44) {
                    val dotRadius = (metrics.cellPx * 0.085f).coerceIn(1.2f, 4.6f)
                    for (cell in maskCells) {
                        val pt = cellCenter(cell.row, cell.col, metrics)
                        drawCircle(
                            color = palette.dotColor,
                            radius = dotRadius,
                            center = pt
                        )
                    }
                }

                // Idle / blocked arrows
                for (arrow in normalArrows) {
                    val isBlocked = activeBlockedId == arrow.id && blockedFlashAnim.value > 0.01f
                    val slideCells = if (activeBlockedId == arrow.id) blockedSlideAnim.value else 0f
                    val strokeColor = if (isBlocked) {
                        lerpColor(idleInkColor, palette.arrowError, blockedFlashAnim.value)
                    } else {
                        idleInkColor
                    }

                    if (showGridGuides) {
                        drawArrowGuideRay(arrow, metrics, rows, cols, palette.guideLineColor)
                    }

                    drawSnakeArrow(
                        arrow = arrow,
                        metrics = metrics,
                        rows = rows,
                        cols = cols,
                        slideCells = slideCells,
                        strokeWidth = strokePx,
                        color = strokeColor,
                        glowColor = if (isBlocked) palette.arrowError.copy(alpha = 0.28f * blockedFlashAnim.value) else null,
                        glowMultiplier = 2.2f
                    )
                }

                // Hinted glowing electric-blue arrow
                for (arrow in hintedArrows) {
                    if (showGridGuides) {
                        drawArrowGuideRay(arrow, metrics, rows, cols, palette.primaryBlue.copy(alpha = 0.35f))
                    }
                    drawSnakeArrow(
                        arrow = arrow,
                        metrics = metrics,
                        rows = rows,
                        cols = cols,
                        slideCells = 0f,
                        strokeWidth = strokePx,
                        color = palette.arrowActive,
                        glowColor = palette.arrowActiveGlow,
                        glowMultiplier = 2.55f * hintPulse
                    )
                }
            }

            // 5. Launching arrows preserve their exact original arrow color & stroke (zero blue click/selection glow)
            for (arrow in launchingArrows) {
                val slideCells = launchProgressMap[arrow.id] ?: 0f
                drawSnakeArrow(
                    arrow = arrow,
                    metrics = metrics,
                    rows = rows,
                    cols = cols,
                    slideCells = slideCells,
                    strokeWidth = strokePx,
                    color = idleInkColor,
                    glowColor = null,
                    glowMultiplier = 1f
                )
            }
        }

        // Floating layer-clear coin popups
        floatingCoins.forEach { coinEvent ->
            key(coinEvent.id) {
                FloatingCoinBanner(event = coinEvent, palette = palette)
            }
        }

        // Compact floating zoom controls (bottom-right) so players can easily inspect & tap every arrow on large boards
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 4.dp)
                .shadow(6.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.22f))
                .clip(CircleShape)
                .background(palette.surfaceCard.copy(alpha = 0.92f))
                .border(1.dp, palette.pillBorder, CircleShape)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable {
                        scope.launch {
                            val next = (zoomScaleAnim.value / 1.35f).coerceIn(MIN_ZOOM, maxZoom)
                            zoomScaleAnim.animateTo(next, tween(180))
                            if (next <= DEFAULT_FIT_ZOOM + 0.04f) {
                                launch { panXAnim.animateTo(0f, tween(180)) }
                                launch { panYAnim.animateTo(0f, tween(180)) }
                            }
                        }
                    }
                    .testTag("board_zoom_out_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Zoom out board",
                    tint = palette.primaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable {
                        scope.launch {
                            launch { zoomScaleAnim.animateTo(DEFAULT_FIT_ZOOM, tween(200)) }
                            launch { panXAnim.animateTo(0f, tween(200)) }
                            launch { panYAnim.animateTo(0f, tween(200)) }
                        }
                    }
                    .testTag("board_zoom_fit_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitScreen,
                    contentDescription = "Fit board to screen",
                    tint = palette.primaryBlue,
                    modifier = Modifier.size(17.dp)
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable {
                        scope.launch {
                            val next = (zoomScaleAnim.value * 1.35f).coerceIn(MIN_ZOOM, maxZoom)
                            zoomScaleAnim.animateTo(next, tween(180))
                        }
                    }
                    .testTag("board_zoom_in_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Zoom in board",
                    tint = palette.primaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Miniature shaped board preview used on the Level Complete celebration card.
 */
@Composable
fun MiniMazePreviewCanvas(
    rows: Int,
    cols: Int,
    shape: MazeShape,
    arrows: List<SnakeArrow>,
    strokeColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlazaPalette.current
    Canvas(modifier = modifier) {
        if (arrows.isEmpty() || rows <= 0 || cols <= 0) return@Canvas
        val metrics = computeMetrics(size.width, size.height, rows, cols, paddingFraction = 0.04f)
        val shapePath = BoardShapeGeometry.buildShapePath(shape, metrics.boardRect)

        drawPath(
            path = shapePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.bgColor,
                    if (palette.option.isDark) palette.surfaceCard else palette.pillSurface
                ),
                startY = metrics.boardRect.top,
                endY = metrics.boardRect.bottom
            )
        )
        drawPath(
            path = shapePath,
            color = palette.primaryBlue.copy(alpha = if (palette.option.isDark) 0.72f else 0.45f),
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )

        val strokePx = (metrics.cellPx * 0.175f).coerceIn(1.8f, 5.4f)
        clipPath(path = shapePath) {
            arrows.forEach { arrow ->
                drawSnakeArrow(
                    arrow = arrow,
                    metrics = metrics,
                    rows = rows,
                    cols = cols,
                    slideCells = 0f,
                    strokeWidth = strokePx,
                    color = strokeColor,
                    glowColor = null,
                    glowMultiplier = 1f
                )
            }
        }
    }
}

private fun DrawScope.drawArrowGuideRay(
    arrow: SnakeArrow,
    metrics: GridMetrics,
    rows: Int,
    cols: Int,
    color: Color
) {
    val start = cellCenter(arrow.head.row, arrow.head.col, metrics)
    val maxSteps = maxOf(rows, cols)
    val endRow = (arrow.head.row + arrow.headDirection.dRow * maxSteps).coerceIn(0, rows - 1)
    val endCol = (arrow.head.col + arrow.headDirection.dCol * maxSteps).coerceIn(0, cols - 1)
    val end = cellCenter(endRow, endCol, metrics)
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = 1.6f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    )
}

private fun DrawScope.drawSnakeArrow(
    arrow: SnakeArrow,
    metrics: GridMetrics,
    rows: Int,
    cols: Int,
    slideCells: Float,
    strokeWidth: Float,
    color: Color,
    glowColor: Color?,
    glowMultiplier: Float
) {
    if (arrow.cells.size < 2) return

    val rail = buildExtendedRail(arrow, rows, cols)
    val snakeLen = (arrow.cells.size - 1).toFloat()
    val startDist = slideCells.coerceAtLeast(0f)
    val endDist = (slideCells + snakeLen).coerceAtLeast(startDist + 0.15f)

    val gridPts = slicePolyline(rail, startDist, endDist)
    if (gridPts.size < 2) return

    val pxPts = gridPts.map { (gx, gy) ->
        Offset(
            x = metrics.originX + (gx + 0.5f) * metrics.cellPx,
            y = metrics.originY + (gy + 0.5f) * metrics.cellPx
        )
    }

    val tipBase = pxPts.last()
    val prevBeforeTip = pxPts[pxPts.lastIndex - 1]
    val rawDx = tipBase.x - prevBeforeTip.x
    val rawDy = tipBase.y - prevBeforeTip.y
    val rawLen = hypot(rawDx, rawDy)
    val (tx, ty) = if (rawLen > 0.01f) {
        (rawDx / rawLen) to (rawDy / rawLen)
    } else {
        arrow.headDirection.dCol.toFloat() to arrow.headDirection.dRow.toFloat()
    }

    val headLength = (metrics.cellPx * 0.38f).coerceIn(2.2f, 20f)
    val headHalfWidth = (metrics.cellPx * 0.255f).coerceIn(1.5f, 15f)

    val tipApex = Offset(
        x = tipBase.x + tx * (headLength * 0.48f),
        y = tipBase.y + ty * (headLength * 0.48f)
    )
    val strokeEnd = Offset(
        x = tipApex.x - tx * (headLength * 0.72f),
        y = tipApex.y - ty * (headLength * 0.72f)
    )

    val trimmedPts = pxPts.toMutableList()
    if (rawLen > headLength * 0.35f) {
        trimmedPts[trimmedPts.lastIndex] = strokeEnd
    }

    val bodyPath = buildRoundedPolylinePath(
        points = trimmedPts,
        cornerRadius = if (metrics.cellPx >= 5f) metrics.cellPx * 0.24f else 0f
    )

    val headPath = Path().apply {
        val baseCenter = Offset(
            x = tipApex.x - tx * headLength,
            y = tipApex.y - ty * headLength
        )
        val px = -ty
        val py = tx
        moveTo(tipApex.x, tipApex.y)
        lineTo(baseCenter.x + px * headHalfWidth, baseCenter.y + py * headHalfWidth)
        lineTo(baseCenter.x - px * headHalfWidth, baseCenter.y - py * headHalfWidth)
        close()
    }

    if (glowColor != null) {
        drawPath(
            path = bodyPath,
            color = glowColor,
            style = Stroke(
                width = strokeWidth * glowMultiplier,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawPath(
            path = headPath,
            color = glowColor,
            style = Stroke(
                width = strokeWidth * (glowMultiplier * 0.45f),
                join = StrokeJoin.Round
            )
        )
    }

    drawPath(
        path = bodyPath,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    drawPath(path = headPath, color = color)
}

private fun buildExtendedRail(
    arrow: SnakeArrow,
    rows: Int,
    cols: Int
): List<Pair<Float, Float>> {
    val result = ArrayList<Pair<Float, Float>>(arrow.cells.size + 1)
    for (cell in arrow.cells) {
        result.add(cell.col.toFloat() to cell.row.toFloat())
    }
    val extraDist = (maxOf(rows, cols) + arrow.cells.size + 4).toFloat()
    val head = arrow.head
    result.add(
        (head.col + arrow.headDirection.dCol * extraDist) to
            (head.row + arrow.headDirection.dRow * extraDist)
    )
    return result
}

private fun slicePolyline(
    rail: List<Pair<Float, Float>>,
    startDist: Float,
    endDist: Float
): List<Pair<Float, Float>> {
    val out = ArrayList<Pair<Float, Float>>(rail.size + 2)
    var acc = 0f

    for (i in 0 until rail.lastIndex) {
        val (x0, y0) = rail[i]
        val (x1, y1) = rail[i + 1]
        val segLen = hypot(x1 - x0, y1 - y0)
        if (segLen < 1e-4f) continue

        val segStart = acc
        val segEnd = acc + segLen

        if (segEnd >= startDist && segStart <= endDist) {
            val localStart = ((startDist - segStart) / segLen).coerceIn(0f, 1f)
            val localEnd = ((endDist - segStart) / segLen).coerceIn(0f, 1f)

            val pStart = (x0 + (x1 - x0) * localStart) to (y0 + (y1 - y0) * localStart)
            val pEnd = (x0 + (x1 - x0) * localEnd) to (y0 + (y1 - y0) * localEnd)

            if (out.isEmpty()) {
                out.add(pStart)
            } else {
                val last = out.last()
                if (hypot(last.first - pStart.first, last.second - pStart.second) > 1e-3f) {
                    out.add(pStart)
                }
            }
            if (hypot(pEnd.first - pStart.first, pEnd.second - pStart.second) > 1e-3f) {
                out.add(pEnd)
            }
        }
        acc = segEnd
    }
    return out
}

private fun buildRoundedPolylinePath(
    points: List<Offset>,
    cornerRadius: Float
): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 2) {
        path.lineTo(points[1].x, points[1].y)
        return path
    }

    for (i in 1 until points.lastIndex) {
        val prev = points[i - 1]
        val curr = points[i]
        val next = points[i + 1]

        val d1x = curr.x - prev.x
        val d1y = curr.y - prev.y
        val len1 = hypot(d1x, d1y)

        val d2x = next.x - curr.x
        val d2y = next.y - curr.y
        val len2 = hypot(d2x, d2y)

        if (len1 < 1f || len2 < 1f) {
            path.lineTo(curr.x, curr.y)
            continue
        }

        val cross = kotlin.math.abs((d1x / len1) * (d2y / len2) - (d1y / len1) * (d2x / len2))
        if (cross < 0.05f) {
            path.lineTo(curr.x, curr.y)
            continue
        }

        val r = min(cornerRadius, min(len1, len2) * 0.45f)
        val before = Offset(curr.x - (d1x / len1) * r, curr.y - (d1y / len1) * r)
        val after = Offset(curr.x + (d2x / len2) * r, curr.y + (d2y / len2) * r)
        path.lineTo(before.x, before.y)
        path.quadraticTo(curr.x, curr.y, after.x, after.y)
    }

    path.lineTo(points.last().x, points.last().y)
    return path
}

private fun computeMetrics(
    width: Float,
    height: Float,
    rows: Int,
    cols: Int,
    paddingFraction: Float = 0.04f
): GridMetrics {
    val padX = width * paddingFraction
    val padY = height * paddingFraction
    val availW = (width - padX * 2f).coerceAtLeast(1f)
    val availH = (height - padY * 2f).coerceAtLeast(1f)
    val squareSize = min(availW, availH)
    val cellPx = squareSize / maxOf(rows, cols).coerceAtLeast(1)
    val gridW = cellPx * cols
    val gridH = cellPx * rows
    return GridMetrics(
        cellPx = cellPx,
        originX = (width - gridW) / 2f,
        originY = (height - gridH) / 2f,
        gridWidth = gridW,
        gridHeight = gridH
    )
}

private fun cellCenter(row: Int, col: Int, metrics: GridMetrics): Offset = Offset(
    x = metrics.originX + (col + 0.5f) * metrics.cellPx,
    y = metrics.originY + (row + 0.5f) * metrics.cellPx
)

private fun findTappedArrow(
    tapPt: Offset,
    arrows: List<SnakeArrow>,
    metrics: GridMetrics
): SnakeArrow? {
    val tapCol = (tapPt.x - metrics.originX) / metrics.cellPx - 0.5f
    val tapRow = (tapPt.y - metrics.originY) / metrics.cellPx - 0.5f
    val maxHitDist = metrics.cellPx * 0.65f
    var bestArrow: SnakeArrow? = null
    var bestDist = maxHitDist

    for (arrow in arrows) {
        if (arrow.isLaunching || arrow.cells.size < 2) continue
        // Fast cell-space bounding reject keeps tap lookup instantaneous even at 5,050+ arrows
        var minR = arrow.cells[0].row
        var maxR = minR
        var minC = arrow.cells[0].col
        var maxC = minC
        for (i in 1 until arrow.cells.size) {
            val c = arrow.cells[i]
            if (c.row < minR) minR = c.row else if (c.row > maxR) maxR = c.row
            if (c.col < minC) minC = c.col else if (c.col > maxC) maxC = c.col
        }
        if (tapRow < minR - 1.1f || tapRow > maxR + 1.1f || tapCol < minC - 1.1f || tapCol > maxC + 1.1f) continue

        for (i in 0 until arrow.cells.lastIndex) {
            val a = cellCenter(arrow.cells[i].row, arrow.cells[i].col, metrics)
            val b = cellCenter(arrow.cells[i + 1].row, arrow.cells[i + 1].col, metrics)
            val dist = pointToSegmentDistance(tapPt, a, b)
            if (dist < bestDist) {
                bestDist = dist
                bestArrow = arrow
            }
        }
        val headPt = cellCenter(arrow.head.row, arrow.head.col, metrics)
        val tipPt = Offset(
            headPt.x + arrow.headDirection.dCol * metrics.cellPx * 0.35f,
            headPt.y + arrow.headDirection.dRow * metrics.cellPx * 0.35f
        )
        val tipDist = pointToSegmentDistance(tapPt, headPt, tipPt)
        if (tipDist < bestDist) {
            bestDist = tipDist
            bestArrow = arrow
        }
    }
    return bestArrow
}

private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    return hypot(p.x - projX, p.y - projY)
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * clamped,
        green = a.green + (b.green - a.green) * clamped,
        blue = a.blue + (b.blue - a.blue) * clamped,
        alpha = a.alpha + (b.alpha - a.alpha) * clamped
    )
}

@Composable
private fun FloatingCoinBanner(
    event: FloatingCoinEvent,
    palette: PlazaColorPalette
) {
    val riseAnim = remember { Animatable(24f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(event.id) {
        launch { alphaAnim.animateTo(1f, tween(170)) }
        riseAnim.animateTo(-36f, tween(800))
        alphaAnim.animateTo(0f, tween(210))
    }

    Row(
        modifier = Modifier
            .offset(y = riseAnim.value.dp)
            .graphicsLayer { alpha = alphaAnim.value }
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(palette.surfaceCard)
            .border(2.dp, palette.coinGold, CircleShape)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            tint = palette.coinGold,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = event.label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.coinGold
        )
    }
}
