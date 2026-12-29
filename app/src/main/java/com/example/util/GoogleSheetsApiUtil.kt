package com.example.util

import android.app.PendingIntent
import android.content.Context
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.Customer
import com.example.data.Expense
import com.example.data.LaundryService
import com.example.data.LaundryTransaction
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.TransactionDetail
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

class SheetsAuthExpiredException(message: String) : Exception(message)

data class ImportedTransactionRow(
    val transactionId: String,
    val orderNumber: String,
    val transactionDate: String,
    val transactionTime: String,
    val customerId: String,
    val customerName: String,
    val customerWhatsapp: String,
    val subtotal: Long,
    val total: Long,
    val amountPaid: Long,
    val paymentMethod: String,
    val paymentStatus: String,
    val deliveryDate: String,
    val completed: Boolean,
    val notes: String,
    val pieceCount: Long,
    val discount: Long,
    val deliveryFee: Long,
    val expressFee: Long,
)

data class ImportedDetailRow(
    val detailId: String,
    val transactionId: String,
    val serviceId: String,
    val serviceName: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Long,
    val subtotal: Long,
)

data class ImportedExpenseRow(
    val expenseId: String,
    val date: String,
    val itemName: String,
    val quantity: Double,
    val unit: String,
    val totalPrice: Long,
    val category: String,
)

data class FullSheetSnapshot(
    val customers: List<ImportedCustomerRow>,
    val services: List<ImportedServiceRow>,
    val transactions: List<ImportedTransactionRow>,
    val details: List<ImportedDetailRow>,
    val expenses: List<ImportedExpenseRow>,
)

data class CreatedSpreadsheet(
    val spreadsheetId: String,
    val spreadsheetUrl: String,
)

object GoogleSheetsApiUtil {

    val REQUIRED_SCOPES = listOf(
        "https://www.googleapis.com/auth/spreadsheets",
        "https://www.googleapis.com/auth/drive.file",
    )

    val MASTER_TAB_NAMES = listOf(
        "Pelanggan",
        "Layanan",
        "Transaksi",
        "Detail_Transaksi",
        "Pengeluaran",
        "PETUNJUK",
    )

    private const val SHEETS_BASE_URL = "https://sheets.googleapis.com/v4/spreadsheets"

