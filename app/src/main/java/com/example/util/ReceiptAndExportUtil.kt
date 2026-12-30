package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.Customer
import com.example.data.Expense
import com.example.data.FontSettings
import com.example.data.LaundryService
import com.example.data.LaundryTransaction
import com.example.data.NotificationSettings
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object ReceiptAndExportUtil {
    private const val CHANNEL_ID = "mama_diba_cashier_channel"

    fun copyTextToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Nota teks berhasil disalin", Toast.LENGTH_SHORT).show()
    }

    /**
     * Opens WhatsApp Click to Chat with pre-filled receipt message.
     * Note: Does NOT claim the message was sent automatically.
     */
    fun openWhatsAppReceipt(context: Context, phoneRaw: String, message: String) {
        val normalized = BusinessRules.normalizeWhatsappNumber(phoneRaw)
        if (normalized.isBlank()) {
            Toast.makeText(context, "Nomor WhatsApp pelanggan belum diisi", Toast.LENGTH_SHORT).show()
            return
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$normalized?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Aplikasi WhatsApp / browser tidak ditemukan", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Shares receipt text + optional scale photo directly to WhatsApp via ACTION_SEND.
     * Falls back cleanly to standard WhatsApp Click to Chat when no photo is attached.
     */
    fun openWhatsAppReceiptWithOptionalPhoto(
        context: Context,
        phoneRaw: String,
        message: String,
        photoUri: Uri?,
    ) {
        if (photoUri == null) {
            openWhatsAppReceipt(context, phoneRaw, message)
            return
        }
        AppLocalPrefs.grantReadToWhatsApp(context, photoUri)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, photoUri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(sendIntent)
        } catch (_: Exception) {
            val chooser = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, photoUri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(
                    Intent.createChooser(chooser, "Kirim Foto Timbangan & Nota")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                openWhatsAppReceipt(context, phoneRaw, message)
            }
        }
    }

    /**
     * Generates a crisp PNG receipt bitmap for sharing via FileProvider.
     */
    fun generateReceiptBitmap(
        identity: BusinessIdentity,
        receiptSettings: ReceiptSettings,
        tx: LaundryTransaction,
        details: List<TransactionDetail>,
        masterConfig: ReceiptMasterConfig = ReceiptMasterConfig(),
    ): Bitmap {
        val width = 820
        val lineHeight = 36f
        val extraHeight = (details.size * 76) + 740
        val bitmap = Bitmap.createBitmap(width, extraHeight.coerceAtLeast(920), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        canvas.drawColor(Color.parseColor("#F0F7FF"))

        // Receipt card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, bitmap.height - 28f), 28f, 28f, cardPaint)

        // Navy Header Banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F2A4A") }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, 210f), 28f, 28f, headerPaint)
        canvas.drawRect(28f, 170f, width - 28f, 210f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sloganPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0F2FE")
            textSize = 18f
            textAlign = Paint.Align.CENTER
        }

        val cx = width / 2f
        val titleText = masterConfig.headerTitle.trim().ifBlank { identity.name }.uppercase()
        canvas.drawText(titleText, cx, 98f, titlePaint)
        canvas.drawText(identity.slogan, cx, 136f, sloganPaint)
        val subParts = buildList {
            if (masterConfig.showWhatsapp && identity.whatsapp.isNotBlank()) add("WA: ${identity.whatsapp}")
            if (masterConfig.showHours && identity.operatingHours.isNotBlank()) add(identity.operatingHours)
        }
        if (subParts.isNotEmpty()) {
            canvas.drawText(subParts.joinToString(" • "), cx, 174f, subHeaderPaint)
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 22f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2A4A")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valueRightPaint = Paint(valuePaint).apply { textAlign = Paint.Align.RIGHT }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 2f
        }

        var y = 266f
        val leftX = 64f
        val rightX = width - 64f

        fun drawRow(label: String, value: String) {
            canvas.drawText(label, leftX, y, labelPaint)
            canvas.drawText(value, rightX, y, valueRightPaint)
            y += lineHeight
        }

        val dueInfo = BusinessRules.calculateDueDateInfo(tx, details)
        val estLabel = masterConfig.estimateLabel.trim().ifBlank { "Estimasi Selesai" }
        drawRow("No. Order", tx.orderNumber)
        drawRow("Masuk", BusinessRules.formatReadableDate(tx.transactionDate))
        drawRow("Layanan", "${dueInfo.speed.label} (${dueInfo.estimateDayLabel})")
        drawRow(estLabel, BusinessRules.formatReadableDate(dueInfo.dueDateStr))
        drawRow("Pelanggan", tx.customerName)
        if (tx.customerWhatsapp.isNotBlank()) drawRow("WhatsApp", tx.customerWhatsapp)
        if (tx.pieceCount > 0L) drawRow("Jumlah Potong", "${tx.pieceCount} pcs")
        val cleanNotes = BusinessRules.cleanDisplayNotes(tx.notes)
        if (cleanNotes.isNotBlank()) {
            drawRow("Catatan", cleanNotes.take(40))
        }
        if (masterConfig.headerNote.isNotBlank()) {
            drawRow("Info", masterConfig.headerNote.take(42))
        }

        y += 10f
        canvas.drawLine(leftX, y, rightX, y, linePaint)
        y += 38f

        val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2A4A")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val itemSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 21f
        }

        details.forEach { d ->
            canvas.drawText(d.serviceName, leftX, y, itemTitlePaint)
            y += 30f
            val qtyStr = "${BusinessRules.formatQuantity(d.quantity)} ${d.unit} x ${BusinessRules.formatRupiah(d.unitPrice)}"
            canvas.drawText(qtyStr, leftX, y, itemSubPaint)
            canvas.drawText(BusinessRules.formatRupiah(d.subtotal), rightX, y, valueRightPaint)
            y += 42f
        }

        canvas.drawLine(leftX, y, rightX, y, linePaint)
        y += 40f

        val hasAdj = tx.discount > 0L || tx.deliveryFee > 0L || tx.expressFee > 0L
        if (hasAdj) {
            drawRow("Subtotal", BusinessRules.formatRupiah(tx.subtotal))
        }
        if (tx.discount > 0L) drawRow("Diskon", "-${BusinessRules.formatRupiah(tx.discount)}")
        if (tx.deliveryFee > 0L) drawRow("Ongkir Antar-Jemput", "+${BusinessRules.formatRupiah(tx.deliveryFee)}")
        if (tx.expressFee > 0L) drawRow("Biaya Express", "+${BusinessRules.formatRupiah(tx.expressFee)}")

        val totalBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") }
        canvas.drawRoundRect(RectF(leftX - 12f, y - 34f, rightX + 12f, y + 26f), 14f, 14f, totalBg)
        val totalLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2A4A")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val totalValPaint = Paint(totalLabelPaint).apply {
            color = Color.parseColor("#0284C7")
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TOTAL", leftX + 6f, y + 4f, totalLabelPaint)
        canvas.drawText(BusinessRules.formatRupiah(tx.total), rightX - 6f, y + 4f, totalValPaint)
        y += 68f

        val method = PaymentMethod.fromKey(tx.paymentMethod)
        val status = PaymentStatus.fromKey(tx.paymentStatus)
        drawRow("Pembayaran", "${method.label} (${status.label})")
        drawRow("Uang Diterima", BusinessRules.formatRupiah(tx.amountPaid))
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        if (status != PaymentStatus.LUNAS && remaining > 0L) {
            drawRow("Sisa Tagihan", BusinessRules.formatRupiah(remaining))
        }

        y += 26f
        canvas.drawLine(leftX, y, rightX, y, linePaint)
        y += 40f

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        if (masterConfig.showFooter && receiptSettings.footerMessage.isNotBlank()) {
            wrapText(receiptSettings.footerMessage, 54).take(4).forEach { line ->
                canvas.drawText(line, cx, y, footerPaint)
                y += 28f
            }
            y += 12f
        }
        if (masterConfig.showAddress && identity.address.isNotBlank()) {
            val addrPaint = Paint(footerPaint).apply {
                textSize = 16f
                color = Color.parseColor("#94A3B8")
            }
            wrapText(identity.address, 66).take(2).forEach { line ->
                canvas.drawText(line, cx, y, addrPaint)
                y += 22f
            }
        }

        val finalHeight = (y + 52f).toInt().coerceIn(500, bitmap.height)
        return Bitmap.createBitmap(bitmap, 0, 0, width, finalHeight)
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        words.forEach { word ->
            if ((current + " " + word).trim().length <= maxChars) {
                current = "$current $word".trim()
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    fun shareReceiptImage(context: Context, bitmap: Bitmap, orderNumber: String) {
        try {
            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val file = File(dir, "Nota_${orderNumber}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Nota digital Mama Diba Laundry - $orderNumber")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Nota Gambar"))
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membagikan nota gambar", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildBackupJson(
        identity: BusinessIdentity,
        receiptSettings: ReceiptSettings,
        notificationSettings: NotificationSettings,
        fontSettings: FontSettings,
        appSettings: AppSettings,
        customers: List<Customer>,
        services: List<LaundryService>,
        transactions: List<LaundryTransaction>,
        details: List<TransactionDetail>,
        expenses: List<Expense>,
    ): String {
        val root = JSONObject()
        root.put("exportedAt", "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB")
        root.put("app", "Mama Diba Laundry")

        root.put("customers", JSONArray().apply {
            customers.forEach { c ->
                put(JSONObject().apply {
                    put("customerId", c.customerId)
                    put("name", c.name)
                    put("whatsapp", c.whatsapp)
                    put("memberNumber", c.memberNumber)
                    put("address", c.address)
                })
            }
        })

        root.put("services", JSONArray().apply {
            services.forEach { s ->
                put(JSONObject().apply {
                    put("serviceId", s.serviceId)
                    put("name", s.name)
                    put("unit", s.unit)
                    put("price", s.price)
                    put("active", s.active)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            transactions.forEach { t ->
                put(JSONObject().apply {
                    put("transactionId", t.transactionId)
                    put("orderNumber", t.orderNumber)
                    put("transactionDate", t.transactionDate)
                    put("transactionTime", t.transactionTime)
                    put("customerId", t.customerId)
                    put("customerName", t.customerName)
                    put("customerWhatsapp", t.customerWhatsapp)
                    put("subtotal", t.subtotal)
                    put("total", t.total)
                    put("amountPaid", t.amountPaid)
                    put("paymentMethod", t.paymentMethod)
                    put("paymentStatus", t.paymentStatus)
                    put("deliveryDate", t.deliveryDate)
                    put("completed", t.completed)
                    put("notes", t.notes)
                    put("pieceCount", t.pieceCount)
                    put("discount", t.discount)
                    put("deliveryFee", t.deliveryFee)
                    put("expressFee", t.expressFee)
                })
            }
        })

        root.put("transactionDetails", JSONArray().apply {
            details.forEach { d ->
                put(JSONObject().apply {
                    put("detailId", d.detailId)
                    put("transactionId", d.transactionId)
                    put("serviceId", d.serviceId)
                    put("serviceName", d.serviceName)
                    put("quantity", d.quantity)
                    put("unit", d.unit)
                    put("unitPrice", d.unitPrice)
                    put("subtotal", d.subtotal)
                })
            }
        })

        root.put("expenses", JSONArray().apply {
            expenses.forEach { e ->
                put(JSONObject().apply {
                    put("expenseId", e.expenseId)
                    put("date", e.date)
                    put("itemName", e.itemName)
                    put("quantity", e.quantity)
                    put("unit", e.unit)
                    put("totalPrice", e.totalPrice)
                    put("category", e.category)
                })
            }
        })

        root.put("settings", JSONObject().apply {
            put("businessName", identity.name)
            put("footerMessage", receiptSettings.footerMessage)
            put("fontSize", fontSettings.fontSize)
            put("defaultDeliveryDays", appSettings.defaultDeliveryDays)
            put("notificationsEnabled", JSONObject().apply {
                put("newOrder", notificationSettings.newOrder)
                put("toProcess", notificationSettings.toProcess)
                put("dueToday", notificationSettings.dueToday)
                put("late", notificationSettings.late)
                put("paymentReceived", notificationSettings.paymentReceived)
                put("newExpense", notificationSettings.newExpense)
                put("dataSync", notificationSettings.dataSync)
            })
        })

        return root.toString(2)
    }

    fun buildTransactionsCsv(
        transactions: List<LaundryTransaction>,
        expenses: List<Expense>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("JENIS,NO_ORDER_ATAU_ID,TANGGAL,WAKTU,NAMA,WHATSAPP,METODE,STATUS,SUBTOTAL,TOTAL,DIBAYAR,TARGET_KIRIM")
        transactions.forEach { t ->
            sb.appendLine(
                listOf(
                    "TRANSAKSI",
                    t.orderNumber,
                    t.transactionDate,
                    t.transactionTime,
                    csvEscape(t.customerName),
                    t.customerWhatsapp,
                    t.paymentMethod,
                    t.paymentStatus,
                    t.subtotal.toString(),
                    t.total.toString(),
                    t.amountPaid.toString(),
                    t.deliveryDate,
                ).joinToString(",")
            )
        }
        expenses.forEach { e ->
            sb.appendLine(
                listOf(
                    "PENGELUARAN",
                    e.expenseId,
                    e.date,
                    "-",
                    csvEscape(e.itemName),
                    "-",
                    "${BusinessRules.formatQuantity(e.quantity)} ${e.unit}",
                    "KELUAR",
                    e.totalPrice.toString(),
                    e.totalPrice.toString(),
                    e.totalPrice.toString(),
                    "-",
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildSixSheetCsvMap(
        identity: BusinessIdentity,
        customers: List<Customer>,
        services: List<LaundryService>,
        transactions: List<LaundryTransaction>,
        details: List<TransactionDetail>,
        expenses: List<Expense>,
    ): Map<String, String> {
        val pelanggan = StringBuilder().apply {
            appendLine("ID Pelanggan,Nama Pelanggan,Nomor WA,Nomor Member,Alamat,Tanggal Daftar")
            customers.forEach { c ->
                val regDate = c.registeredAt?.toDate()?.let { BusinessRules.todayDateStr(it) } ?: ""
                appendLine(listOf(c.customerId, csvEscape(c.name), c.whatsapp, c.memberNumber, csvEscape(c.address), regDate).joinToString(","))
            }
        }.toString()

        val layanan = StringBuilder().apply {
            appendLine("ID Layanan,Nama Layanan,Satuan,Harga,Status")
            services.forEach { s ->
                appendLine(listOf(s.serviceId, csvEscape(s.name), s.unit, s.price.toString(), if (s.active) "Aktif" else "Nonaktif").joinToString(","))
            }
        }.toString()

        val transaksi = StringBuilder().apply {
            appendLine("ID Transaksi,Nomor Order,Tanggal,Jam,ID Pelanggan,Nama Pelanggan,Total,Harga Dibayar,Metode Pembayaran,Status")
            transactions.forEach { t ->
                appendLine(
                    listOf(
                        t.transactionId,
                        t.orderNumber,
                        t.transactionDate,
                        t.transactionTime,
                        t.customerId,
                        csvEscape(t.customerName),
                        t.total.toString(),
                        t.amountPaid.toString(),
                        t.paymentMethod,
                        t.paymentStatus,
                    ).joinToString(",")
                )
            }
        }.toString()

        val detail = StringBuilder().apply {
            appendLine("ID Detail,ID Transaksi,ID Layanan,Nama Layanan,Jumlah,Satuan,Harga Satuan,Subtotal")
            details.forEach { d ->
                appendLine(
                    listOf(
                        d.detailId,
                        d.transactionId,
                        d.serviceId,
                        csvEscape(d.serviceName),
                        BusinessRules.formatQuantity(d.quantity).replace(',', '.'),
                        d.unit,
                        d.unitPrice.toString(),
                        d.subtotal.toString(),
                    ).joinToString(",")
                )
            }
        }.toString()

        val pengeluaran = StringBuilder().apply {
            appendLine("ID Pengeluaran,Tanggal,Nama Barang,Jumlah,Satuan,Total Harga")
            expenses.forEach { e ->
                appendLine(
                    listOf(
                        e.expenseId,
                        e.date,
                        csvEscape(e.itemName),
                        BusinessRules.formatQuantity(e.quantity).replace(',', '.'),
                        e.unit,
                        e.totalPrice.toString(),
                    ).joinToString(",")
                )
            }
        }.toString()

        val petunjuk = StringBuilder().apply {
            appendLine("KETERANGAN,ISI")
            appendLine(listOf(csvEscape("Nama Usaha"), csvEscape(identity.name)).joinToString(","))
            appendLine(listOf(csvEscape("Slogan"), csvEscape(identity.slogan)).joinToString(","))
            appendLine(listOf(csvEscape("Email Resmi"), csvEscape(identity.email)).joinToString(","))
            appendLine(listOf(csvEscape("WhatsApp"), csvEscape(identity.whatsapp)).joinToString(","))
            appendLine(listOf(csvEscape("Alamat"), csvEscape(identity.address)).joinToString(","))
            appendLine(listOf(csvEscape("Jam Operasional"), csvEscape(identity.operatingHours)).joinToString(","))
            appendLine(listOf(csvEscape("Diekspor Pada"), csvEscape("${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB")).joinToString(","))
        }.toString()

        return linkedMapOf(
            "Pelanggan.csv" to pelanggan,
            "Layanan.csv" to layanan,
            "Transaksi.csv" to transaksi,
            "Detail_Transaksi.csv" to detail,
            "Pengeluaran.csv" to pengeluaran,
            "PETUNJUK.csv" to petunjuk,
        )
    }

    private fun csvEscape(value: String): String =
        "\"${value.replace("\"", "\"\"")}\""

    fun shareExportFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        title: String,
    ) {
        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal mengekspor berkas", Toast.LENGTH_SHORT).show()
        }
    }

    fun showCashierNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Notifikasi Kasir Mama Diba",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked
        }
    }
}
