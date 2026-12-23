package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.SafeAdMobBannerDock
import com.example.data.GamePreferencesRepository
import com.example.game.ErrowGameUiState
import com.example.game.ErrowGameViewModel
import com.example.ui.components.CoinWalletHeaderPill
import com.example.ui.components.PendingRewardChip
import com.example.ui.components.SnakeArrowMazeBoard
import com.example.ui.theme.LocalPlazaPalette
import com.example.ui.theme.PlazaColorPalette

@Composable
fun GamePlayScreen(
    uiState: ErrowGameUiState,
    onArrowTap: (Long) -> Unit,
    onRetry: () -> Unit,
    onHint: () -> Unit,
    onToggleGridGuides: () -> Unit,
    onOpenSettingsTheme: () -> Unit,
    onOpenWallet: () -> Unit,
    onReopenPendingReward: () -> Unit,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onReturnHome() }

    val palette = LocalPlazaPalette.current
    val remainingArrows = uiState.remainingArrowsInLevel
    val pendingLevel = if (!uiState.showRewardDialog) {
        uiState.pendingRewardLevel
            ?: uiState.rewardSummary?.takeIf { !it.isRewardClaimed }?.levelNumber
    } else {
        null
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Uploaded Desert Canyon Background Image — shown ONLY on the Game Screen
        Image(
            painter = painterResource(id = R.drawable.img_game_canyon_bg),
            contentDescription = stringResource(R.string.cd_game_background),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row: Premium Coin Wallet pill (always reflects live saved wallet balance)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CoinWalletHeaderPill(
                    balance = uiState.coins,
                    onOpenWallet = onOpenWallet,
                    testTag = "game_coin_wallet_header"
                )

                // Compact Level Badge showing current level number
                Box(
                    modifier = Modifier
                        .shadow(4.dp, RoundedCornerShape(20.dp), spotColor = Color.Black.copy(alpha = 0.14f))
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.surfaceCard.copy(alpha = 0.92f))
                        .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.totalLayers > 1) {
                            "LVL ${uiState.level} • W${uiState.currentLayer}/${uiState.totalLayers}"
                        } else {
                            "LVL ${uiState.level}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primaryBlue,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Single-Line Top Control Bar (all gameplay actions in one clean row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .widthIn(max = 600.dp)
                    .shadow(8.dp, RoundedCornerShape(28.dp), spotColor = Color.Black.copy(alpha = 0.18f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.surfaceCard.copy(alpha = 0.92f))
                    .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back button
                TopBarCircleButton(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_home_button),
                    isActive = false,
                    badgeText = null,
                    palette = palette,
                    testTag = "hud_home_button",
                    onClick = onReturnHome
                )

                // Compact remaining arrow icon+number pill & 3 Red Hearts
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.pillSurface)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NearMe,
                            contentDescription = null,
                            tint = palette.arrowStroke,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = remainingArrows.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onBackground,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(uiState.maxLives) { index ->
                            val alive = index < uiState.lives
                            val heartScale by animateFloatAsState(
                                targetValue = if (alive) 1f else 0.75f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "heart_$index"
                            )
                            Icon(
                                imageVector = if (alive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (alive) palette.heartRed else palette.heartEmpty,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale
                                        scaleY = heartScale
                                    }
                            )
                        }
                    }
                }

                // All gameplay buttons in the same single top line: Hint, # Grid, Retry, Settings/Theme
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TopBarCircleButton(
                        icon = Icons.Outlined.Lightbulb,
                        contentDescription = stringResource(R.string.cd_hint_button),
                        isActive = uiState.hintArrowId != null,
                        badgeText = if (uiState.freeHints > 0) {
                            uiState.freeHints.toString()
                        } else {
                            "${ErrowGameViewModel.HINT_COST}"
                        },
                        palette = palette,
                        testTag = "game_hint_button",
                        onClick = onHint
                    )

                    TopBarCircleButton(
                        icon = Icons.Rounded.Tag,
                        contentDescription = "Toggle grid guides",
                        isActive = uiState.showGridGuides,
                        badgeText = null,
                        palette = palette,
                        testTag = "game_grid_button",
                        onClick = onToggleGridGuides
                    )

                    TopBarCircleButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_retry_button),
                        isActive = false,
                        badgeText = null,
                        palette = palette,
                        testTag = "game_retry_button",
                        onClick = onRetry
                    )

                    TopBarCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_theme_button),
                        isActive = false,
                        badgeText = null,
                        palette = palette,
                        testTag = "game_theme_button",
                        onClick = onOpenSettingsTheme
                    )
                }
            }

            // Reopen Pending Reward Chip (shown if player closed Level Completed popup without claiming)
            if (pendingLevel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                PendingRewardChip(
                    levelNumber = pendingLevel,
                    rewardCoins = GamePreferencesRepository.rewardAmountForLevel(pendingLevel),
                    onClick = onReopenPendingReward
                )
            }

            // Optional transient notice banner (e.g., low coins for hint)
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.bannerNotice != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    uiState.bannerNotice?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primaryBlue,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.surfaceCard.copy(alpha = 0.94f))
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Center Stage: Compact Zoomable Dynamic-Shape Arrow Board (clipped safely above the bottom ad buffer)
            SnakeArrowMazeBoard(
                rows = uiState.rows,
                cols = uiState.cols,
                shape = uiState.shape,
                maskCells = uiState.maskCells,
                arrows = uiState.arrows,
                layerGenerationId = uiState.layerGenerationId,
                showGridGuides = uiState.showGridGuides,
                hintArrowId = uiState.hintArrowId,
                blockedPulse = uiState.blockedPulse,
                floatingCoins = uiState.floatingCoins,
                onArrowTap = onArrowTap,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            // Generous non-interactive safety gap between gameplay area and bottom AdMob banner
            // so accidental ad taps cannot happen during gameplay
            Spacer(modifier = Modifier.height(22.dp))

            // Full-Width Offline-Safe AdMob Banner Dock (auto-reloads when internet returns; hides immediately if Admin disables ads)
            SafeAdMobBannerDock(adMobConfig = uiState.adMobConfig)
        }
    }
}

@Composable
private fun TopBarCircleButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    badgeText: String?,
    palette: PlazaColorPalette,
    testTag: String,
    onClick: () -> Unit
) {
    Box(contentAlignment = Alignment.TopEnd) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isActive) palette.primaryBlue.copy(alpha = 0.14f) else palette.pillSurface)
                .border(
                    width = if (isActive) 1.8.dp else 1.dp,
                    color = if (isActive) palette.primaryBlue else palette.pillBorder,
                    shape = CircleShape
                )
                .testTag(testTag)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.primaryBlue,
                modifier = Modifier.size(21.dp)
            )
        }

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(palette.primaryBlue)
                    .border(1.5.dp, palette.surfaceCard, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    color = palette.onPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
