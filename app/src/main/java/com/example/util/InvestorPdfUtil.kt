package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import java.io.File
import java.io.FileOutputStream

data class InvestorReportData(
    val periodLabel: String,
    val omzet: Long,
    val cashIn: Long,
    val expenses: Long,
    val profit: Long,
    val transactionCount: Int,
    val totalCustomers: Int,
    val activeCustomers30Days: Int,
    val expenseBreakdown: List<Pair<String, Long>>,
)

/**
 * Generates a real multi-page PDF Investor Report (7 sections) using Android's PdfDocument API
 * populated exclusively with actual Firestore business metrics.
 */
object InvestorPdfUtil {

    fun generateAndShareInvestorPdf(
        context: Context,
        identity: BusinessIdentity,
        data: InvestorReportData,
    ) {
        try {
            val doc = PdfDocument()
            val pageW = 595 // A4 width in pt
            val pageH = 842 // A4 height in pt

            val bgPaint = Paint().apply { color = Color.parseColor("#0B1628") }
            val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F59E0B")
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#10B981")
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val navyTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F2A4A")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 12f
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 10f
            }
            val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }

            // Page 1: Sampul Laporan
            val p1 = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            val c1 = p1.canvas
            c1.drawRect(0f, 0f, pageW.toFloat(), pageH.toFloat(), bgPaint)
            c1.drawRect(44f, 180f, 52f, 440f, goldPaint)
            whiteBold.textSize = 14f
            c1.drawText("LAPORAN INVESTOR & MITRA USAHA", 72f, 220f, whiteBold)
            whiteBold.textSize = 32f
            c1.drawText(identity.name.uppercase(), 72f, 276f, whiteBold)
            emeraldPaint.textSize = 16f
            c1.drawText(identity.slogan, 72f, 312f, emeraldPaint)
            goldPaint.textSize = 14f
            c1.drawText("Periode: ${data.periodLabel}", 72f, 360f, goldPaint)
            val coverInfo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); textSize = 11f }
            c1.drawText("Dicetak: ${BusinessRules.formatReadableDate(BusinessRules.todayDateStr())} ${BusinessRules.currentTimeStr()} WIB", 72f, 392f, coverInfo)
            c1.drawText(identity.address, 72f, 740f, coverInfo)
            c1.drawText("WA: ${identity.whatsapp}  •  Email: ${identity.email}", 72f, 762f, coverInfo)
            doc.finishPage(p1)

            // Page 2: Profil, Kinerja Keuangan & Operasional
            val p2 = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 2).create())
            val c2 = p2.canvas
            var y = 56f
            c2.drawText("1. Profil & Ikhtisar Usaha", 44f, y, navyTitle)
            y += 22f
            c2.drawText("Nama Usaha: ${identity.name}", 44f, y, bodyPaint); y += 17f
            c2.drawText("Area Layanan: ${identity.serviceArea}", 44f, y, bodyPaint); y += 17f
            c2.drawText("Jam Operasional: ${identity.operatingHours}", 44f, y, bodyPaint); y += 17f
            c2.drawText("Slogan: ${identity.slogan}", 44f, y, bodyPaint); y += 34f

            c2.drawText("2. Kinerja Keuangan Aktual (${data.periodLabel})", 44f, y, navyTitle)
            y += 18f
            val metrics = listOf(
                "Omzet (Nilai Transaksi)" to BusinessRules.formatRupiah(data.omzet),
                "Uang Masuk (Pembayaran Diterima)" to BusinessRules.formatRupiah(data.cashIn),
                "Total Pengeluaran" to BusinessRules.formatRupiah(data.expenses),
                "Keuntungan (Uang Masuk − Pengeluaran)" to BusinessRules.formatRupiah(data.profit),
            )
            metrics.forEach { (label, value) ->
                c2.drawRoundRect(RectF(44f, y, pageW - 44f, y + 36f), 8f, 8f, cardBg)
                c2.drawText(label, 58f, y + 22f, bodyPaint)
                val valPaint = Paint(navyTitle).apply { textSize = 13f; textAlign = Paint.Align.RIGHT }
                c2.drawText(value, pageW - 58f, y + 22f, valPaint)
                y += 44f
            }
            y += 16f

            c2.drawText("3. Aktivitas Operasional & Pelanggan", 44f, y, navyTitle)
            y += 22f
            c2.drawText("• Jumlah Transaksi pada Periode: ${data.transactionCount} transaksi", 44f, y, bodyPaint); y += 18f
            c2.drawText("• Total Pelanggan Terdaftar: ${data.totalCustomers} pelanggan", 44f, y, bodyPaint); y += 18f
            c2.drawText("• Pelanggan Aktif (30 hari terakhir): ${data.activeCustomers30Days} pelanggan", 44f, y, bodyPaint); y += 30f

            c2.drawText("4. Rincian Pengeluaran Aktual", 44f, y, navyTitle)
            y += 20f
            if (data.expenseBreakdown.isEmpty()) {
                c2.drawText("Belum ada pengeluaran tercatat pada periode ini.", 44f, y, mutedPaint)
            } else {
                data.expenseBreakdown.take(10).forEach { (name, amt) ->
                    c2.drawText("• $name", 48f, y, bodyPaint)
                    val amtPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
                    c2.drawText(BusinessRules.formatRupiah(amt), pageW - 48f, y, amtPaint)
                    y += 18f
                }
            }
            c2.drawText("Catatan: Seluruh angka di halaman ini dihitung dari data transaksi & pengeluaran aktual aplikasi.", 44f, pageH - 40f, mutedPaint)
            doc.finishPage(p2)

            // Page 3: Strategi, Rencana Penggunaan Dana & Kesimpulan
            val p3 = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 3).create())
            val c3 = p3.canvas
            var y3 = 56f
            c3.drawText("5. Strategi Pengembangan", 44f, y3, navyTitle); y3 += 22f
            c3.drawText("• Meningkatkan kualitas layanan bintang lima & ketepatan waktu kirim.", 44f, y3, bodyPaint); y3 += 18f
            c3.drawText("• Memperkuat retensi pelanggan KING, QUEEN, dan PLATINUM via WhatsApp.", 44f, y3, bodyPaint); y3 += 18f
            c3.drawText("• Ekspansi jangkauan sekitar Panunggangan Utara dan layanan express.", 44f, y3, bodyPaint); y3 += 32f

            c3.drawText("6. Rencana Penggunaan Dana Investor (Template)", 44f, y3, navyTitle); y3 += 22f
            c3.drawText("• Penambahan kapasitas mesin cuci & pengering (estimasi alokasi).", 44f, y3, bodyPaint); y3 += 18f
            c3.drawText("• Stok deterjen, pewangi premium, dan perlengkapan pengemasan.", 44f, y3, bodyPaint); y3 += 18f
            c3.drawText("• Peningkatan layanan antar-jemput & promosi lokal.", 44f, y3, bodyPaint); y3 += 32f

            c3.drawText("7. Kesimpulan dan Prospek", 44f, y3, navyTitle); y3 += 22f
            c3.drawText("Mama Diba Laundry memiliki basis pelanggan tetap dengan pencatatan digital", 44f, y3, bodyPaint); y3 += 17f
            c3.drawText("yang rapi, transparan, dan tersinkronisasi antarperangkat secara real-time.", 44f, y3, bodyPaint); y3 += 17f
            c3.drawText("Angka aktual, estimasi, dan rencana pengembangan dipisahkan dengan jelas", 44f, y3, bodyPaint); y3 += 17f
            c3.drawText("agar memudahkan evaluasi bisnis oleh pemilik maupun calon mitra.", 44f, y3, bodyPaint)

            c3.drawText("© ${identity.name} — Data Aktual Terpisah dari Rencana/Estimasi", 44f, pageH - 40f, mutedPaint)
            doc.finishPage(p3)

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val fileName = "Laporan_Investor_MamaDiba_${BusinessRules.todayDateStr()}.pdf"
            val file = File(dir, fileName)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Cetak / Bagikan Laporan Investor PDF"))
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membuat PDF Laporan Investor.", Toast.LENGTH_SHORT).show()
        }
    }
}
