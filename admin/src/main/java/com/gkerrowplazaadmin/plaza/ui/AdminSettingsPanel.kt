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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.gkerrowplazaadmin.plaza.data.AdminAppSettings

@Composable
fun AdminSettingsPanel(
    settings: AdminAppSettings,
    isBusy: Boolean,
    onSave: (AdminAppSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var appName by remember { mutableStateOf(settings.appName) }
    var selectedLogoPreset by remember { mutableStateOf(settings.appLogoPreset) }
    var appLogoUrl by remember { mutableStateOf(settings.appLogoUrl) }
    var coinsPerRupeeText by remember { mutableStateOf(settings.coinsPerRupee.toString()) }
    var minWithdrawalText by remember { mutableStateOf(settings.minWithdrawalRupees.toString()) }
    var maxWithdrawalText by remember { mutableStateOf(settings.maxWithdrawalRupees.toString()) }
    var referralBonusText by remember { mutableStateOf(settings.referralBonusCoins.toString()) }
    var referralShareUrl by remember { mutableStateOf(settings.referralShareUrl) }
    var latestVersionText by remember { mutableStateOf(settings.latestVersionCode.toString()) }
    var apkDownloadUrl by remember { mutableStateOf(settings.apkDownloadUrl) }

    LaunchedEffect(settings) {
        appName = settings.appName
        selectedLogoPreset = settings.appLogoPreset
        appLogoUrl = settings.appLogoUrl
        coinsPerRupeeText = settings.coinsPerRupee.toString()
        minWithdrawalText = settings.minWithdrawalRupees.toString()
        maxWithdrawalText = settings.maxWithdrawalRupees.toString()
        referralBonusText = settings.referralBonusCoins.toString()
        referralShareUrl = settings.referralShareUrl
        latestVersionText = settings.latestVersionCode.toString()
        apkDownloadUrl = settings.apkDownloadUrl
    }

    val coinsPerRs = coinsPerRupeeText.toLongOrNull()?.coerceIn(1L, 100000L) ?: 1000L
    val minRs = minWithdrawalText.toLongOrNull()?.coerceIn(1L, 100000L) ?: 10L
    val maxRs = maxWithdrawalText.toLongOrNull()?.coerceIn(minRs, 1000000L) ?: maxOf(minRs, 100L)
    val refBonusCoins = referralBonusText.toLongOrNull()?.coerceIn(1L, 100000L) ?: AdminAppSettings.DEFAULT_REFERRAL_BONUS_COINS
    val latestVerCode = latestVersionText.toLongOrNull()?.coerceIn(1L, 100000L) ?: AdminAppSettings.DEFAULT_VERSION_CODE

    fun buildCurrentSettings(): AdminAppSettings = AdminAppSettings(
        appName = appName.trim().ifBlank { AdminAppSettings.DEFAULT_APP_NAME },
        appLogoPreset = selectedLogoPreset,
        appLogoUrl = appLogoUrl.trim(),
        coinsPerRupee = coinsPerRs,
        minWithdrawalRupees = minRs,
        maxWithdrawalRupees = maxRs,
        referralBonusCoins = refBonusCoins,
        referralShareUrl = referralShareUrl.trim(),
        latestVersionCode = latestVerCode,
        apkDownloadUrl = apkDownloadUrl.trim()
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // App Version & APK Update Section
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEFF6FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = Color(0xFF0E74E7),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "App Version & APK Update",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE0F2FE))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Live v${settings.latestVersionCode}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0369A1)
                    )
                }
            }
            Text(
                text = "Raise the App Version (e.g. 1 → 2) and add your new APK download URL. Old APK users immediately receive the Update dialog to download the new APK.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )

            OutlinedTextField(
                value = latestVersionText,
                onValueChange = { latestVersionText = it.filter(Char::isDigit).take(6) },
                label = { Text("App Version (e.g. 1, 2, 3...)") },
                leadingIcon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color(0xFF0E74E7)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_version_input")
            )

            OutlinedTextField(
                value = apkDownloadUrl,
                onValueChange = { apkDownloadUrl = it.take(500) },
                label = { Text("Update APK Download URL") },
                placeholder = { Text("https://.../gkerrow-v2.apk") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF16A34A)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_apk_url_input")
            )

            Button(
                onClick = { onSave(buildCurrentSettings()) },
                enabled = !isBusy,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_settings_update_version_button")
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Update Version & APK URL", fontWeight = FontWeight.ExtraBold)
            }
        }

        // App Branding Section (App Name & App Logo)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "App Name & Logo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "Changes update live inside the GK Errow plaza User App.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )

            OutlinedTextField(
                value = appName,
                onValueChange = { appName = it.take(60) },
                label = { Text("App Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_app_name_input")
            )

            Text(
                text = "App Logo Style",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF334155)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminAppSettings.LOGO_PRESETS.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (presetKey, presetLabel) ->
                            val isSelected = selectedLogoPreset == presetKey
                            val icon = when (presetKey) {
                                "GOLD_TROPHY" -> Icons.Rounded.EmojiEvents
                                "ROYAL_BLUE" -> Icons.Rounded.Shield
                                "EMERALD_CROWN" -> Icons.Rounded.AutoAwesome
                                else -> Icons.Rounded.Navigation
                            }
                            val tint = when (presetKey) {
                                "GOLD_TROPHY" -> Color(0xFFD97706)
                                "ROYAL_BLUE" -> Color(0xFF0E74E7)
                                "EMERALD_CROWN" -> Color(0xFF059669)
                                else -> Color(0xFF0F172A)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
                                    .border(
                                        width = if (isSelected) 1.8.dp else 1.dp,
                                        color = if (isSelected) Color(0xFF0E74E7) else Color(0xFFE2E8F0),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedLogoPreset = presetKey }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = presetLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = appLogoUrl,
                onValueChange = { appLogoUrl = it.take(300) },
                label = { Text("Custom Logo Image URL (optional)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_logo_url_input")
            )
        }

        // Coin Conversion & Withdrawal Limits Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Coin Rate & Withdrawal Rules",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )

            OutlinedTextField(
                value = coinsPerRupeeText,
                onValueChange = { coinsPerRupeeText = it.filter(Char::isDigit).take(6) },
                label = { Text("Coins Equal to ₹1 (e.g. 1000)") },
                leadingIcon = { Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = Color(0xFFD97706)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_coins_per_rupee_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = minWithdrawalText,
                    onValueChange = { minWithdrawalText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Min Withdrawal (₹)") },
                    leadingIcon = { Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = Color(0xFF0E74E7)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_settings_min_withdrawal_input")
                )

                OutlinedTextField(
                    value = maxWithdrawalText,
                    onValueChange = { maxWithdrawalText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Max Withdrawal (₹)") },
                    leadingIcon = { Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = Color(0xFF16A34A)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_settings_max_withdrawal_input")
                )
            }

            // Referral Bonus Coins & Share URL Section
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Referral Bonus & Share Link",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "Set how many bonus coins each referral awards and the URL shared when users tap Share.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )

            OutlinedTextField(
                value = referralBonusText,
                onValueChange = { referralBonusText = it.filter(Char::isDigit).take(6) },
                label = { Text("Referral Bonus Coins (e.g. 200)") },
                leadingIcon = { Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = Color(0xFF16A34A)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_referral_bonus_coins_input")
            )

            OutlinedTextField(
                value = referralShareUrl,
                onValueChange = { referralShareUrl = it.take(400) },
                label = { Text("App / Referral Share URL") },
                placeholder = { Text("https://play.google.com/store/apps/details?id=...") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF0E74E7)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_settings_referral_share_url_input")
            )

            // Live User App Preview Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFEFF6FF))
                    .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Live Preview in User App:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E3A8A)
                )
                Text(
                    text = "$coinsPerRs Coins = ₹1  •  Referral Bonus: +$refBonusCoins Coins",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0E74E7)
                )
                Text(
                    text = "Minimum: ₹$minRs (${minRs * coinsPerRs} Coins)  •  Maximum: ₹$maxRs (${maxRs * coinsPerRs} Coins)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1E40AF)
                )
                if (referralShareUrl.trim().isNotBlank()) {
                    Text(
                        text = "Share URL: ${referralShareUrl.trim()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF15803D),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = { onSave(buildCurrentSettings()) },
                enabled = !isBusy,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E74E7)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_settings_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save App Settings Live", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
