package com.example.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.util.UUID

/**
 * Play-Policy-compliant device identifier for single-account-per-device sign-up enforcement.
 * Uses Settings.Secure.ANDROID_ID (zero privileged permissions, no IMEI/MAC).
 */
object DeviceIdHelper {
    private const val PREFS_NAME = "gk_errow_device_prefs"
    private const val KEY_FALLBACK_ID = "fallback_device_id"

    @SuppressLint("HardwareIds")
    fun getStableDeviceId(context: Context): String {
        val appCtx = context.applicationContext
        val rawAndroidId = runCatching {
            Settings.Secure.getString(appCtx.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().trim()

        val sanitized = rawAndroidId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        if (sanitized.length >= 6 && sanitized != "9774d56d682e549c") {
            return "dev_${sanitized.take(90)}"
        }

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_FALLBACK_ID, null)?.takeIf { it.isNotBlank() }
        if (existing != null) return existing

        val generated = "dev_${UUID.randomUUID().toString().replace("-", "")}"
        prefs.edit().putString(KEY_FALLBACK_ID, generated).apply()
        return generated
    }
}
