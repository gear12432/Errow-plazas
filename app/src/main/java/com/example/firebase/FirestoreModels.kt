package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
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
    val apkDownloadUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeCoinsPerRupee: Int get() = coinsPerRupee.coerceIn(1L, 100000L).toInt()
    val safeMinWithdrawal: Int get() = minWithdrawalRupees.coerceIn(1L, 100000L).toInt()
    val safeMaxWithdrawal: Int get() = maxWithdrawalRupees.coerceIn(minWithdrawalRupees.coerceAtLeast(1L), 1000000L).toInt()
    val safeReferralBonusCoins: Int get() = referralBonusCoins.coerceIn(1L, 100000L).toInt()
    val safeLatestVersionCode: Int get() = latestVersionCode.coerceIn(1L, 100000L).toInt()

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
    }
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
