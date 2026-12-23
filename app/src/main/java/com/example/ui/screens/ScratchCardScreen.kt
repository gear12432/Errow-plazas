package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ads.FixedSizeAdMobBanner
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.RewardsConfigDoc
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.CoinWalletHeaderPill
import com.example.ui.theme.LocalPlazaPalette
import java.util.UUID

private const val GRID_COLS = 8
private const val GRID_ROWS = 5

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScratchCardScreen(
    coinBalance: Int,
    remainingScratchesToday: Int,
    dailyScratchLimit: Int,
    scratchRewards: List<Int>,
    isClaiming: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    adMobConfig: AdMobConfigDoc,
    onClaimScratchWin: (String) -> Unit,
    onOpenWallet: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isScratchEnabled: Boolean = true,
    lastCreditedCoins: Int? = null,
    onScratchSound: () -> Unit = {},
    onStopScratchSound: () -> Unit = {}
) {
    BackHandler(enabled = !isClaiming) { onBack() }

    DisposableEffect(Unit) {
        onDispose { onStopScratchSound() }
    }

    val palette = LocalPlazaPalette.current
    val effectiveRewards = remember(scratchRewards) {
        scratchRewards
            .filter { it in 1..RewardsConfigDoc.MAX_REWARD_COINS }
            .ifEmpty { RewardsConfigDoc.DEFAULT_SCRATCH_REWARDS.map { it.toInt() } }
    }
    var cardSeed by remember { mutableIntStateOf(0) }
    val cardClaimId = remember(cardSeed) {
        "scratch_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    }
    var isRevealed by remember(cardSeed) { mutableStateOf(false) }
    val strokePaths = remember(cardSeed) { mutableStateListOf<Path>() }
    var activePath by remember(cardSeed) { mutableStateOf<Path?>(null) }
    val touchedCells = remember(cardSeed) { mutableSetOf<Int>() }
    var drawTick by remember(cardSeed) { mutableIntStateOf(0) }
    val canScratch = isScratchEnabled && remainingScratchesToday > 0 && dailyScratchLimit > 0

    fun revealCard() {
        if (isRevealed || !canScratch) return
        isRevealed = true
        onStopScratchSound()
        onClaimScratchWin(cardClaimId)
    }

    fun markScratchedAt(pos: Offset, width: Float, height: Float) {
        if (isRevealed || !canScratch || width <= 0f || height <= 0f) return
        val col = ((pos.x / width) * GRID_COLS).toInt().coerceIn(0, GRID_COLS - 1)
        val row = ((pos.y / height) * GRID_ROWS).toInt().coerceIn(0, GRID_ROWS - 1)
        for (dr in -1..1) {
            for (dc in -1..1) {
                val r = (row + dr).coerceIn(0, GRID_ROWS - 1)
                val c = (col + dc).coerceIn(0, GRID_COLS - 1)
                touchedCells.add(r * GRID_COLS + c)
            }
        }
        val ratio = touchedCells.size.toFloat() / (GRID_COLS * GRID_ROWS).toFloat()
        if (ratio >= 0.42f) {
            revealCard()
        }
    }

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
                        onClick = { if (!isClaiming) onBack() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceCard)
                            .border(1.dp, palette.pillBorder, CircleShape)
                            .testTag("scratch_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Scratch Card",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }

                CoinWalletHeaderPill(
                    balance = coinBalance,
                    onOpenWallet = { if (!isClaiming) onOpenWallet() },
                    testTag = "scratch_wallet_pill"
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFFEF3C7))
                        .border(1.2.dp, Color(0xFFF59E0B), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !isScratchEnabled || dailyScratchLimit <= 0 -> "Scratch Card Paused by Admin"
                            remainingScratchesToday > 0 -> "$remainingScratchesToday of $dailyScratchLimit Scratch Cards Left Today"
                            else -> "Daily Limit Reached • Come Back Tomorrow!"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF92400E),
                        textAlign = TextAlign.Center
                    )
                }

                // Interactive Scratch Card Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .shadow(10.dp, RoundedCornerShape(26.dp), spotColor = Color(0xFFF59E0B).copy(alpha = 0.28f))
                        .clip(RoundedCornerShape(26.dp))
                        .border(2.dp, Color(0xFFF59E0B), RoundedCornerShape(26.dp))
                        .testTag("scratch_card_surface"),
                    contentAlignment = Alignment.Center
                ) {
                    // Underlying Gold Reward Card
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFFFF8E1), Color(0xFFFFE082))
                                )
                            )
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedGoldenCoin(size = 56.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when {
                                !isScratchEnabled && !isRevealed -> "Scratch Card Paused"
                                dailyScratchLimit <= 0 && !isRevealed -> "Paused by Admin"
                                !canScratch && !isRevealed -> "Daily Limit Reached"
                                isRevealed && isClaiming -> "Verifying Reward..."
                                isRevealed && !isClaiming && lastCreditedCoins != null -> "+$lastCreditedCoins COINS"
                                isRevealed && feedbackIsError -> "Claim Failed"
                                else -> "???"
                            },
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF92400E),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                (!isScratchEnabled || dailyScratchLimit <= 0) && !isRevealed -> "Paused by admin"
                                !canScratch && !isRevealed -> "Come Back Tomorrow!"
                                isRevealed && isClaiming -> "Selecting your live reward..."
                                isRevealed && !isClaiming && lastCreditedCoins != null -> "Congratulations!"
                                isRevealed && feedbackIsError -> "Tap Next Scratch Card to retry"
                                else -> "Scratch the foil to win!"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309)
                        )
                    }

                    // Scratchable Silver Foil Layer (cleared via BlendMode.Clear)
                    if (!isRevealed && canScratch) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .pointerInput(cardSeed, isRevealed, remainingScratchesToday) {
                                    detectTapGestures { offset ->
                                        onScratchSound()
                                        val tapPath = Path().apply {
                                            moveTo(offset.x, offset.y)
                                            lineTo(offset.x + 1f, offset.y + 1f)
                                        }
                                        strokePaths.add(tapPath)
                                        drawTick++
                                        markScratchedAt(offset, size.width.toFloat(), size.height.toFloat())
                                    }
                                }
                                .pointerInput(cardSeed, isRevealed, remainingScratchesToday) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            onScratchSound()
                                            val newPath = Path().apply { moveTo(start.x, start.y) }
                                            activePath = newPath
                                            strokePaths.add(newPath)
                                            drawTick++
                                            markScratchedAt(start, size.width.toFloat(), size.height.toFloat())
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            onScratchSound()
                                            activePath?.lineTo(change.position.x, change.position.y)
                                            drawTick++
                                            markScratchedAt(change.position, size.width.toFloat(), size.height.toFloat())
                                        },
                                        onDragEnd = {
                                            activePath = null
                                            onStopScratchSound()
                                        },
                                        onDragCancel = {
                                            activePath = null
                                            onStopScratchSound()
                                        }
                                    )
                                }
                        ) {
                            // Read tick to trigger redraw on every finger move
                            val tick = drawTick
                            if (tick >= 0) {
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFFCBD5E1))
                                    )
                                )
                                for (p in strokePaths) {
                                    drawPath(
                                        path = p,
                                        color = Color.Transparent,
                                        style = Stroke(
                                            width = 48.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        ),
                                        blendMode = BlendMode.Clear
                                    )
                                }
                            }
                        }

                        if (strokePaths.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "SCRATCH HERE WITH FINGER",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E293B),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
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

                // Live Admin-Configured Possible Rewards Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Possible Scratch Rewards",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF92400E)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        effectiveRewards.forEach { coinVal ->
                            Text(
                                text = "+$coinVal Coins",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF92400E),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFEF3C7))
                                    .border(1.dp, Color(0xFFFCD34D), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (!isRevealed && canScratch) {
                    OutlinedButton(
                        onClick = {
                            if (!isClaiming && !isRevealed) {
                                revealCard()
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("scratch_instant_reveal_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Quick Reveal & Claim", fontWeight = FontWeight.ExtraBold)
                    }
                } else if (isRevealed && canScratch && !isClaiming) {
                    Button(
                        onClick = { cardSeed++ },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("scratch_next_card_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Next Scratch Card ($remainingScratchesToday Left)",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            FixedSizeAdMobBanner(adMobConfig = adMobConfig)
        }
    }
}
