package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ads.FixedSizeAdMobBanner
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.RewardsConfigDoc
import com.example.ui.components.CoinWalletHeaderPill
import com.example.ui.theme.LocalPlazaPalette

@Composable
fun DailyRewardScreen(
    coinBalance: Int,
    dailyStreakCount: Int,
    dailyRewards: List<Int>,
    isClaimedToday: Boolean,
    isClaiming: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    adMobConfig: AdMobConfigDoc,
    onClaimDailyReward: () -> Unit,
    onOpenWallet: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDailyEnabled: Boolean = true
) {
    BackHandler(enabled = !isClaiming) { onBack() }

    val palette = LocalPlazaPalette.current
    val rewards = if (dailyRewards.size == RewardsConfigDoc.DAILY_REWARD_DAYS) {
        dailyRewards
    } else {
        RewardsConfigDoc.DEFAULT_DAILY_REWARDS.map { it.toInt() }
    }
    val completedDaysInCycle = if (isClaimedToday) {
        ((dailyStreakCount - 1).coerceAtLeast(0) % rewards.size) + 1
    } else {
        dailyStreakCount.coerceAtLeast(0) % rewards.size
    }
    val nextDayNumber = (dailyStreakCount.coerceAtLeast(0) % rewards.size) + 1
    val nextDayRewardCoins = rewards[nextDayNumber - 1]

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
                            .testTag("daily_reward_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Daily Reward",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }

                CoinWalletHeaderPill(
                    balance = coinBalance,
                    onOpenWallet = { if (!isClaiming) onOpenWallet() },
                    testTag = "daily_reward_wallet_pill"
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
                // Hero Streak Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0E74E7), Color(0xFF0284C7))
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "7-Day Check-In Streak",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                !isDailyEnabled -> "Daily rewards are temporarily paused by admin."
                                isClaimedToday -> "Today's bonus collected! Come back tomorrow."
                                else -> "Claim Day $nextDayNumber bonus: +$nextDayRewardCoins Coins!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$dailyStreakCount Days",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                // 7-Day Reward Grid (Days 1..6 in 2 rows of 3, Day 7 grand banner)
                rewards.take(6).chunked(3).forEachIndexed { rowIdx, rowCoins ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCoins.forEachIndexed { colIdx, coins ->
                            val dayNum = rowIdx * 3 + colIdx + 1
                            val isClaimed = dayNum <= completedDaysInCycle
                            val isTodayTarget = !isClaimedToday && dayNum == nextDayNumber
                            DailyDayTile(
                                dayNum = dayNum,
                                coins = coins,
                                isClaimed = isClaimed,
                                isTodayTarget = isTodayTarget,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Day 7 Mega Bonus Card
                val day7Claimed = completedDaysInCycle >= 7
                val day7Target = !isClaimedToday && nextDayNumber == 7
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            when {
                                day7Claimed -> Color(0xFFDCFCE7)
                                day7Target -> Color(0xFFFEF3C7)
                                else -> palette.surfaceCard
                            }
                        )
                        .border(
                            width = if (day7Target) 2.dp else 1.2.dp,
                            color = when {
                                day7Claimed -> Color(0xFF16A34A)
                                day7Target -> Color(0xFFF59E0B)
                                else -> palette.pillBorder
                            },
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DAY 7 GRAND BONUS",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (day7Claimed) Color(0xFF15803D) else Color(0xFFB45309)
                        )
                        Text(
                            text = "+${rewards[6]} Bonus Coins",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onBackground
                        )
                    }
                    Icon(
                        imageVector = if (day7Claimed) Icons.Rounded.CheckCircle else Icons.Rounded.Redeem,
                        contentDescription = null,
                        tint = if (day7Claimed) Color(0xFF16A34A) else Color(0xFFF59E0B),
                        modifier = Modifier.size(34.dp)
                    )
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
                    onClick = onClaimDailyReward,
                    enabled = isDailyEnabled && !isClaimedToday && !isClaiming,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isDailyEnabled || isClaimedToday) Color(0xFF64748B) else Color(0xFF16A34A),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("daily_reward_claim_button")
                ) {
                    Icon(
                        imageVector = if (isClaimedToday) Icons.Rounded.CheckCircle else Icons.Rounded.Redeem,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isClaiming -> "Crediting Bonus..."
                            !isDailyEnabled -> "Daily Rewards Paused by Admin"
                            isClaimedToday -> "Claimed Today ✓"
                            else -> "Claim +$nextDayRewardCoins Coins (Day $nextDayNumber)"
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

@Composable
private fun DailyDayTile(
    dayNum: Int,
    coins: Int,
    isClaimed: Boolean,
    isTodayTarget: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalPlazaPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                when {
                    isClaimed -> Color(0xFFDCFCE7)
                    isTodayTarget -> Color(0xFFEFF6FF)
                    else -> palette.surfaceCard
                }
            )
            .border(
                width = if (isTodayTarget) 2.dp else 1.2.dp,
                color = when {
                    isClaimed -> Color(0xFF16A34A)
                    isTodayTarget -> Color(0xFF0E74E7)
                    else -> palette.pillBorder
                },
                shape = RoundedCornerShape(18.dp)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "DAY $dayNum",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = when {
                isClaimed -> Color(0xFF15803D)
                isTodayTarget -> Color(0xFF0E74E7)
                else -> palette.onSurfaceMuted
            }
        )
        Spacer(Modifier.height(6.dp))
        Icon(
            imageVector = if (isClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.Redeem,
            contentDescription = null,
            tint = when {
                isClaimed -> Color(0xFF16A34A)
                isTodayTarget -> Color(0xFF0E74E7)
                else -> Color(0xFFF59E0B)
            },
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "+$coins",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = palette.onBackground
        )
        Text(
            text = if (isClaimed) "Done" else if (isTodayTarget) "Ready" else "Coins",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceMuted
        )
    }
}
