package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.FixedSizeAdMobBanner
import com.example.data.WalletTransaction
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.WithdrawalRequestDoc
import com.example.ui.theme.LocalPlazaPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class HistoryTimeFilter(val label: String) {
    TODAY("Today"),
    SEVEN_DAYS("7 Days"),
    THIRTY_DAYS("30 Days")
}

private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
private const val SEVEN_DAYS_MS = 7L * ONE_DAY_MS
private const val THIRTY_DAYS_MS = 30L * ONE_DAY_MS

private val STATUS_SUCCESS_TEXT = Color(0xFF15803D)
private val STATUS_SUCCESS_BG = Color(0xFFDCFCE7)
private val STATUS_PENDING_TEXT = Color(0xFFB45309)
private val STATUS_PENDING_BG = Color(0xFFFEF3C7)
private val STATUS_REJECTED_TEXT = Color(0xFFDC2626)
private val STATUS_REJECTED_BG = Color(0xFFFEE2E2)
private val SUPPORT_BLUE = Color(0xFF0E74E7)

@Composable
fun WithdrawalHistoryScreen(
    withdrawals: List<WithdrawalRequestDoc>,
    transactions: List<WalletTransaction>,
    adMobConfig: AdMobConfigDoc,
    onOpenSupportChat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = LocalPlazaPalette.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Withdrawals, 1 = Coin Transactions
    var selectedTimeFilter by remember { mutableStateOf(HistoryTimeFilter.THIRTY_DAYS) }
    var supportContextRef by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
    }

    val nowMs = System.currentTimeMillis()
    val startOfTodayMs = remember(nowMs / 60_000L) {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val thirtyDayCutoffMs = nowMs - THIRTY_DAYS_MS
    val activeCutoffMs = when (selectedTimeFilter) {
        HistoryTimeFilter.TODAY -> startOfTodayMs
        HistoryTimeFilter.SEVEN_DAYS -> nowMs - SEVEN_DAYS_MS
        HistoryTimeFilter.THIRTY_DAYS -> thirtyDayCutoffMs
    }

    // Strict 30-day maximum retention window (older finalized entries auto-delete from Firestore)
    val recent30DayWithdrawals = remember(withdrawals, thirtyDayCutoffMs) {
        withdrawals.filter { wd ->
            val createdMs = wd.createdAt?.toDate()?.time ?: nowMs
            createdMs >= thirtyDayCutoffMs || wd.status.equals("PENDING", ignoreCase = true)
        }
    }
    val recent30DayTransactions = remember(transactions, thirtyDayCutoffMs) {
        transactions.filter { txn -> txn.transactionDate >= thirtyDayCutoffMs }
    }

    val filteredWithdrawals = remember(recent30DayWithdrawals, activeCutoffMs) {
        recent30DayWithdrawals.filter { wd ->
            val createdMs = wd.createdAt?.toDate()?.time ?: nowMs
            createdMs >= activeCutoffMs
        }
    }
    val filteredTransactions = remember(recent30DayTransactions, activeCutoffMs) {
        recent30DayTransactions.filter { txn -> txn.transactionDate >= activeCutoffMs }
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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceCard)
                            .border(1.dp, palette.pillBorder, CircleShape)
                            .testTag("history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Transaction History",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }

                // Small Customer Care shortcut in header too
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SUPPORT_BLUE.copy(alpha = 0.12f))
                        .border(1.dp, SUPPORT_BLUE.copy(alpha = 0.4f), CircleShape)
                        .clickable { supportContextRef = "General Support" }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("history_header_support_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = "Contact Customer Care",
                        tint = SUPPORT_BLUE,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Care",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SUPPORT_BLUE
                    )
                }
            }

            // Two-Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceCard)
                    .border(1.dp, palette.pillBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Withdrawals (${filteredWithdrawals.size})",
                    "Coins (${filteredTransactions.size})"
                ).forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) SUPPORT_BLUE else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (active) Color.White else palette.onSurfaceMuted
                        )
                    }
                }
            }

            // 3 Time Range Tabs: Today | 7 Days | 30 Days
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HistoryTimeFilter.entries.forEach { filter ->
                    val isSelected = selectedTimeFilter == filter
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) SUPPORT_BLUE else palette.surfaceCard)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) SUPPORT_BLUE else palette.pillBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedTimeFilter = filter }
                            .padding(vertical = 8.dp)
                            .testTag("history_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSelected) Color.White else palette.onBackground
                        )
                    }
                }
            }

            // 30-day Auto-Delete Policy Info
            Text(
                text = "Showing ${selectedTimeFilter.label} • History older than 30 days auto-deletes",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurfaceMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
                textAlign = TextAlign.Center
            )

            // Two-column header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "COIN / TRANSACTION & DATE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.onSurfaceMuted
                )
                Text(
                    text = "STATUS & SUPPORT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.onSurfaceMuted
                )
            }

            // ListView
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    if (filteredWithdrawals.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                title = "No withdrawals (${selectedTimeFilter.label})",
                                subtitle = "Switch time filter or add your bank account to withdraw coins anytime."
                            )
                        }
                    } else {
                        items(filteredWithdrawals, key = { it.id.ifBlank { "${it.createdAt?.seconds}_${it.amountRupees}" } }) { wd ->
                            val dateStr = wd.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Just now"
                            val txnId = wd.id.ifBlank { "WD-${wd.createdAt?.seconds ?: 0L}" }
                            TwoColumnHistoryRow(
                                primaryTitle = "${wd.coinsDeducted} Coins (₹${wd.amountRupees})",
                                subtitle = "${wd.payoutMethod} • ${wd.payoutDetails}",
                                transactionId = txnId,
                                dateTimeText = dateStr,
                                adminNote = wd.adminNote.takeIf { it.isNotBlank() },
                                status = wd.status,
                                onCopyTransactionId = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Transaction ID", txnId))
                                    Toast.makeText(context, "Transaction ID copied: $txnId", Toast.LENGTH_SHORT).show()
                                },
                                onContactCare = {
                                    supportContextRef = "Withdrawal #$txnId (₹${wd.amountRupees} - ${wd.status})"
                                }
                            )
                        }
                    }
                } else {
                    if (filteredTransactions.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                title = "No coin transactions (${selectedTimeFilter.label})",
                                subtitle = "Complete levels and claim rewards to build your 30-day history."
                            )
                        }
                    } else {
                        items(filteredTransactions, key = { it.transactionId }) { txn ->
                            val sign = if (txn.rewardAmount >= 0) "+" else ""
                            val dateStr = dateFormatter.format(Date(txn.transactionDate))
                            val txnId = txn.transactionId
                            TwoColumnHistoryRow(
                                primaryTitle = "$sign${txn.rewardAmount} Coins",
                                subtitle = txn.title,
                                transactionId = txnId,
                                dateTimeText = dateStr,
                                adminNote = null,
                                status = txn.transactionStatus.name,
                                onCopyTransactionId = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Transaction ID", txnId))
                                    Toast.makeText(context, "Transaction ID copied: $txnId", Toast.LENGTH_SHORT).show()
                                },
                                onContactCare = {
                                    supportContextRef = "Transaction #$txnId (${txn.title})"
                                }
                            )
                        }
                    }
                }
            }

            FixedSizeAdMobBanner(adMobConfig = adMobConfig)
        }
    }

    // Contact Customer Care Dialog
    supportContextRef?.let { refText ->
        AlertDialog(
            onDismissRequest = { supportContextRef = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = SUPPORT_BLUE,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("Customer Care Support", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Need help with your withdrawal or coin transaction?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Reference: $refText",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SUPPORT_BLUE
                    )
                    Text(
                        text = "Support Email: ${adMobConfig.supportEmail}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            supportContextRef = null
                            onOpenSupportChat()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SUPPORT_BLUE),
                        modifier = Modifier.testTag("history_dialog_live_chat_button")
                    ) {
                        Text("Live Chat with Admin")
                    }
                    TextButton(
                        onClick = {
                            val subject = Uri.encode("GK Errow Plaza Support - $refText")
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${adMobConfig.supportEmail}?subject=$subject")
                            }
                            runCatching { context.startActivity(intent) }
                            supportContextRef = null
                        }
                    ) {
                        Text("Email Customer Care")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { supportContextRef = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun TwoColumnHistoryRow(
    primaryTitle: String,
    subtitle: String,
    transactionId: String,
    dateTimeText: String,
    adminNote: String?,
    status: String,
    onCopyTransactionId: () -> Unit,
    onContactCare: () -> Unit
) {
    val palette = LocalPlazaPalette.current
    val (statusFg, statusBg) = when (status.uppercase(Locale.ROOT)) {
        "SUCCESS", "COMPLETED" -> STATUS_SUCCESS_TEXT to STATUS_SUCCESS_BG
        "REJECTED" -> STATUS_REJECTED_TEXT to STATUS_REJECTED_BG
        else -> STATUS_PENDING_TEXT to STATUS_PENDING_BG
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceCard)
            .border(1.dp, palette.pillBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Column 1: Coin/Transaction Details + Transaction ID (with Copy) + Date/Time
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = primaryTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
                maxLines = 2
            )
            if (transactionId.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SUPPORT_BLUE.copy(alpha = 0.08f))
                        .border(1.dp, SUPPORT_BLUE.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onCopyTransactionId)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .testTag("copy_txn_id_$transactionId"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TXN ID: $transactionId",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SUPPORT_BLUE,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy Transaction ID",
                        tint = SUPPORT_BLUE,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = dateTimeText,
                fontSize = 11.sp,
                color = palette.onSurfaceMuted
            )
            if (adminNote != null) {
                Text(
                    text = "Note: $adminNote",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusFg
                )
            }
        }

        // Column 2: Status Badge + Small Contact Customer Care Button
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(statusBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = status.uppercase(Locale.ROOT),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusFg
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SUPPORT_BLUE.copy(alpha = 0.10f))
                    .border(1.dp, SUPPORT_BLUE.copy(alpha = 0.35f), CircleShape)
                    .clickable(onClick = onContactCare)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("contact_customer_care_small_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = "Contact Customer Care",
                    tint = SUPPORT_BLUE,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "Customer Care",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = SUPPORT_BLUE
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(title: String, subtitle: String) {
    val palette = LocalPlazaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surfaceCard)
            .border(1.dp, palette.pillBorder, RoundedCornerShape(22.dp))
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
            contentDescription = null,
            tint = palette.onSurfaceMuted.copy(alpha = 0.55f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.onSurfaceMuted,
            textAlign = TextAlign.Center
        )
    }
}
