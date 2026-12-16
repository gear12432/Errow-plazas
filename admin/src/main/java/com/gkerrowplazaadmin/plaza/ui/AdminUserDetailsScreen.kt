package com.gkerrowplazaadmin.plaza.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminBankAccountRecord
import com.gkerrowplazaadmin.plaza.data.AdminUserRecord
import com.gkerrowplazaadmin.plaza.data.AdminWalletTransactionRecord
import com.gkerrowplazaadmin.plaza.data.AdminWithdrawalRecord
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminUserDetailsScreen(
    user: AdminUserRecord,
    bankAccounts: List<AdminBankAccountRecord>,
    withdrawals: List<AdminWithdrawalRecord>,
    transactions: List<AdminWalletTransactionRecord>,
    isBusy: Boolean,
    onToggleBlock: (AdminUserRecord) -> Unit,
    onDeleteUser: (AdminUserRecord) -> Unit,
    onAdjustBalance: (AdminUserRecord, Long, String) -> Unit,
    onOpenUserChat: (AdminUserRecord) -> Unit,
    onReleaseDeviceLock: (String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isBlocked = user.accountStatus == "BLOCKED"
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Withdrawals, 1 = Coin History, 2 = Bank Accounts
    var showWalletDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetDeviceConfirm by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Profile Header Card (Name, Gmail, Active/Blocked Status, Quick Actions)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .border(
                        1.4.dp,
                        if (isBlocked) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName.ifBlank { "Player" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = user.email.ifBlank { user.id },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isBlocked) Color(0xFFFEE2E2) else Color(0xFFDCFCE7))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (isBlocked) "BLOCKED" else "ACTIVE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isBlocked) Color(0xFFDC2626) else Color(0xFF15803D)
                        )
                    }
                }

                // Wallet & Progress Summary Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricPill("Coin Balance", "${user.coinBalance}", Color(0xFFB45309), Color(0xFFFEF3C7), Modifier.weight(1f))
                    DetailMetricPill("Withdrawn", "₹${user.totalWithdrawnRupees}", Color(0xFF15803D), Color(0xFFDCFCE7), Modifier.weight(1f))
                    DetailMetricPill("Level", "LVL ${user.currentLevel}", Color(0xFF0E74E7), Color(0xFFDBEAFE), Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricPill("Total Earned", "${user.totalCoinsEarned} C", Color(0xFF334155), Color(0xFFF1F5F9), Modifier.weight(1f))
                    DetailMetricPill("Referrals", "${user.referralCount} (+${user.referralEarningsCoins} C)", Color(0xFF7C3AED), Color(0xFFF3E8FF), Modifier.weight(1f))
                    DetailMetricPill("Refer Code", user.referralCode.ifBlank { "—" }, Color(0xFF0E74E7), Color(0xFFEFF6FF), Modifier.weight(1f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showWalletDialog = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E74E7)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("user_details_wallet_button")
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Wallet", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onToggleBlock(user) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("user_details_block_button")
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                            contentDescription = null,
                            tint = if (isBlocked) Color(0xFF16A34A) else Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isBlocked) "Unblock" else "Block",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBlocked) Color(0xFF16A34A) else Color(0xFFD97706)
                        )
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("user_details_delete_button")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                    }
                }

                // Live Support Chat button
                OutlinedButton(
                    onClick = { onOpenUserChat(user) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("user_details_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = Color(0xFF0E74E7),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Live Chat with ${user.displayName.ifBlank { "Player" }}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0E74E7)
                    )
                }

                // Device ID Security Info Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "REGISTERED DEVICE ID (1 ACCOUNT / DEVICE)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF64748B)
                        )
                        Text(
                            text = user.deviceId.ifBlank { "Legacy account (no device ID saved)" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            modifier = Modifier.testTag("user_details_device_id")
                        )
                    }
                    if (user.deviceId.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFDBEAFE))
                                    .clickable {
                                        copyTextToClipboard(context, "Device ID", user.deviceId)
                                        onCopiedNotice("Device ID copied!")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("user_details_copy_device_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Device ID",
                                    tint = Color(0xFF0E74E7),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFEF3C7))
                                    .clickable(enabled = !isBusy) { showResetDeviceConfirm = true }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("user_details_unlock_device_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = "Release device sign-up lock",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Filter Tabs: Withdrawal History | Coin History | Bank Accounts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Withdrawals (${withdrawals.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Coin History (${transactions.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Bank (${bankAccounts.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (withdrawals.isEmpty()) {
                    item { EmptyDetailsCard("No withdrawal history for this user yet.") }
                } else {
                    items(withdrawals, key = { it.id }) { wd ->
                        val stColor = when (wd.status) {
                            "SUCCESS" -> Color(0xFF15803D)
                            "REJECTED" -> Color(0xFFDC2626)
                            else -> Color(0xFFB45309)
                        }
                        val stBg = when (wd.status) {
                            "SUCCESS" -> Color(0xFFDCFCE7)
                            "REJECTED" -> Color(0xFFFEE2E2)
                            else -> Color(0xFFFEF3C7)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "₹${wd.amountRupees} (${wd.coinsDeducted} Coins)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(stBg)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(wd.status, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = stColor)
                                }
                            }
                            Text(
                                text = "${wd.payoutMethod}: ${wd.payoutDetails}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF0E74E7),
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEFF6FF))
                                    .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                                    .clickable {
                                        copyTextToClipboard(context, "Transaction ID", wd.id)
                                        onCopiedNotice("Transaction ID copied: ${wd.id}")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TXN ID: ${wd.id}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1D4ED8)
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Transaction ID",
                                    tint = Color(0xFF1D4ED8),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = wd.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }
            }

            1 -> {
                if (transactions.isEmpty()) {
                    item { EmptyDetailsCard("No coin transactions recorded for this user yet.") }
                } else {
                    items(transactions, key = { it.id }) { txn ->
                        val isCredit = txn.coinAmount >= 0L
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = txn.title.ifBlank { txn.transactionType },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = txn.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(
                                text = if (isCredit) "+${txn.coinAmount} Coins" else "${txn.coinAmount} Coins",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isCredit) Color(0xFF15803D) else Color(0xFFDC2626)
                            )
                        }
                    }
                }
            }

            else -> {
                if (bankAccounts.isEmpty()) {
                    item { EmptyDetailsCard("User has not added a bank account yet.") }
                } else {
                    items(bankAccounts, key = { it.id }) { bank ->
                        val fullText = "Holder: ${bank.holderName}\nA/C No: ${bank.accountNumber}\nIFSC: ${bank.ifscCode}\nBank: ${bank.bankName}"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = Color(0xFF0E74E7), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(bank.bankName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFFDBEAFE))
                                        .clickable {
                                            copyTextToClipboard(context, "Bank Account", fullText)
                                            onCopiedNotice("Bank details copied!")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFF0E74E7), modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0E74E7))
                                }
                            }
                            Text("Holder: ${bank.holderName}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                            Text("A/C No: ${bank.accountNumber}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text("IFSC: ${bank.ifscCode}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))
                        }
                    }
                }
            }
        }
    }

    if (showWalletDialog) {
        BalanceUpdateDialog(
            user = user,
            onDismiss = { showWalletDialog = false },
            onConfirm = { delta, note ->
                onAdjustBalance(user, delta, note)
                showWalletDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete User Account?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Permanently remove ${user.displayName} (${user.email}) from Firestore?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(user)
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetDeviceConfirm && user.deviceId.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showResetDeviceConfirm = false },
            title = { Text("Release Device Lock?", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text("Allow another account to sign up on device ${user.deviceId}? This user's existing account will remain intact.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReleaseDeviceLock(user.deviceId)
                        showResetDeviceConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                ) {
                    Text("Release Lock", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDeviceConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailMetricPill(
    label: String,
    value: String,
    textColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 10.sp, color = textColor.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = textColor, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun EmptyDetailsCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF64748B))
    }
}
