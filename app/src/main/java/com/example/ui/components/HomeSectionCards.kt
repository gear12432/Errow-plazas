package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.firebase.AnnouncementDoc
import com.example.firebase.LeaderboardEntryDoc
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReferPromoBannerCard(
    referralBonusCoins: Int,
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(98.dp)
            .shadow(10.dp, RoundedCornerShape(18.dp), spotColor = Color(0xFF4C1D95).copy(alpha = 0.35f))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1F2A8C), Color(0xFF5B23D8), Color(0xFF4338CA))
                )
            )
            .clickable(onClick = onInviteClick)
            .testTag("home_refer_banner_card")
    ) {
        // Subtle glowing stars & light aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x55FFD54F), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.55f),
                    radius = size.height * 1.1f
                ),
                radius = size.height * 1.1f,
                center = Offset(size.width * 0.22f, size.height * 0.55f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x44A855F7), Color.Transparent),
                    center = Offset(size.width * 0.65f, size.height * 0.15f),
                    radius = size.height * 0.9f
                ),
                radius = size.height * 0.9f,
                center = Offset(size.width * 0.65f, size.height * 0.15f)
            )
            val sparkles = listOf(
                Offset(size.width * 0.36f, size.height * 0.22f),
                Offset(size.width * 0.45f, size.height * 0.78f),
                Offset(size.width * 0.72f, size.height * 0.20f),
                Offset(size.width * 0.88f, size.height * 0.18f),
                Offset(size.width * 0.93f, size.height * 0.82f)
            )
            sparkles.forEach { pos ->
                drawCircle(Color(0xCCFFE082), radius = 3.5f, center = pos)
            }
        }

        // Left overflowing treasure chest art with soft right fade into purple banner
        Box(
            modifier = Modifier
                .width(122.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Black,
                            0.72f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_treasure_chest_banner_1797611134249),
                contentDescription = "Treasure Chest Bonus",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.28f
                        scaleY = 1.28f
                    }
            )
        }

        // Center copy + Right bright yellow Invite Now button
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 104.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Get Extra Coins",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Invite Your Friends",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD83B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "+$referralBonusCoins bonus coins",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .shadow(6.dp, RoundedCornerShape(50), spotColor = Color(0xFFFFB900).copy(alpha = 0.55f))
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFFE94D), Color(0xFFFFB900))
                        )
                    )
                    .clickable(onClick = onInviteClick)
                    .testTag("home_invite_now_button")
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Invite Now",
                        color = Color(0xFF0E1B43),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF0E1B43),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DailyLoginBonusCard(
    nextRewardCoins: Int,
    isClaimedToday: Boolean,
    isClaiming: Boolean,
    dailyStreakCount: Int,
    onClaimNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(5.dp, RoundedCornerShape(18.dp), spotColor = HomeDesignTokens.Green.copy(alpha = 0.16f))
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFE0FBE8), Color(0xFFEEFCF3))
                )
            )
            .border(1.2.dp, Color(0xFFB5EDC6), RoundedCornerShape(18.dp))
            .clickable(enabled = !isClaiming) { onClaimNow() }
            .testTag("home_daily_login_bonus_card")
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlossyGiftBoxIcon(
            boxColorStart = Color(0xFFFF4D4D),
            boxColorEnd = Color(0xFFD91E2E),
            ribbonColor = Color(0xFFFFD54F),
            size = 44.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Daily Login Bonus",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0E1B43),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = if (isClaimedToday) {
                    "Day $dailyStreakCount bonus claimed today!"
                } else {
                    "Collect free $nextRewardCoins Coins today!"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1F3B2E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .shadow(
                    elevation = if (isClaimedToday) 0.dp else 5.dp,
                    shape = RoundedCornerShape(50),
                    spotColor = HomeDesignTokens.Green.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(50))
                .background(
                    if (isClaimedToday) Brush.horizontalGradient(listOf(Color(0xFFCFF6DB), Color(0xFFCFF6DB)))
                    else Brush.verticalGradient(listOf(Color(0xFF1FD374), Color(0xFF0EA657)))
                )
                .clickable(enabled = !isClaiming && !isClaimedToday) { onClaimNow() }
                .testTag("home_claim_daily_bonus_button")
                .padding(horizontal = 13.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isClaiming) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else if (isClaimedToday) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = HomeDesignTokens.GreenDark,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Claimed",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HomeDesignTokens.GreenDark,
                        maxLines = 1
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Claim Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TopPlayersLeaderboardCompactCard(
    entries: List<LeaderboardEntryDoc>,
    currentUserId: String,
    isLoading: Boolean,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = HomeDesignTokens.DarkNavy.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE3ECF8), RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                GlossyTrophyIcon(size = 17.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Top Players",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDesignTokens.DarkNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "View All",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDesignTokens.PrimaryBlue,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 3.dp, vertical = 2.dp)
                    .testTag("home_leaderboard_view_all")
            )
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = HomeDesignTokens.PrimaryBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Play to claim #1 rank!",
                    fontSize = 11.sp,
                    color = HomeDesignTokens.TextMuted,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            entries.take(3).forEachIndexed { idx, entry ->
                val rank = idx + 1
                val medalColors = when (rank) {
                    1 -> listOf(Color(0xFFFFEE58), Color(0xFFF59E0B))
                    2 -> listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
                    else -> listOf(Color(0xFFFBBF24), Color(0xFFB45309))
                }
                val isMe = entry.userId == currentUserId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isMe) Color(0xFFEAF4FF) else Color.Transparent)
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(medalColors)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rank.toString(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    RemoteAvatarImage(
                        photoUrl = entry.photoUrl,
                        displayName = entry.displayName,
                        size = 22.dp,
                        borderColor = medalColors.last().copy(alpha = 0.55f)
                    )
                    Text(
                        text = entry.displayName.ifBlank { "Player" },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = HomeDesignTokens.DarkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFFF8E1))
                            .border(0.6.dp, Color(0xFFFFE082), CircleShape)
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    ) {
                        GlossyGoldCoinIcon(size = 10.dp)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = entry.totalCoinsEarned.toString(),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF8D5200),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LatestNewsCompactCard(
    latestAnnouncement: AnnouncementDoc?,
    isLoading: Boolean,
    onReadNews: (AnnouncementDoc) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = HomeDesignTokens.DarkNavy.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE3ECF8), RoundedCornerShape(18.dp))
            .clickable(enabled = latestAnnouncement != null) {
                if (latestAnnouncement != null) onReadNews(latestAnnouncement)
            }
            .testTag("home_latest_news_card")
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                GlossyMegaphoneIcon(size = 17.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Latest News",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDesignTokens.DarkNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "View All",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDesignTokens.PrimaryBlue,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 3.dp, vertical = 2.dp)
                    .testTag("home_news_view_all")
            )
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = HomeDesignTokens.PrimaryBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else if (latestAnnouncement == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlossyMegaphoneIcon(size = 34.dp)
                Text(
                    text = "No news posted yet. Admin updates appear here.",
                    fontSize = 10.sp,
                    color = HomeDesignTokens.TextMuted,
                    lineHeight = 14.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            val ts = latestAnnouncement.updatedAt?.toDate()?.time
                ?: latestAnnouncement.createdAt?.toDate()?.time
            val timeLabel = remember(ts) { formatRelativeNewsTime(ts) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF3F8FF)),
                    contentAlignment = Alignment.Center
                ) {
                    GlossyMegaphoneIcon(size = 34.dp)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = latestAnnouncement.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HomeDesignTokens.DarkNavy,
                        lineHeight = 14.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = HomeDesignTokens.TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun formatRelativeNewsTime(timestampMillis: Long?): String {
    if (timestampMillis == null) return ""
    val diffMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "$mins min ago"
        hours < 24L -> "$hours ${if (hours == 1L) "hour" else "hours"} ago"
        days < 7L -> "$days ${if (days == 1L) "day" else "days"} ago"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
    }
}
