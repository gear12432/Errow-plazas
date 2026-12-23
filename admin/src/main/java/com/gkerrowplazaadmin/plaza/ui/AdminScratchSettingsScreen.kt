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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.gkerrowplazaadmin.plaza.data.AdminScratchRewardItem

private data class EditableScratchReward(
    val id: Int,
    val coinsText: String,
    val enabled: Boolean
)

@Composable
fun AdminScratchSettingsScreen(
    config: AdminRewardsConfig,
    isBusy: Boolean,
    onSave: (isEnabled: Boolean, dailyFreeScratch: Long, rewards: List<AdminScratchRewardItem>) -> Unit,
    onShowError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scratchEnabled by remember { mutableStateOf(config.scratchEnabled) }
    var scratchLimitText by remember { mutableStateOf(config.scratchDailyLimit.toString()) }
    var newRewardText by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(1) }
    val items = remember { mutableStateListOf<EditableScratchReward>() }

    LaunchedEffect(config.scratchEnabled, config.scratchDailyLimit, config.scratchRewardItems, config.scratchRewards) {
        scratchEnabled = config.scratchEnabled
        scratchLimitText = config.scratchDailyLimit.toString()
        items.clear()
        config.toScratchRewardItems().forEachIndexed { idx, reward ->
            items.add(
                EditableScratchReward(
                    id = idx + 1,
                    coinsText = reward.coins.toString(),
                    enabled = reward.enabled
                )
            )
        }
        nextId = items.size + 1
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Status & Daily Limit Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFEF3C7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFD97706))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scratch Card Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = if (scratchEnabled) "Active on User App" else "Paused on User App",
                        fontSize = 12.sp,
                        color = if (scratchEnabled) Color(0xFF15803D) else Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = scratchEnabled,
                    onCheckedChange = { scratchEnabled = it },
                    modifier = Modifier.testTag("admin_scratch_enabled_switch")
                )
            }

            OutlinedTextField(
                value = scratchLimitText,
                onValueChange = { input ->
                    if (input.length <= 3 && input.all { it.isDigit() }) scratchLimitText = input
                },
                label = { Text("Daily Free Scratch Cards") },
                supportingText = { Text("Users can scratch up to this many free cards per day (0–${AdminRewardsConfig.MAX_DAILY_LIMIT}).") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_scratch_daily_limit_input")
            )
        }

        // Add Reward Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFFCD34D), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Add Scratch Card Reward",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF92400E)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newRewardText,
                    onValueChange = { input ->
                        if (input.length <= 5 && input.all { it.isDigit() }) newRewardText = input
                    },
                    label = { Text("Coin Reward Value") },
                    placeholder = { Text("e.g. 150") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_new_scratch_reward_input")
                )
                Button(
                    onClick = {
                        val coins = newRewardText.toIntOrNull()
                        when {
                            coins == null || coins !in 1..AdminRewardsConfig.MAX_REWARD_COINS ->
                                onShowError("Enter a valid coin value (1–${AdminRewardsConfig.MAX_REWARD_COINS}).")
                            items.size >= AdminRewardsConfig.MAX_SCRATCH_REWARDS ->
                                onShowError("Maximum ${AdminRewardsConfig.MAX_SCRATCH_REWARDS} scratch rewards allowed.")
                            else -> {
                                items.add(
                                    EditableScratchReward(
                                        id = nextId++,
                                        coinsText = coins.toString(),
                                        enabled = true
                                    )
                                )
                                newRewardText = ""
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("admin_add_scratch_reward_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Editable Rewards List
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Scratch Card Rewards (${items.size}/${AdminRewardsConfig.MAX_SCRATCH_REWARDS})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))

            items.forEachIndexed { idx, reward ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (reward.enabled) Color(0xFFFFFBEB) else Color(0xFFF1F5F9))
                        .border(
                            1.dp,
                            if (reward.enabled) Color(0xFFFCD34D) else Color(0xFFCBD5E1),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = reward.coinsText,
                        onValueChange = { input ->
                            if (input.length <= 5 && input.all { it.isDigit() }) {
                                items[idx] = reward.copy(coinsText = input)
                            }
                        },
                        label = { Text("Coins") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_scratch_reward_input_$idx")
                    )
                    Switch(
                        checked = reward.enabled,
                        onCheckedChange = { checked ->
                            items[idx] = reward.copy(enabled = checked)
                        },
                        modifier = Modifier.testTag("admin_scratch_reward_toggle_$idx")
                    )
                    IconButton(
                        onClick = {
                            if (items.size > 1) items.removeAt(idx)
                        },
                        enabled = items.size > 1,
                        modifier = Modifier.testTag("admin_remove_scratch_reward_$idx")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete reward #${idx + 1}",
                            tint = if (items.size > 1) Color(0xFFDC2626) else Color(0xFF94A3B8)
                        )
                    }
                }
            }
        }

        // Save Settings Button
        Button(
            onClick = {
                val dailyLimit = scratchLimitText.toLongOrNull()
                if (dailyLimit == null || dailyLimit !in 0L..AdminRewardsConfig.MAX_DAILY_LIMIT) {
                    onShowError("Daily Free Scratch Cards must be between 0 and ${AdminRewardsConfig.MAX_DAILY_LIMIT}.")
                    return@Button
                }
                if (items.isEmpty()) {
                    onShowError("Add at least 1 scratch card reward.")
                    return@Button
                }
                val validated = mutableListOf<AdminScratchRewardItem>()
                for ((i, item) in items.withIndex()) {
                    val coins = item.coinsText.toIntOrNull()
                    if (coins == null || coins !in 1..AdminRewardsConfig.MAX_REWARD_COINS) {
                        onShowError("Scratch reward #${i + 1} must be between 1 and ${AdminRewardsConfig.MAX_REWARD_COINS}.")
                        return@Button
                    }
                    validated.add(AdminScratchRewardItem(coins = coins, enabled = item.enabled))
                }
                if (scratchEnabled && validated.none { it.enabled }) {
                    onShowError("Enable at least 1 scratch reward when Scratch Card is active.")
                    return@Button
                }
                onSave(scratchEnabled, dailyLimit, validated)
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("admin_save_scratch_button")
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
