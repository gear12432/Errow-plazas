package com.example.game

import androidx.compose.runtime.Immutable

@Immutable
data class PlayerAchievement(
    val id: String,
    val title: String,
    val description: String,
    val targetValue: Int,
    val currentValue: Int,
    val isUnlocked: Boolean
) {
    val progressFraction: Float
        get() = if (targetValue <= 0) 1f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)
}

object PlayerAchievements {
    const val ID_FIRST_LEVEL = "first_level"
    const val ID_LEVELS_5 = "levels_5"
    const val ID_LEVELS_10 = "levels_10"
    const val ID_LEVELS_25 = "levels_25"
    const val ID_LEVELS_50 = "levels_50"
    const val ID_LEVELS_100 = "levels_100"
    const val ID_ARROW_MASTER = "arrow_master"
    const val ID_COIN_COLLECTOR = "coin_collector"

    const val ARROW_MASTER_TARGET = 1_000
    const val COIN_COLLECTOR_TARGET = 5_000

    fun evaluate(
        completedLevelsCount: Int,
        totalArrowsCompleted: Int,
        totalCoinsEarned: Int,
        persistedUnlockedIds: Set<String> = emptySet()
    ): List<PlayerAchievement> {
        val safeLevels = completedLevelsCount.coerceAtLeast(0)
        val safeArrows = totalArrowsCompleted.coerceAtLeast(0)
        val safeCoins = totalCoinsEarned.coerceAtLeast(0)

        fun build(
            id: String,
            title: String,
            description: String,
            current: Int,
            target: Int
        ): PlayerAchievement {
            val unlocked = current >= target || id in persistedUnlockedIds
            return PlayerAchievement(
                id = id,
                title = title,
                description = description,
                targetValue = target,
                currentValue = if (unlocked) maxOf(current, target) else current,
                isUnlocked = unlocked
            )
        }

        return listOf(
            build(ID_FIRST_LEVEL, "First Level Completed", "Complete Level 1 to start your journey.", safeLevels, 1),
            build(ID_LEVELS_5, "5 Levels Completed", "Clear 5 unique arrow puzzle levels.", safeLevels, 5),
            build(ID_LEVELS_10, "10 Levels Completed", "Clear 10 unique arrow puzzle levels.", safeLevels, 10),
            build(ID_LEVELS_25, "25 Levels Completed", "Clear 25 unique arrow puzzle levels.", safeLevels, 25),
            build(ID_LEVELS_50, "50 Levels Completed", "Clear 50 unique arrow puzzle levels.", safeLevels, 50),
            build(ID_LEVELS_100, "100 Levels Completed", "Master 100 unique arrow puzzle levels.", safeLevels, 100),
            build(ID_ARROW_MASTER, "Arrow Master", "Clear $ARROW_MASTER_TARGET arrows in total.", safeArrows, ARROW_MASTER_TARGET),
            build(ID_COIN_COLLECTOR, "Coin Collector", "Earn $COIN_COLLECTOR_TARGET coins in total.", safeCoins, COIN_COLLECTOR_TARGET)
        )
    }

    fun newlyUnlockedIds(
        completedLevelsCount: Int,
        totalArrowsCompleted: Int,
        totalCoinsEarned: Int,
        alreadyUnlockedIds: Set<String>
    ): List<String> {
        return evaluate(
            completedLevelsCount = completedLevelsCount,
            totalArrowsCompleted = totalArrowsCompleted,
            totalCoinsEarned = totalCoinsEarned,
            persistedUnlockedIds = alreadyUnlockedIds
        ).filter { it.isUnlocked && it.id !in alreadyUnlockedIds }
            .map { it.id }
    }
}
