package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.Customer
import com.example.data.Expense
import com.example.data.FontSettings
import com.example.data.FontSizeOption
import com.example.data.LaundryService
import com.example.data.LaundryTransaction
import com.example.data.NotificationSettings
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.theme.IceBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ReminderToday
import com.example.ui.theme.ReminderTodayBg
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMist
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SlateMuted
import com.example.util.BackupStatusSnapshot
import com.example.util.GoogleSheetsApiUtil
import com.example.util.PinLockUtil
import com.example.util.ReceiptAndExportUtil
import com.example.util.SoundEffectUtil
import com.google.android.gms.auth.api.identity.Identity

@Composable
fun SettingsScreen(
    identity: BusinessIdentity,
    receiptSettings: ReceiptSettings,
    notificationSettings: NotificationSettings,
    fontSettings: FontSettings,
    appSettings: AppSettings,
    services: List<LaundryService>,
    customers: List<Customer>,
    transactions: List<LaundryTransaction>,
    details: List<TransactionDetail>,
    expenses: List<Expense>,
    onSaveIdentity: (BusinessIdentity) -> Unit,
    onSaveReceipt: (ReceiptSettings) -> Unit,
    onSaveNotifications: (NotificationSettings) -> Unit,
    onSaveFont: (FontSettings) -> Unit,
    onSaveAppSettings: (AppSettings) -> Unit,
    onSaveService: (serviceId: String?, name: String, unit: String, price: Long, active: Boolean) -> Unit,
    onSaveGoogleSheetUrl: (String) -> Unit,
    onImportCustomersFromSheet: (String) -> Unit,
    onImportServicesFromSheet: (String) -> Unit,
    isSyncingSheet: Boolean,
    sheetsConnected: Boolean = false,
    isSyncingSheets: Boolean = false,
    sheetsStatusMessage: String? = null,
    onSheetsTokenReady: (token: String, triggerBackup: Boolean) -> Unit = { _, _ -> },
    onSheetsAuthError: (String) -> Unit = {},
    onCreateMasterSheet: (token: String) -> Unit = {},
    onPushAllToSheet: (url: String) -> Unit = {},
    onPullAllFromSheet: (url: String) -> Unit = {},
    backupStatus: BackupStatusSnapshot = BackupStatusSnapshot(),
    onToggleAutoArchive90: (Boolean) -> Unit = {},
    onToggleDailyDriveBackup: (Boolean) -> Unit = {},
    onUploadBackupToDrive: (token: String) -> Unit = {},
    onArchiveOldRecords: (token: String) -> Unit = {},
    onBackupExported: () -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    soundEffectsEnabled: Boolean = true,
    onToggleSoundEffects: (Boolean) -> Unit = {},
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    // Editable Identity state
    var name by remember(identity) { mutableStateOf(identity.name) }
    var slogan by remember(identity) { mutableStateOf(identity.slogan) }
    var email by remember(identity) { mutableStateOf(identity.email) }
    var wa by remember(identity) { mutableStateOf(identity.whatsapp) }
    var address by remember(identity) { mutableStateOf(identity.address) }
    var area by remember(identity) { mutableStateOf(identity.serviceArea) }
    var hours by remember(identity) { mutableStateOf(identity.operatingHours) }

    // Editable Receipt & Google Sheet state
    var footerMsg by remember(receiptSettings) { mutableStateOf(receiptSettings.footerMessage) }
    var sheetUrl by remember(appSettings.googleSheetUrl) { mutableStateOf(appSettings.googleSheetUrl) }

    // Service editor dialog
    var editingService by remember { mutableStateOf<LaundryService?>(null) }
    var showServiceDialog by remember { mutableStateOf(false) }

    // PIN Lock state
    var pinEnabled by remember { mutableStateOf(PinLockUtil.isPinEnabled(context)) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var isChangingPin by remember { mutableStateOf(false) }

    // Pending Google Sheets OAuth action across resolution intent
    var pendingSheetsAction by remember { mutableStateOf<String?>(null) }

    var showArchiveConfirmDialog by remember { mutableStateOf(false) }

    fun dispatchSheetsAction(action: String, token: String) {
        when (action) {
            "CONNECT" -> onSheetsTokenReady(token, sheetUrl.isNotBlank())
            "CREATE_MASTER" -> onCreateMasterSheet(token)
            "PUSH" -> {
                onSheetsTokenReady(token, false)
                onPushAllToSheet(sheetUrl)
            }
            "PULL" -> {
                onSheetsTokenReady(token, false)
                onPullAllFromSheet(sheetUrl)
            }
            "DRIVE_BACKUP" -> {
                onSheetsTokenReady(token, false)
                onUploadBackupToDrive(token)
            }
            "ARCHIVE_90" -> {
                onSheetsTokenReady(token, false)
                onArchiveOldRecords(token)
            }
        }
    }

    val sheetsAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pendingSheetsAction
        pendingSheetsAction = null
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank() && action != null) {
                    dispatchSheetsAction(action, token)
                } else {
                    onSheetsAuthError("Izin Google Sheets tidak mengembalikan token akses.")
                }
            } catch (e: Exception) {
                onSheetsAuthError(e.localizedMessage ?: "Gagal memproses izin Google Sheets.")
            }
        } else {
            onSheetsAuthError("Izin Google Sheets dibatalkan.")
        }
    }

    fun startSheetsAction(action: String) {
        if ((action == "PUSH" || action == "PULL" || action == "ARCHIVE_90") && sheetUrl.trim().isBlank()) {
            Toast.makeText(context, "Isi link Google Sheets atau buat Sheet Master baru dulu.", Toast.LENGTH_SHORT).show()
            return
        }
        pendingSheetsAction = action
        GoogleSheetsApiUtil.requestAuthorization(
            context = context,
            onTokenReady = { token ->
                pendingSheetsAction = null
                dispatchSheetsAction(action, token)
            },
            onNeedResolution = { pendingIntent ->
                try {
                    sheetsAuthLauncher.launch(IntentSenderRequest.Builder(pendingIntent).build())
                } catch (e: Exception) {
                    pendingSheetsAction = null
                    onSheetsAuthError(e.localizedMessage ?: "Gagal membuka layar izin Google Sheets.")
                }
            },
            onError = { msg ->
                pendingSheetsAction = null
                onSheetsAuthError(msg)
            },
        )
    }

    // Notification permission launcher (Android 13+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Izin notifikasi ditolak di perangkat ini.", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleNotification(updater: (NotificationSettings) -> NotificationSettings) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        onSaveNotifications(updater(notificationSettings))
    }

    // Restore JSON picker (zero-permission SAF)
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    onRestoreBackupJson(json)
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Gagal membaca file backup JSON.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showServiceDialog) {
        ServiceEditorDialog(
            existing = editingService,
            onSave = { sName, sUnit, sPrice, sActive ->
                onSaveService(editingService?.serviceId, sName, sUnit, sPrice, sActive)
                showServiceDialog = false
                editingService = null
            },
            onDismiss = {
                showServiceDialog = false
                editingService = null
            },
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            isChanging = isChangingPin,
            onPinSaved = { newPin ->
                PinLockUtil.savePin(context, newPin)
                pinEnabled = true
                showPinSetupDialog = false
                SoundEffectUtil.playSettingsSaved(context)
                Toast.makeText(context, "PIN kasir berhasil disimpan!", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPinSetupDialog = false },
        )
    }

    val cutoffDate90 = remember { BusinessRules.addDaysToDate(BusinessRules.todayDateStr(), -90) }
    val eligibleArchiveTxCount = remember(transactions, cutoffDate90) {
        transactions.count {
            it.completed && it.paymentStatus == "LUNAS" && it.transactionDate.isNotBlank() && it.transactionDate < cutoffDate90
        }
    }
    val eligibleArchiveExpCount = remember(expenses, cutoffDate90) {
        expenses.count { it.date.isNotBlank() && it.date < cutoffDate90 }
    }
    val oldestFirebaseDate = remember(transactions, expenses) {
        val dates = transactions.map { it.transactionDate } + expenses.map { it.date }
        dates.filter { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }.minOrNull()
    }
    val nextCleanupDate = remember(oldestFirebaseDate) {
        oldestFirebaseDate?.let { BusinessRules.addDaysToDate(it, 90) }
    }

    if (showArchiveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirmDialog = false },
            title = { Text("Arsipkan & Bersihkan Data > 90 Hari?") },
            text = {
                Text(
                    "Sebelum menghapus, aplikasi akan menjalankan Backup Gabung ke Google Sheets terlebih dahulu.\n\n" +
                        "Jika backup Google Sheets SUKSES:\n" +
                        "• $eligibleArchiveTxCount transaksi (selesai & lunas)\n" +
                        "• $eligibleArchiveExpCount pengeluaran\n" +
                        "sebelum tanggal ${BusinessRules.formatReadableDate(cutoffDate90)} akan dibersihkan dari Firebase.\n\n" +
                        "Data pelanggan, layanan, pesanan aktif/belum lunas, serta seluruh arsip di Google Sheets TETAP AMAN.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showArchiveConfirmDialog = false
                        startSheetsAction("ARCHIVE_90")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ReminderToday),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_archive_90_button"),
                ) {
                    Text("Backup & Bersihkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showArchiveConfirmDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Batal")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyMist),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Surface(shape = RoundedCornerShape(22.dp), color = NavyDeep, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = PureWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("PENGATURAN", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                        Text("Identitas, nota, notifikasi, font, layanan & backup", style = MaterialTheme.typography.bodySmall, color = SkyLight)
                    }
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = SkyLight, modifier = Modifier.padding(end = 8.dp).size(26.dp))
                }
            }
        }

        // Easter Egg Quote Banner
        item {
            EasterEggQuoteBanner(
                accentColor = SkyPrimary,
                borderColor = IceBorder,
            )
        }

        // Kunci PIN Aplikasi (1x Google login + quick 4-digit PIN unlock)
        item {
            SettingsCard(title = "Kunci PIN Aplikasi", icon = Icons.Filled.Lock) {
                Text(
                    text = "Login Google cukup 1 kali di awal untuk keamanan database cloud. Aktifkan PIN 4 angka agar selanjutnya cukup ketuk PIN saat membuka aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                SwitchSettingRow(
                    label = "Aktifkan Kunci PIN (4 Angka)",
                    subtitle = if (pinEnabled) "PIN aktif — aplikasi dikunci saat kembali dibuka" else "Nonaktif — langsung masuk tanpa PIN",
                    checked = pinEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            isChangingPin = false
                            showPinSetupDialog = true
                        } else {
                            PinLockUtil.disablePin(context)
                            pinEnabled = false
                            SoundEffectUtil.playSettingsSaved(context)
                            Toast.makeText(context, "Kunci PIN dinonaktifkan.", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
                if (pinEnabled) {
                    OutlinedButton(
                        onClick = {
                            isChangingPin = true
                            showPinSetupDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("change_pin_button"),
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ganti PIN 4 Angka")
                    }
                }
            }
        }

        // Efek Suara & Tes Suara
        item {
            SettingsCard(title = "Efek Suara Kasir", icon = Icons.Filled.VolumeUp) {
                Text(
                    text = "Suara lembut berbeda untuk setiap momen penting (pemasukan, pesanan baru, selesai, pengeluaran, dan pengaturan).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                SwitchSettingRow(
                    label = "Aktifkan Efek Suara Kasir",
                    subtitle = "Bunyi lembut otomatis saat menyimpan data & transaksi",
                    checked = soundEffectsEnabled,
                    onCheckedChange = { enabled ->
                        onToggleSoundEffects(enabled)
                        if (enabled) {
                            SoundEffectUtil.playSettingsSaved(context, force = true)
                        }
                    },
                )
                HorizontalDivider(color = IceBorder)
                Text(
                    text = "Coba dengarkan suara notifikasi:",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = NavyDeep,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { SoundEffectUtil.playPaymentIn(context, force = true) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_sound_income_button"),
                    ) {
                        Text("Tes Pemasukan", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { SoundEffectUtil.playOrderCompleted(context, force = true) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_sound_done_button"),
                    ) {
                        Text("Tes Selesai", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { SoundEffectUtil.playOrderSaved(context, force = true) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_sound_order_button"),
                    ) {
                        Text("Tes Pesanan", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { SoundEffectUtil.playExpenseSaved(context, force = true) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_sound_expense_button"),
                    ) {
                        Text("Tes Pengeluaran", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 1–3. Business Identity
        item {
            SettingsCard(title = "Identitas Usaha", icon = Icons.Filled.Store) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Laundry") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = slogan, onValueChange = { slogan = it }, label = { Text("Slogan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Administrasi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = wa, onValueChange = { wa = it }, label = { Text("Nomor WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area Layanan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Jam Operasional") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSaveIdentity(
                            identity.copy(
                                name = name,
                                slogan = slogan,
                                email = email,
                                whatsapp = wa,
                                address = address,
                                serviceArea = area,
                                operatingHours = hours,
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_identity_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan Identitas Usaha")
                }
            }
        }

        // 4–6. Receipt Settings
        item {
            SettingsCard(title = "Pengaturan Nota", icon = Icons.Filled.Receipt) {
                SwitchSettingRow(
                    label = "Nota Gambar (PNG)",
                    subtitle = "Aktifkan pratinjau & berbagi nota gambar",
                    checked = receiptSettings.imageReceiptEnabled,
                    onCheckedChange = { onSaveReceipt(receiptSettings.copy(imageReceiptEnabled = it)) },
                )
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    label = "Nota Teks (WhatsApp)",
                    subtitle = "Aktifkan format nota teks untuk WhatsApp",
                    checked = receiptSettings.textReceiptEnabled,
                    onCheckedChange = { onSaveReceipt(receiptSettings.copy(textReceiptEnabled = it)) },
                )
                OutlinedTextField(
                    value = footerMsg,
                    onValueChange = { footerMsg = it },
                    label = { Text("Pesan Penutup Nota") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Compact sample Nota Teks preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SkyMist,
                    border = BorderStroke(1.dp, IceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "CONTOH NOTA TEKS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SkyPrimary,
                        )
                        Text(
                            text = "${identity.name.uppercase()}\n${identity.slogan}\nNo. Order: MDL-261228-001\nCuci + Setrika · 3 KG · Rp21.000\nTotal: Rp21.000 (LUNAS)\n\n${footerMsg.ifBlank { "Terima kasih!" }}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NavyDeep,
                        )
                    }
                }
                Button(
                    onClick = { onSaveReceipt(receiptSettings.copy(footerMessage = footerMsg)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_receipt_button"),
                ) {
                    Text("Simpan Pesan Penutup Nota")
                }
            }
        }

        // Link Google Sheets Master
        item {
            SettingsCard(title = "Sinkron Google Sheets 2 Arah", icon = Icons.Filled.CloudSync) {
                // Connection status badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (sheetsConnected) PayTunaiBg else SkyMist,
                    border = BorderStroke(1.dp, if (sheetsConnected) PayTunai.copy(alpha = 0.35f) else IceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (sheetsConnected) PayTunai else SlateMuted)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (sheetsConnected) {
                                        "Sinkron & Backup Otomatis"
                                    } else if (backupStatus.sheetsNeedsConsent) {
                                        "Perlu Izin Google 1×"
                                    } else {
                                        "Belum terhubung"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (sheetsConnected) PayTunai else NavyDeep,
                                )
                                AutoStatusPill(
                                    text = if (sheetsConnected) "OTOMATIS AKTIF" else "IZIN 1×",
                                    active = sheetsConnected,
                                )
                            }
                            val subtitle = sheetsStatusMessage?.takeIf { it.isNotBlank() }
                                ?: if (sheetsConnected) {
                                    "Cukup 1× izin di awal. Semua perubahan transaksi, pelanggan, layanan & pengeluaran langsung sinkron otomatis tanpa diklik."
                                } else {
                                    "Ketuk Hubungkan 1 kali saja di awal. Setelah itu Google Sheets, Drive harian & arsip 90 hari berjalan otomatis."
                                }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                            )
                        }
                        if (sheetsConnected) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Terhubung",
                                tint = PayTunai,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // 2x2 live sync buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { startSheetsAction("CONNECT") },
                        enabled = !isSyncingSheets,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sheetsConnected) PayTunai else SkyPrimary,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("connect_sheets_button"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isSyncingSheets) "Proses..." else if (sheetsConnected) "Izin Aktif (Ulang)" else "Hubungkan 1×",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = { startSheetsAction("CREATE_MASTER") },
                        enabled = !isSyncingSheets,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("create_master_sheet_button"),
                    ) {
                        Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Buat Sheet Master",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { startSheetsAction("PUSH") },
                        enabled = !isSyncingSheets,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("push_all_sheets_button"),
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isSyncingSheets) "Sync..." else "Sinkron Manual",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = { startSheetsAction("PULL") },
                        enabled = !isSyncingSheets,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pull_all_sheets_button"),
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isSyncingSheets) "Sync..." else "Tarik Data Lama",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                HorizontalDivider(color = IceBorder)
                Text(
                    text = "Tautkan URL spreadsheet master (6 tab: Pelanggan, Layanan, Transaksi, Detail_Transaksi, Pengeluaran, PETUNJUK) atau ketuk 'Buat Sheet Master' untuk membuat otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                OutlinedTextField(
                    value = sheetUrl,
                    onValueChange = { sheetUrl = it },
                    label = { Text("URL Google Sheets Master") },
                    placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("google_sheet_url_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onSaveGoogleSheetUrl(sheetUrl) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_sheet_url_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan Link", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val trimmed = sheetUrl.trim()
                            if (trimmed.isBlank()) {
                                Toast.makeText(context, "Masukkan link Google Sheets terlebih dahulu.", Toast.LENGTH_SHORT).show()
                            } else {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "URL Google Sheet tidak valid.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_sheet_url_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buka Sheet", maxLines = 1)
                    }
                }
                HorizontalDivider(color = IceBorder)
                Text(
                    text = "Impor non-destruktif (tidak menghapus data Firestore lama). Gunakan URL tab sheet spesifik (dengan parameter #gid=... bila perlu):",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
                Text(
                    text = "• Pelanggan: Nama Pelanggan, Nomor WA, Nomor Member, Alamat\n• Layanan: ID Layanan, Nama Layanan, Satuan, Harga, Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = NavyDeep,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (sheetUrl.isBlank()) {
                                Toast.makeText(context, "Isi URL Google Sheet Pelanggan dulu.", Toast.LENGTH_SHORT).show()
                            } else {
                                onImportCustomersFromSheet(sheetUrl)
                            }
                        },
                        enabled = !isSyncingSheet,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_customers_sheet_button"),
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSyncingSheet) "Proses..." else "Impor Pelanggan", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            if (sheetUrl.isBlank()) {
                                Toast.makeText(context, "Isi URL Google Sheet Layanan dulu.", Toast.LENGTH_SHORT).show()
                            } else {
                                onImportServicesFromSheet(sheetUrl)
                            }
                        },
                        enabled = !isSyncingSheet,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_services_sheet_button"),
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSyncingSheet) "Proses..." else "Impor Layanan", maxLines = 1)
                    }
                }
                if (appSettings.enableSixSheetExport) {
                    HorizontalDivider(color = IceBorder)
                    Text(
                        text = "Ekspor CSV 6 Sheet Master (sesuai kolom Google Sheets):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NavyDeep,
                    )
                    val sheetNames = listOf(
                        "Pelanggan.csv",
                        "Layanan.csv",
                        "Transaksi.csv",
                        "Detail_Transaksi.csv",
                        "Pengeluaran.csv",
                        "PETUNJUK.csv",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sheetNames.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                pair.forEach { fileName ->
                                    OutlinedButton(
                                        onClick = {
                                            val map = ReceiptAndExportUtil.buildSixSheetCsvMap(
                                                identity, customers, services, transactions, details, expenses
                                            )
                                            val csv = map[fileName].orEmpty()
                                            ReceiptAndExportUtil.shareExportFile(
                                                context = context,
                                                fileName = fileName,
                                                mimeType = "text/csv",
                                                content = csv,
                                                title = "Bagikan $fileName",
                                            )
                                            onBackupExported()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("export_sheet_${fileName.removeSuffix(".csv").lowercase()}"),
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(fileName.removeSuffix(".csv"), maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fitur Tambahan — 9 ON/OFF toggles
        item {
            SettingsCard(title = "Fitur Tambahan (Aktif / Nonaktif)", icon = Icons.Filled.Tune) {
                Text(
                    text = "Pilih fitur yang ingin dipakai. Matikan kapan saja agar tampilan tetap sederhana sesuai kebiasaan kasir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                SwitchSettingRow(
                    "1. Catatan Pesanan",
                    "Kolom catatan singkat di setiap pesanan",
                    appSettings.enableOrderNotesAndPieces,
                ) { onSaveAppSettings(appSettings.copy(enableOrderNotesAndPieces = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "2. Tombol WA Satu Klik",
                    "Template cepat \"Siap Diambil\" & \"Pengingat Belum Lunas\"",
                    appSettings.enableQuickWaMessages,
                ) { onSaveAppSettings(appSettings.copy(enableQuickWaMessages = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "3. Edit Pesanan Lengkap & Hapus",
                    "Tambah layanan, ubah target kirim, dan batal/hapus transaksi",
                    appSettings.enableFullOrderEdit,
                ) { onSaveAppSettings(appSettings.copy(enableFullOrderEdit = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "4. Rekap Piutang & DP",
                    "Catat DP / bayar sebagian di bawah Total Pesanan",
                    appSettings.enableReceivablesAndDp,
                ) { onSaveAppSettings(appSettings.copy(enableReceivablesAndDp = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "5. Kategori Pengeluaran",
                    "Kelompokkan belanja (Deterjen, Pewangi, Gas, Listrik, dll.)",
                    appSettings.enableExpenseCategories,
                ) { onSaveAppSettings(appSettings.copy(enableExpenseCategories = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "6. Status Antrean & Refresh Manual",
                    "Indikator antrean offline & tombol muat ulang server di Beranda",
                    appSettings.enableSyncIndicatorAndRefresh,
                ) { onSaveAppSettings(appSettings.copy(enableSyncIndicatorAndRefresh = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "7. Ekspor CSV 6 Sheet Master",
                    "Unduh Pelanggan, Layanan, Transaksi, Detail, Pengeluaran, PETUNJUK",
                    appSettings.enableSixSheetExport,
                ) { onSaveAppSettings(appSettings.copy(enableSixSheetExport = it)) }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "8. Cetak Struk Thermal Bluetooth",
                    "Cetak langsung ke printer kasir ESC/POS 58mm / 80mm",
                    appSettings.enableThermalPrinter,
                ) { onSaveAppSettings(appSettings.copy(enableThermalPrinter = it)) }
                if (appSettings.enableThermalPrinter) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(58L, 80L).forEach { width ->
                            FilterChip(
                                selected = appSettings.printerWidthMm == width,
                                onClick = { onSaveAppSettings(appSettings.copy(printerWidthMm = width)) },
                                label = { Text("Kertas $width mm") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyPrimary,
                                    selectedLabelColor = PureWhite,
                                ),
                                modifier = Modifier.weight(1f).testTag("printer_width_$width"),
                            )
                        }
                    }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    "9. Peringatan Order Ganda",
                    "Cegah klik ganda nama & nominal sama dalam 10 menit",
                    appSettings.enableDuplicateGuard,
                ) { onSaveAppSettings(appSettings.copy(enableDuplicateGuard = it)) }
            }
        }

        // 8. Global Font Size
        item {
            SettingsCard(title = "Ukuran Font Seluruh Aplikasi", icon = Icons.Filled.TextFields) {
                Text(
                    text = "Mengubah ukuran teks di semua halaman tanpa memengaruhi data transaksi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                val currentOption = FontSizeOption.fromKey(fontSettings.fontSize)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        listOf(FontSizeOption.KECIL, FontSizeOption.NORMAL),
                        listOf(FontSizeOption.BESAR, FontSizeOption.EKSTRA_BESAR),
                    ).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { option ->
                                FilterChip(
                                    selected = currentOption == option,
                                    onClick = { onSaveFont(fontSettings.copy(fontSize = option.key)) },
                                    label = { Text(option.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SkyPrimary,
                                        selectedLabelColor = PureWhite,
                                    ),
                                    modifier = Modifier.weight(1f).testTag("font_option_${option.key.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Seven Notification Settings
        item {
            SettingsCard(title = "Notifikasi (7 Pengaturan)", icon = Icons.Filled.Notifications) {
                SwitchSettingRow("Pesanan Baru Masuk", "Notifikasi saat order baru disimpan", notificationSettings.newOrder) { v ->
                    toggleNotification { it.copy(newOrder = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Pesanan Harus Diproses", "Pengingat pesanan aktif", notificationSettings.toProcess) { v ->
                    toggleNotification { it.copy(toProcess = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Harus Dikirim Hari Ini", "Pengingat target kirim hari ini", notificationSettings.dueToday) { v ->
                    toggleNotification { it.copy(dueToday = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Pesanan Terlambat", "Pengingat melewati target kirim", notificationSettings.late) { v ->
                    toggleNotification { it.copy(late = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Pembayaran Diterima", "Konfirmasi transaksi lunas", notificationSettings.paymentReceived) { v ->
                    toggleNotification { it.copy(paymentReceived = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Pengeluaran Baru", "Saat belanja operasional dicatat", notificationSettings.newExpense) { v ->
                    toggleNotification { it.copy(newExpense = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Sinkronisasi Data", "Info pembaruan data bersama", notificationSettings.dataSync) { v ->
                    toggleNotification { it.copy(dataSync = v) }
                }
                HorizontalDivider(color = IceBorder)
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@OutlinedButton
                            }
                        }
                        ReceiptAndExportUtil.showCashierNotification(
                            context = context,
                            notificationId = 9001,
                            title = "Uji Notifikasi ${identity.name}",
                            body = "Notifikasi kasir aktif dan siap mengingatkan pesanan Anda.",
                        )
                        Toast.makeText(context, "Notifikasi uji dikirim ke perangkat.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("test_notification_button"),
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Uji Notifikasi Android")
                }
            }
        }

        // 9. Services & Prices Editor
        item {
            SettingsCard(title = "Layanan & Harga", icon = Icons.Filled.Edit) {
                services.forEach { svc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SkyMist)
                            .clickable {
                                editingService = svc
                                showServiceDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${svc.serviceId} • ${svc.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (svc.active) NavyDeep else SlateMuted,
                            )
                            Text(
                                text = if (svc.active) "Aktif" else "Nonaktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (svc.active) SkyPrimary else SlateMuted,
                            )
                        }
                        Text(
                            text = "${BusinessRules.formatRupiah(svc.price)}/${svc.unit}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = NavyDeep,
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        editingService = null
                        showServiceDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("add_service_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tambah Layanan Baru")
                }
            }
        }

        // 10. Status Data Master & Backup (Firebase 90 Hari, Google Sheets Permanen, Google Drive 02:00 WIB)
        item {
            SettingsCard(title = "Status Data Master & Jadwal Backup", icon = Icons.Filled.Backup) {
                // Firebase master status
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SkyMist,
                    border = BorderStroke(1.dp, IceBorder),
                    modifier = Modifier.fillMaxWidth().testTag("status_firebase_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "1. Firebase Master (HP 1/2/3)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = NavyDeep,
                                modifier = Modifier.weight(1f),
                            )
                            AutoStatusPill("REAL-TIME", active = true)
                        }
                        Text(
                            text = "${transactions.size} transaksi • ${expenses.size} pengeluaran • ${customers.size} pelanggan",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDeep,
                        )
                        Text(
                            text = if (oldestFirebaseDate != null && nextCleanupDate != null) {
                                "Data tertua: ${BusinessRules.formatReadableDate(oldestFirebaseDate)} • Jadwal arsip +90 hari: ${BusinessRules.formatReadableDate(nextCleanupDate)}"
                            } else {
                                "Belum ada data transaksi/pengeluaran lama untuk diarsipkan."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                        if (backupStatus.lastFirebaseCleanupAt.isNotBlank()) {
                            Text(
                                text = "Arsip terakhir (${backupStatus.lastFirebaseCleanupAt}): ${backupStatus.lastFirebaseCleanupSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PayTunai,
                            )
                        }
                        SwitchSettingRow(
                            label = "Arsip Otomatis > 90 Hari",
                            subtitle = "Otomatis bersihkan data selesai & lunas >90 hari (1×/hari) tepat setelah backup Google Sheets sukses.",
                            checked = backupStatus.autoArchive90Enabled,
                            onCheckedChange = onToggleAutoArchive90,
                            switchTestTag = "toggle_auto_archive_90",
                        )
                    }
                }

                // Google Sheets permanent archive status
                val sheetsAutoActive = sheetsConnected && appSettings.googleSheetUrl.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (backupStatus.lastSheetsSyncAt.isNotBlank() || sheetsAutoActive) PayTunaiBg else SkyMist,
                    border = BorderStroke(1.dp, if (backupStatus.lastSheetsSyncAt.isNotBlank() || sheetsAutoActive) PayTunai.copy(alpha = 0.3f) else IceBorder),
                    modifier = Modifier.fillMaxWidth().testTag("status_sheets_archive_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "2. Google Sheets (Arsip Permanen)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (sheetsAutoActive) PayTunai else NavyDeep,
                                modifier = Modifier.weight(1f),
                            )
                            AutoStatusPill(
                                text = if (sheetsAutoActive) "OTOMATIS AKTIF" else "IZIN 1×",
                                active = sheetsAutoActive,
                            )
                        }
                        Text(
                            text = if (backupStatus.lastSheetsSyncAt.isNotBlank()) {
                                "Sinkron terakhir: ${backupStatus.lastSheetsSyncAt}"
                            } else {
                                "Belum pernah disinkronkan ke Google Sheets."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDeep,
                        )
                        Text(
                            text = "${backupStatus.lastSheetsStatus}" +
                                if (backupStatus.lastSheetsRowSummary.isNotBlank()) " • ${backupStatus.lastSheetsRowSummary}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                        Text(
                            text = "Berjalan otomatis setiap ada perubahan data. Mode gabung per ID menjaga data >90 hari tetap tersimpan permanen.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyDeep,
                        )
                    }
                }

                // Google Drive daily 02:00 WIB status
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ReminderTodayBg,
                    border = BorderStroke(1.dp, ReminderToday.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("status_drive_daily_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "3. Google Drive Harian (02:00 WIB)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ReminderToday,
                                modifier = Modifier.weight(1f),
                            )
                            AutoStatusPill(
                                text = if (backupStatus.dailyDriveBackupEnabled) "OTOMATIS AKTIF" else "NONAKTIF",
                                active = backupStatus.dailyDriveBackupEnabled && sheetsConnected,
                            )
                        }
                        Text(
                            text = if (backupStatus.lastDriveBackupAt.isNotBlank()) {
                                "Backup Drive terakhir: ${backupStatus.lastDriveBackupAt}"
                            } else {
                                "Belum pernah backup JSON ke Google Drive."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDeep,
                        )
                        Text(
                            text = backupStatus.lastDriveBackupStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                        SwitchSettingRow(
                            label = "Backup Otomatis Harian (02:00 WIB)",
                            subtitle = "Otomatis unggah file JSON ke Drive tiap pukul 02:00 WIB + otomatis susul saat aplikasi dibuka bila HP membatasi alarm malam.",
                            checked = backupStatus.dailyDriveBackupEnabled,
                            onCheckedChange = onToggleDailyDriveBackup,
                            switchTestTag = "toggle_daily_drive_backup",
                        )
                        OutlinedButton(
                            onClick = { startSheetsAction("DRIVE_BACKUP") },
                            enabled = !isSyncingSheets,
                            border = BorderStroke(1.dp, ReminderToday),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("backup_drive_now_button"),
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = ReminderToday, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isSyncingSheets) "Mengunggah..." else "Backup Manual ke Drive",
                                color = ReminderToday,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // 90-day archive cleanup manual fallback button
                OutlinedButton(
                    onClick = { showArchiveConfirmDialog = true },
                    enabled = !isSyncingSheets,
                    border = BorderStroke(1.dp, ReminderToday),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("archive_90_days_button"),
                ) {
                    Text(
                        text = "Arsip Manual > 90 Hari ($eligibleArchiveTxCount Tx, $eligibleArchiveExpCount Pengeluaran)",
                        color = ReminderToday,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                HorizontalDivider(color = IceBorder)

                if (appSettings.lastBackupAt.isNotBlank()) {
                    Text(
                        text = "Export / Backup terakhir: ${appSettings.lastBackupAt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
                Button(
                    onClick = {
                        val json = ReceiptAndExportUtil.buildBackupJson(
                            identity, receiptSettings, notificationSettings, fontSettings, appSettings,
                            customers, services, transactions, details, expenses,
                        )
                        ReceiptAndExportUtil.shareExportFile(
                            context = context,
                            fileName = "Backup_MamaDiba_${BusinessRules.todayDateStr()}.json",
                            mimeType = "application/json",
                            content = json,
                            title = "Simpan / Bagikan Backup JSON",
                        )
                        onBackupExported()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_json_backup_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Backup Lengkap (JSON)")
                }
                OutlinedButton(
                    onClick = {
                        val csv = ReceiptAndExportUtil.buildTransactionsCsv(transactions, expenses)
                        ReceiptAndExportUtil.shareExportFile(
                            context = context,
                            fileName = "Data_MamaDiba_${BusinessRules.todayDateStr()}.csv",
                            mimeType = "text/csv",
                            content = csv,
                            title = "Bagikan Data CSV",
                        )
                        onBackupExported()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_csv_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Transaksi & Pengeluaran (CSV)")
                }
                OutlinedButton(
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("restore_json_button"),
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pulihkan Data dari Backup JSON")
                }
            }
        }

        // Sign out
        item {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = PayUnpaid),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("settings_sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun Kasir")
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, IceBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = NavyDeep)
            }
            content()
        }
    }
}

@Composable
private fun AutoStatusPill(
    text: String,
    active: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) PayTunaiBg else ReminderTodayBg,
        border = BorderStroke(1.dp, if (active) PayTunai.copy(alpha = 0.45f) else ReminderToday.copy(alpha = 0.45f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) PayTunai else ReminderToday,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SwitchSettingRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    switchTestTag: String? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .let { if (switchTestTag != null) it.testTag(switchTestTag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = NavyDeep)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ServiceEditorDialog(
    existing: LaundryService?,
    onSave: (name: String, unit: String, price: Long, active: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "KG") }
    var priceStr by remember { mutableStateOf(existing?.price?.toString() ?: "") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Tambah Layanan" else "Edit ${existing.serviceId}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Nama Layanan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = unit, onValueChange = { unit = it.uppercase() }, label = { Text("Satuan (KG/PCS)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                SwitchSettingRow("Layanan Aktif", "Tampilkan di formulir transaksi baru", active) { active = it }
                if (error != null) Text(error!!, color = PayUnpaid, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = priceStr.toLongOrNull() ?: -1L
                when {
                    name.isBlank() -> error = "Nama layanan wajib diisi."
                    unit.isBlank() -> error = "Satuan wajib diisi."
                    p < 0L -> error = "Harga tidak valid."
                    else -> onSave(name, unit, p, active)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
