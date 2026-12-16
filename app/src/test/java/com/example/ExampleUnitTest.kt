package com.example

import com.example.data.GamePreferencesRepository
import com.example.game.BoardShapeGeometry
import com.example.game.DifficultyTier
import com.example.game.LevelGenerator
import com.example.game.MazeShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExampleUnitTest {

    @Test
    fun rewardCoinFormulaAndIdsMatchSpecification() {
        assertEquals(10, GamePreferencesRepository.rewardAmountForLevel(1))
        assertEquals(15, GamePreferencesRepository.rewardAmountForLevel(2))
        assertEquals(20, GamePreferencesRepository.rewardAmountForLevel(3))
        assertEquals(25, GamePreferencesRepository.rewardAmountForLevel(4))
        assertEquals(30, GamePreferencesRepository.rewardAmountForLevel(5))
        assertEquals("level_1", GamePreferencesRepository.levelIdFor(1))
        assertEquals("level_5", GamePreferencesRepository.levelIdFor(5))
        assertEquals(55, GamePreferencesRepository.rewardAmountForLevel(10))
    }

    @Test
    fun allElevenShapesSequenceAndDifficultyTiersMatchSpecification() {
        val expectedOrder = listOf(
            MazeShape.SQUARE,        // Level 1
            MazeShape.CIRCLE,        // Level 2
            MazeShape.SEMICIRCLE,    // Level 3
            MazeShape.TRIANGLE,      // Level 4
            MazeShape.STAR,          // Level 5
            MazeShape.HEART,         // Level 6
            MazeShape.DIAMOND,       // Level 7
            MazeShape.PENTAGON,      // Level 8
            MazeShape.HEXAGON,       // Level 9
            MazeShape.SPEECH_BUBBLE, // Level 10
            MazeShape.OCTAGON        // Level 11
        )

        expectedOrder.forEachIndexed { idx, expectedShape ->
            val level = idx + 1
            assertEquals("Level $level shape", expectedShape, MazeShape.forLevel(level))
            assertEquals("Level ${level + 11} repeats shape", expectedShape, MazeShape.forLevel(level + 11))
        }

        assertEquals(DifficultyTier.EASY, DifficultyTier.forLevel(1))
        assertEquals(DifficultyTier.EASY, DifficultyTier.forLevel(10))
        assertEquals(DifficultyTier.MEDIUM, DifficultyTier.forLevel(11))
        assertEquals(DifficultyTier.MEDIUM, DifficultyTier.forLevel(20))
        assertEquals(DifficultyTier.HARD, DifficultyTier.forLevel(21))
        assertEquals(DifficultyTier.HARD, DifficultyTier.forLevel(30))
        assertEquals(DifficultyTier.VERY_HARD, DifficultyTier.forLevel(31))
        assertEquals(DifficultyTier.VERY_HARD, DifficultyTier.forLevel(50))
        assertEquals(DifficultyTier.ADVANCED, DifficultyTier.forLevel(51))
    }

    @Test
    fun allElevenShapesAndAdvancedLevelsAreStrictlyInBoundsAnd100PercentSolvable() {
        val random = Random(2026)
        val levelsToTest = (1..12).toList() + listOf(21, 35, 55)

        for (level in levelsToTest) {
            val spec = LevelGenerator.specForLevel(level)
            val generated = LevelGenerator.generateLayer(
                spec = spec,
                layerIndex = 1,
                idSeed = level * 1000L,
                random = random
            )
            assertEquals(
                "Level $level (${spec.shape}) arrow count",
                spec.targetArrows,
                generated.arrows.size
            )

            // Verify every single cell of every arrow lies strictly inside the board shape!
            val cellNorm = 2.0f / generated.rows.toFloat()
            for (arrow in generated.arrows) {
                for (cell in arrow.cells) {
                    val nx = -1.0f + (cell.col + 0.5f) * cellNorm
                    val ny = -1.0f + (cell.row + 0.5f) * cellNorm
                    assertTrue(
                        "Cell (${cell.row},${cell.col}) must be inside ${spec.shape}",
                        BoardShapeGeometry.isPointStrictlyInside(nx, ny, spec.shape, edgeMargin = 0.01f)
                    )
                }
            }

            // Verify 100% mathematical solvability!
            var remaining = generated.arrows
            while (remaining.isNotEmpty()) {
                val clearable = LevelGenerator.findHintArrow(remaining, generated.rows, generated.cols)
                assertNotNull(
                    "Level $level (${spec.shape}) deadlocked with ${remaining.size} arrows left",
                    clearable
                )
                remaining = remaining.filterNot { it.id == clearable!!.id }
            }
        }
    }
}
