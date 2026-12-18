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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.firebase.AnnouncementDoc
import com.example.ui.components.HomeDesignTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NewsScreen(
    announcements: List<AnnouncementDoc>,
    selectedAnnouncement: AnnouncementDoc?,
    isLoading: Boolean,
    onSelectAnnouncement: (AnnouncementDoc?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (selectedAnnouncement != null) {
            onSelectAnnouncement(null)
        } else {
            onBack()
        }
    }
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomeDesignTokens.LightBackground)
            .navigationBarsPadding()
    ) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("news_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Latest News",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Official Errow Plaza announcements",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HomeDesignTokens.PrimaryBlue)
            }
        } else if (announcements.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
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
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = HomeDesignTokens.PrimaryBlue,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "No news posted yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDesignTokens.DarkNavy
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Check back soon for new events, bonus rewards, and official updates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HomeDesignTokens.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(announcements, key = { it.id }) { doc ->
                    val ts = doc.updatedAt?.toDate()?.time ?: doc.createdAt?.toDate()?.time
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .border(1.dp, HomeDesignTokens.CardBorder, RoundedCornerShape(20.dp))
                            .clickable { onSelectAnnouncement(doc) }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ANNOUNCEMENT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = HomeDesignTokens.PrimaryBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEAF4FF))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            if (ts != null) {
                                Text(
                                    text = dateFormatter.format(Date(ts)),
                                    fontSize = 11.sp,
                                    color = HomeDesignTokens.TextMuted
                                )
                            }
                        }
                        Text(
                            text = doc.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = HomeDesignTokens.DarkNavy
                        )
                        Text(
                            text = doc.summary,
                            fontSize = 13.sp,
                            color = Color(0xFF475569),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp
                        )
                        Text(
                            text = "Tap to read more →",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = HomeDesignTokens.PrimaryBlue
                        )
                    }
                }
            }
        }
    }

    selectedAnnouncement?.let { doc ->
        val ts = doc.updatedAt?.toDate()?.time ?: doc.createdAt?.toDate()?.time
        AlertDialog(
            onDismissRequest = { onSelectAnnouncement(null) },
            containerColor = Color.White,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = doc.title,
                        fontWeight = FontWeight.ExtraBold,
                        color = HomeDesignTokens.DarkNavy
                    )
                    if (ts != null) {
                        Text(
                            text = "${doc.authorName.ifBlank { "Errow Plaza Team" }} • ${dateFormatter.format(Date(ts))}",
                            fontSize = 12.sp,
                            color = HomeDesignTokens.TextMuted
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = doc.summary,
                        fontWeight = FontWeight.SemiBold,
                        color = HomeDesignTokens.PrimaryBlue,
                        fontSize = 13.sp
                    )
                    Text(
                        text = doc.body,
                        color = Color(0xFF334155),
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onSelectAnnouncement(null) }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = HomeDesignTokens.PrimaryBlue)
                }
            }
        )
    }
}
