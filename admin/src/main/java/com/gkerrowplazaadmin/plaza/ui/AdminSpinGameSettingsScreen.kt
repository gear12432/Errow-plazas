package com.gkerrowplazaadmin.plaza.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminRewardsConfig
import com.gkerrowplazaadmin.plaza.data.AdminSpinSegment
import kotlin.math.cos
import kotlin.math.sin

private data class EditableSpinSection(
    val id: Int,
    val coinsText: String,
    val colorHex: String,
    val enabled: Boolean
)

@Composable
fun AdminSpinGameSettingsScreen(
    config: AdminRewardsConfig,
    isBusy: Boolean,
    onSave: (isEnabled: Boolean, dailyFreeSpins: Long, segments: List<AdminSpinSegment>) -> Unit,
    onShowError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var spinEnabled by remember { mutableStateOf(config.spinEnabled) }
    var spinLimitText by remember { mutableStateOf(config.spinDailyLimit.toString()) }
    var newCoinText by remember { mutableStateOf("") }
    var newColorText by remember { mutableStateOf(AdminRewardsConfig.PRESET_COLORS.first()) }
    var nextSectionId by remember { mutableIntStateOf(1) }
    val sections = remember { mutableStateListOf<EditableSpinSection>() }

    LaunchedEffect(config.spinEnabled, config.spinDailyLimit, config.spinSegmentsList, config.spinValues, config.spinColors) {
        spinEnabled = config.spinEnabled
        spinLimitText = config.spinDailyLimit.toString()
        sections.clear()
        config.toSpinSegments().forEachIndexed { idx, seg ->
            sections.add(
                EditableSpinSection(
                    id = idx + 1,
                    coinsText = seg.coins.toString(),
                    colorHex = seg.colorHex,
                    enabled = seg.enabled
                )
            )
        }
        nextSectionId = sections.size + 1
        newColorText = AdminRewardsConfig.PRESET_COLORS[sections.size % AdminRewardsConfig.PRESET_COLORS.size]
    }

    val previewSegments = remember(sections.toList()) {
        val active = sections
            .filter { it.enabled }
            .mapIndexed { idx, s ->
                val coins = s.coinsText.toIntOrNull()?.coerceIn(1, AdminRewardsConfig.MAX_REWARD_COINS) ?: 0
                val hex = AdminRewardsConfig.normalizeHexColor(s.colorHex)
                    ?: AdminRewardsConfig.DEFAULT_SPIN_COLORS[idx % AdminRewardsConfig.DEFAULT_SPIN_COLORS.size]
                AdminSpinSegment(coins = coins, colorHex = hex, enabled = true)
            }
        active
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
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, tint = Color(0xFF0E74E7))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Spin Game Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = if (spinEnabled) "Active on User App" else "Paused on User App",
                        fontSize = 12.sp,
                        color = if (spinEnabled) Color(0xFF15803D) else Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = spinEnabled,
                    onCheckedChange = { spinEnabled = it },
                    modifier = Modifier.testTag("admin_spin_enabled_switch")
                )
            }

            if (previewSegments.size >= 2) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AdminSpinWheelPreviewCanvas(
                        segments = previewSegments,
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .fillMaxWidth(0.64f)
                            .aspectRatio(1f)
                    )
                }
            } else {
                Text(
                    text = "Enable at least 2 sections to preview the wheel.",
                    fontSize = 12.sp,
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedTextField(
                value = spinLimitText,
                onValueChange = { input ->
                    if (input.length <= 3 && input.all { it.isDigit() }) {
                        spinLimitText = input
                    }
                },
                label = { Text("Daily Free Spins") },
                supportingText = { Text("Enter 0–${AdminRewardsConfig.MAX_DAILY_LIMIT} spins per user per day.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_spin_daily_limit_input")
            )
        }

        // Add New Section Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFBFDBFE), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Add New Section",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1E3A8A)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val previewColor = Color(AdminRewardsConfig.parseHexColorArgb(newColorText))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(previewColor)
                        .border(2.dp, Color(0xFFE2E8F0), CircleShape)
                )
                OutlinedTextField(
                    value = newCoinText,
                    onValueChange = { input ->
                        if (input.length <= 5 && input.all { it.isDigit() }) newCoinText = input
                    },
                    label = { Text("Coin Reward") },
                    placeholder = { Text("e.g. 50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_new_spin_coins_input")
                )
                OutlinedTextField(
                    value = newColorText,
                    onValueChange = { input -> newColorText = input.trim().uppercase().take(7) },
                    label = { Text("Color Hex") },
                    placeholder = { Text("#0E74E7") },
                    singleLine = true,
                    isError = AdminRewardsConfig.normalizeHexColor(newColorText) == null,
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("admin_new_spin_color_input")
                )
            }
            SpinColorSwatchRow(
                selectedHex = newColorText,
                onSelect = { newColorText = it }
            )
            Button(
                onClick = {
                    val coins = newCoinText.toIntOrNull()
                    val hex = AdminRewardsConfig.normalizeHexColor(newColorText)
                    when {
                        sections.size >= AdminRewardsConfig.MAX_SPIN_SEGMENTS ->
                            onShowError("Maximum ${AdminRewardsConfig.MAX_SPIN_SEGMENTS} wheel sections allowed.")
                        coins == null || coins !in 1..AdminRewardsConfig.MAX_REWARD_COINS ->
                            onShowError("Enter a valid coin reward (1–${AdminRewardsConfig.MAX_REWARD_COINS}).")
                        hex == null ->
                            onShowError("Enter a valid hex color like #0E74E7 or tap a color swatch.")
                        else -> {
                            sections.add(
                                EditableSpinSection(
                                    id = nextSectionId++,
                                    coinsText = coins.toString(),
                                    colorHex = hex,
                                    enabled = true
                                )
                            )
                            newCoinText = ""
                            newColorText = AdminRewardsConfig.PRESET_COLORS[sections.size % AdminRewardsConfig.PRESET_COLORS.size]
                        }
                    }
                },
                enabled = sections.size < AdminRewardsConfig.MAX_SPIN_SEGMENTS,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E74E7)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_add_spin_slice_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add New Section", fontWeight = FontWeight.ExtraBold)
            }
        }

        // Editable Wheel Sections List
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
                text = "Wheel Sections (${sections.size}/${AdminRewardsConfig.MAX_SPIN_SEGMENTS})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            HorizontalDivider(color = Color(0xFFE2E8F0))

            sections.forEachIndexed { index, sec ->
                val resolvedColor = Color(AdminRewardsConfig.parseHexColorArgb(sec.colorHex))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (sec.enabled) Color(0xFFF8FAFC) else Color(0xFFF1F5F9))
                        .border(
                            1.dp,
                            if (sec.enabled) Color(0xFFE2E8F0) else Color(0xFFCBD5E1),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(resolvedColor.copy(alpha = if (sec.enabled) 1f else 0.4f))
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (resolvedColor.luminance() > 0.62f) Color(0xFF0F172A) else Color.White
                                )
                            }
                            Text(
                                text = if (sec.enabled) "Enabled" else "Disabled",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sec.enabled) Color(0xFF15803D) else Color(0xFF64748B)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = sec.enabled,
                                onCheckedChange = { checked ->
                                    sections[index] = sec.copy(enabled = checked)
                                },
                                modifier = Modifier.testTag("admin_spin_section_toggle_$index")
                            )
                            IconButton(
                                onClick = {
                                    if (sections.size > 2) sections.removeAt(index)
                                },
                                enabled = sections.size > 2,
                                modifier = Modifier.testTag("admin_remove_spin_slice_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete section ${index + 1}",
                                    tint = if (sections.size > 2) Color(0xFFDC2626) else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = sec.coinsText,
                            onValueChange = { input ->
                                if (input.length <= 5 && input.all { it.isDigit() }) {
                                    sections[index] = sec.copy(coinsText = input)
                                }
                            },
                            label = { Text("Coins") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_spin_value_input_$index")
                        )
                        OutlinedTextField(
                            value = sec.colorHex,
                            onValueChange = { input ->
                                sections[index] = sec.copy(colorHex = input.trim().uppercase().take(7))
                            },
                            label = { Text("Color Hex") },
                            singleLine = true,
                            isError = AdminRewardsConfig.normalizeHexColor(sec.colorHex) == null,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("admin_spin_color_input_$index")
                        )
                    }

                    SpinColorSwatchRow(
                        selectedHex = sec.colorHex,
                        onSelect = { hex -> sections[index] = sec.copy(colorHex = hex) }
                    )
                }
            }
        }

        // Save Settings Button
        Button(
            onClick = {
                val dailyLimit = spinLimitText.toLongOrNull()
                if (dailyLimit == null || dailyLimit !in 0L..AdminRewardsConfig.MAX_DAILY_LIMIT) {
                    onShowError("Daily Free Spins must be between 0 and ${AdminRewardsConfig.MAX_DAILY_LIMIT}.")
                    return@Button
                }
                if (sections.size < 2) {
                    onShowError("Spin wheel needs at least 2 sections.")
                    return@Button
                }
                val validated = mutableListOf<AdminSpinSegment>()
                for ((i, s) in sections.withIndex()) {
                    val coins = s.coinsText.toIntOrNull()
                    if (coins == null || coins !in 1..AdminRewardsConfig.MAX_REWARD_COINS) {
                        onShowError("Section #${i + 1} coin value must be between 1 and ${AdminRewardsConfig.MAX_REWARD_COINS}.")
                        return@Button
                    }
                    val hex = AdminRewardsConfig.normalizeHexColor(s.colorHex)
                    if (hex == null) {
                        onShowError("Section #${i + 1} color must be a valid hex code like #0E74E7.")
                        return@Button
                    }
                    validated.add(AdminSpinSegment(coins = coins, colorHex = hex, enabled = s.enabled))
                }
                if (spinEnabled && validated.count { it.enabled } < 2) {
                    onShowError("Enable at least 2 wheel sections when Spin Game is active.")
                    return@Button
                }
                onSave(spinEnabled, dailyLimit, validated)
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E74E7)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("admin_save_spin_button")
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

@Composable
private fun SpinColorSwatchRow(
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AdminRewardsConfig.PRESET_COLORS.forEach { presetHex ->
            val isSelected = AdminRewardsConfig.normalizeHexColor(selectedHex) == presetHex
            val swatchColor = Color(AdminRewardsConfig.parseHexColorArgb(presetHex))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) Color(0xFF0F172A) else Color.White,
                        shape = CircleShape
                    )
                    .clickable { onSelect(presetHex) }
            )
        }
    }
}

