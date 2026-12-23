package com.gkerrowplazaadmin.plaza.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminGameSettingsSubScreen
import com.gkerrowplazaadmin.plaza.data.AdminSection
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAppShell(
    uiState: AdminUiState,
    viewModel: AdminViewModel,
    onSignOut: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val activeUserDetails = uiState.selectedUserDetails
    val activeChatUserId = uiState.selectedChatUserId

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val inGameSettingsSubScreen = uiState.activeSection == AdminSection.GAME_SETTINGS &&
        uiState.gameSettingsSubScreen != AdminGameSettingsSubScreen.HUB

    BackHandler(
        enabled = activeChatUserId != null ||
            activeUserDetails != null ||
            inGameSettingsSubScreen ||
            uiState.activeSection != AdminSection.DASHBOARD
    ) {
        when {
            activeChatUserId != null -> viewModel.onCloseUserChat()
            activeUserDetails != null -> viewModel.onCloseUserDetails()
            inGameSettingsSubScreen -> viewModel.onOpenGameSettingsSubScreen(AdminGameSettingsSubScreen.HUB)
            else -> viewModel.onSelectSection(AdminSection.DASHBOARD)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeUserDetails == null && activeChatUserId == null && !inGameSettingsSubScreen,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B1F3A))
                        .padding(horizontal = 20.dp, vertical = 28.dp)
                ) {
                    Text(
                        text = "Admin Errow plaza",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = uiState.adminEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF93C5FD)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    val navItems = listOf(
                        Triple(AdminSection.DASHBOARD, Icons.Rounded.Dashboard, "drawer_dashboard_item"),
                        Triple(AdminSection.USERS, Icons.Rounded.Group, "drawer_users_item"),
                        Triple(AdminSection.WITHDRAWALS, Icons.Rounded.CurrencyRupee, "drawer_withdrawals_item"),
                        Triple(AdminSection.ADMOB, Icons.Rounded.Campaign, "drawer_admob_item"),
                        Triple(AdminSection.NEWS, Icons.Rounded.Newspaper, "drawer_news_item"),
                        Triple(AdminSection.CONTACT_US, Icons.Rounded.Email, "drawer_contact_us_item"),
                        Triple(AdminSection.APP_UPDATE, Icons.Rounded.SystemUpdate, "drawer_app_update_item"),
                        Triple(AdminSection.SETTINGS, Icons.Rounded.Settings, "drawer_settings_item"),
                        Triple(AdminSection.GAME_SETTINGS, Icons.Rounded.SportsEsports, "drawer_game_settings_item")
                    )

                    navItems.forEach { (section, icon, tag) ->
                        NavigationDrawerItem(
                            icon = { Icon(icon, contentDescription = section.title) },
                            label = { Text(section.title, fontWeight = FontWeight.Bold) },
                            badge = {
                                if (section == AdminSection.CONTACT_US && uiState.totalUnreadAdminChats > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFFDC2626))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = uiState.totalUnreadAdminChats.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            },
                            selected = uiState.activeSection == section && activeUserDetails == null && activeChatUserId == null,
                            onClick = {
                                viewModel.onSelectSection(section)
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 1.dp)
                                .testTag(tag)
                        )
                    }
                }

                HorizontalDivider()
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out", tint = Color(0xFFDC2626)) },
                    label = { Text("Sign Out", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onSignOut()
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("drawer_sign_out_item")
                )
            }
        }
    ) {
        Scaffold(
            containerColor = Color(0xFFF1F5F9),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when {
                                activeChatUserId != null -> uiState.selectedChatUserName.ifBlank { "Support Chat" }
                                activeUserDetails != null -> "User Details"
                                inGameSettingsSubScreen -> when (uiState.gameSettingsSubScreen) {
                                    AdminGameSettingsSubScreen.SPIN -> "Spin Game Settings"
                                    AdminGameSettingsSubScreen.SCRATCH -> "Scratch Card Settings"
                                    AdminGameSettingsSubScreen.DAILY_REWARD -> "Daily Reward Settings"
                                    AdminGameSettingsSubScreen.HUB -> uiState.activeSection.title
                                }
                                else -> uiState.activeSection.title
                            },
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    },
                    navigationIcon = {
                        if (activeChatUserId != null) {
                            IconButton(
                                onClick = viewModel::onCloseUserChat,
                                modifier = Modifier.testTag("admin_chat_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back from chat",
                                    tint = Color.White
                                )
                            }
                        } else if (activeUserDetails != null) {
                            IconButton(
                                onClick = viewModel::onCloseUserDetails,
                                modifier = Modifier.testTag("admin_user_details_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to users",
                                    tint = Color.White
                                )
                            }
                        } else if (inGameSettingsSubScreen) {
                            IconButton(
                                onClick = { viewModel.onOpenGameSettingsSubScreen(AdminGameSettingsSubScreen.HUB) },
                                modifier = Modifier.testTag("admin_game_settings_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Game Settings",
                                    tint = Color.White
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("admin_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open sidebar menu",
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF0B1F3A)
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (activeChatUserId != null) {
                    AdminChatDetailScreen(
                        userName = uiState.selectedChatUserName,
                        userEmail = uiState.selectedChatUserEmail,
                        messages = uiState.selectedChatMessages,
                        isSending = uiState.isSendingChatMessage,
                        onSendMessage = viewModel::onSendAdminChatMessage,
                        onShowError = viewModel::showToastMessage,
                        onBack = viewModel::onCloseUserChat
                    )
                } else if (activeUserDetails != null) {
                    AdminUserDetailsScreen(
                        user = activeUserDetails,
                        bankAccounts = uiState.selectedUserBankAccounts,
                        withdrawals = uiState.selectedUserWithdrawals,
                        transactions = uiState.selectedUserTransactions,
                        isBusy = uiState.isBusy,
                        onToggleBlock = viewModel::onToggleBlockUser,
                        onDeleteUser = viewModel::onDeleteUser,
                        onAdjustBalance = viewModel::onAdjustUserBalance,
                        onOpenUserChat = { u ->
                            viewModel.onOpenUserChat(
                                userId = u.id.ifBlank { u.userId },
                                userName = u.displayName,
                                userEmail = u.email
                            )
                        },
                        onReleaseDeviceLock = viewModel::onReleaseDeviceLock,
                        onCopiedNotice = viewModel::showToastMessage,
                        onBack = viewModel::onCloseUserDetails
                    )
                } else {
                    when (uiState.activeSection) {
                        AdminSection.DASHBOARD -> AdminDashboardPanel(
                            uiState = uiState,
                            onNavigate = viewModel::onSelectSection
                        )

                        AdminSection.USERS -> AdminUsersPanel(
                            users = uiState.users,
                            isBusy = uiState.isBusy,
                            onViewUserDetails = viewModel::onOpenUserDetails,
                            onToggleBlock = viewModel::onToggleBlockUser,
                            onDeleteUser = viewModel::onDeleteUser,
                            onAdjustBalance = viewModel::onAdjustUserBalance
                        )

                        AdminSection.WITHDRAWALS -> AdminWithdrawalsPanel(
                            withdrawals = uiState.withdrawals,
                            isBusy = uiState.isBusy,
                            onUpdateWithdrawal = viewModel::onUpdateWithdrawal,
                            onCopiedNotice = viewModel::showToastMessage
                        )

                        AdminSection.ADMOB -> AdminAdMobPanel(
                            config = uiState.adMobConfig,
                            isBusy = uiState.isBusy,
                            onSave = viewModel::onSaveAdMobConfig
                        )

                        AdminSection.NEWS -> AdminNewsPanel(
                            announcements = uiState.announcements,
                            isBusy = uiState.isBusy,
                            onSaveAnnouncement = viewModel::onSaveAnnouncement,
                            onDeleteAnnouncement = viewModel::onDeleteAnnouncement
                        )

                        AdminSection.CONTACT_US -> AdminContactUsPanel(
                            supportChats = uiState.supportChats,
                            totalUnreadChats = uiState.totalUnreadAdminChats,
                            currentSupportEmail = uiState.adMobConfig.supportEmail,
                            isBusy = uiState.isBusy,
                            onOpenChat = viewModel::onOpenUserChat,
                            onSaveSupportEmail = viewModel::onSaveSupportEmail
                        )

                        AdminSection.APP_UPDATE -> AdminAppUpdatePanel(
                            settings = uiState.appSettings,
                            diagnostics = uiState.updateDiagnostics,
                            isBusy = uiState.isBusy,
                            onPublishUpdate = viewModel::onPublishAppUpdate,
                            onSaveDraftUpdate = viewModel::onSaveDraftAppUpdate,
                            onUnpublishUpdate = viewModel::onUnpublishAppUpdate,
                            onVerifyConnection = viewModel::onVerifyAppUpdateConnection,
                            onShowNotice = viewModel::showToastMessage
                        )

                        AdminSection.SETTINGS -> AdminSettingsPanel(
                            settings = uiState.appSettings,
                            isBusy = uiState.isBusy,
                            onOpenAppUpdate = { viewModel.onSelectSection(AdminSection.APP_UPDATE) },
                            onSave = viewModel::onSaveAppSettings
                        )

                        AdminSection.GAME_SETTINGS -> when (uiState.gameSettingsSubScreen) {
                            AdminGameSettingsSubScreen.HUB -> AdminGameSettingsHubScreen(
                                config = uiState.rewardsConfig,
                                onOpenSubScreen = viewModel::onOpenGameSettingsSubScreen
                            )
                            AdminGameSettingsSubScreen.SPIN -> AdminSpinGameSettingsScreen(
                                config = uiState.rewardsConfig,
                                isBusy = uiState.isBusy,
                                onSave = viewModel::onSaveSpinGameSettings,
                                onShowError = viewModel::showErrorMessage
                            )
                            AdminGameSettingsSubScreen.SCRATCH -> AdminScratchSettingsScreen(
                                config = uiState.rewardsConfig,
                                isBusy = uiState.isBusy,
                                onSave = viewModel::onSaveScratchGameSettings,
                                onShowError = viewModel::showErrorMessage
                            )
                            AdminGameSettingsSubScreen.DAILY_REWARD -> AdminDailyRewardSettingsScreen(
                                config = uiState.rewardsConfig,
                                isBusy = uiState.isBusy,
                                onSave = viewModel::onSaveDailyRewardSettings,
                                onShowError = viewModel::showErrorMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
