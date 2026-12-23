package com.gkerrowplazaadmin.plaza.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AdminUserRecord(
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
    val deviceId: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val referralCount: Long = 0L,
    val referralEarningsCoins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminBankAccountRecord(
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
data class AdminWalletTransactionRecord(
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
data class AdminWithdrawalRecord(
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
data class AdminAdMobConfig(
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
        const val DEFAULT_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val DEFAULT_APP_OPEN = "ca-app-pub-3940256099942544/9257395921"
        const val DEFAULT_ADAPTIVE_BANNER = "ca-app-pub-3940256099942544/9214589741"
        const val DEFAULT_FIXED_BANNER = "ca-app-pub-3940256099942544/6300978111"
        const val DEFAULT_REWARDED = "ca-app-pub-3940256099942544/5224354917"
        const val DEFAULT_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
        const val DEFAULT_REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"
        const val DEFAULT_NATIVE = "ca-app-pub-3940256099942544/2247696110"
        const val DEFAULT_SUPPORT_EMAIL = "support@gkerrowplaza.com"

        val AUTHORIZED_ADMIN_EMAILS = setOf("skjiyaul842@gmail.com", "ggg@gmail.com")
    }
}

@Keep
@IgnoreExtraProperties
data class AdminAppSettings(
    @DocumentId val id: String = "",
    val appName: String = DEFAULT_APP_NAME,
    val appLogoPreset: String = DEFAULT_LOGO_PRESET,
    val appLogoUrl: String = "",
    val coinsPerRupee: Long = DEFAULT_COINS_PER_RUPEE,
    val minWithdrawalRupees: Long = DEFAULT_MIN_WITHDRAWAL_RS,
    val maxWithdrawalRupees: Long = DEFAULT_MAX_WITHDRAWAL_RS,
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
    companion object {
        const val DEFAULT_APP_NAME = "GK Errow plaza"
        const val DEFAULT_LOGO_PRESET = "DEFAULT"
        const val DEFAULT_COINS_PER_RUPEE = 1000L
        const val DEFAULT_MIN_WITHDRAWAL_RS = 10L
        const val DEFAULT_MAX_WITHDRAWAL_RS = 100L
        const val DEFAULT_REFERRAL_BONUS_COINS = 200L
        const val DEFAULT_VERSION_CODE = 1L
        const val DEFAULT_VERSION_NAME = "1.0"
        const val USER_APP_PACKAGE = "com.gkerrowplaza.plaza"

        val LOGO_PRESETS = listOf(
            "DEFAULT" to "Original Arrow Icon",
            "GOLD_TROPHY" to "Golden Trophy Emblem",
            "ROYAL_BLUE" to "Royal Blue Arrow",
            "EMERALD_CROWN" to "Emerald Star Crest"
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AdminAppUpdateRecord(
    @DocumentId val id: String = "app_update",
    val published: Boolean = false,
    val versionName: String = AdminAppSettings.DEFAULT_VERSION_NAME,
    val versionCode: Long = AdminAppSettings.DEFAULT_VERSION_CODE,
    val apkUrl: String = "",
    val updateMessage: String = "",
    val forceUpdate: Boolean = false,
    val targetPackage: String = AdminAppSettings.USER_APP_PACKAGE,
    val publishedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val existsOnServer: Boolean = false
)

data class AdminUpdateDiagnostics(
    val firebaseConnected: Boolean = false,
    val isCheckingConnection: Boolean = false,
    val serverVerified: Boolean = false,
    val projectId: String = "",
    val databaseId: String = "",
    val collectionDocumentPath: String = "app_config/app_update",
    val fallbackDocumentPath: String = "app_config/settings",
    val lastPublishedVersionName: String = "",
    val lastPublishedVersionCode: Long = 0L,
    val lastPublishedApkUrl: String = "",
    val publishedStatus: Boolean = false,
    val forceUpdate: Boolean = false,
    val publishedAtMillis: Long? = null,
    val lastPublishError: String? = null,
    val userUpdateCheckStatus: String = "Checking Firebase update document..."
)

@Keep
@IgnoreExtraProperties
data class AdminSupportChatRecord(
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
data class AdminSupportMessageRecord(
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
data class AdminAnnouncementRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val body: String = "",
    val published: Boolean = false,
    val authorName: String = "Errow Plaza Team",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminSpinSegment(
    val coins: Int,
    val colorHex: String,
    val enabled: Boolean = true
)

data class AdminScratchRewardItem(
    val coins: Int,
    val enabled: Boolean = true
)

enum class AdminGameSettingsSubScreen {
    HUB,
    SPIN,
    SCRATCH,
    DAILY_REWARD
}

@Keep
@IgnoreExtraProperties
data class AdminRewardsConfig(
    @DocumentId val id: String = "rewards",
    val spinEnabled: Boolean = true,
    val spinDailyLimit: Long = DEFAULT_SPIN_DAILY_LIMIT,
    val spinSegmentsList: List<AdminSpinSegment> = emptyList(),
    val spinValues: List<Long> = DEFAULT_SPIN_VALUES,
    val spinColors: List<String> = DEFAULT_SPIN_COLORS,
    val scratchEnabled: Boolean = true,
    val scratchDailyLimit: Long = DEFAULT_SCRATCH_DAILY_LIMIT,
    val scratchRewardItems: List<AdminScratchRewardItem> = emptyList(),
    val scratchRewards: List<Long> = DEFAULT_SCRATCH_REWARDS,
    val dailyRewardsEnabled: Boolean = true,
    val dailyRewards: List<Long> = DEFAULT_DAILY_REWARDS,
    val spinUpdatedAt: Timestamp? = null,
    val scratchUpdatedAt: Timestamp? = null,
    val dailyUpdatedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSpinSegments(): List<AdminSpinSegment> {
        if (spinSegmentsList.size >= 2) {
            return spinSegmentsList.take(MAX_SPIN_SEGMENTS).mapIndexed { idx, seg ->
                val hex = normalizeHexColor(seg.colorHex)
                    ?: DEFAULT_SPIN_COLORS[idx % DEFAULT_SPIN_COLORS.size]
                seg.copy(
                    coins = seg.coins.coerceIn(1, MAX_REWARD_COINS),
                    colorHex = hex
                )
            }
        }
        val count = minOf(spinValues.size, MAX_SPIN_SEGMENTS)
        val parsed = (0 until count).mapNotNull { idx ->
            val coins = spinValues[idx].toInt()
            if (coins !in 1..MAX_REWARD_COINS) return@mapNotNull null
            val hex = normalizeHexColor(spinColors.getOrNull(idx).orEmpty())
                ?: DEFAULT_SPIN_COLORS[idx % DEFAULT_SPIN_COLORS.size]
            AdminSpinSegment(coins = coins, colorHex = hex, enabled = true)
        }
        return if (parsed.size >= 2) parsed else DEFAULT_SPIN_SEGMENTS
    }

    fun toScratchRewardItems(): List<AdminScratchRewardItem> {
        if (scratchRewardItems.isNotEmpty()) {
            return scratchRewardItems
                .take(MAX_SCRATCH_REWARDS)
                .filter { it.coins in 1..MAX_REWARD_COINS }
                .ifEmpty { DEFAULT_SCRATCH_REWARDS.map { AdminScratchRewardItem(it.toInt(), true) } }
        }
        return toScratchRewardList().map { AdminScratchRewardItem(coins = it, enabled = true) }
    }

    fun toScratchRewardList(): List<Int> {
        val parsed = scratchRewards
            .take(MAX_SCRATCH_REWARDS)
            .mapNotNull { value -> value.toInt().takeIf { it in 1..MAX_REWARD_COINS } }
        return if (parsed.isNotEmpty()) parsed else DEFAULT_SCRATCH_REWARDS.map { it.toInt() }
    }

    fun toDailyRewardList(): List<Int> {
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

        private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        val PRESET_COLORS = listOf(
            "#0E74E7",
            "#F59E0B",
            "#10B981",
            "#8B5CF6",
            "#EF4444",
            "#F97316",
            "#06B6D4",
            "#EC4899",
            "#14B8A6",
            "#6366F1",
            "#84CC16",
            "#0F172A"
        )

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
        val DEFAULT_SPIN_SEGMENTS = DEFAULT_SPIN_VALUES.mapIndexed { idx, v ->
            AdminSpinSegment(coins = v.toInt(), colorHex = DEFAULT_SPIN_COLORS[idx], enabled = true)
        }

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
    }
}

enum class AdminSection(val title: String) {
    DASHBOARD("Dashboard"),
    USERS("User Management"),
    WITHDRAWALS("Withdrawals"),
    ADMOB("AdMob Ads"),
    NEWS("News & Updates"),
    CONTACT_US("Contact Us"),
    APP_UPDATE("App Update"),
    SETTINGS("Settings"),
    GAME_SETTINGS("Game Settings")
}

