package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "Player",
    val coinBalance: Long = 0L,
    val totalCoinsEarned: Long = 0L,
    val totalCoinsSpent: Long = 0L,
    val totalWithdrawnRupees: Long = 0L,
    val currentLevel: Long = 1L,
    val bestLevel: Long = 1L,
    val freeHints: Long = 3L,
    val bestCombo: Long = 0L,
    val accountStatus: String = "ACTIVE",
    val completedLevelIds: List<String> = emptyList(),
    val claimedLevelIds: List<String> = emptyList(),
    val pendingRewardLevel: Long = 0L,
    val deviceId: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val referredByCode: String = "",
    val referralCount: Long = 0L,
    val referralEarningsCoins: Long = 0L,
    val lastDailyClaimDay: String = "",
    val dailyStreakCount: Long = 0L,
    val spinDayKey: String = "",
    val spinsUsedToday: Long = 0L,
    val scratchDayKey: String = "",
    val scratchesUsedToday: Long = 0L,
    val avatarPreset: String = "DEFAULT",
    val avatarBase64: String = "",
    val totalArrowsCompleted: Long = 0L,
    val totalGamesPlayed: Long = 0L,
    val totalGamesWon: Long = 0L,
    val totalPlayTimeSeconds: Long = 0L,
    val unlockedAchievements: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val transactionType: String = "LEVEL_REWARD",
    val title: String = "",
    val levelNumber: Long = 0L,
    val coinAmount: Long = 0L,
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val coinsDeducted: Long = 0L,
    val amountRupees: Long = 0L,
    val payoutMethod: String = "BANK",
    val payoutDetails: String = "",
    val bankHolderName: String = "",
    val bankAccountNumber: String = "",
    val bankIfscCode: String = "",
    val bankName: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BankAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val holderName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val bankName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettingsDoc(
    @DocumentId val id: String = "settings",
    val appName: String = DEFAULT_APP_NAME,
    val appLogoPreset: String = LOGO_PRESET_DEFAULT,
    val appLogoUrl: String = "",
    val coinsPerRupee: Long = DEFAULT_COINS_PER_RUPEE,
    val minWithdrawalRupees: Long = DEFAULT_MIN_WITHDRAWAL,
    val maxWithdrawalRupees: Long = DEFAULT_MAX_WITHDRAWAL,
    val referralBonusCoins: Long = DEFAULT_REFERRAL_BONUS_COINS,
    val referralShareUrl: String = "",
    val latestVersionCode: Long = DEFAULT_VERSION_CODE,
    val latestVersionName: String = DEFAULT_VERSION_NAME,
    val apkDownloadUrl: String = "",
    val updateMessage: String = "",
    val forceUpdate: Boolean = false,
    @get:PropertyName("isUpdatePublished")
    @PropertyName("isUpdatePublished")
    val isUpdatePublished: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeCoinsPerRupee: Int get() = coinsPerRupee.coerceIn(1L, 100000L).toInt()
    val safeMinWithdrawal: Int get() = minWithdrawalRupees.coerceIn(1L, 100000L).toInt()
    val safeMaxWithdrawal: Int get() = maxWithdrawalRupees.coerceIn(minWithdrawalRupees.coerceAtLeast(1L), 1000000L).toInt()
    val safeReferralBonusCoins: Int get() = referralBonusCoins.coerceIn(1L, 100000L).toInt()
    val safeLatestVersionCode: Long get() = latestVersionCode.coerceIn(1L, 100000L)
    val safeLatestVersionName: String get() = latestVersionName.trim().ifBlank { "$safeLatestVersionCode.0" }

    companion object {
        const val DEFAULT_APP_NAME = "GK Errow plaza"
        const val LOGO_PRESET_DEFAULT = "DEFAULT"
        const val LOGO_PRESET_GOLD_TROPHY = "GOLD_TROPHY"
        const val LOGO_PRESET_ROYAL_BLUE = "ROYAL_BLUE"
        const val LOGO_PRESET_EMERALD_CROWN = "EMERALD_CROWN"
        const val DEFAULT_COINS_PER_RUPEE = 1000L
        const val DEFAULT_MIN_WITHDRAWAL = 10L
        const val DEFAULT_MAX_WITHDRAWAL = 100L
        const val DEFAULT_REFERRAL_BONUS_COINS = 200L
        const val DEFAULT_VERSION_CODE = 1L
        const val DEFAULT_VERSION_NAME = "1.0"
        const val USER_APP_PACKAGE = "com.gkerrowplaza.plaza"
    }
}

