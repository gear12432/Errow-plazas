package com.gkerrowplazaadmin.plaza.data

import android.content.Context
import android.util.Log
import com.gkerrowplazaadmin.plaza.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Authoritative Admin Firestore Repository.
 * Always connects to the shared provisioned database (`R.string.firestore_database_id`), never `(default)`.
 */
class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val configuredDatabaseId: String = ""
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        configuredDatabaseId = context.applicationContext.getString(R.string.firestore_database_id)
    )

    fun getFirebaseTargetInfo(): Pair<String, String> {
        val projectId = runCatching { FirebaseApp.getInstance().options.projectId.orEmpty() }
            .getOrDefault("")
        return projectId to configuredDatabaseId
    }

    suspend fun verifyAdminAccess(user: FirebaseUser): Boolean {
        val email = user.email?.lowercase()?.trim().orEmpty()
        if (email in AdminAdMobConfig.AUTHORIZED_ADMIN_EMAILS) return true
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            false
        }
    }

    fun observeAllUsers(adminUid: String): Flow<List<AdminUserRecord>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminUserRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllWithdrawals(adminUid: String): Flow<List<AdminWithdrawalRecord>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminWithdrawalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdMobConfig(adminUid: String): Flow<AdminAdMobConfig> = flow {
        val path = "app_config/admob"
        emitAll(
            db.collection("app_config").document("admob")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminAdMobConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AdminAdMobConfig()
                    } else {
                        AdminAdMobConfig()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(AdminAdMobConfig())
                }
        )
    }

    suspend fun setUserBlockStatus(userId: String, block: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            require(userId.isNotBlank()) { "Invalid user ID" }
            db.collection("users").document(userId)
                .update(
                    mapOf(
                        "accountStatus" to if (block) "BLOCKED" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccount(userId: String, deviceId: String = ""): Result<Unit> {
        val path = "users/$userId"
        return try {
            require(userId.isNotBlank()) { "Invalid user ID" }
            db.collection("users").document(userId).delete().await()
            if (deviceId.isNotBlank()) {
                runCatching {
                    db.collection("device_registrations").document(deviceId).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun releaseDeviceRegistration(deviceId: String): Result<Unit> {
        val path = "device_registrations/$deviceId"
        return try {
            require(deviceId.isNotBlank()) { "No device ID recorded for this user" }
            db.collection("device_registrations").document(deviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically credits (`deltaCoins > 0`) or debits (`deltaCoins < 0`) a user's coin balance
     * and writes an audit transaction entry into `/users/{userId}/transactions/{txnId}`.
     */
    suspend fun adjustUserBalance(userId: String, deltaCoins: Long, note: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            require(userId.isNotBlank()) { "Invalid user ID" }
            require(deltaCoins != 0L) { "Coin adjustment must be non-zero" }
            val userRef = db.collection("users").document(userId)
            val txnId = "txn_admin_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val txnRef = userRef.collection("transactions").document(txnId)
            val isCredit = deltaCoins > 0L
            val cleanTitle = note.trim().ifBlank {
                if (isCredit) "Admin Coin Credit" else "Admin Coin Debit"
            }.take(120)

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val user = snap.toObject(AdminUserRecord::class.java)
                    ?: throw IllegalStateException("User not found")
                val newBalance = (user.coinBalance + deltaCoins).coerceAtLeast(0L)
                val newEarned = if (isCredit) user.totalCoinsEarned + deltaCoins else user.totalCoinsEarned
                val newSpent = if (!isCredit) user.totalCoinsSpent + (-deltaCoins) else user.totalCoinsSpent

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsEarned" to newEarned,
                        "totalCoinsSpent" to newSpent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txnRef,
                    mapOf(
                        "userId" to userId,
                        "transactionType" to if (isCredit) "ADMIN_CREDIT" else "ADMIN_DEBIT",
                        "title" to cleanTitle,
                        "levelNumber" to 0L,
                        "coinAmount" to deltaCoins,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifRef = userRef.collection("notifications")
                    .document("notif_bal_${UUID.randomUUID().toString().replace("-", "").take(12)}")
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to userId,
                        "title" to if (isCredit) "Coins Credited!" else "Wallet Updated",
                        "message" to if (isCredit) {
                            "+$deltaCoins coins added to your wallet. $cleanTitle".take(500)
                        } else {
                            "${-deltaCoins} coins deducted from your wallet. $cleanTitle".take(500)
                        },
                        "notificationType" to "REWARD",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Updates a withdrawal status (`PENDING` -> `SUCCESS` / `REJECTED` / `PENDING`):
     * - When moving to `SUCCESS`, increments the user's `totalWithdrawnRupees`.
     * - When moving from `PENDING` to `REJECTED`, automatically refunds `coinsDeducted` back to the user's wallet
     *   and logs a `WITHDRAWAL_REFUND` ledger transaction!
     */
    suspend fun updateWithdrawalStatus(
        withdrawal: AdminWithdrawalRecord,
        newStatus: String,
        adminNote: String
    ): Result<Unit> {
        val path = "withdrawals/${withdrawal.id}"
        return try {
            require(withdrawal.id.isNotBlank()) { "Invalid withdrawal ID" }
            require(newStatus in setOf("PENDING", "SUCCESS", "REJECTED")) { "Invalid status" }
            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val userRef = db.collection("users").document(withdrawal.userId)
            val refundTxnId = "txn_refund_${withdrawal.id}"
            val refundTxnRef = userRef.collection("transactions").document(refundTxnId)
            val cleanNote = adminNote.trim().take(200)

            db.runTransaction { tx ->
                val wdSnap = tx.get(wdRef)
                val currentWd = wdSnap.toObject(AdminWithdrawalRecord::class.java)
                    ?: throw IllegalStateException("Withdrawal record no longer exists")
                val userSnap = tx.get(userRef)
                val user = userSnap.toObject(AdminUserRecord::class.java)

                val oldStatus = currentWd.status
                tx.update(
                    wdRef,
                    mapOf(
                        "status" to newStatus,
                        "adminNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (user != null && oldStatus != newStatus) {
                    if (newStatus == "SUCCESS" && oldStatus != "SUCCESS") {
                        tx.update(
                            userRef,
                            mapOf(
                                "totalWithdrawnRupees" to (user.totalWithdrawnRupees + currentWd.amountRupees),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (newStatus == "REJECTED" && oldStatus == "PENDING") {
                        val refundedBalance = user.coinBalance + currentWd.coinsDeducted
                        tx.update(
                            userRef,
                            mapOf(
                                "coinBalance" to refundedBalance,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            refundTxnRef,
                            mapOf(
                                "userId" to currentWd.userId,
                                "transactionType" to "WITHDRAWAL_REFUND",
                                "title" to "Withdrawal ₹${currentWd.amountRupees} Refunded",
                                "levelNumber" to 0L,
                                "coinAmount" to currentWd.coinsDeducted,
                                "status" to "COMPLETED",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    val notifRef = userRef.collection("notifications")
                        .document("notif_wd_${currentWd.id.take(24)}_${newStatus.lowercase()}")
                    val notifTitle = when (newStatus) {
                        "SUCCESS" -> "Withdrawal Paid! ₹${currentWd.amountRupees}"
                        "REJECTED" -> "Withdrawal Rejected & Refunded"
                        else -> "Withdrawal Status Updated"
                    }
                    val notifBody = when (newStatus) {
                        "SUCCESS" -> "Your withdrawal of ₹${currentWd.amountRupees} has been paid.${if (cleanNote.isNotBlank()) " Note: $cleanNote" else ""}"
                        "REJECTED" -> "Your ₹${currentWd.amountRupees} request was rejected and ${currentWd.coinsDeducted} coins were refunded.${if (cleanNote.isNotBlank()) " Note: $cleanNote" else ""}"
                        else -> "Your ₹${currentWd.amountRupees} withdrawal is now $newStatus."
                    }
                    tx.set(
                        notifRef,
                        mapOf(
                            "userId" to currentWd.userId,
                            "title" to notifTitle.take(120),
                            "message" to notifBody.take(500),
                            "notificationType" to "WITHDRAWAL",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdMobConfig(config: AdminAdMobConfig): Result<Unit> {
        val path = "app_config/admob"
        return try {
            val payload = mapOf(
                "adsEnabled" to config.adsEnabled,
                "appId" to config.appId.trim().take(120),
                "appOpenUnitId" to config.appOpenUnitId.trim().take(120),
                "anchoredAdaptiveBannerUnitId" to config.anchoredAdaptiveBannerUnitId.trim().take(120),
                "fixedSizeBannerUnitId" to config.fixedSizeBannerUnitId.trim().take(120),
                "rewardedUnitId" to config.rewardedUnitId.trim().take(120),
                "interstitialUnitId" to config.interstitialUnitId.trim().take(120),
                "rewardedInterstitialUnitId" to config.rewardedInterstitialUnitId.trim().take(120),
                "nativeUnitId" to config.nativeUnitId.trim().take(120),
                "supportEmail" to config.supportEmail.trim().ifBlank { AdminAdMobConfig.DEFAULT_SUPPORT_EMAIL }.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("admob").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAppSettings(adminUid: String): Flow<AdminAppSettings> = flow {
        val path = "app_config/settings"
        emitAll(
            db.collection("app_config").document("settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toAdminAppSettingsSafe()
                    } else {
                        AdminAppSettings()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(AdminAppSettings())
                }
        )
    }

    fun observeRewardsConfig(adminUid: String): Flow<AdminRewardsConfig> = flow {
        val spinFlow = db.collection("gameSettings").document("spin")
            .snapshots()
            .catch { error ->
                logIfNotCancelled(error, adminUid, OperationType.GET, "gameSettings/spin")
                throw error
            }
        val scratchFlow = db.collection("gameSettings").document("scratch")
            .snapshots()
            .catch { error ->
                logIfNotCancelled(error, adminUid, OperationType.GET, "gameSettings/scratch")
                throw error
            }
        val dailyFlow = db.collection("gameSettings").document("dailyReward")
            .snapshots()
            .catch { error ->
                logIfNotCancelled(error, adminUid, OperationType.GET, "gameSettings/dailyReward")
                throw error
            }
        val legacyFlow = db.collection("app_config").document("rewards")
            .snapshots()
            .catch { error ->
                logIfNotCancelled(error, adminUid, OperationType.GET, "app_config/rewards")
                throw error
            }

        emitAll(
            kotlinx.coroutines.flow.combine(legacyFlow, spinFlow, scratchFlow, dailyFlow) {
                legacySnap, spinSnap, scratchSnap, dailySnap ->
                var merged = if (legacySnap.exists()) {
                    legacySnap.toAdminRewardsConfigSafe()
                } else {
                    AdminRewardsConfig()
                }
                if (spinSnap.exists()) {
                    merged = mergeAdminSpinDoc(merged, spinSnap)
                }
                if (scratchSnap.exists()) {
                    merged = mergeAdminScratchDoc(merged, scratchSnap)
                }
                if (dailySnap.exists()) {
                    merged = mergeAdminDailyDoc(merged, dailySnap)
                }
                merged
            }.catch { error ->
                logIfNotCancelled(error, adminUid, OperationType.GET, "gameSettings")
                emit(AdminRewardsConfig())
            }
        )
    }

    private fun logIfNotCancelled(
        error: Throwable,
        adminUid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == adminUid) {
            handleAdminFirestoreError(toLog, op, path)
        }
    }

    suspend fun saveSpinGameSettings(
        isEnabled: Boolean,
        dailyFreeSpins: Long,
        segments: List<AdminSpinSegment>,
        currentConfig: AdminRewardsConfig
    ): Result<AdminRewardsConfig> {
        val path = "gameSettings/spin"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Admin session expired. Please sign in again."))
            require(dailyFreeSpins in 0L..AdminRewardsConfig.MAX_DAILY_LIMIT) {
                "Daily Free Spins must be between 0 and ${AdminRewardsConfig.MAX_DAILY_LIMIT}."
            }
            require(segments.size in 2..AdminRewardsConfig.MAX_SPIN_SEGMENTS) {
                "Spin wheel must have between 2 and ${AdminRewardsConfig.MAX_SPIN_SEGMENTS} sections."
            }
            val cleanSegments = segments.mapIndexed { idx, seg ->
                require(seg.coins in 1..AdminRewardsConfig.MAX_REWARD_COINS) {
                    "Section #${idx + 1} coin reward must be between 1 and ${AdminRewardsConfig.MAX_REWARD_COINS}."
                }
                val hex = AdminRewardsConfig.normalizeHexColor(seg.colorHex)
                    ?: throw IllegalArgumentException("Section #${idx + 1} has an invalid hex color (${seg.colorHex}).")
                AdminSpinSegment(coins = seg.coins, colorHex = hex, enabled = seg.enabled)
            }
            val enabledSegments = cleanSegments.filter { it.enabled }
            require(!isEnabled || enabledSegments.size >= 2) {
                "Enable at least 2 spin wheel sections when Spin Game is enabled."
            }

            val spinDocRef = db.collection("gameSettings").document("spin")
            val legacyRef = db.collection("app_config").document("rewards")

            val spinPayload = mapOf(
                "rewards" to cleanSegments.map { seg ->
                    mapOf(
                        "coins" to seg.coins.toLong(),
                        "colorHex" to seg.colorHex,
                        "enabled" to seg.enabled
                    )
                },
                "dailyFreeSpins" to dailyFreeSpins,
                "isEnabled" to isEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val legacySegments = if (enabledSegments.size >= 2) enabledSegments else cleanSegments
            val legacyPayload = mapOf(
                "spinDailyLimit" to if (isEnabled) dailyFreeSpins else 0L,
                "spinValues" to legacySegments.map { it.coins.toLong() },
                "spinColors" to legacySegments.map { it.colorHex },
                "scratchDailyLimit" to if (currentConfig.scratchEnabled) currentConfig.scratchDailyLimit else 0L,
                "scratchRewards" to currentConfig.toScratchRewardItems()
                    .let { list -> list.filter { it.enabled }.ifEmpty { list } }
                    .map { it.coins.toLong() },
                "dailyRewards" to currentConfig.toDailyRewardList().map { it.toLong() },
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .set(spinDocRef, spinPayload)
                .set(legacyRef, legacyPayload)
                .commit()
                .await()

            val verifiedSnap = spinDocRef.get(Source.SERVER).await()
            if (!verifiedSnap.exists()) {
                throw IllegalStateException("Firebase verification failed: gameSettings/spin missing after save.")
            }
            Result.success(mergeAdminSpinDoc(currentConfig, verifiedSnap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveScratchGameSettings(
        isEnabled: Boolean,
        dailyFreeScratch: Long,
        rewardItems: List<AdminScratchRewardItem>,
        currentConfig: AdminRewardsConfig
    ): Result<AdminRewardsConfig> {
        val path = "gameSettings/scratch"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Admin session expired. Please sign in again."))
            require(dailyFreeScratch in 0L..AdminRewardsConfig.MAX_DAILY_LIMIT) {
                "Daily Free Scratch Cards must be between 0 and ${AdminRewardsConfig.MAX_DAILY_LIMIT}."
            }
            require(rewardItems.size in 1..AdminRewardsConfig.MAX_SCRATCH_REWARDS) {
                "Add between 1 and ${AdminRewardsConfig.MAX_SCRATCH_REWARDS} scratch card rewards."
            }
            val cleanItems = rewardItems.mapIndexed { idx, item ->
                require(item.coins in 1..AdminRewardsConfig.MAX_REWARD_COINS) {
                    "Scratch reward #${idx + 1} must be between 1 and ${AdminRewardsConfig.MAX_REWARD_COINS}."
                }
                AdminScratchRewardItem(coins = item.coins, enabled = item.enabled)
            }
            val enabledItems = cleanItems.filter { it.enabled }
            require(!isEnabled || enabledItems.isNotEmpty()) {
                "Enable at least 1 scratch card reward when Scratch Card is enabled."
            }

            val scratchDocRef = db.collection("gameSettings").document("scratch")
            val legacyRef = db.collection("app_config").document("rewards")

            val scratchPayload = mapOf(
                "rewards" to cleanItems.map { item ->
                    mapOf(
                        "coins" to item.coins.toLong(),
                        "enabled" to item.enabled
                    )
                },
                "dailyFreeScratch" to dailyFreeScratch,
                "isEnabled" to isEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val currentSpin = currentConfig.toSpinSegments()
                .let { list -> list.filter { it.enabled }.takeIf { it.size >= 2 } ?: list }
            val legacyPayload = mapOf(
                "spinDailyLimit" to if (currentConfig.spinEnabled) currentConfig.spinDailyLimit else 0L,
                "spinValues" to currentSpin.map { it.coins.toLong() },
                "spinColors" to currentSpin.map { it.colorHex },
                "scratchDailyLimit" to if (isEnabled) dailyFreeScratch else 0L,
                "scratchRewards" to (enabledItems.ifEmpty { cleanItems }).map { it.coins.toLong() },
                "dailyRewards" to currentConfig.toDailyRewardList().map { it.toLong() },
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .set(scratchDocRef, scratchPayload)
                .set(legacyRef, legacyPayload)
                .commit()
                .await()

            val verifiedSnap = scratchDocRef.get(Source.SERVER).await()
            if (!verifiedSnap.exists()) {
                throw IllegalStateException("Firebase verification failed: gameSettings/scratch missing after save.")
            }
            Result.success(mergeAdminScratchDoc(currentConfig, verifiedSnap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDailyRewardSettings(
        isEnabled: Boolean,
        dailyRewards: List<Int>,
        currentConfig: AdminRewardsConfig
    ): Result<AdminRewardsConfig> {
        val path = "gameSettings/dailyReward"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Admin session expired. Please sign in again."))
            require(dailyRewards.size == AdminRewardsConfig.DAILY_REWARD_DAYS) {
                "Provide coin values for all 7 daily reward days."
            }
            val cleanDaily = dailyRewards.mapIndexed { idx, coins ->
                require(coins in 1..AdminRewardsConfig.MAX_REWARD_COINS) {
                    "Day ${idx + 1} reward must be between 1 and ${AdminRewardsConfig.MAX_REWARD_COINS}."
                }
                coins.toLong()
            }

            val dailyDocRef = db.collection("gameSettings").document("dailyReward")
            val legacyRef = db.collection("app_config").document("rewards")

            val dailyPayload = mapOf(
                "day1" to cleanDaily[0],
                "day2" to cleanDaily[1],
                "day3" to cleanDaily[2],
                "day4" to cleanDaily[3],
                "day5" to cleanDaily[4],
                "day6" to cleanDaily[5],
                "day7" to cleanDaily[6],
                "isEnabled" to isEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val currentSpin = currentConfig.toSpinSegments()
                .let { list -> list.filter { it.enabled }.takeIf { it.size >= 2 } ?: list }
            val currentScratch = currentConfig.toScratchRewardItems()
                .let { list -> list.filter { it.enabled }.ifEmpty { list } }
            val legacyPayload = mapOf(
                "spinDailyLimit" to if (currentConfig.spinEnabled) currentConfig.spinDailyLimit else 0L,
                "spinValues" to currentSpin.map { it.coins.toLong() },
                "spinColors" to currentSpin.map { it.colorHex },
                "scratchDailyLimit" to if (currentConfig.scratchEnabled) currentConfig.scratchDailyLimit else 0L,
                "scratchRewards" to currentScratch.map { it.coins.toLong() },
                "dailyRewards" to cleanDaily,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.batch()
                .set(dailyDocRef, dailyPayload)
                .set(legacyRef, legacyPayload)
                .commit()
                .await()

            val verifiedSnap = dailyDocRef.get(Source.SERVER).await()
            if (!verifiedSnap.exists()) {
                throw IllegalStateException("Firebase verification failed: gameSettings/dailyReward missing after save.")
            }
            Result.success(mergeAdminDailyDoc(currentConfig, verifiedSnap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun mergeAdminSpinDoc(base: AdminRewardsConfig, snap: DocumentSnapshot): AdminRewardsConfig {
        val dailyFreeSpins = (snap.getLong("dailyFreeSpins") ?: base.spinDailyLimit)
            .coerceIn(0L, AdminRewardsConfig.MAX_DAILY_LIMIT)
        val isEnabled = snap.getBoolean("isEnabled") ?: true
        val rawRewards = (snap.get("rewards") as? List<*>)
            ?.mapIndexedNotNull { idx, item ->
                val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
                val coins = (map["coins"] as? Number)?.toInt()
                    ?.takeIf { it in 1..AdminRewardsConfig.MAX_REWARD_COINS }
                    ?: return@mapIndexedNotNull null
                val hex = AdminRewardsConfig.normalizeHexColor(map["colorHex"] as? String ?: "")
                    ?: AdminRewardsConfig.DEFAULT_SPIN_COLORS[idx % AdminRewardsConfig.DEFAULT_SPIN_COLORS.size]
                val enabled = (map["enabled"] as? Boolean) ?: true
                AdminSpinSegment(coins = coins, colorHex = hex, enabled = enabled)
            }
            ?.take(AdminRewardsConfig.MAX_SPIN_SEGMENTS)
            .orEmpty()
        val segments = if (rawRewards.size >= 2) rawRewards else base.toSpinSegments()
        return base.copy(
            spinEnabled = isEnabled,
            spinDailyLimit = dailyFreeSpins,
            spinSegmentsList = segments,
            spinValues = segments.map { it.coins.toLong() },
            spinColors = segments.map { it.colorHex },
            spinUpdatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun mergeAdminScratchDoc(base: AdminRewardsConfig, snap: DocumentSnapshot): AdminRewardsConfig {
        val dailyFreeScratch = (snap.getLong("dailyFreeScratch") ?: base.scratchDailyLimit)
            .coerceIn(0L, AdminRewardsConfig.MAX_DAILY_LIMIT)
        val isEnabled = snap.getBoolean("isEnabled") ?: true
        val rawItems = (snap.get("rewards") as? List<*>)
            ?.mapNotNull { item ->
                when (item) {
                    is Map<*, *> -> {
                        val coins = (item["coins"] as? Number)?.toInt()
                            ?.takeIf { it in 1..AdminRewardsConfig.MAX_REWARD_COINS }
                            ?: return@mapNotNull null
                        val enabled = (item["enabled"] as? Boolean) ?: true
                        AdminScratchRewardItem(coins = coins, enabled = enabled)
                    }
                    is Number -> {
                        val coins = item.toInt()
                            .takeIf { it in 1..AdminRewardsConfig.MAX_REWARD_COINS }
                            ?: return@mapNotNull null
                        AdminScratchRewardItem(coins = coins, enabled = true)
                    }
                    else -> null
                }
            }
            ?.take(AdminRewardsConfig.MAX_SCRATCH_REWARDS)
            .orEmpty()
        val items = rawItems.ifEmpty { base.toScratchRewardItems() }
        return base.copy(
            scratchEnabled = isEnabled,
            scratchDailyLimit = dailyFreeScratch,
            scratchRewardItems = items,
            scratchRewards = items.map { it.coins.toLong() },
            scratchUpdatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun mergeAdminDailyDoc(base: AdminRewardsConfig, snap: DocumentSnapshot): AdminRewardsConfig {
        val isEnabled = snap.getBoolean("isEnabled") ?: true
        val days = (1..AdminRewardsConfig.DAILY_REWARD_DAYS).map { day ->
            snap.getLong("day$day")
                ?.takeIf { it in 1L..AdminRewardsConfig.MAX_REWARD_COINS.toLong() }
                ?: base.dailyRewards.getOrElse(day - 1) { AdminRewardsConfig.DEFAULT_DAILY_REWARDS[day - 1] }
        }
        return base.copy(
            dailyRewardsEnabled = isEnabled,
            dailyRewards = days,
            dailyUpdatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toAdminRewardsConfigSafe(): AdminRewardsConfig {
        val spinLimit = (getLong("spinDailyLimit") ?: AdminRewardsConfig.DEFAULT_SPIN_DAILY_LIMIT)
            .coerceIn(0L, AdminRewardsConfig.MAX_DAILY_LIMIT)
        val scratchLimit = (getLong("scratchDailyLimit") ?: AdminRewardsConfig.DEFAULT_SCRATCH_DAILY_LIMIT)
            .coerceIn(0L, AdminRewardsConfig.MAX_DAILY_LIMIT)
        val rawValues = (get("spinValues") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong()?.takeIf { v -> v in 1L..AdminRewardsConfig.MAX_REWARD_COINS.toLong() } }
            ?.take(AdminRewardsConfig.MAX_SPIN_SEGMENTS)
            .orEmpty()
        val rawColors = (get("spinColors") as? List<*>)
            ?.mapIndexed { idx, item ->
                AdminRewardsConfig.normalizeHexColor(item as? String ?: "")
                    ?: AdminRewardsConfig.DEFAULT_SPIN_COLORS[idx % AdminRewardsConfig.DEFAULT_SPIN_COLORS.size]
            }
            ?.take(AdminRewardsConfig.MAX_SPIN_SEGMENTS)
            .orEmpty()
        val safeValues = if (rawValues.size >= 2) rawValues else AdminRewardsConfig.DEFAULT_SPIN_VALUES
        val safeColors = if (rawValues.size >= 2) {
            safeValues.indices.map { idx ->
                rawColors.getOrNull(idx) ?: AdminRewardsConfig.DEFAULT_SPIN_COLORS[idx % AdminRewardsConfig.DEFAULT_SPIN_COLORS.size]
            }
        } else {
            AdminRewardsConfig.DEFAULT_SPIN_COLORS
        }
        val safeSegments = safeValues.mapIndexed { idx, v ->
            AdminSpinSegment(coins = v.toInt(), colorHex = safeColors[idx], enabled = true)
        }
        val rawScratch = (get("scratchRewards") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong()?.takeIf { v -> v in 1L..AdminRewardsConfig.MAX_REWARD_COINS.toLong() } }
            ?.take(AdminRewardsConfig.MAX_SCRATCH_REWARDS)
            .orEmpty()
        val safeScratch = if (rawScratch.isNotEmpty()) rawScratch else AdminRewardsConfig.DEFAULT_SCRATCH_REWARDS
        val rawDaily = (get("dailyRewards") as? List<*>)
            ?.mapNotNull { (it as? Number)?.toLong()?.takeIf { v -> v in 1L..AdminRewardsConfig.MAX_REWARD_COINS.toLong() } }
            ?.take(AdminRewardsConfig.DAILY_REWARD_DAYS)
            .orEmpty()
        val safeDaily = if (rawDaily.size == AdminRewardsConfig.DAILY_REWARD_DAYS) {
            rawDaily
        } else {
            AdminRewardsConfig.DEFAULT_DAILY_REWARDS
        }
        return AdminRewardsConfig(
            id = id,
            spinEnabled = true,
            spinDailyLimit = spinLimit,
            spinSegmentsList = safeSegments,
            spinValues = safeValues,
            spinColors = safeColors,
            scratchEnabled = true,
            scratchDailyLimit = scratchLimit,
            scratchRewardItems = safeScratch.map { AdminScratchRewardItem(it.toInt(), true) },
            scratchRewards = safeScratch,
            dailyRewardsEnabled = true,
            dailyRewards = safeDaily,
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    fun observeAppUpdateRecord(adminUid: String): Flow<AdminAppUpdateRecord> = flow {
        val path = "app_config/app_update"
        emitAll(
            db.collection("app_config").document("app_update")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toAdminAppUpdateRecordSafe()
                    } else {
                        AdminAppUpdateRecord(existsOnServer = false)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(AdminAppUpdateRecord(existsOnServer = false))
                }
        )
    }

    suspend fun verifyAppUpdateOnServer(): Result<AdminAppUpdateRecord> {
        val updatePath = "app_config/app_update"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Admin is not signed in."))
            val updateSnap = db.collection("app_config").document("app_update")
                .get(Source.SERVER)
                .await()
            if (updateSnap.exists()) {
                val rec = updateSnap.toAdminAppUpdateRecordSafe()
                Log.i(
                    TAG_APP_UPDATE,
                    "Verified server $updatePath (uid=$uid): published=${rec.published}, v=${rec.versionName} (${rec.versionCode}), force=${rec.forceUpdate}"
                )
                return Result.success(rec)
            }
            // Fallback: check legacy app_config/settings on server in case update was saved there earlier
            val settingsSnap = db.collection("app_config").document("settings")
                .get(Source.SERVER)
                .await()
            if (settingsSnap.exists()) {
                val settings = settingsSnap.toAdminAppSettingsSafe()
                val legacyRec = AdminAppUpdateRecord(
                    published = settings.isUpdatePublished,
                    versionName = settings.latestVersionName,
                    versionCode = settings.latestVersionCode,
                    apkUrl = settings.apkDownloadUrl,
                    updateMessage = settings.updateMessage,
                    forceUpdate = settings.forceUpdate,
                    targetPackage = AdminAppSettings.USER_APP_PACKAGE,
                    publishedAt = settings.updatedAt,
                    updatedAt = settings.updatedAt,
                    existsOnServer = false
                )
                Log.i(
                    TAG_APP_UPDATE,
                    "Server app_update absent; read legacy settings (uid=$uid): published=${legacyRec.published}, v=${legacyRec.versionName} (${legacyRec.versionCode})"
                )
                return Result.success(legacyRec)
            }
            Result.success(AdminAppUpdateRecord(existsOnServer = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_APP_UPDATE, "verifyAppUpdateOnServer failed: ${e.message}", e)
            handleAdminFirestoreError(e, OperationType.GET, updatePath)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(settings: AdminAppSettings): Result<Unit> {
        val path = "app_config/settings"
        return try {
            val cleanName = settings.appName.trim().ifBlank { AdminAppSettings.DEFAULT_APP_NAME }.take(60)
            val cleanPreset = settings.appLogoPreset.trim().ifBlank { AdminAppSettings.DEFAULT_LOGO_PRESET }.take(40)
            val cleanLogoUrl = settings.appLogoUrl.trim().take(300)
            val coinsPerRs = settings.coinsPerRupee.coerceIn(1L, 100000L)
            val minRs = settings.minWithdrawalRupees.coerceIn(1L, 100000L)
            val maxRs = settings.maxWithdrawalRupees.coerceIn(minRs, 1000000L)
            val refBonusCoins = settings.referralBonusCoins.coerceIn(1L, 100000L)
            val cleanShareUrl = settings.referralShareUrl.trim().take(400)
            val latestVerCode = settings.latestVersionCode.coerceIn(1L, 100000L)
            val cleanVerName = settings.latestVersionName.trim().ifBlank { "$latestVerCode.0" }.take(40)
            val cleanApkUrl = settings.apkDownloadUrl.trim().take(500)
            val cleanMessage = settings.updateMessage.trim().take(500)

            val payload = mapOf(
                "appName" to cleanName,
                "appLogoPreset" to cleanPreset,
                "appLogoUrl" to cleanLogoUrl,
                "coinsPerRupee" to coinsPerRs,
                "minWithdrawalRupees" to minRs,
                "maxWithdrawalRupees" to maxRs,
                "referralBonusCoins" to refBonusCoins,
                "referralShareUrl" to cleanShareUrl,
                "latestVersionCode" to latestVerCode,
                "latestVersionName" to cleanVerName,
                "apkDownloadUrl" to cleanApkUrl,
                "updateMessage" to cleanMessage,
                "forceUpdate" to settings.forceUpdate,
                "isUpdatePublished" to settings.isUpdatePublished,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("settings").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppUpdateConfig(
        versionCode: Long,
        versionName: String,
        apkDownloadUrl: String,
        updateMessage: String,
        forceUpdate: Boolean,
        publish: Boolean,
        fallbackSettings: AdminAppSettings
    ): Result<AdminAppUpdateRecord> {
        val path = "app_config/app_update"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Admin session expired. Please sign in again."))
            require(versionCode in 1L..100000L) {
                "Android Version Code must be between 1 and 100000."
            }
            val cleanVerCode = versionCode
            val cleanVerName = versionName.trim().take(40)
            require(cleanVerName.isNotEmpty()) { "Version Name cannot be empty." }

            val cleanApkUrl = apkDownloadUrl.trim().take(500)
            if (publish) {
                require(cleanApkUrl.startsWith("https://", ignoreCase = true) && cleanApkUrl.length > 10) {
                    "APK Download URL must be a valid direct HTTPS link (https://...)."
                }
            }
            val cleanMsg = updateMessage.trim().take(500)
            val settingsRef = db.collection("app_config").document("settings")
            val appUpdateRef = db.collection("app_config").document("app_update")

            Log.i(
                TAG_APP_UPDATE,
                "Saving update to Firebase (db=$configuredDatabaseId): publish=$publish, v=$cleanVerName ($cleanVerCode), force=$forceUpdate, url=$cleanApkUrl"
            )

            db.runTransaction { tx ->
                val snap = tx.get(settingsRef)
                val base = if (snap.exists()) snap.toAdminAppSettingsSafe() else fallbackSettings
                val cleanName = base.appName.trim().ifBlank { AdminAppSettings.DEFAULT_APP_NAME }.take(60)
                val cleanPreset = base.appLogoPreset.trim().ifBlank { AdminAppSettings.DEFAULT_LOGO_PRESET }.take(40)
                val cleanLogoUrl = base.appLogoUrl.trim().take(300)
                val coinsPerRs = base.coinsPerRupee.coerceIn(1L, 100000L)
                val minRs = base.minWithdrawalRupees.coerceIn(1L, 100000L)
                val maxRs = base.maxWithdrawalRupees.coerceIn(minRs, 1000000L)
                val refBonus = base.referralBonusCoins.coerceIn(1L, 100000L)
                val shareUrl = base.referralShareUrl.trim().take(400)

                val settingsPayload = mapOf(
                    "appName" to cleanName,
                    "appLogoPreset" to cleanPreset,
                    "appLogoUrl" to cleanLogoUrl,
                    "coinsPerRupee" to coinsPerRs,
                    "minWithdrawalRupees" to minRs,
                    "maxWithdrawalRupees" to maxRs,
                    "referralBonusCoins" to refBonus,
                    "referralShareUrl" to shareUrl,
                    "latestVersionCode" to cleanVerCode,
                    "latestVersionName" to cleanVerName,
                    "apkDownloadUrl" to cleanApkUrl,
                    "updateMessage" to cleanMsg,
                    "forceUpdate" to forceUpdate,
                    "isUpdatePublished" to publish,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                val appUpdatePayload = mapOf(
                    "published" to publish,
                    "versionName" to cleanVerName,
                    "versionCode" to cleanVerCode,
                    "apkUrl" to cleanApkUrl,
                    "updateMessage" to cleanMsg,
                    "forceUpdate" to forceUpdate,
                    "targetPackage" to AdminAppSettings.USER_APP_PACKAGE,
                    "publishedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                tx.set(settingsRef, settingsPayload)
                tx.set(appUpdateRef, appUpdatePayload)
            }.await()

            // Verify live server write readback so queued/failed writes never show fake success
            val verifiedSnap = appUpdateRef.get(Source.SERVER).await()
            if (!verifiedSnap.exists()) {
                throw IllegalStateException("Firebase server verification failed: app_config/app_update document missing after commit.")
            }
            val verified = verifiedSnap.toAdminAppUpdateRecordSafe()
            if (verified.published != publish || verified.versionCode != cleanVerCode) {
                throw IllegalStateException(
                    "Firebase verification mismatch: server holds published=${verified.published}, code=${verified.versionCode}."
                )
            }
            Log.i(
                TAG_APP_UPDATE,
                "Firebase server verified $path: published=${verified.published}, v=${verified.versionName} (${verified.versionCode}), publishedAt=${verified.publishedAt?.toDate()}"
            )
            Result.success(verified)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_APP_UPDATE, "saveAppUpdateConfig FAILED: ${e.message}", e)
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toAdminAppSettingsSafe(): AdminAppSettings {
        val code = (getLong("latestVersionCode") ?: getLong("versionCode") ?: AdminAppSettings.DEFAULT_VERSION_CODE)
            .coerceIn(1L, 100000L)
        val rawName = (getString("latestVersionName") ?: getString("versionName")).orEmpty().trim()
        val resolvedPublished = getBoolean("isUpdatePublished")
            ?: getBoolean("published")
            ?: getBoolean("updatePublished")
            ?: false
        return AdminAppSettings(
            id = id,
            appName = getString("appName")?.takeIf { it.isNotBlank() } ?: AdminAppSettings.DEFAULT_APP_NAME,
            appLogoPreset = getString("appLogoPreset")?.takeIf { it.isNotBlank() } ?: AdminAppSettings.DEFAULT_LOGO_PRESET,
            appLogoUrl = getString("appLogoUrl").orEmpty(),
            coinsPerRupee = getLong("coinsPerRupee") ?: AdminAppSettings.DEFAULT_COINS_PER_RUPEE,
            minWithdrawalRupees = getLong("minWithdrawalRupees") ?: AdminAppSettings.DEFAULT_MIN_WITHDRAWAL_RS,
            maxWithdrawalRupees = getLong("maxWithdrawalRupees") ?: AdminAppSettings.DEFAULT_MAX_WITHDRAWAL_RS,
            referralBonusCoins = getLong("referralBonusCoins") ?: AdminAppSettings.DEFAULT_REFERRAL_BONUS_COINS,
            referralShareUrl = getString("referralShareUrl").orEmpty(),
            latestVersionCode = code,
            latestVersionName = rawName.ifBlank { "$code.0" },
            apkDownloadUrl = (getString("apkDownloadUrl") ?: getString("apkUrl")).orEmpty(),
            updateMessage = getString("updateMessage").orEmpty(),
            forceUpdate = getBoolean("forceUpdate") ?: false,
            isUpdatePublished = resolvedPublished,
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    private fun DocumentSnapshot.toAdminAppUpdateRecordSafe(): AdminAppUpdateRecord {
        val code = (getLong("versionCode") ?: getLong("latestVersionCode") ?: AdminAppSettings.DEFAULT_VERSION_CODE)
            .coerceIn(1L, 100000L)
        val rawName = (getString("versionName") ?: getString("latestVersionName")).orEmpty().trim()
        return AdminAppUpdateRecord(
            id = id,
            published = getBoolean("published")
                ?: getBoolean("isUpdatePublished")
                ?: getBoolean("updatePublished")
                ?: false,
            versionName = rawName.ifBlank { "$code.0" },
            versionCode = code,
            apkUrl = (getString("apkUrl") ?: getString("apkDownloadUrl")).orEmpty(),
            updateMessage = getString("updateMessage").orEmpty(),
            forceUpdate = getBoolean("forceUpdate") ?: false,
            targetPackage = getString("targetPackage")?.takeIf { it.isNotBlank() } ?: AdminAppSettings.USER_APP_PACKAGE,
            publishedAt = getTimestamp("publishedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            existsOnServer = exists()
        )
    }

    companion object {
        private const val TAG_APP_UPDATE = "AdminAppUpdate"
    }

    fun observeUserTransactions(adminUid: String, userId: String): Flow<List<AdminWalletTransactionRecord>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminWalletTransactionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeUserBankAccounts(adminUid: String, userId: String): Flow<List<AdminBankAccountRecord>> = flow {
        val path = "users/$userId/bank_accounts"
        emitAll(
            db.collection("users").document(userId).collection("bank_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminBankAccountRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllSupportChats(adminUid: String): Flow<List<AdminSupportChatRecord>> = flow {
        val path = "support_chats"
        emitAll(
            db.collection("support_chats")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminSupportChatRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeSupportMessages(adminUid: String, userId: String): Flow<List<AdminSupportMessageRecord>> = flow {
        val path = "support_chats/$userId/messages"
        emitAll(
            db.collection("support_chats").document(userId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminSupportMessageRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendAdminSupportMessage(
        userId: String,
        userName: String,
        userEmail: String,
        text: String,
        imageBase64: String
    ): Result<Unit> {
        val path = "support_chats/$userId/messages"
        return try {
            val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Admin signed out"))
            val cleanText = text.trim().take(1000)
            val cleanImg = imageBase64.trim()
            if (cleanText.isEmpty() && cleanImg.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter a message or attach an image"))
            }
            if (cleanImg.length > 440_000) {
                return Result.failure(IllegalArgumentException("Image is too large. Please pick a smaller image."))
            }

            val chatRef = db.collection("support_chats").document(userId)
            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val msgRef = chatRef.collection("messages").document(msgId)
            val preview = when {
                cleanText.isNotEmpty() && cleanImg.isNotEmpty() -> "[Photo] $cleanText".take(200)
                cleanImg.isNotEmpty() -> "[Photo]"
                else -> cleanText.take(200)
            }

            db.runTransaction { tx ->
                val chatSnap = tx.get(chatRef)
                val existingUnreadUser = chatSnap.getLong("unreadByUser") ?: 0L
                val resolvedName = chatSnap.getString("userName")?.takeIf { it.isNotBlank() }
                    ?: userName.trim().ifBlank { "Player" }.take(100)
                val resolvedEmail = chatSnap.getString("userEmail")?.takeIf { it.isNotBlank() }
                    ?: userEmail.trim().take(200)

                if (chatSnap.exists()) {
                    tx.update(
                        chatRef,
                        mapOf(
                            "userName" to resolvedName,
                            "userEmail" to resolvedEmail,
                            "lastMessageText" to preview.take(300),
                            "lastSenderRole" to "ADMIN",
                            "unreadByAdmin" to 0L,
                            "unreadByUser" to (existingUnreadUser + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        chatRef,
                        mapOf(
                            "userId" to userId,
                            "userName" to resolvedName,
                            "userEmail" to resolvedEmail,
                            "lastMessageText" to preview.take(300),
                            "lastSenderRole" to "ADMIN",
                            "unreadByAdmin" to 0L,
                            "unreadByUser" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.set(
                    msgRef,
                    mapOf(
                        "userId" to userId,
                        "senderUid" to adminUid,
                        "senderRole" to "ADMIN",
                        "senderName" to "Admin Support",
                        "text" to cleanText,
                        "imageBase64" to cleanImg,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markAdminSupportChatRead(userId: String): Result<Unit> {
        val path = "support_chats/$userId"
        return try {
            val chatRef = db.collection("support_chats").document(userId)
            val snap = chatRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val unread = snap.getLong("unreadByAdmin") ?: 0L
            if (unread <= 0L) return Result.success(Unit)
            chatRef.update(
                mapOf(
                    "unreadByAdmin" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------------------------
    // News & Announcements (/announcements/{announcementId})
    // -----------------------------------------------------------------------------------------

    fun observeAnnouncements(adminUid: String): Flow<List<AdminAnnouncementRecord>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminAnnouncementRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == adminUid) {
                        handleAdminFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun saveAnnouncement(
        existingId: String?,
        title: String,
        summary: String,
        body: String,
        published: Boolean,
        authorName: String
    ): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: "news_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "announcements/$docId"
        return try {
            val cleanTitle = title.trim().take(120)
            val cleanSummary = summary.trim().take(280)
            val cleanBody = body.trim().take(3000)
            val cleanAuthor = authorName.trim().ifBlank { "Errow Plaza Team" }.take(100)
            require(cleanTitle.isNotEmpty()) { "Title is required." }
            require(cleanSummary.isNotEmpty()) { "Short summary is required." }
            require(cleanBody.isNotEmpty()) { "Full announcement text is required." }

            val docRef = db.collection("announcements").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "summary" to cleanSummary,
                        "body" to cleanBody,
                        "published" to published,
                        "authorName" to cleanAuthor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "summary" to cleanSummary,
                        "body" to cleanBody,
                        "published" to published,
                        "authorName" to cleanAuthor,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            require(announcementId.isNotBlank()) { "Invalid announcement ID" }
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleAdminFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

