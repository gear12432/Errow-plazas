package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.ClaimRewardResult
import com.example.data.GamePreferencesRepository
import com.example.data.SpendCoinsResult
import com.example.data.WalletTransaction
import com.example.data.WalletTransactionStatus
import com.example.data.WalletTransactionType
import com.google.firebase.Firebase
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

sealed class DeviceInitResult {
    data object Allowed : DeviceInitResult()
    data class BlockedByExistingDeviceAccount(val message: String) : DeviceInitResult()
    data class Error(val error: Throwable) : DeviceInitResult()
}

private class DeviceAlreadyBoundException(message: String) : IllegalStateException(message)

/**
 * Authoritative Firestore repository for GK Errow plaza.
 * Always targets the provisioned custom database ID (`R.string.firestore_database_id`), never `(default)`.
 */
class FirestoreGameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserAccountInitialized(user: FirebaseUser, deviceId: String): DeviceInitResult {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val deviceRef = db.collection("device_registrations").document(deviceId)
            val safeName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@')
                ?: "Player").take(100)
            val safeEmail = (user.email ?: "").take(200)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val deviceSnap = tx.get(deviceRef)

                if (userSnap.exists()) {
                    // Existing user signing back in — always allowed on their account.
                    // Bind device_registrations if not yet claimed by anyone, and backfill deviceId if blank.
                    if (!deviceSnap.exists()) {
                        tx.set(
                            deviceRef,
                            mapOf(
                                "deviceId" to deviceId,
                                "ownerUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    val existingDeviceId = userSnap.getString("deviceId").orEmpty()
                    if (existingDeviceId.isBlank() &&
                        userSnap.getString("accountStatus") == "ACTIVE"
                    ) {
                        tx.update(
                            userRef,
                            mapOf(
                                "deviceId" to deviceId,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    // Brand-new sign-up! Enforce single account per device.
                    val existingOwnerUid = deviceSnap.getString("ownerUid").orEmpty()
                    if (deviceSnap.exists() && existingOwnerUid.isNotBlank() && existingOwnerUid != uid) {
                        throw DeviceAlreadyBoundException(
                            "This device is already registered with another account. Only 1 account per device is allowed."
                        )
                    }

                    if (!deviceSnap.exists()) {
                        tx.set(
                            deviceRef,
                            mapOf(
                                "deviceId" to deviceId,
                                "ownerUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    val payload = mapOf(
                        "userId" to uid,
                        "email" to safeEmail,
                        "displayName" to safeName,
                        "coinBalance" to 0L,
                        "totalCoinsEarned" to 0L,
                        "totalCoinsSpent" to 0L,
                        "totalWithdrawnRupees" to 0L,
                        "currentLevel" to 1L,
                        "bestLevel" to 1L,
                        "freeHints" to 3L,
                        "bestCombo" to 0L,
                        "accountStatus" to "ACTIVE",
                        "completedLevelIds" to emptyList<String>(),
                        "claimedLevelIds" to emptyList<String>(),
                        "pendingRewardLevel" to 0L,
                        "deviceId" to deviceId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(userRef, payload)
                }
            }.await()

            DeviceInitResult.Allowed
        } catch (e: CancellationException) {
            throw e
        } catch (e: DeviceAlreadyBoundException) {
            DeviceInitResult.BlockedByExistingDeviceAccount(
                e.message ?: "This device is already registered with another account."
            )
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            DeviceInitResult.Error(e)
        }
    }

    fun observeUserAccount(userId: String): Flow<UserAccountDoc?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserAccountDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransactionDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WalletTransactionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserWithdrawals(userId: String): Flow<List<WithdrawalRequestDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WithdrawalRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdMobConfig(): Flow<AdMobConfigDoc> = flow {
        val uid = requireUserId()
        val path = "app_config/admob"
        emitAll(
            db.collection("app_config").document("admob")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdMobConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AdMobConfigDoc()
                    } else {
                        AdMobConfigDoc()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    // Emit safe defaults on offline read failure rather than crashing gameplay
                    emit(AdMobConfigDoc())
                }
        )
    }

    fun observeAppSettings(): Flow<AppSettingsDoc> = flow {
        val uid = requireUserId()
        val path = "app_config/settings"
        emitAll(
            db.collection("app_config").document("settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toAppSettingsDocSafe()
                    } else {
                        AppSettingsDoc()
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    // Emit safe defaults on offline read failure rather than crashing gameplay
                    emit(AppSettingsDoc())
                }
        )
    }

    /**
     * Real-time listener combining canonical /gameSettings/{spin,scratch,dailyReward}
     * with backwards-compatible /app_config/rewards fallback.
     */
    fun observeRewardsConfig(): Flow<RewardsConfigDoc> = flow {
        val uid = requireUserId()
        val legacyFlow = db.collection("app_config").document("rewards")
            .snapshots()
            .catch { error ->
                logRewardsReadError(error, uid, "app_config/rewards")
                throw error
            }
        val spinFlow = db.collection("gameSettings").document("spin")
            .snapshots()
            .catch { error ->
                logRewardsReadError(error, uid, "gameSettings/spin")
                throw error
            }
        val scratchFlow = db.collection("gameSettings").document("scratch")
            .snapshots()
            .catch { error ->
                logRewardsReadError(error, uid, "gameSettings/scratch")
                throw error
            }
        val dailyFlow = db.collection("gameSettings").document("dailyReward")
            .snapshots()
            .catch { error ->
                logRewardsReadError(error, uid, "gameSettings/dailyReward")
                throw error
            }

        emitAll(
            kotlinx.coroutines.flow.combine(legacyFlow, spinFlow, scratchFlow, dailyFlow) {
                legacySnap, spinSnap, scratchSnap, dailySnap ->
                var merged = if (legacySnap.exists()) {
                    legacySnap.toRewardsConfigDocSafe()
                } else {
                    RewardsConfigDoc()
                }
                spinSnap.data?.takeIf { spinSnap.exists() }?.let { raw ->
                    merged = RewardsConfigMapper.applySpinSettingsMap(merged, raw)
                }
                scratchSnap.data?.takeIf { scratchSnap.exists() }?.let { raw ->
                    merged = RewardsConfigMapper.applyScratchSettingsMap(merged, raw)
                }
                dailySnap.data?.takeIf { dailySnap.exists() }?.let { raw ->
                    merged = RewardsConfigMapper.applyDailyRewardSettingsMap(merged, raw)
                }
                merged
            }.catch { error ->
                logRewardsReadError(error, uid, "gameSettings")
                emit(RewardsConfigDoc())
            }
        )
    }

    private fun logRewardsReadError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.GET, path)
        }
    }

    /**
     * Real-time listener on /app_config/app_update (readable both before and after sign-in).
     */
    fun observePublishedAppUpdate(): Flow<PublishedAppUpdateDoc> = flow {
        val path = "app_config/app_update"
        emitAll(
            db.collection("app_config").document("app_update")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toPublishedAppUpdateDocSafe().also {
                            Log.i(
                                TAG_USER_UPDATE,
                                "Realtime $path: published=${it.published}, v=${it.versionName} (${it.versionCode}), force=${it.forceUpdate}"
                            )
                        }
                    } else {
                        PublishedAppUpdateDoc(existsOnServer = false)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null) {
                        Log.e(TAG_USER_UPDATE, "Realtime listener error on $path: ${toLog.message}", toLog)
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(PublishedAppUpdateDoc(existsOnServer = false))
                }
        )
    }

    /**
     * Fetches the latest published update from Firebase Server on app start and resume.
     * Primary source: /app_config/app_update.
     * Backwards-compatible fallback (when signed in and app_update is absent): /app_config/settings.
     */
    suspend fun fetchPublishedAppUpdateOnce(
        includeSettingsFallback: Boolean = (auth.currentUser != null)
    ): Result<PublishedAppUpdateDoc> {
        val updatePath = "app_config/app_update"
        return try {
            val updateRef = db.collection("app_config").document("app_update")
            val updateSnap = try {
                updateRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (serverErr: Exception) {
                Log.w(TAG_USER_UPDATE, "Server read failed on $updatePath (${serverErr.message}); trying cache/default.")
                updateRef.get(Source.DEFAULT).await()
            }

            if (updateSnap.exists()) {
                val parsed = updateSnap.toPublishedAppUpdateDocSafe()
                Log.i(
                    TAG_USER_UPDATE,
                    "Fetched $updatePath: published=${parsed.published}, v=${parsed.versionName} (${parsed.versionCode}), force=${parsed.forceUpdate}, url=${parsed.apkUrl}"
                )
                return Result.success(parsed)
            }

            if (includeSettingsFallback && auth.currentUser != null) {
                val settingsRes = fetchAppSettingsOnce()
                settingsRes.onSuccess { settings ->
                    val legacy = AppUpdateConfigMapper.fromAppSettings(settings)
                    Log.i(
                        TAG_USER_UPDATE,
                        "$updatePath missing; fallback app_config/settings: published=${legacy.published}, v=${legacy.versionName} (${legacy.versionCode})"
                    )
                    return Result.success(legacy)
                }.onFailure { err ->
                    Log.e(TAG_USER_UPDATE, "Fallback app_config/settings fetch failed: ${err.message}", err)
                    return Result.failure(err)
                }
            }

            Log.i(TAG_USER_UPDATE, "$updatePath does not exist yet on Firebase.")
            Result.success(PublishedAppUpdateDoc(existsOnServer = false))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_USER_UPDATE, "fetchPublishedAppUpdateOnce failed: ${e.message}", e)
            handleFirestoreError(e, OperationType.GET, updatePath)
            Result.failure(e)
        }
    }

    /**
     * Refreshes app_config/settings directly from Firebase server (falling back safely to default source/cache
     * on network loss without crashing).
     */
    suspend fun fetchAppSettingsOnce(): Result<AppSettingsDoc> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val path = "app_config/settings"
        return try {
            val ref = db.collection("app_config").document("settings")
            val snap = try {
                ref.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ref.get(Source.DEFAULT).await()
            }
            val parsed = if (snap.exists()) {
                snap.toAppSettingsDocSafe()
            } else {
                AppSettingsDoc()
            }
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.GET, path)
            }
            Result.failure(e)
        }
    }

    fun observeBankAccounts(userId: String): Flow<List<BankAccountDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/bank_accounts"
        emitAll(
            db.collection("users").document(userId).collection("bank_accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BankAccountDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveBankAccount(
        holderName: String,
        accountNumber: String,
        ifscCode: String,
        bankName: String
    ): Result<String> {
        var docPath = "users/unauthenticated/bank_accounts"
        return try {
            val uid = requireUserId()
            val cleanHolder = holderName.trim().take(100)
            val cleanAccount = accountNumber.filter { it.isDigit() }.take(30)
            val cleanIfsc = ifscCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(20)
            val cleanBank = bankName.trim().take(100)

            require(cleanHolder.length in 2..100) { "Enter valid Bank Holder Name (2–100 chars)" }
            require(cleanAccount.length in 6..30) { "Enter valid Bank Account Number (6–30 digits)" }
            require(cleanIfsc.length in 4..20) { "Enter valid IFSC Code (4–20 characters)" }
            require(cleanBank.length in 2..100) { "Enter valid Bank Name (2–100 chars)" }

            val bankId = "bank_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = db.collection("users").document(uid).collection("bank_accounts").document(bankId)
            docPath = ref.path

            val payload = mapOf(
                "userId" to uid,
                "holderName" to cleanHolder,
                "accountNumber" to cleanAccount,
                "ifscCode" to cleanIfsc,
                "bankName" to cleanBank,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(bankId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBankAccount(bankId: String): Result<Unit> {
        var docPath = "users/unauthenticated/bank_accounts"
        return try {
            val uid = requireUserId()
            require(bankId.isNotBlank()) { "Invalid bank account" }
            val ref = db.collection("users").document(uid).collection("bank_accounts").document(bankId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Marks a level as completed without auto-crediting coins.
     * Returns true if reward for this level was already claimed.
     */
    suspend fun recordLevelCompleted(
        levelNumber: Int,
        bestCombo: Int,
        grantBonusHint: Boolean,
        arrowsClearedInLevel: Int = 0,
        newAchievementIds: Set<String> = emptySet()
    ): Result<Boolean> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val levelId = GamePreferencesRepository.levelIdFor(levelNumber)

            val alreadyClaimed = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val existing = snap.toObject(UserAccountDoc::class.java) ?: UserAccountDoc(userId = uid)
                val isNewCompletion = levelId !in existing.completedLevelIds
                val completed = (existing.completedLevelIds + levelId).distinct().takeLast(500)
                val claimed = existing.claimedLevelIds.toSet()
                val isClaimed = levelId in claimed
                val unlockedNextLevel = levelNumber.toLong().coerceAtLeast(1L) + 1L
                val nextBestLevel = maxOf(existing.bestLevel, unlockedNextLevel)
                val nextCurrentLevel = if (levelNumber.toLong() >= existing.currentLevel) {
                    unlockedNextLevel
                } else {
                    existing.currentLevel
                }
                val nextBestCombo = maxOf(existing.bestCombo, bestCombo.toLong())
                val nextHints = if (grantBonusHint && !isClaimed) existing.freeHints + 1L else existing.freeHints
                val nextPending = if (!isClaimed) levelNumber.toLong() else existing.pendingRewardLevel
                val nextArrows = if (isNewCompletion) {
                    existing.totalArrowsCompleted + arrowsClearedInLevel.toLong().coerceAtLeast(0L)
                } else {
                    existing.totalArrowsCompleted
                }
                val nextGamesWon = if (isNewCompletion) {
                    existing.totalGamesWon + 1L
                } else {
                    existing.totalGamesWon
                }
                val mergedAchievements = (existing.unlockedAchievements + newAchievementIds)
                    .distinct()
                    .take(50)

                val updates = mutableMapOf<String, Any>(
                    "completedLevelIds" to completed,
                    "currentLevel" to nextCurrentLevel,
                    "bestLevel" to nextBestLevel,
                    "bestCombo" to nextBestCombo,
                    "freeHints" to nextHints,
                    "pendingRewardLevel" to nextPending,
                    "totalArrowsCompleted" to nextArrows,
                    "totalGamesWon" to nextGamesWon,
                    "unlockedAchievements" to mergedAchievements,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(userRef, updates)
                isClaimed
            }.await()

            Result.success(alreadyClaimed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerProfile(
        displayName: String,
        avatarPreset: String,
        avatarBase64: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val cleanName = displayName.trim().ifBlank { "Player" }.take(100)
            val cleanPreset = avatarPreset.trim().ifBlank { "DEFAULT" }.take(40)
            val cleanBase64 = avatarBase64.trim()
            require(cleanName.length >= 2) { "Player name must be at least 2 characters." }
            require(cleanBase64.length <= 45_000) { "Selected image is too large. Please pick a smaller photo." }

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "avatarPreset" to cleanPreset,
                    "avatarBase64" to cleanBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordGameStarted(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val existing = snap.toObject(UserAccountDoc::class.java) ?: return@runTransaction
                if (existing.accountStatus != "ACTIVE") return@runTransaction
                tx.update(
                    userRef,
                    mapOf(
                        "totalGamesPlayed" to (existing.totalGamesPlayed + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordPlayTimeDelta(deltaSeconds: Long): Result<Unit> {
        if (deltaSeconds <= 0L) return Result.success(Unit)
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val safeDelta = deltaSeconds.coerceIn(1L, 3_600L)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val existing = snap.toObject(UserAccountDoc::class.java) ?: return@runTransaction
                if (existing.accountStatus != "ACTIVE") return@runTransaction
                tx.update(
                    userRef,
                    mapOf(
                        "totalPlayTimeSeconds" to (existing.totalPlayTimeSeconds + safeDelta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncUnlockedAchievements(achievementIds: Set<String>): Result<Unit> {
        if (achievementIds.isEmpty()) return Result.success(Unit)
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val existing = snap.toObject(UserAccountDoc::class.java) ?: return@runTransaction
                if (existing.accountStatus != "ACTIVE") return@runTransaction
                val merged = (existing.unlockedAchievements + achievementIds).distinct().take(50)
                if (merged.size != existing.unlockedAchievements.size) {
                    tx.update(
                        userRef,
                        mapOf(
                            "unlockedAchievements" to merged,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Resets level progression & gameplay stats ONLY.
     * NEVER resets coinBalance, totalCoinsEarned, totalCoinsSpent, totalWithdrawnRupees,
     * claimedLevelIds, or transaction history.
     */
    suspend fun resetGameProgressOnly(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            db.collection("users").document(uid).update(
                mapOf(
                    "currentLevel" to 1L,
                    "bestLevel" to 1L,
                    "bestCombo" to 0L,
                    "freeHints" to 3L,
                    "completedLevelIds" to emptyList<String>(),
                    "pendingRewardLevel" to 0L,
                    "totalArrowsCompleted" to 0L,
                    "totalGamesPlayed" to 0L,
                    "totalGamesWon" to 0L,
                    "totalPlayTimeSeconds" to 0L,
                    "unlockedAchievements" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically verifies completion, prevents duplicate claims, credits exact reward coins,
     * and writes a transaction ledger entry.
     */
    suspend fun claimLevelReward(levelNumber: Int): Result<ClaimRewardResult> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val levelId = GamePreferencesRepository.levelIdFor(levelNumber)
            val txnId = "txn_reward_level_$levelNumber"
            val txnRef = userRef.collection("transactions").document(txnId)
            val rewardAmount = GamePreferencesRepository.rewardAmountForLevel(levelNumber)

            val result = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val user = snap.toObject(UserAccountDoc::class.java)
                    ?: return@runTransaction ClaimRewardResult.NotEligible

                if (user.accountStatus != "ACTIVE") {
                    return@runTransaction ClaimRewardResult.NotEligible
                }
                if (levelId !in user.completedLevelIds) {
                    return@runTransaction ClaimRewardResult.NotEligible
                }
                if (levelId in user.claimedLevelIds) {
                    return@runTransaction ClaimRewardResult.AlreadyClaimed
                }

                val newBalance = (user.coinBalance + rewardAmount).coerceAtLeast(0L)
                val newEarned = (user.totalCoinsEarned + rewardAmount).coerceAtLeast(0L)
                val newClaimed = (user.claimedLevelIds + levelId).distinct().takeLast(500)
                val newPending = if (user.pendingRewardLevel == levelNumber.toLong()) 0L else user.pendingRewardLevel

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsEarned" to newEarned,
                        "claimedLevelIds" to newClaimed,
                        "pendingRewardLevel" to newPending,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txnPayload = mapOf(
                    "userId" to uid,
                    "transactionType" to "LEVEL_REWARD",
                    "title" to "Level $levelNumber Reward",
                    "levelNumber" to levelNumber.toLong(),
                    "coinAmount" to rewardAmount.toLong(),
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                tx.set(txnRef, txnPayload)

                ClaimRewardResult.Success(
                    levelNumber = levelNumber,
                    creditedAmount = rewardAmount,
                    newBalance = newBalance.toInt(),
                    transaction = WalletTransaction(
                        transactionId = txnId,
                        userId = uid,
                        transactionType = WalletTransactionType.LEVEL_REWARD,
                        title = "Level $levelNumber Reward",
                        levelId = levelId,
                        levelNumber = levelNumber,
                        rewardAmount = rewardAmount,
                        transactionDate = System.currentTimeMillis(),
                        transactionStatus = WalletTransactionStatus.COMPLETED
                    )
                )
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun spendCoins(
        amount: Int,
        type: WalletTransactionType,
        title: String,
        levelNumber: Int
    ): Result<SpendCoinsResult> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(amount > 0) { "Spend amount must be positive" }
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val txnId = "txn_spend_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val txnRef = userRef.collection("transactions").document(txnId)
            val firestoreType = when (type) {
                WalletTransactionType.HINT_SPEND -> "HINT_SPEND"
                WalletTransactionType.CONTINUE_SPEND -> "CONTINUE_SPEND"
                else -> "HINT_SPEND"
            }

            val result = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val user = snap.toObject(UserAccountDoc::class.java)
                    ?: return@runTransaction SpendCoinsResult.InsufficientBalance
                if (user.accountStatus != "ACTIVE" || user.coinBalance < amount) {
                    return@runTransaction SpendCoinsResult.InsufficientBalance
                }

                val newBalance = user.coinBalance - amount
                val newSpent = user.totalCoinsSpent + amount

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsSpent" to newSpent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to firestoreType,
                        "title" to title.take(120),
                        "levelNumber" to levelNumber.toLong().coerceAtLeast(0L),
                        "coinAmount" to (-amount).toLong(),
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                SpendCoinsResult.Success(
                    newBalance = newBalance.toInt(),
                    transaction = WalletTransaction(
                        transactionId = txnId,
                        userId = uid,
                        transactionType = type,
                        title = title,
                        levelId = GamePreferencesRepository.levelIdFor(levelNumber),
                        levelNumber = levelNumber,
                        rewardAmount = -amount,
                        transactionDate = System.currentTimeMillis(),
                        transactionStatus = WalletTransactionStatus.COMPLETED
                    )
                )
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Submits a validated BANK withdrawal request using live Admin AppSettings
     * (`coinsPerRupee`, `minWithdrawalRupees`, `maxWithdrawalRupees`).
     * Atomically deducts coins, creates `/withdrawals/{id}` with structured bank fields,
     * and logs `WITHDRAWAL_DEBIT`.
     */
    suspend fun submitBankWithdrawal(
        amountRupees: Int,
        bank: BankAccountDoc,
        fallbackSettings: AppSettingsDoc
    ): Result<Unit> {
        var docPath = "withdrawals"
        return try {
            val uid = requireUserId()
            val cleanHolder = bank.holderName.trim().take(100)
            val cleanAccount = bank.accountNumber.trim().take(30)
            val cleanIfsc = bank.ifscCode.trim().uppercase().take(20)
            val cleanBankName = bank.bankName.trim().take(100)

            require(cleanHolder.length >= 2 && cleanAccount.length >= 6 && cleanIfsc.length >= 4 && cleanBankName.length >= 2) {
                "Please select a valid saved bank account."
            }

            val formattedDetails = "$cleanHolder | A/C: $cleanAccount | IFSC: $cleanIfsc | $cleanBankName".take(300)

            val userRef = db.collection("users").document(uid)
            val settingsRef = db.collection("app_config").document("settings")
            val wdId = "wd_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val wdRef = db.collection("withdrawals").document(wdId)
            val txnId = "txn_$wdId"
            val txnRef = userRef.collection("transactions").document(txnId)
            docPath = wdRef.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val settingsSnap = tx.get(settingsRef)
                val liveSettings = if (settingsSnap.exists()) {
                    settingsSnap.toAppSettingsDocSafe()
                } else {
                    fallbackSettings
                }

                val minRs = liveSettings.safeMinWithdrawal
                val maxRs = liveSettings.safeMaxWithdrawal
                val rate = liveSettings.safeCoinsPerRupee.toLong()

                if (amountRupees !in minRs..maxRs) {
                    throw IllegalStateException("Withdrawal must be between ₹$minRs and ₹$maxRs.")
                }

                val coinsNeeded = amountRupees.toLong() * rate
                val user = userSnap.toObject(UserAccountDoc::class.java)
                    ?: throw IllegalStateException("User profile not found.")
                if (user.accountStatus != "ACTIVE") {
                    throw IllegalStateException("Your account is currently blocked by admin.")
                }
                if (user.coinBalance < coinsNeeded) {
                    throw IllegalStateException("Insufficient balance. Need $coinsNeeded Coins for ₹$amountRupees.")
                }

                val newBalance = user.coinBalance - coinsNeeded
                val newSpent = user.totalCoinsSpent + coinsNeeded

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsSpent" to newSpent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to user.email.take(200),
                        "userName" to user.displayName.take(100),
                        "coinsDeducted" to coinsNeeded,
                        "amountRupees" to amountRupees.toLong(),
                        "payoutMethod" to "BANK",
                        "payoutDetails" to formattedDetails,
                        "bankHolderName" to cleanHolder,
                        "bankAccountNumber" to cleanAccount,
                        "bankIfscCode" to cleanIfsc,
                        "bankName" to cleanBankName,
                        "status" to "PENDING",
                        "adminNote" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "WITHDRAWAL_DEBIT",
                        "title" to "Bank Withdrawal ₹$amountRupees ($cleanBankName)".take(120),
                        "levelNumber" to 0L,
                        "coinAmount" to -coinsNeeded,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceCurrentLevel(nextLevel: Int): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val existing = snap.toObject(UserAccountDoc::class.java) ?: return@runTransaction
                val safeNext = nextLevel.toLong().coerceAtLeast(1L)
                tx.update(
                    userRef,
                    mapOf(
                        "currentLevel" to safeNext,
                        "bestLevel" to maxOf(existing.bestLevel, safeNext),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun decrementFreeHint(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val existing = snap.toObject(UserAccountDoc::class.java) ?: return@runTransaction
                if (existing.freeHints > 0L) {
                    tx.update(
                        userRef,
                        mapOf(
                            "freeHints" to (existing.freeHints - 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeSupportChat(userId: String): Flow<SupportChatDoc?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "support_chats/$userId"
        emitAll(
            db.collection("support_chats").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SupportChatDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeSupportMessages(userId: String): Flow<List<SupportMessageDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "support_chats/$userId/messages"
        emitAll(
            db.collection("support_chats").document(userId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun sendUserSupportMessage(
        userName: String,
        userEmail: String,
        text: String,
        imageBase64: String
    ): Result<Unit> {
        var docPath = "support_chats"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            val cleanImage = imageBase64.trim()
            require(cleanText.isNotEmpty() || cleanImage.isNotEmpty()) {
                "Enter a message or attach a photo."
            }
            require(cleanImage.length <= 450_000) {
                "Image is too large. Please pick a smaller image."
            }

            val safeName = userName.trim().ifBlank { "Player" }.take(100)
            val safeEmail = userEmail.trim().take(200)
            val preview = when {
                cleanText.isNotEmpty() && cleanImage.isNotEmpty() -> "📷 $cleanText"
                cleanImage.isNotEmpty() -> "📷 Photo"
                else -> cleanText
            }.take(300)

            val chatRef = db.collection("support_chats").document(uid)
            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val msgRef = chatRef.collection("messages").document(msgId)
            docPath = msgRef.path

            db.runTransaction { tx ->
                val chatSnap = tx.get(chatRef)
                val prevUnreadAdmin = chatSnap.getLong("unreadByAdmin") ?: 0L
                if (chatSnap.exists()) {
                    tx.update(
                        chatRef,
                        mapOf(
                            "userName" to safeName,
                            "userEmail" to safeEmail,
                            "lastMessageText" to preview,
                            "lastSenderRole" to "USER",
                            "unreadByAdmin" to (prevUnreadAdmin + 1L),
                            "unreadByUser" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        chatRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to safeName,
                            "userEmail" to safeEmail,
                            "lastMessageText" to preview,
                            "lastSenderRole" to "USER",
                            "unreadByAdmin" to 1L,
                            "unreadByUser" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.set(
                    msgRef,
                    mapOf(
                        "userId" to uid,
                        "senderUid" to uid,
                        "senderRole" to "USER",
                        "senderName" to safeName,
                        "text" to cleanText,
                        "imageBase64" to cleanImage,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markUserSupportChatRead(): Result<Unit> {
        var docPath = "support_chats"
        return try {
            val uid = requireUserId()
            val chatRef = db.collection("support_chats").document(uid)
            docPath = chatRef.path
            val snap = chatRef.get().await()
            if (snap.exists() && (snap.getLong("unreadByUser") ?: 0L) > 0L) {
                chatRef.update(
                    mapOf(
                        "unreadByUser" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendBotAutoReply(
        userName: String,
        userEmail: String,
        replyText: String
    ): Result<Unit> {
        var docPath = "support_chats"
        return try {
            val uid = requireUserId()
            val cleanReply = replyText.trim().take(1000)
            require(cleanReply.isNotEmpty()) { "Auto-reply text cannot be empty." }

            val safeName = userName.trim().ifBlank { "Player" }.take(100)
            val safeEmail = userEmail.trim().take(200)
            val chatRef = db.collection("support_chats").document(uid)
            val msgId = "bot_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val msgRef = chatRef.collection("messages").document(msgId)
            docPath = msgRef.path

            db.runTransaction { tx ->
                val chatSnap = tx.get(chatRef)
                val prevUnreadAdmin = chatSnap.getLong("unreadByAdmin") ?: 0L
                if (chatSnap.exists()) {
                    tx.update(
                        chatRef,
                        mapOf(
                            "lastMessageText" to cleanReply.take(300),
                            "lastSenderRole" to "BOT",
                            "unreadByAdmin" to prevUnreadAdmin,
                            "unreadByUser" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        chatRef,
                        mapOf(
                            "userId" to uid,
                            "userName" to safeName,
                            "userEmail" to safeEmail,
                            "lastMessageText" to cleanReply.take(300),
                            "lastSenderRole" to "BOT",
                            "unreadByAdmin" to 0L,
                            "unreadByUser" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.set(
                    msgRef,
                    mapOf(
                        "userId" to uid,
                        "senderUid" to uid,
                        "senderRole" to "BOT",
                        "senderName" to "Support Assistant",
                        "text" to cleanReply,
                        "imageBase64" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureReferralCodeRegistered(userId: String, displayName: String): Result<String> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            require(uid == userId) { "User mismatch" }
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val existingCode = snap.getString("referralCode").orEmpty().trim().uppercase()
            val accountStatus = snap.getString("accountStatus").orEmpty()
            val safeName = displayName.trim().ifBlank { snap.getString("displayName").orEmpty().ifBlank { "Player" } }.take(100)

            if (existingCode.length >= 4) {
                val codeRef = db.collection("referral_codes").document(existingCode)
                val codeSnap = codeRef.get().await()
                if (!codeSnap.exists()) {
                    docPath = codeRef.path
                    codeRef.set(
                        mapOf(
                            "code" to existingCode,
                            "ownerUid" to uid,
                            "ownerName" to safeName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(existingCode)
            }

            if (!snap.exists() || accountStatus != "ACTIVE") {
                return Result.success("")
            }

            repeat(5) {
                val candidate = generateReferralCode()
                val codeRef = db.collection("referral_codes").document(candidate)
                docPath = codeRef.path
                val claimed = db.runTransaction { tx ->
                    val currentUserSnap = tx.get(userRef)
                    val currentCode = currentUserSnap.getString("referralCode").orEmpty().trim().uppercase()
                    if (currentCode.length >= 4) {
                        return@runTransaction currentCode
                    }
                    val codeSnap = tx.get(codeRef)
                    if (codeSnap.exists()) {
                        return@runTransaction ""
                    }
                    tx.set(
                        codeRef,
                        mapOf(
                            "code" to candidate,
                            "ownerUid" to uid,
                            "ownerName" to safeName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "referralCode" to candidate,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    candidate
                }.await()
                if (claimed.isNotBlank()) {
                    return Result.success(claimed)
                }
            }
            Result.failure(IllegalStateException("Could not generate a unique referral code right now."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(rawCode: String, userName: String): Result<Int> {
        var docPath = "referrals"
        return try {
            val uid = requireUserId()
            val cleanCode = rawCode.trim().uppercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            require(cleanCode.length in 4..32) { "Please enter a valid referral code." }

            val codeRef = db.collection("referral_codes").document(cleanCode)
            val claimRef = db.collection("referrals").document(uid)
            val userRef = db.collection("users").document(uid)
            val settingsRef = db.collection("app_config").document("settings")
            val txnId = "txn_ref_claim_${uid.take(12)}_${cleanCode.take(12)}"
            val txnRef = userRef.collection("transactions").document(txnId)
            val safeName = userName.trim().ifBlank { "Player" }.take(100)
            docPath = claimRef.path

            val awardedCoins = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val user = userSnap.toObject(UserAccountDoc::class.java)
                    ?: throw IllegalStateException("User profile not found.")
                if (user.accountStatus != "ACTIVE") {
                    throw IllegalStateException("Your account is currently blocked.")
                }
                if (user.referredBy.isNotBlank()) {
                    throw IllegalStateException("You have already claimed a referral bonus.")
                }

                val existingClaimSnap = tx.get(claimRef)
                if (existingClaimSnap.exists()) {
                    throw IllegalStateException("Referral bonus has already been claimed on this account.")
                }

                val codeSnap = tx.get(codeRef)
                if (!codeSnap.exists()) {
                    throw IllegalStateException("Invalid referral code. Please check and try again.")
                }

                val referrerUid = codeSnap.getString("ownerUid").orEmpty()
                if (referrerUid.isBlank()) {
                    throw IllegalStateException("Invalid referral code.")
                }
                if (referrerUid == uid) {
                    throw IllegalStateException("You cannot use your own referral code.")
                }

                val settingsSnap = tx.get(settingsRef)
                val configuredBonus = if (settingsSnap.exists()) {
                    settingsSnap.getLong("referralBonusCoins")?.coerceIn(1L, 100000L) ?: REFERRAL_BONUS_COINS
                } else {
                    REFERRAL_BONUS_COINS
                }
                val reward = configuredBonus
                val newBalance = (user.coinBalance + reward).coerceAtLeast(0L)
                val newEarned = (user.totalCoinsEarned + reward).coerceAtLeast(0L)

                tx.set(
                    claimRef,
                    mapOf(
                        "claimedByUid" to uid,
                        "claimedByName" to safeName,
                        "referrerUid" to referrerUid,
                        "referralCode" to cleanCode,
                        "rewardCoins" to reward,
                        "referrerRewardCredited" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsEarned" to newEarned,
                        "referredBy" to referrerUid,
                        "referredByCode" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "REFERRAL_BONUS",
                        "title" to "Referral Bonus ($cleanCode)".take(120),
                        "levelNumber" to 0L,
                        "coinAmount" to reward,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                reward.toInt()
            }.await()

            Result.success(awardedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyReferrals(userId: String): Flow<List<ReferralClaimDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ReferralClaimDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun creditPendingReferrerBonus(claim: ReferralClaimDoc): Result<Int> {
        var docPath = "referrals/${claim.claimedByUid}"
        return try {
            val uid = requireUserId()
            if (claim.referrerUid != uid || claim.claimedByUid.isBlank() || claim.referrerRewardCredited) {
                return Result.success(0)
            }
            val claimRef = db.collection("referrals").document(claim.claimedByUid)
            val userRef = db.collection("users").document(uid)
            val txnId = "txn_ref_earn_${claim.claimedByUid.take(24)}"
            val txnRef = userRef.collection("transactions").document(txnId)
            docPath = claimRef.path

            val credited = db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists()) return@runTransaction 0
                val alreadyCredited = claimSnap.getBoolean("referrerRewardCredited") ?: true
                val ownerReferrer = claimSnap.getString("referrerUid").orEmpty()
                if (alreadyCredited || ownerReferrer != uid) {
                    return@runTransaction 0
                }

                val userSnap = tx.get(userRef)
                val user = userSnap.toObject(UserAccountDoc::class.java) ?: return@runTransaction 0
                if (user.accountStatus != "ACTIVE") return@runTransaction 0

                val reward = (claimSnap.getLong("rewardCoins") ?: REFERRAL_BONUS_COINS).coerceAtLeast(1L)
                val friendName = claimSnap.getString("claimedByName").orEmpty().ifBlank { "Friend" }

                tx.update(
                    claimRef,
                    mapOf(
                        "referrerRewardCredited" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (user.coinBalance + reward),
                        "totalCoinsEarned" to (user.totalCoinsEarned + reward),
                        "referralCount" to (user.referralCount + 1L),
                        "referralEarningsCoins" to (user.referralEarningsCoins + reward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "REFERRAL_BONUS",
                        "title" to "Referral Bonus ($friendName)".take(120),
                        "levelNumber" to 0L,
                        "coinAmount" to reward,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                reward.toInt()
            }.await()

            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Automatically deletes coin transactions and finalized withdrawals (SUCCESS/REJECTED)
     * older than 30 days to enforce the 30-day history retention policy.
     */
    suspend fun purgeExpiredHistoryOlderThan30Days(userId: String): Result<Int> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            if (uid != userId) return Result.success(0)
            // Add 2-minute safety buffer beyond 30 days so server-side rules check never rejects for clock skew
            val cutoffMs = System.currentTimeMillis() - THIRTY_DAYS_MS - 120_000L
            var deletedCount = 0

            val txnSnap = db.collection("users").document(uid).collection("transactions").get().await()
            for (doc in txnSnap.documents) {
                val createdMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: continue
                if (createdMs < cutoffMs) {
                    docPath = doc.reference.path
                    runCatching {
                        doc.reference.delete().await()
                        deletedCount++
                    }
                }
            }

            docPath = "withdrawals"
            val wdSnap = db.collection("withdrawals").whereEqualTo("userId", uid).get().await()
            for (doc in wdSnap.documents) {
                val status = doc.getString("status").orEmpty().uppercase()
                if (status != "SUCCESS" && status != "REJECTED") continue
                val createdMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: continue
                if (createdMs < cutoffMs) {
                    docPath = doc.reference.path
                    runCatching {
                        doc.reference.delete().await()
                        deletedCount++
                    }
                }
            }

            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimSpinReward(rewardCoins: Int, uniqueClaimId: String): Result<Int> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(rewardCoins in 1..RewardsConfigDoc.MAX_REWARD_COINS) { "Invalid spin reward amount" }
            val cleanClaimId = sanitizeClaimId(uniqueClaimId, "spin_${uid.take(8)}")
            val dayKey = utcDayKey()
            val userRef = db.collection("users").document(uid)
            val spinSettingsRef = db.collection("gameSettings").document("spin")
            val legacyRewardsRef = db.collection("app_config").document("rewards")
            val claimRef = db.collection("gameClaims").document(cleanClaimId)
            docPath = claimRef.path

            val credited = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val claimSnap = tx.get(claimRef)
                val spinSnap = tx.get(spinSettingsRef)
                val legacySnap = tx.get(legacyRewardsRef)

                if (claimSnap.exists()) {
                    throw IllegalStateException("This spin reward has already been claimed.")
                }
                val user = userSnap.toObject(UserAccountDoc::class.java)
                    ?: throw IllegalStateException("User profile not found.")
                if (user.accountStatus != "ACTIVE") {
                    throw IllegalStateException("Your account is currently blocked.")
                }

                var rewardsCfg = if (legacySnap.exists()) legacySnap.toRewardsConfigDocSafe() else RewardsConfigDoc()
                spinSnap.data?.takeIf { spinSnap.exists() }?.let { raw ->
                    rewardsCfg = RewardsConfigMapper.applySpinSettingsMap(rewardsCfg, raw)
                }

                if (!rewardsCfg.spinEnabled || rewardsCfg.safeSpinDailyLimit <= 0) {
                    throw IllegalStateException("Spin Wheel is currently paused by admin.")
                }
                val dailyLimit = rewardsCfg.safeSpinDailyLimit.toLong()
                val allowedValues = rewardsCfg.safeSpinValues
                if (rewardCoins !in allowedValues) {
                    throw IllegalStateException("Spin wheel rewards were updated. Please spin again!")
                }
                val usedToday = if (user.spinDayKey == dayKey) user.spinsUsedToday.coerceAtLeast(0L) else 0L
                if (usedToday >= dailyLimit) {
                    throw IllegalStateException("Daily Spin Limit Reached. Come Back Tomorrow!")
                }
                val nextCount = usedToday + 1L
                val newBalance = (user.coinBalance + rewardCoins.toLong()).coerceAtLeast(0L)
                val newEarned = (user.totalCoinsEarned + rewardCoins.toLong()).coerceAtLeast(0L)
                val txnId = "txn_$cleanClaimId".take(120)
                val userTxnRef = userRef.collection("transactions").document(txnId)
                val globalTxnRef = db.collection("walletTransactions").document(txnId)
                val title = "Spin Wheel Win (+$rewardCoins Coins)".take(120)

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsEarned" to newEarned,
                        "spinDayKey" to dayKey,
                        "spinsUsedToday" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "gameType" to "SPIN",
                        "rewardCoins" to rewardCoins.toLong(),
                        "claimDate" to dayKey,
                        "claimTimestamp" to FieldValue.serverTimestamp(),
                        "status" to "COMPLETED",
                        "uniqueClaimId" to cleanClaimId
                    )
                )

                tx.set(
                    userTxnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "SPIN_REWARD",
                        "title" to title,
                        "levelNumber" to 0L,
                        "coinAmount" to rewardCoins.toLong(),
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    globalTxnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "SPIN_REWARD",
                        "amount" to rewardCoins.toLong(),
                        "description" to title,
                        "gameType" to "SPIN",
                        "transactionId" to txnId,
                        "timestamp" to FieldValue.serverTimestamp(),
                        "status" to "COMPLETED"
                    )
                )
                rewardCoins
            }.await()

            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimScratchReward(uniqueClaimId: String): Result<Int> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanClaimId = sanitizeClaimId(uniqueClaimId, "scratch_${uid.take(8)}")
            val dayKey = utcDayKey()
            val userRef = db.collection("users").document(uid)
            val scratchSettingsRef = db.collection("gameSettings").document("scratch")
            val legacyRewardsRef = db.collection("app_config").document("rewards")
            val claimRef = db.collection("gameClaims").document(cleanClaimId)
            docPath = claimRef.path

            val credited = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val claimSnap = tx.get(claimRef)
                val scratchSnap = tx.get(scratchSettingsRef)
                val legacySnap = tx.get(legacyRewardsRef)

                if (claimSnap.exists()) {
                    throw IllegalStateException("This scratch card has already been claimed.")
                }
                val user = userSnap.toObject(UserAccountDoc::class.java)
                    ?: throw IllegalStateException("User profile not found.")
                if (user.accountStatus != "ACTIVE") {
                    throw IllegalStateException("Your account is currently blocked.")
                }

                var rewardsCfg = if (legacySnap.exists()) legacySnap.toRewardsConfigDocSafe() else RewardsConfigDoc()
                scratchSnap.data?.takeIf { scratchSnap.exists() }?.let { raw ->
                    rewardsCfg = RewardsConfigMapper.applyScratchSettingsMap(rewardsCfg, raw)
                }

                if (!rewardsCfg.scratchEnabled || rewardsCfg.safeScratchDailyLimit <= 0) {
                    throw IllegalStateException("Scratch Card is currently paused by admin.")
                }
                val dailyLimit = rewardsCfg.safeScratchDailyLimit.toLong()
                val enabledPool = rewardsCfg.safeScratchRewards
                if (enabledPool.isEmpty()) {
                    throw IllegalStateException("No scratch card rewards are configured.")
                }
                val usedToday = if (user.scratchDayKey == dayKey) user.scratchesUsedToday.coerceAtLeast(0L) else 0L
                if (usedToday >= dailyLimit) {
                    throw IllegalStateException("Daily Limit Reached. Come Back Tomorrow!")
                }
                // Select random reward from the live enabled admin-configured pool inside the transaction
                val rewardCoins = enabledPool[java.security.SecureRandom().nextInt(enabledPool.size)]
                val nextCount = usedToday + 1L
                val newBalance = (user.coinBalance + rewardCoins.toLong()).coerceAtLeast(0L)
                val newEarned = (user.totalCoinsEarned + rewardCoins.toLong()).coerceAtLeast(0L)
                val txnId = "txn_$cleanClaimId".take(120)
                val userTxnRef = userRef.collection("transactions").document(txnId)
                val globalTxnRef = db.collection("walletTransactions").document(txnId)
                val title = "Scratch Card Win (+$rewardCoins Coins)".take(120)

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsEarned" to newEarned,
                        "scratchDayKey" to dayKey,
                        "scratchesUsedToday" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "gameType" to "SCRATCH",
                        "rewardCoins" to rewardCoins.toLong(),
                        "claimDate" to dayKey,
                        "claimTimestamp" to FieldValue.serverTimestamp(),
                        "status" to "COMPLETED",
                        "uniqueClaimId" to cleanClaimId
                    )
                )

                tx.set(
                    userTxnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "SCRATCH_REWARD",
                        "title" to title,
                        "levelNumber" to 0L,
                        "coinAmount" to rewardCoins.toLong(),
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    globalTxnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "SCRATCH_REWARD",
                        "amount" to rewardCoins.toLong(),
                        "description" to title,
                        "gameType" to "SCRATCH",
                        "transactionId" to txnId,
                        "timestamp" to FieldValue.serverTimestamp(),
                        "status" to "COMPLETED"
                    )
                )
                rewardCoins
            }.await()

            Result.success(credited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyBonus(): Result<Pair<Int, Int>> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val dayKey = utcDayKey()
            // Deterministic per-user, per-UTC-day claim ID guarantees zero duplicate claims even across devices
            val claimId = "daily_${uid.take(64)}_$dayKey"
            val userRef = db.collection("users").document(uid)
            val dailySettingsRef = db.collection("gameSettings").document("dailyReward")
            val legacyRewardsRef = db.collection("app_config").document("rewards")
            val claimRef = db.collection("gameClaims").document(claimId)
            docPath = claimRef.path

            val result = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val claimSnap = tx.get(claimRef)
                val dailySnap = tx.get(dailySettingsRef)
                val legacySnap = tx.get(legacyRewardsRef)

                if (claimSnap.exists()) {
                    throw IllegalStateException("Today's daily reward has already been claimed!")
                }
                val user = userSnap.toObject(UserAccountDoc::class.java)
                    ?: throw IllegalStateException("User profile not found.")
                if (user.accountStatus != "ACTIVE") {
                    throw IllegalStateException("Your account is currently blocked.")
                }
                if (user.lastDailyClaimDay == dayKey) {
                    throw IllegalStateException("Today's daily reward has already been claimed!")
                }

                var rewardsCfg = if (legacySnap.exists()) legacySnap.toRewardsConfigDocSafe() else RewardsConfigDoc()
                dailySnap.data?.takeIf { dailySnap.exists() }?.let { raw ->
                    rewardsCfg = RewardsConfigMapper.applyDailyRewardSettingsMap(rewardsCfg, raw)
                }
                if (!rewardsCfg.dailyRewardsEnabled) {
                    throw IllegalStateException("Daily Rewards are currently paused by admin.")
                }

                val dailyList = rewardsCfg.safeDailyRewards
                val nextStreak = (user.dailyStreakCount.toInt().coerceAtLeast(0) % dailyList.size) + 1
                val rewardCoins = dailyList[nextStreak - 1]
                val newBalance = (user.coinBalance + rewardCoins.toLong()).coerceAtLeast(0L)
                val newEarned = (user.totalCoinsEarned + rewardCoins.toLong()).coerceAtLeast(0L)
                val txnId = "txn_$claimId".take(120)
                val userTxnRef = userRef.collection("transactions").document(txnId)
                val globalTxnRef = db.collection("walletTransactions").document(txnId)
                val title = "Daily Check-In Day $nextStreak (+$rewardCoins Coins)".take(120)

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalCoinsEarned" to newEarned,
                        "lastDailyClaimDay" to dayKey,
                        "dailyStreakCount" to nextStreak.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    claimRef,
                    mapOf(
                        "userId" to uid,
                        "gameType" to "DAILY_REWARD",
                        "rewardCoins" to rewardCoins.toLong(),
                        "claimDate" to dayKey,
                        "claimTimestamp" to FieldValue.serverTimestamp(),
                        "status" to "COMPLETED",
                        "uniqueClaimId" to claimId
                    )
                )

                tx.set(
                    userTxnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "DAILY_REWARD",
                        "title" to title,
                        "levelNumber" to 0L,
                        "coinAmount" to rewardCoins.toLong(),
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    globalTxnRef,
                    mapOf(
                        "userId" to uid,
                        "transactionType" to "DAILY_REWARD",
                        "amount" to rewardCoins.toLong(),
                        "description" to title,
                        "gameType" to "DAILY_REWARD",
                        "transactionId" to txnId,
                        "timestamp" to FieldValue.serverTimestamp(),
                        "status" to "COMPLETED"
                    )
                )
                rewardCoins to nextStreak
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun sanitizeClaimId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(110)
        return if (cleaned.length >= 6) cleaned else "${fallbackPrefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    }

    // -----------------------------------------------------------------------------------------
    // Sanitized Leaderboard (/leaderboard/{uid}), Announcements (/announcements), Notifications
    // -----------------------------------------------------------------------------------------

    fun observeTopLeaderboard(limitCount: Long = 50L): Flow<List<LeaderboardEntryDoc>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .limit(limitCount.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LeaderboardEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntryDoc> { it.totalCoinsEarned }
                            .thenByDescending { it.bestLevel }
                            .thenByDescending { it.coinBalance }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncMyLeaderboardEntry(
        userDoc: UserAccountDoc,
        photoUrl: String
    ): Result<Unit> {
        val uid = userDoc.userId.ifBlank { userDoc.id }
        val path = "leaderboard/$uid"
        return try {
            val currentUid = requireUserId()
            if (uid != currentUid || userDoc.accountStatus != "ACTIVE") {
                return Result.success(Unit)
            }
            val safeName = userDoc.displayName.trim().ifBlank { "Player" }.take(100)
            val safePhoto = photoUrl.trim().take(500).let {
                if (it.startsWith("https://", ignoreCase = true)) it else ""
            }
            val payload = mapOf(
                "userId" to currentUid,
                "displayName" to safeName,
                "photoUrl" to safePhoto,
                "totalCoinsEarned" to userDoc.totalCoinsEarned.coerceAtLeast(0L),
                "coinBalance" to userDoc.coinBalance.coerceAtLeast(0L),
                "bestLevel" to userDoc.bestLevel.coerceAtLeast(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(currentUid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublishedAnnouncements(): Flow<List<AnnouncementDoc>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AnnouncementDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<UserNotificationDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserNotificationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val currentUid = requireUserId()
            if (currentUid != userId) return Result.failure(IllegalStateException("Forbidden"))
            db.collection("users").document(userId)
                .collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(userId: String, unreadIds: List<String>): Result<Unit> {
        val path = "users/$userId/notifications"
        return try {
            val currentUid = requireUserId()
            if (currentUid != userId || unreadIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unreadIds.take(40).forEach { id ->
                val ref = db.collection("users").document(userId)
                    .collection("notifications").document(id)
                batch.update(ref, "read", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateReferralCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = java.security.SecureRandom()
        val suffix = buildString(6) {
            repeat(6) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
        return "GK$suffix"
    }

    companion object {
        private const val TAG_USER_UPDATE = "UserAppUpdate"
        const val COINS_PER_RUPEE = 1000L
        const val MIN_WITHDRAW_RS = 10
        const val MAX_WITHDRAW_RS = 100
        const val REFERRAL_BONUS_COINS = 200L
        const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
        const val MAX_SPINS_PER_DAY = 3L
        const val MAX_SCRATCHES_PER_DAY = 3L
        val DAILY_STREAK_REWARDS = listOf(25, 40, 60, 80, 100, 130, 200)

        fun utcDayKey(nowMs: Long = System.currentTimeMillis()): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return sdf.format(Date(nowMs))
        }
    }
}
