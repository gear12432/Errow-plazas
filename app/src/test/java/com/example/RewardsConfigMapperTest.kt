package com.example

import com.example.firebase.RewardsConfigDoc
import com.example.firebase.RewardsConfigMapper
import com.example.game.ErrowGameUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RewardsConfigMapperTest {

    @Test
    fun parsesExactAdminSpinAndScratchConfig() {
        val doc = RewardsConfigMapper.fromMap(
            id = "rewards",
            data = mapOf(
                "spinDailyLimit" to 5L,
                "spinValues" to listOf(10L, 25L, 50L, 100L),
                "spinColors" to listOf("#0e74e7", "f59e0b", "#10B981", "#EF4444"),
                "scratchDailyLimit" to 4L,
                "scratchRewards" to listOf(20L, 40L, 80L),
                "dailyRewards" to listOf(30L, 50L, 70L, 90L, 120L, 160L, 250L)
            )
        )

        assertEquals(5, doc.safeSpinDailyLimit)
        assertEquals(4, doc.safeScratchDailyLimit)
        assertEquals(listOf(10, 25, 50, 100), doc.safeSpinValues)
        assertEquals(
            listOf("#0E74E7", "#F59E0B", "#10B981", "#EF4444"),
            doc.safeSpinSegments.map { it.colorHex }
        )
        assertEquals(listOf(20, 40, 80), doc.safeScratchRewards)
        assertEquals(listOf(30, 50, 70, 90, 120, 160, 250), doc.safeDailyRewards)
    }

    @Test
    fun fallsBackSafelyOnInvalidColorsAndShortLists() {
        val doc = RewardsConfigMapper.fromMap(
            id = "rewards",
            data = mapOf(
                "spinDailyLimit" to 999L,
                "spinValues" to listOf(10L),
                "spinColors" to listOf("not-a-color"),
                "scratchDailyLimit" to -3L,
                "scratchRewards" to emptyList<Long>(),
                "dailyRewards" to listOf(10L, 20L)
            )
        )

        assertEquals(100, doc.safeSpinDailyLimit)
        assertEquals(0, doc.safeScratchDailyLimit)
        assertEquals(RewardsConfigDoc.DEFAULT_SPIN_SEGMENTS, doc.safeSpinSegments)
        assertEquals(RewardsConfigDoc.DEFAULT_SCRATCH_REWARDS.map { it.toInt() }, doc.safeScratchRewards)
        assertEquals(RewardsConfigDoc.DEFAULT_DAILY_REWARDS.map { it.toInt() }, doc.safeDailyRewards)
        assertNull(RewardsConfigMapper.normalizeHexColor("blue"))
        assertEquals(0xFF0E74E7L, RewardsConfigMapper.parseHexColorArgb("#0e74e7"))
    }

    @Test
    fun uiStateComputesRemainingLimitsFromAdminConfig() {
        val today = com.example.firebase.FirestoreGameRepository.utcDayKey()
        val state = ErrowGameUiState(
            spinDayKey = today,
            spinsUsedToday = 2,
            scratchDayKey = today,
            scratchesUsedToday = 1,
            rewardsConfig = RewardsConfigDoc(
                spinDailyLimit = 6L,
                scratchDailyLimit = 4L
            )
        )

        assertEquals(4, state.remainingSpinsToday)
        assertEquals(3, state.remainingScratchesToday)
    }

    @Test
    fun appliesCanonicalGameSettingsMapsAndFiltersDisabledEntries() {
        val base = RewardsConfigDoc()

        val withSpin = RewardsConfigMapper.applySpinSettingsMap(
            base = base,
            data = mapOf(
                "isEnabled" to true,
                "dailyFreeSpins" to 7L,
                "rewards" to listOf(
                    mapOf("coins" to 10L, "colorHex" to "#0e74e7", "enabled" to true),
                    mapOf("coins" to 999L, "colorHex" to "#ef4444", "enabled" to false),
                    mapOf("coins" to 50L, "colorHex" to "#10b981", "enabled" to true)
                )
            )
        )
        assertEquals(true, withSpin.spinEnabled)
        assertEquals(7, withSpin.safeSpinDailyLimit)
        assertEquals(listOf(10, 50), withSpin.safeSpinValues)

        val withScratch = RewardsConfigMapper.applyScratchSettingsMap(
            base = withSpin,
            data = mapOf(
                "isEnabled" to false,
                "dailyFreeScratch" to 4L,
                "rewards" to listOf(
                    mapOf("coins" to 20L, "enabled" to true),
                    mapOf("coins" to 500L, "enabled" to false),
                    mapOf("coins" to 80L, "enabled" to true)
                )
            )
        )
        assertEquals(false, withScratch.scratchEnabled)
        assertEquals(4, withScratch.safeScratchDailyLimit)
        assertEquals(listOf(20, 80), withScratch.safeScratchRewards)

        val withDaily = RewardsConfigMapper.applyDailyRewardSettingsMap(
            base = withScratch,
            data = mapOf(
                "isEnabled" to true,
                "day1" to 30L,
                "day2" to 45L,
                "day3" to 60L,
                "day4" to 75L,
                "day5" to 90L,
                "day6" to 120L,
                "day7" to 300L
            )
        )
        assertEquals(true, withDaily.dailyRewardsEnabled)
        assertEquals(listOf(30, 45, 60, 75, 90, 120, 300), withDaily.safeDailyRewards)

        val pausedState = ErrowGameUiState(
            rewardsConfig = withDaily.copy(spinEnabled = false, scratchEnabled = false)
        )
        assertEquals(0, pausedState.remainingSpinsToday)
        assertEquals(0, pausedState.remainingScratchesToday)
    }
}

