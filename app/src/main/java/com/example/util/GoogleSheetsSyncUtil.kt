package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class ImportedCustomerRow(
    val name: String,
    val whatsapp: String,
    val address: String,
    val memberNumber: String,
)

data class ImportedServiceRow(
    val serviceId: String,
    val name: String,
    val unit: String,
    val price: Long,
    val active: Boolean,
)

/**
 * Helper to parse and fetch data from a shared Google Sheets link (CSV export).
 * Works cleanly with any link shared as "Anyone with the link can view"
 * or "Published to web as CSV".
 */
object GoogleSheetsSyncUtil {

    fun buildCsvExportUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.contains("output=csv") || trimmed.contains("format=csv")) {
            return trimmed
        }
        val idRegex = Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)")
        val match = idRegex.find(trimmed) ?: return null
        val sheetId = match.groupValues[1]
        val gidRegex = Regex("[?#&]gid=(\\d+)")
        val gid = gidRegex.find(trimmed)?.groupValues?.getOrNull(1)
        return if (gid != null) {
            "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv&gid=$gid"
        } else {
            "https://docs.google.com/spreadsheets/d/$sheetId/export?format=csv"
        }
    }

    suspend fun fetchCsv(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val csvUrl = buildCsvExportUrl(rawUrl)
                ?: throw IllegalArgumentException("Link Google Sheet tidak valid. Pastikan memakai URL https://docs.google.com/spreadsheets/d/...")
            val conn = (URL(csvUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 12_000
                readTimeout = 15_000
                requestMethod = "GET"
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Google Sheet tidak bisa diakses (HTTP $code). Pastikan akses link diatur ke 'Siapa saja yang memiliki link dapat melihat'.")
                }
                val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (text.contains("<!DOCTYPE html", ignoreCase = true) || text.contains("<html", ignoreCase = true)) {
                    throw IllegalStateException("Google Sheet meminta login. Ubah akses berbagi menjadi 'Siapa saja yang memiliki link dapat melihat' atau publikasikan ke web (CSV).")
                }
                text
            } finally {
                conn.disconnect()
            }
        }
    }

    fun parseCsvRows(csvText: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val clean = csvText.removePrefix("\uFEFF")
        while (i < clean.length) {
            val c = clean[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < clean.length && clean[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    currentRow.add(field.toString().trim())
                    field.clear()
                }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' && i + 1 < clean.length && clean[i + 1] == '\n') i++
                    currentRow.add(field.toString().trim())
                    field.clear()
                    if (currentRow.any { it.isNotBlank() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    fun parseCustomersCsv(csvText: String): List<ImportedCustomerRow> {
        val rows = parseCsvRows(csvText)
        if (rows.size < 2) return emptyList()
        val header = rows.first().map { it.lowercase() }
        val nameIdx = findColumn(header, listOf("nama pelanggan", "nama", "name"))
        val waIdx = findColumn(header, listOf("nomor wa", "whatsapp", "wa", "no hp", "no_hp", "hp", "telepon"))
        val addrIdx = findColumn(header, listOf("alamat", "address"))
        val memIdx = findColumn(header, listOf("nomor member", "member", "kode", "membernumber", "id pelanggan"))
        if (nameIdx == -1) return emptyList()

        return rows.drop(1).mapNotNull { row ->
            val name = row.getOrNull(nameIdx)?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val wa = if (waIdx != -1) row.getOrNull(waIdx)?.trim().orEmpty() else ""
            val addr = if (addrIdx != -1) row.getOrNull(addrIdx)?.trim().orEmpty() else ""
            val mem = if (memIdx != -1) row.getOrNull(memIdx)?.trim().orEmpty() else ""
            ImportedCustomerRow(name, wa, addr, mem)
        }
    }

    fun parseServicesCsv(csvText: String): List<ImportedServiceRow> {
        val rows = parseCsvRows(csvText)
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
            val rawPrice = row.getOrNull(priceIdx)?.filter { it.isDigit() } ?: "0"
            val price = rawPrice.toLongOrNull() ?: 0L
            val unit = if (unitIdx != -1) row.getOrNull(unitIdx)?.trim()?.uppercase().orEmpty().ifBlank { "KG" } else "KG"
            val id = if (idIdx != -1) row.getOrNull(idIdx)?.trim().orEmpty().ifBlank { "L${(idx + 1).toString().padStart(3, '0')}" }
                else "L${(idx + 1).toString().padStart(3, '0')}"
            val activeRaw = if (activeIdx != -1) row.getOrNull(activeIdx)?.trim()?.lowercase().orEmpty() else "aktif"
            val active = activeRaw !in listOf("false", "0", "nonaktif", "tidak", "no", "off")
            ImportedServiceRow(id, name, unit, price, active)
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
}
