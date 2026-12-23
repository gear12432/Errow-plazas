package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.NativeAdBannerCard
import com.example.data.GamePreferencesRepository
import com.example.firebase.AnnouncementDoc
import com.example.firebase.AppSettingsDoc
import com.example.firebase.FirestoreGameRepository
import com.example.game.ErrowGameUiState
import com.example.ui.components.DailyLoginBonusCard
import com.example.ui.components.GlossyCrownIcon
import com.example.ui.components.GlossyFireIcon
import com.example.ui.components.GlossyFriendsIcon
import com.example.ui.components.GlossyGiftBoxIcon
import com.example.ui.components.GlossyGoldCoinIcon
import com.example.ui.components.GlossyLightbulbIcon
import com.example.ui.components.GlossyScratchTicketIcon
import com.example.ui.components.GlossySpinWheelIcon
import com.example.ui.components.GlossyTrophyIcon
import com.example.ui.components.HomeDesignTokens
import com.example.ui.components.HomeNavTab
import com.example.ui.components.LatestNewsCompactCard
import com.example.ui.components.PendingRewardChip
import com.example.ui.components.PlazaBottomNavBar
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.ReferPromoBannerCard
import com.example.ui.components.TopPlayersLeaderboardCompactCard
import com.google.android.gms.ads.nativead.NativeAd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun StartScreen(
    uiState: ErrowGameUiState,
    nativeAd: NativeAd?,
    onStartGame: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenEarnCoins: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenNewsList: (AnnouncementDoc?) -> Unit,
    onOpenReferral: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenSpinWheel: () -> Unit,
    onOpenScratchCard: () -> Unit,
    onOpenDailyReward: () -> Unit,
    onClaimDailyQuick: () -> Unit,
    onReopenPendingReward: () -> Unit,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appSettings = uiState.appSettings
    val liveAppName = appSettings.appName.trim().ifBlank { stringResource(R.string.app_name) }
    val displayTitle = if (liveAppName.equals("GK Errow plaza", ignoreCase = true)) {
        "Errow Plaza"
    } else liveAppName
    val liveDailyRewards = uiState.rewardsConfig.safeDailyRewards
    val nextDailyStreakDay = (uiState.dailyStreakCount.coerceAtLeast(0) % liveDailyRewards.size) + 1
    val nextDailyRewardCoins = liveDailyRewards[nextDailyStreakDay - 1]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFE7F2FF), Color(0xFFF3F8FF), Color(0xFFECF4FF))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. CURVED BLUE GRADIENT HEADER
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Curved wave backdrop
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                    ) {
                        val w = size.width
                        val h = size.height
                        val wavePath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(w, h * 0.84f)
                            quadraticTo(w * 0.5f, h * 1.05f, 0f, h * 0.88f)
                            close()
                        }
                        drawPath(
                            path = wavePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF0052E0), Color(0xFF087BFF), Color(0xFF00A8FF))
                            )
                        )
                        // Subtle light wave accent along right side
                        val highlightWave = Path().apply {
                            moveTo(w * 0.42f, h * 0.96f)
                            quadraticTo(w * 0.72f, h * 0.72f, w, h * 0.62f)
                            lineTo(w, h * 0.84f)
                            quadraticTo(w * 0.68f, h * 1.02f, w * 0.42f, h * 0.96f)
                            close()
                        }
                        drawPath(path = highlightWave, color = Color.White.copy(alpha = 0.08f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Glossy circular logo + Title + Yellow Subtitle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            CircularAppLogoEmblem(
                                logoPreset = appSettings.appLogoPreset,
                                logoUrl = appSettings.appLogoUrl,
                                appName = displayTitle
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayTitle,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Play • Earn • Win",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD83B),
                                    maxLines = 1
                                )
                            }
                        }

                        // Right: Dark-blue coin wallet pill + Yellow (+) + White Bell with red badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(contentAlignment = Alignment.CenterStart) {
                                // Visual pill
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(start = 12.dp, end = 8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF0A398D).copy(alpha = 0.72f))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                                        .padding(start = 24.dp, end = 34.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .clickable(onClick = onOpenWallet)
                                            .testTag("start_coin_wallet_header"),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = uiState.coins.toString(),
                                            fontSize = 13.sp,
                                            lineHeight = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Coins",
                                            fontSize = 10.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFD83B),
                                            maxLines = 1
                                        )
                                    }
                                }
                                // Overlapping gold coin icon
                                GlossyGoldCoinIcon(
                                    size = 33.dp,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .clickable(onClick = onOpenWallet)
                                )
                                // Yellow (+) button with full 48.dp touch target without inflating pill height
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFFFFEB3B), Color(0xFFFFB300))
                                            )
                                        )
                                        .clickable(onClick = onOpenEarnCoins)
                                        .testTag("home_add_money_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add Coins",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // Crisp floating white Notification Bell
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clickable(onClick = onOpenNotifications)
                                    .testTag("home_notifications_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color.White,
                                    modifier = Modifier.size(27.dp)
                                )
                                if (uiState.unreadNotificationsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-1).dp, y = 2.dp)
                                            .size(17.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF2442)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (uiState.unreadNotificationsCount > 9) "9+" else uiState.unreadNotificationsCount.toString(),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // MAIN BODY (pulled up slightly to sit flush beneath the curved header wave)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .offset(y = (-8).dp)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 2. PLAYER PROFILE CARD
                    ReferenceProfileCard(
                        avatarPreset = uiState.avatarPreset,
                        avatarBase64 = uiState.avatarBase64,
                        photoUrl = uiState.userPhotoUrl,
                        displayName = uiState.userDisplayName,
                        badgeTitle = uiState.playerBadgeTitle,
                        playerLevel = uiState.bestLevel,
                        currentXp = uiState.currentXp,
                        requiredXp = uiState.requiredXpPerLevel,
                        progressFraction = uiState.xpProgressFraction,
                        onProfileClick = onOpenProfile,
                        onBadgeClick = onOpenSupportChat
                    )

                    // 3. UNIFIED 3-COLUMN PLAYER STATISTICS CARD
                    UnifiedStatsStripCard(
                        bestLevel = uiState.bestLevel,
                        bestCombo = uiState.bestCombo,
                        freeHints = uiState.freeHints
                    )

                    // Pending level reward chip (preserved functionality)
                    uiState.pendingRewardLevel?.let { pendingLevel ->
                        PendingRewardChip(
                            levelNumber = pendingLevel,
                            rewardCoins = GamePreferencesRepository.rewardAmountForLevel(pendingLevel),
                            onClick = onReopenPendingReward
                        )
                    }

                    // 4. MAIN GLOSSY PLAY GAME PILL BUTTON
                    GlossyPlayLevelButton(
                        level = uiState.level,
                        onClick = onStartGame
                    )

                    // 5. FOUR PASTEL-TINTED REWARD FEATURE CARDS (Single Row)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PastelRewardCard(
                            title = "Spin\nEarn",
                            countBadge = if (uiState.remainingSpinsToday > 0) "${uiState.remainingSpinsToday}" else null,
                            badgeColor = HomeDesignTokens.Green,
                            bgColors = listOf(Color.White, Color(0xFFE7FAF0)),
                            borderColor = Color(0xFFBEEFD5),
                            testTag = "start_spin_button",
                            onClick = onOpenSpinWheel,
                            modifier = Modifier.weight(1f),
                            iconContent = { GlossySpinWheelIcon(size = 34.dp) }
                        )
                        PastelRewardCard(
                            title = "Scratch\nCard",
                            countBadge = if (uiState.remainingScratchesToday > 0) "${uiState.remainingScratchesToday}" else null,
                            badgeColor = HomeDesignTokens.Purple,
                            bgColors = listOf(Color.White, Color(0xFFF3ECFF)),
                            borderColor = Color(0xFFE1D0FF),
                            testTag = "start_scratch_button",
                            onClick = onOpenScratchCard,
                            modifier = Modifier.weight(1f),
                            iconContent = { GlossyScratchTicketIcon(size = 36.dp) }
                        )
                        PastelRewardCard(
                            title = "Daily\nFree Coin",
                            countBadge = if (!uiState.isDailyRewardClaimedToday) "!" else null,
                            badgeColor = HomeDesignTokens.Orange,
                            bgColors = listOf(Color.White, Color(0xFFFFF2E5)),
                            borderColor = Color(0xFFFFD9B8),
                            testTag = "start_daily_reward_button",
                            onClick = onOpenDailyReward,
                            modifier = Modifier.weight(1f),
                            iconContent = { GlossyGiftBoxIcon(size = 34.dp) }
                        )
                        PastelRewardCard(
                            title = "Refer\n& Earn",
                            countBadge = null,
                            badgeColor = HomeDesignTokens.Pink,
                            bgColors = listOf(Color.White, Color(0xFFFFEDF4)),
                            borderColor = Color(0xFFFFC7DD),
                            testTag = "start_refer_earn_button",
                            onClick = onOpenReferral,
                            modifier = Modifier.weight(1f),
                            iconContent = { GlossyFriendsIcon(size = 34.dp) }
                        )
                    }

                    // 6. REFER & EARN PROMOTIONAL BANNER
                    ReferPromoBannerCard(
                        referralBonusCoins = appSettings.safeReferralBonusCoins,
                        onInviteClick = onOpenReferral
                    )

                    // 7. DAILY LOGIN BONUS CARD
                    DailyLoginBonusCard(
                        nextRewardCoins = nextDailyRewardCoins,
                        isClaimedToday = uiState.isDailyRewardClaimedToday,
                        isClaiming = uiState.isClaimingBonus,
                        dailyStreakCount = uiState.dailyStreakCount,
                        onClaimNow = {
                            if (uiState.isDailyRewardClaimedToday || !uiState.rewardsConfig.dailyRewardsEnabled) onOpenDailyReward()
                            else onClaimDailyQuick()
                        }
                    )

                    // 8 & 9. SIDE-BY-SIDE TOP PLAYERS LEADERBOARD + LATEST NEWS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TopPlayersLeaderboardCompactCard(
                            entries = uiState.leaderboardEntries,
                            currentUserId = uiState.userId,
                            isLoading = uiState.isLoadingLeaderboard,
                            onViewAll = onOpenLeaderboard,
                            modifier = Modifier
                                .weight(1.06f)
                                .fillMaxHeight()
                        )
                        LatestNewsCompactCard(
                            latestAnnouncement = uiState.announcements.firstOrNull(),
                            isLoading = uiState.isLoadingAnnouncements,
                            onReadNews = { doc -> onOpenNewsList(doc) },
                            onViewAll = { onOpenNewsList(null) },
                            modifier = Modifier
                                .weight(0.94f)
                                .fillMaxHeight()
                        )
                    }

                    // Live AdMob Native Ad (only shown when Admin Ads switch is ON)
                    NativeAdBannerCard(
                        nativeAd = nativeAd,
                        adsEnabled = uiState.adMobConfig.adsEnabled
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            // 10. FIXED 5-TAB BOTTOM NAVIGATION BAR
            PlazaBottomNavBar(
                selectedTab = HomeNavTab.HOME,
                onSelectTab = { tab ->
                    when (tab) {
                        HomeNavTab.HOME -> Unit
                        HomeNavTab.GAME -> onOpenLevels()
                        HomeNavTab.WALLET -> onOpenWallet()
                        HomeNavTab.REPORT -> onOpenHistory()
                        HomeNavTab.SETTING -> onOpenTheme()
                    }
                }
            )
        }
    }
}