@Keep
@IgnoreExtraProperties
data class PublishedAppUpdateDoc(
    @DocumentId val id: String = "app_update",
    val published: Boolean = false,
    val versionName: String = AppSettingsDoc.DEFAULT_VERSION_NAME,
    val versionCode: Long = AppSettingsDoc.DEFAULT_VERSION_CODE,
    val apkUrl: String = "",
    val updateMessage: String = "",
    val forceUpdate: Boolean = false,
    val targetPackage: String = AppSettingsDoc.USER_APP_PACKAGE,
    val publishedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val existsOnServer: Boolean = false,
    val sourcePath: String = "app_config/app_update"
)

object AppUpdateConfigMapper {
    fun appSettingsFromMap(id: String, data: Map<String, Any?>, updatedAt: Timestamp? = null): AppSettingsDoc {
        val code = ((data["latestVersionCode"] as? Number)?.toLong()
            ?: (data["versionCode"] as? Number)?.toLong()
            ?: AppSettingsDoc.DEFAULT_VERSION_CODE).coerceIn(1L, 100000L)
        val rawName = ((data["latestVersionName"] as? String)
            ?: (data["versionName"] as? String)).orEmpty().trim()
        val resolvedPublished = (data["isUpdatePublished"] as? Boolean)
            ?: (data["published"] as? Boolean)
            ?: (data["updatePublished"] as? Boolean)
            ?: false
        return AppSettingsDoc(
            id = id,
            appName = (data["appName"] as? String)?.takeIf { it.isNotBlank() } ?: AppSettingsDoc.DEFAULT_APP_NAME,
            appLogoPreset = (data["appLogoPreset"] as? String)?.takeIf { it.isNotBlank() } ?: AppSettingsDoc.LOGO_PRESET_DEFAULT,
            appLogoUrl = (data["appLogoUrl"] as? String).orEmpty(),
            coinsPerRupee = (data["coinsPerRupee"] as? Number)?.toLong() ?: AppSettingsDoc.DEFAULT_COINS_PER_RUPEE,
            minWithdrawalRupees = (data["minWithdrawalRupees"] as? Number)?.toLong() ?: AppSettingsDoc.DEFAULT_MIN_WITHDRAWAL,
            maxWithdrawalRupees = (data["maxWithdrawalRupees"] as? Number)?.toLong() ?: AppSettingsDoc.DEFAULT_MAX_WITHDRAWAL,
            referralBonusCoins = (data["referralBonusCoins"] as? Number)?.toLong() ?: AppSettingsDoc.DEFAULT_REFERRAL_BONUS_COINS,
            referralShareUrl = (data["referralShareUrl"] as? String).orEmpty(),
            latestVersionCode = code,
            latestVersionName = rawName.ifBlank { "$code.0" },
            apkDownloadUrl = ((data["apkDownloadUrl"] as? String) ?: (data["apkUrl"] as? String)).orEmpty(),
            updateMessage = (data["updateMessage"] as? String).orEmpty(),
            forceUpdate = (data["forceUpdate"] as? Boolean) ?: false,
            isUpdatePublished = resolvedPublished,
            updatedAt = updatedAt
        )
    }

