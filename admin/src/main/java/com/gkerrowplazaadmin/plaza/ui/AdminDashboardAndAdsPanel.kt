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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gkerrowplazaadmin.plaza.data.AdminAdMobConfig
import com.gkerrowplazaadmin.plaza.data.AdminSection

@Composable
fun AdminDashboardPanel(
    uiState: AdminUiState,
    onNavigate: (AdminSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Live Overview",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF0F172A)
        )

        // Primary 3 Dashboard KPI Cards requested by user:
        // 1. Total User Accounts
        // 2. Total Withdrawal Pending Count
        // 3. Total Success Withdrawal Count
        DashboardMetricCard(
            title = "Total User Accounts",
            value = uiState.totalUsersCount.toString(),
            subtitle = "${uiState.activeUsersCount} Active • ${uiState.blockedUsersCount} Blocked",
            icon = Icons.Rounded.Group,
            accent = Color(0xFF0E74E7),
            accentBg = Color(0xFFDBEAFE),
            testTag = "dashboard_total_users_card",
            onClick = { onNavigate(AdminSection.USERS) }
        )

        DashboardMetricCard(
            title = "Total Withdrawal Pending",
            value = uiState.pendingWithdrawalsCount.toString(),
            subtitle = "Tap to approve or reject pending payouts",
            icon = Icons.Rounded.HourglassTop,
            accent = Color(0xFFD97706),
            accentBg = Color(0xFFFEF3C7),
            testTag = "dashboard_pending_withdrawals_card",
            onClick = { onNavigate(AdminSection.WITHDRAWALS) }
        )

        DashboardMetricCard(
            title = "Total Success Withdrawals",
            value = uiState.successWithdrawalsCount.toString(),
            subtitle = "Total Paid Out: ₹${uiState.totalPaidOutRupees}",
            icon = Icons.Rounded.CheckCircle,
            accent = Color(0xFF16A34A),
            accentBg = Color(0xFFDCFCE7),
            testTag = "dashboard_success_withdrawals_card",
            onClick = { onNavigate(AdminSection.WITHDRAWALS) }
        )

        // Live AdMob Status Summary Card
        DashboardMetricCard(
            title = "AdMob Ads Master Switch",
            value = if (uiState.adMobConfig.adsEnabled) "ON (Running)" else "OFF (Paused)",
            subtitle = "Tap to toggle ads or edit all 7 Ad Unit IDs",
            icon = Icons.Rounded.Campaign,
            accent = if (uiState.adMobConfig.adsEnabled) Color(0xFF16A34A) else Color(0xFFDC2626),
            accentBg = if (uiState.adMobConfig.adsEnabled) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
            testTag = "dashboard_admob_status_card",
            onClick = { onNavigate(AdminSection.ADMOB) }
        )

        // Live App Update Status Card
        val updatePublished = uiState.updateDiagnostics.publishedStatus || uiState.appSettings.isUpdatePublished
        val liveCode = if (uiState.updateDiagnostics.lastPublishedVersionCode > 0L) {
            uiState.updateDiagnostics.lastPublishedVersionCode
        } else {
            uiState.appSettings.latestVersionCode
        }
        val liveName = uiState.updateDiagnostics.lastPublishedVersionName.ifBlank {
            uiState.appSettings.latestVersionName.ifBlank { "$liveCode.0" }
        }
        val liveForce = uiState.updateDiagnostics.forceUpdate || uiState.appSettings.forceUpdate
        DashboardMetricCard(
            title = "App Update Release",
            value = if (updatePublished) {
                "Published v$liveName (Code $liveCode)"
            } else {
                "No Published Update"
            },
            subtitle = if (updatePublished) {
                "Force Update: ${if (liveForce) "ON" else "OFF"} • Tap to manage"
            } else {
                "Tap to publish a new APK version & download link"
            },
            icon = Icons.Rounded.SystemUpdate,
            accent = if (updatePublished) Color(0xFF0E74E7) else Color(0xFF64748B),
            accentBg = if (updatePublished) Color(0xFFDBEAFE) else Color(0xFFE2E8F0),
            testTag = "dashboard_app_update_card",
            onClick = { onNavigate(AdminSection.APP_UPDATE) }
        )

        // Quick Shortcut Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickShortcutButton(
                label = "Users",
                icon = Icons.Rounded.Group,
                onClick = { onNavigate(AdminSection.USERS) },
                modifier = Modifier.weight(1f)
            )
            QuickShortcutButton(
                label = "Payouts",
                icon = Icons.Rounded.CurrencyRupee,
                onClick = { onNavigate(AdminSection.WITHDRAWALS) },
                modifier = Modifier.weight(1f)
            )
            QuickShortcutButton(
                label = "Update",
                icon = Icons.Rounded.SystemUpdate,
                onClick = { onNavigate(AdminSection.APP_UPDATE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(accentBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF475569),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFF0F172A),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )
        }
    }
}

