package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.firebase.UserNotificationDoc
import com.example.ui.components.HomeDesignTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationScreen(
    notifications: List<UserNotificationDoc>,
    isLoading: Boolean,
    unreadSupportMessages: Long,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val dateFormatter = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }
    val hasUnread = notifications.any { !it.read }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomeDesignTokens.LightBackground)
            .navigationBarsPadding()
    ) {
        // Blue Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(HomeDesignTokens.PrimaryBlue, HomeDesignTokens.SecondaryBlue)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("notifications_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column {
                        Text(
                            text = "Notifications",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "${notifications.count { !it.read }} unread alerts",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                if (hasUnread) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("notifications_mark_all_read")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Mark all",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HomeDesignTokens.PrimaryBlue)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (unreadSupportMessages > 0L) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFFEFF6FF))
                                .border(1.5.dp, HomeDesignTokens.PrimaryBlue.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenSupportChat)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(HomeDesignTokens.PrimaryBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = Color.White)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Support Reply Received",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HomeDesignTokens.DarkNavy,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "$unreadSupportMessages unread message(s) from Admin Support. Tap to view.",
                                    color = HomeDesignTokens.TextMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                if (notifications.isEmpty() && unreadSupportMessages <= 0L) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.dp, HomeDesignTokens.CardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsNone,
                                    contentDescription = null,
                                    tint = HomeDesignTokens.PrimaryBlue,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "You're all caught up!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = HomeDesignTokens.DarkNavy
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Withdrawal updates, bonus credits, and important alerts from Firebase will show up here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HomeDesignTokens.TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(notifications, key = { it.id }) { item ->
                        val (icon, tint, bg) = when (item.notificationType.uppercase()) {
                            "WITHDRAWAL" -> Triple(Icons.Rounded.AccountBalanceWallet, HomeDesignTokens.Green, HomeDesignTokens.LightGreenBg)
                            "REWARD", "REFERRAL" -> Triple(Icons.Rounded.CardGiftcard, HomeDesignTokens.Orange, Color(0xFFFFF7ED))
                            "NEWS" -> Triple(Icons.Rounded.Campaign, HomeDesignTokens.Purple, Color(0xFFF5F3FF))
                            else -> Triple(Icons.Rounded.Notifications, HomeDesignTokens.PrimaryBlue, Color(0xFFEFF6FF))
                        }
                        val ts = item.createdAt?.toDate()?.time
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (item.read) Color.White else Color(0xFFF0F7FF))
                                .border(
                                    width = if (item.read) 1.dp else 1.5.dp,
                                    color = if (item.read) HomeDesignTokens.CardBorder else HomeDesignTokens.PrimaryBlue.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    if (!item.read && item.id.isNotBlank()) onMarkRead(item.id)
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = HomeDesignTokens.DarkNavy,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!item.read) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(HomeDesignTokens.PrimaryBlue)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.message,
                                    color = Color(0xFF334155),
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                                if (ts != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = dateFormatter.format(Date(ts)),
                                        color = HomeDesignTokens.TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
