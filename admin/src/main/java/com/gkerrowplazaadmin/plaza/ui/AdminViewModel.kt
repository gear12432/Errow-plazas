package com.gkerrowplazaadmin.plaza.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gkerrowplazaadmin.plaza.data.AdminAdMobConfig
import com.gkerrowplazaadmin.plaza.data.AdminAppSettings
import com.gkerrowplazaadmin.plaza.data.AdminBankAccountRecord
import com.gkerrowplazaadmin.plaza.data.AdminRepository
import com.gkerrowplazaadmin.plaza.data.AdminSection
import com.gkerrowplazaadmin.plaza.data.AdminSupportChatRecord
import com.gkerrowplazaadmin.plaza.data.AdminSupportMessageRecord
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
    val selectedUserDetailsId: String? = null,
    val selectedUserTransactions: List<AdminWalletTransactionRecord> = emptyList(),
    val selectedUserBankAccounts: List<AdminBankAccountRecord> = emptyList(),
    val supportChats: List<AdminSupportChatRecord> = emptyList(),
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

    private val _uiState = MutableStateFlow(
        AdminUiState(adminEmail = currentUser.email.orEmpty())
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
                        _uiState.update { it.copy(appSettings = settings) }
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
        }
    }

    fun onSelectSection(section: AdminSection) {
        onCloseUserDetails()
        onCloseUserChat()
        _uiState.update { it.copy(activeSection = section) }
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
