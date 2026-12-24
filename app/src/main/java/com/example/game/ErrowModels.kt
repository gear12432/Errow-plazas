package com.example.game

import androidx.compose.runtime.Immutable
import com.example.data.WalletSnapshot
import com.example.ui.theme.PlazaThemeOption

@Immutable
data class GridCell(val row: Int, val col: Int)

enum class ArrowDirection(val dRow: Int, val dCol: Int) {
    UP(-1, 0),
    RIGHT(0, 1),
    DOWN(1, 0),
    LEFT(0, -1)
}

@Immutable
data class SnakeArrow(
    val id: Long,
    val cells: List<GridCell>,
    val headDirection: ArrowDirection,
    val isLaunching: Boolean = false
) {
    val head: GridCell get() = cells.last()
    val tail: GridCell get() = cells.first()
}

/**
 * Exact 11 Dynamic Puzzle Board Shapes in Level 1..11 sequence (repeating after Level 11).
 */
enum class MazeShape(val displayName: String) {
    SQUARE("Square"),
    CIRCLE("Circle"),
    SEMICIRCLE("Semicircle"),
    TRIANGLE("Triangle"),
    STAR("Star"),
    HEART("Heart"),
    DIAMOND("Diamond"),
    PENTAGON("Pentagon"),
    HEXAGON("Hexagon"),
    SPEECH_BUBBLE("Speech Bubble"),
    OCTAGON("Octagon");

    companion object {
        fun forLevel(level: Int): MazeShape {
            val idx = ((level.coerceAtLeast(1) - 1) % entries.size)
            return entries[idx]
        }
    }
}

enum class DifficultyTier(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
    VERY_HARD("Very Hard"),
    ADVANCED("Advanced");

    companion object {
        fun forLevel(level: Int): DifficultyTier = when {
            level <= 10 -> EASY
            level <= 20 -> MEDIUM
            level <= 30 -> HARD
            level <= 50 -> VERY_HARD
            else -> ADVANCED
        }
    }
}

@Immutable
data class BlockedPulse(
    val arrowId: Long,
    val bumpCells: Float,
    val nonce: Long
)

@Immutable
data class FloatingCoinEvent(
    val id: Long,
    val amount: Int,
    val label: String
)

@Immutable
data class CompletedMazeSnapshot(
    val rows: Int,
    val cols: Int,
    val shape: MazeShape,
    val arrows: List<SnakeArrow>
)

@Immutable
data class LevelRewardSummary(
    val levelNumber: Int,
    val levelId: String,
    val shape: MazeShape,
    val difficulty: DifficultyTier,
    val rewardCoins: Int,
    val stars: Int,
    val arrowsCleared: Int,
    val nextLevelArrows: Int = LevelGenerator.totalArrowsForLevel(levelNumber + 1),
    val isRewardClaimed: Boolean,
    val isClaiming: Boolean = false,
    val justCreditedNonce: Long = 0L,
    val snapshot: CompletedMazeSnapshot
)

enum class GameScreen {
    START,
    PLAYING,
    LEVELS,
    PROFILE,
    WALLET,
    WITHDRAW,
    ADD_BANK,
    HISTORY,
    SUPPORT_CHAT,
    REFER_EARN,
    SPIN_WHEEL,
    SCRATCH_CARD,
    DAILY_REWARD,
    NOTIFICATIONS,
    LEADERBOARD,
    NEWS_LIST,
    EARN_COINS
}

enum class GameStatus {
    ACTIVE,
    LAYER_TRANSITION,
    LEVEL_COMPLETE,
    GAME_OVER
}

enum class BonusRewardSource(val badgeLabel: String) {
    SPIN("LUCKY SPIN"),
    SCRATCH("SCRATCH CARD"),
    DAILY_REWARD("DAILY REWARD")
}

