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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AccessRequest
import com.example.data.ActiveDevice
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
import com.example.util.ReceiptMasterConfig
import com.example.util.SoundEffectUtil
import com.google.android.gms.auth.api.identity.Identity

private enum class SettingsSection {
    DISPLAY_SOUND,
    PIN_SECURITY,
    ACTIVE_DEVICES,
    MASTER_RECEIPT,
    SERVICES,
    NOTIFICATIONS,
    BUSINESS_IDENTITY,
    EXTRA_FEATURES,
    GOOGLE_SHEETS,
    BACKUP_MASTER,
}

@Composable
fun SettingsScreen(
    identity: BusinessIdentity,
    receiptSettings: ReceiptSettings,
    receiptMasterConfig: ReceiptMasterConfig = ReceiptMasterConfig(),
    onSaveReceiptMasterConfig: (ReceiptMasterConfig) -> Unit = {},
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
    easterEggEnabled: Boolean = true,
    onToggleEasterEgg: (Boolean) -> Unit = {},
    pinEnabled: Boolean = false,
    onSavePin: (String) -> Unit = {},
    onDisablePin: () -> Unit = {},
    activeDevices: List<ActiveDevice> = emptyList(),
    currentDeviceId: String = "",
    onRenameDevice: (deviceId: String, newLabel: String) -> Unit = { _, _ -> },
    onRemoveDevice: (ActiveDevice) -> Unit = {},
    isOwner: Boolean = true,
    allowedEmails: List<String> = emptyList(),
    pendingAccessRequests: List<AccessRequest> = emptyList(),
    onApproveAccessRequest: (AccessRequest) -> Unit = {},
    onRejectAccessRequest: (AccessRequest) -> Unit = {},
    onAddAllowedEmail: (String) -> Unit = {},
    onRemoveAllowedEmail: (String) -> Unit = {},
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    // Single active accordion sub-menu (all collapsed by default so screen stays calm & neat)
    var expandedSection by remember { mutableStateOf<SettingsSection?>(null) }

    fun toggleSection(section: SettingsSection) {
        expandedSection = if (expandedSection == section) null else section
    }

    // Editable Identity state
    var name by remember(identity) { mutableStateOf(identity.name) }
    var slogan by remember(identity) { mutableStateOf(identity.slogan) }
    var email by remember(identity) { mutableStateOf(identity.email) }
    var wa by remember(identity) { mutableStateOf(identity.whatsapp) }
    var address by remember(identity) { mutableStateOf(identity.address) }
    var area by remember(identity) { mutableStateOf(identity.serviceArea) }
    var hours by remember(identity) { mutableStateOf(identity.operatingHours) }

    // Editable Master Nota state
    var headerTitle by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.headerTitle) }
    var headerNote by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.headerNote) }
    var estimateLabel by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.estimateLabel) }
    var showAddress by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.showAddress) }
    var showWhatsapp by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.showWhatsapp) }
    var showHours by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.showHours) }
    var showFooter by remember(receiptMasterConfig) { mutableStateOf(receiptMasterConfig.showFooter) }
    var footerMsg by remember(receiptSettings) { mutableStateOf(receiptSettings.footerMessage) }

    // Editable Google Sheet URL
    var sheetUrl by remember(appSettings.googleSheetUrl) { mutableStateOf(appSettings.googleSheetUrl) }

    // Service editor dialog
    var editingService by remember { mutableStateOf<LaundryService?>(null) }
    var showServiceDialog by remember { mutableStateOf(false) }

    // PIN Lock state (synced from ViewModel + Firestore)
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var isChangingPin by remember { mutableStateOf(false) }

    // Active Devices dialogs & email allowlist input
    var renamingDevice by remember { mutableStateOf<ActiveDevice?>(null) }
    var deletingDevice by remember { mutableStateOf<ActiveDevice?>(null) }
    var newAllowedEmailInput by remember { mutableStateOf("") }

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
                onSavePin(newPin)
                showPinSetupDialog = false
            },
            onDismiss = { showPinSetupDialog = false },
        )
    }

    renamingDevice?.let { dev ->
        RenameDeviceDialog(
            device = dev,
            onSave = { newLabel ->
                onRenameDevice(dev.deviceId, newLabel)
                renamingDevice = null
            },
            onDismiss = { renamingDevice = null },
        )
    }

    deletingDevice?.let { dev ->
        AlertDialog(
            onDismissRequest = { deletingDevice = null },
            title = { Text("Hapus Perangkat dari Daftar?") },
            text = {
                Text(
                    "\"${dev.label}\" (${dev.model}) akan dihapus dari daftar Perangkat Aktif.\n\n" +
                        "Jika HP tersebut masih dipakai, HP tersebut akan otomatis terdaftar kembali saat aplikasi dibuka.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveDevice(dev)
                        deletingDevice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PayUnpaid),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_device_button"),
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingDevice = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Batal")
                }
            },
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        Text("Ketuk sub-menu untuk membuka (ringan → lanjutan)", style = MaterialTheme.typography.bodySmall, color = SkyLight)
                    }
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = SkyLight, modifier = Modifier.padding(end = 8.dp).size(26.dp))
                }
            }
        }

        if (easterEggEnabled) {
            item {
                EasterEggQuoteBanner(
                    accentColor = SkyPrimary,
                    borderColor = IceBorder,
                )
            }
        }

        // 1. Tampilan, Suara & Easter Egg (Ringan)
        item {
            val currentFont = FontSizeOption.fromKey(fontSettings.fontSize)
            SettingsAccordionCard(
                title = "Tampilan, Suara & Easter Egg",
                subtitle = "Font ${currentFont.label} • Suara ${if (soundEffectsEnabled) "ON" else "OFF"} • Animasi ${if (easterEggEnabled) "ON" else "OFF"}",
                icon = Icons.Filled.Palette,
                expanded = expandedSection == SettingsSection.DISPLAY_SOUND,
                onToggle = { toggleSection(SettingsSection.DISPLAY_SOUND) },
                testTag = "settings_section_display_sound",
            ) {
                SwitchSettingRow(
                    label = "Easter Egg & Animasi Hewan",
                    subtitle = "Ayat Al-Qur'an, kata mutiara & hewan lucu di latar aplikasi",
                    checked = easterEggEnabled,
                    onCheckedChange = onToggleEasterEgg,
                    switchTestTag = "toggle_easter_egg",
                )
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow(
                    label = "Efek Suara Kasir",
                    subtitle = "Bunyi lembut saat menyimpan transaksi & data",
                    checked = soundEffectsEnabled,
                    onCheckedChange = { enabled ->
                        onToggleSoundEffects(enabled)
                        if (enabled) SoundEffectUtil.playSettingsSaved(context, force = true)
                    },
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { SoundEffectUtil.playPaymentIn(context, force = true) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_sound_income_button"),
                    ) { Text("Tes Pemasukan", maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(
                        onClick = { SoundEffectUtil.playOrderCompleted(context, force = true) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_sound_done_button"),
                    ) { Text("Tes Selesai", maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
                HorizontalDivider(color = IceBorder)
                Text("Ukuran Font Seluruh Aplikasi", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        listOf(FontSizeOption.KECIL, FontSizeOption.NORMAL),
                        listOf(FontSizeOption.BESAR, FontSizeOption.EKSTRA_BESAR),
                    ).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { option ->
                                FilterChip(
                                    selected = currentFont == option,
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

        // 2. Keamanan PIN Kasir
        item {
            SettingsAccordionCard(
                title = "Keamanan (PIN Kasir)",
                subtitle = if (pinEnabled) "Aktif • Tersinkron ke semua HP" else "Nonaktif",
                icon = Icons.Filled.Lock,
                expanded = expandedSection == SettingsSection.PIN_SECURITY,
                onToggle = { toggleSection(SettingsSection.PIN_SECURITY) },
                testTag = "settings_section_pin",
            ) {
                Text(
                    text = "PIN hanya diminta bila aplikasi ditutup lebih dari 5 menit atau layar HP dimatikan/dikunci. Saat PIN diatur atau diubah di HP utama, semua HP lain otomatis ikut memakai PIN yang sama.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                SwitchSettingRow(
                    label = "Aktifkan Kunci PIN (4 Angka)",
                    subtitle = if (pinEnabled) "PIN aktif di semua HP" else "Nonaktif — langsung masuk tanpa PIN",
                    checked = pinEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            isChangingPin = false
                            showPinSetupDialog = true
                        } else {
                            onDisablePin()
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

        // 2b. Perangkat Aktif & Akses Email (Tersinkronisasi real-time lewat Firebase)
        item {
            val deviceCountText = buildString {
                if (isOwner && pendingAccessRequests.isNotEmpty()) {
                    append("${pendingAccessRequests.size} menunggu ACC! • ")
                }
                if (activeDevices.isEmpty()) append("Memuat perangkat") else append("${activeDevices.size} HP aktif")
                if (allowedEmails.isNotEmpty()) append(" • +${allowedEmails.size} email izin")
            }
            SettingsAccordionCard(
                title = "Perangkat Aktif & Akses Email",
                subtitle = deviceCountText,
                icon = Icons.Filled.PhoneAndroid,
                expanded = expandedSection == SettingsSection.ACTIVE_DEVICES,
                onToggle = { toggleSection(SettingsSection.ACTIVE_DEVICES) },
                testTag = "settings_section_active_devices",
            ) {
                if (isOwner && pendingAccessRequests.isNotEmpty()) {
                    Text(
                        text = "Menunggu Persetujuan Anda (${pendingAccessRequests.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ReminderToday,
                    )
                    pendingAccessRequests.forEach { req ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ReminderTodayBg,
                            border = BorderStroke(1.dp, ReminderToday.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_access_request_${req.uid}"),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = req.email,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = NavyDeep,
                                    )
                                    Text(
                                        text = "${req.deviceModel} • ${req.androidVersion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onApproveAccessRequest(req) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PayTunai,
                                            contentColor = PureWhite,
                                        ),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("approve_request_${req.uid}"),
                                    ) {
                                        Text("ACC / Izinkan")
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectAccessRequest(req) },
                                        border = BorderStroke(1.dp, PayUnpaid),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reject_request_${req.uid}"),
                                    ) {
                                        Text("Tolak", color = PayUnpaid)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = IceBorder)
                }
                Text(
                    text = "Semua HP yang memakai akun ${identity.email} otomatis tercatat di sini secara real-time. Tekan ikon pensil untuk memberi nama (misal: HP Mama, HP Anak, HP Kasir Baru).",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                if (activeDevices.isEmpty()) {
                    Text(
                        text = "Belum ada perangkat lain tercatat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                } else {
                    activeDevices.forEach { device ->
                        val isThisPhone = device.deviceId == currentDeviceId
                        val lastSeen = device.lastActiveAt?.toDate()?.let { date ->
                            java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale("id", "ID")).apply {
                                timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta")
                            }.format(date) + " WIB"
                        } ?: "Baru saja"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isThisPhone) SkyMist else PureWhite,
                            border = BorderStroke(1.dp, if (isThisPhone) SkyPrimary.copy(alpha = 0.45f) else IceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_device_row_${device.deviceId}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isThisPhone) PayTunaiBg else SkyLight,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PhoneAndroid,
                                            contentDescription = null,
                                            tint = if (isThisPhone) PayTunai else SkyPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = device.label.ifBlank { device.model },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = NavyDeep,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isThisPhone) {
                                            AutoStatusPill(text = "HP Ini", active = true)
                                        }
                                    }
                                    Text(
                                        text = "${device.model} • ${device.androidVersion} • v${device.appVersion}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Aktif terakhir: $lastSeen",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = { renamingDevice = device },
                                    modifier = Modifier.testTag("rename_device_${device.deviceId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Ubah nama perangkat",
                                        tint = SkyPrimary,
                                    )
                                }
                                if (!isThisPhone) {
                                    IconButton(
                                        onClick = { deletingDevice = device },
                                        modifier = Modifier.testTag("delete_device_${device.deviceId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Hapus perangkat",
                                            tint = PayUnpaid,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = IceBorder)
                Text(
                    text = "Email Keluarga / Kasir yang Diizinkan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = NavyDeep,
                )
                Text(
                    text = "Cocok untuk HP anak (Family Link / email sekolah) atau HP kasir lain — cukup login pakai email Google/sekolah mereka sendiri tanpa perlu menambahkan email utama ke HP mereka.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SkyMist,
                    border = BorderStroke(1.dp, IceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = com.example.data.AUTHORIZED_EMAIL,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = NavyDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        AutoStatusPill(text = "Pemilik", active = true)
                    }
                }
                allowedEmails.forEach { allowed ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, IceBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = allowed,
                                style = MaterialTheme.typography.bodySmall,
                                color = NavyDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isOwner) {
                                IconButton(
                                    onClick = { onRemoveAllowedEmail(allowed) },
                                    modifier = Modifier.testTag("remove_allowed_email_$allowed"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Cabut akses $allowed",
                                        tint = PayUnpaid,
                                    )
                                }
                            }
                        }
                    }
                }
                if (isOwner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newAllowedEmailInput,
                            onValueChange = { newAllowedEmailInput = it },
                            label = { Text("Opsional: tambah manual") },
                            placeholder = { Text("contoh@gmail.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.weight(1f).testTag("add_allowed_email_input"),
                        )
                        Button(
                            onClick = {
                                val candidate = newAllowedEmailInput.trim()
                                if (candidate.isNotEmpty()) {
                                    onAddAllowedEmail(candidate)
                                    newAllowedEmailInput = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("add_allowed_email_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Izin")
                        }
                    }
                }
            }
        }

        // 3. Master Nota & Struk (Editable!)
        item {
            val sampleTitle = headerTitle.trim().ifBlank { identity.name }.uppercase()
            val sampleEst = estimateLabel.trim().ifBlank { "Estimasi Selesai" }
            SettingsAccordionCard(
                title = "Master Nota & Struk",
                subtitle = "Header, label $sampleEst & isi struk WA",
                icon = Icons.Filled.Receipt,
                expanded = expandedSection == SettingsSection.MASTER_RECEIPT,
                onToggle = { toggleSection(SettingsSection.MASTER_RECEIPT) },
                testTag = "settings_section_master_receipt",
            ) {
                SwitchSettingRow(
                    label = "Nota Gambar (PNG)",
                    subtitle = "Aktifkan pratinjau & berbagi nota gambar",
                    checked = receiptSettings.imageReceiptEnabled,
                    onCheckedChange = { onSaveReceipt(receiptSettings.copy(imageReceiptEnabled = it)) },
                )
                SwitchSettingRow(
                    label = "Nota Teks (WhatsApp)",
                    subtitle = "Kirim otomatis format teks ke WhatsApp",
                    checked = receiptSettings.textReceiptEnabled,
                    onCheckedChange = { onSaveReceipt(receiptSettings.copy(textReceiptEnabled = it)) },
                )
                HorizontalDivider(color = IceBorder)
                OutlinedTextField(
                    value = headerTitle,
                    onValueChange = { headerTitle = it },
                    label = { Text("Judul Nota (kosong = Nama Usaha)") },
                    placeholder = { Text(identity.name.uppercase()) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("master_nota_header_input"),
                )
                OutlinedTextField(
                    value = headerNote,
                    onValueChange = { headerNote = it },
                    label = { Text("Info Tambahan di Header (Opsional)") },
                    placeholder = { Text("Contoh: Antar-jemput gratis area sekitar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("master_nota_info_input"),
                )
                OutlinedTextField(
                    value = estimateLabel,
                    onValueChange = { estimateLabel = it },
                    label = { Text("Istilah Waktu Siap") },
                    placeholder = { Text("Estimasi Selesai") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("master_nota_estimate_label_input"),
                )
                SwitchSettingRow("Tampilkan Alamat", "Sertakan alamat usaha di nota", showAddress) { showAddress = it }
                SwitchSettingRow("Tampilkan WhatsApp", "Sertakan nomor WA toko", showWhatsapp) { showWhatsapp = it }
                SwitchSettingRow("Tampilkan Jam Buka", "Sertakan jam operasional", showHours) { showHours = it }
                SwitchSettingRow("Tampilkan Pesan Penutup", "Sertakan ucapan terima kasih", showFooter) { showFooter = it }
                OutlinedTextField(
                    value = footerMsg,
                    onValueChange = { footerMsg = it },
                    label = { Text("Pesan Penutup Nota") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SkyMist,
                    border = BorderStroke(1.dp, IceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "CONTOH HASIL NOTA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SkyPrimary,
                        )
                        val preview = buildString {
                            appendLine("*$sampleTitle*")
                            if (showAddress && identity.address.isNotBlank()) appendLine(identity.address)
                            val c = buildList {
                                if (showWhatsapp && identity.whatsapp.isNotBlank()) add("WA: ${identity.whatsapp}")
                                if (showHours && identity.operatingHours.isNotBlank()) add("Jam: ${identity.operatingHours}")
                            }
                            if (c.isNotEmpty()) appendLine(c.joinToString(" | "))
                            if (headerNote.isNotBlank()) appendLine(headerNote.trim())
                            appendLine("--------------------------------")
                            appendLine("No. Order : MDL-261230-001")
                            appendLine("Masuk     : 30 Des 2026")
                            appendLine("Layanan   : Reguler (3 hari)")
                            appendLine("$sampleEst : 02 Jan 2027")
                            appendLine("--------------------------------")
                            appendLine("Cuci + Setrika · 3 KG")
                            appendLine("*TOTAL    : Rp 21.000*")
                            if (showFooter && footerMsg.isNotBlank()) {
                                appendLine("--------------------------------")
                                append(footerMsg)
                            }
                        }
                        Text(
                            text = preview.trim(),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = NavyDeep,
                        )
                    }
                }
                Button(
                    onClick = {
                        onSaveReceiptMasterConfig(
                            ReceiptMasterConfig(
                                headerTitle = headerTitle,
                                headerNote = headerNote,
                                estimateLabel = estimateLabel.ifBlank { "Estimasi Selesai" },
                                showAddress = showAddress,
                                showWhatsapp = showWhatsapp,
                                showHours = showHours,
                                showFooter = showFooter,
                            )
                        )
                        onSaveReceipt(receiptSettings.copy(footerMessage = footerMsg))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_receipt_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan Master Nota")
                }
            }
        }

        // 4. Layanan & Harga
        item {
            SettingsAccordionCard(
                title = "Layanan & Harga",
                subtitle = "${services.count { it.active }} layanan aktif dari ${services.size} total",
                icon = Icons.Filled.Edit,
                expanded = expandedSection == SettingsSection.SERVICES,
                onToggle = { toggleSection(SettingsSection.SERVICES) },
                testTag = "settings_section_services",
            ) {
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

        // 5. Notifikasi (7 Pengaturan)
        item {
            val activeNotifs = listOf(
                notificationSettings.newOrder,
                notificationSettings.toProcess,
                notificationSettings.dueToday,
                notificationSettings.late,
                notificationSettings.paymentReceived,
                notificationSettings.newExpense,
                notificationSettings.dataSync,
            ).count { it }
            SettingsAccordionCard(
                title = "Notifikasi (7 Pengaturan)",
                subtitle = "$activeNotifs dari 7 notifikasi aktif",
                icon = Icons.Filled.Notifications,
                expanded = expandedSection == SettingsSection.NOTIFICATIONS,
                onToggle = { toggleSection(SettingsSection.NOTIFICATIONS) },
                testTag = "settings_section_notifications",
            ) {
                SwitchSettingRow("Pesanan Baru Masuk", "Notifikasi saat order baru disimpan", notificationSettings.newOrder) { v ->
                    toggleNotification { it.copy(newOrder = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Pesanan Harus Diproses", "Pengingat pesanan aktif", notificationSettings.toProcess) { v ->
                    toggleNotification { it.copy(toProcess = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Harus Dikirim Hari Ini", "Pengingat estimasi selesai hari ini", notificationSettings.dueToday) { v ->
                    toggleNotification { it.copy(dueToday = v) }
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("Pesanan Terlambat", "Pengingat melewati batas selesai", notificationSettings.late) { v ->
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

        // 6. Identitas Usaha
        item {
            SettingsAccordionCard(
                title = "Identitas Usaha",
                subtitle = "${identity.name} • ${identity.operatingHours}",
                icon = Icons.Filled.Store,
                expanded = expandedSection == SettingsSection.BUSINESS_IDENTITY,
                onToggle = { toggleSection(SettingsSection.BUSINESS_IDENTITY) },
                testTag = "settings_section_identity",
            ) {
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

        // 7. Fitur Tambahan (Aktif / Nonaktif)
        item {
            val activeFeatures = listOf(
                appSettings.enableOrderNotesAndPieces,
                appSettings.enableQuickWaMessages,
                appSettings.enableFullOrderEdit,
                appSettings.enableReceivablesAndDp,
                appSettings.enableExpenseCategories,
                appSettings.enableSyncIndicatorAndRefresh,
                appSettings.enableSixSheetExport,
                appSettings.enableThermalPrinter,
                appSettings.enableDuplicateGuard,
            ).count { it }
            SettingsAccordionCard(
                title = "Fitur Tambahan (Aktif / Nonaktif)",
                subtitle = "$activeFeatures dari 9 fitur tambahan aktif",
                icon = Icons.Filled.Tune,
                expanded = expandedSection == SettingsSection.EXTRA_FEATURES,
                onToggle = { toggleSection(SettingsSection.EXTRA_FEATURES) },
                testTag = "settings_section_extra_features",
            ) {
                SwitchSettingRow("1. Catatan Pesanan", "Kolom catatan singkat di setiap pesanan", appSettings.enableOrderNotesAndPieces) {
                    onSaveAppSettings(appSettings.copy(enableOrderNotesAndPieces = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("2. Tombol WA Satu Klik", "Template cepat Siap Diambil & Pengingat", appSettings.enableQuickWaMessages) {
                    onSaveAppSettings(appSettings.copy(enableQuickWaMessages = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("3. Edit Pesanan Lengkap & Hapus", "Tambah layanan, ubah tanggal, batal/hapus", appSettings.enableFullOrderEdit) {
                    onSaveAppSettings(appSettings.copy(enableFullOrderEdit = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("4. Rekap Piutang & DP", "Catat DP / bayar sebagian di Total Pesanan", appSettings.enableReceivablesAndDp) {
                    onSaveAppSettings(appSettings.copy(enableReceivablesAndDp = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("5. Kategori Pengeluaran", "Deterjen, Pewangi, Gas, Listrik, dll.", appSettings.enableExpenseCategories) {
                    onSaveAppSettings(appSettings.copy(enableExpenseCategories = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("6. Status Antrean & Refresh Manual", "Indikator antrean offline di Beranda", appSettings.enableSyncIndicatorAndRefresh) {
                    onSaveAppSettings(appSettings.copy(enableSyncIndicatorAndRefresh = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("7. Ekspor CSV 6 Sheet Master", "Unduh 6 tab CSV sesuai Google Sheets", appSettings.enableSixSheetExport) {
                    onSaveAppSettings(appSettings.copy(enableSixSheetExport = it))
                }
                HorizontalDivider(color = IceBorder)
                SwitchSettingRow("8. Cetak Struk Thermal Bluetooth", "Printer kasir ESC/POS 58mm / 80mm", appSettings.enableThermalPrinter) {
                    onSaveAppSettings(appSettings.copy(enableThermalPrinter = it))
                }
                if (appSettings.enableThermalPrinter) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                SwitchSettingRow("9. Peringatan Order Ganda", "Cegah klik ganda dalam 10 menit", appSettings.enableDuplicateGuard) {
                    onSaveAppSettings(appSettings.copy(enableDuplicateGuard = it))
                }
            }
        }

        // 8. Sinkron Google Sheets 2 Arah (Lanjutan)
        item {
            SettingsAccordionCard(
                title = "Sinkron Google Sheets 2 Arah",
                subtitle = if (sheetsConnected) "Otomatis aktif • Real-time" else "Perlu izin Google 1×",
                icon = Icons.Filled.CloudSync,
                expanded = expandedSection == SettingsSection.GOOGLE_SHEETS,
                onToggle = { toggleSection(SettingsSection.GOOGLE_SHEETS) },
                testTag = "settings_section_sheets",
            ) {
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
                                    text = if (sheetsConnected) "Sinkron & Backup Otomatis" else if (backupStatus.sheetsNeedsConsent) "Perlu Izin Google 1×" else "Belum terhubung",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (sheetsConnected) PayTunai else NavyDeep,
                                )
                                AutoStatusPill(
                                    text = if (sheetsConnected) "OTOMATIS AKTIF" else "IZIN 1×",
                                    active = sheetsConnected,
                                )
                            }
                            val msg = sheetsStatusMessage?.takeIf { it.isNotBlank() }
                                ?: if (sheetsConnected) "Semua perubahan otomatis sinkron ke Google Sheets."
                                else "Ketuk Hubungkan 1× di awal agar semua backup berjalan otomatis."
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                        }
                        if (sheetsConnected) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Terhubung", tint = PayTunai, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        Text(if (isSyncingSheets) "Proses..." else if (sheetsConnected) "Izin Aktif" else "Hubungkan 1×", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { startSheetsAction("CREATE_MASTER") },
                        enabled = !isSyncingSheets,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("create_master_sheet_button"),
                    ) {
                        Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buat Sheet Master", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { startSheetsAction("PUSH") },
                        enabled = !isSyncingSheets,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("push_all_sheets_button"),
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSyncingSheets) "Sync..." else "Sinkron Manual", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { startSheetsAction("PULL") },
                        enabled = !isSyncingSheets,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pull_all_sheets_button"),
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSyncingSheets) "Sync..." else "Tarik Data Lama", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                HorizontalDivider(color = IceBorder)
                OutlinedTextField(
                    value = sheetUrl,
                    onValueChange = { sheetUrl = it },
                    label = { Text("URL Google Sheets Master") },
                    placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("google_sheet_url_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (sheetUrl.isBlank()) Toast.makeText(context, "Isi URL Google Sheet Pelanggan dulu.", Toast.LENGTH_SHORT).show()
                            else onImportCustomersFromSheet(sheetUrl)
                        },
                        enabled = !isSyncingSheet,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_customers_sheet_button"),
                    ) {
                        Text(if (isSyncingSheet) "Proses..." else "Impor Pelanggan", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            if (sheetUrl.isBlank()) Toast.makeText(context, "Isi URL Google Sheet Layanan dulu.", Toast.LENGTH_SHORT).show()
                            else onImportServicesFromSheet(sheetUrl)
                        },
                        enabled = !isSyncingSheet,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_services_sheet_button"),
                    ) {
                        Text(if (isSyncingSheet) "Proses..." else "Impor Layanan", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (appSettings.enableSixSheetExport) {
                    HorizontalDivider(color = IceBorder)
                    val sheetNames = listOf(
                        "Pelanggan.csv", "Layanan.csv", "Transaksi.csv",
                        "Detail_Transaksi.csv", "Pengeluaran.csv", "PETUNJUK.csv",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sheetNames.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { fileName ->
                                    OutlinedButton(
                                        onClick = {
                                            val map = ReceiptAndExportUtil.buildSixSheetCsvMap(
                                                identity, customers, services, transactions, details, expenses
                                            )
                                            ReceiptAndExportUtil.shareExportFile(
                                                context = context,
                                                fileName = fileName,
                                                mimeType = "text/csv",
                                                content = map[fileName].orEmpty(),
                                                title = "Bagikan $fileName",
                                            )
                                            onBackupExported()
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_sheet_${fileName.removeSuffix(".csv").lowercase()}"),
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

        // 9. Data Master & Jadwal Backup (Paling Lanjutan)
        item {
            SettingsAccordionCard(
                title = "Data Master & Jadwal Backup",
                subtitle = "Firebase 90 hari • Sheets permanen • Drive 02:00 WIB",
                icon = Icons.Filled.Backup,
                expanded = expandedSection == SettingsSection.BACKUP_MASTER,
                onToggle = { toggleSection(SettingsSection.BACKUP_MASTER) },
                testTag = "settings_section_backup_master",
            ) {
                // Firebase status
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SkyMist,
                    border = BorderStroke(1.dp, IceBorder),
                    modifier = Modifier.fillMaxWidth().testTag("status_firebase_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("1. Firebase Master (HP 1/2/3)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = NavyDeep, modifier = Modifier.weight(1f))
                            AutoStatusPill("REAL-TIME", active = true)
                        }
                        Text("${transactions.size} transaksi • ${expenses.size} pengeluaran • ${customers.size} pelanggan", style = MaterialTheme.typography.bodySmall, color = NavyDeep)
                        Text(
                            text = if (oldestFirebaseDate != null && nextCleanupDate != null) {
                                "Tertua: ${BusinessRules.formatReadableDate(oldestFirebaseDate)} • Jadwal +90 hari: ${BusinessRules.formatReadableDate(nextCleanupDate)}"
                            } else "Belum ada data lama untuk diarsipkan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                        if (backupStatus.lastFirebaseCleanupAt.isNotBlank()) {
                            Text("Arsip terakhir (${backupStatus.lastFirebaseCleanupAt}): ${backupStatus.lastFirebaseCleanupSummary}", style = MaterialTheme.typography.labelSmall, color = PayTunai)
                        }
                        SwitchSettingRow(
                            label = "Arsip Otomatis > 90 Hari",
                            subtitle = "Bersihkan data selesai & lunas >90 hari setelah backup Sheets sukses.",
                            checked = backupStatus.autoArchive90Enabled,
                            onCheckedChange = onToggleAutoArchive90,
                            switchTestTag = "toggle_auto_archive_90",
                        )
                    }
                }

                // Sheets archive status
                val sheetsAutoActive = sheetsConnected && appSettings.googleSheetUrl.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (backupStatus.lastSheetsSyncAt.isNotBlank() || sheetsAutoActive) PayTunaiBg else SkyMist,
                    border = BorderStroke(1.dp, if (backupStatus.lastSheetsSyncAt.isNotBlank() || sheetsAutoActive) PayTunai.copy(alpha = 0.3f) else IceBorder),
                    modifier = Modifier.fillMaxWidth().testTag("status_sheets_archive_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("2. Google Sheets (Arsip Permanen)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (sheetsAutoActive) PayTunai else NavyDeep, modifier = Modifier.weight(1f))
                            AutoStatusPill(if (sheetsAutoActive) "OTOMATIS AKTIF" else "IZIN 1×", active = sheetsAutoActive)
                        }
                        Text(
                            if (backupStatus.lastSheetsSyncAt.isNotBlank()) "Sinkron terakhir: ${backupStatus.lastSheetsSyncAt}" else "Belum pernah disinkronkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDeep,
                        )
                        Text(
                            backupStatus.lastSheetsStatus + if (backupStatus.lastSheetsRowSummary.isNotBlank()) " • ${backupStatus.lastSheetsRowSummary}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }

                // Drive daily status
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ReminderTodayBg,
                    border = BorderStroke(1.dp, ReminderToday.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("status_drive_daily_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("3. Google Drive Harian (02:00 WIB)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = ReminderToday, modifier = Modifier.weight(1f))
                            AutoStatusPill(if (backupStatus.dailyDriveBackupEnabled) "OTOMATIS AKTIF" else "NONAKTIF", active = backupStatus.dailyDriveBackupEnabled && sheetsConnected)
                        }
                        Text(
                            if (backupStatus.lastDriveBackupAt.isNotBlank()) "Terakhir: ${backupStatus.lastDriveBackupAt}" else "Belum pernah backup JSON ke Drive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDeep,
                        )
                        SwitchSettingRow(
                            label = "Backup Otomatis Harian (02:00 WIB)",
                            subtitle = "Unggah JSON tiap 02:00 WIB + susul otomatis saat app dibuka.",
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
                            Text(if (isSyncingSheets) "Mengunggah..." else "Backup Manual ke Drive", color = ReminderToday, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showArchiveConfirmDialog = true },
                    enabled = !isSyncingSheets,
                    border = BorderStroke(1.dp, ReminderToday),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("archive_90_days_button"),
                ) {
                    Text(
                        "Arsip Manual > 90 Hari ($eligibleArchiveTxCount Tx, $eligibleArchiveExpCount Pengeluaran)",
                        color = ReminderToday,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                HorizontalDivider(color = IceBorder)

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

        // 10. Sign out
        item {
            Spacer(Modifier.padding(top = 4.dp))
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
private fun SettingsAccordionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, if (expanded) SkyPrimary.copy(alpha = 0.45f) else IceBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (expanded) SkyPrimary else SkyMist,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) PureWhite else SkyPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Tutup menu" else "Buka menu",
                    tint = SlateMuted,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = IceBorder)
                    content()
                }
            }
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

@Composable
private fun RenameDeviceDialog(
    device: ActiveDevice,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var label by remember(device) { mutableStateOf(device.label) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Beri Nama Perangkat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${device.model} (${device.androidVersion})",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        if (it.length <= 60) label = it
                        error = null
                    },
                    label = { Text("Nama Pemilik / HP") },
                    placeholder = { Text("Contoh: HP Mama, HP Anak, Kasir") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rename_device_input"),
                )
                if (error != null) {
                    Text(error!!, color = PayUnpaid, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = label.trim()
                    if (clean.isEmpty()) {
                        error = "Nama perangkat wajib diisi."
                    } else {
                        onSave(clean)
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("rename_device_save_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Batal")
            }
        },
    )
}
