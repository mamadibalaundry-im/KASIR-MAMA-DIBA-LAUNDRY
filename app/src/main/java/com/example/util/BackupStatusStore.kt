package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AUTHORIZED_EMAIL
import com.example.data.BusinessRules
import com.example.data.MamaDibaRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar

data class BackupStatusSnapshot(
    val lastSheetsSyncAt: String = "",
    val lastSheetsStatus: String = "Belum pernah disinkronkan",
    val lastSheetsRowSummary: String = "",
    val lastFirebaseCleanupAt: String = "",
    val lastFirebaseCleanupSummary: String = "",
    val lastAutoArchiveDate: String = "",
    val autoArchive90Enabled: Boolean = true,
    val lastDriveBackupAt: String = "",
    val lastDriveBackupDate: String = "",
    val lastDriveBackupStatus: String = "Belum pernah backup ke Drive",
    val dailyDriveBackupEnabled: Boolean = true,
    val sheetsNeedsConsent: Boolean = false,
)

object BackupStatusStore {
    private const val PREFS = "mama_diba_backup_status"
    private const val KEY_SHEETS_AT = "last_sheets_at"
    private const val KEY_SHEETS_STATUS = "last_sheets_status"
    private const val KEY_SHEETS_ROWS = "last_sheets_rows"
    private const val KEY_CLEANUP_AT = "last_cleanup_at"
    private const val KEY_CLEANUP_SUMMARY = "last_cleanup_summary"
    private const val KEY_AUTO_ARCHIVE_DATE = "last_auto_archive_date"
    private const val KEY_AUTO_ARCHIVE_ENABLED = "auto_archive_90_enabled"
    private const val KEY_DRIVE_AT = "last_drive_at"
    private const val KEY_DRIVE_DATE = "last_drive_date"
    private const val KEY_DRIVE_STATUS = "last_drive_status"
    private const val KEY_DAILY_DRIVE_ENABLED = "daily_drive_enabled"
    private const val KEY_SHEETS_NEEDS_CONSENT = "sheets_needs_consent"
    private const val ALARM_REQ_CODE = 2002

    fun read(context: Context): BackupStatusSnapshot {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return BackupStatusSnapshot(
            lastSheetsSyncAt = prefs.getString(KEY_SHEETS_AT, "").orEmpty(),
            lastSheetsStatus = prefs.getString(KEY_SHEETS_STATUS, "Belum pernah disinkronkan").orEmpty(),
            lastSheetsRowSummary = prefs.getString(KEY_SHEETS_ROWS, "").orEmpty(),
            lastFirebaseCleanupAt = prefs.getString(KEY_CLEANUP_AT, "").orEmpty(),
            lastFirebaseCleanupSummary = prefs.getString(KEY_CLEANUP_SUMMARY, "").orEmpty(),
            lastAutoArchiveDate = prefs.getString(KEY_AUTO_ARCHIVE_DATE, "").orEmpty(),
            autoArchive90Enabled = prefs.getBoolean(KEY_AUTO_ARCHIVE_ENABLED, true),
            lastDriveBackupAt = prefs.getString(KEY_DRIVE_AT, "").orEmpty(),
            lastDriveBackupDate = prefs.getString(KEY_DRIVE_DATE, "").orEmpty(),
            lastDriveBackupStatus = prefs.getString(KEY_DRIVE_STATUS, "Belum pernah backup ke Drive").orEmpty(),
            dailyDriveBackupEnabled = prefs.getBoolean(KEY_DAILY_DRIVE_ENABLED, true),
            sheetsNeedsConsent = prefs.getBoolean(KEY_SHEETS_NEEDS_CONSENT, false),
        )
    }

