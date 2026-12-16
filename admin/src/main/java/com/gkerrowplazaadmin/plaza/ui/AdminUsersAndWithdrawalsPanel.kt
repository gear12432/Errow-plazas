package com.gkerrowplazaadmin.plaza.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminUserRecord
import com.gkerrowplazaadmin.plaza.data.AdminWithdrawalRecord
import java.text.SimpleDateFormat
import java.util.Locale

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun AdminUsersPanel(
    users: List<AdminUserRecord>,
    isBusy: Boolean,
    onViewUserDetails: (AdminUserRecord) -> Unit,
    onToggleBlock: (AdminUserRecord) -> Unit,
    onDeleteUser: (AdminUserRecord) -> Unit,
    onAdjustBalance: (AdminUserRecord, Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var balanceDialogUser by remember { mutableStateOf<AdminUserRecord?>(null) }
    var deleteConfirmUser by remember { mutableStateOf<AdminUserRecord?>(null) }

    val filtered = remember(users, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.displayName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.id.lowercase().contains(q)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search user by name or email") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("admin_user_search_input")
        )

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No user accounts found yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF64748B)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id.ifBlank { it.userId } }) { user ->
                    CompactUserRowCard(
                        user = user,
                        isBusy = isBusy,
                        onOpenWalletDialog = { balanceDialogUser = user },
                        onToggleBlock = { onToggleBlock(user) },
                        onViewDetails = { onViewUserDetails(user) },
                        onDeleteRequest = { deleteConfirmUser = user }
                    )
                }
            }
        }
    }

    balanceDialogUser?.let { target ->
        BalanceUpdateDialog(
            user = target,
            onDismiss = { balanceDialogUser = null },
            onConfirm = { delta, note ->
                onAdjustBalance(target, delta, note)
                balanceDialogUser = null
            }
        )
    }

    deleteConfirmUser?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmUser = null },
            title = { Text("Delete User Account?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Permanently remove ${target.displayName} (${target.email}) from Firestore?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUser(target)
                        deleteConfirmUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmUser = null }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Compact single-strip User Card showing User Name, Gmail, ACTIVE/BLOCKED status pill,
 * and a 3-dot menu icon that opens a small popup menu with Wallet, Block/Unblock, View, and Delete icons.
 */
@Composable
private fun CompactUserRowCard(
    user: AdminUserRecord,
    isBusy: Boolean,
    onOpenWalletDialog: () -> Unit,
    onToggleBlock: () -> Unit,
    onViewDetails: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val isBlocked = user.accountStatus == "BLOCKED"
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(
                width = 1.1.dp,
                color = if (isBlocked) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onViewDetails() }
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.displayName.ifBlank { "Player" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = user.email.ifBlank { user.id },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isBlocked) Color(0xFFFEE2E2) else Color(0xFFDCFCE7))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isBlocked) "BLOCKED" else "ACTIVE",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isBlocked) Color(0xFFDC2626) else Color(0xFF15803D)
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                enabled = !isBusy,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("user_menu_button_${user.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "User actions",
                    tint = Color(0xFF334155)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFF0E74E7)
                        )
                    },
                    text = { Text("Wallet", fontWeight = FontWeight.SemiBold) },
                    onClick = {
                        menuExpanded = false
                        onOpenWalletDialog()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = if (isBlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                            contentDescription = null,
                            tint = if (isBlocked) Color(0xFF16A34A) else Color(0xFFD97706)
                        )
                    },
                    text = {
                        Text(
                            text = if (isBlocked) "Unblock" else "Block",
                            fontWeight = FontWeight.SemiBold,
                            color = if (isBlocked) Color(0xFF16A34A) else Color(0xFFD97706)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleBlock()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = Color(0xFF0F172A)
                        )
                    },
                    text = { Text("View Details", fontWeight = FontWeight.SemiBold) },
                    onClick = {
                        menuExpanded = false
                        onViewDetails()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = Color(0xFFDC2626)
                        )
                    },
                    text = {
                        Text(
                            text = "Delete",
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFDC2626)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDeleteRequest()
                    }
                )
            }
        }
    }
}

