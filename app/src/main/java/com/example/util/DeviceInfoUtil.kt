package com.example.util

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import java.util.UUID

/**
 * Generates a stable, privacy-friendly per-install device identifier and readable
 * phone metadata for Mama Diba Laundry's "Perangkat Aktif" list in Settings.
 */
object DeviceInfoUtil {
    private const val PREFS_NAME = "mama_diba_device_prefs"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_CUSTOM_LABEL = "custom_label"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDeviceId(context: Context): String {
        val p = prefs(context)
        val existing = p.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "dev_" + UUID.randomUUID().toString().replace("-", "").take(16)
        p.edit().putString(KEY_DEVICE_ID, generated).apply()
        return generated
    }

    fun getDeviceModel(): String {
        val maker = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = if (model.startsWith(maker, ignoreCase = true) || maker.isBlank()) {
            model
        } else {
            "${maker.replaceFirstChar { it.uppercase() }} $model"
        }
        return combined.ifBlank { "HP Android" }.take(80)
    }

    fun getDefaultLabel(context: Context): String {
        val saved = prefs(context).getString(KEY_CUSTOM_LABEL, null)?.trim()
        return if (!saved.isNullOrBlank()) saved.take(60) else getDeviceModel().take(60)
    }

    fun saveLocalLabel(context: Context, label: String) {
        val clean = label.trim().take(60)
        if (clean.isNotEmpty()) {
            prefs(context).edit().putString(KEY_CUSTOM_LABEL, clean).apply()
        }
    }

    fun getAndroidVersion(): String {
        val rel = Build.VERSION.RELEASE.orEmpty().trim().ifBlank { "?" }
        return "Android $rel".take(30)
    }

    fun getAppVersion(): String {
        return try {
            BuildConfig.VERSION_NAME.ifBlank { "1.0" }.take(30)
        } catch (_: Exception) {
            "1.0"
        }
    }
}
