package com.example.game

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt
import kotlin.random.Random

data class LevelSpec(
    val level: Int,
    val targetArrows: Int,
    val totalLayers: Int,
    val maxLives: Int,
    val difficulty: DifficultyTier,
    val shape: MazeShape,
    val maxSnakeLength: Int,
    val turnProbability: Float
)

data class GeneratedLayer(
    val rows: Int,
    val cols: Int,
    val shape: MazeShape,
    val maskCells: List<GridCell>,
    val arrows: List<SnakeArrow>
)

object LevelGenerator {

    /**
     * Progressive arrow count scaling:
     * Starts at 15 arrows on Level 1, adds +5 arrows every level through the full 11-shape cycle,
     * and scales smoothly up to dense Advanced levels while keeping mobile tap targets crisp.
     */
    fun targetArrowsForLevel(level: Int): Int {
        val safeLevel = level.coerceAtLeast(1)
        val linear = 15 + (safeLevel - 1) * 5
        return linear.coerceAtMost(75)
    }

    fun specForLevel(level: Int): LevelSpec {
        val safeLevel = level.coerceAtLeast(1)
        val shape = MazeShape.forLevel(safeLevel)
        val difficulty = DifficultyTier.forLevel(safeLevel)
        val targetArrows = targetArrowsForLevel(safeLevel)

        val totalLayers = when (difficulty) {
            DifficultyTier.EASY -> 2
            DifficultyTier.MEDIUM -> 2
            DifficultyTier.HARD -> 3
            DifficultyTier.VERY_HARD -> 3
            DifficultyTier.ADVANCED -> 3
        }

        val maxLen = when (difficulty) {
            DifficultyTier.EASY -> 6
            DifficultyTier.MEDIUM -> 7
            DifficultyTier.HARD -> 8
            DifficultyTier.VERY_HARD -> 9
            DifficultyTier.ADVANCED -> 10
        }

        val turnProbability = when (difficulty) {
            DifficultyTier.EASY -> 0.45f
            DifficultyTier.MEDIUM -> 0.54f
            DifficultyTier.HARD -> 0.62f
            DifficultyTier.VERY_HARD -> 0.68f
            DifficultyTier.ADVANCED -> 0.74f
        }

        return LevelSpec(
            level = safeLevel,
            targetArrows = targetArrows,
            totalLayers = totalLayers,
            maxLives = 3,
            difficulty = difficulty,
            shape = shape,
            maxSnakeLength = maxLen,
            turnProbability = turnProbability
        )
    }

