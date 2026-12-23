package com.example.ui.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.ErrowGameViewModel
import com.example.game.LevelRewardSummary
import com.example.game.MazeShape
import com.example.ui.theme.LocalPlazaPalette
import com.example.ui.theme.PlazaColorPalette
import com.example.ui.theme.PlazaThemeOption
import com.example.ui.theme.paletteFor
import kotlinx.coroutines.launch

private val VICTORY_BLUE_TOP = Color(0xFF289BFF)
private val VICTORY_BLUE_BOTTOM = Color(0xFF0E6CE6)
private val VICTORY_RIBBON_DARK = Color(0xFF0A4FB3)
private val REWARD_LIGHT_BLUE_BG = Color(0xFFEAF4FF)
private val REWARD_LIGHT_BLUE_BORDER = Color(0xFFBFDBFE)
private val CLAIM_GOLD_TOP = Color(0xFFFFCA28)
private val CLAIM_GOLD_BOTTOM = Color(0xFFF59E0B)
private val CLAIMED_GREEN = Color(0xFF16A34A)
private val TROPHY_GOLD_LIGHT = Color(0xFFFFE57F)
private val TROPHY_GOLD_MAIN = Color(0xFFFFB300)
private val TROPHY_GOLD_DEEP = Color(0xFFD97706)

/**
 * Professional Level Completed Reward Popup Dialog:
 * - Large white rounded popup with top-right Close (X) button
 * - Golden Trophy + Golden Laurel Wreath + Celebration Confetti
 * - Premium Blue Victory Banner ("LEVEL COMPLETED!")
 * - "Congratulations!" + "You have successfully completed this level!"
 * - Light-blue Reward Container with floating Golden Coin Stack & exact "+X Coins"
 * - Primary button: CLAIM REWARD -> REWARD CLAIMED (duplicate-protected)
 * - Secondary button: NEXT LEVEL (enabled once reward is claimed)
 */
