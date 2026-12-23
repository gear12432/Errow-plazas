package com.gkerrowplazaadmin.plaza.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gkerrowplazaadmin.plaza.data.AdminAdMobConfig
import com.gkerrowplazaadmin.plaza.data.AdminAnnouncementRecord
import com.gkerrowplazaadmin.plaza.data.AdminAppSettings
import com.gkerrowplazaadmin.plaza.data.AdminAppUpdateRecord
import com.gkerrowplazaadmin.plaza.data.AdminBankAccountRecord
import com.gkerrowplazaadmin.plaza.data.AdminGameSettingsSubScreen
import com.gkerrowplazaadmin.plaza.data.AdminRepository
import com.gkerrowplazaadmin.plaza.data.AdminRewardsConfig
import com.gkerrowplazaadmin.plaza.data.AdminScratchRewardItem
import com.gkerrowplazaadmin.plaza.data.AdminSection
import com.gkerrowplazaadmin.plaza.data.AdminSpinSegment
import com.gkerrowplazaadmin.plaza.data.AdminSupportChatRecord
import com.gkerrowplazaadmin.plaza.data.AdminSupportMessageRecord
import com.gkerrowplazaadmin.plaza.data.AdminUpdateDiagnostics
import com.gkerrowplazaadmin.plaza.data.AdminUserRecord
import com.gkerrowplazaadmin.plaza.data.AdminWalletTransactionRecord
import com.gkerrowplazaadmin.plaza.data.AdminWithdrawalRecord
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val isVerifyingAccess: Boolean = true,
    val isAuthorizedAdmin: Boolean = false,
    val adminEmail: String = "",
    val activeSection: AdminSection = AdminSection.DASHBOARD,
    val users: List<AdminUserRecord> = emptyList(),
    val withdrawals: List<AdminWithdrawalRecord> = emptyList(),
    val adMobConfig: AdminAdMobConfig = AdminAdMobConfig(),
    val appSettings: AdminAppSettings = AdminAppSettings(),
    val rewardsConfig: AdminRewardsConfig = AdminRewardsConfig(),
    val gameSettingsSubScreen: AdminGameSettingsSubScreen = AdminGameSettingsSubScreen.HUB,
    val appUpdateRecord: AdminAppUpdateRecord = AdminAppUpdateRecord(),
    val updateDiagnostics: AdminUpdateDiagnostics = AdminUpdateDiagnostics(),
    val selectedUserDetailsId: String? = null,
    val selectedUserTransactions: List<AdminWalletTransactionRecord> = emptyList(),
    val selectedUserBankAccounts: List<AdminBankAccountRecord> = emptyList(),
    val supportChats: List<AdminSupportChatRecord> = emptyList(),
    val announcements: List<AdminAnnouncementRecord> = emptyList(),
    val selectedChatUserId: String? = null,
    val selectedChatUserName: String = "",
    val selectedChatUserEmail: String = "",
    val selectedChatMessages: List<AdminSupportMessageRecord> = emptyList(),
    val isSendingChatMessage: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
) {
    val totalUsersCount: Int get() = users.size
    val activeUsersCount: Int get() = users.count { it.accountStatus != "BLOCKED" }
    val blockedUsersCount: Int get() = users.count { it.accountStatus == "BLOCKED" }
    val pendingWithdrawalsCount: Int get() = withdrawals.count { it.status == "PENDING" }
    val successWithdrawalsCount: Int get() = withdrawals.count { it.status == "SUCCESS" }
    val totalPaidOutRupees: Long get() = withdrawals.filter { it.status == "SUCCESS" }.sumOf { it.amountRupees }
    val totalUnreadAdminChats: Long get() = supportChats.sumOf { it.unreadByAdmin }

    val selectedUserDetails: AdminUserRecord?
        get() = selectedUserDetailsId?.let { targetId ->
            users.firstOrNull { it.id == targetId || it.userId == targetId }
        }

    val selectedUserWithdrawals: List<AdminWithdrawalRecord>
        get() = selectedUserDetailsId?.let { targetId ->
            withdrawals.filter { it.userId == targetId }
        } ?: emptyList()
}

