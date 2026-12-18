package com.example.game

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.core.content.pm.PackageInfoCompat
import com.example.firebase.AppSettingsDoc
import com.example.firebase.AppUpdateConfigMapper
import com.example.firebase.PublishedAppUpdateDoc

@Immutable
data class InstalledAppVersion(
    val versionCode: Long,
    val versionName: String,
    val packageName: String = AppSettingsDoc.USER_APP_PACKAGE
)

@Immutable
data class AppUpdateEvaluation(
    val shouldShowDialog: Boolean = false,
    val appName: String = AppSettingsDoc.DEFAULT_APP_NAME,
    val packageName: String = AppSettingsDoc.USER_APP_PACKAGE,
    val installedVersionCode: Long = 1L,
    val installedVersionName: String = "1.0",
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val apkDownloadUrl: String = "",
    val isDirectHttpsLink: Boolean = false,
    val updateMessage: String = "",
    val isForceUpdate: Boolean = false,
    val isPublished: Boolean = false,
    val sourcePath: String = "app_config/app_update",
    val updateCheckStatus: String = "Checking for updates..."
)

object AppUpdateEvaluator {

    /**
     * Reads the actual installed Android PackageInfo versionCode, versionName & packageName at runtime.
     * Never relies on hardcoded compile-time constants for version comparison.
     */
    fun readInstalledAppVersion(context: Context): InstalledAppVersion {
        return try {
            val pm = context.packageManager
            val pkgName = context.packageName
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkgName, 0)
            }
            val code = PackageInfoCompat.getLongVersionCode(packageInfo).coerceAtLeast(1L)
            val name = packageInfo.versionName?.trim()?.takeIf { it.isNotEmpty() } ?: "$code.0"
            InstalledAppVersion(
                versionCode = code,
                versionName = name,
                packageName = pkgName
            )
        } catch (_: Exception) {
            InstalledAppVersion(
                versionCode = 1L,
                versionName = "1.0",
                packageName = AppSettingsDoc.USER_APP_PACKAGE
            )
        }
    }

    fun normalizeDownloadUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        return when {
            trimmed.isEmpty() -> ""
            trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> ""
        }
    }

    fun isDirectHttpsApkUrl(rawUrl: String): Boolean {
        val normalized = normalizeDownloadUrl(rawUrl)
        if (!normalized.startsWith("https://", ignoreCase = true)) return false
        val parsed = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        val host = parsed.host?.trim().orEmpty()
        return host.contains('.') && !normalized.contains(' ')
    }

    /**
     * Compares numeric Android versionCodes only (never compares versionName strings).
     * Prefers /app_config/app_update when present, falling back cleanly to legacy /app_config/settings.
     * Dialog shows ONLY when published == true, targetPackage matches, latestVersionCode > installedVersionCode,
     * and APK URL is a valid HTTPS URL.
     */
    fun evaluate(
        settings: AppSettingsDoc,
        installed: InstalledAppVersion,
        dismissedOptionalVersionCode: Long?,
        publishedUpdate: PublishedAppUpdateDoc = PublishedAppUpdateDoc(),
        updateCheckError: String? = null
    ): AppUpdateEvaluation {
        val effective = if (publishedUpdate.existsOnServer) {
            publishedUpdate
        } else {
            AppUpdateConfigMapper.fromAppSettings(settings)
        }

        val latestCode = effective.versionCode.coerceIn(1L, 100000L)
        val latestName = effective.versionName.trim().ifBlank { "$latestCode.0" }
        val normalizedUrl = normalizeDownloadUrl(effective.apkUrl)
        val isHttpsValid = isDirectHttpsApkUrl(normalizedUrl)
        val packageMatches = effective.targetPackage.isBlank() ||
            effective.targetPackage == installed.packageName ||
            effective.targetPackage == AppSettingsDoc.USER_APP_PACKAGE

        val hasNewerPublishedVersion = effective.published &&
            packageMatches &&
            latestCode > installed.versionCode &&
            isHttpsValid

        val suppressedByOptionalLater = !effective.forceUpdate &&
            dismissedOptionalVersionCode != null &&
            dismissedOptionalVersionCode == latestCode

        val shouldShow = hasNewerPublishedVersion && !suppressedByOptionalLater

        val statusText = when {
            !updateCheckError.isNullOrBlank() && !effective.published ->
                "Update check error: $updateCheckError"
            !effective.published ->
                "Up to date • v${installed.versionName} (Code ${installed.versionCode})"
            latestCode <= installed.versionCode ->
                "Up to date • v${installed.versionName} (Code ${installed.versionCode})"
            !isHttpsValid ->
                "Update v$latestName ($latestCode) blocked: APK URL must be https://"
            !packageMatches ->
                "Update package mismatch (${effective.targetPackage})"
            suppressedByOptionalLater ->
                "Update v$latestName ($latestCode) postponed"
            else ->
                "Update v$latestName (Code $latestCode) available${if (effective.forceUpdate) " [REQUIRED]" else ""}"
        }

        return AppUpdateEvaluation(
            shouldShowDialog = shouldShow,
            appName = settings.appName.trim().ifBlank { AppSettingsDoc.DEFAULT_APP_NAME },
            packageName = installed.packageName,
            installedVersionCode = installed.versionCode,
            installedVersionName = installed.versionName,
            latestVersionCode = latestCode,
            latestVersionName = latestName,
            apkDownloadUrl = normalizedUrl,
            isDirectHttpsLink = isHttpsValid,
            updateMessage = effective.updateMessage.trim(),
            isForceUpdate = effective.forceUpdate,
            isPublished = effective.published,
            sourcePath = effective.sourcePath,
            updateCheckStatus = statusText
        )
    }
}

