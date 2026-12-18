package com.example

import android.content.Context
import android.content.pm.PackageInfo
import androidx.core.content.pm.PackageInfoCompat
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.AppSettingsDoc
import com.example.game.AppUpdateEvaluator
import com.example.game.InstalledAppVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateFlowTest {

    @Test
    fun `reads actual runtime PackageInfo versionCode and versionName`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val installed = AppUpdateEvaluator.readInstalledAppVersion(context)
        assertEquals(3L, installed.versionCode)
        assertEquals("3.0", installed.versionName)
    }

    @Test
    fun `unpublished draft update never shows in user app`() {
        val draftSettings = AppSettingsDoc(
            appName = "GK Errow plaza",
            latestVersionCode = 5L,
            latestVersionName = "5.0",
            apkDownloadUrl = "https://example.com/gkerrow-v5.apk",
            updateMessage = "Draft release notes",
            forceUpdate = true,
            isUpdatePublished = false
        )
        val eval = AppUpdateEvaluator.evaluate(
            settings = draftSettings,
            installed = InstalledAppVersion(versionCode = 2L, versionName = "2.0"),
            dismissedOptionalVersionCode = null
        )
        assertFalse(eval.shouldShowDialog)
    }

    @Test
    fun `complete v2 to v3 install lifecycle stops showing v3 dialog until v4 is published`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = Shadows.shadowOf(context.packageManager)

        fun setInstalledPackageVersion(code: Long, name: String) {
            val info = PackageInfo().apply {
                packageName = context.packageName
                versionName = name
                @Suppress("DEPRECATION")
                versionCode = code.toInt()
                PackageInfoCompat.getLongVersionCode(this)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                info.longVersionCode = code
            }
            shadowPm.installPackage(info)
        }

        // 1. User starts with installed version 2 ("2.0")
        setInstalledPackageVersion(2L, "2.0")
        val installedV2 = AppUpdateEvaluator.readInstalledAppVersion(context)
        assertEquals(2L, installedV2.versionCode)

        // Admin publishes version 3 ("3.0")
        val publishedV3 = AppSettingsDoc(
            appName = "GK Errow plaza",
            latestVersionCode = 3L,
            latestVersionName = "3.0",
            apkDownloadUrl = "https://example.com/gkerrow-v3.apk",
            updateMessage = "Performance improvements & new rewards",
            forceUpdate = true,
            isUpdatePublished = true
        )

        // User with v2 sees v3 update dialog
        val evalOnV2 = AppUpdateEvaluator.evaluate(publishedV3, installedV2, dismissedOptionalVersionCode = null)
        assertTrue(evalOnV2.shouldShowDialog)
        assertTrue(evalOnV2.isForceUpdate)
        assertEquals(2L, evalOnV2.installedVersionCode)
        assertEquals(3L, evalOnV2.latestVersionCode)

        // 2. User taps Update Now (downloads APK) WITHOUT installing -> installed is still 2 -> update remains available!
        val stillOnV2 = AppUpdateEvaluator.readInstalledAppVersion(context)
        val evalDownloadWithoutInstall = AppUpdateEvaluator.evaluate(publishedV3, stillOnV2, dismissedOptionalVersionCode = null)
        assertTrue(evalDownloadWithoutInstall.shouldShowDialog)

        // 3. User installs version 3 ("3.0") and reopens/resumes app -> dialog NEVER shows again for v3!
        setInstalledPackageVersion(3L, "3.0")
        val installedV3 = AppUpdateEvaluator.readInstalledAppVersion(context)
        assertEquals(3L, installedV3.versionCode)
        val evalAfterV3Install = AppUpdateEvaluator.evaluate(publishedV3, installedV3, dismissedOptionalVersionCode = null)
        assertFalse(evalAfterV3Install.shouldShowDialog)

        // 4. Only when Admin publishes higher version (4) does update dialog show again!
        val publishedV4 = publishedV3.copy(
            latestVersionCode = 4L,
            latestVersionName = "4.0",
            apkDownloadUrl = "https://example.com/gkerrow-v4.apk",
            updateMessage = "Version 4 release",
            forceUpdate = false
        )
        val evalOnV4 = AppUpdateEvaluator.evaluate(publishedV4, installedV3, dismissedOptionalVersionCode = null)
        assertTrue(evalOnV4.shouldShowDialog)
        assertFalse(evalOnV4.isForceUpdate)
    }

    @Test
    fun `never compares versionName strings and respects Force Update ON vs OFF`() {
        // String comparison "10.0" < "2.0" alphabetically would fail! Numeric code 10 > 2 succeeds.
        val settingsV10 = AppSettingsDoc(
            latestVersionCode = 10L,
            latestVersionName = "10.0",
            apkDownloadUrl = "https://example.com/v10.apk",
            forceUpdate = false,
            isUpdatePublished = true
        )
        val installedV2 = InstalledAppVersion(versionCode = 2L, versionName = "2.0")

        val optionalShown = AppUpdateEvaluator.evaluate(settingsV10, installedV2, dismissedOptionalVersionCode = null)
        assertTrue(optionalShown.shouldShowDialog)
        assertFalse(optionalShown.isForceUpdate)

        // Optional update dismissed with Later for current session
        val optionalDismissed = AppUpdateEvaluator.evaluate(settingsV10, installedV2, dismissedOptionalVersionCode = 10L)
        assertFalse(optionalDismissed.shouldShowDialog)

        // When Force Update is ON, even a previous optional dismissal cannot suppress it
        val forcedV10 = settingsV10.copy(forceUpdate = true)
        val forcedShown = AppUpdateEvaluator.evaluate(forcedV10, installedV2, dismissedOptionalVersionCode = 10L)
        assertTrue(forcedShown.shouldShowDialog)
        assertTrue(forcedShown.isForceUpdate)
    }

    @Test
    fun `exact v3 to v4 Force Update flow with app_config app_update and legacy settings map parsing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowPm = Shadows.shadowOf(context.packageManager)

        fun setInstalledVersion(code: Long, name: String) {
            val info = PackageInfo().apply {
                packageName = context.packageName
                versionName = name
                @Suppress("DEPRECATION")
                versionCode = code.toInt()
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                info.longVersionCode = code
            }
            shadowPm.installPackage(info)
        }

        // Regression test: legacy app_config/settings raw map with isUpdatePublished=true (no JavaBean prefix bug)
        val legacyMap = mapOf(
            "isUpdatePublished" to true,
            "latestVersionCode" to 4L,
            "latestVersionName" to "3.1",
            "apkDownloadUrl" to "https://cdn.example.com/gkerrow-v3.1.apk",
            "updateMessage" to "Critical fixes and faster gameplay!",
            "forceUpdate" to true
        )
        val parsedSettings = com.example.firebase.AppUpdateConfigMapper.appSettingsFromMap("settings", legacyMap)
        assertTrue("Expected isUpdatePublished == true", parsedSettings.isUpdatePublished)
        assertEquals(4L, parsedSettings.latestVersionCode)
        assertEquals("3.1", parsedSettings.latestVersionName)

        // Primary app_config/app_update document published by Admin
        val appUpdateMap = mapOf(
            "published" to true,
            "versionCode" to 4L,
            "versionName" to "3.1",
            "apkUrl" to "https://cdn.example.com/gkerrow-v3.1.apk",
            "updateMessage" to "Critical fixes and faster gameplay!",
            "forceUpdate" to true,
            "targetPackage" to context.packageName
        )
        val parsedUpdateDoc = com.example.firebase.AppUpdateConfigMapper.publishedUpdateFromMap(
            id = "app_update",
            data = appUpdateMap,
            existsOnServer = true,
            sourcePath = "app_config/app_update"
        )

        // 1. User is on v3.0 (versionCode 3) -> Force Update dialog for 3.1 (code 4) MUST show!
        setInstalledVersion(3L, "3.0")
        val installedV3 = AppUpdateEvaluator.readInstalledAppVersion(context)
        assertEquals(3L, installedV3.versionCode)

        val evalFromAppUpdate = AppUpdateEvaluator.evaluate(
            settings = com.example.firebase.AppSettingsDoc(),
            installed = installedV3,
            dismissedOptionalVersionCode = null,
            publishedUpdate = parsedUpdateDoc
        )
        assertTrue(evalFromAppUpdate.shouldShowDialog)
        assertTrue(evalFromAppUpdate.isForceUpdate)
        assertTrue(evalFromAppUpdate.isDirectHttpsLink)
        assertEquals(4L, evalFromAppUpdate.latestVersionCode)
        assertEquals("3.1", evalFromAppUpdate.latestVersionName)

        // Legacy settings fallback also triggers when app_update hasn't been written yet
        val evalFromLegacyFallback = AppUpdateEvaluator.evaluate(
            settings = parsedSettings,
            installed = installedV3,
            dismissedOptionalVersionCode = null
        )
        assertTrue(evalFromLegacyFallback.shouldShowDialog)
        assertTrue(evalFromLegacyFallback.isForceUpdate)

        // 2. After installing v3.1 (versionCode 4) -> old dialog NO LONGER shows!
        setInstalledVersion(4L, "3.1")
        val installedV4 = AppUpdateEvaluator.readInstalledAppVersion(context)
        assertEquals(4L, installedV4.versionCode)
        val evalAfterV4Install = AppUpdateEvaluator.evaluate(
            settings = parsedSettings,
            installed = installedV4,
            dismissedOptionalVersionCode = null,
            publishedUpdate = parsedUpdateDoc
        )
        assertFalse(evalAfterV4Install.shouldShowDialog)

        // 3. Admin publishes v3.2 (versionCode 5) -> new update dialog shows again!
        val v5Doc = parsedUpdateDoc.copy(versionCode = 5L, versionName = "3.2")
        val evalOnV5 = AppUpdateEvaluator.evaluate(
            settings = parsedSettings,
            installed = installedV4,
            dismissedOptionalVersionCode = null,
            publishedUpdate = v5Doc
        )
        assertTrue(evalOnV5.shouldShowDialog)
        assertEquals(5L, evalOnV5.latestVersionCode)
    }

    @Test
    fun `rejects non-HTTPS APK URL and mismatched package name`() {
        val installedV3 = InstalledAppVersion(
            versionCode = 3L,
            versionName = "3.0",
            packageName = "com.gkerrowplaza.plaza"
        )
        val httpOnlyDoc = com.example.firebase.PublishedAppUpdateDoc(
            published = true,
            versionCode = 4L,
            versionName = "3.1",
            apkUrl = "http://insecure.example.com/app.apk",
            forceUpdate = true,
            targetPackage = "com.gkerrowplaza.plaza",
            existsOnServer = true
        )
        val evalHttp = AppUpdateEvaluator.evaluate(
            settings = AppSettingsDoc(),
            installed = installedV3,
            dismissedOptionalVersionCode = null,
            publishedUpdate = httpOnlyDoc
        )
        assertFalse(evalHttp.shouldShowDialog)
        assertFalse(evalHttp.isDirectHttpsLink)
        assertTrue(evalHttp.updateCheckStatus.contains("https://"))

        val wrongPkgDoc = httpOnlyDoc.copy(
            apkUrl = "https://cdn.example.com/app.apk",
            targetPackage = "com.other.app"
        )
        val evalWrongPkg = AppUpdateEvaluator.evaluate(
            settings = AppSettingsDoc(),
            installed = installedV3,
            dismissedOptionalVersionCode = null,
            publishedUpdate = wrongPkgDoc
        )
        assertFalse(evalWrongPkg.shouldShowDialog)
    }
}