    fun publishedUpdateFromMap(
        id: String,
        data: Map<String, Any?>,
        existsOnServer: Boolean,
        sourcePath: String,
        publishedAt: Timestamp? = null,
        updatedAt: Timestamp? = null
    ): PublishedAppUpdateDoc {
        val code = ((data["versionCode"] as? Number)?.toLong()
            ?: (data["latestVersionCode"] as? Number)?.toLong()
            ?: AppSettingsDoc.DEFAULT_VERSION_CODE).coerceIn(1L, 100000L)
        val rawName = ((data["versionName"] as? String)
            ?: (data["latestVersionName"] as? String)).orEmpty().trim()
        val resolvedPublished = (data["published"] as? Boolean)
            ?: (data["isUpdatePublished"] as? Boolean)
            ?: (data["updatePublished"] as? Boolean)
            ?: false
        return PublishedAppUpdateDoc(
            id = id,
            published = resolvedPublished,
            versionName = rawName.ifBlank { "$code.0" },
            versionCode = code,
            apkUrl = ((data["apkUrl"] as? String) ?: (data["apkDownloadUrl"] as? String)).orEmpty(),
            updateMessage = (data["updateMessage"] as? String).orEmpty(),
            forceUpdate = (data["forceUpdate"] as? Boolean) ?: false,
            targetPackage = (data["targetPackage"] as? String)?.takeIf { it.isNotBlank() }
                ?: AppSettingsDoc.USER_APP_PACKAGE,
            publishedAt = publishedAt,
            updatedAt = updatedAt,
            existsOnServer = existsOnServer,
            sourcePath = sourcePath
        )
    }

    fun fromAppSettings(settings: AppSettingsDoc): PublishedAppUpdateDoc = PublishedAppUpdateDoc(
        id = settings.id,
        published = settings.isUpdatePublished,
        versionName = settings.safeLatestVersionName,
        versionCode = settings.safeLatestVersionCode,
        apkUrl = settings.apkDownloadUrl,
        updateMessage = settings.updateMessage,
        forceUpdate = settings.forceUpdate,
        targetPackage = AppSettingsDoc.USER_APP_PACKAGE,
        publishedAt = settings.updatedAt,
        updatedAt = settings.updatedAt,
        existsOnServer = settings.isUpdatePublished,
        sourcePath = "app_config/settings"
    )
}

fun DocumentSnapshot.toAppSettingsDocSafe(): AppSettingsDoc {
    val raw = data ?: return AppSettingsDoc(id = id)
    return AppUpdateConfigMapper.appSettingsFromMap(
        id = id,
        data = raw,
        updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    )
}

