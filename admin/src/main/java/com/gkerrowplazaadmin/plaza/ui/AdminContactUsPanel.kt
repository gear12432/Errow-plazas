package com.gkerrowplazaadmin.plaza.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminSupportChatRecord
import java.text.SimpleDateFormat
import java.util.Locale

private val CONTACT_BLUE = Color(0xFF0E74E7)

@Composable
fun AdminContactUsPanel(
    supportChats: List<AdminSupportChatRecord>,
    totalUnreadChats: Long,
    currentSupportEmail: String,
    isBusy: Boolean,
    onOpenChat: (userId: String, userName: String, userEmail: String) -> Unit,
    onSaveSupportEmail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = User Chats, 1 = Support Gmail ID

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tab selector: User Chats | Support Gmail ID
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    val labelText = if (totalUnreadChats > 0L) {
                        "User Chats ($totalUnreadChats new)"
                    } else {
                        "User Chats (${supportChats.size})"
                    }
                    Text(labelText, fontWeight = FontWeight.Bold)
                },
                modifier = Modifier.testTag("admin_contact_tab_chats")
            )

            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = { Text("Support Gmail", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("admin_contact_tab_gmail")
            )
        }

        if (selectedTab == 0) {
            AdminSupportChatsList(
                chats = supportChats,
                onOpenChat = onOpenChat,
                modifier = Modifier.weight(1f)
            )
        } else {
            AdminSupportGmailEditor(
                currentSupportEmail = currentSupportEmail,
                isBusy = isBusy,
                onSaveSupportEmail = onSaveSupportEmail,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AdminSupportChatsList(
    chats: List<AdminSupportChatRecord>,
    onOpenChat: (userId: String, userName: String, userEmail: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    if (chats.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDBEAFE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        tint = CONTACT_BLUE,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "No User Support Chats Yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "When players send messages or photos from Contact Us, their live conversations appear here instantly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(chats, key = { it.id.ifBlank { it.userId } }) { chat ->
            val targetId = chat.id.ifBlank { chat.userId }
            val hasUnread = chat.unreadByAdmin > 0L
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (hasUnread) Color(0xFFEFF6FF) else Color.White)
                    .border(
                        width = if (hasUnread) 1.5.dp else 1.dp,
                        color = if (hasUnread) Color(0xFF93C5FD) else Color(0xFFE2E8F0),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable {
                        onOpenChat(targetId, chat.userName, chat.userEmail)
                    }
                    .padding(14.dp)
                    .testTag("admin_chat_thread_$targetId"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(CONTACT_BLUE.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = CONTACT_BLUE,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = chat.userName.ifBlank { "Player" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = chat.updatedAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    if (chat.userEmail.isNotBlank()) {
                        Text(
                            text = chat.userEmail,
                            fontSize = 11.sp,
                            color = Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val prefix = when (chat.lastSenderRole) {
                            "ADMIN" -> "You: "
                            "BOT" -> "Auto: "
                            else -> ""
                        }
                        Text(
                            text = "$prefix${chat.lastMessageText.ifBlank { "Open conversation" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal,
                            color = if (hasUnread) Color(0xFF0F172A) else Color(0xFF475569),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasUnread) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = chat.unreadByAdmin.toString(),
                                    fontSize = 11.sp,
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

@Composable
private fun AdminSupportGmailEditor(
    currentSupportEmail: String,
    isBusy: Boolean,
    onSaveSupportEmail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var gmailInput by remember { mutableStateOf(currentSupportEmail) }

    LaunchedEffect(currentSupportEmail) {
        gmailInput = currentSupportEmail
    }

    val trimmed = gmailInput.trim()
    val isEmailValid = trimmed.length in 5..120 &&
        trimmed.contains("@") &&
        trimmed.substringAfter("@").contains(".") &&
        !trimmed.contains(" ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Active Support Gmail Status Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFEFF6FF))
                .border(1.4.dp, Color(0xFFBFDBFE), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CONTACT_BLUE.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = CONTACT_BLUE,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ACTIVE USER SUPPORT GMAIL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = CONTACT_BLUE
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = currentSupportEmail.ifBlank { "Not configured" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.testTag("admin_contact_current_email")
                )
            }
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Synced live",
                tint = Color(0xFF16A34A),
                modifier = Modifier.size(22.dp)
            )
        }

        // Gmail ID Editor Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Contact Us Gmail Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "Enter the Gmail ID that users should email when they tap Customer Care or Email Support in GK Errow plaza.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )

            OutlinedTextField(
                value = gmailInput,
                onValueChange = { gmailInput = it.take(120) },
                label = { Text("Support Gmail ID") },
                placeholder = { Text("e.g. yoursupport@gmail.com") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = null,
                        tint = CONTACT_BLUE
                    )
                },
                supportingText = {
                    if (gmailInput.isNotBlank() && !isEmailValid) {
                        Text(
                            text = "Enter a valid Gmail / email address",
                            color = Color(0xFFDC2626)
                        )
                    } else {
                        Text(
                            text = "Updates instantly in User App after saving",
                            color = Color(0xFF15803D)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_contact_gmail_input")
            )

            Button(
                onClick = { onSaveSupportEmail(trimmed) },
                enabled = isEmailValid && !isBusy,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CONTACT_BLUE,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("admin_contact_save_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SAVE GMAIL ID",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Info note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = Color(0xFF64748B),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Where users see this Gmail: Live Support Chat top-bar Email button, Withdrawal History 'Customer Care', and Blocked Account Support.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569)
            )
        }
    }
}
