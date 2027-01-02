package com.example.ui.components

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.DEFAULT_SERVICES
import com.example.data.LaundryService
import com.example.data.LaundryTransaction
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import com.example.ui.theme.PayQris
import com.example.ui.theme.PayQrisBg
import com.example.ui.theme.PayTransfer
import com.example.ui.theme.PayTransferBg
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.util.AppLocalPrefs
import com.example.util.PairedPrinter
import com.example.util.ReceiptAndExportUtil
import com.example.util.ReceiptMasterConfig
import com.example.util.ThermalPrinterUtil
import kotlinx.coroutines.launch

private val DlgNavy = Color(0xFF0F2A4A)
private val DlgBlue = Color(0xFF1565C0)
private val DlgBlueSoft = Color(0xFFEAF3FC)
private val DlgBorder = Color(0xFFD6E4F0)
private val DlgLavender = Color(0xFFEDE9FE)
private val DlgPurple = Color(0xFF5B21B6)
private val DlgAmber = Color(0xFFB45309)
private val DlgAmberBg = Color(0xFFFEF3C7)

@Composable
fun TransactionDetailDialog(
    identity: BusinessIdentity,
    receiptSettings: ReceiptSettings,
    appSettings: AppSettings,
    transaction: LaundryTransaction,
    details: List<TransactionDetail>,
    onEditOrder: () -> Unit,
    onOpenStruk: () -> Unit,
    onUpdatePayment: (PaymentMethod) -> Unit = {},
    onMarkInProgress: (LaundryTransaction) -> Unit = {},
    onConfirmHandover: (LaundryTransaction, BusinessRules.HandoverMethod) -> Unit = { _, _ -> },
    onDeleteOrder: (LaundryTransaction) -> Unit,
    onDismiss: () -> Unit,
    masterConfig: ReceiptMasterConfig = ReceiptMasterConfig(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPaid = transaction.paymentStatus == PaymentStatus.LUNAS.key
    val method = PaymentMethod.fromKey(transaction.paymentMethod)
    val remaining = (transaction.total - transaction.amountPaid).coerceAtLeast(0L)
    val dueInfo = remember(transaction, details) {
        BusinessRules.calculateDueDateInfo(transaction, details)
    }
    val handoverTag = remember(transaction.notes) {
        BusinessRules.extractHandoverTag(transaction.notes)
    }
    val displayNotes = remember(transaction.notes) {
        BusinessRules.cleanDisplayNotes(transaction.notes)
    }
    val canStartProcessing = !transaction.completed &&
        !dueInfo.isOverdue &&
        !dueInfo.isDueToday &&
        transaction.transactionDate == BusinessRules.todayDateStr() &&
        !BusinessRules.isOrderProcessingStarted(transaction)
    val receiptText = remember(identity, receiptSettings, transaction, details, masterConfig) {
        BusinessRules.buildReceiptText(identity, receiptSettings, transaction, details, masterConfig)
    }
    val scalePhotoUri = remember(transaction.transactionId) {
        AppLocalPrefs.getScalePhotoUri(context, transaction.transactionId)
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCompletionDialog by remember { mutableStateOf(false) }
    var deleteReason by remember { mutableStateOf("") }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var isPrinting by remember { mutableStateOf(false) }

    if (showCompletionDialog) {
        OrderCompletionDialog(
            identity = identity,
            transaction = transaction,
            onConfirmHandover = { handoverMethod ->
                showCompletionDialog = false
                onConfirmHandover(transaction, handoverMethod)
            },
            onDismiss = { showCompletionDialog = false },
        )
    }

    fun loadPrintersAndOpen() {
        ThermalPrinterUtil.listPairedPrinters(context)
            .onSuccess { list ->
                if (list.isEmpty()) {
                    Toast.makeText(context, "Belum ada printer Bluetooth yang dipasangkan di HP.", Toast.LENGTH_LONG).show()
                } else {
                    pairedPrinters = list
                    showPrinterPicker = true
                }
            }
            .onFailure {
                Toast.makeText(context, it.message ?: "Bluetooth tidak tersedia.", Toast.LENGTH_LONG).show()
            }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) loadPrintersAndOpen()
        else Toast.makeText(context, "Izin Bluetooth diperlukan untuk cetak printer thermal.", Toast.LENGTH_SHORT).show()
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Batalkan / Hapus Transaksi?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Transaksi ${transaction.orderNumber} (${transaction.customerName}) akan dihapus beserta rincian layanannya.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = deleteReason,
                        onValueChange = { deleteReason = it },
                        label = { Text("Alasan batal (opsional)") },
                        placeholder = { Text("Contoh: Salah input / order ganda") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteOrder(transaction)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PayUnpaid),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_order_button"),
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Batal")
                }
            },
        )
    }

    if (showPrinterPicker) {
        AlertDialog(
            onDismissRequest = { if (!isPrinting) showPrinterPicker = false },
            title = { Text("Pilih Printer Thermal (${appSettings.printerWidthMm}mm)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pairedPrinters.forEach { printer ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DlgBlueSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isPrinting) {
                                    isPrinting = true
                                    scope.launch {
                                        val escText = ThermalPrinterUtil.buildEscPosReceipt(
                                            identity = identity,
                                            receiptSettings = receiptSettings,
                                            tx = transaction,
                                            details = details,
                                            paperWidthMm = appSettings.printerWidthMm.toInt(),
                                        )
                                        ThermalPrinterUtil.printReceipt(context, printer.address, escText)
                                            .onSuccess {
                                                Toast.makeText(context, "Struk terkirim ke ${printer.name}", Toast.LENGTH_SHORT).show()
                                                showPrinterPicker = false
                                            }
                                            .onFailure {
                                                Toast.makeText(context, "Gagal cetak: ${it.message}", Toast.LENGTH_LONG).show()
                                            }
                                        isPrinting = false
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = null, tint = DlgBlue, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(printer.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                                    Text(printer.address, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPrinterPicker = false },
                    enabled = !isPrinting,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Tutup") }
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Detail Transaksi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = DlgNavy,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (appSettings.enableFullOrderEdit) {
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("detail_delete_order_button"),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Batalkan transaksi", tint = PayUnpaid)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = SlateMuted)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = transaction.orderNumber,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = DlgBlue,
                            )
                            Text(
                                text = "${BusinessRules.formatReadableDate(transaction.transactionDate)} · ${transaction.transactionTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                            )
                        }
                        Surface(
                            color = if (isPaid) PayTunaiBg else PayUnpaidBg,
                            shape = RoundedCornerShape(50.dp),
                        ) {
                            Text(
                                text = if (isPaid) "LUNAS" else "BELUM LUNAS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isPaid) PayTunai else PayUnpaid,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = DlgBorder)

                    Text("Informasi Pelanggan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                    DetailInfoRow("Nama", transaction.customerName)
                    DetailInfoRow("Nomor WA", transaction.customerWhatsapp.ifBlank { "-" })
                    if (transaction.pieceCount > 0L) {
                        DetailInfoRow("Jumlah Potong", "${transaction.pieceCount} potong")
                    }

                    // Elapsed-hours Due Date Info Card (Asia/Jakarta)
                    val dueAccent = when {
                        transaction.completed -> PayTunai
                        dueInfo.isOverdue -> PayUnpaid
                        dueInfo.isDueToday -> DlgAmber
                        else -> DlgBlue
                    }
                    val dueBg = when {
                        transaction.completed -> PayTunaiBg
                        dueInfo.isOverdue -> PayUnpaidBg
                        dueInfo.isDueToday -> DlgAmberBg
                        else -> DlgBlueSoft
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = dueBg,
                        border = BorderStroke(1.dp, dueAccent.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth().testTag("detail_due_info_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = dueAccent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${masterConfig.estimateLabel} (WIB)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = dueAccent,
                                    )
                                }
                                Surface(color = PureWhite, shape = RoundedCornerShape(50.dp)) {
                                    Text(
                                        text = dueInfo.speed.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = dueAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            DetailInfoRow("Masuk", BusinessRules.formatDateTimeWib(dueInfo.enteredDateStr, dueInfo.enteredTimeStr))
                            DetailInfoRow("Jenis Layanan", "${dueInfo.speed.label} (${dueInfo.estimateDayLabel})")
                            DetailInfoRow(masterConfig.estimateLabel, BusinessRules.formatReadableDate(dueInfo.dueDateStr))
                            DetailInfoRow(
                                "Status Waktu",
                                when {
                                    transaction.completed -> handoverTag ?: "Sudah Diserahkan"
                                    else -> dueInfo.remainingLabel
                                },
                            )
                        }
                    }

                    if (displayNotes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DlgAmberBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Catatan: $displayNotes",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = DlgAmber,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = DlgBorder)

                    Text("Rincian Pesanan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                    if (details.isEmpty()) {
                        Text("Tidak ada rincian layanan tercatat.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    } else {
                        details.forEach { d ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(d.serviceName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = DlgNavy)
                                    Text(
                                        "${BusinessRules.formatQuantity(d.quantity)} ${d.unit.lowercase()} × ${BusinessRules.formatRupiahCompact(d.unitPrice)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                    )
                                }
                                Text(BusinessRules.formatRupiahCompact(d.subtotal), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                            }
                        }
                    }

                    if (transaction.discount > 0L || transaction.deliveryFee > 0L || transaction.expressFee > 0L) {
                        HorizontalDivider(color = DlgBorder)
                        DetailInfoRow("Subtotal", BusinessRules.formatRupiahCompact(transaction.subtotal))
                        if (transaction.discount > 0L) DetailInfoRow("Diskon", "-${BusinessRules.formatRupiahCompact(transaction.discount)}")
                        if (transaction.deliveryFee > 0L) DetailInfoRow("Ongkir Antar-Jemput", "+${BusinessRules.formatRupiahCompact(transaction.deliveryFee)}")
                        if (transaction.expressFee > 0L) DetailInfoRow("Biaya Express", "+${BusinessRules.formatRupiahCompact(transaction.expressFee)}")
                    }

                    HorizontalDivider(color = DlgBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                        Text(
                            text = BusinessRules.formatRupiahCompact(transaction.total),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isPaid) PayTunai else DlgBlue,
                        )
                    }
                    DetailInfoRow("Pembayaran", "${method.label} · ${if (isPaid) "LUNAS" else "BELUM LUNAS"}")
                    if (!isPaid && transaction.amountPaid > 0L) {
                        DetailInfoRow("Sudah Dibayar (DP)", BusinessRules.formatRupiahCompact(transaction.amountPaid))
                        DetailInfoRow("Sisa Tagihan", BusinessRules.formatRupiahCompact(remaining))
                    }

                    // One-tap payment options for unpaid orders directly in History / Detail
                    if (!isPaid) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF0FDF4),
                            border = BorderStroke(1.dp, PayTunai.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().testTag("detail_quick_pay_box"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Lunasi Pembayaran Sekarang",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PayTunai,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf(
                                        Triple(PaymentMethod.TUNAI, "Tunai", PayTunai to PayTunaiBg),
                                        Triple(PaymentMethod.TRANSFER, "Transfer", PayTransfer to PayTransferBg),
                                        Triple(PaymentMethod.QRIS, "QRIS", PayQris to PayQrisBg),
                                    ).forEach { (payMethod, label, colors) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.second,
                                            border = BorderStroke(1.dp, colors.first.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onUpdatePayment(payMethod) }
                                                .testTag("detail_pay_${payMethod.name.lowercase()}"),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.first,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Processing & Handover / Completion actions
                    if (!transaction.completed) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (canStartProcessing) {
                                OutlinedButton(
                                    onClick = { onMarkInProgress(transaction) },
                                    border = BorderStroke(1.dp, DlgBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_start_process_button"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = DlgBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mulai Proses", color = DlgBlue, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            Button(
                                onClick = { showCompletionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PayTunai),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_complete_handover_button"),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Selesai & Serahkan", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    // Quick WA actions (Toggle #2)
                    if (appSettings.enableQuickWaMessages && transaction.customerWhatsapp.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (transaction.completed) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = BusinessRules.buildReadyForPickupWaMessage(identity, transaction)
                                            ReceiptAndExportUtil.openWhatsAppReceipt(context, transaction.customerWhatsapp, msg)
                                        },
                                        border = BorderStroke(1.dp, PayTunai),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_wa_ready_button"),
                                    ) {
                                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = PayTunai, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("WA Siap Diambil", color = PayTunai, fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val msg = BusinessRules.buildReadyForDeliveryWaMessage(identity, transaction)
                                            ReceiptAndExportUtil.openWhatsAppReceipt(context, transaction.customerWhatsapp, msg)
                                        },
                                        border = BorderStroke(1.dp, DlgBlue),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_wa_delivery_button"),
                                    ) {
                                        Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = DlgBlue, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("WA Siap Diantar", color = DlgBlue, fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (!isPaid && remaining > 0L) {
                                OutlinedButton(
                                    onClick = {
                                        val msg = BusinessRules.buildPaymentReminderWaMessage(identity, transaction)
                                        ReceiptAndExportUtil.openWhatsAppReceipt(context, transaction.customerWhatsapp, msg)
                                    },
                                    border = BorderStroke(1.dp, DlgAmber),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("detail_wa_reminder_button"),
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = DlgAmber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("WA: Pengingat Belum Lunas", color = DlgAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.size(2.dp))

                    Button(
                        onClick = onEditOrder,
                        colors = ButtonDefaults.buttonColors(containerColor = DlgBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("detail_edit_order_button"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("EDIT PESANAN", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = if (appSettings.enableThermalPrinter) 4.dp else 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = PayTunaiBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    ReceiptAndExportUtil.openWhatsAppReceiptWithOptionalPhoto(
                                        context,
                                        transaction.customerWhatsapp,
                                        receiptText,
                                        scalePhotoUri,
                                    )
                                }
                                .testTag("detail_whatsapp_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = PayTunai, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("WHATSAPP", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PayTunai)
                            }
                        }

                        Surface(
                            color = DlgBlueSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenStruk)
                                .testTag("detail_struk_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = DlgBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("STRUK", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DlgBlue)
                            }
                        }
                    }

                    // Thermal Printer button (Toggle #9)
                    if (appSettings.enableThermalPrinter) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !ThermalPrinterUtil.hasBluetoothPermission(context)) {
                                    btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                } else {
                                    loadPrintersAndOpen()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DlgBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .heightIn(min = 48.dp)
                                .testTag("detail_print_thermal_button"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, tint = DlgNavy, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Cetak Struk Bluetooth (${appSettings.printerWidthMm}mm)", color = DlgNavy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = DlgNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Two-step order completion dialog:
 * 1) Two WhatsApp notification choices (Siap Diambil / Siap Diantar) — opening WA does NOT change order status.
 * 2) Two explicit handover confirmations (SUDAH DIAMBIL / SUDAH DIANTAR) — only these mark the order completed.
 */
@Composable
fun OrderCompletionDialog(
    identity: BusinessIdentity,
    transaction: LaundryTransaction,
    onConfirmHandover: (BusinessRules.HandoverMethod) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hasWa = transaction.customerWhatsapp.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pesanan Selesai",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = DlgNavy,
                        )
                        Text(
                            text = "${transaction.orderNumber} • ${transaction.customerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = SlateMuted)
                    }
                }

                HorizontalDivider(color = DlgBorder)

                // Step 1: WhatsApp notifications (does NOT change status)
                Text(
                    text = "1. Kirim Notifikasi WhatsApp (Opsional)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DlgNavy,
                )
                Text(
                    text = if (hasWa) {
                        "Membuka WhatsApp tidak otomatis mengubah status pesanan. Pastikan Anda menekan Kirim di WhatsApp."
                    } else {
                        "Nomor WhatsApp pelanggan belum tercatat pada transaksi ini."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                OutlinedButton(
                    onClick = {
                        val msg = BusinessRules.buildReadyForPickupWaMessage(identity, transaction)
                        ReceiptAndExportUtil.openWhatsAppReceipt(context, transaction.customerWhatsapp, msg)
                    },
                    enabled = hasWa,
                    border = BorderStroke(1.dp, PayTunai),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("completion_wa_pickup_button"),
                ) {
                    Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = if (hasWa) PayTunai else SlateMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PESANAN SIAP DIAMBIL (WA)",
                        color = if (hasWa) PayTunai else SlateMuted,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = {
                        val msg = BusinessRules.buildReadyForDeliveryWaMessage(identity, transaction)
                        ReceiptAndExportUtil.openWhatsAppReceipt(context, transaction.customerWhatsapp, msg)
                    },
                    enabled = hasWa,
                    border = BorderStroke(1.dp, DlgBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("completion_wa_delivery_button"),
                ) {
                    Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = if (hasWa) DlgBlue else SlateMuted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PESANAN SIAP DIANTAR (WA)",
                        color = if (hasWa) DlgBlue else SlateMuted,
                        fontWeight = FontWeight.Bold,
                    )
                }

                HorizontalDivider(color = DlgBorder)

                // Step 2: Explicit handover confirmation
                Text(
                    text = "2. Konfirmasi Penyerahan Cucian",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DlgNavy,
                )
                Text(
                    text = "Status berubah selesai & keluar dari pengingat aktif hanya setelah Anda mengonfirmasi cucian sudah diserahkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onConfirmHandover(BusinessRules.HandoverMethod.DIAMBIL) },
                        colors = ButtonDefaults.buttonColors(containerColor = PayTunai),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("completion_confirm_picked_up_button"),
                    ) {
                        Text("SUDAH DIAMBIL", fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onConfirmHandover(BusinessRules.HandoverMethod.DIANTAR) },
                        colors = ButtonDefaults.buttonColors(containerColor = DlgBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("completion_confirm_delivered_button"),
                    ) {
                        Text("SUDAH DIANTAR", fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("completion_cancel_button"),
                ) {
                    Text("Nanti / Tutup", color = SlateMuted)
                }
            }
        }
    }
}

private data class EditableOrderLine(
    val detailId: String,
    val serviceId: String,
    val serviceName: String,
    val unit: String,
    var qtyText: String,
    var priceText: String,
)

@Composable
fun EditOrderDialog(
    transaction: LaundryTransaction,
    details: List<TransactionDetail>,
    services: List<LaundryService>,
    appSettings: AppSettings,
    isSaving: Boolean,
    onSave: (
        customerName: String,
        customerWhatsapp: String,
        updatedItems: List<TransactionDetail>,
        paymentMethod: PaymentMethod,
        transactionDate: String,
        deliveryDate: String,
        notes: String,
        pieceCount: Long,
        discount: Long,
        deliveryFee: Long,
        expressFee: Long,
        dpAmount: Long,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var customerName by remember(transaction) { mutableStateOf(transaction.customerName) }
    var customerWa by remember(transaction) { mutableStateOf(transaction.customerWhatsapp) }
    var transactionDate by remember(transaction) {
        mutableStateOf(transaction.transactionDate.ifBlank { BusinessRules.todayDateStr() })
    }
    var deliveryDate by remember(transaction) {
        mutableStateOf(transaction.deliveryDate.ifBlank { BusinessRules.todayDateStr() })
    }
    var hasManualDeliveryDate by remember(transaction) { mutableStateOf(false) }
    var notes by remember(transaction) { mutableStateOf(transaction.notes) }
    var pieceCountText by remember(transaction) { mutableStateOf(if (transaction.pieceCount > 0L) transaction.pieceCount.toString() else "") }
    var discountText by remember(transaction) { mutableStateOf(if (transaction.discount > 0L) transaction.discount.toString() else "") }
    var deliveryFeeText by remember(transaction) { mutableStateOf(if (transaction.deliveryFee > 0L) transaction.deliveryFee.toString() else "") }
    var expressFeeText by remember(transaction) { mutableStateOf(if (transaction.expressFee > 0L) transaction.expressFee.toString() else "") }
    var dpText by remember(transaction) {
        mutableStateOf(
            if (transaction.paymentStatus != PaymentStatus.LUNAS.key && transaction.amountPaid > 0L) transaction.amountPaid.toString() else ""
        )
    }
    var selectedPayment by remember(transaction) { mutableStateOf(PaymentMethod.fromKey(transaction.paymentMethod)) }
    var showAddServicePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeServices = remember(services) {
        val list = services.filter { it.active }
        if (list.isEmpty()) DEFAULT_SERVICES else list
    }

    val lines = remember(details) {
        mutableStateListOf<EditableOrderLine>().apply {
            details.forEach { d ->
                add(
                    EditableOrderLine(
                        detailId = d.detailId,
                        serviceId = d.serviceId,
                        serviceName = d.serviceName,
                        unit = d.unit,
                        qtyText = BusinessRules.formatQuantity(d.quantity).replace(',', '.'),
                        priceText = d.unitPrice.toString(),
                    )
                )
            }
        }
    }

    val subtotal = lines.sumOf {
        val q = it.qtyText.toDoubleOrNull() ?: 0.0
        val p = it.priceText.toLongOrNull() ?: 0L
        Math.round(q * p)
    }
    val discountVal = discountText.toLongOrNull() ?: 0L
    val deliveryFeeVal = deliveryFeeText.toLongOrNull() ?: 0L
    val expressFeeVal = expressFeeText.toLongOrNull() ?: 0L
    val grandTotal = BusinessRules.roundToThousand((subtotal - discountVal + deliveryFeeVal + expressFeeVal).coerceAtLeast(0L))

    if (showAddServicePicker) {
        AlertDialog(
            onDismissRequest = { showAddServicePicker = false },
            title = { Text("Tambah Layanan ke Pesanan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeServices.forEach { svc ->
                        Surface(
                            color = DlgBlueSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    lines.add(
                                        EditableOrderLine(
                                            detailId = "new_${System.currentTimeMillis()}_${lines.size}",
                                            serviceId = svc.serviceId,
                                            serviceName = svc.name,
                                            unit = svc.unit,
                                            qtyText = "1",
                                            priceText = svc.price.toString(),
                                        )
                                    )
                                    showAddServicePicker = false
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(svc.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy, modifier = Modifier.weight(1f))
                                Text("${BusinessRules.formatRupiahCompact(svc.price)}/${svc.unit}", style = MaterialTheme.typography.labelMedium, color = DlgBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddServicePicker = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Tutup") }
            },
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 780.dp),
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 10.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("EDIT PESANAN", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                    Surface(color = DlgBlueSoft, shape = RoundedCornerShape(50.dp)) {
                        Text("MODE EDIT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = DlgBlue, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }

                HorizontalDivider(color = DlgBorder)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val currentIsExpress = (expressFeeVal > 0L) ||
                        lines.any { it.serviceName.contains("express", ignoreCase = true) }
                    val estDayDiff = BusinessRules.daysBetweenDates(transactionDate, deliveryDate).coerceAtLeast(0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DlgBlueSoft,
                            border = BorderStroke(1.dp, DlgBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showDatePickerDialog(context, transactionDate) { picked ->
                                        transactionDate = picked
                                        if (!hasManualDeliveryDate) {
                                            deliveryDate = BusinessRules.calculateEstimatedDeliveryDate(
                                                enteredDateStr = picked,
                                                enteredTimeStr = transaction.transactionTime.ifBlank { "09:00" },
                                                isExpress = currentIsExpress,
                                            )
                                        }
                                    }
                                }
                                .testTag("edit_order_tx_date_button"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(14.dp), tint = DlgBlue)
                                    Text("Tanggal Pesan", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                                Text(
                                    text = BusinessRules.formatReadableDate(transactionDate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DlgNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DlgBlueSoft,
                            border = BorderStroke(1.dp, DlgBlue.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showDatePickerDialog(context, deliveryDate) { picked ->
                                        deliveryDate = picked
                                        hasManualDeliveryDate = true
                                    }
                                }
                                .testTag("edit_order_delivery_date_button"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = DlgBlue)
                                    Text("Estimasi Selesai", style = MaterialTheme.typography.labelSmall, color = DlgBlue)
                                }
                                Text(
                                    text = BusinessRules.formatReadableDate(deliveryDate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = DlgNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Text(
                        text = if (currentIsExpress) {
                            "Layanan Express (1 hari) • Selisih $estDayDiff hari"
                        } else {
                            "Layanan Reguler (3 hari) • Selisih $estDayDiff hari"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )

                    Text("Nama Pelanggan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                    OutlinedTextField(value = customerName, onValueChange = { customerName = it; errorMsg = null }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())

                    Text("Nomor WhatsApp", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                    OutlinedTextField(value = customerWa, onValueChange = { customerWa = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())

                    if (appSettings.enableOrderNotesAndPieces) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Catatan (opsional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Text("Daftar Layanan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy)

                    lines.forEachIndexed { idx, line ->
                        val q = line.qtyText.toDoubleOrNull() ?: 0.0
                        val p = line.priceText.toLongOrNull() ?: 0L
                        val lineSub = Math.round(q * p)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, DlgBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(line.serviceName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = line.qtyText,
                                        onValueChange = { v -> lines[idx] = line.copy(qtyText = v.replace(',', '.')) },
                                        label = { Text("Jumlah (${line.unit})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = line.priceText,
                                        onValueChange = { v -> lines[idx] = line.copy(priceText = v.filter { it.isDigit() }) },
                                        label = { Text("Harga/${line.unit}") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    if (lines.size > 1) {
                                        Box(
                                            modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(8.dp)).clickable { lines.removeAt(idx) }.padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            Text("Hapus layanan", style = MaterialTheme.typography.labelMedium, color = PayUnpaid)
                                        }
                                    } else {
                                        Text("Subtotal", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    }
                                    Text(BusinessRules.formatRupiahCompact(lineSub), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                                }
                            }
                        }
                    }

                    if (appSettings.enableFullOrderEdit) {
                        OutlinedButton(
                            onClick = { showAddServicePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DlgBlue),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("edit_add_service_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = DlgBlue)
                            Spacer(Modifier.width(6.dp))
                            Text("Tambah Layanan", color = DlgBlue, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(shape = RoundedCornerShape(16.dp), color = DlgLavender, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Total Pesanan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                            Text(BusinessRules.formatRupiahCompact(grandTotal), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = DlgPurple)
                        }
                    }

                    if (appSettings.enableReceivablesAndDp) {
                        OutlinedTextField(
                            value = dpText,
                            onValueChange = {
                                dpText = it.filter { c -> c.isDigit() }
                                if ((it.toLongOrNull() ?: 0L) > 0L) {
                                    selectedPayment = PaymentMethod.BELUM_BAYAR
                                }
                            },
                            label = { Text("DP / Sudah Dibayar Sebagian (Rp, opsional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Text("Metode Pembayaran", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                    val payPairs = listOf(
                        listOf(
                            Triple(PaymentMethod.TUNAI, "Tunai", PayTunai to PayTunaiBg),
                            Triple(PaymentMethod.TRANSFER, "Transfer", PayTransfer to PayTransferBg),
                        ),
                        listOf(
                            Triple(PaymentMethod.QRIS, "QRIS", PayQris to PayQrisBg),
                            Triple(PaymentMethod.BELUM_BAYAR, "Belum Bayar", PayUnpaid to PayUnpaidBg),
                        ),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        payPairs.forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { (method, label, colors) ->
                                    val selected = selectedPayment == method
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) colors.first else colors.second,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { selectedPayment = method },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (selected) PureWhite else colors.first, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, color = PayUnpaid, style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider(color = DlgBorder)

                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled = !isSaving, onClick = onDismiss),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("BATAL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DlgNavy)
                        }
                    }
                    Button(
                        onClick = {
                            if (customerName.isBlank()) {
                                errorMsg = "Nama pelanggan wajib diisi."
                                return@Button
                            }
                            val built = lines.mapNotNull { l ->
                                val q = l.qtyText.toDoubleOrNull() ?: 0.0
                                val p = l.priceText.toLongOrNull() ?: 0L
                                if (q <= 0.0) null
                                else TransactionDetail(
                                    detailId = l.detailId,
                                    transactionId = transaction.transactionId,
                                    serviceId = l.serviceId,
                                    serviceName = l.serviceName,
                                    quantity = q,
                                    unit = l.unit,
                                    unitPrice = p,
                                    subtotal = Math.round(q * p),
                                )
                            }
                            if (built.isEmpty()) {
                                errorMsg = "Minimal 1 layanan dengan jumlah > 0."
                                return@Button
                            }
                            onSave(
                                customerName,
                                customerWa,
                                built,
                                selectedPayment,
                                transactionDate,
                                deliveryDate,
                                notes,
                                pieceCountText.toLongOrNull() ?: 0L,
                                discountVal,
                                deliveryFeeVal,
                                expressFeeVal,
                                dpText.toLongOrNull() ?: 0L,
                            )
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = DlgBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("edit_order_save_button"),
                    ) {
                        Text(if (isSaving) "MENYIMPAN..." else "SIMPAN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
