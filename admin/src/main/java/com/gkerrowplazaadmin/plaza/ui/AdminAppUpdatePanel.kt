package com.gkerrowplazaadmin.plaza.ui

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import com.gkerrowplazaadmin.plaza.data.AdminAppSettings
import com.gkerrowplazaadmin.plaza.data.AdminUpdateDiagnostics
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class InspectedApkInfo(
    val fileName: String,
    val fileSizeMb: String,
    val packageName: String,
    val versionCode: Long,
    val versionName: String,
    val matchesUserPackage: Boolean
)

@Composable
fun AdminAppUpdatePanel(
    settings: AdminAppSettings,
    diagnostics: AdminUpdateDiagnostics,
    isBusy: Boolean,
    onPublishUpdate: (
        versionCode: Long,
        versionName: String,
        apkDownloadUrl: String,
        updateMessage: String,
        forceUpdate: Boolean
    ) -> Unit,
    onSaveDraftUpdate: (
        versionCode: Long,
        versionName: String,
        apkDownloadUrl: String,
        updateMessage: String,
        forceUpdate: Boolean
    ) -> Unit,
    onUnpublishUpdate: () -> Unit,
    onVerifyConnection: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var versionName by remember { mutableStateOf(settings.latestVersionName) }
    var versionCodeText by remember { mutableStateOf(settings.latestVersionCode.toString()) }
    var apkDownloadUrl by remember { mutableStateOf(settings.apkDownloadUrl) }
    var updateMessage by remember { mutableStateOf(settings.updateMessage) }
    var forceUpdate by remember { mutableStateOf(settings.forceUpdate) }
    var inspectedApk by remember { mutableStateOf<InspectedApkInfo?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val effectiveVersionCode = if (diagnostics.lastPublishedVersionCode > 0L) {
        diagnostics.lastPublishedVersionCode
    } else {
        settings.latestVersionCode
    }
    val effectiveVersionName = diagnostics.lastPublishedVersionName.ifBlank {
        settings.latestVersionName.ifBlank { "$effectiveVersionCode.0" }
    }
    val effectiveApkUrl = diagnostics.lastPublishedApkUrl.ifBlank { settings.apkDownloadUrl }
    val effectiveForce = diagnostics.forceUpdate || settings.forceUpdate
    val isLive = diagnostics.publishedStatus || settings.isUpdatePublished

    LaunchedEffect(settings, diagnostics.lastPublishedVersionCode, diagnostics.lastPublishedVersionName, diagnostics.lastPublishedApkUrl, diagnostics.forceUpdate) {
        versionName = effectiveVersionName
        versionCodeText = effectiveVersionCode.toString()
        apkDownloadUrl = effectiveApkUrl
        updateMessage = settings.updateMessage
        forceUpdate = effectiveForce
    }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val parsed = inspectSelectedApk(context, uri)
        if (parsed == null) {
            onShowNotice("Could not read APK metadata. Please verify the selected .apk file.")
        } else {
            inspectedApk = parsed
            versionCodeText = parsed.versionCode.toString()
            if (parsed.versionName.isNotBlank()) {
                versionName = parsed.versionName
            }
            validationError = if (!parsed.matchesUserPackage) {
                "Warning: Selected APK package is ${parsed.packageName}, expected com.gkerrowplaza.plaza"
            } else {
                null
            }
            onShowNotice("APK read: v${parsed.versionCode} (${parsed.versionName}). Now add its HTTPS download URL to publish.")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Publication Status Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(if (isLive) Color(0xFFDCFCE7) else Color(0xFFFEF3C7))
                .border(
                    width = 1.4.dp,
                    color = if (isLive) Color(0xFF86EFAC) else Color(0xFFFCD34D),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isLive) Color(0xFF16A34A) else Color(0xFFD97706)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLive) Icons.Rounded.CheckCircle else Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLive) "Published (Live to Users)" else "Draft (Hidden from Users)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLive) Color(0xFF14532D) else Color(0xFF78350F)
                )
                Text(
                    text = if (isLive) {
                        "Live Version: $effectiveVersionName (Code $effectiveVersionCode) • Force: ${if (effectiveForce) "ON" else "OFF"}"
                    } else {
                        "No update dialog is shown to users until you click Publish Update."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF334155)
                )
            }
        }

        // Optional APK File Inspector Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = Color(0xFF0E74E7))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Load Release APK Details (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
            }
            Text(
                text = "Pick a built .apk file to auto-fill Version Name & Version Code and verify the package name, then paste its public HTTPS download link below.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF64748B)
            )
            OutlinedButton(
                onClick = {
                    apkPickerLauncher.launch(
                        arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_pick_apk_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Select Release APK to Read Version", fontWeight = FontWeight.Bold)
            }

            inspectedApk?.let { apk ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (apk.matchesUserPackage) Color(0xFFEFF6FF) else Color(0xFFFEF2F2))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${apk.fileName} (${apk.fileSizeMb})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Package: ${apk.packageName} • Code: ${apk.versionCode} • Name: ${apk.versionName}",
                        fontSize = 11.sp,
                        color = if (apk.matchesUserPackage) Color(0xFF1D4ED8) else Color(0xFFDC2626)
                    )
                }
            }
        }

        // Release Metadata & Publishing Form
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.2.dp, Color(0xFFE2E8F0), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color(0xFF0E74E7))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Release Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = versionName,
                    onValueChange = {
                        validationError = null
                        versionName = it.take(40)
                    },
                    label = { Text("Version Name") },
                    placeholder = { Text("e.g. 3.0") },
                    leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null, tint = Color(0xFF0E74E7)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_update_version_name_input")
                )

                OutlinedTextField(
                    value = versionCodeText,
                    onValueChange = {
                        validationError = null
                        versionCodeText = it.filter(Char::isDigit).take(6)
                    },
                    label = { Text("Version Code") },
                    placeholder = { Text("e.g. 3") },
                    leadingIcon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color(0xFF16A34A)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_update_version_code_input")
                )
            }

            OutlinedTextField(
                value = apkDownloadUrl,
                onValueChange = {
                    validationError = null
                    apkDownloadUrl = it.take(500)
                },
                label = { Text("APK Download URL (HTTPS)") },
                placeholder = { Text("https://example.com/gkerrow-v3.apk") },
                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF0E74E7)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_update_apk_url_input")
            )

            OutlinedTextField(
                value = updateMessage,
                onValueChange = {
                    validationError = null
                    updateMessage = it.take(500)
                },
                label = { Text("Update Message (What's New)") },
                placeholder = { Text("New rewards, faster levels, and bug fixes!") },
                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, tint = Color(0xFF64748B)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_update_message_input")
            )

            // Force Update Toggle Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (forceUpdate) Color(0xFFFEF2F2) else Color(0xFFF8FAFC))
                    .border(
                        1.dp,
                        if (forceUpdate) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (forceUpdate) Color(0xFFDC2626) else Color(0xFF64748B),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (forceUpdate) "Force Update: ON" else "Force Update: OFF",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = if (forceUpdate) {
                                "Users must install before playing."
                            } else {
                                "Users can tap Later for this session."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                Switch(
                    checked = forceUpdate,
                    onCheckedChange = { forceUpdate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFFDC2626)
                    ),
                    modifier = Modifier.testTag("admin_update_force_switch")
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626)
                )
            }

            // Primary Publish Update Button
            Button(
                onClick = {
                    val code = versionCodeText.toLongOrNull()
                    val cleanName = versionName.trim()
                    val cleanUrl = apkDownloadUrl.trim()
                    val cleanMsg = updateMessage.trim()
                    when {
                        code == null || code < 1L -> {
                            validationError = "Enter a valid numeric Android Version Code (1 or higher)."
                        }
                        cleanName.isEmpty() -> {
                            validationError = "Enter a Version Name (e.g. 3.0)."
                        }
                        cleanUrl.isEmpty() || !cleanUrl.startsWith("https://", true) || cleanUrl.length <= 10 -> {
                            validationError = "Enter a valid direct HTTPS APK Download URL starting with https://"
                        }
                        else -> {
                            validationError = null
                            onPublishUpdate(code, cleanName, cleanUrl, cleanMsg, forceUpdate)
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_publish_update_button")
            ) {
                Icon(Icons.Rounded.Publish, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Publish Update", fontWeight = FontWeight.ExtraBold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val code = (versionCodeText.toLongOrNull() ?: settings.latestVersionCode).coerceIn(1L, 100000L)
                        onSaveDraftUpdate(
                            code,
                            versionName.trim().ifBlank { "$code.0" },
                            apkDownloadUrl.trim(),
                            updateMessage.trim(),
                            forceUpdate
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_save_draft_update_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Draft", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                if (isLive) {
                    OutlinedButton(
                        onClick = onUnpublishUpdate,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_unpublish_update_button")
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Unpublish", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Admin Update Diagnostics Card
        AdminUpdateDiagnosticsCard(
            diagnostics = diagnostics,
            isBusy = isBusy,
            onVerifyConnection = onVerifyConnection
        )
    }
}

@Composable
private fun AdminUpdateDiagnosticsCard(
    diagnostics: AdminUpdateDiagnostics,
    isBusy: Boolean,
    onVerifyConnection: () -> Unit
) {
    val publishedAtLabel = remember(diagnostics.publishedAtMillis) {
        diagnostics.publishedAtMillis?.let { millis ->
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
        } ?: "Not recorded yet"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.3.dp, Color(0xFFCBD5E1), RoundedCornerShape(22.dp))
            .padding(16.dp)
            .testTag("admin_update_diagnostics_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = Color(0xFF0E74E7),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Admin Update Diagnostics",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
            }
            Text(
                text = when {
                    diagnostics.isCheckingConnection -> "CHECKING..."
                    diagnostics.firebaseConnected && diagnostics.serverVerified -> "SERVER VERIFIED"
                    diagnostics.firebaseConnected -> "CONNECTED"
                    else -> "ERROR / OFFLINE"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    diagnostics.firebaseConnected -> Color(0xFF16A34A)
                    else -> Color(0xFFDC2626)
                }
            )
        }

        DiagnosticLine(
            label = "Firebase Connection",
            value = buildString {
                append(if (diagnostics.firebaseConnected) "Connected" else "Disconnected")
                if (diagnostics.projectId.isNotBlank()) append(" (${diagnostics.projectId})")
                if (diagnostics.databaseId.isNotBlank()) append("\nDB: ${diagnostics.databaseId}")
                append("\nDoc: ${diagnostics.collectionDocumentPath}")
            },
            valueColor = if (diagnostics.firebaseConnected) Color(0xFF15803D) else Color(0xFFDC2626)
        )
        DiagnosticLine(
            label = "Last Published Version",
            value = diagnostics.lastPublishedVersionName.ifBlank { "None" }
        )
        DiagnosticLine(
            label = "Published Version Code",
            value = if (diagnostics.lastPublishedVersionCode > 0L) {
                diagnostics.lastPublishedVersionCode.toString()
            } else {
                "None"
            }
        )
        DiagnosticLine(
            label = "Published APK URL",
            value = diagnostics.lastPublishedApkUrl.ifBlank { "Not set" }
        )
        DiagnosticLine(
            label = "Published Status",
            value = "published=${diagnostics.publishedStatus} • Force=${if (diagnostics.forceUpdate) "ON" else "OFF"} • At: $publishedAtLabel",
            valueColor = if (diagnostics.publishedStatus) Color(0xFF15803D) else Color(0xFFB45309)
        )
        DiagnosticLine(
            label = "Last Publishing Error",
            value = diagnostics.lastPublishError?.takeIf { it.isNotBlank() } ?: "None",
            valueColor = if (!diagnostics.lastPublishError.isNullOrBlank()) Color(0xFFDC2626) else Color(0xFF475569)
        )
        DiagnosticLine(
            label = "User App Update-Check Status",
            value = diagnostics.userUpdateCheckStatus,
            valueColor = Color(0xFF1D4ED8)
        )

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = onVerifyConnection,
            enabled = !isBusy && !diagnostics.isCheckingConnection,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_verify_update_server_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (diagnostics.isCheckingConnection) "Verifying Firebase Server..." else "Verify Live Firebase Document",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DiagnosticLine(
    label: String,
    value: String,
    valueColor: Color = Color(0xFF0F172A)
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF64748B)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

private fun inspectSelectedApk(context: Context, uri: Uri): InspectedApkInfo? {
    return runCatching {
        var displayName = "release.apk"
        var byteSize = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0) byteSize = cursor.getLong(sizeIdx)
            }
        }
        val tempFile = File.createTempFile("inspect_", ".apk", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (byteSize <= 0L) byteSize = tempFile.length()

            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    tempFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(tempFile.absolutePath, 0)
            } ?: return null

            val vCode = PackageInfoCompat.getLongVersionCode(pkgInfo)
            val vName = pkgInfo.versionName ?: "$vCode.0"
            val pkg = pkgInfo.packageName.orEmpty()
            val mb = String.format(java.util.Locale.US, "%.1f MB", byteSize / (1024.0 * 1024.0))

            InspectedApkInfo(
                fileName = displayName,
                fileSizeMb = mb,
                packageName = pkg,
                versionCode = vCode,
                versionName = vName,
                matchesUserPackage = pkg == "com.gkerrowplaza.plaza"
            )
        } finally {
            tempFile.delete()
        }
    }.getOrNull()
}
