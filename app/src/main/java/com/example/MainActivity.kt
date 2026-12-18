package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.AdMobManager
import com.example.data.GamePreferencesRepository
import com.example.firebase.FirestoreGameRepository
import com.example.firebase.authStateFlow
import com.example.firebase.findActivity
import com.example.firebase.signOutGoogle
import com.example.game.ErrowGameUiState
import com.example.game.ErrowGameViewModel
import com.example.game.GameScreen
import com.example.game.GameStatus
import com.example.ui.dialogs.AppUpdateDialog
import com.example.ui.dialogs.GameOverDialog
import com.example.ui.dialogs.LevelCompletedDialog
import com.example.ui.dialogs.SettingsThemeDialog
import com.example.ui.screens.AddBankScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BlockedAccountScreen
import com.example.ui.screens.CoinWalletScreen
import com.example.ui.screens.DailyRewardScreen
import com.example.ui.screens.DeviceAlreadyRegisteredScreen
import com.example.ui.screens.DeviceCheckingScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.ReferEarnScreen
import com.example.ui.screens.ScratchCardScreen
import com.example.ui.screens.SpinWheelScreen
import com.example.ui.screens.StartScreen
import com.example.ui.screens.SupportChatScreen
import com.example.ui.screens.WithdrawalHistoryScreen
import com.example.ui.screens.WithdrawalScreen
import com.example.ui.theme.ErrowPlazaTheme
import com.example.ui.theme.PlazaThemeOption
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.nativead.NativeAd
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Google Mobile Ads SDK safely off the main thread so offline startup never blocks or crashes
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { MobileAds.initialize(applicationContext) }
        }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            if (currentUser == null) {
                LaunchedEffect(Unit) {
                    val lightStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = lightStyle, navigationBarStyle = lightStyle)
                }
                ErrowPlazaTheme(themeOption = PlazaThemeOption.CLASSIC_CLEAN) {
                    AuthScreen(onAuthSuccess = {})
                }
            } else {
                val signedInUser = currentUser!!
                key(signedInUser.uid) {
                    val appContext = context.applicationContext
                    val gameViewModel: ErrowGameViewModel = viewModel(
                        key = signedInUser.uid,
                        factory = viewModelFactory {
                            initializer {
                                ErrowGameViewModel(
                                    appContext = appContext,
                                    firestoreRepo = FirestoreGameRepository(appContext),
                                    localPrefs = GamePreferencesRepository(appContext),
                                    adMobManager = AdMobManager(appContext),
                                    currentUser = signedInUser
                                )
                            }
                        }
                    )
                    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
                    val nativeAd by gameViewModel.nativeAd.collectAsStateWithLifecycle()

                    val useDarkSystemBarIcons = !uiState.themeOption.isDark
                    LaunchedEffect(useDarkSystemBarIcons) {
                        val style = if (useDarkSystemBarIcons) {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        }
                        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                    }

                    // Show App Open Ad once per session if Admin has ads enabled
                    LaunchedEffect(uiState.adMobConfig.adsEnabled) {
                        if (uiState.adMobConfig.adsEnabled) {
                            gameViewModel.onShowAppOpenIfReady(context.findActivity())
                        }
                    }

                    val doSignOut: () -> Unit = {
                        signOutGoogle(credentialManager, scope)
                    }

                    if (uiState.isCheckingDeviceGuard) {
                        ErrowPlazaTheme(themeOption = PlazaThemeOption.CLASSIC_CLEAN) {
                            DeviceCheckingScreen()
                        }
                    } else if (uiState.deviceLimitBlockedMessage != null) {
                        ErrowPlazaTheme(themeOption = PlazaThemeOption.CLASSIC_CLEAN) {
                            DeviceAlreadyRegisteredScreen(
                                message = uiState.deviceLimitBlockedMessage!!,
                                supportEmail = uiState.adMobConfig.supportEmail,
                                onSignOut = doSignOut
                            )
                        }
                    } else if (uiState.accountStatus.equals("BLOCKED", ignoreCase = true)) {
                        ErrowPlazaTheme(themeOption = PlazaThemeOption.CLASSIC_CLEAN) {
                            BlockedAccountScreen(
                                supportEmail = uiState.adMobConfig.supportEmail,
                                onSignOut = doSignOut
                            )
                        }
                    } else {
                        ErrowPlazaApp(
                            viewModel = gameViewModel,
                            uiState = uiState,
                            nativeAd = nativeAd,
                            onSignOut = doSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrowPlazaApp(
    viewModel: ErrowGameViewModel,
    uiState: ErrowGameUiState,
    nativeAd: NativeAd?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    ErrowPlazaTheme(themeOption = uiState.themeOption) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = uiState.screen,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240)))
                        .togetherWith(fadeOut(tween(170)))
                },
                label = "screenTransition"
            ) { screen ->
                when (screen) {
                    GameScreen.START -> StartScreen(
                        uiState = uiState,
                        nativeAd = nativeAd,
                        onStartGame = viewModel::onStartGame,
                        onRetryFresh = viewModel::onStartScreenRetry,
                        onOpenTheme = viewModel::onOpenThemeDialog,
                        onOpenWallet = viewModel::onOpenWallet,
                        onOpenReferral = viewModel::onOpenReferral,
                        onOpenSupportChat = viewModel::onOpenSupportChat,
                        onOpenSpinWheel = viewModel::onOpenSpinWheel,
                        onOpenScratchCard = viewModel::onOpenScratchCard,
                        onOpenDailyReward = viewModel::onOpenDailyReward,
                        onReopenPendingReward = viewModel::onReopenPendingReward,
                        onToggleSound = viewModel::onToggleSound,
                        onSignOut = onSignOut
                    )

                    GameScreen.PLAYING -> GamePlayScreen(
                        uiState = uiState,
                        onArrowTap = viewModel::onArrowTapped,
                        onRetry = viewModel::onRetryLevel,
                        onHint = viewModel::onUseHint,
                        onToggleGridGuides = viewModel::onToggleGridGuides,
                        onOpenSettingsTheme = viewModel::onOpenThemeDialog,
                        onOpenWallet = viewModel::onOpenWallet,
                        onReopenPendingReward = viewModel::onReopenPendingReward,
                        onReturnHome = viewModel::onReturnHome
                    )

                    GameScreen.WALLET -> CoinWalletScreen(
                        wallet = uiState.wallet,
                        totalWithdrawnRupees = uiState.totalWithdrawnRupees,
                        appSettings = uiState.appSettings,
                        adMobConfig = uiState.adMobConfig,
                        nativeAd = nativeAd,
                        onBack = viewModel::onCloseWallet,
                        onOpenWithdraw = viewModel::onOpenWithdraw,
                        onOpenHistory = viewModel::onOpenHistory,
                        onOpenReferral = viewModel::onOpenReferral,
                        onClaimPendingReward = {
                            viewModel.onCloseWallet()
                            viewModel.onReopenPendingReward()
                        }
                    )

                    GameScreen.WITHDRAW -> WithdrawalScreen(
                        coinBalance = uiState.coins,
                        totalWithdrawnRupees = uiState.totalWithdrawnRupees,
                        appSettings = uiState.appSettings,
                        bankAccounts = uiState.bankAccounts,
                        selectedBankId = uiState.selectedBankId,
                        isSubmitting = uiState.isSubmittingWithdrawal,
                        feedbackMessage = uiState.withdrawalFeedback,
                        feedbackIsError = uiState.withdrawalFeedbackIsError,
                        adMobConfig = uiState.adMobConfig,
                        onOpenAddBank = viewModel::onOpenAddBank,
                        onSelectBank = viewModel::onSelectBank,
                        onDeleteBank = viewModel::onDeleteBankAccount,
                        onSubmitBankWithdrawal = viewModel::onSubmitBankWithdrawal,
                        onOpenHistory = viewModel::onOpenHistory,
                        onBack = viewModel::onBackToWallet
                    )

                    GameScreen.ADD_BANK -> AddBankScreen(
                        isSaving = uiState.isSavingBank,
                        feedbackMessage = uiState.bankFormFeedback,
                        feedbackIsError = uiState.bankFormFeedbackIsError,
                        adMobConfig = uiState.adMobConfig,
                        onSaveBank = viewModel::onSaveBankAccount,
                        onBack = viewModel::onCloseAddBank
                    )

                    GameScreen.HISTORY -> WithdrawalHistoryScreen(
                        withdrawals = uiState.withdrawals,
                        transactions = uiState.wallet.transactions,
                        adMobConfig = uiState.adMobConfig,
                        onOpenSupportChat = viewModel::onOpenSupportChat,
                        onBack = viewModel::onBackToWallet
                    )

                    GameScreen.SUPPORT_CHAT -> SupportChatScreen(
                        messages = uiState.supportMessages,
                        supportEmail = uiState.adMobConfig.supportEmail,
                        isSending = uiState.isSendingSupportMessage,
                        errorMessage = uiState.supportChatError,
                        onSendMessage = viewModel::onSendSupportMessage,
                        onClearError = viewModel::onClearSupportChatError,
                        onBack = viewModel::onCloseSupportChat
                    )

                    GameScreen.REFER_EARN -> ReferEarnScreen(
                        appName = uiState.appSettings.appName.ifBlank { "GK Errow plaza" },
                        referralBonusCoins = uiState.appSettings.safeReferralBonusCoins,
                        referralShareUrl = uiState.appSettings.referralShareUrl,
                        referralCode = uiState.referralCode,
                        referredByCode = uiState.referredByCode,
                        referralCount = uiState.referralCount,
                        referralEarningsCoins = uiState.referralEarningsCoins,
                        referredFriends = uiState.referredFriends,
                        isApplying = uiState.isApplyingReferral,
                        feedbackMessage = uiState.referralFeedback,
                        feedbackIsError = uiState.referralFeedbackIsError,
                        adMobConfig = uiState.adMobConfig,
                        onApplyReferralCode = viewModel::onApplyReferralCode,
                        onBack = viewModel::onCloseReferral
                    )

                    GameScreen.SPIN_WHEEL -> SpinWheelScreen(
                        coinBalance = uiState.coins,
                        remainingSpinsToday = uiState.remainingSpinsToday,
                        isClaiming = uiState.isClaimingBonus,
                        feedbackMessage = uiState.bonusFeedback,
                        feedbackIsError = uiState.bonusFeedbackIsError,
                        adMobConfig = uiState.adMobConfig,
                        onClaimSpinWin = viewModel::onClaimSpinWin,
                        onOpenWallet = viewModel::onOpenWallet,
                        onBack = viewModel::onCloseBonusScreen
                    )

                    GameScreen.SCRATCH_CARD -> ScratchCardScreen(
                        coinBalance = uiState.coins,
                        remainingScratchesToday = uiState.remainingScratchesToday,
                        isClaiming = uiState.isClaimingBonus,
                        feedbackMessage = uiState.bonusFeedback,
                        feedbackIsError = uiState.bonusFeedbackIsError,
                        adMobConfig = uiState.adMobConfig,
                        onClaimScratchWin = viewModel::onClaimScratchWin,
                        onOpenWallet = viewModel::onOpenWallet,
                        onBack = viewModel::onCloseBonusScreen
                    )

                    GameScreen.DAILY_REWARD -> DailyRewardScreen(
                        coinBalance = uiState.coins,
                        dailyStreakCount = uiState.dailyStreakCount,
                        isClaimedToday = uiState.isDailyRewardClaimedToday,
                        isClaiming = uiState.isClaimingBonus,
                        feedbackMessage = uiState.bonusFeedback,
                        feedbackIsError = uiState.bonusFeedbackIsError,
                        adMobConfig = uiState.adMobConfig,
                        onClaimDailyReward = viewModel::onClaimDailyReward,
                        onOpenWallet = viewModel::onOpenWallet,
                        onBack = viewModel::onCloseBonusScreen
                    )
                }
            }

            if (uiState.showRewardDialog && uiState.rewardSummary != null) {
                LevelCompletedDialog(
                    summary = uiState.rewardSummary,
                    onClaimReward = { viewModel.onClaimRewardWithAd(activity) },
                    onNextLevel = { viewModel.onNextLevelWithAd(activity) },
                    onClose = viewModel::onCloseRewardDialog
                )
            }

            if (uiState.screen == GameScreen.PLAYING && uiState.status == GameStatus.GAME_OVER) {
                GameOverDialog(
                    level = uiState.level,
                    currentLayer = uiState.currentLayer,
                    totalLayers = uiState.totalLayers,
                    arrowsCleared = uiState.totalClearedInLevel,
                    coins = uiState.coins,
                    onRetry = viewModel::onRetryLevel,
                    onContinueWithCoins = { viewModel.onContinueWithCoins(activity) },
                    onReturnHome = viewModel::onReturnHome
                )
            }

            if (uiState.showThemeDialog) {
                SettingsThemeDialog(
                    selectedTheme = uiState.themeOption,
                    soundEnabled = uiState.soundEnabled,
                    supportEmail = uiState.adMobConfig.supportEmail,
                    onOpenSupportChat = viewModel::onOpenSupportChat,
                    onToggleSound = viewModel::onToggleSound,
                    onSelectTheme = viewModel::onSelectTheme,
                    onDismiss = viewModel::onDismissThemeDialog
                )
            }

            if (uiState.appSettings.safeLatestVersionCode > BuildConfig.VERSION_CODE) {
                AppUpdateDialog(
                    appName = uiState.appSettings.appName.ifBlank { "GK Errow plaza" },
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    latestVersionCode = uiState.appSettings.safeLatestVersionCode,
                    apkDownloadUrl = uiState.appSettings.apkDownloadUrl
                )
            }
        }
    }
}