@Composable
private fun AdminSpinWheelPreviewCanvas(
    segments: List<AdminSpinSegment>,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val radius = diameter / 2f - 8.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        val count = segments.size
        val sweep = 360f / count
        val textSizePx = when {
            count >= 11 -> 8.dp.toPx()
            count >= 9 -> 10.dp.toPx()
            else -> 12.dp.toPx()
        }

        drawCircle(color = Color(0xFF0F172A), radius = radius + 7.dp.toPx(), center = center)
        drawCircle(
            color = Color(0xFFF59E0B),
            radius = radius + 4.dp.toPx(),
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )

        segments.forEachIndexed { i, seg ->
            val sliceColor = Color(AdminRewardsConfig.parseHexColorArgb(seg.colorHex))
            val startAngle = i * sweep - 90f - (sweep / 2f)
            drawArc(
                color = sliceColor,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.85f),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            val midAngleDeg = i * sweep - 90f
            val midRad = Math.toRadians(midAngleDeg.toDouble())
            val textDist = radius * 0.64f
            val tx = center.x + (textDist * cos(midRad)).toFloat()
            val ty = center.y + (textDist * sin(midRad)).toFloat()
            labelPaint.color = if (sliceColor.luminance() > 0.62f) Color(0xFF0F172A).toArgb() else Color.White.toArgb()
            labelPaint.textSize = textSizePx
            drawContext.canvas.nativeCanvas.apply {
                save()
                rotate(midAngleDeg + 90f, tx, ty)
                drawText("+${seg.coins}", tx, ty + textSizePx * 0.35f, labelPaint)
                restore()
            }
        }

        drawCircle(color = Color.White, radius = 14.dp.toPx(), center = center)
        drawCircle(color = Color(0xFF0E74E7), radius = 10.dp.toPx(), center = center)

        val pointer = Path().apply {
            moveTo(center.x, center.y - radius + 10.dp.toPx())
            lineTo(center.x - 9.dp.toPx(), center.y - radius - 9.dp.toPx())
            lineTo(center.x + 9.dp.toPx(), center.y - radius - 9.dp.toPx())
            close()
        }
        drawPath(pointer, color = Color(0xFFDC2626))
        drawPath(pointer, color = Color.White, style = Stroke(width = 1.5.dp.toPx()))
    }
}
