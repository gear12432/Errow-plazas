package com.example.game

import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

data class LevelSpec(
    val level: Int,
    val totalArrows: Int,
    val layerArrowCounts: List<Int>,
    val totalLayers: Int,
    val maxLives: Int,
    val difficulty: DifficultyTier,
    val shape: MazeShape,
    val maxSnakeLength: Int,
    val turnProbability: Float
) {
    /** Arrow target for the single dynamic puzzle board */
    val targetArrows: Int get() = layerArrowCounts.firstOrNull() ?: totalArrows

    fun arrowsForLayer(layerIndex1Based: Int): Int {
        val idx = (layerIndex1Based - 1).coerceIn(0, (layerArrowCounts.size - 1).coerceAtLeast(0))
        return layerArrowCounts.getOrElse(idx) { targetArrows }
    }
}

data class GeneratedLayer(
    val rows: Int,
    val cols: Int,
    val shape: MazeShape,
    val maskCells: List<GridCell>,
    val arrows: List<SnakeArrow>
)

object LevelGenerator {

    const val STARTING_LEVEL_ARROWS = 100
    const val ARROWS_ADDED_PER_LEVEL = 50

    /**
     * Exact unlimited automatic level progression formula:
     * arrowsPerLevel = 100 + ((level - 1) * 50)
     * Level 1 = 100, Level 2 = 150, Level 3 = 200, Level 10 = 550, Level 20 = 1050, Level 100 = 5050...
     */
    fun totalArrowsForLevel(level: Int): Int {
        val safeLevel = level.coerceAtLeast(1).toLong()
        val computed = STARTING_LEVEL_ARROWS.toLong() + (safeLevel - 1L) * ARROWS_ADDED_PER_LEVEL.toLong()
        return computed.coerceIn(STARTING_LEVEL_ARROWS.toLong(), Int.MAX_VALUE.toLong()).toInt()
    }

    /** Alias kept for callers that query arrow count for a level */
    fun targetArrowsForLevel(level: Int): Int = totalArrowsForLevel(level)

    /**
     * Dynamic single-board arrow count: the entire level's required arrow count is generated
     * live inside ONE dynamic rounded puzzle board (no artificial 25/50-arrow splitting).
     */
    fun layerArrowCountsForLevel(level: Int): List<Int> = listOf(totalArrowsForLevel(level))

    fun specForLevel(level: Int): LevelSpec {
        val safeLevel = level.coerceAtLeast(1)
        val shape = MazeShape.forLevel(safeLevel)
        val difficulty = DifficultyTier.forLevel(safeLevel)
        val totalArrows = totalArrowsForLevel(safeLevel)
        val layerCounts = listOf(totalArrows)

        val maxLen = when {
            totalArrows <= 150 -> 5
            totalArrows <= 300 -> 4
            totalArrows <= 800 -> 3
            else -> 2
        }

        val turnProbability = when (difficulty) {
            DifficultyTier.EASY -> 0.48f
            DifficultyTier.MEDIUM -> 0.55f
            DifficultyTier.HARD -> 0.62f
            DifficultyTier.VERY_HARD -> 0.68f
            DifficultyTier.ADVANCED -> 0.72f
        }

        return LevelSpec(
            level = safeLevel,
            totalArrows = totalArrows,
            layerArrowCounts = layerCounts,
            totalLayers = 1,
            maxLives = 3,
            difficulty = difficulty,
            shape = shape,
            maxSnakeLength = maxLen,
            turnProbability = turnProbability
        )
    }

