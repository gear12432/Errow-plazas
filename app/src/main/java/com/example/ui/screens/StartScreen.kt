package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import com.example.ads.NativeAdBannerCard
import com.google.android.gms.ads.nativead.NativeAd
import com.example.R
import com.example.data.GamePreferencesRepository
import com.example.firebase.AppSettingsDoc
import com.example.game.ErrowGameUiState
import com.example.ui.components.CoinWalletHeaderPill
import com.example.ui.components.PendingRewardChip
import com.example.ui.theme.LocalPlazaPalette
import com.example.ui.theme.PlazaColorPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun StartScreen(
    uiState: ErrowGameUiState,
    nativeAd: NativeAd?,
    onStartGame: () -> Unit,
    onRetryFresh: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenReferral: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenSpinWheel: () -> Unit,
    onOpenScratchCard: () -> Unit,
    onOpenDailyReward: () -> Unit,
    onReopenPendingReward: () -> Unit,
    onToggleSound: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlazaPalette.current
    val infinite = rememberInfiniteTransition(label = "startPulse")
    val ctaScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.028f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ctaScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 540.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Top bar: Interactive Coin Wallet pill & Sound toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoinWalletHeaderPill(
                    balance = uiState.coins,
                    onOpenWallet = onOpenWallet,
                    testTag = "start_coin_wallet_header"
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val unreadCount = uiState.supportChat?.unreadByUser ?: 0L
                    Box {
                        IconButton(
                            onClick = onOpenSupportChat,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.pillSurface)
                                .border(1.2.dp, palette.pillBorder, CircleShape)
                                .testTag("start_support_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = "Contact Us Chat",
                                tint = palette.primaryBlue
                            )
                        }
                        if (unreadCount > 0L) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadCount > 9L) "9+" else unreadCount.toString(),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.pillSurface)
                            .border(1.2.dp, palette.pillBorder, CircleShape)
                            .testTag("start_sound_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.soundEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (uiState.soundEnabled) palette.primaryBlue else palette.onSurfaceMuted
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.pillSurface)
                            .border(1.2.dp, palette.pillBorder, CircleShape)
                            .testTag("start_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = palette.onSurfaceMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Iconic App Emblem Card (synced with Admin App Settings Logo Preset or HTTPS URL)
            val appSettings = uiState.appSettings
            val liveAppName = appSettings.appName.trim().ifBlank { stringResource(R.string.app_name) }
            DynamicAppLogoCard(
                logoPreset = appSettings.appLogoPreset,
                logoUrl = appSettings.appLogoUrl,
                appName = liveAppName,
                palette = palette
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = liveAppName,
                style = MaterialTheme.typography.displayLarge,
                color = palette.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap Away Arrows • Clear Every Layer",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.onSurfaceMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Clean Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    icon = Icons.Rounded.EmojiEvents,
                    tint = palette.primaryBlue,
                    value = "LVL ${uiState.bestLevel}",
                    label = stringResource(R.string.label_best_level),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    icon = Icons.Rounded.LocalFireDepartment,
                    tint = palette.heartRed,
                    value = "x${uiState.bestCombo}",
                    label = stringResource(R.string.label_streak),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    icon = Icons.Outlined.Lightbulb,
                    tint = palette.coinGold,
                    value = "${uiState.freeHints}",
                    label = stringResource(R.string.btn_hint),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }

            uiState.pendingRewardLevel?.let { pendingLevel ->
                Spacer(modifier = Modifier.height(16.dp))
                PendingRewardChip(
                    levelNumber = pendingLevel,
                    rewardCoins = GamePreferencesRepository.rewardAmountForLevel(pendingLevel),
                    onClick = onReopenPendingReward
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Electric Blue Start / Play Level Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .graphicsLayer {
                        scaleX = ctaScale
                        scaleY = ctaScale
                    }
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(31.dp),
                        ambientColor = palette.primaryBlue.copy(alpha = 0.45f)
                    )
                    .clip(RoundedCornerShape(31.dp))
                    .background(palette.primaryBlue)
                    .testTag("start_game_button")
                    .clickable(onClick = onStartGame),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.level > 1) {
                            stringResource(R.string.btn_continue_level, uiState.level)
                        } else {
                            stringResource(R.string.btn_start_game)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Prominent First-Start Retry & Theme Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryPillButton(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(R.string.btn_retry),
                    palette = palette,
                    testTag = "start_retry_button",
                    onClick = onRetryFresh,
                    modifier = Modifier.weight(1f)
                )
                SecondaryPillButton(
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.btn_theme),
                    palette = palette,
                    testTag = "start_theme_button",
                    onClick = onOpenTheme,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Refer & Earn +200 Coins Banner Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(20.dp), spotColor = Color(0xFFF59E0B).copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFF8E1), Color(0xFFFFE082))
                        )
                    )
                    .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(20.dp))
                    .testTag("start_refer_earn_button")
                    .clickable(onClick = onOpenReferral)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = "Refer and Earn",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Refer & Earn",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E293B)
                        )
                        Text(
                            text = "Invite friends & get +${uiState.appSettings.safeReferralBonusCoins} Bonus Coins",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB45309)
                        )
                    }
                }
                Text(
                    text = "+${uiState.appSettings.safeReferralBonusCoins}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF16A34A))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Active Theme Preview Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.pillSurface)
                    .border(1.2.dp, palette.pillBorder, RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenTheme)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = palette.option.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = palette.option.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(palette.bgColor, palette.arrowStroke, palette.primaryBlue, palette.heartRed).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.2.dp, palette.pillBorder, CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live AdMob Native Ad (only shown when Admin Ads switch is ON)
            NativeAdBannerCard(
                nativeAd = nativeAd,
                adsEnabled = uiState.adMobConfig.adsEnabled
            )

            Spacer(modifier = Modifier.height(10.dp))
            }

            // Bottom Single-Line 3-Button Bar: Spin, Scratch Card, Daily Reward
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceCard.copy(alpha = 0.96f))
                    .border(1.dp, palette.pillBorder)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("start_bottom_reward_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomRewardActionButton(
                    icon = Icons.Rounded.Casino,
                    label = "Spin",
                    accentColor = Color(0xFF0E74E7),
                    badgeDot = uiState.remainingSpinsToday > 0,
                    testTag = "start_spin_button",
                    onClick = onOpenSpinWheel,
                    modifier = Modifier.weight(1f)
                )
                BottomRewardActionButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Scratch Card",
                    accentColor = Color(0xFFD97706),
                    badgeDot = uiState.remainingScratchesToday > 0,
                    testTag = "start_scratch_button",
                    onClick = onOpenScratchCard,
                    modifier = Modifier.weight(1f)
                )
                BottomRewardActionButton(
                    icon = Icons.Rounded.Redeem,
                    label = "Daily Reward",
                    accentColor = Color(0xFF16A34A),
                    badgeDot = !uiState.isDailyRewardClaimedToday,
                    testTag = "start_daily_reward_button",
                    onClick = onOpenDailyReward,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomRewardActionButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    badgeDot: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlazaPalette.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accentColor.copy(alpha = 0.12f))
            .border(1.2.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

@Composable
fun CoinPill(
    coins: Int,
    palette: PlazaColorPalette,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(palette.pillSurface)
            .border(1.4.dp, palette.coinGold.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = stringResource(R.string.label_coins),
            tint = palette.coinGold,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = coins.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.onBackground
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    palette: PlazaColorPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.pillSurface)
            .border(1.2.dp, palette.pillBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.onBackground,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SecondaryPillButton(
    icon: ImageVector,
    label: String,
    palette: PlazaColorPalette,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(54.dp)
            .shadow(4.dp, RoundedCornerShape(27.dp), spotColor = Color.Black.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(27.dp))
            .background(palette.surfaceCard)
            .border(1.5.dp, palette.primaryBlue.copy(alpha = 0.45f), RoundedCornerShape(27.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = palette.primaryBlue,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.onBackground
        )
    }
}

@Composable
private fun DynamicAppLogoCard(
    logoPreset: String,
    logoUrl: String,
    appName: String,
    palette: PlazaColorPalette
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
            .size(184.dp)
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(40.dp),
                ambientColor = palette.primaryBlue.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            )
            .clip(RoundedCornerShape(40.dp))
            .background(Color.White)
            .border(2.dp, palette.pillBorder, RoundedCornerShape(40.dp)),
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
                AppSettingsDoc.LOGO_PRESET_GOLD_TROPHY -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFFFF3C4), Color(0xFFF59E0B), Color(0xFFB45309))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = appName,
                            tint = Color.White,
                            modifier = Modifier.size(92.dp)
                        )
                    }
                }

                AppSettingsDoc.LOGO_PRESET_ROYAL_BLUE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF38BDF8), Color(0xFF0E74E7), Color(0xFF1E3A8A))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = appName,
                            tint = Color.White,
                            modifier = Modifier.size(92.dp)
                        )
                    }
                }

                AppSettingsDoc.LOGO_PRESET_EMERALD_CROWN -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF064E3B))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = appName,
                            tint = Color.White,
                            modifier = Modifier.size(92.dp)
                        )
                    }
                }

                else -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_real_arrow_icon_1797229762208),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