@Composable
private fun QuickShortcutButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFEFF6FF))
            .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color(0xFF0E74E7), modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E3A8A)
        )
    }
}

@Composable
fun AdminAdMobPanel(
    config: AdminAdMobConfig,
    isBusy: Boolean,
    onSave: (AdminAdMobConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var adsEnabled by remember { mutableStateOf(config.adsEnabled) }
    var appId by remember { mutableStateOf(config.appId) }
    var appOpenId by remember { mutableStateOf(config.appOpenUnitId) }
    var adaptiveBannerId by remember { mutableStateOf(config.anchoredAdaptiveBannerUnitId) }
    var fixedBannerId by remember { mutableStateOf(config.fixedSizeBannerUnitId) }
    var rewardedId by remember { mutableStateOf(config.rewardedUnitId) }
    var interstitialId by remember { mutableStateOf(config.interstitialUnitId) }
    var rewardedInterstitialId by remember { mutableStateOf(config.rewardedInterstitialUnitId) }
    var nativeId by remember { mutableStateOf(config.nativeUnitId) }
    var supportEmail by remember { mutableStateOf(config.supportEmail) }

    LaunchedEffect(config) {
        adsEnabled = config.adsEnabled
        appId = config.appId
        appOpenId = config.appOpenUnitId
        adaptiveBannerId = config.anchoredAdaptiveBannerUnitId
        fixedBannerId = config.fixedSizeBannerUnitId
        rewardedId = config.rewardedUnitId
        interstitialId = config.interstitialUnitId
        rewardedInterstitialId = config.rewardedInterstitialUnitId
        nativeId = config.nativeUnitId
        supportEmail = config.supportEmail
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master Real-Time AdMob ON / OFF Switch Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (adsEnabled) Color(0xFFDCFCE7) else Color(0xFFFEE2E2))
                .border(
                    1.5.dp,
                    if (adsEnabled) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                    RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (adsEnabled) "AdMob Ads: ON" else "AdMob Ads: OFF",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (adsEnabled) Color(0xFF14532D) else Color(0xFF7F1D1D)
                )
                Text(
                    text = if (adsEnabled) {
                        "Ads run in real time inside GK Errow plaza."
                    } else {
                        "All ads are paused in GK Errow plaza immediately."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF334155)
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = adsEnabled,
                onCheckedChange = { checked ->
                    adsEnabled = checked
                    onSave(
                        AdminAdMobConfig(
                            adsEnabled = checked,
                            appId = appId,
                            appOpenUnitId = appOpenId,
                            anchoredAdaptiveBannerUnitId = adaptiveBannerId,
                            fixedSizeBannerUnitId = fixedBannerId,
                            rewardedUnitId = rewardedId,
                            interstitialUnitId = interstitialId,
                            rewardedInterstitialUnitId = rewardedInterstitialId,
                            nativeUnitId = nativeId,
                            supportEmail = supportEmail
                        )
                    )
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF16A34A)
                ),
                modifier = Modifier.testTag("admin_admob_master_switch")
            )
        }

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
                text = "AdMob App ID & 7 Ad Unit IDs",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )

            AdUnitField("AdMob App ID", appId, { appId = it }, "admob_app_id_input")
            AdUnitField("1. App Open Ad Unit ID", appOpenId, { appOpenId = it }, "admob_app_open_input")
            AdUnitField("2. Anchored Adaptive Banner Unit ID", adaptiveBannerId, { adaptiveBannerId = it }, "admob_adaptive_banner_input")
            AdUnitField("3. Fixed Size Banner Unit ID", fixedBannerId, { fixedBannerId = it }, "admob_fixed_banner_input")
            AdUnitField("4. Rewarded Ads Unit ID (Claim Reward)", rewardedId, { rewardedId = it }, "admob_rewarded_input")
            AdUnitField("5. Interstitial Ad Unit ID", interstitialId, { interstitialId = it }, "admob_interstitial_input")
            AdUnitField("6. Rewarded Interstitial Unit ID", rewardedInterstitialId, { rewardedInterstitialId = it }, "admob_rewarded_interstitial_input")
            AdUnitField("7. Native Ad Unit ID", nativeId, { nativeId = it }, "admob_native_input")

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Customer Care Support Email",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            AdUnitField("Support Email (History Contact Button)", supportEmail, { supportEmail = it }, "admin_support_email_input")

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = {
                    onSave(
                        AdminAdMobConfig(
                            adsEnabled = adsEnabled,
                            appId = appId,
                            appOpenUnitId = appOpenId,
                            anchoredAdaptiveBannerUnitId = adaptiveBannerId,
                            fixedSizeBannerUnitId = fixedBannerId,
                            rewardedUnitId = rewardedId,
                            interstitialUnitId = interstitialId,
                            rewardedInterstitialUnitId = rewardedInterstitialId,
                            nativeUnitId = nativeId,
                            supportEmail = supportEmail
                        )
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E74E7)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_admob_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Live AdMob Settings", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun AdUnitField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