@Composable
fun BalanceUpdateDialog(
    user: AdminUserRecord,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    var coinsText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var isCredit by remember { mutableStateOf(true) }
    val amount = coinsText.toLongOrNull() ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Balance: ${user.displayName}", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current Balance: ${user.coinBalance} Coins", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isCredit,
                        onClick = { isCredit = true },
                        label = { Text("+ Credit") }
                    )
                    FilterChip(
                        selected = !isCredit,
                        onClick = { isCredit = false },
                        label = { Text("- Debit") }
                    )
                }
                OutlinedTextField(
                    value = coinsText,
                    onValueChange = { coinsText = it.filter(Char::isDigit).take(7) },
                    label = { Text("Coins Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(100) },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (amount > 0L) {
                        val delta = if (isCredit) amount else -amount
                        onConfirm(delta, noteText)
                    }
                },
                enabled = amount > 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCredit) Color(0xFF16A34A) else Color(0xFFD97706)
                )
            ) {
                Text(if (isCredit) "Credit Coins" else "Debit Coins", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminWithdrawalsPanel(
    withdrawals: List<AdminWithdrawalRecord>,
    isBusy: Boolean,
    onUpdateWithdrawal: (AdminWithdrawalRecord, String, String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("ALL") }
    var editingItem by remember { mutableStateOf<AdminWithdrawalRecord?>(null) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    val (filtered, showingCrossTabMatches) = remember(withdrawals, filterStatus, searchQuery) {
        val statusFiltered = if (filterStatus == "ALL") {
            withdrawals
        } else {
            withdrawals.filter { it.status == filterStatus }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            statusFiltered to false
        } else {
            fun matchesQuery(wd: AdminWithdrawalRecord): Boolean =
                wd.id.lowercase().contains(q) ||
                    wd.userName.lowercase().contains(q) ||
                    wd.userEmail.lowercase().contains(q) ||
                    wd.bankAccountNumber.lowercase().contains(q) ||
                    wd.payoutDetails.lowercase().contains(q)

            val tabMatches = statusFiltered.filter(::matchesQuery)
            if (tabMatches.isNotEmpty() || filterStatus == "ALL") {
                tabMatches to false
            } else {
                // If admin typed a Transaction ID while on another status tab, surface exact matches across all statuses
                val globalMatches = withdrawals.filter(::matchesQuery)
                globalMatches to globalMatches.isNotEmpty()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Transaction ID Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search withdrawals") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.testTag("admin_withdrawal_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            placeholder = { Text("Search by Transaction ID, name, or email") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
                .testTag("admin_withdrawal_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "PENDING", "SUCCESS", "REJECTED").forEach { tab ->
                FilterChip(
                    selected = filterStatus == tab,
                    onClick = { filterStatus = tab },
                    label = { Text(tab, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
            }
        }

        if (showingCrossTabMatches) {
            Text(
                text = "Showing matching Transaction ID across all statuses",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0E74E7),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
            )
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "No withdrawal found for \"${searchQuery.trim()}\"."
                    } else {
                        "No withdrawal requests in this view."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF64748B)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { wd ->
                    val statusColor = when (wd.status) {
                        "SUCCESS" -> Color(0xFF15803D)
                        "REJECTED" -> Color(0xFFDC2626)
                        else -> Color(0xFFB45309)
                    }
                    val statusBg = when (wd.status) {
                        "SUCCESS" -> Color(0xFFDCFCE7)
                        "REJECTED" -> Color(0xFFFEE2E2)
                        else -> Color(0xFFFEF3C7)
                    }

                    val hasStructuredBank = wd.bankAccountNumber.isNotBlank() || wd.bankHolderName.isNotBlank()
                    val fullCopyText = if (hasStructuredBank) {
                        buildString {
                            append("Holder: ${wd.bankHolderName}\n")
                            append("A/C No: ${wd.bankAccountNumber}\n")
                            append("IFSC: ${wd.bankIfscCode}\n")
                            append("Bank: ${wd.bankName}")
                        }
                    } else {
                        "${wd.payoutMethod}: ${wd.payoutDetails}"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                            .clickable { editingItem = wd }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "₹${wd.amountRupees} (${wd.coinsDeducted} Coins)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(statusBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = wd.status,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusColor
                                )
                            }
                        }

                        Text(
                            text = "${wd.userName} • ${wd.userEmail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155),
                            fontWeight = FontWeight.SemiBold
                        )

                        // Transaction ID row with one-tap Copy
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFEFF6FF))
                                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(10.dp))
                                .clickable {
                                    copyTextToClipboard(context, "Transaction ID", wd.id)
                                    onCopiedNotice("Transaction ID copied: ${wd.id}")
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("admin_copy_txn_id_${wd.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TXN ID: ${wd.id}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8)
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Transaction ID",
                                tint = Color(0xFF1D4ED8),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        // Structured Bank Details Box with one-tap Copy Bank Details
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(14.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = Color(0xFF0E74E7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (hasStructuredBank) "Bank Details" else wd.payoutMethod,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0E74E7)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFFDBEAFE))
                                        .clickable {
                                            copyTextToClipboard(context, "Bank Details", fullCopyText)
                                            onCopiedNotice("Bank details copied to clipboard!")
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("copy_bank_details_${wd.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Bank Details",
                                        tint = Color(0xFF0E74E7),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Copy Details",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0E74E7)
                                    )
                                }
                            }

                            if (hasStructuredBank) {
                                Text("Holder: ${wd.bankHolderName}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold)
                                Text("A/C No: ${wd.bankAccountNumber}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
                                Text("IFSC: ${wd.bankIfscCode}  •  ${wd.bankName}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF334155))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    SmallCopyPill(
                                        label = "Copy A/C",
                                        onClick = {
                                            copyTextToClipboard(context, "Account Number", wd.bankAccountNumber)
                                            onCopiedNotice("Account Number copied!")
                                        }
                                    )
                                    SmallCopyPill(
                                        label = "Copy IFSC",
                                        onClick = {
                                            copyTextToClipboard(context, "IFSC Code", wd.bankIfscCode)
                                            onCopiedNotice("IFSC Code copied!")
                                        }
                                    )
                                }
                            } else {
                                Text(
                                    text = wd.payoutDetails,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Text(
                            text = wd.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B)
                        )
                        if (wd.adminNote.isNotBlank()) {
                            Text(
                                text = "Note: ${wd.adminNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475569)
                            )
                        }

                        if (wd.status == "PENDING") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onUpdateWithdrawal(wd, "SUCCESS", "Paid via ${wd.payoutMethod}") },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Text("Approve (Success)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { editingItem = wd },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Text("Update / Reject", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { wd ->
        WithdrawalStatusDialog(
            withdrawal = wd,
            onDismiss = { editingItem = null },
            onSave = { newStatus, note ->
                onUpdateWithdrawal(wd, newStatus, note)
                editingItem = null
            }
        )
    }
}

@Composable
private fun SmallCopyPill(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = label,
            tint = Color(0xFF334155),
            modifier = Modifier.size(11.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
    }
}

@Composable
private fun WithdrawalStatusDialog(
    withdrawal: AdminWithdrawalRecord,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(withdrawal.status) }
    var note by remember { mutableStateOf(withdrawal.adminNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Withdrawal ₹${withdrawal.amountRupees}", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${withdrawal.payoutMethod}: ${withdrawal.payoutDetails}", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Rejecting a PENDING request automatically refunds ${withdrawal.coinsDeducted} Coins to the user.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PENDING", "SUCCESS", "REJECTED").forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(180) },
                    label = { Text("Admin Note / UTR Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedStatus, note) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E74E7))
            ) {
                Text("Save Status", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
