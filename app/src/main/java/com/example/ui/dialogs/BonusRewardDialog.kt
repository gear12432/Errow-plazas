package com.example.ui.dialogs

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.BonusRewardDialogState
import com.example.game.BonusRewardSource
import com.example.ui.components.AnimatedGoldenCoin
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BonusRewardDialog(
    state: BonusRewardDialogState,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val popupScale = remember { Animatable(0.80f) }
    val coinPop = remember { Animatable(0.55f) }

    LaunchedEffect(state.source, state.coins, state.claimId) {
        popupScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    LaunchedEffect(state.source, state.coins, state.claimId) {
        coinPop.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    val infinite = rememberInfiniteTransition(label = "bonusRewardDialogAnim")
    val confettiPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bonusConfetti"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bonusGlow"
    )

    val accentColors = when (state.source) {
        BonusRewardSource.SPIN -> Color(0xFF0E74E7) to Color(0xFF0284C7)
        BonusRewardSource.SCRATCH -> Color(0xFFD97706) to Color(0xFFF59E0B)
        BonusRewardSource.DAILY_REWARD -> Color(0xFF16A34A) to Color(0xFF10B981)
    }
    val sourceIcon = when (state.source) {
        BonusRewardSource.SPIN -> Icons.Rounded.Casino
        BonusRewardSource.SCRATCH -> Icons.Rounded.AutoAwesome
        BonusRewardSource.DAILY_REWARD -> Icons.Rounded.CalendarMonth
    }
    val canDismiss = !state.isClaiming && (state.isClaimed || state.errorMessage != null)

    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .graphicsLayer {
                        scaleX = popupScale.value
                        scaleY = popupScale.value
                    }
                    .shadow(20.dp, RoundedCornerShape(30.dp), spotColor = Color(0xFF0F172A).copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White)
                    .border(2.dp, Color(0xFFFDE68A), RoundedCornerShape(30.dp))
                    .testTag("bonus_reward_dialog")
            ) {
                // Subtle golden confetti dots inside top portion of dialog
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                ) {
                    val palette = listOf(
                        Color(0xFFF59E0B),
                        Color(0xFF0E74E7),
                        Color(0xFF10B981),
                        Color(0xFFEC4899),
                        Color(0xFF8B5CF6)
                    )
                    for (i in 0 until 18) {
                        val angle = (i * 20.0 + confettiPhase * 360.0) * Math.PI / 180.0
                        val rx = (size.width * 0.42f) * (0.45f + (i % 3) * 0.25f)
                        val ry = (size.height * 0.42f) * (0.45f + ((i + 1) % 3) * 0.22f)
                        val cx = size.width / 2f + (cos(angle) * rx).toFloat()
                        val cy = size.height * 0.56f + (sin(angle) * ry).toFloat()
                        drawCircle(
                            color = palette[i % palette.size].copy(alpha = 0.55f),
                            radius = if (i % 2 == 0) 4.dp.toPx() else 3.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }
                }

                if (canDismiss) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .testTag("bonus_dialog_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF64748B)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Source Badge Pill
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(accentColors.first, accentColors.second)))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = sourceIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = state.source.badgeLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Golden Halo + Animated Coin Icon
                    Box(
                        modifier = Modifier.size(106.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(98.dp)
                                .graphicsLayer {
                                    scaleX = glowPulse
                                    scaleY = glowPulse
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            Color(0xFFFDE047).copy(alpha = 0.65f),
                                            Color(0xFFF59E0B).copy(alpha = 0.22f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = coinPop.value
                                scaleY = coinPop.value
                            }
                        ) {
                            AnimatedGoldenCoin(size = 78.dp)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Congratulations Title
                    Text(
                        text = "Congratulations!",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    // Coin Value Highlight Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7))
                                )
                            )
                            .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(20.dp))
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedGoldenCoin(size = 34.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "+${state.coins} Coins",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF92400E)
                        )
                    }

                    if (state.errorMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDC2626),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEE2E2))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Claim Button
                    Button(
                        onClick = onClaim,
                        enabled = !state.isClaiming,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            disabledContainerColor = Color.Transparent
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(
                                    if (state.isClaiming) {
                                        listOf(Color(0xFF94A3B8), Color(0xFF64748B))
                                    } else {
                                        listOf(Color(0xFFF59E0B), Color(0xFFEA580C))
                                    }
                                )
                            )
                            .testTag("bonus_dialog_claim_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (state.isClaiming) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Claiming Coins...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Redeem,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Claim",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
