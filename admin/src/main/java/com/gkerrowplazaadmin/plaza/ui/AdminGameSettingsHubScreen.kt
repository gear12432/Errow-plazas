package com.gkerrowplazaadmin.plaza.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminGameSettingsSubScreen
import com.gkerrowplazaadmin.plaza.data.AdminRewardsConfig
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminGameSettingsHubScreen(
    config: AdminRewardsConfig,
    onOpenSubScreen: (AdminGameSettingsSubScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val spinSegments = remember(config) { config.toSpinSegments() }
    val activeSpinCount = remember(spinSegments) { spinSegments.count { it.enabled } }
    val scratchItems = remember(config) { config.toScratchRewardItems() }
    val activeScratchCount = remember(scratchItems) { scratchItems.count { it.enabled } }
    val dailyRewards = remember(config) { config.toDailyRewardList() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0B1F3A))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Game Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "Configure Spin Wheel, Scratch Card & Daily Rewards. Changes sync to User App in real time via Firebase.",
                    fontSize = 12.sp,
                    color = Color(0xFFBFDBFE)
                )
            }
        }

        // Card 1: Spin Game Settings
        GameSettingsHubCard(
            title = "Spin Game Settings",
            subtitle = "Wheel sections, colors, coin values & daily free spins",
            isEnabled = config.spinEnabled,
            statsLine = "$activeSpinCount/${spinSegments.size} Active Slices  •  ${config.spinDailyLimit} Free Spins/Day",
            updatedText = formatUpdatedAt(config.spinUpdatedAt ?: config.updatedAt),
            icon = Icons.Rounded.Casino,
            accentColor = Color(0xFF0E74E7),
            accentSoft = Color(0xFFEFF6FF),
            buttonLabel = "Configure Spin Wheel",
            cardTag = "game_settings_card_spin",
            buttonTag = "game_settings_open_spin_button",
            onClick = { onOpenSubScreen(AdminGameSettingsSubScreen.SPIN) }
        )

        // Card 2: Scratch Card Settings
        GameSettingsHubCard(
            title = "Scratch Card Settings",
            subtitle = "Random coin pool, enable/disable rewards & daily free cards",
            isEnabled = config.scratchEnabled,
            statsLine = "$activeScratchCount/${scratchItems.size} Active Rewards  •  ${config.scratchDailyLimit} Free Cards/Day",
            updatedText = formatUpdatedAt(config.scratchUpdatedAt ?: config.updatedAt),
            icon = Icons.Rounded.AutoAwesome,
            accentColor = Color(0xFFD97706),
            accentSoft = Color(0xFFFEF3C7),
            buttonLabel = "Configure Scratch Card",
            cardTag = "game_settings_card_scratch",
            buttonTag = "game_settings_open_scratch_button",
            onClick = { onOpenSubScreen(AdminGameSettingsSubScreen.SCRATCH) }
        )

        // Card 3: Daily Reward Settings
        GameSettingsHubCard(
            title = "Daily Reward Settings",
            subtitle = "Configure all 7 check-in streak days & Day 7 Grand Bonus",
            isEnabled = config.dailyRewardsEnabled,
            statsLine = "Day 1: ${dailyRewards.first()} Coins  •  Day 7 Bonus: ${dailyRewards.last()} Coins",
            updatedText = formatUpdatedAt(config.dailyUpdatedAt ?: config.updatedAt),
            icon = Icons.Rounded.CalendarMonth,
            accentColor = Color(0xFF16A34A),
            accentSoft = Color(0xFFDCFCE7),
            buttonLabel = "Configure Daily Rewards",
            cardTag = "game_settings_card_daily",
            buttonTag = "game_settings_open_daily_button",
            onClick = { onOpenSubScreen(AdminGameSettingsSubScreen.DAILY_REWARD) }
        )

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun GameSettingsHubCard(
    title: String,
    subtitle: String,
    isEnabled: Boolean,
    statsLine: String,
    updatedText: String,
    icon: ImageVector,
    accentColor: Color,
    accentSoft: Color,
    buttonLabel: String,
    cardTag: String,
    buttonTag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(cardTag),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isEnabled) Color(0xFFDCFCE7) else Color(0xFFFEE2E2))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isEnabled) "LIVE" else "PAUSED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isEnabled) Color(0xFF15803D) else Color(0xFFDC2626)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = statsLine,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = updatedText,
                fontSize = 11.sp,
                color = Color(0xFF64748B)
            )
        }

        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(buttonTag)
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text = buttonLabel, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
        }
    }
}

private fun formatUpdatedAt(timestamp: Timestamp?): String {
    if (timestamp == null) return "Using default config • Save once to publish live"
    val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    return "Last synced: ${fmt.format(timestamp.toDate())}"
}