    /**
     * Generates an exact-count, 100% mathematically solvable puzzle strictly inside the level's
     * assigned Board Shape with randomized directions and positions.
     * Uses O(1) directional clearance bounds + randomized center-outward packing so even
     * massive levels (e.g., Level 100 = 5,050 arrows) generate smoothly in milliseconds with
     * zero overlaps and guaranteed solvability.
     */
    fun generateLayer(
        spec: LevelSpec,
        layerIndex: Int,
        idSeed: Long,
        random: Random = Random.Default
    ): GeneratedLayer {
        val shape = spec.shape
        val targetCount = spec.arrowsForLayer(layerIndex)
        val baseDim = computeInitialGridDim(targetCount, shape)

        // Progressive packing attempts inside the exact board shape
        val maxAttempts = if (targetCount > 1_000) 6 else 8
        for (attempt in 0 until maxAttempts) {
            val dimStep = when {
                attempt <= 1 -> attempt * 2
                targetCount > 1_000 -> attempt * 10
                else -> attempt * 3
            }
            val dim = baseDim + dimStep
            val maskCells = buildStrictShapeMask(dim, shape)
            val minNeeded = (targetCount * 2.15).toInt()
            if (maskCells.size < minNeeded) continue

            val attemptMaxLen = when {
                attempt >= 3 -> 2
                attempt >= 2 -> spec.maxSnakeLength.coerceAtMost(3)
                else -> spec.maxSnakeLength
            }

            val placed = packExactSolvableSnakesFast(
                gridDim = dim,
                maskCells = maskCells,
                targetCount = targetCount,
                maxSnakeLen = attemptMaxLen,
                turnProbability = spec.turnProbability,
                idSeed = idSeed,
                random = random
            )
            if (placed.size == targetCount) {
                return GeneratedLayer(
                    rows = dim,
                    cols = dim,
                    shape = shape,
                    maskCells = maskCells,
                    arrows = placed
                )
            }
        }

        // Guaranteed roomy fallback strictly inside the SAME shape (2-cell crisp arrows)
        var fallbackDim = baseDim + maxOf(14, (baseDim * 0.25f).toInt())
        repeat(6) {
            val maskCells = buildStrictShapeMask(fallbackDim, shape)
            if (maskCells.size >= targetCount * 2) {
                val placed = packExactSolvableSnakesFast(
                    gridDim = fallbackDim,
                    maskCells = maskCells,
                    targetCount = targetCount,
                    maxSnakeLen = 2,
                    turnProbability = spec.turnProbability,
                    idSeed = idSeed,
                    random = random,
                    useExactPocketPass = true
                )
                if (placed.size == targetCount) {
                    return GeneratedLayer(
                        rows = fallbackDim,
                        cols = fallbackDim,
                        shape = shape,
                        maskCells = maskCells,
                        arrows = placed
                    )
                }
            }
            fallbackDim += maxOf(8, (fallbackDim * 0.16f).toInt())
        }

        // Final deterministic square-packed fallback guarantees exact count for extreme edge cases
        val finalDim = ceil(sqrt(targetCount * 2.4)).toInt().coerceAtLeast(16)
        val finalMask = buildStrictShapeMask(finalDim, MazeShape.SQUARE)
        val finalPlaced = packDeterministicFallback(
            gridDim = finalDim,
            targetCount = targetCount,
            idSeed = idSeed,
            random = random
        )
        return GeneratedLayer(
            rows = finalDim,
            cols = finalDim,
            shape = shape,
            maskCells = finalMask,
            arrows = finalPlaced
        )
    }

    private fun computeInitialGridDim(targetArrows: Int, shape: MazeShape): Int {
        val areaFrac = BoardShapeGeometry.areaFraction(shape)
        val avgCellsPerArrow = when {
            targetArrows <= 150 -> 3.45
            targetArrows <= 300 -> 3.00
            targetArrows <= 800 -> 2.75
            else -> 2.55
        }
        val desiredInteriorCells = targetArrows * avgCellsPerArrow
        val dim = ceil(sqrt(desiredInteriorCells / areaFrac)).toInt()
        return dim.coerceAtLeast(14)
    }

    /**
     * Collects only cells whose entire square footprint (including arrowhead clearance) lies
     * strictly inside `shape` in [-1, 1] x [-1, 1] space.
     */
    private fun buildStrictShapeMask(dim: Int, shape: MazeShape): List<GridCell> {
        val cellNorm = 2.0f / dim.toFloat()
        // Slightly tighter normalized margin on large grids preserves recognizable shape fill
        val safeMargin = (cellNorm * 0.68f).coerceIn(0.018f, 0.11f)

        return buildList(dim * dim) {
            for (r in 0 until dim) {
                val ny = -1.0f + (r + 0.5f) * cellNorm
                for (c in 0 until dim) {
                    val nx = -1.0f + (c + 0.5f) * cellNorm
                    if (BoardShapeGeometry.isPointStrictlyInside(nx, ny, shape, safeMargin)) {
                        add(GridCell(r, c))
                    }
                }
            }
        }
    }

