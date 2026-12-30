package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Editable local receipt master configuration so owners can customize
 * header, toggles, and labels without changing the strict Firestore schema.
 */
data class ReceiptMasterConfig(
    val headerTitle: String = "",
    val headerNote: String = "",
    val estimateLabel: String = "Estimasi Selesai",
    val showAddress: Boolean = true,
    val showWhatsapp: Boolean = true,
    val showHours: Boolean = true,
    val showFooter: Boolean = true,
)

/**
 * Stores strictly local, non-Firestore preferences:
 * - Easter egg & animal animation ON/OFF toggle
 * - Editable Master Nota layout config
 * - Optional scale photo cache mapping per transaction ID
 */
object AppLocalPrefs {
    private const val PREF_NAME = "mama_diba_local_prefs"
    private const val KEY_EASTER_EGG_ENABLED = "easter_egg_enabled"
    private const val KEY_RECEIPT_HEADER_TITLE = "receipt_header_title"
    private const val KEY_RECEIPT_HEADER_NOTE = "receipt_header_note"
    private const val KEY_RECEIPT_ESTIMATE_LABEL = "receipt_estimate_label"
    private const val KEY_RECEIPT_SHOW_ADDRESS = "receipt_show_address"
    private const val KEY_RECEIPT_SHOW_WHATSAPP = "receipt_show_whatsapp"
    private const val KEY_RECEIPT_SHOW_HOURS = "receipt_show_hours"
    private const val KEY_RECEIPT_SHOW_FOOTER = "receipt_show_footer"
    private const val KEY_SCALE_PHOTO_PREFIX = "scale_photo_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isEasterEggEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EASTER_EGG_ENABLED, true)

    fun setEasterEggEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_EASTER_EGG_ENABLED, enabled).apply()
    }

    fun getReceiptMasterConfig(context: Context): ReceiptMasterConfig {
        val p = prefs(context)
        return ReceiptMasterConfig(
            headerTitle = p.getString(KEY_RECEIPT_HEADER_TITLE, "").orEmpty(),
            headerNote = p.getString(KEY_RECEIPT_HEADER_NOTE, "").orEmpty(),
            estimateLabel = p.getString(KEY_RECEIPT_ESTIMATE_LABEL, "Estimasi Selesai")
                ?.ifBlank { "Estimasi Selesai" } ?: "Estimasi Selesai",
            showAddress = p.getBoolean(KEY_RECEIPT_SHOW_ADDRESS, true),
            showWhatsapp = p.getBoolean(KEY_RECEIPT_SHOW_WHATSAPP, true),
            showHours = p.getBoolean(KEY_RECEIPT_SHOW_HOURS, true),
            showFooter = p.getBoolean(KEY_RECEIPT_SHOW_FOOTER, true),
        )
    }

    fun saveReceiptMasterConfig(context: Context, config: ReceiptMasterConfig) {
        prefs(context).edit()
            .putString(KEY_RECEIPT_HEADER_TITLE, config.headerTitle.trim())
            .putString(KEY_RECEIPT_HEADER_NOTE, config.headerNote.trim())
            .putString(
                KEY_RECEIPT_ESTIMATE_LABEL,
                config.estimateLabel.trim().ifBlank { "Estimasi Selesai" },
            )
            .putBoolean(KEY_RECEIPT_SHOW_ADDRESS, config.showAddress)
            .putBoolean(KEY_RECEIPT_SHOW_WHATSAPP, config.showWhatsapp)
            .putBoolean(KEY_RECEIPT_SHOW_HOURS, config.showHours)
            .putBoolean(KEY_RECEIPT_SHOW_FOOTER, config.showFooter)
            .apply()
    }

    /**
     * Copies any picked/captured scale photo URI into internal cacheDir/scale_photos/
     * so it remains readable by FileProvider across restarts & WhatsApp shares.
     */
    fun persistScalePhotoLocally(context: Context, sourceUri: Uri, key: String): Uri? {
        return try {
            val dir = File(context.cacheDir, "scale_photos").apply { mkdirs() }
            val safeKey = key.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val dest = File(dir, "timbangan_${safeKey}.jpg")
            if (sourceUri.scheme == "file" && sourceUri.path == dest.absolutePath) {
                return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
            }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            val fileUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
            prefs(context).edit().putString(KEY_SCALE_PHOTO_PREFIX + safeKey, dest.absolutePath).apply()
            fileUri
        } catch (_: Exception) {
            null
        }
    }

    fun getScalePhotoUri(context: Context, transactionId: String): Uri? {
        val safeKey = transactionId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val path = prefs(context).getString(KEY_SCALE_PHOTO_PREFIX + safeKey, null) ?: return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            null
        }
    }

    fun createTempCameraPhotoUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "scale_photos").apply { mkdirs() }
        val file = File(dir, "camera_tmp_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    fun grantReadToWhatsApp(context: Context, uri: Uri) {
        try {
            context.grantUriPermission("com.whatsapp", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
            // WhatsApp might not be installed
        }
    }
}
