package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.LaundryTransaction
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String,
)

/**
 * ESC/POS Bluetooth thermal printer utility supporting 58mm (32 cols) and 80mm (48 cols).
 * Uses only paired bondedDevices (no location permission required).
 */
object ThermalPrinterUtil {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): Result<List<PairedPrinter>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(SecurityException("Izin Bluetooth belum diberikan."))
        }
        val adapter = getAdapter(context)
            ?: return Result.failure(IllegalStateException("Perangkat tidak memiliki Bluetooth."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth sedang mati. Aktifkan Bluetooth terlebih dahulu."))
        }
        val devices: Set<BluetoothDevice> = adapter.bondedDevices.orEmpty()
        return Result.success(
            devices.map { PairedPrinter(name = it.name ?: "Printer BT", address = it.address) }
                .sortedBy { it.name.lowercase() }
        )
    }

    fun buildEscPosReceipt(
        identity: BusinessIdentity,
        receiptSettings: ReceiptSettings,
        tx: LaundryTransaction,
        details: List<TransactionDetail>,
        paperWidthMm: Int = 58,
    ): String {
        val cols = if (paperWidthMm >= 80) 48 else 32
        val divider = "-".repeat(cols)

        fun center(text: String): String {
            val clean = text.take(cols)
            val pad = ((cols - clean.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + clean
        }

        fun pairLine(left: String, right: String): String {
            val maxLeft = (cols - right.length - 1).coerceAtLeast(4)
            val l = left.take(maxLeft)
            val space = (cols - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(space) + right
        }

        val sb = StringBuilder()
        sb.appendLine(center(identity.name.uppercase()))
        if (identity.slogan.isNotBlank()) sb.appendLine(center(identity.slogan))
        if (identity.whatsapp.isNotBlank()) sb.appendLine(center("WA: ${identity.whatsapp}"))
        sb.appendLine(divider)
        val dueInfo = BusinessRules.calculateDueDateInfo(tx, details)
        val masterConfig = ReceiptMasterConfig()
        sb.appendLine(pairLine("Order", tx.orderNumber))
        sb.appendLine(pairLine("Masuk", tx.transactionDate))
        sb.appendLine(pairLine("Layanan", "${dueInfo.speed.label} (${dueInfo.estimateDayLabel})"))
        sb.appendLine(pairLine(masterConfig.estimateLabel.take(10), dueInfo.dueDateStr))
        sb.appendLine(pairLine("Nama", tx.customerName))
        if (tx.pieceCount > 0L) sb.appendLine(pairLine("Potong", "${tx.pieceCount} pcs"))
        val cleanNotes = BusinessRules.cleanDisplayNotes(tx.notes)
        if (cleanNotes.isNotBlank()) sb.appendLine("Catatan: ${cleanNotes.take(cols * 2)}")
        sb.appendLine(divider)
        details.forEach { d ->
            sb.appendLine(d.serviceName.take(cols))
            val qtyStr = "${BusinessRules.formatQuantity(d.quantity)} ${d.unit} x ${BusinessRules.formatRupiahCompact(d.unitPrice)}"
            sb.appendLine(pairLine(qtyStr, BusinessRules.formatRupiahCompact(d.subtotal)))
        }
        sb.appendLine(divider)
        if (tx.discount > 0L || tx.deliveryFee > 0L || tx.expressFee > 0L) {
            sb.appendLine(pairLine("Subtotal", BusinessRules.formatRupiahCompact(tx.subtotal)))
        }
        if (tx.discount > 0L) sb.appendLine(pairLine("Diskon", "-${BusinessRules.formatRupiahCompact(tx.discount)}"))
        if (tx.deliveryFee > 0L) sb.appendLine(pairLine("Ongkir", "+${BusinessRules.formatRupiahCompact(tx.deliveryFee)}"))
        if (tx.expressFee > 0L) sb.appendLine(pairLine("Express", "+${BusinessRules.formatRupiahCompact(tx.expressFee)}"))
        sb.appendLine(pairLine("TOTAL", BusinessRules.formatRupiahCompact(tx.total)))
        val method = PaymentMethod.fromKey(tx.paymentMethod)
        val status = PaymentStatus.fromKey(tx.paymentStatus)
        sb.appendLine(pairLine("Bayar", "${method.label} (${status.label})"))
        sb.appendLine(pairLine("Diterima", BusinessRules.formatRupiahCompact(tx.amountPaid)))
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        if (status != PaymentStatus.LUNAS && remaining > 0L) {
            sb.appendLine(pairLine("Sisa", BusinessRules.formatRupiahCompact(remaining)))
        }
        sb.appendLine(divider)
        if (receiptSettings.footerMessage.isNotBlank()) {
            sb.appendLine(center(receiptSettings.footerMessage.take(cols)))
        }
        sb.appendLine()
        sb.appendLine()
        return sb.toString()
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        deviceAddress: String,
        escPosText: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasBluetoothPermission(context)) {
                throw SecurityException("Izin Bluetooth belum diberikan.")
            }
            val adapter = getAdapter(context)
                ?: throw IllegalStateException("Bluetooth tidak tersedia di perangkat ini.")
            if (!adapter.isEnabled) {
                throw IllegalStateException("Bluetooth belum diaktifkan.")
            }
            val device = adapter.getRemoteDevice(deviceAddress)
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            try {
                adapter.cancelDiscovery()
                socket.connect()
                val out = socket.outputStream
                // ESC @ initialize printer
                out.write(byteArrayOf(0x1B, 0x40))
                out.write(escPosText.toByteArray(Charsets.ISO_8859_1))
                // Feed 3 lines
                out.write(byteArrayOf(0x1B, 0x64, 0x03))
                out.flush()
            } finally {
                try {
                    socket.close()
                } catch (_: Exception) {
                }
            }
        }
    }
}