    fun requestAuthorization(
        context: Context,
        onTokenReady: (String) -> Unit,
        onNeedResolution: (PendingIntent) -> Unit,
        onError: (String) -> Unit,
    ) {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(REQUIRED_SCOPES.map { Scope(it) })
            .build()
        Identity.getAuthorizationClient(context)
            .authorize(request)
            .addOnSuccessListener { result: AuthorizationResult ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        onNeedResolution(pendingIntent)
                    } else {
                        onError("Izin Google Sheets membutuhkan konfirmasi ulang.")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onTokenReady(token)
                    } else {
                        onError("Token Google Sheets tidak diterima.")
                    }
                }
            }
            .addOnFailureListener { e ->
                onError(e.localizedMessage ?: "Gagal meminta izin Google Sheets.")
            }
    }

    /**
     * Silently requests an OAuth access token without showing any UI.
     * Returns null if first-time consent is required (hasResolution) or request fails.
     */
    suspend fun requestSilentToken(context: Context): String? {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(REQUIRED_SCOPES.map { Scope(it) })
                .build()
            var resultToken: String? = null
            val deferred = kotlinx.coroutines.CompletableDeferred<String?>()
            Identity.getAuthorizationClient(context.applicationContext)
                .authorize(request)
                .addOnSuccessListener { result: AuthorizationResult ->
                    if (!result.hasResolution() && !result.accessToken.isNullOrBlank()) {
                        deferred.complete(result.accessToken)
                    } else {
                        deferred.complete(null)
                    }
                }
                .addOnFailureListener {
                    deferred.complete(null)
                }
            resultToken = deferred.await()
            resultToken
        } catch (_: Exception) {
            null
        }
    }

    fun extractSpreadsheetId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val match = Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)").find(trimmed)
        if (match != null) return match.groupValues[1]
        if (Regex("^[a-zA-Z0-9_-]{25,}$").matches(trimmed)) return trimmed
        return null
    }

    suspend fun createMasterSpreadsheet(
        accessToken: String,
        title: String = "Mama Diba Laundry - Database Master",
    ): Result<CreatedSpreadsheet> = withContext(Dispatchers.IO) {
        runCatching {
            val sheetsArr = JSONArray()
            MASTER_TAB_NAMES.forEachIndexed { idx, tabName ->
                sheetsArr.put(
                    JSONObject().put(
                        "properties",
                        JSONObject()
                            .put("title", tabName)
                            .put("index", idx)
                            .put(
                                "gridProperties",
                                JSONObject().put("frozenRowCount", 1)
                            )
                    )
                )
            }
            val body = JSONObject()
                .put("properties", JSONObject().put("title", title))
                .put("sheets", sheetsArr)

            val resp = executeJsonRequest(
                method = "POST",
                urlStr = SHEETS_BASE_URL,
                accessToken = accessToken,
                body = body.toString(),
            )
            val json = JSONObject(resp)
            val id = json.getString("spreadsheetId")
            val url = json.optString("spreadsheetUrl")
                .ifBlank { "https://docs.google.com/spreadsheets/d/$id/edit" }
            CreatedSpreadsheet(id, url)
        }
    }

    suspend fun ensureMasterTabsExist(
        accessToken: String,
        spreadsheetId: String,
    ) = withContext(Dispatchers.IO) {
        val resp = executeJsonRequest(
            method = "GET",
            urlStr = "$SHEETS_BASE_URL/$spreadsheetId?fields=sheets.properties.title",
            accessToken = accessToken,
            body = null,
        )
        val json = JSONObject(resp)
        val existing = mutableSetOf<String>()
        val sheets = json.optJSONArray("sheets") ?: JSONArray()
        for (i in 0 until sheets.length()) {
            val title = sheets.optJSONObject(i)
                ?.optJSONObject("properties")
                ?.optString("title")
                .orEmpty()
            if (title.isNotBlank()) existing.add(title)
        }

        val requests = JSONArray()
        MASTER_TAB_NAMES.forEach { tab ->
            if (tab !in existing) {
                requests.put(
                    JSONObject().put(
                        "addSheet",
                        JSONObject().put(
                            "properties",
                            JSONObject()
                                .put("title", tab)
                                .put("gridProperties", JSONObject().put("frozenRowCount", 1))
                        )
                    )
                )
            }
        }
        if (requests.length() > 0) {
            executeJsonRequest(
                method = "POST",
                urlStr = "$SHEETS_BASE_URL/$spreadsheetId:batchUpdate",
                accessToken = accessToken,
                body = JSONObject().put("requests", requests).toString(),
            )
        }
    }

    suspend fun pushAllDataToSheet(
        accessToken: String,
        spreadsheetId: String,
        identity: BusinessIdentity,
        customers: List<Customer>,
        services: List<LaundryService>,
        transactions: List<LaundryTransaction>,
        details: List<TransactionDetail>,
        expenses: List<Expense>,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ensureMasterTabsExist(accessToken, spreadsheetId)

            // Read existing rows first so archived (>90-day) rows deleted from Firestore stay PERMANENTLY in Google Sheets
            val dataTabs = listOf("Pelanggan", "Layanan", "Transaksi", "Detail_Transaksi", "Pengeluaran")
            val existingQuery = dataTabs.joinToString("&") {
                "ranges=" + URLEncoder.encode("'$it'!A:Z", "UTF-8")
            }
            val existingResp = executeJsonRequest(
                method = "GET",
                urlStr = "$SHEETS_BASE_URL/$spreadsheetId/values:batchGet?$existingQuery&valueRenderOption=FORMATTED_VALUE",
                accessToken = accessToken,
                body = null,
            )
            val existingValueRanges = JSONObject(existingResp).optJSONArray("valueRanges") ?: JSONArray()

            fun existingDataRows(idx: Int): List<List<String>> {
                val arr = existingValueRanges.optJSONObject(idx)?.optJSONArray("values") ?: return emptyList()
                val out = mutableListOf<List<String>>()
                for (r in 1 until arr.length()) { // skip header row
                    val rowArr = arr.optJSONArray(r) ?: continue
                    val row = MutableList(rowArr.length()) { c -> rowArr.optString(c, "").trim() }
                    if (row.any { it.isNotBlank() }) out.add(row)
                }
                return out
            }

            fun mergeRows(
                header: List<String>,
                existingRows: List<List<String>>,
                currentRows: List<List<String>>,
            ): MutableList<List<String>> {
                val byId = LinkedHashMap<String, List<String>>()
                val width = header.size
                existingRows.forEachIndexed { idx, row ->
                    val key = row.firstOrNull()?.takeIf { it.isNotBlank() } ?: "_existing_$idx"
                    byId[key] = row.padTo(width)
                }
                currentRows.forEach { row ->
                    val key = row.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@forEach
                    byId[key] = row.padTo(width)
                }
                return mutableListOf(header).apply { addAll(byId.values) }
            }

            val pelangganHeader = listOf("ID Pelanggan", "Nama Pelanggan", "Nomor WA", "Nomor Member", "Alamat", "Tanggal Daftar")
            val pelangganCurrent = customers.map { c ->
                val regDate = c.registeredAt?.toDate()?.let { BusinessRules.todayDateStr(it) } ?: ""
                listOf(c.customerId, c.name, c.whatsapp, c.memberNumber, c.address, regDate)
            }
            val pelangganRows = mergeRows(pelangganHeader, existingDataRows(0), pelangganCurrent)

            val layananHeader = listOf("ID Layanan", "Nama Layanan", "Satuan", "Harga", "Status")
            val layananCurrent = services.map { s ->
                listOf(s.serviceId, s.name, s.unit, s.price.toString(), if (s.active) "Aktif" else "Nonaktif")
            }
            val layananRows = mergeRows(layananHeader, existingDataRows(1), layananCurrent)

            val transaksiHeader = listOf(
                "ID Transaksi", "Nomor Order", "Tanggal", "Jam", "ID Pelanggan",
                "Nama Pelanggan", "Nomor WA", "Subtotal", "Total", "Harga Dibayar",
                "Metode Pembayaran", "Status Pembayaran", "Target Kirim", "Selesai",
                "Catatan", "Jumlah Potong", "Diskon", "Ongkir", "Express"
            )
            val transaksiCurrent = transactions.map { t ->
                listOf(
                    t.transactionId, t.orderNumber, t.transactionDate, t.transactionTime, t.customerId,
                    t.customerName, t.customerWhatsapp, t.subtotal.toString(), t.total.toString(),
                    t.amountPaid.toString(), t.paymentMethod, t.paymentStatus, t.deliveryDate,
                    if (t.completed) "YA" else "TIDAK", t.notes, t.pieceCount.toString(),
                    t.discount.toString(), t.deliveryFee.toString(), t.expressFee.toString(),
                )
            }
            val transaksiRows = mergeRows(transaksiHeader, existingDataRows(2), transaksiCurrent)

            val detailHeader = listOf("ID Detail", "ID Transaksi", "ID Layanan", "Nama Layanan", "Jumlah", "Satuan", "Harga Satuan", "Subtotal")
            val detailCurrent = details.map { d ->
                listOf(
                    d.detailId, d.transactionId, d.serviceId, d.serviceName,
                    BusinessRules.formatQuantity(d.quantity).replace(',', '.'),
                    d.unit, d.unitPrice.toString(), d.subtotal.toString(),
                )
            }
            val detailRows = mergeRows(detailHeader, existingDataRows(3), detailCurrent)

            val pengeluaranHeader = listOf("ID Pengeluaran", "Tanggal", "Nama Barang", "Jumlah", "Satuan", "Total Harga", "Kategori")
            val pengeluaranCurrent = expenses.map { e ->
                listOf(
                    e.expenseId, e.date, e.itemName,
                    BusinessRules.formatQuantity(e.quantity).replace(',', '.'),
                    e.unit, e.totalPrice.toString(), e.category,
                )
            }
            val pengeluaranRows = mergeRows(pengeluaranHeader, existingDataRows(4), pengeluaranCurrent)

            val petunjukRows = listOf(
                listOf("KETERANGAN", "ISI"),
                listOf("Nama Usaha", identity.name),
                listOf("Slogan", identity.slogan),
                listOf("Email Resmi", identity.email),
                listOf("WhatsApp", identity.whatsapp),
                listOf("Alamat", identity.address),
                listOf("Jam Operasional", identity.operatingHours),
                listOf("Sinkronisasi Terakhir", "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"),
                listOf("Mode Penyimpanan", "Arsip Permanen (Gabung per ID — data lama >90 hari tidak dihapus saat sinkron)."),
                listOf("Panduan Data Lama", "Tempel data lama di tab Pelanggan, Layanan, Transaksi, Detail_Transaksi, atau Pengeluaran (ID boleh dikosongkan), lalu ketuk 'Tarik Data Lama' di menu Pengaturan aplikasi."),
                listOf("Catatan Format Tanggal", "Gunakan format YYYY-MM-DD (contoh: 2026-12-29) atau DD/MM/YYYY."),
            )

            // Clear then rewrite the merged full ledger so old archived rows are 100% preserved
            val clearRanges = JSONArray().apply {
                MASTER_TAB_NAMES.forEach { put("'$it'!A:Z") }
            }
            executeJsonRequest(
                method = "POST",
                urlStr = "$SHEETS_BASE_URL/$spreadsheetId/values:batchClear",
                accessToken = accessToken,
                body = JSONObject().put("ranges", clearRanges).toString(),
            )

            val valueData = JSONArray()
                .put(valueRange("'Pelanggan'!A1", pelangganRows))
                .put(valueRange("'Layanan'!A1", layananRows))
                .put(valueRange("'Transaksi'!A1", transaksiRows))
                .put(valueRange("'Detail_Transaksi'!A1", detailRows))
                .put(valueRange("'Pengeluaran'!A1", pengeluaranRows))
                .put(valueRange("'PETUNJUK'!A1", petunjukRows))

            val body = JSONObject()
                .put("valueInputOption", "RAW")
                .put("data", valueData)

            executeJsonRequest(
                method = "POST",
                urlStr = "$SHEETS_BASE_URL/$spreadsheetId/values:batchUpdate",
                accessToken = accessToken,
                body = body.toString(),
            )
            "${transaksiRows.size - 1} transaksi • ${pengeluaranRows.size - 1} pengeluaran • ${pelangganRows.size - 1} pelanggan"
        }
    }

    private fun List<String>.padTo(size: Int): List<String> =
        if (this.size >= size) this.take(size) else this + List(size - this.size) { "" }

    suspend fun uploadJsonBackupToDrive(
        accessToken: String,
        fileName: String,
        jsonContent: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val boundary = "mamadiba_backup_${System.currentTimeMillis()}"
            val metadata = JSONObject()
                .put("name", fileName)
                .put("mimeType", "application/json")
                .toString()

            val payload = buildString {
                append("--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata)
                append("\r\n--$boundary\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(jsonContent)
                append("\r\n--$boundary--\r\n")
            }

            val conn = (URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                .openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val respBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()

            if (code == 401) {
                throw SheetsAuthExpiredException("Izin Google Drive berakhir. Ketuk Hubungkan ulang.")
            }
            if (code !in 200..299) {
                throw Exception("Gagal upload ke Google Drive (HTTP $code).")
            }
            fileName
        }
    }

    suspend fun pullAllDataFromSheet(
        accessToken: String,
        spreadsheetId: String,
    ): Result<FullSheetSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val dataTabs = listOf("Pelanggan", "Layanan", "Transaksi", "Detail_Transaksi", "Pengeluaran")
            val queryParams = dataTabs.joinToString("&") {
                "ranges=" + URLEncoder.encode("'$it'!A:Z", "UTF-8")
            }
            val resp = executeJsonRequest(
                method = "GET",
                urlStr = "$SHEETS_BASE_URL/$spreadsheetId/values:batchGet?$queryParams&valueRenderOption=FORMATTED_VALUE",
                accessToken = accessToken,
                body = null,
            )
            val json = JSONObject(resp)
            val valueRanges = json.optJSONArray("valueRanges") ?: JSONArray()

            fun rowsAt(idx: Int): List<List<String>> {
                val arr = valueRanges.optJSONObject(idx)?.optJSONArray("values") ?: return emptyList()
                val result = mutableListOf<List<String>>()
                for (r in 0 until arr.length()) {
                    val rowArr = arr.optJSONArray(r) ?: continue
                    val row = mutableListOf<String>()
                    for (c in 0 until rowArr.length()) {
                        row.add(rowArr.optString(c, "").trim())
                    }
                    if (row.any { it.isNotBlank() }) result.add(row)
                }
                return result
            }

            FullSheetSnapshot(
                customers = parseCustomerRows(rowsAt(0)),
                services = parseServiceRows(rowsAt(1)),
                transactions = parseTransactionRows(rowsAt(2)),
                details = parseDetailRows(rowsAt(3)),
                expenses = parseExpenseRows(rowsAt(4)),
            )
        }
    }

    private fun valueRange(range: String, rows: List<List<String>>): JSONObject {
        val valuesArr = JSONArray()
        rows.forEach { row ->
            val r = JSONArray()
            row.forEach { cell -> r.put(cell) }
            valuesArr.put(r)
        }
        return JSONObject()
            .put("range", range)
            .put("values", valuesArr)
    }

    private fun executeJsonRequest(
        method: String,
        urlStr: String,
        accessToken: String,
        body: String?,
    ): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        return try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code == 401) {
                throw SheetsAuthExpiredException("Sesi izin Google Sheets berakhir. Ketuk Hubungkan ulang.")
            }
            if (code !in 200..299) {
                val apiMsg = runCatching {
                    JSONObject(text).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IllegalStateException(
                    if (apiMsg.isNotBlank()) "Google Sheets gagal ($code): $apiMsg"
                    else "Google Sheets gagal diakses (HTTP $code)."
                )
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun parseCustomerRows(rows: List<List<String>>): List<ImportedCustomerRow> {
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.lowercase() }
        val nameIdx = findColumn(header, listOf("nama pelanggan", "nama", "name"))
        val waIdx = findColumn(header, listOf("nomor wa", "whatsapp", "wa", "no hp", "hp", "telepon"))
        val addrIdx = findColumn(header, listOf("alamat", "address"))
        val memIdx = findColumn(header, listOf("nomor member", "member", "kode"))
        if (nameIdx == -1) return emptyList()
        return rows.drop(1).mapNotNull { row ->
            val name = row.getOrNull(nameIdx)?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            ImportedCustomerRow(
                name = name,
                whatsapp = row.getOrNull(waIdx)?.trim().orEmpty(),
                address = row.getOrNull(addrIdx)?.trim().orEmpty(),
                memberNumber = row.getOrNull(memIdx)?.trim().orEmpty(),
            )
        }
    }

    private fun parseServiceRows(rows: List<List<String>>): List<ImportedServiceRow> {
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.lowercase() }
        val idIdx = findColumn(header, listOf("id layanan", "serviceid", "kode", "id"))
        val nameIdx = findColumn(header, listOf("nama layanan", "nama", "name", "layanan"))
        val unitIdx = findColumn(header, listOf("satuan", "unit"))
        val priceIdx = findColumn(header, listOf("harga", "price", "tarif"))
        val activeIdx = findColumn(header, listOf("status", "aktif", "active"))
        if (nameIdx == -1 || priceIdx == -1) return emptyList()
        return rows.drop(1).mapIndexedNotNull { idx, row ->
            val name = row.getOrNull(nameIdx)?.trim().orEmpty()
            if (name.isBlank()) return@mapIndexedNotNull null
            val price = parseMoney(row.getOrNull(priceIdx))
            val unit = row.getOrNull(unitIdx)?.trim()?.uppercase().orEmpty().ifBlank { "KG" }
            val id = sanitizeId(
                row.getOrNull(idIdx)?.trim().orEmpty().ifBlank { "L${(idx + 1).toString().padStart(3, '0')}" }
            )
            val activeRaw = row.getOrNull(activeIdx)?.trim()?.lowercase().orEmpty()
            val active = activeRaw !in listOf("false", "0", "nonaktif", "tidak", "no", "off")
            ImportedServiceRow(id, name, unit, price, active)
        }
    }

    private fun parseTransactionRows(rows: List<List<String>>): List<ImportedTransactionRow> {
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.lowercase() }
        val idIdx = findColumn(header, listOf("id transaksi", "transactionid"))
        val orderIdx = findColumn(header, listOf("nomor order", "no order", "order", "invoice", "nota"))
        val dateIdx = findColumn(header, listOf("tanggal", "tgl", "date"))
        val timeIdx = findColumn(header, listOf("jam", "waktu", "time"))
        val custIdIdx = findColumn(header, listOf("id pelanggan", "customerid"))
        val custNameIdx = findColumn(header, listOf("nama pelanggan", "pelanggan", "nama", "customer"))
        val waIdx = findColumn(header, listOf("nomor wa", "whatsapp", "wa", "hp"))
        val subIdx = findColumn(header, listOf("subtotal", "sub total"))
        val totalIdx = findColumn(header, listOf("total", "jumlah bayar", "nominal", "tagihan"))
        val paidIdx = findColumn(header, listOf("harga dibayar", "dibayar", "amountpaid", "dp", "bayar"))
        val methodIdx = findColumn(header, listOf("metode pembayaran", "metode", "paymentmethod"))
        val statusIdx = findColumn(header, listOf("status pembayaran", "status"))
        val deliveryIdx = findColumn(header, listOf("target kirim", "tgl kirim", "delivery", "estimasi"))
        val doneIdx = findColumn(header, listOf("selesai", "completed"))
        val notesIdx = findColumn(header, listOf("catatan", "keterangan", "notes"))
        val pieceIdx = findColumn(header, listOf("jumlah potong", "potong", "pcs"))
        val discIdx = findColumn(header, listOf("diskon", "discount"))
        val delFeeIdx = findColumn(header, listOf("ongkir", "deliveryfee"))
        val expFeeIdx = findColumn(header, listOf("express", "expressfee"))

        if (custNameIdx == -1 && totalIdx == -1) return emptyList()
        val today = BusinessRules.todayDateStr()

        return rows.drop(1).mapIndexedNotNull { idx, row ->
            val custName = row.getOrNull(custNameIdx)?.trim().orEmpty().ifBlank { return@mapIndexedNotNull null }
            val txDate = normalizeDate(row.getOrNull(dateIdx)) ?: today
            val txTime = normalizeTime(row.getOrNull(timeIdx))
            val total = parseMoney(row.getOrNull(totalIdx)).coerceIn(0L, 100_000_000L)
            val subtotal = if (subIdx != -1) parseMoney(row.getOrNull(subIdx)).coerceIn(0L, 100_000_000L) else total
            val methodRaw = row.getOrNull(methodIdx)?.trim()?.uppercase().orEmpty()
            val method = when {
                methodRaw.contains("TUNAI") || methodRaw.contains("CASH") -> PaymentMethod.TUNAI
                methodRaw.contains("TRANS") -> PaymentMethod.TRANSFER
                methodRaw.contains("QR") -> PaymentMethod.QRIS
                methodRaw.contains("BELUM") || methodRaw.isBlank() -> {
                    val stRaw = row.getOrNull(statusIdx)?.trim()?.uppercase().orEmpty()
                    if (stRaw.contains("LUNAS") && !stRaw.contains("BELUM")) PaymentMethod.TUNAI
                    else PaymentMethod.BELUM_BAYAR
                }
                else -> PaymentMethod.TUNAI
            }
            val statusRaw = row.getOrNull(statusIdx)?.trim()?.uppercase().orEmpty()
            val status = if (statusRaw.contains("LUNAS") && !statusRaw.contains("BELUM")) {
                PaymentStatus.LUNAS
            } else if (statusRaw.contains("BELUM")) {
                PaymentStatus.BELUM_LUNAS
            } else if (method == PaymentMethod.BELUM_BAYAR) {
                PaymentStatus.BELUM_LUNAS
            } else {
                PaymentStatus.LUNAS
            }
            val paid = if (paidIdx != -1 && row.getOrNull(paidIdx)?.isNotBlank() == true) {
                parseMoney(row.getOrNull(paidIdx)).coerceIn(0L, total)
            } else if (status == PaymentStatus.LUNAS) total else 0L

            val rawOrder = row.getOrNull(orderIdx)?.trim()?.uppercase().orEmpty()
            val dateKey = txDate.replace("-", "").takeLast(6).padStart(6, '0')
            val orderNumber = if (Regex("^MDL-\\d{6}-\\d{3}$").matches(rawOrder)) {
                rawOrder
            } else {
                val seq = ((idx + 1) % 999).coerceAtLeast(1)
                "MDL-$dateKey-${seq.toString().padStart(3, '0')}"
            }

            val rawId = row.getOrNull(idIdx)?.trim().orEmpty()
            val txId = if (rawId.isNotBlank()) sanitizeId(rawId)
            else "gs_tx_${stableHash("$orderNumber|$txDate|$custName|$total")}"

            val rawCustId = row.getOrNull(custIdIdx)?.trim().orEmpty()
            val custId = if (rawCustId.isNotBlank()) sanitizeId(rawCustId)
            else "gs_cust_${stableHash(custName.lowercase())}"

            val deliveryDate = normalizeDate(row.getOrNull(deliveryIdx)) ?: txDate
            val completedRaw = row.getOrNull(doneIdx)?.trim()?.uppercase().orEmpty()
            val completed = completedRaw in listOf("YA", "YES", "TRUE", "1", "SELESAI", "DONE")

            ImportedTransactionRow(
                transactionId = txId,
                orderNumber = orderNumber,
                transactionDate = txDate,
                transactionTime = txTime,
                customerId = custId,
                customerName = custName.take(100),
                customerWhatsapp = row.getOrNull(waIdx)?.trim().orEmpty().take(30),
                subtotal = if (subtotal > 0L) subtotal else total,
                total = total,
                amountPaid = paid,
                paymentMethod = method.key,
                paymentStatus = status.key,
                deliveryDate = deliveryDate,
                completed = completed,
                notes = row.getOrNull(notesIdx)?.trim().orEmpty().take(400),
                pieceCount = parseMoney(row.getOrNull(pieceIdx)).coerceIn(0L, 10_000L),
                discount = parseMoney(row.getOrNull(discIdx)).coerceIn(0L, 100_000_000L),
                deliveryFee = parseMoney(row.getOrNull(delFeeIdx)).coerceIn(0L, 10_000_000L),
                expressFee = parseMoney(row.getOrNull(expFeeIdx)).coerceIn(0L, 10_000_000L),
            )
        }
    }

    private fun parseDetailRows(rows: List<List<String>>): List<ImportedDetailRow> {
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.lowercase() }
        val idIdx = findColumn(header, listOf("id detail", "detailid"))
        val txIdIdx = findColumn(header, listOf("id transaksi", "transactionid"))
        val svcIdIdx = findColumn(header, listOf("id layanan", "serviceid"))
        val svcNameIdx = findColumn(header, listOf("nama layanan", "layanan", "service"))
        val qtyIdx = findColumn(header, listOf("jumlah", "qty", "quantity", "berat"))
        val unitIdx = findColumn(header, listOf("satuan", "unit"))
        val priceIdx = findColumn(header, listOf("harga satuan", "harga", "unitprice"))
        val subIdx = findColumn(header, listOf("subtotal", "sub total"))
        if (txIdIdx == -1 || svcNameIdx == -1) return emptyList()

        return rows.drop(1).mapIndexedNotNull { idx, row ->
            val txId = sanitizeId(row.getOrNull(txIdIdx)?.trim().orEmpty())
            val svcName = row.getOrNull(svcNameIdx)?.trim().orEmpty()
            if (txId.isBlank() || svcName.isBlank()) return@mapIndexedNotNull null
            val qty = parseDecimal(row.getOrNull(qtyIdx)).coerceIn(0.01, 10_000.0)
            val unitPrice = parseMoney(row.getOrNull(priceIdx)).coerceIn(0L, 10_000_000L)
            val sub = if (subIdx != -1 && row.getOrNull(subIdx)?.isNotBlank() == true) {
                parseMoney(row.getOrNull(subIdx)).coerceIn(0L, 100_000_000L)
            } else Math.round(qty * unitPrice)
            val rawId = row.getOrNull(idIdx)?.trim().orEmpty()
            val detailId = if (rawId.isNotBlank()) sanitizeId(rawId)
            else "gs_det_${stableHash("$txId|$svcName|$idx")}"

            ImportedDetailRow(
                detailId = detailId,
                transactionId = txId,
                serviceId = sanitizeId(row.getOrNull(svcIdIdx)?.trim().orEmpty().ifBlank { "L001" }),
                serviceName = svcName.take(100),
                quantity = qty,
                unit = row.getOrNull(unitIdx)?.trim()?.uppercase().orEmpty().ifBlank { "KG" }.take(20),
                unitPrice = unitPrice,
                subtotal = sub,
            )
        }
    }

    private fun parseExpenseRows(rows: List<List<String>>): List<ImportedExpenseRow> {
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.lowercase() }
        val idIdx = findColumn(header, listOf("id pengeluaran", "expenseid"))
        val dateIdx = findColumn(header, listOf("tanggal", "tgl", "date"))
        val nameIdx = findColumn(header, listOf("nama barang", "keperluan", "nama", "item", "pengeluaran"))
        val qtyIdx = findColumn(header, listOf("jumlah", "qty"))
        val unitIdx = findColumn(header, listOf("satuan", "unit"))
        val totalIdx = findColumn(header, listOf("total harga", "total", "nominal", "harga"))
        val catIdx = findColumn(header, listOf("kategori", "category"))
        if (nameIdx == -1 || totalIdx == -1) return emptyList()
        val today = BusinessRules.todayDateStr()

        return rows.drop(1).mapIndexedNotNull { idx, row ->
            val name = row.getOrNull(nameIdx)?.trim().orEmpty()
            if (name.isBlank()) return@mapIndexedNotNull null
            val date = normalizeDate(row.getOrNull(dateIdx)) ?: today
            val qty = parseDecimal(row.getOrNull(qtyIdx)).let { if (it <= 0.0) 1.0 else it }.coerceIn(0.01, 100_000.0)
            val total = parseMoney(row.getOrNull(totalIdx)).coerceIn(0L, 100_000_000L)
            val rawId = row.getOrNull(idIdx)?.trim().orEmpty()
            val expId = if (rawId.isNotBlank()) sanitizeId(rawId)
            else "gs_exp_${stableHash("$date|$name|$total|$idx")}"

            ImportedExpenseRow(
                expenseId = expId,
                date = date,
                itemName = name.take(120),
                quantity = qty,
                unit = row.getOrNull(unitIdx)?.trim().orEmpty().ifBlank { "PCS" }.take(30),
                totalPrice = total,
                category = row.getOrNull(catIdx)?.trim().orEmpty().ifBlank { "Lainnya" }.take(40),
            )
        }
    }

    private fun findColumn(header: List<String>, candidates: List<String>): Int {
        for (cand in candidates) {
            val exact = header.indexOfFirst { it == cand }
            if (exact != -1) return exact
        }
        for (cand in candidates) {
            val partial = header.indexOfFirst { it.contains(cand) }
            if (partial != -1) return partial
        }
        return -1
    }

    private fun parseMoney(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val digits = raw.filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }

    private fun parseDecimal(raw: String?): Double {
        if (raw.isNullOrBlank()) return 1.0
        val clean = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
        return clean.toDoubleOrNull() ?: 1.0
    }

    private fun normalizeDate(raw: String?): String? {
        val s = raw?.trim().orEmpty()
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(s)) return s
        val dmy = Regex("^(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})$").find(s)
        if (dmy != null) {
            val d = dmy.groupValues[1].padStart(2, '0')
            val m = dmy.groupValues[2].padStart(2, '0')
            val y = dmy.groupValues[3]
            return "$y-$m-$d"
        }
        return null
    }

    private fun normalizeTime(raw: String?): String {
        val s = raw?.trim().orEmpty()
        val match = Regex("^(\\d{1,2}):(\\d{2})").find(s)
        if (match != null) {
            val h = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 9
            val m = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
        }
        return "09:00"
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120).ifBlank { "id_${System.currentTimeMillis()}" }

    private fun stableHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }
}