@Immutable
data class BonusRewardDialogState(
    val source: BonusRewardSource,
    val coins: Int,
    val subtitle: String,
    val claimId: String? = null,
    val isClaimed: Boolean = false,
    val isClaiming: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class ErrowGameUiState(
    val screen: GameScreen = GameScreen.START,
    val previousScreenBeforeWallet: GameScreen = GameScreen.START,
    val previousScreenBeforeChat: GameScreen = GameScreen.START,
    val previousScreenBeforeReferral: GameScreen = GameScreen.START,
    val previousScreenBeforeBonus: GameScreen = GameScreen.START,
    val isCheckingDeviceGuard: Boolean = true,
    val deviceLimitBlockedMessage: String? = null,
    val userEmail: String = "",
    val userDisplayName: String = "Player",
    val userPhotoUrl: String = "",
    val avatarPreset: String = "DEFAULT",
    val avatarBase64: String = "",
    val userId: String = "",
    val accountStatus: String = "ACTIVE",
    val totalArrowsCompleted: Int = 0,
    val totalGamesPlayed: Int = 0,
    val totalGamesWon: Int = 0,
    val totalPlayTimeSeconds: Long = 0L,
    val unlockedAchievements: Set<String> = emptySet(),
    val isSavingProfile: Boolean = false,
    val profileFeedback: String? = null,
    val profileFeedbackIsError: Boolean = false,
    val referralCode: String = "",
    val referredByCode: String = "",
    val referralCount: Int = 0,
    val referralEarningsCoins: Int = 0,
    val lastDailyClaimDay: String = "",
    val dailyStreakCount: Int = 0,
    val spinDayKey: String = "",
    val spinsUsedToday: Int = 0,
    val scratchDayKey: String = "",
    val scratchesUsedToday: Int = 0,
    val isClaimingBonus: Boolean = false,
    val lastBonusCoinsWon: Int? = null,
    val bonusFeedback: String? = null,
    val bonusFeedbackIsError: Boolean = false,
    val bonusRewardDialog: BonusRewardDialogState? = null,
    val referredFriends: List<com.example.firebase.ReferralClaimDoc> = emptyList(),
    val isApplyingReferral: Boolean = false,
    val referralFeedback: String? = null,
    val referralFeedbackIsError: Boolean = false,
    val totalWithdrawnRupees: Int = 0,
    val withdrawals: List<com.example.firebase.WithdrawalRequestDoc> = emptyList(),
    val adMobConfig: com.example.firebase.AdMobConfigDoc = com.example.firebase.AdMobConfigDoc(),
    val appSettings: com.example.firebase.AppSettingsDoc = com.example.firebase.AppSettingsDoc(),
    val rewardsConfig: com.example.firebase.RewardsConfigDoc = com.example.firebase.RewardsConfigDoc(),
    val publishedAppUpdate: com.example.firebase.PublishedAppUpdateDoc = com.example.firebase.PublishedAppUpdateDoc(),
    val bankAccounts: List<com.example.firebase.BankAccountDoc> = emptyList(),
    val selectedBankId: String? = null,
    val isSavingBank: Boolean = false,
    val bankFormFeedback: String? = null,
    val bankFormFeedbackIsError: Boolean = false,
    val supportChat: com.example.firebase.SupportChatDoc? = null,
    val supportMessages: List<com.example.firebase.SupportMessageDoc> = emptyList(),
    val isSendingSupportMessage: Boolean = false,
    val supportChatError: String? = null,
    val leaderboardEntries: List<com.example.firebase.LeaderboardEntryDoc> = emptyList(),
    val isLoadingLeaderboard: Boolean = true,
    val announcements: List<com.example.firebase.AnnouncementDoc> = emptyList(),
    val isLoadingAnnouncements: Boolean = true,
    val notifications: List<com.example.firebase.UserNotificationDoc> = emptyList(),
    val isLoadingNotifications: Boolean = true,
    val selectedAnnouncement: com.example.firebase.AnnouncementDoc? = null,
    val previousScreenBeforeSubPage: GameScreen = GameScreen.START,
    val isSubmittingWithdrawal: Boolean = false,
    val withdrawalFeedback: String? = null,
    val withdrawalFeedbackIsError: Boolean = false,
    val level: Int = 1,
    val bestLevel: Int = 1,
    val difficulty: DifficultyTier = DifficultyTier.EASY,
    val shape: MazeShape = MazeShape.SQUARE,
    val currentLayer: Int = 1,
    val totalLayers: Int = 1,
    val rows: Int = 20,
    val cols: Int = 20,
    val maskCells: List<GridCell> = emptyList(),
    val arrows: List<SnakeArrow> = emptyList(),
    val initialLayerArrows: List<SnakeArrow> = emptyList(),
    val totalArrowsInLayer: Int = 100,
    val totalArrowsInLevel: Int = 100,
    val clearedInLayer: Int = 0,
    val totalClearedInLevel: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val wallet: WalletSnapshot = WalletSnapshot(),
    val freeHints: Int = 3,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val showGridGuides: Boolean = false,
    val hintArrowId: Long? = null,
    val blockedPulse: BlockedPulse? = null,
    val floatingCoins: List<FloatingCoinEvent> = emptyList(),
    val status: GameStatus = GameStatus.ACTIVE,
    val rewardSummary: LevelRewardSummary? = null,
    val showRewardDialog: Boolean = false,
    val pendingRewardLevel: Int? = null,
    val layerGenerationId: Long = 1L,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val themeOption: PlazaThemeOption = PlazaThemeOption.CLASSIC_CLEAN,
    val showThemeDialog: Boolean = false,
    val installedVersionCode: Long = 1L,
    val installedVersionName: String = "1.0",
    val installedPackageName: String = com.example.firebase.AppSettingsDoc.USER_APP_PACKAGE,
    val dismissedOptionalVersionCode: Long? = null,
    val appUpdateCheckError: String? = null,
    val bannerNotice: String? = null
) {
    val coins: Int get() = wallet.totalCoinBalance
    val todayUtcKey: String get() = com.example.firebase.FirestoreGameRepository.utcDayKey()
    val effectiveSpinsUsedToday: Int get() = if (spinDayKey == todayUtcKey) spinsUsedToday else 0
    val remainingSpinsToday: Int
        get() = if (!rewardsConfig.spinEnabled) 0 else (rewardsConfig.safeSpinDailyLimit - effectiveSpinsUsedToday).coerceAtLeast(0)
    val effectiveScratchesUsedToday: Int get() = if (scratchDayKey == todayUtcKey) scratchesUsedToday else 0
    val remainingScratchesToday: Int
        get() = if (!rewardsConfig.scratchEnabled) 0 else (rewardsConfig.safeScratchDailyLimit - effectiveScratchesUsedToday).coerceAtLeast(0)
    val isDailyRewardClaimedToday: Boolean get() = lastDailyClaimDay == todayUtcKey
    val unreadNotificationsCount: Int
        get() = notifications.count { !it.read } + (supportChat?.unreadByUser?.toInt()?.coerceAtLeast(0) ?: 0)
    val playerBadgeTitle: String
        get() = when {
            bestLevel >= 50 -> "Grand Legend"
            bestLevel >= 30 -> "Pro Champion"
            bestLevel >= 15 -> "Arrow Master"
            bestLevel >= 5 -> "Rising Star"
            else -> "Rookie Player"
        }
    val totalXp: Int
        get() = (wallet.totalCoinsEarned.coerceAtLeast(0) / 2) + (wallet.completedLevelIds.size * 120)
    val requiredXpPerLevel: Int get() = 500
    val currentXp: Int get() = totalXp % requiredXpPerLevel
    val xpProgressFraction: Float
        get() = (currentXp.toFloat() / requiredXpPerLevel.toFloat()).coerceIn(0f, 1f)
    val currentLevelArrowTarget: Int
        get() = totalArrowsInLevel.coerceAtLeast(LevelGenerator.totalArrowsForLevel(level))
    val remainingArrowsInLevel: Int
        get() = (currentLevelArrowTarget - totalClearedInLevel).coerceAtLeast(0)
    val currentLevelProgressFraction: Float
        get() = (totalClearedInLevel.toFloat() / currentLevelArrowTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val nextLevelArrowTarget: Int
        get() = LevelGenerator.totalArrowsForLevel(level + 1)
    val totalLevelsCompleted: Int
        get() = wallet.completedLevelIds.size
    val achievements: List<PlayerAchievement>
        get() = PlayerAchievements.evaluate(
            completedLevelsCount = totalLevelsCompleted,
            totalArrowsCompleted = totalArrowsCompleted,
            totalCoinsEarned = wallet.totalCoinsEarned,
            persistedUnlockedIds = unlockedAchievements
        )
    val appUpdateEvaluation: AppUpdateEvaluation
        get() = AppUpdateEvaluator.evaluate(
            settings = appSettings,
            installed = InstalledAppVersion(
                versionCode = installedVersionCode,
                versionName = installedVersionName,
                packageName = installedPackageName
            ),
            dismissedOptionalVersionCode = dismissedOptionalVersionCode,
            publishedUpdate = publishedAppUpdate,
            updateCheckError = appUpdateCheckError
        )
}