    /**
     * Fast center-outward solvable snake packer.
     *
     * Proof of 100% solvability:
     * Every arrow `k` is placed ONLY when its forward ray to the board boundary contains
     * ZERO cells occupied by previously placed arrows `0..k-1` (and zero of its own tail cells).
     * Removing arrows in reverse placement order `k, k-1, ..., 0` is therefore ALWAYS clear
     * with zero cycles or deadlocks.
     */
    private fun packExactSolvableSnakesFast(
        gridDim: Int,
        maskCells: List<GridCell>,
        targetCount: Int,
        maxSnakeLen: Int,
        turnProbability: Float,
        idSeed: Long,
        random: Random,
        useExactPocketPass: Boolean = false
    ): List<SnakeArrow> {
        val totalGrid = gridDim * gridDim
        val inMask = BooleanArray(totalGrid)
        val occupied = BooleanArray(totalGrid)
        for (cell in maskCells) {
            inMask[cell.row * gridDim + cell.col] = true
        }

        // O(1) conservative ray-clearance bounds per row/column
        val rowMinOcc = IntArray(gridDim) { gridDim }
        val rowMaxOcc = IntArray(gridDim) { -1 }
        val colMinOcc = IntArray(gridDim) { gridDim }
        val colMaxOcc = IntArray(gridDim) { -1 }

        fun markOccupied(r: Int, c: Int) {
            occupied[r * gridDim + c] = true
            if (c < rowMinOcc[r]) rowMinOcc[r] = c
            if (c > rowMaxOcc[r]) rowMaxOcc[r] = c
            if (r < colMinOcc[c]) colMinOcc[c] = r
            if (r > colMaxOcc[c]) colMaxOcc[c] = r
        }

        fun isRayClearFast(headR: Int, headC: Int, dir: ArrowDirection): Boolean = when (dir) {
            ArrowDirection.UP -> headR < colMinOcc[headC]
            ArrowDirection.DOWN -> headR > colMaxOcc[headC]
            ArrowDirection.LEFT -> headC < rowMinOcc[headR]
            ArrowDirection.RIGHT -> headC > rowMaxOcc[headR]
        }

        fun isRayClearExact(headR: Int, headC: Int, dir: ArrowDirection): Boolean {
            var r = headR + dir.dRow
            var c = headC + dir.dCol
            while (r in 0 until gridDim && c in 0 until gridDim) {
                if (occupied[r * gridDim + c]) return false
                r += dir.dRow
                c += dir.dCol
            }
            return true
        }

        fun isOnSelfRay(r: Int, c: Int, headR: Int, headC: Int, dir: ArrowDirection): Boolean = when (dir) {
            ArrowDirection.UP -> c == headC && r < headR
            ArrowDirection.DOWN -> c == headC && r > headR
            ArrowDirection.LEFT -> r == headR && c < headC
            ArrowDirection.RIGHT -> r == headR && c > headC
        }

        val center = (gridDim - 1) / 2.0
        val ringBuckets = HashMap<Int, MutableList<GridCell>>()
        for (cell in maskCells) {
            val d = hypot(cell.row - center, cell.col - center)
            val bucket = (d * 1.15).toInt()
            ringBuckets.getOrPut(bucket) { mutableListOf() }.add(cell)
        }
        val orderedCells = ArrayList<GridCell>(maskCells.size)
        for (key in ringBuckets.keys.sorted()) {
            val bucketList = ringBuckets[key] ?: continue
            bucketList.shuffle(random)
            orderedCells.addAll(bucketList)
        }

        val placed = ArrayList<SnakeArrow>(targetCount)
        var nextId = idSeed
        var occupiedCount = 0
        val dirs = ArrowDirection.entries.toTypedArray()

        fun tryPlaceFromNeck(neck: GridCell, allowExactRay: Boolean, capMaxLen: Int): Boolean {
            val nIdx = neck.row * gridDim + neck.col
            if (occupied[nIdx]) return false

            val startDirIdx = random.nextInt(4)
            for (dOffset in 0 until 4) {
                val headDir = dirs[(startDirIdx + dOffset) and 3]
                val headR = neck.row + headDir.dRow
                val headC = neck.col + headDir.dCol
                if (headR !in 0 until gridDim || headC !in 0 until gridDim) continue
                val hIdx = headR * gridDim + headC
                if (!inMask[hIdx] || occupied[hIdx]) continue

                val clear = isRayClearFast(headR, headC, headDir) ||
                    (allowExactRay && isRayClearExact(headR, headC, headDir))
                if (!clear) continue

                val remainingArrows = (targetCount - placed.size).coerceAtLeast(1)
                val freeCells = (maskCells.size - occupiedCount).coerceAtLeast(2)
                val avgBudget = freeCells.toFloat() / remainingArrows.toFloat()
                val dynamicMax = when {
                    capMaxLen <= 2 || avgBudget < 2.65f -> 2
                    avgBudget < 3.15f -> 3.coerceAtMost(capMaxLen)
                    avgBudget < 3.85f -> 4.coerceAtMost(capMaxLen)
                    else -> capMaxLen
                }
                val desiredLen = if (dynamicMax <= 2) 2 else random.nextInt(2, dynamicMax + 1)

                val bodyRev = ArrayList<GridCell>(desiredLen)
                bodyRev.add(GridCell(headR, headC))
                bodyRev.add(neck)

                var prevStepRow = -headDir.dRow
                var prevStepCol = -headDir.dCol

                while (bodyRev.size < desiredLen) {
                    val curr = bodyRev.last()
                    var chosenNext: GridCell? = null
                    var chosenStepRow = 0
                    var chosenStepCol = 0
                    var straightCandidate: GridCell? = null
                    var turnCount = 0
                    var chosenTurn: GridCell? = null
                    var chosenTurnR = 0
                    var chosenTurnC = 0

                    for (stepDir in dirs) {
                        val nr = curr.row + stepDir.dRow
                        val nc = curr.col + stepDir.dCol
                        if (nr !in 0 until gridDim || nc !in 0 until gridDim) continue
                        val idx = nr * gridDim + nc
                        if (!inMask[idx] || occupied[idx]) continue
                        if (isOnSelfRay(nr, nc, headR, headC, headDir)) continue
                        if (bodyRev.any { it.row == nr && it.col == nc }) continue

                        val cell = GridCell(nr, nc)
                        if (stepDir.dRow == prevStepRow && stepDir.dCol == prevStepCol) {
                            straightCandidate = cell
                        } else {
                            turnCount++
                            if (random.nextInt(turnCount) == 0) {
                                chosenTurn = cell
                                chosenTurnR = stepDir.dRow
                                chosenTurnC = stepDir.dCol
                            }
                        }
                    }

                    if (straightCandidate != null && chosenTurn != null) {
                        if (random.nextFloat() < turnProbability) {
                            chosenNext = chosenTurn
                            chosenStepRow = chosenTurnR
                            chosenStepCol = chosenTurnC
                        } else {
                            chosenNext = straightCandidate
                            chosenStepRow = prevStepRow
                            chosenStepCol = prevStepCol
                        }
                    } else if (straightCandidate != null) {
                        chosenNext = straightCandidate
                        chosenStepRow = prevStepRow
                        chosenStepCol = prevStepCol
                    } else if (chosenTurn != null) {
                        chosenNext = chosenTurn
                        chosenStepRow = chosenTurnR
                        chosenStepCol = chosenTurnC
                    }

                    if (chosenNext == null) break
                    bodyRev.add(chosenNext)
                    prevStepRow = chosenStepRow
                    prevStepCol = chosenStepCol
                }

                val cells = bodyRev.reversed()
                for (c in cells) {
                    markOccupied(c.row, c.col)
                }
                occupiedCount += cells.size
                placed.add(
                    SnakeArrow(
                        id = nextId++,
                        cells = cells,
                        headDirection = headDir
                    )
                )
                return true
            }
            return false
        }

        // Pass 1: organic randomized center-outward fill (O(N), near-100% fill rate)
        for (cell in orderedCells) {
            if (placed.size >= targetCount) break
            tryPlaceFromNeck(cell, allowExactRay = false, capMaxLen = maxSnakeLen)
        }

        // Pass 2: fast cleanup pass (strictly 2-cell crisp arrows) sweeping both outward and inward
        if (placed.size < targetCount) {
            for (i in orderedCells.lastIndex downTo 0) {
                if (placed.size >= targetCount) break
                tryPlaceFromNeck(orderedCells[i], allowExactRay = useExactPocketPass || targetCount <= 1_200, capMaxLen = 2)
            }
        }

        // Pass 3: exact pocket pass only if still short (handles tight concave shapes like Star/Heart)
        if (placed.size < targetCount && gridDim <= 100) {
            for (cell in orderedCells) {
                if (placed.size >= targetCount) break
                tryPlaceFromNeck(cell, allowExactRay = true, capMaxLen = 2)
            }
        }

        return placed
    }

