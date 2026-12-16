package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GOLD_LIGHT = Color(0xFFFFE57F)
private val GOLD_MAIN = Color(0xFFFFC107)
private val GOLD_DEEP = Color(0xFFD97706)
private val GOLD_BORDER = Color(0xFFF59E0B)
private val WALLET_CREAM_BG = Color(0xFFFFFBF0)
private val WALLET_TEXT_DARK = Color(0xFF1E293B)

/**
 * Animated shimmering golden coin vector drawn on Canvas (crisp at all densities).
 */
@Composable
fun AnimatedGoldenCoin(
    size: Dp = 28.dp,
    animateFloatBob: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "coinShimmer")
    val bobOffset by infinite.animateFloat(
        initialValue = if (animateFloatBob) -1.5f else 0f,
        targetValue = if (animateFloatBob) 1.5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coinBob"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coinScale"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = bobOffset
                scaleX = pulseScale
                scaleY = pulseScale
            }
    ) {
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer golden rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GOLD_LIGHT, GOLD_MAIN, GOLD_DEEP),
                center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                radius = r * 1.25f
            ),
            radius = r,
            center = center
        )
        // Crisp rim border
        drawCircle(
            color = GOLD_DEEP,
            radius = r - 1.dp.toPx(),
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )
        // Inner embossed ring
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = r * 0.72f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
        // Center diamond glint
        val glintR = r * 0.30f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x, center.y - glintR)
            lineTo(center.x + glintR * 0.72f, center.y)
            lineTo(center.x, center.y + glintR)
            lineTo(center.x - glintR * 0.72f, center.y)
            close()
        }
        drawPath(path = path, color = Color.White.copy(alpha = 0.9f))
    }
}

/**
 * Premium golden-and-white rounded COIN WALLET header pill with:
 * - Animated golden coin icon
 * - "COIN WALLET" label
 * - Animated live balance ("250 Coins")
 * - Small "+" button to open My Coin Wallet details screen
 */
@Composable
fun CoinWalletHeaderPill(
    balance: Int,
    onOpenWallet: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "coin_wallet_header"
) {
    val animatedBalance by animateIntAsState(
        targetValue = balance.coerceAtLeast(0),
        animationSpec = tween(durationMillis = 480),
        label = "walletBalanceCount"
    )

    Row(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(24.dp), spotColor = GOLD_DEEP.copy(alpha = 0.28f))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color.White, WALLET_CREAM_BG)
                )
            )
            .border(
                width = 1.8.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(GOLD_MAIN, GOLD_BORDER)
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag(testTag)
            .clickable(onClick = onOpenWallet)
            .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedGoldenCoin(size = 28.dp)

        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = "COIN WALLET",
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                color = GOLD_DEEP
            )
            Text(
                text = "$animatedBalance Coins",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = WALLET_TEXT_DARK,
                maxLines = 1
            )
        }

        // Small golden "+" circle button
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(GOLD_MAIN, GOLD_BORDER)
                    )
                )
                .border(1.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Open My Coin Wallet",
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/**
 * Compact banner pill displayed when the player closed a Level Completed reward dialog
 * without claiming yet, letting them reopen and claim their earned reward anytime.
 */
@Composable
fun PendingRewardChip(
    levelNumber: Int,
    rewardCoins: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF0D74E7), Color(0xFF1D9BF0))
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            .testTag("reopen_pending_reward_button")
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CardGiftcard,
            contentDescription = null,
            tint = GOLD_LIGHT,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Claim Level $levelNumber Reward (+$rewardCoins Coins)",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
