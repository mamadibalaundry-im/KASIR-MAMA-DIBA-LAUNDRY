package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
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
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMist
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SlateMuted
import com.example.util.PinLockUtil
import com.example.util.ReceiptAndExportUtil
import com.example.util.SoundEffectUtil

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
            SettingsCard(title = "Link Google Sheets Master", icon = Icons.Filled.Link) {
                Text(
                    text = "Tautkan spreadsheet master (Pelanggan, Layanan, Transaksi, Detail_Transaksi, Pengeluaran, PETUNJUK). Atur berbagi ke 'Siapa saja yang memiliki link dapat melihat' untuk impor CSV.",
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

        // 10. Backup & Export
        item {
            SettingsCard(title = "Backup & Ekspor Data", icon = Icons.Filled.Backup) {
                if (appSettings.lastBackupAt.isNotBlank()) {
                    Text(
                        text = "Backup terakhir: ${appSettings.lastBackupAt}",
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
private fun SwitchSettingRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) },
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
