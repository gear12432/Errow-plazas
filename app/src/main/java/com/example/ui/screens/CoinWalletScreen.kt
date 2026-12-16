package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ads.FixedSizeAdMobBanner
import com.example.ads.NativeAdBannerCard
import com.example.data.GamePreferencesRepository
import com.example.data.WalletSnapshot
import com.example.data.WalletTransaction
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.AppSettingsDoc
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.PendingRewardChip
import com.example.ui.theme.LocalPlazaPalette
import com.google.android.gms.ads.nativead.NativeAd
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CREDIT_GREEN = Color(0xFF16A34A)
private val CREDIT_GREEN_BG = Color(0xFFDCFCE7)
private val SPEND_SLATE = Color(0xFF64748B)
private val SPEND_SLATE_BG = Color(0xFFF1F5F9)
private val GOLD_START = Color(0xFFFFF8E1)
private val GOLD_END = Color(0xFFFFECB3)
private val GOLD_RIM = Color(0xFFF59E0B)
private val GOLD_TEXT = Color(0xFFB45309)
private val ACTION_BLUE = Color(0xFF0E74E7)

@Composable
fun CoinWalletScreen(
    wallet: WalletSnapshot,
    totalWithdrawnRupees: Int,
    appSettings: AppSettingsDoc,
    adMobConfig: AdMobConfigDoc,
    nativeAd: NativeAd?,
    onBack: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenReferral: () -> Unit,
    onClaimPendingReward: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val palette = LocalPlazaPalette.current
    val animatedBalance by animateIntAsState(
        targetValue = wallet.totalCoinBalance,
        animationSpec = tween(420),
        label = "walletScreenBalance"
    )
    val coinsPerRupee = appSettings.safeCoinsPerRupee
    val referralBonusCoins = appSettings.safeReferralBonusCoins
    val equivalentRupees = wallet.totalCoinBalance / coinsPerRupee
    val recentTenTransactions = remember(wallet.transactions) { wallet.transactions.take(10) }
    val dateFormatter = remember {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder, CircleShape)
                        .testTag("wallet_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.onBackground
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = GOLD_RIM,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "My Coin Wallet",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }
            }

            // FIXED TOP SECTION (Balance Card, Actions, Pending Reward, and Section Header do NOT scroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Main Golden Balance Card (Fixed)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(24.dp), spotColor = GOLD_RIM.copy(alpha = 0.28f))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(colors = listOf(GOLD_START, GOLD_END)))
                        .border(2.dp, GOLD_RIM, RoundedCornerShape(24.dp))
                        .padding(16.dp)
                        .testTag("wallet_balance_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL COIN BALANCE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = GOLD_TEXT
                        )
                        Text(
                            text = "$coinsPerRupee Coins = ₹1",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF15803D),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedGoldenCoin(size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "$animatedBalance Coins",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E293B),
                                modifier = Modifier.testTag("wallet_total_balance_text")
                            )
                            Text(
                                text = "Approx. ₹$equivalentRupees Available",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = GOLD_TEXT
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = GOLD_RIM.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WalletStatBox(
                            title = "Total Earned",
                            value = "${wallet.totalCoinsEarned}",
                            valueColor = CREDIT_GREEN,
                            modifier = Modifier.weight(1f)
                        )
                        WalletStatBox(
                            title = "Withdrawn",
                            value = "₹$totalWithdrawnRupees",
                            valueColor = ACTION_BLUE,
                            modifier = Modifier.weight(1f)
                        )
                        WalletStatBox(
                            title = "Total Spent",
                            value = "${wallet.totalCoinsSpent}",
                            valueColor = Color(0xFF475569),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action Buttons: Withdraw & Withdrawal History
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenWithdraw,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ACTION_BLUE,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wallet_withdraw_button")
                        ) {
                            Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Withdraw", fontWeight = FontWeight.ExtraBold)
                        }

                        OutlinedButton(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wallet_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = ACTION_BLUE)
                            Spacer(Modifier.width(4.dp))
                            Text("History", fontWeight = FontWeight.ExtraBold, color = ACTION_BLUE)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onOpenReferral,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CREDIT_GREEN,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("wallet_refer_earn_button")
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Refer & Earn (+$referralBonusCoins Coins)", fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Pending Unclaimed Reward Banner (Fixed)
                wallet.pendingRewardLevel?.let { pendingLvl ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        PendingRewardChip(
                            levelNumber = pendingLvl,
                            rewardCoins = GamePreferencesRepository.rewardAmountForLevel(pendingLvl),
                            onClick = onClaimPendingReward
                        )
                    }
                }

                // Fixed Transaction History Section Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = palette.primaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Transaction History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onBackground
                        )
                    }
                    Text(
                        text = "Recent ${recentTenTransactions.size} of 10",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceMuted
                    )
                }
            }

            // ONLY TRANSACTION HISTORY SCROLLS (Recent 10 items)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("wallet_recent_transactions_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (recentTenTransactions.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(palette.surfaceCard)
                                .border(1.dp, palette.pillBorder, RoundedCornerShape(22.dp))
                                .padding(vertical = 28.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = palette.onSurfaceMuted.copy(alpha = 0.55f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No transactions yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Complete levels and claim your rewards to see your recent 10 coin transactions here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurfaceMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(items = recentTenTransactions, key = { it.transactionId }) { txn ->
                        WalletTransactionRow(
                            transaction = txn,
                            formattedDate = dateFormatter.format(Date(txn.transactionDate))
                        )
                    }
                }
            }

            FixedSizeAdMobBanner(adMobConfig = adMobConfig)
        }
    }
}

@Composable
private fun WalletStatBox(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.85f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF64748B),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun WalletTransactionRow(
    transaction: WalletTransaction,
    formattedDate: String
) {
    val palette = LocalPlazaPalette.current
    val isCredit = transaction.rewardAmount >= 0
    val amountText = if (isCredit) "+${transaction.rewardAmount} Coins" else "${transaction.rewardAmount} Coins"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceCard)
            .border(1.dp, palette.pillBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (isCredit) CREDIT_GREEN_BG else SPEND_SLATE_BG),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCredit) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                contentDescription = null,
                tint = if (isCredit) CREDIT_GREEN else SPEND_SLATE,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (transaction.levelNumber > 0) {
                    "Level ${transaction.levelNumber} • $formattedDate"
                } else {
                    formattedDate
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (isCredit) CREDIT_GREEN else SPEND_SLATE
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = transaction.transactionStatus.name,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isCredit) CREDIT_GREEN else SPEND_SLATE,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isCredit) CREDIT_GREEN_BG else SPEND_SLATE_BG)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
