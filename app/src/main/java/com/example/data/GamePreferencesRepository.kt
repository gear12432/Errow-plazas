package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.PlazaThemeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.errowPlazaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "errow_plaza_wallet_v3_prefs"
)

enum class WalletTransactionType(val code: String) {
    LEVEL_REWARD("LEVEL_REWARD"),
    HINT_SPEND("HINT_SPEND"),
    CONTINUE_SPEND("CONTINUE_SPEND"),
    WITHDRAWAL_DEBIT("WITHDRAWAL_DEBIT"),
    WITHDRAWAL_REFUND("WITHDRAWAL_REFUND"),
    ADMIN_CREDIT("ADMIN_CREDIT"),
    ADMIN_DEBIT("ADMIN_DEBIT"),
    REFERRAL_BONUS("REFERRAL_BONUS"),
    SPIN_REWARD("SPIN_REWARD"),
    SCRATCH_REWARD("SCRATCH_REWARD"),
    DAILY_REWARD("DAILY_REWARD");

    companion object {
        fun fromCode(code: String?): WalletTransactionType =
            entries.firstOrNull { it.code == code } ?: LEVEL_REWARD
    }
}

enum class WalletTransactionStatus(val label: String) {
    CREDITED("Credited"),
    SPENT("Spent"),
    COMPLETED("Completed"),
    PENDING("Pending"),
    REJECTED("Rejected");

    companion object {
        fun fromName(name: String?): WalletTransactionStatus =
            entries.firstOrNull { it.name == name } ?: CREDITED
    }
}

data class WalletTransaction(
    val transactionId: String,
    val userId: String,
    val transactionType: WalletTransactionType,
    val title: String,
    val levelId: String,
    val levelNumber: Int,
    val rewardAmount: Int,
    val transactionDate: Long,
    val transactionStatus: WalletTransactionStatus
)

data class WalletSnapshot(
    val userId: String = "",
    val totalCoinBalance: Int = 0,
    val totalCoinsEarned: Int = 0,
    val totalCoinsSpent: Int = 0,
    val completedLevelIds: Set<String> = emptySet(),
    val claimedLevelIds: Set<String> = emptySet(),
    val pendingRewardLevel: Int? = null,
    val transactions: List<WalletTransaction> = emptyList()
)

data class PlayerProfile(
    val currentLevel: Int = 1,
    val bestLevel: Int = 1,
    val freeHints: Int = 3,
    val bestCombo: Int = 0,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val displayName: String = "Player",
    val avatarPreset: String = "DEFAULT",
    val avatarBase64: String = "",
    val totalArrowsCompleted: Int = 0,
    val totalGamesPlayed: Int = 0,
    val totalGamesWon: Int = 0,
    val totalPlayTimeSeconds: Long = 0L,
    val unlockedAchievements: Set<String> = emptySet(),
    val themeOption: PlazaThemeOption = PlazaThemeOption.CLASSIC_CLEAN,
    val wallet: WalletSnapshot = WalletSnapshot()
)

sealed interface ClaimRewardResult {
    data class Success(
        val levelNumber: Int,
        val creditedAmount: Int,
        val newBalance: Int,
        val transaction: WalletTransaction
    ) : ClaimRewardResult

    data object AlreadyClaimed : ClaimRewardResult
    data object NotEligible : ClaimRewardResult
}

sealed interface SpendCoinsResult {
    data class Success(val newBalance: Int, val transaction: WalletTransaction) : SpendCoinsResult
    data object InsufficientBalance : SpendCoinsResult
}

/**
 * Authoritative local persistent Wallet & Progress repository backed by Jetpack DataStore.
 * Every balance mutation, level completion verification, duplicate-claim check, and
 * transaction log write executes inside a single atomic `dataStore.edit` transaction.
 */
class GamePreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.errowPlazaDataStore

    val profileFlow: Flow<PlayerProfile> = dataStore.data.map { prefs ->
        val userId = prefs[KEY_USER_ID].orEmpty()
        val balance = (prefs[KEY_WALLET_BALANCE] ?: 0).coerceAtLeast(0)
        val earned = (prefs[KEY_WALLET_EARNED] ?: 0).coerceAtLeast(0)
        val spent = (prefs[KEY_WALLET_SPENT] ?: 0).coerceAtLeast(0)
        val completed = prefs[KEY_COMPLETED_LEVELS] ?: emptySet()
        val claimed = prefs[KEY_CLAIMED_LEVELS] ?: emptySet()
        val pendingLevel = prefs[KEY_PENDING_REWARD_LEVEL]?.takeIf { it > 0 }
        val txns = decodeTransactions(prefs[KEY_TRANSACTIONS_JSON])

        PlayerProfile(
            currentLevel = (prefs[KEY_CURRENT_LEVEL] ?: 1).coerceAtLeast(1),
            bestLevel = (prefs[KEY_BEST_LEVEL] ?: 1).coerceAtLeast(1),
            freeHints = (prefs[KEY_FREE_HINTS] ?: 3).coerceAtLeast(0),
            bestCombo = (prefs[KEY_BEST_COMBO] ?: 0).coerceAtLeast(0),
            soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
            musicEnabled = prefs[KEY_MUSIC_ENABLED] ?: true,
            vibrationEnabled = prefs[KEY_VIBRATION_ENABLED] ?: true,
            displayName = prefs[KEY_DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Player",
            avatarPreset = prefs[KEY_AVATAR_PRESET]?.takeIf { it.isNotBlank() } ?: "DEFAULT",
            avatarBase64 = prefs[KEY_AVATAR_BASE64].orEmpty(),
            totalArrowsCompleted = (prefs[KEY_TOTAL_ARROWS_COMPLETED] ?: 0).coerceAtLeast(0),
            totalGamesPlayed = (prefs[KEY_TOTAL_GAMES_PLAYED] ?: 0).coerceAtLeast(0),
            totalGamesWon = (prefs[KEY_TOTAL_GAMES_WON] ?: 0).coerceAtLeast(0),
            totalPlayTimeSeconds = (prefs[KEY_TOTAL_PLAY_TIME_SECONDS] ?: 0).coerceAtLeast(0).toLong(),
            unlockedAchievements = prefs[KEY_UNLOCKED_ACHIEVEMENTS] ?: emptySet(),
            themeOption = PlazaThemeOption.fromId(prefs[KEY_THEME_ID]),
            wallet = WalletSnapshot(
                userId = userId,
                totalCoinBalance = balance,
                totalCoinsEarned = earned,
                totalCoinsSpent = spent,
                completedLevelIds = completed,
                claimedLevelIds = claimed,
                pendingRewardLevel = pendingLevel,
                transactions = txns
            )
        )
    }

    /**
     * Ensures a persistent guest userId is initialized once and never reset across restarts.
     */
    suspend fun ensureUserInitialized(): String {
        var resolvedId = ""
        dataStore.edit { prefs ->
            val existing = prefs[KEY_USER_ID]
            if (existing.isNullOrBlank()) {
                val created = "guest_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                prefs[KEY_USER_ID] = created
                resolvedId = created
            } else {
                resolvedId = existing
            }
        }
        return resolvedId
    }

    /**
     * Records a genuine level completion atomically WITHOUT crediting coins yet.
     * If the level has not yet been claimed, stores it as pending so closing the dialog
     * or restarting the app preserves reward eligibility.
     */
    suspend fun recordLevelCompleted(
        levelNumber: Int,
        bestCombo: Int,
        grantBonusHint: Boolean
    ): Boolean {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val levelId = levelIdFor(safeLevel)
        var isAlreadyClaimed = false

        dataStore.edit { prefs ->
            if (prefs[KEY_USER_ID].isNullOrBlank()) {
                prefs[KEY_USER_ID] = "guest_${UUID.randomUUID().toString().replace("-", "").take(10)}"
            }
            val completed = (prefs[KEY_COMPLETED_LEVELS] ?: emptySet()).toMutableSet()
            completed.add(levelId)
            prefs[KEY_COMPLETED_LEVELS] = completed

            val claimed = prefs[KEY_CLAIMED_LEVELS] ?: emptySet()
            isAlreadyClaimed = levelId in claimed

            // Keep pending reward active until explicitly claimed
            if (!isAlreadyClaimed) {
                prefs[KEY_PENDING_REWARD_LEVEL] = safeLevel
            }

            val prevBest = prefs[KEY_BEST_LEVEL] ?: 1
            if (safeLevel + 1 > prevBest) {
                prefs[KEY_BEST_LEVEL] = safeLevel + 1
            }

            val prevCombo = prefs[KEY_BEST_COMBO] ?: 0
            if (bestCombo > prevCombo) {
                prefs[KEY_BEST_COMBO] = bestCombo
            }

            if (grantBonusHint && !isAlreadyClaimed) {
                val currentHints = prefs[KEY_FREE_HINTS] ?: 3
                prefs[KEY_FREE_HINTS] = currentHints + 1
            }
        }
        return isAlreadyClaimed
    }

    /**
     * Atomically verifies completion + checks duplicate claim protection + credits authoritative
     * reward coins + appends immutable transaction history entry.
     */
    suspend fun claimLevelReward(levelNumber: Int): ClaimRewardResult {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val levelId = levelIdFor(safeLevel)
        val txnId = "txn_reward_$levelId"
        val rewardAmount = rewardAmountForLevel(safeLevel)

        var result: ClaimRewardResult = ClaimRewardResult.NotEligible

        dataStore.edit { prefs ->
            val userId = prefs[KEY_USER_ID]?.takeIf { it.isNotBlank() }
                ?: "guest_${UUID.randomUUID().toString().replace("-", "").take(10)}".also {
                    prefs[KEY_USER_ID] = it
                }

            val completed = prefs[KEY_COMPLETED_LEVELS] ?: emptySet()
            val claimed = (prefs[KEY_CLAIMED_LEVELS] ?: emptySet()).toMutableSet()
            val existingTxns = decodeTransactions(prefs[KEY_TRANSACTIONS_JSON]).toMutableList()

            if (levelId !in completed) {
                result = ClaimRewardResult.NotEligible
                return@edit
            }

            if (levelId in claimed || existingTxns.any { it.transactionId == txnId }) {
                // Ensure pending flag is cleared if already claimed
                if (prefs[KEY_PENDING_REWARD_LEVEL] == safeLevel) {
                    prefs.remove(KEY_PENDING_REWARD_LEVEL)
                }
                result = ClaimRewardResult.AlreadyClaimed
                return@edit
            }

            val prevBalance = (prefs[KEY_WALLET_BALANCE] ?: 0).coerceAtLeast(0)
            val prevEarned = (prefs[KEY_WALLET_EARNED] ?: 0).coerceAtLeast(0)
            val newBalance = prevBalance + rewardAmount
            val newEarned = prevEarned + rewardAmount

            val txn = WalletTransaction(
                transactionId = txnId,
                userId = userId,
                transactionType = WalletTransactionType.LEVEL_REWARD,
                title = "Level $safeLevel Reward",
                levelId = levelId,
                levelNumber = safeLevel,
                rewardAmount = rewardAmount,
                transactionDate = System.currentTimeMillis(),
                transactionStatus = WalletTransactionStatus.CREDITED
            )

            existingTxns.add(0, txn)
            claimed.add(levelId)

            prefs[KEY_WALLET_BALANCE] = newBalance
            prefs[KEY_WALLET_EARNED] = newEarned
            prefs[KEY_CLAIMED_LEVELS] = claimed
            prefs[KEY_TRANSACTIONS_JSON] = encodeTransactions(existingTxns)
            if (prefs[KEY_PENDING_REWARD_LEVEL] == safeLevel) {
                prefs.remove(KEY_PENDING_REWARD_LEVEL)
            }

            result = ClaimRewardResult.Success(
                levelNumber = safeLevel,
                creditedAmount = rewardAmount,
                newBalance = newBalance,
                transaction = txn
            )
        }

        return result
    }

    /**
     * Atomically spends coins (e.g., Hint or Continue) while enforcing non-negative balance
     * and recording a spend transaction entry.
     */
    suspend fun spendCoins(
        amount: Int,
        type: WalletTransactionType,
        title: String,
        levelNumber: Int
    ): SpendCoinsResult {
        if (amount <= 0) return SpendCoinsResult.InsufficientBalance
        var result: SpendCoinsResult = SpendCoinsResult.InsufficientBalance

        dataStore.edit { prefs ->
            val prevBalance = (prefs[KEY_WALLET_BALANCE] ?: 0).coerceAtLeast(0)
            if (prevBalance < amount) {
                result = SpendCoinsResult.InsufficientBalance
                return@edit
            }

            val userId = prefs[KEY_USER_ID]?.takeIf { it.isNotBlank() }
                ?: "guest_${UUID.randomUUID().toString().replace("-", "").take(10)}".also {
                    prefs[KEY_USER_ID] = it
                }

            val newBalance = prevBalance - amount
            val newSpent = (prefs[KEY_WALLET_SPENT] ?: 0).coerceAtLeast(0) + amount
            val txn = WalletTransaction(
                transactionId = "txn_spend_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                userId = userId,
                transactionType = type,
                title = title,
                levelId = levelIdFor(levelNumber),
                levelNumber = levelNumber,
                rewardAmount = amount,
                transactionDate = System.currentTimeMillis(),
                transactionStatus = WalletTransactionStatus.SPENT
            )
            val txns = decodeTransactions(prefs[KEY_TRANSACTIONS_JSON]).toMutableList()
            txns.add(0, txn)

            prefs[KEY_WALLET_BALANCE] = newBalance
            prefs[KEY_WALLET_SPENT] = newSpent
            prefs[KEY_TRANSACTIONS_JSON] = encodeTransactions(txns)

            result = SpendCoinsResult.Success(newBalance = newBalance, transaction = txn)
        }

        return result
    }

    suspend fun advanceCurrentLevel(nextLevel: Int) {
        val safe = nextLevel.coerceAtLeast(1)
        dataStore.edit { prefs ->
            prefs[KEY_CURRENT_LEVEL] = safe
            val prevBest = prefs[KEY_BEST_LEVEL] ?: 1
            if (safe > prevBest) {
                prefs[KEY_BEST_LEVEL] = safe
            }
        }
    }

    suspend fun decrementFreeHint() {
        dataStore.edit { prefs ->
            val current = (prefs[KEY_FREE_HINTS] ?: 3).coerceAtLeast(0)
            if (current > 0) {
                prefs[KEY_FREE_HINTS] = current - 1
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_MUSIC_ENABLED] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun setTheme(themeOption: PlazaThemeOption) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_ID] = themeOption.id
        }
    }

    suspend fun saveProfileIdentity(displayName: String, avatarPreset: String, avatarBase64: String) {
        dataStore.edit { prefs ->
            if (displayName.isNotBlank()) prefs[KEY_DISPLAY_NAME] = displayName.trim().take(100)
            prefs[KEY_AVATAR_PRESET] = avatarPreset.ifBlank { "DEFAULT" }.take(40)
            prefs[KEY_AVATAR_BASE64] = avatarBase64.take(45000)
        }
    }

    suspend fun syncStatsCache(
        currentLevel: Int,
        bestLevel: Int,
        totalArrowsCompleted: Int,
        totalGamesPlayed: Int,
        totalGamesWon: Int,
        totalPlayTimeSeconds: Long,
        unlockedAchievements: Set<String>
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_CURRENT_LEVEL] = currentLevel.coerceAtLeast(1)
            prefs[KEY_BEST_LEVEL] = bestLevel.coerceAtLeast(1)
            prefs[KEY_TOTAL_ARROWS_COMPLETED] = totalArrowsCompleted.coerceAtLeast(0)
            prefs[KEY_TOTAL_GAMES_PLAYED] = totalGamesPlayed.coerceAtLeast(0)
            prefs[KEY_TOTAL_GAMES_WON] = totalGamesWon.coerceAtLeast(0)
            prefs[KEY_TOTAL_PLAY_TIME_SECONDS] = totalPlayTimeSeconds.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            prefs[KEY_UNLOCKED_ACHIEVEMENTS] = unlockedAchievements
        }
    }

    /**
     * Resets game progression & board stats only. NEVER resets coin wallet balance or transaction history.
     */
    suspend fun resetGameProgressOnly() {
        dataStore.edit { prefs ->
            prefs[KEY_CURRENT_LEVEL] = 1
            prefs[KEY_BEST_LEVEL] = 1
            prefs[KEY_BEST_COMBO] = 0
            prefs[KEY_FREE_HINTS] = 3
            prefs[KEY_COMPLETED_LEVELS] = emptySet()
            prefs[KEY_TOTAL_ARROWS_COMPLETED] = 0
            prefs[KEY_TOTAL_GAMES_PLAYED] = 0
            prefs[KEY_TOTAL_GAMES_WON] = 0
            prefs[KEY_TOTAL_PLAY_TIME_SECONDS] = 0
            prefs[KEY_UNLOCKED_ACHIEVEMENTS] = emptySet()
            prefs.remove(KEY_PENDING_REWARD_LEVEL)
        }
    }

    private fun encodeTransactions(list: List<WalletTransaction>): String {
        val arr = JSONArray()
        // Keep up to 200 most recent transactions for crisp performance
        for (txn in list.take(200)) {
            val obj = JSONObject().apply {
                put("transactionId", txn.transactionId)
                put("userId", txn.userId)
                put("transactionType", txn.transactionType.code)
                put("title", txn.title)
                put("levelId", txn.levelId)
                put("levelNumber", txn.levelNumber)
                put("rewardAmount", txn.rewardAmount)
                put("transactionDate", txn.transactionDate)
                put("transactionStatus", txn.transactionStatus.name)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeTransactions(raw: String?): List<WalletTransaction> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WalletTransaction(
                            transactionId = obj.optString("transactionId"),
                            userId = obj.optString("userId"),
                            transactionType = WalletTransactionType.fromCode(obj.optString("transactionType")),
                            title = obj.optString("title"),
                            levelId = obj.optString("levelId"),
                            levelNumber = obj.optInt("levelNumber", 1),
                            rewardAmount = obj.optInt("rewardAmount", 0),
                            transactionDate = obj.optLong("transactionDate", 0L),
                            transactionStatus = WalletTransactionStatus.fromName(obj.optString("transactionStatus"))
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private val KEY_USER_ID = stringPreferencesKey("wallet_user_id")
        private val KEY_WALLET_BALANCE = intPreferencesKey("wallet_total_balance")
        private val KEY_WALLET_EARNED = intPreferencesKey("wallet_total_earned")
        private val KEY_WALLET_SPENT = intPreferencesKey("wallet_total_spent")
        private val KEY_COMPLETED_LEVELS = stringSetPreferencesKey("wallet_completed_level_ids")
        private val KEY_CLAIMED_LEVELS = stringSetPreferencesKey("wallet_claimed_level_ids")
        private val KEY_PENDING_REWARD_LEVEL = intPreferencesKey("wallet_pending_reward_level")
        private val KEY_TRANSACTIONS_JSON = stringPreferencesKey("wallet_transactions_json")

        private val KEY_CURRENT_LEVEL = intPreferencesKey("current_level")
        private val KEY_BEST_LEVEL = intPreferencesKey("best_level")
        private val KEY_FREE_HINTS = intPreferencesKey("free_hints")
        private val KEY_BEST_COMBO = intPreferencesKey("best_combo")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        private val KEY_VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        private val KEY_AVATAR_PRESET = stringPreferencesKey("profile_avatar_preset")
        private val KEY_AVATAR_BASE64 = stringPreferencesKey("profile_avatar_base64")
        private val KEY_TOTAL_ARROWS_COMPLETED = intPreferencesKey("profile_total_arrows_completed")
        private val KEY_TOTAL_GAMES_PLAYED = intPreferencesKey("profile_total_games_played")
        private val KEY_TOTAL_GAMES_WON = intPreferencesKey("profile_total_games_won")
        private val KEY_TOTAL_PLAY_TIME_SECONDS = intPreferencesKey("profile_total_play_time_seconds")
        private val KEY_UNLOCKED_ACHIEVEMENTS = stringSetPreferencesKey("profile_unlocked_achievements")
        private val KEY_THEME_ID = stringPreferencesKey("theme_id")

        fun levelIdFor(levelNumber: Int): String = "level_${levelNumber.coerceAtLeast(1)}"

        /**
         * Configurable level completion coin reward formula:
         * Level 1 = 10 Coins, Level 2 = 15 Coins, Level 3 = 20 Coins, Level 4 = 25 Coins, Level 5 = 30 Coins...
         */
        fun rewardAmountForLevel(levelNumber: Int): Int {
            val safe = levelNumber.coerceAtLeast(1)
            return 10 + (safe - 1) * 5
        }
    }
}
