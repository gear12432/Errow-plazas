package com.example.game

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMobManager
import com.example.audio.BackgroundMusicManager
import com.example.audio.HapticFeedbackHelper
import com.example.audio.SoundEffectsManager
import com.example.data.ClaimRewardResult
import com.example.data.GamePreferencesRepository
import com.example.data.SpendCoinsResult
import com.example.data.WalletSnapshot
import com.example.data.WalletTransaction
import com.example.data.WalletTransactionStatus
import com.example.data.WalletTransactionType
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.AppSettingsDoc
import com.example.firebase.BankAccountDoc
import com.example.firebase.DeviceIdHelper
import com.example.firebase.DeviceInitResult
import com.example.firebase.FirestoreGameRepository
import com.example.firebase.WalletTransactionDoc
import com.example.ui.components.ArrowMotionSpec
import com.example.ui.theme.PlazaThemeOption
import com.google.android.gms.ads.nativead.NativeAd
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ErrowGameViewModel(
    appContext: Context,
    private val firestoreRepo: FirestoreGameRepository,
    private val localPrefs: GamePreferencesRepository,
    private val adMobManager: AdMobManager,
    private val currentUser: FirebaseUser
) : ViewModel() {

    private val appCtx: Context = appContext.applicationContext
    private val initialInstalledVersion = AppUpdateEvaluator.readInstalledAppVersion(appCtx)
    private val soundManager = SoundEffectsManager(appCtx)
    private val musicManager = BackgroundMusicManager()
    private val hapticHelper = HapticFeedbackHelper(appCtx)
    private val userId: String = currentUser.uid

    private val _uiState = MutableStateFlow(
        ErrowGameUiState(
            userId = userId,
            userEmail = currentUser.email.orEmpty(),
            userDisplayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                ?: currentUser.email?.substringBefore('@')
                ?: "Player",
            userPhotoUrl = currentUser.photoUrl?.toString().orEmpty(),
            installedVersionCode = initialInstalledVersion.versionCode,
            installedVersionName = initialInstalledVersion.versionName,
            installedPackageName = initialInstalledVersion.packageName
        )
    )
    val uiState: StateFlow<ErrowGameUiState> = _uiState.asStateFlow()
    val nativeAd: StateFlow<NativeAd?> = adMobManager.nativeAd

    private var arrowIdCounter = 1L
    private var layerGenCounter = 1L
    private var eventCounter = 1L
    private var initializedBoard = false
    private var noticeJob: Job? = null
    private var lastTapElapsedMs = 0L
    private var lastTappedArrowId = -1L
    private var blockedGuardUntilMs = 0L
    private var lastSyncedLeaderboardKey = ""
    private var unsyncedPlayTimeSeconds = 0L

    init {
        // 0. Ensure installed Android package version & fresh server check run at startup
        refreshAppUpdateState()
        // 1. Local preferences (sound, music, vibration, theme, cached profile stats)
        viewModelScope.launch {
            localPrefs.ensureUserInitialized()
            localPrefs.profileFlow.collect { profile ->
                soundManager.setEnabled(profile.soundEnabled)
                musicManager.setEnabled(profile.musicEnabled)
                hapticHelper.setEnabled(profile.vibrationEnabled)
                _uiState.update { state ->
                    state.copy(
                        soundEnabled = profile.soundEnabled,
                        musicEnabled = profile.musicEnabled,
                        vibrationEnabled = profile.vibrationEnabled,
                        themeOption = profile.themeOption,
                        userDisplayName = state.userDisplayName.ifBlank { profile.displayName },
                        avatarPreset = if (profile.avatarPreset.isNotBlank() && state.avatarPreset == "DEFAULT") {
                            profile.avatarPreset
                        } else state.avatarPreset,
                        avatarBase64 = state.avatarBase64.ifBlank { profile.avatarBase64 },
                        totalArrowsCompleted = maxOf(state.totalArrowsCompleted, profile.totalArrowsCompleted),
                        totalGamesPlayed = maxOf(state.totalGamesPlayed, profile.totalGamesPlayed),
                        totalGamesWon = maxOf(state.totalGamesWon, profile.totalGamesWon),
                        totalPlayTimeSeconds = maxOf(state.totalPlayTimeSeconds, profile.totalPlayTimeSeconds),
                        unlockedAchievements = state.unlockedAchievements + profile.unlockedAchievements
                    )
                }
            }
        }

        // 1b. Keep ambient background music & active play-time counter synced with gameplay state
        viewModelScope.launch {
            var lastWasPlaying = false
            while (true) {
                delay(1_000L)
                val state = _uiState.value
                val inPlayingScreen = state.screen == GameScreen.PLAYING
                musicManager.setInGame(inPlayingScreen)
                val isActivelyPlaying = inPlayingScreen && state.status == GameStatus.ACTIVE
                if (isActivelyPlaying) {
                    unsyncedPlayTimeSeconds += 1L
                    _uiState.update { it.copy(totalPlayTimeSeconds = it.totalPlayTimeSeconds + 1L) }
                    if (unsyncedPlayTimeSeconds >= 30L) {
                        val delta = unsyncedPlayTimeSeconds
                        unsyncedPlayTimeSeconds = 0L
                        launch {
                            firestoreRepo.recordPlayTimeDelta(delta)
                        }
                    }
                } else if (lastWasPlaying && unsyncedPlayTimeSeconds > 0L) {
                    val delta = unsyncedPlayTimeSeconds
                    unsyncedPlayTimeSeconds = 0L
                    launch {
                        firestoreRepo.recordPlayTimeDelta(delta)
                    }
                }
                lastWasPlaying = isActivelyPlaying
            }
        }

        // 2. Enforce Single-Account-Per-Device Sign-Up Guard, then start live Firestore observers
        viewModelScope.launch {
            val deviceId = DeviceIdHelper.getStableDeviceId(appContext)
            when (val initResult = firestoreRepo.ensureUserAccountInitialized(currentUser, deviceId)) {
                is DeviceInitResult.BlockedByExistingDeviceAccount -> {
                    _uiState.update {
                        it.copy(
                            isCheckingDeviceGuard = false,
                            deviceLimitBlockedMessage = initResult.message
                        )
                    }
                    return@launch
                }

                DeviceInitResult.Allowed,
                is DeviceInitResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingDeviceGuard = false,
                            deviceLimitBlockedMessage = null
                        )
                    }
                }
            }

            // Observe user document (coins, level, hints, accountStatus, pendingRewardLevel)
            launch {
                firestoreRepo.observeUserAccount(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        // Offline fallback: initialize board at level 1 if not ready yet
                        if (!initializedBoard) {
                            initializedBoard = true
                            prepareLevel(1, resetScreen = false)
                        }
                    }
                    .collect { doc ->
                        if (doc != null) {
                            val pendingLvl = doc.pendingRewardLevel.toInt().takeIf { it > 0 }
                            val claimedSet = doc.claimedLevelIds.toSet()
                            val completedSet = doc.completedLevelIds.toSet()
                            val docAchievements = doc.unlockedAchievements.toSet()
                            val computedNew = PlayerAchievements.newlyUnlockedIds(
                                completedLevelsCount = completedSet.size,
                                totalArrowsCompleted = doc.totalArrowsCompleted.toInt(),
                                totalCoinsEarned = doc.totalCoinsEarned.toInt(),
                                alreadyUnlockedIds = docAchievements
                            )
                            val mergedAchievements = docAchievements + computedNew
                            if (computedNew.isNotEmpty() && doc.accountStatus == "ACTIVE") {
                                launch {
                                    firestoreRepo.syncUnlockedAchievements(mergedAchievements)
                                }
                            }
                            launch {
                                localPrefs.syncStatsCache(
                                    currentLevel = doc.currentLevel.toInt().coerceAtLeast(1),
                                    bestLevel = doc.bestLevel.toInt().coerceAtLeast(1),
                                    totalArrowsCompleted = doc.totalArrowsCompleted.toInt(),
                                    totalGamesPlayed = doc.totalGamesPlayed.toInt(),
                                    totalGamesWon = doc.totalGamesWon.toInt(),
                                    totalPlayTimeSeconds = doc.totalPlayTimeSeconds,
                                    unlockedAchievements = mergedAchievements
                                )
                            }
                            _uiState.update { state ->
                                val updatedSummary = state.rewardSummary?.let { summary ->
                                    val claimedNow = summary.levelId in claimedSet
                                    summary.copy(isRewardClaimed = claimedNow || summary.isRewardClaimed)
                                }
                                state.copy(
                                    userEmail = doc.email.ifBlank { state.userEmail },
                                    userDisplayName = doc.displayName.ifBlank { state.userDisplayName },
                                    avatarPreset = doc.avatarPreset.ifBlank { state.avatarPreset },
                                    avatarBase64 = doc.avatarBase64,
                                    accountStatus = doc.accountStatus.ifBlank { "ACTIVE" },
                                    totalArrowsCompleted = doc.totalArrowsCompleted.toInt().coerceAtLeast(0),
                                    totalGamesPlayed = doc.totalGamesPlayed.toInt().coerceAtLeast(0),
                                    totalGamesWon = doc.totalGamesWon.toInt().coerceAtLeast(0),
                                    totalPlayTimeSeconds = maxOf(state.totalPlayTimeSeconds, doc.totalPlayTimeSeconds),
                                    unlockedAchievements = mergedAchievements,
                                    referralCode = doc.referralCode.ifBlank { state.referralCode },
                                    referredByCode = doc.referredByCode.ifBlank { state.referredByCode },
                                    referralCount = maxOf(state.referralCount, doc.referralCount.toInt()),
                                    referralEarningsCoins = maxOf(state.referralEarningsCoins, doc.referralEarningsCoins.toInt()),
                                    lastDailyClaimDay = doc.lastDailyClaimDay,
                                    dailyStreakCount = doc.dailyStreakCount.toInt().coerceAtLeast(0),
                                    spinDayKey = doc.spinDayKey,
                                    spinsUsedToday = doc.spinsUsedToday.toInt().coerceAtLeast(0),
                                    scratchDayKey = doc.scratchDayKey,
                                    scratchesUsedToday = doc.scratchesUsedToday.toInt().coerceAtLeast(0),
                                    totalWithdrawnRupees = doc.totalWithdrawnRupees.toInt(),
                                    bestLevel = maxOf(state.bestLevel, doc.bestLevel.toInt().coerceAtLeast(1)),
                                    freeHints = doc.freeHints.toInt().coerceAtLeast(0),
                                    bestCombo = maxOf(state.bestCombo, doc.bestCombo.toInt()),
                                    pendingRewardLevel = pendingLvl,
                                    rewardSummary = updatedSummary,
                                    wallet = state.wallet.copy(
                                        userId = userId,
                                        totalCoinBalance = doc.coinBalance.toInt().coerceAtLeast(0),
                                        totalCoinsEarned = doc.totalCoinsEarned.toInt().coerceAtLeast(0),
                                        totalCoinsSpent = doc.totalCoinsSpent.toInt().coerceAtLeast(0),
                                        completedLevelIds = completedSet,
                                        claimedLevelIds = claimedSet,
                                        pendingRewardLevel = pendingLvl
                                    )
                                )
                            }
                            if (!initializedBoard) {
                                initializedBoard = true
                                prepareLevel(doc.currentLevel.toInt().coerceAtLeast(1), resetScreen = false)
                            }
                            val syncKey = "${doc.displayName}|${doc.totalCoinsEarned}|${doc.coinBalance}|${doc.bestLevel}|${doc.accountStatus}"
                            if (doc.accountStatus == "ACTIVE" && syncKey != lastSyncedLeaderboardKey) {
                                lastSyncedLeaderboardKey = syncKey
                                launch {
                                    firestoreRepo.syncMyLeaderboardEntry(
                                        userDoc = doc,
                                        photoUrl = currentUser.photoUrl?.toString().orEmpty()
                                    )
                                }
                            }
                        } else if (!initializedBoard) {
                            initializedBoard = true
                            prepareLevel(1, resetScreen = false)
                        }
                    }
            }

            // Observe coin transactions ledger
            launch {
                firestoreRepo.observeTransactions(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { docs ->
                        val mapped = docs.map { it.toUiTransaction() }
                        _uiState.update { state ->
                            state.copy(wallet = state.wallet.copy(transactions = mapped))
                        }
                    }
            }

            // Observe user's withdrawal history
            launch {
                firestoreRepo.observeUserWithdrawals(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { list ->
                        _uiState.update { it.copy(withdrawals = list) }
                    }
            }

            // Observe live Admin AdMob Config (Master ON/OFF switch + all 7 Ad Unit IDs)
            launch {
                firestoreRepo.observeAdMobConfig()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(AdMobConfigDoc())
                    }
                    .collect { cfg ->
                        adMobManager.updateConfig(cfg)
                        _uiState.update { it.copy(adMobConfig = cfg) }
                    }
            }

            // Observe live Admin App Settings (App Name, Logo, Coins per Rs 1, Min/Max Withdrawal)
            launch {
                firestoreRepo.observeAppSettings()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(AppSettingsDoc())
                    }
                    .collect { settings ->
                        _uiState.update { it.copy(appSettings = settings) }
                    }
            }

            // Observe live Admin Spin Wheel & Scratch Card rewards config (/app_config/rewards)
            launch {
                firestoreRepo.observeRewardsConfig()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(com.example.firebase.RewardsConfigDoc())
                    }
                    .collect { cfg ->
                        _uiState.update { it.copy(rewardsConfig = cfg) }
                    }
            }

            // Observe live Admin App Update document (/app_config/app_update)
            launch {
                firestoreRepo.observePublishedAppUpdate()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { updateDoc ->
                        _uiState.update {
                            it.copy(
                                publishedAppUpdate = updateDoc,
                                appUpdateCheckError = null
                            )
                        }
                    }
            }

            // Observe user's saved bank accounts
            launch {
                firestoreRepo.observeBankAccounts(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { banks ->
                        _uiState.update { state ->
                            val validSelected = state.selectedBankId?.takeIf { id -> banks.any { it.id == id } }
                                ?: banks.firstOrNull()?.id
                            state.copy(
                                bankAccounts = banks,
                                selectedBankId = validSelected
                            )
                        }
                    }
            }

            // Observe user's support chat thread metadata & unread count
            launch {
                firestoreRepo.observeSupportChat(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { chat ->
                        _uiState.update { it.copy(supportChat = chat) }
                    }
            }

            // Observe user's live support chat messages
            launch {
                firestoreRepo.observeSupportMessages(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { messages ->
                        _uiState.update { it.copy(supportMessages = messages) }
                        if (_uiState.value.screen == GameScreen.SUPPORT_CHAT) {
                            firestoreRepo.markUserSupportChatRead()
                        }
                    }
            }

            // Ensure unique referral code is registered for this account
            launch {
                val codeResult = firestoreRepo.ensureReferralCodeRegistered(
                    userId = userId,
                    displayName = _uiState.value.userDisplayName
                )
                codeResult.onSuccess { code ->
                    if (code.isNotBlank()) {
                        _uiState.update { it.copy(referralCode = code) }
                    }
                }
            }

            // Observe friends referred by this user & automatically credit pending +200 Coin bonuses
            launch {
                firestoreRepo.observeMyReferrals(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { claims ->
                        _uiState.update { it.copy(referredFriends = claims) }
                        val pendingClaims = claims.filter { !it.referrerRewardCredited }
                        for (claim in pendingClaims) {
                            val credited = firestoreRepo.creditPendingReferrerBonus(claim).getOrDefault(0)
                            if (credited > 0) {
                                soundManager.playCoinCredit()
                            }
                        }
                    }
            }

            // Observe sanitized Top Players leaderboard
            launch {
                firestoreRepo.observeTopLeaderboard(limitCount = 50L)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        _uiState.update { it.copy(isLoadingLeaderboard = false) }
                    }
                    .collect { entries ->
                        _uiState.update {
                            it.copy(
                                leaderboardEntries = entries,
                                isLoadingLeaderboard = false
                            )
                        }
                    }
            }

            // Observe Admin-published Latest News & Announcements
            launch {
                firestoreRepo.observePublishedAnnouncements()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        _uiState.update { it.copy(isLoadingAnnouncements = false) }
                    }
                    .collect { news ->
                        _uiState.update {
                            it.copy(
                                announcements = news,
                                isLoadingAnnouncements = false
                            )
                        }
                    }
            }

            // Observe per-user real notifications
            launch {
                firestoreRepo.observeNotifications(userId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        _uiState.update { it.copy(isLoadingNotifications = false) }
                    }
                    .collect { items ->
                        _uiState.update {
                            it.copy(
                                notifications = items,
                                isLoadingNotifications = false
                            )
                        }
                    }
            }

            // Auto-delete transaction & finalized withdrawal history older than 30 days
            launch {
                firestoreRepo.purgeExpiredHistoryOlderThan30Days(userId)
            }
        }
    }

    fun onShowAppOpenIfReady(activity: Activity?) {
        adMobManager.showAppOpenIfReady(activity)
    }

    /**
     * Re-reads the actual installed Android PackageInfo versionCode/versionName and refreshes
     * Firebase update configuration safely (handles network failures gracefully).
     */
    fun refreshAppUpdateState() {
        val latestInstalled = AppUpdateEvaluator.readInstalledAppVersion(appCtx)
        _uiState.update { state ->
            state.copy(
                installedVersionCode = latestInstalled.versionCode,
                installedVersionName = latestInstalled.versionName,
                installedPackageName = latestInstalled.packageName
            )
        }
        viewModelScope.launch {
            val updateRes = firestoreRepo.fetchPublishedAppUpdateOnce(includeSettingsFallback = true)
            val settingsRes = firestoreRepo.fetchAppSettingsOnce()
            val installedAfterFetch = AppUpdateEvaluator.readInstalledAppVersion(appCtx)
            _uiState.update { state ->
                state.copy(
                    installedVersionCode = installedAfterFetch.versionCode,
                    installedVersionName = installedAfterFetch.versionName,
                    installedPackageName = installedAfterFetch.packageName,
                    publishedAppUpdate = updateRes.getOrElse { state.publishedAppUpdate },
                    appSettings = settingsRes.getOrElse { state.appSettings },
                    appUpdateCheckError = updateRes.exceptionOrNull()?.message
                )
            }
        }
    }

    fun onDismissOptionalUpdate() {
        val eval = _uiState.value.appUpdateEvaluation
        if (!eval.isForceUpdate) {
            _uiState.update { it.copy(dismissedOptionalVersionCode = eval.latestVersionCode) }
        }
    }

    fun onStartGame() {
        soundManager.playClick()
        val state = _uiState.value
        val needsFreshBoard = state.arrows.isEmpty() || state.status == GameStatus.GAME_OVER || state.status == GameStatus.LEVEL_COMPLETE
        if (needsFreshBoard) {
            prepareLevel(state.level, resetScreen = false)
        }
        recordGamePlayedOnce()
        _uiState.update { it.copy(screen = GameScreen.PLAYING) }
    }

    private fun recordGamePlayedOnce() {
        _uiState.update { it.copy(totalGamesPlayed = it.totalGamesPlayed + 1) }
        viewModelScope.launch {
            firestoreRepo.recordGameStarted()
        }
    }

    fun onStartScreenRetry() {
        soundManager.playClick()
        prepareLevel(_uiState.value.level, resetScreen = false)
        _uiState.update { it.copy(screen = GameScreen.PLAYING) }
    }

    fun onReturnHome() {
        soundManager.playClick()
        _uiState.update {
            it.copy(
                screen = GameScreen.START,
                showThemeDialog = false,
                showRewardDialog = false
            )
        }
    }

    fun onOpenWallet() {
        soundManager.playClick()
        _uiState.update { state ->
            val returnTarget = if (state.screen == GameScreen.START || state.screen == GameScreen.PLAYING) {
                state.screen
            } else {
                state.previousScreenBeforeWallet
            }
            state.copy(
                previousScreenBeforeWallet = returnTarget,
                screen = GameScreen.WALLET,
                showThemeDialog = false,
                withdrawalFeedback = null
            )
        }
    }

    fun onCloseWallet() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(screen = state.previousScreenBeforeWallet)
        }
    }

    fun onOpenWithdraw() {
        soundManager.playClick()
        _uiState.update {
            it.copy(
                screen = GameScreen.WITHDRAW,
                withdrawalFeedback = null,
                withdrawalFeedbackIsError = false
            )
        }
    }

    fun onOpenHistory() {
        soundManager.playClick()
        _uiState.update {
            it.copy(screen = GameScreen.HISTORY)
        }
        viewModelScope.launch {
            firestoreRepo.purgeExpiredHistoryOlderThan30Days(userId)
        }
    }

    fun onBackToWallet() {
        soundManager.playClick()
        _uiState.update {
            it.copy(
                screen = GameScreen.WALLET,
                withdrawalFeedback = null
            )
        }
    }

    fun onOpenLevels() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                previousScreenBeforeSubPage = state.screen.takeIf { it != GameScreen.LEVELS } ?: GameScreen.START,
                screen = GameScreen.LEVELS,
                showThemeDialog = false
            )
        }
    }

    fun onPlaySelectedLevel(levelNumber: Int) {
        soundManager.playClick()
        val safeLevel = levelNumber.coerceIn(1, _uiState.value.bestLevel.coerceAtLeast(1))
        prepareLevel(safeLevel, resetScreen = false)
        recordGamePlayedOnce()
        _uiState.update { it.copy(screen = GameScreen.PLAYING) }
    }

    fun onOpenProfile() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                previousScreenBeforeSubPage = state.screen.takeIf { it != GameScreen.PROFILE } ?: GameScreen.START,
                screen = GameScreen.PROFILE,
                showThemeDialog = false,
                profileFeedback = null,
                profileFeedbackIsError = false
            )
        }
    }

    fun onCloseProfile() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                screen = state.previousScreenBeforeSubPage.takeIf { it != GameScreen.PROFILE } ?: GameScreen.START,
                profileFeedback = null,
                profileFeedbackIsError = false
            )
        }
    }

    fun onClearProfileFeedback() {
        _uiState.update { it.copy(profileFeedback = null, profileFeedbackIsError = false) }
    }

    fun onUpdateProfile(displayName: String, avatarPreset: String, avatarBase64: String) {
        val cleanName = displayName.trim().ifBlank { _uiState.value.userDisplayName }.take(40)
        val cleanPreset = avatarPreset.trim().ifBlank { "DEFAULT" }
        val cleanBase64 = avatarBase64.trim()
        _uiState.update {
            it.copy(
                isSavingProfile = true,
                userDisplayName = cleanName,
                avatarPreset = cleanPreset,
                avatarBase64 = cleanBase64
            )
        }
        viewModelScope.launch {
            localPrefs.saveProfileIdentity(cleanName, cleanPreset, cleanBase64)
            firestoreRepo.updatePlayerProfile(cleanName, cleanPreset, cleanBase64).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            profileFeedback = "Profile updated!",
                            profileFeedbackIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            profileFeedback = err.message ?: "Saved locally; sync failed.",
                            profileFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onToggleMusic() {
        val newEnabled = !_uiState.value.musicEnabled
        musicManager.setEnabled(newEnabled)
        soundManager.playClick()
        _uiState.update { it.copy(musicEnabled = newEnabled) }
        viewModelScope.launch { localPrefs.setMusicEnabled(newEnabled) }
    }

    fun onToggleVibration() {
        val newEnabled = !_uiState.value.vibrationEnabled
        hapticHelper.setEnabled(newEnabled)
        if (newEnabled) hapticHelper.tapLight()
        soundManager.playClick()
        _uiState.update { it.copy(vibrationEnabled = newEnabled) }
        viewModelScope.launch { localPrefs.setVibrationEnabled(newEnabled) }
    }

    fun onResetGameProgress() {
        soundManager.playClick()
        unsyncedPlayTimeSeconds = 0L
        viewModelScope.launch {
            localPrefs.resetGameProgressOnly()
            val res = firestoreRepo.resetGameProgressOnly()
            _uiState.update { state ->
                state.copy(
                    level = 1,
                    bestLevel = 1,
                    bestCombo = 0,
                    freeHints = 3,
                    pendingRewardLevel = null,
                    totalArrowsCompleted = 0,
                    totalGamesPlayed = 0,
                    totalGamesWon = 0,
                    totalPlayTimeSeconds = 0L,
                    unlockedAchievements = emptySet(),
                    rewardSummary = null,
                    showRewardDialog = false,
                    wallet = state.wallet.copy(
                        completedLevelIds = emptySet(),
                        pendingRewardLevel = null
                    ),
                    profileFeedback = if (res.isSuccess) {
                        "Game progress reset to Level 1. Your coins are safe!"
                    } else {
                        "Progress reset locally. Coins remain safe!"
                    },
                    profileFeedbackIsError = false
                )
            }
            prepareLevel(1, resetScreen = false)
        }
    }

    fun onOpenNotifications() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                previousScreenBeforeSubPage = state.screen.takeIf { it != GameScreen.NOTIFICATIONS } ?: GameScreen.START,
                screen = GameScreen.NOTIFICATIONS,
                showThemeDialog = false
            )
        }
    }

    fun onMarkNotificationRead(notificationId: String) {
        viewModelScope.launch {
            firestoreRepo.markNotificationRead(userId, notificationId)
        }
    }

    fun onMarkAllNotificationsRead() {
        val unreadIds = _uiState.value.notifications.filter { !it.read }.map { it.id }.filter { it.isNotBlank() }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            firestoreRepo.markAllNotificationsRead(userId, unreadIds)
        }
    }

    fun onOpenLeaderboard() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                previousScreenBeforeSubPage = state.screen.takeIf { it != GameScreen.LEADERBOARD } ?: GameScreen.START,
                screen = GameScreen.LEADERBOARD,
                showThemeDialog = false
            )
        }
    }

    fun onOpenNewsList(initialAnnouncement: com.example.firebase.AnnouncementDoc? = null) {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                previousScreenBeforeSubPage = state.screen.takeIf { it != GameScreen.NEWS_LIST } ?: GameScreen.START,
                screen = GameScreen.NEWS_LIST,
                selectedAnnouncement = initialAnnouncement,
                showThemeDialog = false
            )
        }
    }

    fun onSelectAnnouncement(doc: com.example.firebase.AnnouncementDoc?) {
        _uiState.update { it.copy(selectedAnnouncement = doc) }
    }

    fun onOpenEarnCoins() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                previousScreenBeforeSubPage = state.screen.takeIf { it != GameScreen.EARN_COINS } ?: GameScreen.START,
                screen = GameScreen.EARN_COINS,
                showThemeDialog = false
            )
        }
    }

    fun onCloseSubPage() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                screen = GameScreen.START,
                selectedAnnouncement = null
            )
        }
    }

    fun onOpenSupportChat() {
        soundManager.playClick()
        _uiState.update { state ->
            val returnTarget = if (state.screen != GameScreen.SUPPORT_CHAT) {
                state.screen
            } else {
                state.previousScreenBeforeChat
            }
            state.copy(
                previousScreenBeforeChat = returnTarget,
                screen = GameScreen.SUPPORT_CHAT,
                showThemeDialog = false,
                supportChatError = null
            )
        }
        viewModelScope.launch {
            firestoreRepo.markUserSupportChatRead()
        }
    }

    fun onCloseSupportChat() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                screen = state.previousScreenBeforeChat,
                supportChatError = null
            )
        }
    }

    fun onClearSupportChatError() {
        _uiState.update { it.copy(supportChatError = null) }
    }

    fun onSendSupportMessage(text: String, imageBase64: String) {
        if (_uiState.value.isSendingSupportMessage) return
        val state = _uiState.value
        val previousLastMsg = state.supportMessages.lastOrNull()
        val autoReplyText = resolveSupportAutoReply(
            incomingText = text,
            hasImage = imageBase64.isNotBlank(),
            previousLastMessage = previousLastMsg
        )

        soundManager.playClick()
        _uiState.update {
            it.copy(
                isSendingSupportMessage = true,
                supportChatError = null
            )
        }
        viewModelScope.launch {
            val result = firestoreRepo.sendUserSupportMessage(
                userName = state.userDisplayName,
                userEmail = state.userEmail,
                text = text,
                imageBase64 = imageBase64
            )
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSendingSupportMessage = false) }
                    if (autoReplyText != null) {
                        launch {
                            delay(450L)
                            firestoreRepo.sendBotAutoReply(
                                userName = state.userDisplayName,
                                userEmail = state.userEmail,
                                replyText = autoReplyText
                            )
                        }
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            isSendingSupportMessage = false,
                            supportChatError = err.message ?: "Failed to send message."
                        )
                    }
                }
            )
        }
    }

    private fun resolveSupportAutoReply(
        incomingText: String,
        hasImage: Boolean,
        previousLastMessage: com.example.firebase.SupportMessageDoc?
    ): String? {
        val normalized = incomingText.trim().lowercase()
        if (!hasImage) {
            when (normalized) {
                "withdrawal" -> return AUTO_REPLY_WITHDRAWAL
                "login" -> return AUTO_REPLY_LOGIN
                "bonus" -> return AUTO_REPLY_BONUS
                "bank account", "bank accoun" -> return AUTO_REPLY_BANK_ACCOUNT
            }
        }
        if (previousLastMessage != null &&
            previousLastMessage.senderRole.equals("BOT", ignoreCase = true) &&
            previousLastMessage.text in AUTO_REPLY_TOPIC_PROMPTS
        ) {
            return AUTO_REPLY_TEAM_BUSY
        }
        return null
    }

    fun onOpenReferral() {
        soundManager.playClick()
        _uiState.update { state ->
            val returnTarget = if (state.screen != GameScreen.REFER_EARN) {
                state.screen
            } else {
                state.previousScreenBeforeReferral
            }
            state.copy(
                previousScreenBeforeReferral = returnTarget,
                screen = GameScreen.REFER_EARN,
                showThemeDialog = false,
                referralFeedback = null,
                referralFeedbackIsError = false
            )
        }
        if (_uiState.value.referralCode.isBlank()) {
            viewModelScope.launch {
                firestoreRepo.ensureReferralCodeRegistered(
                    userId = userId,
                    displayName = _uiState.value.userDisplayName
                ).onSuccess { code ->
                    if (code.isNotBlank()) {
                        _uiState.update { it.copy(referralCode = code) }
                    }
                }
            }
        }
    }

    fun onCloseReferral() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                screen = state.previousScreenBeforeReferral,
                referralFeedback = null
            )
        }
    }

    fun onApplyReferralCode(rawCode: String) {
        if (_uiState.value.isApplyingReferral) return
        val state = _uiState.value
        soundManager.playClick()
        _uiState.update {
            it.copy(
                isApplyingReferral = true,
                referralFeedback = null,
                referralFeedbackIsError = false
            )
        }
        viewModelScope.launch {
            val result = firestoreRepo.applyReferralCode(
                rawCode = rawCode,
                userName = state.userDisplayName
            )
            result.fold(
                onSuccess = { bonusCoins ->
                    soundManager.playCoinCredit()
                    _uiState.update {
                        it.copy(
                            isApplyingReferral = false,
                            referralFeedback = "Success! +$bonusCoins Coins credited to your wallet!",
                            referralFeedbackIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            isApplyingReferral = false,
                            referralFeedback = err.message ?: "Could not apply referral code.",
                            referralFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onOpenSpinWheel() {
        soundManager.playClick()
        _uiState.update { state ->
            val returnTarget = if (state.screen !in setOf(GameScreen.SPIN_WHEEL, GameScreen.SCRATCH_CARD, GameScreen.DAILY_REWARD)) {
                state.screen
            } else {
                state.previousScreenBeforeBonus
            }
            state.copy(
                previousScreenBeforeBonus = returnTarget,
                screen = GameScreen.SPIN_WHEEL,
                showThemeDialog = false,
                lastBonusCoinsWon = null,
                bonusFeedback = null,
                bonusFeedbackIsError = false
            )
        }
    }

    fun onOpenScratchCard() {
        soundManager.playClick()
        _uiState.update { state ->
            val returnTarget = if (state.screen !in setOf(GameScreen.SPIN_WHEEL, GameScreen.SCRATCH_CARD, GameScreen.DAILY_REWARD)) {
                state.screen
            } else {
                state.previousScreenBeforeBonus
            }
            state.copy(
                previousScreenBeforeBonus = returnTarget,
                screen = GameScreen.SCRATCH_CARD,
                showThemeDialog = false,
                lastBonusCoinsWon = null,
                bonusFeedback = null,
                bonusFeedbackIsError = false
            )
        }
    }

    fun onOpenDailyReward() {
        soundManager.playClick()
        _uiState.update { state ->
            val returnTarget = if (state.screen !in setOf(GameScreen.SPIN_WHEEL, GameScreen.SCRATCH_CARD, GameScreen.DAILY_REWARD)) {
                state.screen
            } else {
                state.previousScreenBeforeBonus
            }
            state.copy(
                previousScreenBeforeBonus = returnTarget,
                screen = GameScreen.DAILY_REWARD,
                showThemeDialog = false,
                lastBonusCoinsWon = null,
                bonusFeedback = null,
                bonusFeedbackIsError = false
            )
        }
    }

    fun onCloseBonusScreen() {
        soundManager.playClick()
        _uiState.update { state ->
            state.copy(
                screen = state.previousScreenBeforeBonus,
                lastBonusCoinsWon = null,
                bonusFeedback = null,
                bonusFeedbackIsError = false,
                bonusRewardDialog = null
            )
        }
    }

    fun onPlaySpinSound() {
        soundManager.playSpin()
    }

    fun onStopSpinSound() {
        soundManager.stopSpin()
    }

    fun onPlayScratchSound() {
        soundManager.playScratch()
    }

    fun onStopScratchSound() {
        soundManager.stopScratch()
    }

    fun onClaimSpinWin(rewardCoins: Int, uniqueClaimId: String) {
        if (_uiState.value.isClaimingBonus || _uiState.value.bonusRewardDialog != null) return
        soundManager.stopSpin()
        soundManager.playHint()
        _uiState.update {
            it.copy(
                bonusFeedback = null,
                bonusFeedbackIsError = false,
                bonusRewardDialog = BonusRewardDialogState(
                    source = BonusRewardSource.SPIN,
                    coins = rewardCoins,
                    subtitle = "You won coins on the Lucky Spin!",
                    claimId = uniqueClaimId,
                    isClaimed = false,
                    isClaiming = false,
                    errorMessage = null
                )
            )
        }
    }

    fun onConfirmBonusRewardDialog() {
        val dialog = _uiState.value.bonusRewardDialog ?: return
        if (dialog.isClaiming) return
        if (dialog.isClaimed) {
            soundManager.playClick()
            _uiState.update { it.copy(bonusRewardDialog = null) }
            return
        }
        // Pending unclaimed Spin win -> execute atomic Firestore claim now
        if (dialog.source == BonusRewardSource.SPIN) {
            val claimId = dialog.claimId ?: return
            _uiState.update {
                it.copy(
                    isClaimingBonus = true,
                    bonusRewardDialog = dialog.copy(isClaiming = true, errorMessage = null)
                )
            }
            viewModelScope.launch {
                firestoreRepo.claimSpinReward(dialog.coins, claimId).fold(
                    onSuccess = { coinsWon ->
                        soundManager.playCoinCredit()
                        _uiState.update {
                            it.copy(
                                isClaimingBonus = false,
                                lastBonusCoinsWon = coinsWon,
                                bonusFeedback = "Awesome! +$coinsWon Coins added to your wallet!",
                                bonusFeedbackIsError = false,
                                bonusRewardDialog = null
                            )
                        }
                    },
                    onFailure = { err ->
                        soundManager.playBlocked()
                        val msg = err.message ?: "Could not claim spin reward."
                        _uiState.update {
                            it.copy(
                                isClaimingBonus = false,
                                lastBonusCoinsWon = null,
                                bonusFeedback = msg,
                                bonusFeedbackIsError = true,
                                bonusRewardDialog = dialog.copy(isClaiming = false, errorMessage = msg)
                            )
                        }
                    }
                )
            }
        }
    }

    fun onDismissBonusRewardDialog() {
        val dialog = _uiState.value.bonusRewardDialog ?: return
        if (dialog.isClaiming) return
        soundManager.playClick()
        _uiState.update { it.copy(bonusRewardDialog = null) }
    }

    fun onClaimScratchWin(uniqueClaimId: String) {
        if (_uiState.value.isClaimingBonus) return
        soundManager.stopScratch()
        _uiState.update {
            it.copy(
                isClaimingBonus = true,
                lastBonusCoinsWon = null,
                bonusFeedback = null,
                bonusFeedbackIsError = false
            )
        }
        viewModelScope.launch {
            firestoreRepo.claimScratchReward(uniqueClaimId).fold(
                onSuccess = { coinsWon ->
                    soundManager.playCoinCredit()
                    _uiState.update {
                        it.copy(
                            isClaimingBonus = false,
                            lastBonusCoinsWon = coinsWon,
                            bonusFeedback = "Lucky Scratch! +$coinsWon Coins added to your wallet!",
                            bonusFeedbackIsError = false,
                            bonusRewardDialog = BonusRewardDialogState(
                                source = BonusRewardSource.SCRATCH,
                                coins = coinsWon,
                                subtitle = "You won coins from your Scratch Card!",
                                claimId = uniqueClaimId,
                                isClaimed = true,
                                isClaiming = false,
                                errorMessage = null
                            )
                        )
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            isClaimingBonus = false,
                            lastBonusCoinsWon = null,
                            bonusFeedback = err.message ?: "Could not claim scratch reward.",
                            bonusFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onClaimDailyReward() {
        if (_uiState.value.isClaimingBonus) return
        soundManager.playClick()
        _uiState.update {
            it.copy(
                isClaimingBonus = true,
                bonusFeedback = null,
                bonusFeedbackIsError = false
            )
        }
        viewModelScope.launch {
            firestoreRepo.claimDailyBonus().fold(
                onSuccess = { (coinsWon, dayNum) ->
                    soundManager.playCoinCredit()
                    _uiState.update {
                        it.copy(
                            isClaimingBonus = false,
                            lastBonusCoinsWon = coinsWon,
                            bonusFeedback = "Day $dayNum Check-In Complete! +$coinsWon Coins credited!",
                            bonusFeedbackIsError = false,
                            bonusRewardDialog = BonusRewardDialogState(
                                source = BonusRewardSource.DAILY_REWARD,
                                coins = coinsWon,
                                subtitle = "Day $dayNum Check-In Bonus collected!",
                                claimId = null,
                                isClaimed = true,
                                isClaiming = false,
                                errorMessage = null
                            )
                        )
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            isClaimingBonus = false,
                            bonusFeedback = err.message ?: "Could not claim daily bonus.",
                            bonusFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onOpenAddBank() {
        soundManager.playClick()
        _uiState.update {
            it.copy(
                screen = GameScreen.ADD_BANK,
                bankFormFeedback = null,
                bankFormFeedbackIsError = false
            )
        }
    }

    fun onCloseAddBank() {
        soundManager.playClick()
        _uiState.update {
            it.copy(
                screen = GameScreen.WITHDRAW,
                bankFormFeedback = null,
                bankFormFeedbackIsError = false
            )
        }
    }

    fun onSelectBank(bankId: String) {
        soundManager.playClick()
        _uiState.update { it.copy(selectedBankId = bankId, withdrawalFeedback = null) }
    }

    fun onSaveBankAccount(
        holderName: String,
        accountNumber: String,
        ifscCode: String,
        bankName: String
    ) {
        if (_uiState.value.isSavingBank) return
        soundManager.playClick()
        _uiState.update {
            it.copy(
                isSavingBank = true,
                bankFormFeedback = null,
                bankFormFeedbackIsError = false
            )
        }
        viewModelScope.launch {
            val result = firestoreRepo.saveBankAccount(
                holderName = holderName,
                accountNumber = accountNumber,
                ifscCode = ifscCode,
                bankName = bankName
            )
            result.fold(
                onSuccess = { newBankId ->
                    soundManager.playHint()
                    _uiState.update {
                        it.copy(
                            isSavingBank = false,
                            selectedBankId = newBankId,
                            screen = GameScreen.WITHDRAW,
                            bankFormFeedback = null,
                            withdrawalFeedback = "Bank account saved! Select amount to withdraw.",
                            withdrawalFeedbackIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            isSavingBank = false,
                            bankFormFeedback = err.message ?: "Could not save bank account.",
                            bankFormFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onDeleteBankAccount(bankId: String) {
        soundManager.playClick()
        viewModelScope.launch {
            val result = firestoreRepo.deleteBankAccount(bankId)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            withdrawalFeedback = "Bank account removed.",
                            withdrawalFeedbackIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            withdrawalFeedback = err.message ?: "Failed to remove bank account.",
                            withdrawalFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onSubmitBankWithdrawal(amountRupees: Int, bank: BankAccountDoc) {
        if (_uiState.value.isSubmittingWithdrawal) return
        soundManager.playWithdraw()
        val currentSettings = _uiState.value.appSettings
        _uiState.update {
            it.copy(
                isSubmittingWithdrawal = true,
                withdrawalFeedback = null,
                withdrawalFeedbackIsError = false
            )
        }
        viewModelScope.launch {
            val result = firestoreRepo.submitBankWithdrawal(
                amountRupees = amountRupees,
                bank = bank,
                fallbackSettings = currentSettings
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            withdrawalFeedback = "Bank withdrawal request for ₹$amountRupees submitted! Status: Pending.",
                            withdrawalFeedbackIsError = false
                        )
                    }
                },
                onFailure = { err ->
                    soundManager.playBlocked()
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            withdrawalFeedback = err.message ?: "Could not submit withdrawal right now.",
                            withdrawalFeedbackIsError = true
                        )
                    }
                }
            )
        }
    }

    fun onRetryLevel() {
        soundManager.playClick()
        recordGamePlayedOnce()
        prepareLevel(_uiState.value.level, resetScreen = false)
    }

    /**
     * Runs a real AdMob Rewarded Ad (when enabled by Admin) on CLAIM REWARD click,
     * then atomically credits coins in Firestore.
     */
    fun onClaimRewardWithAd(activity: Activity?) {
        val state = _uiState.value
        val summary = state.rewardSummary ?: return
        if (summary.isRewardClaimed || summary.isClaiming) return

        soundManager.playClick()
        _uiState.update { cur ->
            cur.copy(rewardSummary = cur.rewardSummary?.copy(isClaiming = true))
        }

        adMobManager.showRewardedAdForClaim(
            activity = activity,
            onGrantReward = {
                executeFirestoreRewardClaim(summary.levelNumber)
            },
            onAdDismissedWithoutReward = {
                _uiState.update { cur ->
                    cur.copy(rewardSummary = cur.rewardSummary?.copy(isClaiming = false))
                }
                showNotice("Watch the full ad to claim your coins")
            }
        )
    }

    private fun executeFirestoreRewardClaim(levelNumber: Int) {
        viewModelScope.launch {
            val result = firestoreRepo.claimLevelReward(levelNumber)
            result.fold(
                onSuccess = { claimResult ->
                    when (claimResult) {
                        is ClaimRewardResult.Success -> {
                            soundManager.playCoinCredit()
                            val creditNonce = eventCounter++
                            _uiState.update { cur ->
                                cur.copy(
                                    rewardSummary = cur.rewardSummary?.copy(
                                        isRewardClaimed = true,
                                        isClaiming = false,
                                        justCreditedNonce = creditNonce
                                    )
                                )
                            }
                        }

                        ClaimRewardResult.AlreadyClaimed -> {
                            _uiState.update { cur ->
                                cur.copy(
                                    rewardSummary = cur.rewardSummary?.copy(
                                        isRewardClaimed = true,
                                        isClaiming = false
                                    )
                                )
                            }
                            showNotice("Reward already claimed for Level $levelNumber")
                        }

                        ClaimRewardResult.NotEligible -> {
                            _uiState.update { cur ->
                                cur.copy(rewardSummary = cur.rewardSummary?.copy(isClaiming = false))
                            }
                            showNotice("Complete the level to claim this reward")
                        }
                    }
                },
                onFailure = {
                    _uiState.update { cur ->
                        cur.copy(rewardSummary = cur.rewardSummary?.copy(isClaiming = false))
                    }
                    showNotice("Check internet connection to claim reward")
                }
            )
        }
    }

    fun onCloseRewardDialog() {
        soundManager.playClick()
        _uiState.update { it.copy(showRewardDialog = false) }
    }

    fun onReopenPendingReward() {
        soundManager.playClick()
        val state = _uiState.value
        val existingSummary = state.rewardSummary
        if (existingSummary != null) {
            _uiState.update { it.copy(showRewardDialog = true) }
            return
        }

        val pendingLevel = state.pendingRewardLevel ?: return
        val levelId = GamePreferencesRepository.levelIdFor(pendingLevel)
        val alreadyClaimed = levelId in state.wallet.claimedLevelIds
        val spec = LevelGenerator.specForLevel(pendingLevel)
        val snapshot = CompletedMazeSnapshot(
            rows = state.rows,
            cols = state.cols,
            shape = spec.shape,
            arrows = state.initialLayerArrows
        )
        val restoredSummary = LevelRewardSummary(
            levelNumber = pendingLevel,
            levelId = levelId,
            shape = spec.shape,
            difficulty = spec.difficulty,
            rewardCoins = GamePreferencesRepository.rewardAmountForLevel(pendingLevel),
            stars = 3,
            arrowsCleared = spec.totalArrows,
            nextLevelArrows = LevelGenerator.totalArrowsForLevel(pendingLevel + 1),
            isRewardClaimed = alreadyClaimed,
            snapshot = snapshot
        )
        _uiState.update {
            it.copy(
                rewardSummary = restoredSummary,
                showRewardDialog = true
            )
        }
    }

    fun onNextLevelWithAd(activity: Activity?) {
        val state = _uiState.value
        val summary = state.rewardSummary
        soundManager.playClick()
        val nextLevel = (summary?.levelNumber ?: state.level) + 1
        val proceed = {
            viewModelScope.launch {
                firestoreRepo.advanceCurrentLevel(nextLevel)
            }
            recordGamePlayedOnce()
            prepareLevel(nextLevel, resetScreen = false)
        }

        // Show Interstitial on every even level transition when enabled & ready
        if (nextLevel % 2 == 0) {
            adMobManager.showInterstitialIfReady(activity, onDone = proceed)
        } else {
            proceed()
        }
    }

    fun onContinueWithCoins(activity: Activity? = null) {
        soundManager.playClick()
        val state = _uiState.value
        viewModelScope.launch {
            val result = firestoreRepo.spendCoins(
                amount = CONTINUE_COST,
                type = WalletTransactionType.CONTINUE_SPEND,
                title = "Continue (+2 Hearts)",
                levelNumber = state.level
            )
            result.fold(
                onSuccess = { spendResult ->
                    when (spendResult) {
                        is SpendCoinsResult.Success -> {
                            soundManager.playHint()
                            _uiState.update {
                                it.copy(
                                    lives = 2.coerceAtMost(it.maxLives),
                                    status = GameStatus.ACTIVE,
                                    combo = 0,
                                    hintArrowId = null
                                )
                            }
                        }

                        SpendCoinsResult.InsufficientBalance -> {
                            // Offer Rewarded Interstitial continue when coins are insufficient & ads enabled
                            if (state.adMobConfig.adsEnabled && activity != null) {
                                adMobManager.showRewardedInterstitialIfReady(
                                    activity = activity,
                                    onRewardEarned = {
                                        _uiState.update {
                                            it.copy(
                                                lives = 2.coerceAtMost(it.maxLives),
                                                status = GameStatus.ACTIVE,
                                                combo = 0,
                                                hintArrowId = null
                                            )
                                        }
                                    },
                                    onFinished = {}
                                )
                            } else {
                                soundManager.playBlocked()
                                showNotice("Need $CONTINUE_COST coins to continue")
                            }
                        }
                    }
                },
                onFailure = {
                    soundManager.playBlocked()
                    showNotice("Unable to continue right now")
                }
            )
        }
    }

    fun onArrowTapped(arrowId: Long) {
        val state = _uiState.value
        if (state.status != GameStatus.ACTIVE) return

        val now = SystemClock.elapsedRealtime()
        // Prevent accidental double-taps, overlapping rapid bursts, and recoil double-hits
        if (now < blockedGuardUntilMs) return
        if (arrowId == lastTappedArrowId && (now - lastTapElapsedMs) < SAME_ARROW_DEBOUNCE_MS) return
        if ((now - lastTapElapsedMs) < CONSECUTIVE_MOVE_DELAY_MS) return

        val tapped = state.arrows.firstOrNull { it.id == arrowId } ?: return
        if (tapped.isLaunching) return

        lastTapElapsedMs = now
        lastTappedArrowId = arrowId

        val blockDist = LevelGenerator.blockingDistanceCells(tapped, state.arrows, state.rows, state.cols)
        if (blockDist == null) {
            handleClearableTap(tapped)
        } else {
            blockedGuardUntilMs = now + BLOCKED_RECOIL_GUARD_MS
            handleBlockedTap(tapped, blockDist)
        }
    }

    fun onUseHint() {
        val state = _uiState.value
        if (state.status != GameStatus.ACTIVE) return

        if (state.hintArrowId != null && state.arrows.any { it.id == state.hintArrowId && !it.isLaunching }) {
            soundManager.playHint()
            return
        }

        val candidate = LevelGenerator.findHintArrow(state.arrows, state.rows, state.cols) ?: return

        if (state.freeHints > 0) {
            soundManager.playHint()
            viewModelScope.launch { firestoreRepo.decrementFreeHint() }
            _uiState.update { it.copy(hintArrowId = candidate.id) }
        } else {
            viewModelScope.launch {
                val result = firestoreRepo.spendCoins(
                    amount = HINT_COST,
                    type = WalletTransactionType.HINT_SPEND,
                    title = "Hint Used",
                    levelNumber = state.level
                )
                result.fold(
                    onSuccess = { spendResult ->
                        when (spendResult) {
                            is SpendCoinsResult.Success -> {
                                soundManager.playHint()
                                _uiState.update { it.copy(hintArrowId = candidate.id) }
                            }

                            SpendCoinsResult.InsufficientBalance -> {
                                soundManager.playBlocked()
                                showNotice("Need $HINT_COST coins for a hint")
                            }
                        }
                    },
                    onFailure = {
                        soundManager.playBlocked()
                        showNotice("Need $HINT_COST coins for a hint")
                    }
                )
            }
        }
    }

    fun onToggleGridGuides() {
        soundManager.playClick()
        _uiState.update { it.copy(showGridGuides = !it.showGridGuides) }
    }

    fun onToggleSound() {
        val newEnabled = !_uiState.value.soundEnabled
        soundManager.setEnabled(newEnabled)
        if (newEnabled) {
            soundManager.playClick()
        }
        _uiState.update { it.copy(soundEnabled = newEnabled) }
        viewModelScope.launch { localPrefs.setSoundEnabled(newEnabled) }
    }

    fun onOpenThemeDialog() {
        soundManager.playClick()
        _uiState.update { it.copy(showThemeDialog = true) }
    }

    fun onDismissThemeDialog() {
        soundManager.playClick()
        _uiState.update { it.copy(showThemeDialog = false) }
    }

    fun onSelectTheme(option: PlazaThemeOption) {
        soundManager.playClick()
        _uiState.update { it.copy(themeOption = option) }
        viewModelScope.launch { localPrefs.setTheme(option) }
    }

    private fun handleClearableTap(tapped: SnakeArrow) {
        val nextCombo = _uiState.value.combo + 1
        val nextBestCombo = maxOf(_uiState.value.bestCombo, nextCombo)
        soundManager.playArrowLaunch(nextCombo)
        hapticHelper.tapLight()

        _uiState.update { state ->
            state.copy(
                arrows = state.arrows.map { if (it.id == tapped.id) it.copy(isLaunching = true) else it },
                combo = nextCombo,
                bestCombo = nextBestCombo,
                hintArrowId = if (state.hintArrowId == tapped.id) null else state.hintArrowId
            )
        }

        // Exact sync with ArrowBoardCanvas ease-in-out launch duration (~40% slower, smooth exit)
        val currentState = _uiState.value
        val glideDelayMs = ArrowMotionSpec.computeLaunchDurationMs(
            arrow = tapped,
            rows = currentState.rows,
            cols = currentState.cols
        ).toLong() + 20L

        viewModelScope.launch {
            delay(glideDelayMs)
            var shouldAdvanceLayer = false
            var shouldCompleteLevel = false

            _uiState.update { state ->
                val remaining = state.arrows.filterNot { it.id == tapped.id }
                val newClearedLayer = (state.clearedInLayer + 1).coerceAtMost(state.totalArrowsInLayer)
                val newClearedLevel = state.totalClearedInLevel + 1

                if (remaining.isEmpty() && state.status == GameStatus.ACTIVE) {
                    if (state.currentLayer < state.totalLayers) {
                        shouldAdvanceLayer = true
                    } else {
                        shouldCompleteLevel = true
                    }
                    state.copy(
                        arrows = emptyList(),
                        clearedInLayer = newClearedLayer,
                        totalClearedInLevel = newClearedLevel,
                        status = GameStatus.LAYER_TRANSITION
                    )
                } else {
                    state.copy(
                        arrows = remaining,
                        clearedInLayer = newClearedLayer,
                        totalClearedInLevel = newClearedLevel
                    )
                }
            }

            if (shouldAdvanceLayer) {
                triggerAutomaticNextLayer()
            } else if (shouldCompleteLevel) {
                triggerLevelComplete()
            }
        }
    }

    private fun handleBlockedTap(tapped: SnakeArrow, blockDistCells: Int) {
        soundManager.playBlocked()
        hapticHelper.errorBump()
        val pulseNonce = eventCounter++
        val remainingLives = (_uiState.value.lives - 1).coerceAtLeast(0)
        val bumpCells = (blockDistCells - 0.55f).coerceIn(0.28f, 0.62f)

        _uiState.update { state ->
            state.copy(
                lives = remainingLives,
                combo = 0,
                blockedPulse = BlockedPulse(
                    arrowId = tapped.id,
                    bumpCells = bumpCells,
                    nonce = pulseNonce
                ),
                status = if (remainingLives == 0) GameStatus.GAME_OVER else state.status
            )
        }

        if (remainingLives == 0) {
            soundManager.playGameOver()
        }
    }

    private fun triggerAutomaticNextLayer() {
        viewModelScope.launch {
            soundManager.playLayerClear()
            val state = _uiState.value
            val layerBanner = FloatingCoinEvent(
                id = eventCounter++,
                amount = 0,
                label = "Layer ${state.currentLayer} Cleared!"
            )

            _uiState.update {
                it.copy(floatingCoins = it.floatingCoins + layerBanner)
            }

            delay(440L)

            val latest = _uiState.value
            val spec = LevelGenerator.specForLevel(latest.level)
            val nextLayerNum = latest.currentLayer + 1
            val generated = LevelGenerator.generateLayer(
                spec = spec,
                layerIndex = nextLayerNum,
                idSeed = arrowIdCounter
            )
            arrowIdCounter += generated.arrows.size + 1
            layerGenCounter++

            _uiState.update {
                it.copy(
                    currentLayer = nextLayerNum,
                    shape = generated.shape,
                    rows = generated.rows,
                    cols = generated.cols,
                    maskCells = generated.maskCells,
                    arrows = generated.arrows,
                    initialLayerArrows = generated.arrows,
                    totalArrowsInLayer = generated.arrows.size,
                    clearedInLayer = 0,
                    hintArrowId = null,
                    blockedPulse = null,
                    layerGenerationId = layerGenCounter,
                    status = GameStatus.ACTIVE
                )
            }

            delay(900L)
            _uiState.update { cur ->
                cur.copy(floatingCoins = cur.floatingCoins.filterNot { it.id == layerBanner.id })
            }
        }
    }

    private fun triggerLevelComplete() {
        viewModelScope.launch {
            delay(200L)
            val state = _uiState.value
            val levelNum = state.level
            val levelId = GamePreferencesRepository.levelIdFor(levelNum)
            val rewardCoins = GamePreferencesRepository.rewardAmountForLevel(levelNum)
            val stars = when {
                state.lives >= state.maxLives -> 3
                state.lives == state.maxLives - 1 -> 2
                else -> 1
            }

            val isNewCompletion = levelId !in state.wallet.completedLevelIds
            val projectedCompletedCount = if (isNewCompletion) state.totalLevelsCompleted + 1 else state.totalLevelsCompleted
            val projectedArrows = if (isNewCompletion) state.totalArrowsCompleted + state.totalClearedInLevel else state.totalArrowsCompleted
            val projectedWon = if (isNewCompletion) state.totalGamesWon + 1 else state.totalGamesWon
            val newlyUnlocked = PlayerAchievements.newlyUnlockedIds(
                completedLevelsCount = projectedCompletedCount,
                totalArrowsCompleted = projectedArrows,
                totalCoinsEarned = state.wallet.totalCoinsEarned,
                alreadyUnlockedIds = state.unlockedAchievements
            )
            val mergedAchievements = state.unlockedAchievements + newlyUnlocked

            val alreadyClaimed = firestoreRepo.recordLevelCompleted(
                levelNumber = levelNum,
                bestCombo = state.bestCombo,
                grantBonusHint = levelNum % 3 == 0,
                arrowsClearedInLevel = state.totalClearedInLevel,
                newAchievementIds = mergedAchievements
            ).getOrDefault(levelId in state.wallet.claimedLevelIds)

            soundManager.playLevelWin()
            hapticHelper.successPulse()

            val unlockedNext = levelNum + 1
            val snapshot = CompletedMazeSnapshot(
                rows = state.rows,
                cols = state.cols,
                shape = state.shape,
                arrows = state.initialLayerArrows
            )

            val summary = LevelRewardSummary(
                levelNumber = levelNum,
                levelId = levelId,
                shape = state.shape,
                difficulty = state.difficulty,
                rewardCoins = rewardCoins,
                stars = stars,
                arrowsCleared = state.totalClearedInLevel,
                nextLevelArrows = LevelGenerator.totalArrowsForLevel(unlockedNext),
                isRewardClaimed = alreadyClaimed,
                snapshot = snapshot
            )

            _uiState.update {
                it.copy(
                    bestLevel = maxOf(it.bestLevel, unlockedNext),
                    totalArrowsCompleted = projectedArrows,
                    totalGamesWon = projectedWon,
                    unlockedAchievements = mergedAchievements,
                    pendingRewardLevel = if (!alreadyClaimed) levelNum else it.pendingRewardLevel,
                    wallet = it.wallet.copy(
                        completedLevelIds = it.wallet.completedLevelIds + levelId,
                        pendingRewardLevel = if (!alreadyClaimed) levelNum else it.wallet.pendingRewardLevel
                    ),
                    status = GameStatus.LEVEL_COMPLETE,
                    rewardSummary = summary,
                    showRewardDialog = true
                )
            }
        }
    }

    private fun prepareLevel(levelNumber: Int, resetScreen: Boolean) {
        val spec = LevelGenerator.specForLevel(levelNumber)
        val generated = LevelGenerator.generateLayer(
            spec = spec,
            layerIndex = 1,
            idSeed = arrowIdCounter
        )
        arrowIdCounter += generated.arrows.size + 1
        layerGenCounter++

        _uiState.update { state ->
            state.copy(
                screen = if (resetScreen) GameScreen.START else state.screen,
                level = spec.level,
                bestLevel = maxOf(state.bestLevel, spec.level),
                difficulty = spec.difficulty,
                shape = generated.shape,
                currentLayer = 1,
                totalLayers = spec.totalLayers,
                rows = generated.rows,
                cols = generated.cols,
                maskCells = generated.maskCells,
                arrows = generated.arrows,
                initialLayerArrows = generated.arrows,
                totalArrowsInLayer = generated.arrows.size,
                totalArrowsInLevel = spec.totalArrows,
                clearedInLayer = 0,
                totalClearedInLevel = 0,
                lives = spec.maxLives,
                maxLives = spec.maxLives,
                combo = 0,
                hintArrowId = null,
                blockedPulse = null,
                rewardSummary = null,
                showRewardDialog = false,
                layerGenerationId = layerGenCounter,
                status = GameStatus.ACTIVE
            )
        }
    }

    private fun showNotice(message: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(bannerNotice = message) }
        noticeJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(bannerNotice = null) }
        }
    }

    private fun WalletTransactionDoc.toUiTransaction(): WalletTransaction {
        val type = WalletTransactionType.fromCode(transactionType)
        val statusEnum = when (status.uppercase()) {
            "PENDING" -> WalletTransactionStatus.PENDING
            "REJECTED" -> WalletTransactionStatus.REJECTED
            else -> if (coinAmount >= 0L) WalletTransactionStatus.CREDITED else WalletTransactionStatus.SPENT
        }
        return WalletTransaction(
            transactionId = id,
            userId = userId,
            transactionType = type,
            title = title.ifBlank { type.code },
            levelId = if (levelNumber > 0L) GamePreferencesRepository.levelIdFor(levelNumber.toInt()) else "",
            levelNumber = levelNumber.toInt(),
            rewardAmount = coinAmount.toInt(),
            transactionDate = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            transactionStatus = statusEnum
        )
    }

    override fun onCleared() {
        super.onCleared()
        musicManager.release()
        soundManager.release()
        adMobManager.clearAllAds()
    }

    companion object {
        const val HINT_COST = 25
        const val CONTINUE_COST = 50
        private const val CONSECUTIVE_MOVE_DELAY_MS = 115L
        private const val SAME_ARROW_DEBOUNCE_MS = 260L
        private const val BLOCKED_RECOIL_GUARD_MS = 240L

        private const val AUTO_REPLY_WITHDRAWAL = "Send your Transaction ID"
        private const val AUTO_REPLY_LOGIN = "Send your Gmail"
        private const val AUTO_REPLY_BONUS = "Send your Gmail"
        private const val AUTO_REPLY_BANK_ACCOUNT = "Send your screenshot"
        private const val AUTO_REPLY_TEAM_BUSY =
            "Hamara team abhi vyast hai thodi der bad aapka problem solve Karega dhanyvad"

        private val AUTO_REPLY_TOPIC_PROMPTS = setOf(
            AUTO_REPLY_WITHDRAWAL,
            AUTO_REPLY_LOGIN,
            AUTO_REPLY_BONUS,
            AUTO_REPLY_BANK_ACCOUNT
        )
    }
}