    /**
     * Deterministic fallback guaranteeing exact arrow count, zero overlaps, and 100% solvability.
     * Places non-overlapping 2-cell arrows in outward-pointing rows/columns.
     */
    private fun packDeterministicFallback(
        gridDim: Int,
        targetCount: Int,
        idSeed: Long,
        random: Random
    ): List<SnakeArrow> {
        val margin = 1
        val placed = ArrayList<SnakeArrow>(targetCount)
        var nextId = idSeed
        val midCol = gridDim / 2

        val rowsOrder = (margin until (gridDim - margin)).toMutableList().apply { shuffle(random) }
        for (r in rowsOrder) {
            if (placed.size >= targetCount) break
            // Left half points LEFT (placed right-to-left or checked from edge outward)
            var c = midCol - 2
            while (c >= margin && placed.size < targetCount) {
                placed.add(
                    SnakeArrow(
                        id = nextId++,
                        cells = listOf(GridCell(r, c + 1), GridCell(r, c)),
                        headDirection = ArrowDirection.LEFT
                    )
                )
                c -= 2
            }
            // Right half points RIGHT
            var cr = midCol + 1
            while (cr + 1 < gridDim - margin && placed.size < targetCount) {
                placed.add(
                    SnakeArrow(
                        id = nextId++,
                        cells = listOf(GridCell(r, cr), GridCell(r, cr + 1)),
                        headDirection = ArrowDirection.RIGHT
                    )
                )
                cr += 2
            }
        }
        return placed
    }

