package com.gkerrowplazaadmin.plaza.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminRewardsConfig

@Composable
fun AdminDailyRewardSettingsScreen(
    config: AdminRewardsConfig,
    isBusy: Boolean,
    onSave: (isEnabled: Boolean, dailyRewards: List<Int>) -> Unit,
    onShowError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var dailyEnabled by remember { mutableStateOf(config.dailyRewardsEnabled) }
    val dayTexts = remember {
        mutableStateListOf(*Array(AdminRewardsConfig.DAILY_REWARD_DAYS) { "" })
    }

    LaunchedEffect(config.dailyRewardsEnabled, config.dailyRewards) {
        dailyEnabled = config.dailyRewardsEnabled
        dayTexts.clear()
        config.toDailyRewardList().forEach { dayTexts.add(it.toString()) }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Toggle Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFDCFCE7)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = Color(0xFF16A34A))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily Reward Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = if (dailyEnabled) "Active on User App" else "Paused on User App",
                    fontSize = 12.sp,
                    color = if (dailyEnabled) Color(0xFF15803D) else Color(0xFFDC2626),
                    fontWeight = FontWeight.Bold
                )
            }
            Switch(
                checked = dailyEnabled,
                onCheckedChange = { dailyEnabled = it },
                modifier = Modifier.testTag("admin_daily_enabled_switch")
            )
        }

        // Seven Separate Editable Day Cards
        for (dayIdx in 0 until AdminRewardsConfig.DAILY_REWARD_DAYS) {
            val isGrandBonus = dayIdx == 6
            val cardBorder = if (isGrandBonus) Color(0xFFF59E0B) else Color(0xFFE2E8F0)
            val cardBg = if (isGrandBonus) Color(0xFFFFFBEB) else Color.White
            val badgeBg = if (isGrandBonus) Color(0xFFFEF3C7) else Color(0xFFDCFCE7)
            val badgeTint = if (isGrandBonus) Color(0xFFB45309) else Color(0xFF15803D)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(if (isGrandBonus) 1.6.dp else 1.2.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Redeem, contentDescription = null, tint = badgeTint)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGrandBonus) "DAY 7 – GRAND BONUS" else "DAY ${dayIdx + 1}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (isGrandBonus) Color(0xFF92400E) else Color(0xFF0F172A)
                    )
                    Text(
                        text = if (isGrandBonus) "Grand Bonus Coin Input" else "Daily Check-In Coin Input",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
                OutlinedTextField(
                    value = dayTexts.getOrNull(dayIdx).orEmpty(),
                    onValueChange = { input ->
                        if (input.length <= 5 && input.all { it.isDigit() } && dayIdx < dayTexts.size) {
                            dayTexts[dayIdx] = input
                        }
                    },
                    label = { Text("Coins") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .width(120.dp)
                        .testTag("admin_daily_reward_day_${dayIdx + 1}_input")
                )
            }
        }

        // Save Settings Button
        Button(
            onClick = {
                val validated = mutableListOf<Int>()
                for (d in 0 until AdminRewardsConfig.DAILY_REWARD_DAYS) {
                    val value = dayTexts.getOrNull(d)?.toIntOrNull()
                    if (value == null || value !in 1..AdminRewardsConfig.MAX_REWARD_COINS) {
                        onShowError("Day ${d + 1} coin reward must be between 1 and ${AdminRewardsConfig.MAX_REWARD_COINS}.")
                        return@Button
                    }
                    validated.add(value)
                }
                onSave(dailyEnabled, validated)
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("admin_save_daily_rewards_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isBusy) "Saving Settings..." else "Save Settings",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