    fun recordSheetsSuccess(context: Context, timestamp: String, rowSummary: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SHEETS_AT, timestamp)
            .putString(KEY_SHEETS_STATUS, "Sinkron otomatis sukses (arsip permanen terjaga)")
            .putString(KEY_SHEETS_ROWS, rowSummary)
            .putBoolean(KEY_SHEETS_NEEDS_CONSENT, false)
            .apply()
    }

    fun recordSheetsFailure(context: Context, message: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_SHEETS_STATUS, "Gagal: ${message.take(120)}")
            .apply()
    }

    fun setSheetsNeedsConsent(context: Context, needsConsent: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SHEETS_NEEDS_CONSENT, needsConsent)
            .apply()
    }

    fun recordFirebaseCleanup(context: Context, timestamp: String, summary: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CLEANUP_AT, timestamp)
            .putString(KEY_CLEANUP_SUMMARY, summary)
            .putString(KEY_AUTO_ARCHIVE_DATE, BusinessRules.todayDateStr())
            .apply()
    }

    fun recordAutoArchiveCheckDate(context: Context, dateStr: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_AUTO_ARCHIVE_DATE, dateStr)
            .apply()
    }

    fun setAutoArchive90Enabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_AUTO_ARCHIVE_ENABLED, enabled)
            .apply()
    }

    fun recordDriveBackupSuccess(context: Context, timestamp: String, fileName: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_DRIVE_AT, timestamp)
            .putString(KEY_DRIVE_DATE, BusinessRules.todayDateStr())
            .putString(KEY_DRIVE_STATUS, "Sukses tersimpan otomatis: $fileName")
            .putBoolean(KEY_SHEETS_NEEDS_CONSENT, false)
            .apply()
    }

    fun recordDriveBackupFailure(context: Context, message: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_DRIVE_STATUS, "Gagal: ${message.take(120)}")
            .apply()
    }

    fun setDailyDriveBackupEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_DAILY_DRIVE_ENABLED, enabled)
            .apply()
        if (enabled) scheduleDaily02WibAlarm(context) else cancelDaily02WibAlarm(context)
    }

    fun next02WibMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(BusinessRules.WIB_TIME_ZONE).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 2)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun scheduleDaily02WibAlarm(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyBackupReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                next02WibMillis(),
                AlarmManager.INTERVAL_DAY,
                pi,
            )
        } catch (_: Exception) {
        }
    }

    fun cancelDaily02WibAlarm(context: Context) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyBackupReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.cancel(pi)
        } catch (_: Exception) {
        }
    }
}

/**
 * Silent daily 02:00 WIB Google Drive JSON backup worker.
 * Uploads automatically without user taps whenever 1-time Google consent is active.
 * Falls back to a single notification only if consent hasn't been granted yet.
 */
class DailyBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val snap = BackupStatusStore.read(appContext)
        if (!snap.dailyDriveBackupEnabled) return

        val today = BusinessRules.todayDateStr()
        if (snap.lastDriveBackupDate == today) return

        val user = Firebase.auth.currentUser
        if (user == null || !user.email.equals(AUTHORIZED_EMAIL, ignoreCase = true)) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(45_000L) {
                    val token = GoogleSheetsApiUtil.requestSilentToken(appContext)
                    if (token.isNullOrBlank()) {
                        BackupStatusStore.setSheetsNeedsConsent(appContext, true)
                        ReceiptAndExportUtil.showCashierNotification(
                            context = appContext,
                            notificationId = 9200,
                            title = "Konfirmasi 1× Izin Google Drive",
                            body = "Ketuk Hubungkan 1 kali di Pengaturan agar backup harian 02:00 WIB berjalan otomatis.",
                        )
                        return@withTimeoutOrNull
                    }

                    val jsonResult = MamaDibaRepository(appContext).fetchFullBackupJsonPayload()
                    val json = jsonResult.getOrElse { err ->
                        BackupStatusStore.recordDriveBackupFailure(appContext, err.localizedMessage ?: "Gagal membaca data")
                        return@withTimeoutOrNull
                    }

                    val fileName = "Backup_MamaDiba_$today.json"
                    GoogleSheetsApiUtil.uploadJsonBackupToDrive(token, fileName, json)
                        .onSuccess { savedName ->
                            val stamp = "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"
                            BackupStatusStore.recordDriveBackupSuccess(appContext, stamp, savedName)
                            ReceiptAndExportUtil.showCashierNotification(
                                context = appContext,
                                notificationId = 9201,
                                title = "Backup Otomatis Drive Selesai",
                                body = "File $savedName tersimpan otomatis ke Google Drive.",
                            )
                        }
                        .onFailure { err ->
                            if (err is SheetsAuthExpiredException) {
                                BackupStatusStore.setSheetsNeedsConsent(appContext, true)
                            }
                            BackupStatusStore.recordDriveBackupFailure(appContext, err.localizedMessage ?: "Gagal unggah")
                        }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