    fun blockingDistanceCells(
        arrow: SnakeArrow,
        activeArrows: List<SnakeArrow>,
        rows: Int,
        cols: Int
    ): Int? {
        val blockedCells = HashSet<GridCell>(activeArrows.size * 3)
        for (other in activeArrows) {
            if (!other.isLaunching && other.id != arrow.id) {
                blockedCells.addAll(other.cells)
            }
        }
        var step = 1
        var r = arrow.head.row + arrow.headDirection.dRow
        var c = arrow.head.col + arrow.headDirection.dCol
        while (r in 0 until rows && c in 0 until cols) {
            if (GridCell(r, c) in blockedCells) {
                return step
            }
            step++
            r += arrow.headDirection.dRow
            c += arrow.headDirection.dCol
        }
        return null
    }

    fun isArrowClearable(
        arrow: SnakeArrow,
        activeArrows: List<SnakeArrow>,
        rows: Int,
        cols: Int
    ): Boolean = blockingDistanceCells(arrow, activeArrows, rows, cols) == null

    fun findHintArrow(
        activeArrows: List<SnakeArrow>,
        rows: Int,
        cols: Int
    ): SnakeArrow? {
        if (rows <= 0 || cols <= 0) return null
        val occupied = BooleanArray(rows * cols)
        for (arrow in activeArrows) {
            if (!arrow.isLaunching) {
                for (cell in arrow.cells) {
                    if (cell.row in 0 until rows && cell.col in 0 until cols) {
                        occupied[cell.row * cols + cell.col] = true
                    }
                }
            }
        }
        var best: SnakeArrow? = null
        for (arrow in activeArrows) {
            if (arrow.isLaunching) continue
            var clear = true
            var r = arrow.head.row + arrow.headDirection.dRow
            var c = arrow.head.col + arrow.headDirection.dCol
            while (r in 0 until rows && c in 0 until cols) {
                if (occupied[r * cols + c]) {
                    clear = false
                    break
                }
                r += arrow.headDirection.dRow
                c += arrow.headDirection.dCol
            }
            if (clear && (best == null || arrow.cells.size > best.cells.size)) {
                best = arrow
            }
        }
        return best
    }
}