@Composable
private fun ReferenceProfileCard(
    avatarPreset: String,
    avatarBase64: String,
    photoUrl: String,
    displayName: String,
    badgeTitle: String,
    playerLevel: Int,
    currentXp: Int,
    requiredXp: Int,
    progressFraction: Float,
    onProfileClick: () -> Unit,
    onBadgeClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp), spotColor = HomeDesignTokens.DarkNavy.copy(alpha = 0.12f))
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE3ECF8), RoundedCornerShape(20.dp))
            .clickable(onClick = onProfileClick)
            .testTag("home_profile_card")
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left side: avatar + name + blue pill badge with gold star
        Row(
            modifier = Modifier.weight(1.18f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatarBadge(
                avatarPreset = avatarPreset,
                avatarBase64 = avatarBase64,
                photoUrl = photoUrl,
                displayName = displayName,
                size = 58.dp,
                borderColor = Color(0xFFB3DCFF)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName.ifBlank { "Player" },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0E1B43),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF087BFF), Color(0xFF1CB5FF))
                            )
                        )
                        .clickable(onClick = onBadgeClick)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFE033),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = badgeTitle.substringBefore(" ").ifBlank { "Player" },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        // Thin vertical divider
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .width(1.dp)
                .height(50.dp)
                .background(Color(0xFFE2EBF6))
        )

        // Right side: Crown + Level + Progress bar + XP numbers
        Column(
            modifier = Modifier.weight(0.88f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlossyCrownIcon(size = 20.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Level $playerLevel",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0E1B43),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE2EAF5))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceAtLeast(0.06f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF087BFF), Color(0xFF00C2FF))
                            )
                        )
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$currentXp / $requiredXp",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E293B),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UnifiedStatsStripCard(
    bestLevel: Int,
    bestCombo: Int,
    freeHints: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = HomeDesignTokens.DarkNavy.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE3ECF8), RoundedCornerShape(18.dp))
            .padding(vertical = 11.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatColumn(
            value = "Level $bestLevel",
            label = "Best Level",
            modifier = Modifier.weight(1f),
            iconContent = { GlossyTrophyIcon(size = 34.dp) }
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(52.dp)
                .background(Color(0xFFE4ECF7))
        )
        StatColumn(
            value = "x$bestCombo",
            label = "Best Combo",
            modifier = Modifier.weight(1f),
            iconContent = { GlossyFireIcon(size = 34.dp) }
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(52.dp)
                .background(Color(0xFFE4ECF7))
        )
        StatColumn(
            value = freeHints.toString(),
            label = "Hint",
            modifier = Modifier.weight(1f),
            iconContent = { GlossyLightbulbIcon(size = 34.dp) }
        )
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        iconContent()
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF0E1B43),
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = HomeDesignTokens.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun GlossyPlayLevelButton(
    level: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "playBtnScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(12.dp, RoundedCornerShape(29.dp), spotColor = Color(0xFF087BFF).copy(alpha = 0.45f))
            .clip(RoundedCornerShape(29.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF00B7F5), Color(0xFF087BFF), Color(0xFF0061F2))
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("start_game_button"),
        contentAlignment = Alignment.Center
    ) {
        // Glossy top sheen highlight
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .height(22.dp)
                .align(Alignment.TopCenter)
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                    )
                )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Play Level $level",
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
                .size(28.dp)
        )
    }
}