@Composable
fun LevelCompletedDialog(
    summary: LevelRewardSummary,
    onClaimReward: () -> Unit,
    onNextLevel: () -> Unit,
    onClose: () -> Unit
) {
    val popupScale = remember { Animatable(0.82f) }
    val trophyScale = remember { Animatable(0.4f) }
    val creditFloatY = remember { Animatable(0f) }
    val creditFloatAlpha = remember { Animatable(0f) }

    LaunchedEffect(summary.levelNumber) {
        launch {
            popupScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        trophyScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    // Coin credit floating celebration burst whenever user clicks CLAIM REWARD
    LaunchedEffect(summary.justCreditedNonce) {
        if (summary.justCreditedNonce > 0L) {
            creditFloatY.snapTo(8f)
            creditFloatAlpha.snapTo(1f)
            launch { creditFloatY.animateTo(-42f, tween(950)) }
            creditFloatAlpha.animateTo(0f, tween(950))
        }
    }

    val infinite = rememberInfiniteTransition(label = "rewardDialogAnim")
    val confettiPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti"
    )
    val coinFloat by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coinStackFloat"
    )

    val nextLevelNum = summary.levelNumber + 1
    val nextShape = MazeShape.forLevel(nextLevelNum)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x880B1220))
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .graphicsLayer {
                        scaleX = popupScale.value
                        scaleY = popupScale.value
                    }
                    .shadow(24.dp, RoundedCornerShape(30.dp), spotColor = Color.Black.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White)
                    .border(2.dp, Color(0xFFE2E8F0), RoundedCornerShape(30.dp))
            ) {
                // Subtle colorful celebration confetti particles in upper card area
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                ) {
                    val colors = listOf(
                        Color(0xFFFFD43B),
                        Color(0xFFFF6B9D),
                        Color(0xFF38BDF8),
                        Color(0xFF34D399),
                        Color(0xFFA78BFA),
                        Color(0xFFFB923C)
                    )
                    for (i in 0 until 24) {
                        val x = ((i * 71f + 23f) % size.width)
                        val y = (((confettiPhase + i * 0.11f) % 1f) * size.height)
                        val rot = (i * 39f + confettiPhase * 200f) % 360f
                        rotate(rot, Offset(x, y)) {
                            if (i % 3 == 0) {
                                drawCircle(
                                    color = colors[i % colors.size].copy(alpha = 0.72f),
                                    radius = 4.2f,
                                    center = Offset(x, y)
                                )
                            } else {
                                drawRoundRect(
                                    color = colors[i % colors.size].copy(alpha = 0.72f),
                                    topLeft = Offset(x - 4f, y - 7f),
                                    size = Size(8f, 14f),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }
                    }
                }

                // Close button (X) at top-right — closes without crediting & saves pending reward
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                        .testTag("reward_dialog_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close reward dialog",
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Golden Trophy + Golden Laurel Wreath Illustration
                    TrophyAndLaurelIllustration(
                        modifier = Modifier
                            .size(width = 186.dp, height = 104.dp)
                            .graphicsLayer {
                                scaleX = trophyScale.value
                                scaleY = trophyScale.value
                            }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Premium Blue Victory Ribbon Banner ("LEVEL COMPLETED!")
                    VictoryBlueRibbonBanner(
                        title = "LEVEL COMPLETED!",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Congratulations!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "You have successfully completed this level!",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF475569),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Level ${summary.levelNumber} • ${summary.arrowsCleared} Arrows Cleared • ${summary.shape.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF334155),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Next: Level $nextLevelNum • ${summary.nextLevelArrows} Arrows (${nextShape.displayName})",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF1D4ED8),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Light-Blue Reward Container with Golden Coin Stack
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(REWARD_LIGHT_BLUE_BG)
                                .border(1.8.dp, REWARD_LIGHT_BLUE_BORDER, RoundedCornerShape(20.dp))
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GoldenCoinStackIllustration(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .graphicsLayer { translationY = coinFloat }
                                )
                                Column {
                                    Text(
                                        text = "Reward",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF1D4ED8),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "+${summary.rewardCoins} Coins",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = summary.isRewardClaimed,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Reward credited",
                                    tint = CLAIMED_GREEN,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        // Rising "+X Coins Credited!" burst animation
                        if (creditFloatAlpha.value > 0.02f) {
                            Text(
                                text = "+${summary.rewardCoins} Coins Credited!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = CLAIMED_GREEN,
                                modifier = Modifier
                                    .offset(y = creditFloatY.value.dp)
                                    .graphicsLayer { alpha = creditFloatAlpha.value }
                                    .clip(CircleShape)
                                    .background(Color(0xFFDCFCE7))
                                    .border(1.2.dp, CLAIMED_GREEN, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Primary Button: CLAIM REWARD -> REWARD CLAIMED
                    val isClaimed = summary.isRewardClaimed
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .shadow(
                                elevation = if (isClaimed) 2.dp else 10.dp,
                                shape = RoundedCornerShape(18.dp),
                                spotColor = if (isClaimed) CLAIMED_GREEN else CLAIM_GOLD_BOTTOM
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isClaimed) {
                                    Brush.horizontalGradient(listOf(CLAIMED_GREEN, Color(0xFF15803D)))
                                } else {
                                    Brush.horizontalGradient(listOf(CLAIM_GOLD_TOP, CLAIM_GOLD_BOTTOM))
                                }
                            )
                            .testTag(if (isClaimed) "reward_claimed_button" else "claim_reward_button")
                            .clickable(enabled = !isClaimed && !summary.isClaiming, onClick = onClaimReward),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isClaimed) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isClaimed) "REWARD CLAIMED" else "CLAIM REWARD",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                color = if (isClaimed) Color.White else Color(0xFF1E1300)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Secondary Button: CONTINUE (always enabled so player can smoothly unlock & play the next level)
                    Button(
                        onClick = onNextLevel,
                        enabled = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("win_next_level_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VICTORY_BLUE_BOTTOM,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "CONTINUE  •  LVL $nextLevelNum (${summary.nextLevelArrows} Arrows)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryBlueRibbonBanner(
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.height(52.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tailW = w * 0.11f
            val bodyInset = w * 0.07f

            // Left ribbon tail
            val leftTail = Path().apply {
                moveTo(0f, h * 0.24f)
                lineTo(bodyInset + tailW * 0.5f, h * 0.24f)
                lineTo(bodyInset + tailW * 0.5f, h * 0.94f)
                lineTo(0f, h * 0.94f)
                lineTo(tailW * 0.48f, h * 0.59f)
                close()
            }
            drawPath(leftTail, color = VICTORY_RIBBON_DARK)

            // Right ribbon tail
            val rightTail = Path().apply {
                moveTo(w, h * 0.24f)
                lineTo(w - bodyInset - tailW * 0.5f, h * 0.24f)
                lineTo(w - bodyInset - tailW * 0.5f, h * 0.94f)
                lineTo(w, h * 0.94f)
                lineTo(w - tailW * 0.48f, h * 0.59f)
                close()
            }
            drawPath(rightTail, color = VICTORY_RIBBON_DARK)

            // Main glossy blue ribbon body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(VICTORY_BLUE_TOP, VICTORY_BLUE_BOTTOM)
                ),
                topLeft = Offset(bodyInset, h * 0.06f),
                size = Size(w - bodyInset * 2f, h * 0.78f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            // Top subtle highlight sheen
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(bodyInset + 6.dp.toPx(), h * 0.10f),
                size = Size(w - bodyInset * 2f - 12.dp.toPx(), h * 0.24f),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
        }

        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

@Composable
private fun TrophyAndLaurelIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val h = size.height

        // Left & Right Golden Laurel Wreath leaves
        val leafCount = 5
        for (side in listOf(-1f, 1f)) {
            for (i in 0 until leafCount) {
                val frac = i.toFloat() / (leafCount - 1)
                val angleDeg = side * (24f + frac * 54f)
                val arcX = cx + side * (size.width * 0.22f + kotlin.math.sin(frac * Math.PI).toFloat() * size.width * 0.13f)
                val arcY = h * (0.82f - frac * 0.62f)
                rotate(degrees = angleDeg, pivot = Offset(arcX, arcY)) {
                    drawOval(
                        brush = Brush.linearGradient(
                            colors = listOf(TROPHY_GOLD_LIGHT, TROPHY_GOLD_MAIN)
                        ),
                        topLeft = Offset(arcX - 11.dp.toPx(), arcY - 4.8.dp.toPx()),
                        size = Size(22.dp.toPx(), 9.6.dp.toPx())
                    )
                }
            }
        }

        // Trophy handles (left & right curved loops)
        val cupTop = h * 0.12f
        val cupW = size.width * 0.26f
        val cupH = h * 0.48f
        val handleStroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)

        drawArc(
            color = TROPHY_GOLD_MAIN,
            startAngle = 95f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(cx - cupW / 2f - 14.dp.toPx(), cupTop + 6.dp.toPx()),
            size = Size(22.dp.toPx(), 26.dp.toPx()),
            style = handleStroke
        )
        drawArc(
            color = TROPHY_GOLD_MAIN,
            startAngle = -90f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(cx + cupW / 2f - 8.dp.toPx(), cupTop + 6.dp.toPx()),
            size = Size(22.dp.toPx(), 26.dp.toPx()),
            style = handleStroke
        )

        // Trophy cup body
        val cupPath = Path().apply {
            moveTo(cx - cupW / 2f, cupTop)
            lineTo(cx + cupW / 2f, cupTop)
            lineTo(cx + cupW * 0.36f, cupTop + cupH * 0.72f)
            quadraticTo(cx, cupTop + cupH * 1.06f, cx - cupW * 0.36f, cupTop + cupH * 0.72f)
            close()
        }
        drawPath(
            path = cupPath,
            brush = Brush.linearGradient(
                colors = listOf(TROPHY_GOLD_LIGHT, TROPHY_GOLD_MAIN, TROPHY_GOLD_DEEP),
                start = Offset(cx - cupW / 2f, cupTop),
                end = Offset(cx + cupW / 2f, cupTop + cupH)
            )
        )
        // Cup shine streak
        drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(cx - cupW * 0.30f, cupTop + 5.dp.toPx()),
            size = Size(6.dp.toPx(), cupH * 0.50f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Trophy stem
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(TROPHY_GOLD_MAIN, TROPHY_GOLD_DEEP)),
            topLeft = Offset(cx - 6.dp.toPx(), cupTop + cupH * 0.84f),
            size = Size(12.dp.toPx(), h * 0.22f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        // Trophy pedestal base
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(TROPHY_GOLD_DEEP, TROPHY_GOLD_MAIN, TROPHY_GOLD_DEEP)),
            topLeft = Offset(cx - 22.dp.toPx(), h * 0.78f),
            size = Size(44.dp.toPx(), h * 0.14f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF92400E),
            topLeft = Offset(cx - 26.dp.toPx(), h * 0.88f),
            size = Size(52.dp.toPx(), h * 0.10f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
    }
}

@Composable
private fun GoldenCoinStackIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val coinW = w * 0.66f
        val coinH = h * 0.24f
        val leftX = (w - coinW) / 2f

        // 3 stacked golden coins from bottom to top
        val yPositions = listOf(h * 0.64f, h * 0.44f, h * 0.24f)
        for (y in yPositions) {
            // Coin side depth
            drawOval(
                color = TROPHY_GOLD_DEEP,
                topLeft = Offset(leftX, y + 4.dp.toPx()),
                size = Size(coinW, coinH)
            )
            // Coin top glossy face
            drawOval(
                brush = Brush.linearGradient(
                    colors = listOf(TROPHY_GOLD_LIGHT, TROPHY_GOLD_MAIN),
                    start = Offset(leftX, y),
                    end = Offset(leftX + coinW, y + coinH)
                ),
                topLeft = Offset(leftX, y),
                size = Size(coinW, coinH)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(leftX + 3.dp.toPx(), y + 2.dp.toPx()),
                size = Size(coinW - 6.dp.toPx(), coinH - 4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
fun GameOverDialog(
    level: Int,
    currentLayer: Int,
    totalLayers: Int,
    remainingArrows: Int = 0,
    arrowsCleared: Int,
    coins: Int,
    onRetry: () -> Unit,
    onContinueWithCoins: () -> Unit,
    onReturnHome: () -> Unit
) {
    val palette = LocalPlazaPalette.current
    val canContinue = coins >= ErrowGameViewModel.CONTINUE_COST

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(palette.surfaceCard)
                .border(1.8.dp, palette.heartRed.copy(alpha = 0.45f), RoundedCornerShape(30.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(palette.heartRed.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HeartBroken,
                    contentDescription = null,
                    tint = palette.heartRed,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.dialog_gameover_title),
                style = MaterialTheme.typography.headlineLarge,
                color = palette.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dialog_gameover_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.pillSurface)
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GameOverMetric("Level", "$level", palette)
                if (totalLayers > 1) {
                    GameOverMetric("Layer", "$currentLayer/$totalLayers", palette)
                } else {
                    GameOverMetric("Remaining", "$remainingArrows", palette)
                }
                GameOverMetric("Cleared", "$arrowsCleared", palette)
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("gameover_retry_button"),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryBlue,
                    contentColor = palette.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Retry Level $level",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onContinueWithCoins,
                enabled = canContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("gameover_continue_button"),
                shape = RoundedCornerShape(25.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = if (canContinue) palette.heartRed else palette.onSurfaceMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+2 Hearts • ${ErrowGameViewModel.CONTINUE_COST} Coins",
                    color = if (canContinue) palette.onBackground else palette.onSurfaceMuted,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TextButton(
                onClick = onReturnHome,
                modifier = Modifier.testTag("gameover_home_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = palette.onSurfaceMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Main",
                    color = palette.onSurfaceMuted,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SettingsThemeDialog(
    selectedTheme: PlazaThemeOption,
    soundEnabled: Boolean,
    supportEmail: String,
    updateCheckStatus: String = "",
    onOpenSupportChat: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectTheme: (PlazaThemeOption) -> Unit,
    onDismiss: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    onOpenProfile: (() -> Unit)? = null,
    musicEnabled: Boolean = true,
    onToggleMusic: (() -> Unit)? = null,
    vibrationEnabled: Boolean = true,
    onToggleVibration: (() -> Unit)? = null
) {
    val palette = LocalPlazaPalette.current
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(palette.surfaceCard)
                .border(1.4.dp, palette.pillBorder, RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = palette.primaryBlue,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Settings & Themes",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground
                        )
                        Text(
                            text = stringResource(R.string.dialog_theme_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSurfaceMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close settings",
                        tint = palette.onSurfaceMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (onOpenProfile != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primaryBlue.copy(alpha = 0.10f))
                        .border(1.dp, palette.primaryBlue.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onOpenProfile()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("settings_open_profile_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Player Profile",
                            tint = palette.primaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Player Profile",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Stats, Achievements, Avatar & Progress",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primaryBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = palette.primaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.pillSurface)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = palette.primaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Click & Game Sound",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = { onToggleSound() },
                    colors = SwitchDefaults.colors(checkedTrackColor = palette.primaryBlue)
                )
            }

            if (onToggleMusic != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.pillSurface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = null,
                            tint = palette.primaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Background Music",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = musicEnabled,
                        onCheckedChange = { onToggleMusic() },
                        colors = SwitchDefaults.colors(checkedTrackColor = palette.primaryBlue)
                    )
                }
            }

            if (onToggleVibration != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.pillSurface)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = palette.primaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Vibration",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = { onToggleVibration() },
                        colors = SwitchDefaults.colors(checkedTrackColor = palette.primaryBlue)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.pillSurface)
                    .border(1.dp, palette.primaryBlue.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .clickable {
                        onDismiss()
                        onOpenSupportChat()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("settings_contact_us_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = "Contact Us Chat",
                        tint = palette.primaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Contact Us (Live Chat)",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (supportEmail.isNotBlank()) "Chat with Admin • $supportEmail" else "Send message or photo to Admin",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = palette.primaryBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlazaThemeOption.entries.forEach { option ->
                    val optionPalette = paletteFor(option)
                    val isSelected = option == selectedTheme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(optionPalette.bgColor)
                            .border(
                                width = if (isSelected) 2.2.dp else 1.2.dp,
                                color = if (isSelected) optionPalette.primaryBlue else optionPalette.pillBorder,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("theme_option_${option.id}")
                            .clickable { onSelectTheme(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = optionPalette.onBackground
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = optionPalette.onSurfaceMuted
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(
                                optionPalette.arrowStroke,
                                optionPalette.primaryBlue,
                                optionPalette.heartRed
                            ).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(1.dp, optionPalette.pillBorder, CircleShape)
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = optionPalette.primaryBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (onSignOut != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFEF2F2))
                        .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(16.dp))
                        .clickable { onSignOut() }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("settings_sign_out_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sign out",
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFDC2626),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (updateCheckStatus.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = updateCheckStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onSurfaceMuted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("settings_update_check_status")
                )
            }
        }
    }
}

@Composable
private fun GameOverMetric(
    label: String,
    value: String,
    palette: PlazaColorPalette
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = palette.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted
        )
    }
}
