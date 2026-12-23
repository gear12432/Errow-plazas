package com.example

import com.example.game.ErrowGameUiState
import com.example.game.LevelGenerator
import com.example.game.MazeShape
import com.example.game.PlayerAchievements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelProgressionAndProfileTest {

    @Test
    fun levelArrowFormula_matchesExactSpecification() {
        val expected = mapOf(
            1 to 150,
            2 to 250,
            3 to 350,
            4 to 450,
            5 to 550,
            6 to 650,
            7 to 750,
            8 to 850,
            9 to 950,
            10 to 1_050,
            20 to 2_050,
            50 to 5_050,
            100 to 10_050
        )
        expected.forEach { (level, target) ->
            assertEquals("Level $level arrow target mismatch", target, LevelGenerator.totalArrowsForLevel(level))
            val spec = LevelGenerator.specForLevel(level)
            assertEquals("LevelSpec totalArrows mismatch for level $level", target, spec.totalArrows)
            assertEquals("Wave sum mismatch for level $level", target, spec.layerArrowCounts.sum())
            assertEquals("Total layers mismatch for level $level", spec.layerArrowCounts.size, spec.totalLayers)
        }
    }

    @Test
    fun levelGenerator_level1AndHeartLevel6_generateExactWaveCounts() {
        val spec1 = LevelGenerator.specForLevel(1)
        val layer1 = LevelGenerator.generateLayer(spec1, layerIndex = 1, idSeed = 1L)
        assertEquals(spec1.arrowsForLayer(1), layer1.arrows.size)
        assertEquals(MazeShape.SQUARE, layer1.shape)

        val spec6 = LevelGenerator.specForLevel(6)
        val heartLayer = LevelGenerator.generateLayer(spec6, layerIndex = 1, idSeed = 100L)
        assertEquals(MazeShape.HEART, heartLayer.shape)
        assertEquals(spec6.arrowsForLayer(1), heartLayer.arrows.size)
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
            totalArrowsCompleted = 150,
            totalCoinsEarned = 100,
            alreadyUnlockedIds = emptySet()
        )
        assertEquals(listOf(PlayerAchievements.ID_FIRST_LEVEL), newlyAfterL1)

        val duplicateCheck = PlayerAchievements.newlyUnlockedIds(
            completedLevelsCount = 1,
            totalArrowsCompleted = 150,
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
            totalArrowsInLevel = 250,
            totalClearedInLevel = 65
        )
        assertEquals(250, state.currentLevelArrowTarget)
        assertEquals(185, state.remainingArrowsInLevel)
        assertEquals(350, state.nextLevelArrowTarget)
        assertEquals(65f / 250f, state.currentLevelProgressFraction, 0.0001f)
    }
}