    /**
     * Generates a 100% mathematically solvable winding snake-arrow puzzle strictly inside
     * the level's assigned Board Shape (Square, Circle, Semicircle, Triangle, Star, Heart,
     * Diamond, Pentagon, Hexagon, Speech Bubble, Octagon) with fresh random arrangements.
     */
    fun generateLayer(
        spec: LevelSpec,
        layerIndex: Int,
        idSeed: Long,
        random: Random = Random.Default
    ): GeneratedLayer {
        val shape = spec.shape
        val targetCount = spec.targetArrows
        val baseDim = computeInitialGridDim(targetCount, shape)

        // Attempt clean packing inside the exact shape; expand grid resolution gently if shape is tight (e.g., Star/Triangle)
        for (attempt in 0 until 10) {
            val dim = baseDim + attempt
            val maskCells = buildStrictShapeMask(dim, shape)
            if (maskCells.size < targetCount * 3) continue

            val placed = packExactSolvableSnakes(
                gridDim = dim,
                maskCells = maskCells,
                targetCount = targetCount,
                maxSnakeLen = if (attempt >= 5) 4 else spec.maxSnakeLength,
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

        // Guaranteed roomy fallback strictly inside the SAME shape (never breaks the level's board shape!)
        val fallbackDim = baseDim + 12
        val maskCells = buildStrictShapeMask(fallbackDim, shape)
        val placed = packExactSolvableSnakes(
            gridDim = fallbackDim,
            maskCells = maskCells,
            targetCount = targetCount,
            maxSnakeLen = 3,
            turnProbability = spec.turnProbability,
            idSeed = idSeed,
            random = random
        )
        return GeneratedLayer(
            rows = fallbackDim,
            cols = fallbackDim,
            shape = shape,
            maskCells = maskCells,
            arrows = placed
        )
    }

    private fun computeInitialGridDim(targetArrows: Int, shape: MazeShape): Int {
        val areaFrac = BoardShapeGeometry.areaFraction(shape)
        // Average ~4.4 cells per arrow inside the shape gives crisp winding paths + generous interior fit
        val desiredInteriorCells = targetArrows * 4.4
        val dim = ceil(sqrt(desiredInteriorCells / areaFrac)).toInt()
        return dim.coerceAtLeast(10)
    }

    /**
     * Collects only cells whose entire square footprint (including arrowhead clearance) lies
     * strictly inside `shape` in [-1, 1] x [-1, 1] space.
     */
    private fun buildStrictShapeMask(dim: Int, shape: MazeShape): List<GridCell> {
        val cellNorm = 2.0f / dim.toFloat()
        // Margin guarantees not even an arrowhead tip or stroke width can cross the shape border
        val safeMargin = (cellNorm * 0.72f).coerceIn(0.055f, 0.14f)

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

    private fun packExactSolvableSnakes(
        gridDim: Int,
        maskCells: List<GridCell>,
        targetCount: Int,
        maxSnakeLen: Int,
        turnProbability: Float,
        idSeed: Long,
        random: Random
    ): List<SnakeArrow> {
        val maskSet = maskCells.toHashSet()
        val occupied = HashSet<GridCell>(maskCells.size * 2)
        val placed = mutableListOf<SnakeArrow>()
        var nextId = idSeed

        var guard = 0
        val maxGuard = targetCount * 10 + 50

        while (placed.size < targetCount && guard < maxGuard) {
            guard++

            val candidates = mutableListOf<Pair<GridCell, ArrowDirection>>()
            for (cell in maskCells) {
                if (cell in occupied) continue
                for (dir in ArrowDirection.entries) {
                    val neck = GridCell(cell.row - dir.dRow, cell.col - dir.dCol)
                    if (neck !in maskSet || neck in occupied) continue
                    if (isRayClearOfOccupied(cell, dir, occupied, gridDim, gridDim)) {
                        candidates.add(cell to dir)
                    }
                }
            }
            if (candidates.isEmpty()) break

            val chosen = if (placed.size < 3) {
                val center = (gridDim - 1) / 2.0
                candidates
                    .sortedBy { (c, _) -> abs(c.row - center) + abs(c.col - center) }
                    .take((candidates.size / 3).coerceAtLeast(1))
                    .random(random)
            } else {
                candidates[random.nextInt(candidates.size)]
            }

            val (head, headDir) = chosen
            val neck = GridCell(head.row - headDir.dRow, head.col - headDir.dCol)
            val selfRay = collectRayCells(head, headDir, gridDim, gridDim)

            // Dynamically budget snake length so we fit all remaining arrows cleanly inside the shape
            val remainingArrows = (targetCount - placed.size).coerceAtLeast(1)
            val freeCells = (maskCells.size - occupied.size).coerceAtLeast(2)
            val avgBudget = freeCells.toFloat() / remainingArrows.toFloat()
            val dynamicMax = when {
                avgBudget < 2.6f -> 2
                avgBudget < 3.4f -> 3
                avgBudget < 4.3f -> 4.coerceAtMost(maxSnakeLen)
                else -> maxSnakeLen
            }
            val minLen = if (dynamicMax <= 2) 2 else 3
            val desiredLen = if (dynamicMax <= minLen) minLen else random.nextInt(minLen, dynamicMax + 1)

            val bodyRev = mutableListOf(head, neck)
            val localUsed = hashSetOf(head, neck)

            var prevStepDir = ArrowDirection.entries.first {
                it.dRow == (neck.row - head.row) && it.dCol == (neck.col - head.col)
            }

            while (bodyRev.size < desiredLen) {
                val curr = bodyRev.last()
                val options = ArrowDirection.entries.mapNotNull { stepDir ->
                    val nxt = GridCell(curr.row + stepDir.dRow, curr.col + stepDir.dCol)
                    if (nxt in maskSet && nxt !in occupied && nxt !in localUsed && nxt !in selfRay) {
                        nxt to stepDir
                    } else null
                }
                if (options.isEmpty()) break

                val straightOption = options.firstOrNull { it.second == prevStepDir }
                val turnOptions = options.filter { it.second != prevStepDir }

                val (nextCell, nextDir) = when {
                    straightOption != null && turnOptions.isNotEmpty() -> {
                        if (random.nextFloat() < turnProbability) {
                            turnOptions[random.nextInt(turnOptions.size)]
                        } else {
                            straightOption
                        }
                    }
                    straightOption != null -> straightOption
                    else -> turnOptions[random.nextInt(turnOptions.size)]
                }

                bodyRev.add(nextCell)
                localUsed.add(nextCell)
                prevStepDir = nextDir
            }

            val cells = bodyRev.reversed()
            occupied.addAll(cells)
            placed.add(
                SnakeArrow(
                    id = nextId++,
                    cells = cells,
                    headDirection = headDir
                )
            )
        }

        return placed
    }

    fun blockingDistanceCells(
        arrow: SnakeArrow,
        activeArrows: List<SnakeArrow>,
        rows: Int,
        cols: Int
    ): Int? {
        val blockedCells = HashSet<GridCell>(activeArrows.size * 5)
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
        val candidates = activeArrows.filter { !it.isLaunching }
        val clearable = candidates.filter { isArrowClearable(it, candidates, rows, cols) }
        return clearable.maxByOrNull { it.cells.size }
    }

    private fun isRayClearOfOccupied(
        head: GridCell,
        dir: ArrowDirection,
        occupied: Set<GridCell>,
        rows: Int,
        cols: Int
    ): Boolean {
        var r = head.row + dir.dRow
        var c = head.col + dir.dCol
        while (r in 0 until rows && c in 0 until cols) {
            if (GridCell(r, c) in occupied) return false
            r += dir.dRow
            c += dir.dCol
        }
        return true
    }

    private fun collectRayCells(
        head: GridCell,
        dir: ArrowDirection,
        rows: Int,
        cols: Int
    ): Set<GridCell> {
        val ray = HashSet<GridCell>()
        var r = head.row + dir.dRow
        var c = head.col + dir.dCol
        while (r in 0 until rows && c in 0 until cols) {
            ray.add(GridCell(r, c))
            r += dir.dRow
            c += dir.dCol
        }
        return ray
    }
}
