package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HomeDesignTokens

@Composable
fun EarnCoinsScreen(
    coinBalance: Int,
    coinsPerRupee: Int,
    currentLevel: Int,
    remainingSpins: Int,
    remainingScratches: Int,
    dailyClaimed: Boolean,
    referralBonusCoins: Int,
    onPlayGame: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenSpin: () -> Unit,
    onOpenScratch: () -> Unit,
    onOpenReferral: () -> Unit,
    onOpenWallet: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val safeRate = coinsPerRupee.coerceAtLeast(1)
    val approxRupees = coinBalance / safeRate

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomeDesignTokens.LightBackground)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(HomeDesignTokens.PrimaryBlue, HomeDesignTokens.SecondaryBlue)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("earn_coins_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column {
                    Text(
                        text = "Add & Earn Coins",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Earn real verified coins inside Errow Plaza",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Balance Summary Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(HomeDesignTokens.DarkNavy, HomeDesignTokens.PrimaryBlue)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Current Coin Wallet Balance",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.82f),
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = HomeDesignTokens.Gold,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = coinBalance.toString(),
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "Rate: $safeRate coins = ₹1 • Est. value: ₹$approxRupees",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onOpenWallet,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("earn_open_wallet_button")
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = HomeDesignTokens.PrimaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Open Wallet & Withdraw",
                            color = HomeDesignTokens.PrimaryBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Text(
                text = "Instant Ways to Earn Coins",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDesignTokens.DarkNavy,
                modifier = Modifier.padding(top = 4.dp)
            )

            EarnOptionRow(
                icon = Icons.Rounded.SportsEsports,
                accent = HomeDesignTokens.PrimaryBlue,
                title = "Play Level $currentLevel",
                subtitle = "Clear puzzle arrows and claim real level rewards",
                badge = "PLAY",
                onClick = onPlayGame
            )
            EarnOptionRow(
                icon = Icons.Rounded.CardGiftcard,
                accent = HomeDesignTokens.Orange,
                title = "Daily Login Bonus",
                subtitle = if (dailyClaimed) "Already claimed today • Come back tomorrow" else "Claim your free daily streak coins now",
                badge = if (dailyClaimed) "DONE" else "CLAIM",
                onClick = onOpenDaily
            )
            EarnOptionRow(
                icon = Icons.Rounded.Casino,
                accent = HomeDesignTokens.Green,
                title = "Spin & Earn",
                subtitle = "$remainingSpins free spin(s) remaining today",
                badge = if (remainingSpins > 0) "$remainingSpins LEFT" else "DONE",
                onClick = onOpenSpin
            )
            EarnOptionRow(
                icon = Icons.Rounded.AutoAwesome,
                accent = HomeDesignTokens.Purple,
                title = "Scratch Card",
                subtitle = "$remainingScratches scratch card(s) remaining today",
                badge = if (remainingScratches > 0) "$remainingScratches LEFT" else "DONE",
                onClick = onOpenScratch
            )
            EarnOptionRow(
                icon = Icons.Rounded.GroupAdd,
                accent = HomeDesignTokens.Pink,
                title = "Refer & Earn Friends",
                subtitle = "Get +$referralBonusCoins bonus coins per verified referral",
                badge = "+$referralBonusCoins",
                onClick = onOpenReferral
            )
        }
    }
}

@Composable
private fun EarnOptionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, HomeDesignTokens.CardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = HomeDesignTokens.DarkNavy
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = HomeDesignTokens.TextMuted
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = badge,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = null,
            tint = HomeDesignTokens.TextMuted,
            modifier = Modifier.size(14.dp)
        )
    }
}
