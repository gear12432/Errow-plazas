package com.gkerrowplazaadmin.plaza.data

import android.content.Context
import com.gkerrowplazaadmin.plaza.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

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
                        snap.toObject(AdminAppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: AdminAppSettings()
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
            val cleanApkUrl = settings.apkDownloadUrl.trim().take(500)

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
                "apkDownloadUrl" to cleanApkUrl,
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
}