@Composable
private fun PastelRewardCard(
    title: String,
    countBadge: String?,
    badgeColor: Color,
    bgColors: List<Color>,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(94.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = borderColor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(bgColors))
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        if (countBadge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countBadge,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            iconContent()
            Spacer(Modifier.height(5.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0E1B43),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CircularAppLogoEmblem(
    logoPreset: String,
    logoUrl: String,
    appName: String
) {
    var remoteBitmap by remember(logoUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(logoUrl) {
        val cleanUrl = logoUrl.trim()
        if (cleanUrl.startsWith("https://", ignoreCase = true)) {
            remoteBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
        } else {
            remoteBitmap = null
        }
    }

    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.25f))
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val loaded = remoteBitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            when (logoPreset.uppercase()) {
                AppSettingsDoc.LOGO_PRESET_GOLD_TROPHY -> Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = appName,
                    tint = HomeDesignTokens.Gold,
                    modifier = Modifier.size(30.dp)
                )
                AppSettingsDoc.LOGO_PRESET_ROYAL_BLUE -> Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = appName,
                    tint = HomeDesignTokens.PrimaryBlue,
                    modifier = Modifier.size(30.dp)
                )
                AppSettingsDoc.LOGO_PRESET_EMERALD_CROWN -> Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = appName,
                    tint = HomeDesignTokens.Green,
                    modifier = Modifier.size(30.dp)
                )
                else -> Image(
                    painter = painterResource(id = R.drawable.img_real_arrow_icon_1797229762208),
                    contentDescription = appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
