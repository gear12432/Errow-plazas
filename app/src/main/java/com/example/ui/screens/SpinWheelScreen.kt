package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ads.FixedSizeAdMobBanner
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.RewardsConfigDoc
import com.example.firebase.RewardsConfigMapper
import com.example.firebase.SpinSegment
import com.example.ui.components.CoinWalletHeaderPill
import com.example.ui.theme.LocalPlazaPalette
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SpinWheelScreen(
    coinBalance: Int,
    remainingSpinsToday: Int,
    dailySpinLimit: Int,
    spinSegments: List<SpinSegment>,
    isClaiming: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    adMobConfig: AdMobConfigDoc,
    onClaimSpinWin: (Int, String) -> Unit,
    onOpenWallet: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isSpinEnabled: Boolean = true,
    onSpinStartSound: () -> Unit = {},
    onSpinStopSound: () -> Unit = {}
) {
    val palette = LocalPlazaPalette.current
    val scope = rememberCoroutineScope()
    val rotationAnim = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }

    val effectiveSegments = remember(spinSegments) {
        if (spinSegments.size >= 2) spinSegments else RewardsConfigDoc.DEFAULT_SPIN_SEGMENTS
    }
    val segmentColors = remember(effectiveSegments) {
        effectiveSegments.map { seg ->
            Color(RewardsConfigMapper.parseHexColorArgb(seg.colorHex))
        }
    }
    val canSpin = isSpinEnabled && !isSpinning && !isClaiming && remainingSpinsToday > 0 && dailySpinLimit > 0

    DisposableEffect(Unit) {
        onDispose { onSpinStopSound() }
    }

    BackHandler(enabled = !isSpinning && !isClaiming) { onBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (!isSpinning && !isClaiming) onBack() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceCard)
                            .border(1.dp, palette.pillBorder, CircleShape)
                            .testTag("spin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Lucky Spin",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }

                CoinWalletHeaderPill(
                    balance = coinBalance,
                    onOpenWallet = { if (!isSpinning && !isClaiming) onOpenWallet() },
                    testTag = "spin_wallet_pill"
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Remaining Spins Pill
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFEFF6FF))
                        .border(1.2.dp, Color(0xFF93C5FD), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        tint = Color(0xFF0E74E7),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !isSpinEnabled || dailySpinLimit <= 0 -> "Spin Wheel Paused by Admin"
                            remainingSpinsToday > 0 -> "$remainingSpinsToday of $dailySpinLimit Spins Left Today"
                            else -> "Daily Spin Limit Reached. Come Back Tomorrow!"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E3A8A),
                        textAlign = TextAlign.Center
                    )
                }

                // Spin Wheel Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .widthIn(max = 330.dp)
                        .aspectRatio(1f)
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val labelPaint = remember {
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.White.toArgb()
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val diameter = size.minDimension
                        val radius = diameter / 2f - 10.dp.toPx()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val count = effectiveSegments.size
                        val sweep = 360f / count
                        val valueTextSizePx = when {
                            count >= 11 -> 11.dp.toPx()
                            count >= 9 -> 13.dp.toPx()
                            count <= 4 -> 18.dp.toPx()
                            else -> 15.dp.toPx()
                        }
                        val subTextSizePx = when {
                            count >= 11 -> 8.dp.toPx()
                            count >= 9 -> 9.dp.toPx()
                            else -> 10.dp.toPx()
                        }

                        // Outer golden rim
                        drawCircle(
                            color = Color(0xFF0F172A),
                            radius = radius + 10.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFFF59E0B),
                            radius = radius + 6.dp.toPx(),
                            center = center,
                            style = Stroke(width = 4.dp.toPx())
                        )

                        // Rotating wheel sectors + text
                        rotate(degrees = rotationAnim.value, pivot = center) {
                            for (i in effectiveSegments.indices) {
                                val segment = effectiveSegments[i]
                                val sliceColor = segmentColors[i]
                                val startAngle = i * sweep - 90f - (sweep / 2f)
                                drawArc(
                                    color = sliceColor,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = Offset(center.x - radius, center.y - radius),
                                    size = Size(radius * 2f, radius * 2f)
                                )
                                drawArc(
                                    color = Color.White.copy(alpha = 0.85f),
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = Offset(center.x - radius, center.y - radius),
                                    size = Size(radius * 2f, radius * 2f),
                                    style = Stroke(width = 2.dp.toPx())
                                )

                                // Prize text positioned at 64% radius along sector centerline
                                val midAngleDeg = i * sweep - 90f
                                val midRad = Math.toRadians(midAngleDeg.toDouble())
                                val textDist = radius * 0.64f
                                val tx = center.x + (textDist * cos(midRad)).toFloat()
                                val ty = center.y + (textDist * sin(midRad)).toFloat()
                                val textColor = if (sliceColor.luminance() > 0.62f) {
                                    Color(0xFF0F172A).toArgb()
                                } else {
                                    Color.White.toArgb()
                                }

                                labelPaint.color = textColor
                                labelPaint.textSize = valueTextSizePx
                                drawContext.canvas.nativeCanvas.apply {
                                    save()
                                    rotate(midAngleDeg + 90f, tx, ty)
                                    drawText("+${segment.coins}", tx, ty, labelPaint)
                                    labelPaint.textSize = subTextSizePx
                                    drawText("COINS", tx, ty + subTextSizePx + 2.dp.toPx(), labelPaint)
                                    restore()
                                }
                            }
                        }

                        // Decorative rim bulbs
                        val bulbCount = 16
                        for (b in 0 until bulbCount) {
                            val angleRad = Math.toRadians((b * (360.0 / bulbCount)))
                            val bx = center.x + ((radius + 5.dp.toPx()) * cos(angleRad)).toFloat()
                            val by = center.y + ((radius + 5.dp.toPx()) * sin(angleRad)).toFloat()
                            drawCircle(
                                color = if (b % 2 == 0) Color(0xFFFEF08A) else Color.White,
                                radius = 2.8.dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }

                        // Center hub
                        drawCircle(
                            color = Color.White,
                            radius = 24.dp.toPx(),
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFF0E74E7),
                            radius = 18.dp.toPx(),
                            center = center
                        )

                        // Top Pointer Arrow pointing down at 12 o'clock
                        val pointerPath = Path().apply {
                            moveTo(center.x, center.y - radius + 14.dp.toPx())
                            lineTo(center.x - 13.dp.toPx(), center.y - radius - 14.dp.toPx())
                            lineTo(center.x + 13.dp.toPx(), center.y - radius - 14.dp.toPx())
                            close()
                        }
                        drawPath(pointerPath, color = Color(0xFFDC2626))
                        drawPath(pointerPath, color = Color.White, style = Stroke(width = 2.dp.toPx()))
                    }
                }

                if (feedbackMessage != null) {
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (feedbackIsError) Color(0xFFDC2626) else Color(0xFF15803D),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (feedbackIsError) Color(0xFFFEE2E2) else Color(0xFFDCFCE7))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                Button(
                    onClick = {
                        if (!canSpin) return@Button
                        isSpinning = true
                        onSpinStartSound()
                        val snapshotSegments = effectiveSegments
                        val targetIndex = Random.nextInt(snapshotSegments.size)
                        val prizeCoins = snapshotSegments[targetIndex].coins
                        val claimId = "spin_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                        val sweep = 360f / snapshotSegments.size
                        val desiredMod = (360f - (targetIndex * sweep)) % 360f
                        val currentMod = ((rotationAnim.value % 360f) + 360f) % 360f
                        val deltaMod = ((desiredMod - currentMod) + 360f) % 360f
                        val targetRotation = rotationAnim.value + (360f * 6f) + deltaMod

                        scope.launch {
                            rotationAnim.animateTo(
                                targetValue = targetRotation,
                                animationSpec = tween(
                                    durationMillis = 3600,
                                    easing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1f)
                                )
                            )
                            isSpinning = false
                            onSpinStopSound()
                            onClaimSpinWin(prizeCoins, claimId)
                        }
                    },
                    enabled = canSpin,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0E74E7),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("spin_wheel_button")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isSpinning -> "Spinning..."
                            isClaiming -> "Crediting Coins..."
                            !isSpinEnabled || dailySpinLimit <= 0 -> "Spin Paused by Admin"
                            remainingSpinsToday <= 0 -> "Daily Spin Limit Reached. Come Back Tomorrow!"
                            else -> "SPIN & WIN COINS"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            FixedSizeAdMobBanner(adMobConfig = adMobConfig)
        }
    }
}