fun DocumentSnapshot.toPublishedAppUpdateDocSafe(): PublishedAppUpdateDoc {
    val raw = data ?: return PublishedAppUpdateDoc(id = id, existsOnServer = false, sourcePath = "app_config/$id")
    return AppUpdateConfigMapper.publishedUpdateFromMap(
        id = id,
        data = raw,
        existsOnServer = exists(),
        sourcePath = "app_config/$id",
        publishedAt = getTimestamp("publishedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    )
}

@Keep
@IgnoreExtraProperties
data class SupportChatDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "Player",
    val userEmail: String = "",
    val lastMessageText: String = "",
    val lastSenderRole: String = "USER",
    val unreadByAdmin: Long = 0L,
    val unreadByUser: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderUid: String = "",
    val senderRole: String = "USER",
    val senderName: String = "",
    val text: String = "",
    val imageBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralClaimDoc(
    @DocumentId val id: String = "",
    val claimedByUid: String = "",
    val claimedByName: String = "Player",
    val referrerUid: String = "",
    val referralCode: String = "",
    val rewardCoins: Long = 200L,
    val referrerRewardCredited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)


@Keep
@IgnoreExtraProperties
data class AdMobConfigDoc(
    @DocumentId val id: String = "",
    val adsEnabled: Boolean = true,
    val appId: String = DEFAULT_APP_ID,
    val appOpenUnitId: String = DEFAULT_APP_OPEN,
    val anchoredAdaptiveBannerUnitId: String = DEFAULT_ADAPTIVE_BANNER,
    val fixedSizeBannerUnitId: String = DEFAULT_FIXED_BANNER,
    val rewardedUnitId: String = DEFAULT_REWARDED,
    val interstitialUnitId: String = DEFAULT_INTERSTITIAL,
    val rewardedInterstitialUnitId: String = DEFAULT_REWARDED_INTERSTITIAL,
    val nativeUnitId: String = DEFAULT_NATIVE,
    val supportEmail: String = DEFAULT_SUPPORT_EMAIL,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        // Official Google Mobile Ads Test IDs — safely load real test ads immediately until Admin updates them
        const val DEFAULT_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val DEFAULT_APP_OPEN = "ca-app-pub-3940256099942544/9257395921"
        const val DEFAULT_ADAPTIVE_BANNER = "ca-app-pub-3940256099942544/9214589741"
        const val DEFAULT_FIXED_BANNER = "ca-app-pub-3940256099942544/6300978111"
        const val DEFAULT_REWARDED = "ca-app-pub-3940256099942544/5224354917"
        const val DEFAULT_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
        const val DEFAULT_REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"
        const val DEFAULT_NATIVE = "ca-app-pub-3940256099942544/2247696110"
        const val DEFAULT_SUPPORT_EMAIL = "support@gkerrowplaza.com"

        val ADMIN_EMAILS = setOf("skjiyaul842@gmail.com", "ggg@gmail.com")
    }
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val photoUrl: String = "",
    val totalCoinsEarned: Long = 0L,
    val coinBalance: Long = 0L,
    val bestLevel: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnnouncementDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val published: Boolean = false,
    val authorName: String = "Errow Plaza Team",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val notificationType: String = "SYSTEM",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SpinSegment(
    val coins: Int,
    val colorHex: String,
    val enabled: Boolean = true
)

data class ScratchRewardItem(
    val coins: Int,
    val enabled: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class RewardsConfigDoc(
    @DocumentId val id: String = "rewards",
    val spinEnabled: Boolean = true,
    val spinDailyLimit: Long = DEFAULT_SPIN_DAILY_LIMIT,
    val spinSegmentsList: List<SpinSegment> = emptyList(),
    val spinValues: List<Long> = DEFAULT_SPIN_VALUES,
    val spinColors: List<String> = DEFAULT_SPIN_COLORS,
    val scratchEnabled: Boolean = true,
    val scratchDailyLimit: Long = DEFAULT_SCRATCH_DAILY_LIMIT,
    val scratchRewardItems: List<ScratchRewardItem> = emptyList(),
    val scratchRewards: List<Long> = DEFAULT_SCRATCH_REWARDS,
    val dailyRewardsEnabled: Boolean = true,
    val dailyRewards: List<Long> = DEFAULT_DAILY_REWARDS,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeSpinDailyLimit: Int
        get() = spinDailyLimit.coerceIn(0L, MAX_DAILY_LIMIT).toInt()

    val safeScratchDailyLimit: Int
        get() = scratchDailyLimit.coerceIn(0L, MAX_DAILY_LIMIT).toInt()

    val safeSpinSegments: List<SpinSegment>
        get() {
            if (spinSegmentsList.size >= 2) {
                val enabledOnly = spinSegmentsList
                    .take(MAX_SPIN_SEGMENTS)
                    .filter { it.enabled && it.coins in 1..MAX_REWARD_COINS }
                return if (enabledOnly.size >= 2) enabledOnly else spinSegmentsList.take(MAX_SPIN_SEGMENTS)
            }
            val count = minOf(spinValues.size, MAX_SPIN_SEGMENTS)
            val parsed = (0 until count).mapNotNull { idx ->
                val coins = spinValues[idx].toInt()
                if (coins !in 1..MAX_REWARD_COINS) return@mapNotNull null
                val rawColor = spinColors.getOrNull(idx).orEmpty().trim()
                val validHex = RewardsConfigMapper.normalizeHexColor(rawColor)
                    ?: DEFAULT_SPIN_COLORS[idx % DEFAULT_SPIN_COLORS.size]
                SpinSegment(coins = coins, colorHex = validHex, enabled = true)
            }
            return if (parsed.size >= 2) parsed else DEFAULT_SPIN_SEGMENTS
        }

    val safeSpinValues: List<Int>
        get() = safeSpinSegments.map { it.coins }

    val safeScratchRewards: List<Int>
        get() {
            if (scratchRewardItems.isNotEmpty()) {
                val enabledOnly = scratchRewardItems
                    .take(MAX_SCRATCH_REWARDS)
                    .filter { it.enabled && it.coins in 1..MAX_REWARD_COINS }
                    .map { it.coins }
                if (enabledOnly.isNotEmpty()) return enabledOnly
            }
            val parsed = scratchRewards
                .take(MAX_SCRATCH_REWARDS)
                .mapNotNull { value -> value.toInt().takeIf { it in 1..MAX_REWARD_COINS } }
            return if (parsed.isNotEmpty()) parsed else DEFAULT_SCRATCH_REWARDS.map { it.toInt() }
        }

    val safeDailyRewards: List<Int>
        get() {
            val parsed = dailyRewards
                .take(DAILY_REWARD_DAYS)
                .mapNotNull { value -> value.toInt().takeIf { it in 1..MAX_REWARD_COINS } }
            return if (parsed.size == DAILY_REWARD_DAYS) parsed else DEFAULT_DAILY_REWARDS.map { it.toInt() }
        }

    companion object {
        const val DEFAULT_SPIN_DAILY_LIMIT = 3L
        const val DEFAULT_SCRATCH_DAILY_LIMIT = 3L
        const val MAX_DAILY_LIMIT = 100L
        const val MAX_SPIN_SEGMENTS = 12
        const val MAX_SCRATCH_REWARDS = 20
        const val DAILY_REWARD_DAYS = 7
        const val MAX_REWARD_COINS = 10000

        val DEFAULT_SPIN_VALUES = listOf(10L, 20L, 30L, 50L, 75L, 100L, 15L, 40L)
        val DEFAULT_SPIN_COLORS = listOf(
            "#0E74E7",
            "#F59E0B",
            "#10B981",
            "#8B5CF6",
            "#EF4444",
            "#F97316",
            "#06B6D4",
            "#EC4899"
        )
        val DEFAULT_SCRATCH_REWARDS = listOf(15L, 25L, 35L, 50L, 75L, 100L)
        val DEFAULT_DAILY_REWARDS = listOf(25L, 40L, 60L, 80L, 100L, 130L, 200L)
        val DEFAULT_SPIN_SEGMENTS = DEFAULT_SPIN_VALUES.mapIndexed { idx, value ->
            SpinSegment(coins = value.toInt(), colorHex = DEFAULT_SPIN_COLORS[idx], enabled = true)
        }
    }
}

object RewardsConfigMapper {
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun normalizeHexColor(raw: String): String? {
        val trimmed = raw.trim().uppercase()
        val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        return withHash.takeIf { HEX_COLOR_REGEX.matches(it) }
    }

    fun parseHexColorArgb(raw: String, fallbackArgb: Long = 0xFF0E74E7L): Long {
        val normalized = normalizeHexColor(raw) ?: return fallbackArgb
        val rgb = normalized.removePrefix("#").toLongOrNull(16) ?: return fallbackArgb
        return 0xFF000000L or rgb
    }

    fun fromMap(id: String, data: Map<String, Any?>, updatedAt: Timestamp? = null): RewardsConfigDoc {
        val spinLimit = (data["spinDailyLimit"] as? Number)?.toLong()
            ?.coerceIn(0L, RewardsConfigDoc.MAX_DAILY_LIMIT)
            ?: RewardsConfigDoc.DEFAULT_SPIN_DAILY_LIMIT
        val scratchLimit = (data["scratchDailyLimit"] as? Number)?.toLong()
            ?.coerceIn(0L, RewardsConfigDoc.MAX_DAILY_LIMIT)
            ?: RewardsConfigDoc.DEFAULT_SCRATCH_DAILY_LIMIT

        val rawSpinValues = (data["spinValues"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong()?.takeIf { v -> v in 1L..RewardsConfigDoc.MAX_REWARD_COINS.toLong() } }
            ?.take(RewardsConfigDoc.MAX_SPIN_SEGMENTS)
            .orEmpty()
        val rawSpinColors = (data["spinColors"] as? List<*>)
            ?.mapIndexed { idx, item ->
                val raw = item as? String ?: ""
                normalizeHexColor(raw) ?: RewardsConfigDoc.DEFAULT_SPIN_COLORS[idx % RewardsConfigDoc.DEFAULT_SPIN_COLORS.size]
            }
            ?.take(RewardsConfigDoc.MAX_SPIN_SEGMENTS)
            .orEmpty()

        val resolvedSpinValues = if (rawSpinValues.size >= 2) rawSpinValues else RewardsConfigDoc.DEFAULT_SPIN_VALUES
        val resolvedSpinColors = if (rawSpinValues.size >= 2) {
            resolvedSpinValues.indices.map { idx ->
                rawSpinColors.getOrNull(idx) ?: RewardsConfigDoc.DEFAULT_SPIN_COLORS[idx % RewardsConfigDoc.DEFAULT_SPIN_COLORS.size]
            }
        } else {
            RewardsConfigDoc.DEFAULT_SPIN_COLORS
        }
        val resolvedSegments = resolvedSpinValues.mapIndexed { idx, v ->
            SpinSegment(coins = v.toInt(), colorHex = resolvedSpinColors[idx], enabled = true)
        }

        val rawScratchRewards = (data["scratchRewards"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong()?.takeIf { v -> v in 1L..RewardsConfigDoc.MAX_REWARD_COINS.toLong() } }
            ?.take(RewardsConfigDoc.MAX_SCRATCH_REWARDS)
            .orEmpty()
        val resolvedScratchRewards = if (rawScratchRewards.isNotEmpty()) {
            rawScratchRewards
        } else {
            RewardsConfigDoc.DEFAULT_SCRATCH_REWARDS
        }

        val rawDailyRewards = (data["dailyRewards"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong()?.takeIf { v -> v in 1L..RewardsConfigDoc.MAX_REWARD_COINS.toLong() } }
            ?.take(RewardsConfigDoc.DAILY_REWARD_DAYS)
            .orEmpty()
        val resolvedDailyRewards = if (rawDailyRewards.size == RewardsConfigDoc.DAILY_REWARD_DAYS) {
            rawDailyRewards
        } else {
            RewardsConfigDoc.DEFAULT_DAILY_REWARDS
        }

        return RewardsConfigDoc(
            id = id,
            spinEnabled = (data["spinEnabled"] as? Boolean) ?: true,
            spinDailyLimit = spinLimit,
            spinSegmentsList = resolvedSegments,
            spinValues = resolvedSpinValues,
            spinColors = resolvedSpinColors,
            scratchEnabled = (data["scratchEnabled"] as? Boolean) ?: true,
            scratchDailyLimit = scratchLimit,
            scratchRewardItems = resolvedScratchRewards.map { ScratchRewardItem(it.toInt(), true) },
            scratchRewards = resolvedScratchRewards,
            dailyRewardsEnabled = (data["dailyRewardsEnabled"] as? Boolean) ?: true,
            dailyRewards = resolvedDailyRewards,
            updatedAt = updatedAt
        )
    }

    fun applySpinSettingsMap(base: RewardsConfigDoc, data: Map<String, Any?>): RewardsConfigDoc {
        val dailyFreeSpins = (data["dailyFreeSpins"] as? Number)?.toLong()
            ?.coerceIn(0L, RewardsConfigDoc.MAX_DAILY_LIMIT)
            ?: base.spinDailyLimit
        val isEnabled = (data["isEnabled"] as? Boolean) ?: true
        val parsedSegments = (data["rewards"] as? List<*>)
            ?.mapIndexedNotNull { idx, item ->
                val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
                val coins = (map["coins"] as? Number)?.toInt()
                    ?.takeIf { it in 1..RewardsConfigDoc.MAX_REWARD_COINS }
                    ?: return@mapIndexedNotNull null
                val hex = normalizeHexColor(map["colorHex"] as? String ?: "")
                    ?: RewardsConfigDoc.DEFAULT_SPIN_COLORS[idx % RewardsConfigDoc.DEFAULT_SPIN_COLORS.size]
                val enabled = (map["enabled"] as? Boolean) ?: true
                SpinSegment(coins = coins, colorHex = hex, enabled = enabled)
            }
            ?.take(RewardsConfigDoc.MAX_SPIN_SEGMENTS)
            .orEmpty()
        return if (parsedSegments.size >= 2) {
            base.copy(
                spinEnabled = isEnabled,
                spinDailyLimit = dailyFreeSpins,
                spinSegmentsList = parsedSegments,
                spinValues = parsedSegments.map { it.coins.toLong() },
                spinColors = parsedSegments.map { it.colorHex }
            )
        } else {
            base.copy(spinEnabled = isEnabled, spinDailyLimit = dailyFreeSpins)
        }
    }

    fun applyScratchSettingsMap(base: RewardsConfigDoc, data: Map<String, Any?>): RewardsConfigDoc {
        val dailyFreeScratch = (data["dailyFreeScratch"] as? Number)?.toLong()
            ?.coerceIn(0L, RewardsConfigDoc.MAX_DAILY_LIMIT)
            ?: base.scratchDailyLimit
        val isEnabled = (data["isEnabled"] as? Boolean) ?: true
        val parsedItems = (data["rewards"] as? List<*>)
            ?.mapNotNull { item ->
                when (item) {
                    is Map<*, *> -> {
                        val coins = (item["coins"] as? Number)?.toInt()
                            ?.takeIf { it in 1..RewardsConfigDoc.MAX_REWARD_COINS }
                            ?: return@mapNotNull null
                        val enabled = (item["enabled"] as? Boolean) ?: true
                        ScratchRewardItem(coins = coins, enabled = enabled)
                    }
                    is Number -> {
                        val coins = item.toInt()
                            .takeIf { it in 1..RewardsConfigDoc.MAX_REWARD_COINS }
                            ?: return@mapNotNull null
                        ScratchRewardItem(coins = coins, enabled = true)
                    }
                    else -> null
                }
            }
            ?.take(RewardsConfigDoc.MAX_SCRATCH_REWARDS)
            .orEmpty()
        return if (parsedItems.isNotEmpty()) {
            base.copy(
                scratchEnabled = isEnabled,
                scratchDailyLimit = dailyFreeScratch,
                scratchRewardItems = parsedItems,
                scratchRewards = parsedItems.map { it.coins.toLong() }
            )
        } else {
            base.copy(scratchEnabled = isEnabled, scratchDailyLimit = dailyFreeScratch)
        }
    }

    fun applyDailyRewardSettingsMap(base: RewardsConfigDoc, data: Map<String, Any?>): RewardsConfigDoc {
        val isEnabled = (data["isEnabled"] as? Boolean) ?: true
        val days = (1..RewardsConfigDoc.DAILY_REWARD_DAYS).map { day ->
            (data["day$day"] as? Number)?.toLong()
                ?.takeIf { it in 1L..RewardsConfigDoc.MAX_REWARD_COINS.toLong() }
                ?: base.dailyRewards.getOrElse(day - 1) { RewardsConfigDoc.DEFAULT_DAILY_REWARDS[day - 1] }
        }
        return base.copy(
            dailyRewardsEnabled = isEnabled,
            dailyRewards = days
        )
    }
}

fun DocumentSnapshot.toRewardsConfigDocSafe(): RewardsConfigDoc {
    val raw = data ?: return RewardsConfigDoc(id = id)
    return RewardsConfigMapper.fromMap(
        id = id,
        data = raw,
        updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    )
}