class AdminViewModel(
    private val repository: AdminRepository,
    private val currentUser: FirebaseUser
) : ViewModel() {

    private val initialFirebaseTarget = repository.getFirebaseTargetInfo()

    private val _uiState = MutableStateFlow(
        AdminUiState(
            adminEmail = currentUser.email.orEmpty(),
            updateDiagnostics = AdminUpdateDiagnostics(
                projectId = initialFirebaseTarget.first,
                databaseId = initialFirebaseTarget.second
            )
        )
    )
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private var userDetailsTxnJob: Job? = null
    private var userDetailsBankJob: Job? = null
    private var chatMessagesJob: Job? = null

    init {
        viewModelScope.launch {
            val authorized = repository.verifyAdminAccess(currentUser)
            _uiState.update {
                it.copy(
                    isVerifyingAccess = false,
                    isAuthorizedAdmin = authorized
                )
            }
            if (!authorized) return@launch

            val uid = currentUser.uid

            launch {
                repository.observeAllUsers(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        _uiState.update { it.copy(errorMessage = "Could not load users: ${error.message}") }
                    }
                    .collect { list ->
                        _uiState.update { it.copy(users = list) }
                    }
            }

            launch {
                repository.observeAllWithdrawals(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        _uiState.update { it.copy(errorMessage = "Could not load withdrawals: ${error.message}") }
                    }
                    .collect { list ->
                        _uiState.update { it.copy(withdrawals = list) }
                    }
            }

            launch {
                repository.observeAdMobConfig(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { cfg ->
                        _uiState.update { it.copy(adMobConfig = cfg) }
                    }
            }

            launch {
                repository.observeAppSettings(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { settings ->
                        _uiState.update { state ->
                            val updatedDiag = if (!state.appUpdateRecord.existsOnServer) {
                                buildDiagnosticsFromSettings(state.updateDiagnostics, settings)
                            } else {
                                state.updateDiagnostics
                            }
                            state.copy(
                                appSettings = settings,
                                updateDiagnostics = updatedDiag
                            )
                        }
                    }
            }

            launch {
                repository.observeRewardsConfig(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { cfg ->
                        _uiState.update { it.copy(rewardsConfig = cfg) }
                    }
            }

            launch {
                repository.observeAppUpdateRecord(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        _uiState.update { state ->
                            state.copy(
                                updateDiagnostics = state.updateDiagnostics.copy(
                                    firebaseConnected = false,
                                    lastPublishError = "Observer error: ${error.message}"
                                )
                            )
                        }
                    }
                    .collect { record ->
                        _uiState.update { state ->
                            val updatedDiag = if (record.existsOnServer) {
                                buildDiagnosticsFromRecord(
                                    current = state.updateDiagnostics,
                                    record = record,
                                    serverVerified = state.updateDiagnostics.serverVerified,
                                    lastError = state.updateDiagnostics.lastPublishError
                                )
                            } else {
                                buildDiagnosticsFromSettings(state.updateDiagnostics, state.appSettings)
                            }
                            state.copy(
                                appUpdateRecord = record,
                                updateDiagnostics = updatedDiag
                            )
                        }
                    }
            }

            launch {
                repository.observeAllSupportChats(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { chats ->
                        _uiState.update { it.copy(supportChats = chats) }
                    }
            }

            launch {
                repository.observeAnnouncements(uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { items ->
                        _uiState.update { it.copy(announcements = items) }
                    }
            }

            onVerifyAppUpdateConnection()
        }
    }

    fun onSelectSection(section: AdminSection) {
        onCloseUserDetails()
        onCloseUserChat()
        _uiState.update {
            it.copy(
                activeSection = section,
                gameSettingsSubScreen = AdminGameSettingsSubScreen.HUB
            )
        }
    }

    fun onOpenGameSettingsSubScreen(subScreen: AdminGameSettingsSubScreen) {
        _uiState.update { it.copy(gameSettingsSubScreen = subScreen) }
    }

    fun onOpenUserDetails(user: AdminUserRecord) {
        val targetId = user.id.ifBlank { user.userId }
        if (targetId.isBlank()) return
        userDetailsTxnJob?.cancel()
        userDetailsBankJob?.cancel()

        _uiState.update {
            it.copy(
                selectedUserDetailsId = targetId,
                selectedUserTransactions = emptyList(),
                selectedUserBankAccounts = emptyList()
            )
        }

        val adminUid = currentUser.uid
        userDetailsTxnJob = viewModelScope.launch {
            repository.observeUserTransactions(adminUid, targetId)
                .collect { txns ->
                    _uiState.update { it.copy(selectedUserTransactions = txns) }
                }
        }
        userDetailsBankJob = viewModelScope.launch {
            repository.observeUserBankAccounts(adminUid, targetId)
                .collect { banks ->
                    _uiState.update { it.copy(selectedUserBankAccounts = banks) }
                }
        }
    }

    fun onCloseUserDetails() {
        userDetailsTxnJob?.cancel()
        userDetailsBankJob?.cancel()
        _uiState.update {
            it.copy(
                selectedUserDetailsId = null,
                selectedUserTransactions = emptyList(),
                selectedUserBankAccounts = emptyList()
            )
        }
    }

    fun showToastMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message, errorMessage = null) }
    }

    fun showErrorMessage(message: String) {
        _uiState.update { it.copy(errorMessage = message, statusMessage = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun onToggleBlockUser(user: AdminUserRecord) {
        val willBlock = user.accountStatus != "BLOCKED"
        runAction(
            successMsg = if (willBlock) "${user.displayName} blocked" else "${user.displayName} unblocked"
        ) {
            repository.setUserBlockStatus(user.id.ifBlank { user.userId }, willBlock)
        }
    }

    fun onOpenUserChat(userId: String, userName: String, userEmail: String) {
        val cleanId = userId.trim()
        if (cleanId.isBlank()) return
        chatMessagesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedChatUserId = cleanId,
                selectedChatUserName = userName.ifBlank { "Player" },
                selectedChatUserEmail = userEmail,
                selectedChatMessages = emptyList()
            )
        }
        val adminUid = currentUser.uid
        chatMessagesJob = viewModelScope.launch {
            repository.observeSupportMessages(adminUid, cleanId)
                .collect { msgs ->
                    _uiState.update { it.copy(selectedChatMessages = msgs) }
                    repository.markAdminSupportChatRead(cleanId)
                }
        }
        viewModelScope.launch {
            repository.markAdminSupportChatRead(cleanId)
        }
    }

    fun onCloseUserChat() {
        chatMessagesJob?.cancel()
        _uiState.update {
            it.copy(
                selectedChatUserId = null,
                selectedChatUserName = "",
                selectedChatUserEmail = "",
                selectedChatMessages = emptyList(),
                isSendingChatMessage = false
            )
        }
    }

    fun onSendAdminChatMessage(text: String, imageBase64: String) {
        val st = _uiState.value
        val targetUserId = st.selectedChatUserId ?: return
        if (st.isSendingChatMessage) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingChatMessage = true, errorMessage = null) }
            val result = repository.sendAdminSupportMessage(
                userId = targetUserId,
                userName = st.selectedChatUserName,
                userEmail = st.selectedChatUserEmail,
                text = text,
                imageBase64 = imageBase64
            )
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSendingChatMessage = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSendingChatMessage = false,
                            errorMessage = err.message ?: "Failed to send message"
                        )
                    }
                }
            )
        }
    }

    fun onReleaseDeviceLock(deviceId: String) {
        runAction(successMsg = "Device sign-up lock released!") {
            repository.releaseDeviceRegistration(deviceId)
        }
    }

    fun onDeleteUser(user: AdminUserRecord) {
        val targetId = user.id.ifBlank { user.userId }
        runAction(successMsg = "Deleted user ${user.displayName}") {
            val res = repository.deleteUserAccount(targetId, user.deviceId)
            if (res.isSuccess && _uiState.value.selectedUserDetailsId == targetId) {
                onCloseUserDetails()
            }
            res
        }
    }

    fun onAdjustUserBalance(user: AdminUserRecord, deltaCoins: Long, note: String) {
        val label = if (deltaCoins > 0) "Credited +$deltaCoins coins" else "Debited $deltaCoins coins"
        runAction(successMsg = "$label for ${user.displayName}") {
            repository.adjustUserBalance(user.id.ifBlank { user.userId }, deltaCoins, note)
        }
    }

    fun onUpdateWithdrawal(withdrawal: AdminWithdrawalRecord, newStatus: String, note: String) {
        runAction(successMsg = "Withdrawal ₹${withdrawal.amountRupees} marked $newStatus") {
            repository.updateWithdrawalStatus(withdrawal, newStatus, note)
        }
    }

    fun onSaveAdMobConfig(updated: AdminAdMobConfig) {
        val label = if (updated.adsEnabled) "AdMob Ads ENABLED & saved live!" else "AdMob Ads DISABLED across User App!"
        runAction(successMsg = label) {
            repository.saveAdMobConfig(updated)
        }
    }

    fun onSaveAppSettings(updated: AdminAppSettings) {
        runAction(successMsg = "App Settings saved live to User App!") {
            repository.saveAppSettings(updated)
        }
    }

    fun onSaveSpinGameSettings(
        isEnabled: Boolean,
        dailyFreeSpins: Long,
        segments: List<AdminSpinSegment>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveSpinGameSettings(
                isEnabled = isEnabled,
                dailyFreeSpins = dailyFreeSpins,
                segments = segments,
                currentConfig = _uiState.value.rewardsConfig
            )
            result.fold(
                onSuccess = { verified ->
                    val enabledCount = verified.toSpinSegments().count { it.enabled }
                    val stateText = if (verified.spinEnabled) "LIVE ($enabledCount active slices, ${verified.spinDailyLimit}/day)" else "PAUSED"
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            rewardsConfig = verified,
                            statusMessage = "Spin Game Settings saved & verified! $stateText"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Failed to save Spin Game Settings"
                        )
                    }
                }
            )
        }
    }

    fun onSaveScratchGameSettings(
        isEnabled: Boolean,
        dailyFreeScratch: Long,
        rewardItems: List<AdminScratchRewardItem>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveScratchGameSettings(
                isEnabled = isEnabled,
                dailyFreeScratch = dailyFreeScratch,
                rewardItems = rewardItems,
                currentConfig = _uiState.value.rewardsConfig
            )
            result.fold(
                onSuccess = { verified ->
                    val enabledCount = verified.toScratchRewardItems().count { it.enabled }
                    val stateText = if (verified.scratchEnabled) "LIVE ($enabledCount active rewards, ${verified.scratchDailyLimit}/day)" else "PAUSED"
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            rewardsConfig = verified,
                            statusMessage = "Scratch Card Settings saved & verified! $stateText"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Failed to save Scratch Card Settings"
                        )
                    }
                }
            )
        }
    }

    fun onSaveDailyRewardSettings(
        isEnabled: Boolean,
        dailyRewards: List<Int>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveDailyRewardSettings(
                isEnabled = isEnabled,
                dailyRewards = dailyRewards,
                currentConfig = _uiState.value.rewardsConfig
            )
            result.fold(
                onSuccess = { verified ->
                    val stateText = if (verified.dailyRewardsEnabled) "LIVE (Days 1–7 updated)" else "PAUSED"
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            rewardsConfig = verified,
                            statusMessage = "Daily Reward Settings saved & verified! $stateText"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Failed to save Daily Reward Settings"
                        )
                    }
                }
            )
        }
    }

    fun onPublishAppUpdate(
        versionCode: Long,
        versionName: String,
        apkDownloadUrl: String,
        updateMessage: String,
        forceUpdate: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveAppUpdateConfig(
                versionCode = versionCode,
                versionName = versionName,
                apkDownloadUrl = apkDownloadUrl,
                updateMessage = updateMessage,
                forceUpdate = forceUpdate,
                publish = true,
                fallbackSettings = _uiState.value.appSettings
            )
            result.fold(
                onSuccess = { verifiedRecord ->
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            appUpdateRecord = verifiedRecord,
                            updateDiagnostics = buildDiagnosticsFromRecord(
                                current = state.updateDiagnostics,
                                record = verifiedRecord,
                                serverVerified = true,
                                lastError = null
                            ),
                            statusMessage = "Firebase verified! Published v${verifiedRecord.versionName} (Code ${verifiedRecord.versionCode}) live to users."
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Failed to publish update to Firebase"
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            errorMessage = msg,
                            updateDiagnostics = state.updateDiagnostics.copy(
                                firebaseConnected = false,
                                serverVerified = false,
                                lastPublishError = msg
                            )
                        )
                    }
                }
            )
        }
    }

    fun onSaveDraftAppUpdate(
        versionCode: Long,
        versionName: String,
        apkDownloadUrl: String,
        updateMessage: String,
        forceUpdate: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveAppUpdateConfig(
                versionCode = versionCode,
                versionName = versionName,
                apkDownloadUrl = apkDownloadUrl,
                updateMessage = updateMessage,
                forceUpdate = forceUpdate,
                publish = false,
                fallbackSettings = _uiState.value.appSettings
            )
            result.fold(
                onSuccess = { verifiedRecord ->
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            appUpdateRecord = verifiedRecord,
                            updateDiagnostics = buildDiagnosticsFromRecord(
                                current = state.updateDiagnostics,
                                record = verifiedRecord,
                                serverVerified = true,
                                lastError = null
                            ),
                            statusMessage = "Update draft saved & verified on Firebase (hidden from users)."
                        )
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Failed to save draft"
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            errorMessage = msg,
                            updateDiagnostics = state.updateDiagnostics.copy(
                                serverVerified = false,
                                lastPublishError = msg
                            )
                        )
                    }
                }
            )
        }
    }

    fun onUnpublishAppUpdate() {
        val rec = _uiState.value.appUpdateRecord
        val current = _uiState.value.appSettings
        val verCode = if (rec.existsOnServer) rec.versionCode else current.latestVersionCode
        val verName = if (rec.existsOnServer) rec.versionName else current.latestVersionName
        val url = if (rec.existsOnServer) rec.apkUrl else current.apkDownloadUrl
        val msg = if (rec.existsOnServer) rec.updateMessage else current.updateMessage
        val force = if (rec.existsOnServer) rec.forceUpdate else current.forceUpdate

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveAppUpdateConfig(
                versionCode = verCode,
                versionName = verName,
                apkDownloadUrl = url,
                updateMessage = msg,
                forceUpdate = force,
                publish = false,
                fallbackSettings = current
            )
            result.fold(
                onSuccess = { verifiedRecord ->
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            appUpdateRecord = verifiedRecord,
                            updateDiagnostics = buildDiagnosticsFromRecord(
                                current = state.updateDiagnostics,
                                record = verifiedRecord,
                                serverVerified = true,
                                lastError = null
                            ),
                            statusMessage = "App update unpublished & verified on Firebase."
                        )
                    }
                },
                onFailure = { err ->
                    val errMsg = err.message ?: "Failed to unpublish update"
                    _uiState.update { state ->
                        state.copy(
                            isBusy = false,
                            errorMessage = errMsg,
                            updateDiagnostics = state.updateDiagnostics.copy(
                                serverVerified = false,
                                lastPublishError = errMsg
                            )
                        )
                    }
                }
            )
        }
    }

    fun onVerifyAppUpdateConnection() {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    updateDiagnostics = state.updateDiagnostics.copy(
                        isCheckingConnection = true
                    )
                )
            }
            val result = repository.verifyAppUpdateOnServer()
            result.fold(
                onSuccess = { record ->
                    _uiState.update { state ->
                        state.copy(
                            appUpdateRecord = if (record.existsOnServer) record else state.appUpdateRecord,
                            updateDiagnostics = buildDiagnosticsFromRecord(
                                current = state.updateDiagnostics.copy(isCheckingConnection = false),
                                record = record,
                                serverVerified = true,
                                lastError = null
                            )
                        )
                    }
                },
                onFailure = { err ->
                    val errMsg = err.message ?: "Unable to reach Firebase server"
                    _uiState.update { state ->
                        state.copy(
                            updateDiagnostics = state.updateDiagnostics.copy(
                                isCheckingConnection = false,
                                firebaseConnected = false,
                                serverVerified = false,
                                lastPublishError = errMsg,
                                userUpdateCheckStatus = "Firebase read error: $errMsg"
                            )
                        )
                    }
                }
            )
        }
    }

    private fun buildDiagnosticsFromRecord(
        current: AdminUpdateDiagnostics,
        record: AdminAppUpdateRecord,
        serverVerified: Boolean,
        lastError: String?
    ): AdminUpdateDiagnostics {
        val (projId, dbId) = repository.getFirebaseTargetInfo()
        val hasDirectHttps = record.apkUrl.startsWith("https://", ignoreCase = true)
        val userCheckSummary = when {
            !record.published ->
                "Update is unpublished (Draft). User App will NOT show any update popup."
            !hasDirectHttps ->
                "Blocked: apkUrl must start with https:// before User App will show Update Dialog."
            else ->
                "LIVE on Firebase: User App (< versionCode ${record.versionCode} on ${record.targetPackage}) " +
                    "will show ${if (record.forceUpdate) "FORCE" else "OPTIONAL"} Update Dialog for v${record.versionName} (${record.versionCode})."
        }
        return current.copy(
            firebaseConnected = true,
            isCheckingConnection = false,
            serverVerified = serverVerified && record.existsOnServer,
            projectId = projId,
            databaseId = dbId,
            collectionDocumentPath = if (record.existsOnServer) "app_config/app_update" else "app_config/settings (legacy)",
            lastPublishedVersionName = record.versionName,
            lastPublishedVersionCode = record.versionCode,
            lastPublishedApkUrl = record.apkUrl,
            publishedStatus = record.published,
            forceUpdate = record.forceUpdate,
            publishedAtMillis = record.publishedAt?.toDate()?.time ?: record.updatedAt?.toDate()?.time,
            lastPublishError = lastError,
            userUpdateCheckStatus = userCheckSummary
        )
    }

    private fun buildDiagnosticsFromSettings(
        current: AdminUpdateDiagnostics,
        settings: AdminAppSettings
    ): AdminUpdateDiagnostics {
        val (projId, dbId) = repository.getFirebaseTargetInfo()
        val hasDirectHttps = settings.apkDownloadUrl.startsWith("https://", ignoreCase = true)
        val userCheckSummary = when {
            !settings.isUpdatePublished ->
                "Update is unpublished (Draft). Click Publish Update to push to app_config/app_update."
            !hasDirectHttps ->
                "Blocked: APK URL must be https:// before User App shows the update dialog."
            else ->
                "LIVE via app_config/settings: User App (< versionCode ${settings.latestVersionCode}) detects v${settings.latestVersionName}; click Publish Update to also sync app_config/app_update."
        }
        return current.copy(
            firebaseConnected = true,
            projectId = projId,
            databaseId = dbId,
            collectionDocumentPath = "app_config/settings",
            lastPublishedVersionName = settings.latestVersionName,
            lastPublishedVersionCode = settings.latestVersionCode,
            lastPublishedApkUrl = settings.apkDownloadUrl,
            publishedStatus = settings.isUpdatePublished,
            forceUpdate = settings.forceUpdate,
            publishedAtMillis = settings.updatedAt?.toDate()?.time,
            userUpdateCheckStatus = userCheckSummary
        )
    }

    fun onSaveSupportEmail(gmailId: String) {
        val cleanEmail = gmailId.trim()
        if (cleanEmail.length < 5 || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid Gmail ID (e.g. support@gmail.com)") }
            return
        }
        val updatedConfig = _uiState.value.adMobConfig.copy(supportEmail = cleanEmail)
        runAction(successMsg = "Contact Gmail saved live: $cleanEmail") {
            repository.saveAdMobConfig(updatedConfig)
        }
    }

    fun onSaveAnnouncement(
        existingId: String?,
        title: String,
        summary: String,
        body: String,
        published: Boolean,
        authorName: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = repository.saveAnnouncement(
                existingId = existingId,
                title = title,
                summary = summary,
                body = body,
                published = published,
                authorName = authorName
            )
            result.fold(
                onSuccess = {
                    val label = if (published) "Announcement published live!" else "Announcement saved as draft."
                    _uiState.update { it.copy(isBusy = false, statusMessage = label) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Failed to save announcement") }
                }
            )
        }
    }

    fun onDeleteAnnouncement(announcementId: String) {
        runAction(successMsg = "Announcement deleted.") {
            repository.deleteAnnouncement(announcementId)
        }
    }

    private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
            val result = block()
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isBusy = false, statusMessage = successMsg) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Action failed") }
                }
            )
        }
    }
}
