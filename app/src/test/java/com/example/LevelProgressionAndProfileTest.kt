package com.example

import com.example.game.ErrowGameUiState
import com.example.game.GridCell
import com.example.game.LevelGenerator
import com.example.game.MazeShape
import com.example.game.PlayerAchievements
import com.example.game.SnakeArrow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelProgressionAndProfileTest {

    @Test
    fun levelArrowFormula_matchesExactSpecification_singleDynamicBoard() {
        val expected = mapOf(
            1 to 100,
            2 to 150,
            3 to 200,
            4 to 250,
            5 to 300,
            6 to 350,
            7 to 400,
            8 to 450,
            9 to 500,
            10 to 550,
            20 to 1_050,
            50 to 2_550,
            100 to 5_050
        )
        expected.forEach { (level, target) ->
            assertEquals("Level $level arrow target mismatch", target, LevelGenerator.totalArrowsForLevel(level))
            val spec = LevelGenerator.specForLevel(level)
            assertEquals("LevelSpec totalArrows mismatch for level $level", target, spec.totalArrows)
            assertEquals("Single dynamic board expected for level $level", 1, spec.totalLayers)
            assertEquals("Single board arrow count mismatch for level $level", listOf(target), spec.layerArrowCounts)
            assertEquals("arrowsForLayer(1) mismatch for level $level", target, spec.arrowsForLayer(1))
        }
    }

    @Test
    fun dynamicBoard_generatesExactCounts_noOverlaps_andIsFullySolvable() {
        val testLevels = listOf(1, 2, 3, 4, 6, 10, 20, 100)
        for (level in testLevels) {
            val expectedCount = 100 + ((level - 1) * 50)
            val spec = LevelGenerator.specForLevel(level)
            val startMs = System.currentTimeMillis()
            val board = LevelGenerator.generateLayer(
                spec = spec,
                layerIndex = 1,
                idSeed = level * 10_000L,
                random = Random(42 + level)
            )
            val elapsedMs = System.currentTimeMillis() - startMs

            assertEquals("Level $level exact arrow count failed", expectedCount, board.arrows.size)
            assertEquals("Level $level shape mismatch", MazeShape.forLevel(level), board.shape)
            assertTrue("Level $level generation too slow: ${elapsedMs}ms", elapsedMs < 3_000L)

            // 1. Verify zero overlaps, zero out-of-bounds, and valid orthogonal snake geometry
            val usedCells = HashSet<GridCell>(board.arrows.size * 3)
            for (arrow in board.arrows) {
                assertTrue("Arrow has < 2 cells in level $level", arrow.cells.size >= 2)
                for (i in arrow.cells.indices) {
                    val cell = arrow.cells[i]
                    assertTrue(
                        "Cell out of bounds in level $level: $cell (${board.rows}x${board.cols})",
                        cell.row in 0 until board.rows && cell.col in 0 until board.cols
                    )
                    assertTrue(
                        "Overlapping cell in level $level: $cell",
                        usedCells.add(cell)
                    )
                    if (i > 0) {
                        val prev = arrow.cells[i - 1]
                        val dist = kotlin.math.abs(cell.row - prev.row) + kotlin.math.abs(cell.col - prev.col)
                        assertEquals("Non-adjacent cells in snake at level $level", 1, dist)
                    }
                }
                val neck = arrow.cells[arrow.cells.lastIndex - 1]
                val head = arrow.head
                assertEquals(arrow.headDirection.dRow, head.row - neck.row)
                assertEquals(arrow.headDirection.dCol, head.col - neck.col)
            }

            // 2. Verify Hint finder finds a valid clearable arrow immediately
            val hint = LevelGenerator.findHintArrow(board.arrows, board.rows, board.cols)
            assertNotNull("No clearable hint arrow found at start of level $level", hint)
            assertTrue(
                "Hint arrow is not actually clearable at level $level",
                LevelGenerator.isArrowClearable(hint!!, board.arrows, board.rows, board.cols)
            )

            // 3. Prove 100% mathematical solvability in reverse placement order
            verifyReverseOrderSolvable(level, board.arrows, board.rows, board.cols)
        }
    }

    private fun verifyReverseOrderSolvable(
        level: Int,
        arrows: List<SnakeArrow>,
        rows: Int,
        cols: Int
    ) {
        val occupied = BooleanArray(rows * cols)
        for (arrow in arrows) {
            for (c in arrow.cells) {
                occupied[c.row * cols + c.col] = true
            }
        }
        // Reverse placement order MUST clear every single arrow without any blocker
        for (i in arrows.lastIndex downTo 0) {
            val arrow = arrows[i]
            var r = arrow.head.row + arrow.headDirection.dRow
            var c = arrow.head.col + arrow.headDirection.dCol
            while (r in 0 until rows && c in 0 until cols) {
                assertFalse(
                    "Level $level arrow #$i blocked at ($r, $c) when solving in reverse order",
                    occupied[r * cols + c]
                )
                r += arrow.headDirection.dRow
                c += arrow.headDirection.dCol
            }
            for (cell in arrow.cells) {
                occupied[cell.row * cols + cell.col] = false
            }
        }
    }

    @Test
    fun achievements_autoUnlockAndPreventDuplicates() {
        val none = PlayerAchievements.evaluate(
            completedLevelsCount = 0,
            totalArrowsCompleted = 0,
            totalCoinsEarned = 0
        )
        assertEquals(8, none.size)
        assertTrue(none.none { it.isUnlocked })

        val newlyAfterL1 = PlayerAchievements.newlyUnlockedIds(
            completedLevelsCount = 1,
            totalArrowsCompleted = 100,
            totalCoinsEarned = 100,
            alreadyUnlockedIds = emptySet()
        )
        assertEquals(listOf(PlayerAchievements.ID_FIRST_LEVEL), newlyAfterL1)

        val duplicateCheck = PlayerAchievements.newlyUnlockedIds(
            completedLevelsCount = 1,
            totalArrowsCompleted = 100,
            totalCoinsEarned = 100,
            alreadyUnlockedIds = setOf(PlayerAchievements.ID_FIRST_LEVEL)
        )
        assertTrue(duplicateCheck.isEmpty())

        val allUnlocked = PlayerAchievements.evaluate(
            completedLevelsCount = 100,
            totalArrowsCompleted = 1_500,
            totalCoinsEarned = 5_000
        )
        assertTrue(allUnlocked.all { it.isUnlocked })
        assertFalse(allUnlocked.any { it.progressFraction < 1f })
    }

    @Test
    fun uiState_tracksFullLevelRemainingAndNextTarget() {
        val state = ErrowGameUiState(
            level = 2,
            totalArrowsInLevel = 150,
            totalClearedInLevel = 40
        )
        assertEquals(150, state.currentLevelArrowTarget)
        assertEquals(110, state.remainingArrowsInLevel)
        assertEquals(200, state.nextLevelArrowTarget)
        assertEquals(40f / 150f, state.currentLevelProgressFraction, 0.0001f)
    }
}
