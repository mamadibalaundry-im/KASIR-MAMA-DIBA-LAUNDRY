package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.Customer
import com.example.data.Expense
import com.example.data.LaundryTransaction
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.components.showDatePickerDialog
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.MidnightTextMuted
import com.example.ui.theme.MidnightTextPrimary
import com.example.util.InvestorPdfUtil
import com.example.util.InvestorReportData
import com.example.util.ReceiptAndExportUtil

private enum class LaporanTab(val label: String) {
    HARI("HARI"),
    BULAN("BULAN"),
    TAHUN("TAHUN"),
    RENTANG("RENTANG"),
}

private val CardOmzetBg = Color(0xFF1A2B45)
private val CardMasukBg = Color(0xFF0A3229)
private val CardKeluarBg = Color(0xFF2B2030)
private val CardLabaBg = Color(0xFF332919)
private val LineOmzet = Color(0xFF34D399)
private val LineMasuk = Color(0xFFFCD34D)
private val LineKeluar = Color(0xFFF472B6)

/**
 * Laporan Keuangan — Midnight Finance · Emerald Gold matching reference Images 15, 16, 17, 21, 22.
 */
@Composable
fun ReportsScreen(
    identity: BusinessIdentity,
    appSettings: AppSettings = AppSettings(),
    customers: List<Customer>,
    transactions: List<LaundryTransaction>,
    expenses: List<Expense>,
    isOnline: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(LaporanTab.BULAN) }
    val today = remember { BusinessRules.todayDateStr() }
    val monthPrefix = remember { BusinessRules.currentMonthPrefix() }
    val yearPrefix = remember { BusinessRules.currentYearPrefix() }
    var startDate by remember { mutableStateOf("$monthPrefix-01") }
    var endDate by remember { mutableStateOf(today) }

    val filteredTx = remember(transactions, selectedTab, today, monthPrefix, yearPrefix, startDate, endDate) {
        transactions.filter { tx ->
            when (selectedTab) {
                LaporanTab.HARI -> tx.transactionDate == today
                LaporanTab.BULAN -> tx.transactionDate.startsWith(monthPrefix)
                LaporanTab.TAHUN -> tx.transactionDate.startsWith(yearPrefix)
                LaporanTab.RENTANG -> tx.transactionDate >= startDate && tx.transactionDate <= endDate
            }
        }
    }

    val filteredExp = remember(expenses, selectedTab, today, monthPrefix, yearPrefix, startDate, endDate) {
        expenses.filter { ex ->
            when (selectedTab) {
                LaporanTab.HARI -> ex.date == today
                LaporanTab.BULAN -> ex.date.startsWith(monthPrefix)
                LaporanTab.TAHUN -> ex.date.startsWith(yearPrefix)
                LaporanTab.RENTANG -> ex.date >= startDate && ex.date <= endDate
            }
        }
    }

    val omzet = remember(filteredTx) { filteredTx.sumOf { it.total } }
    val cashIn = remember(filteredTx) { filteredTx.sumOf { it.amountPaid } }
    val expenseTotal = remember(filteredExp) { filteredExp.sumOf { it.totalPrice } }
    // Matches reference screenshot: KEUNTUNGAN = Uang masuk - pengeluaran
    val profit = remember(cashIn, expenseTotal) { cashIn - expenseTotal }

    val activeCustomers30Days = remember(transactions, today) {
        val cutoff = BusinessRules.addDaysToDate(today, -30)
        transactions.filter { it.transactionDate >= cutoff }.map { it.customerId }.toSet().size
    }

    val expenseBreakdown = remember(filteredExp, appSettings.enableExpenseCategories) {
        if (appSettings.enableExpenseCategories) {
            filteredExp.groupBy { it.category.trim().ifBlank { "Lainnya" } }
                .map { (cat, list) -> cat to list.sumOf { it.totalPrice } }
                .sortedByDescending { it.second }
        } else {
            filteredExp.groupBy { it.itemName.trim().ifBlank { "Lain-lain" } }
                .map { (name, list) -> name to list.sumOf { it.totalPrice } }
                .sortedByDescending { it.second }
        }
    }

    // Real time-series points for 3-indicator trend line chart
    val chartPoints = remember(filteredTx, filteredExp, selectedTab) {
        val keyFn: (String) -> String = { d ->
            if (selectedTab == LaporanTab.TAHUN) d.take(7) else d
        }
        val txMap = filteredTx.groupBy { keyFn(it.transactionDate) }
        val expMap = filteredExp.groupBy { keyFn(it.date) }
        val keys = (txMap.keys + expMap.keys).sorted().takeLast(12)
        keys.map { k ->
            Triple(
                txMap[k].orEmpty().sumOf { it.total }.toFloat(),
                txMap[k].orEmpty().sumOf { it.amountPaid }.toFloat(),
                expMap[k].orEmpty().sumOf { it.totalPrice }.toFloat(),
            )
        }
    }

    val periodLabel = remember(selectedTab, today, monthPrefix, yearPrefix, startDate, endDate) {
        when (selectedTab) {
            LaporanTab.HARI -> BusinessRules.formatReadableDate(today)
            LaporanTab.BULAN -> BusinessRules.formatMonthLabel(monthPrefix).uppercase()
            LaporanTab.TAHUN -> "TAHUN $yearPrefix"
            LaporanTab.RENTANG -> "${BusinessRules.formatReadableDate(startDate)} – ${BusinessRules.formatReadableDate(endDate)}"
        }
    }

    fun exportInvestorPdf() {
        InvestorPdfUtil.generateAndShareInvestorPdf(
            context = context,
            identity = identity,
            data = InvestorReportData(
                periodLabel = periodLabel,
                omzet = omzet,
                cashIn = cashIn,
                expenses = expenseTotal,
                profit = profit,
                transactionCount = filteredTx.size,
                totalCustomers = customers.size,
                activeCustomers30Days = activeCustomers30Days,
                expenseBreakdown = expenseBreakdown,
            ),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Header Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = MidnightTextPrimary)
                    }
                    Column {
                        Text(
                            text = identity.name.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MidnightTextPrimary,
                        )
                        Text(
                            text = "FINANCIAL OVERVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MidnightTextMuted,
                        )
                    }
                }
                Surface(
                    color = if (isOnline) Color(0xFF064E3B) else Color(0xFF78350F),
                    shape = RoundedCornerShape(50.dp),
                ) {
                    Text(
                        text = if (isOnline) "DATA BERSAMA" else "OFFLINE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isOnline) EmeraldBright else GoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Easter Egg Quote Banner (Midnight Finance edition)
        item {
            EasterEggQuoteBanner(
                accentColor = EmeraldBright,
                containerColor = MidnightSurface,
                borderColor = MidnightBorder,
                textColor = MidnightTextPrimary,
                sparkleColor = GoldBright,
            )
        }

        // 2. Title + Month + 4-Tab Bar (HARI | BULAN | TAHUN | RENTANG)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Laporan Keuangan",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MidnightTextPrimary,
                    )
                    Text(
                        text = BusinessRules.formatMonthLabel(monthPrefix).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MidnightTextMuted,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, MidnightBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LaporanTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) EmeraldPrimary else Color.Transparent)
                                    .clickable { selectedTab = tab }
                                    .testTag("report_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MidnightBg else MidnightTextMuted,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                if (selectedTab == LaporanTab.RENTANG) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showDatePickerDialog(context, startDate) { startDate = it } },
                            border = BorderStroke(1.dp, MidnightBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(BusinessRules.formatReadableDate(startDate), color = MidnightTextPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showDatePickerDialog(context, endDate) { endDate = it } },
                            border = BorderStroke(1.dp, MidnightBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(BusinessRules.formatReadableDate(endDate), color = MidnightTextPrimary, maxLines = 1)
                        }
                    }
                } else {
                    Surface(
                        color = MidnightSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MidnightBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Periode laporan", style = MaterialTheme.typography.bodySmall, color = MidnightTextMuted)
                            Text(periodLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MidnightTextPrimary)
                        }
                    }
                }
            }
        }

        // 3. 2x2 Tinted Metric Cards (Short jt/rb format matching reference Image 17)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkMetricTile(
                        title = "OMZET",
                        value = BusinessRules.formatShortRupiah(omzet).replace("Rp ", ""),
                        caption = "Nilai transaksi",
                        bgColor = CardOmzetBg,
                        accent = MidnightTextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    DarkMetricTile(
                        title = "UANG MASUK",
                        value = BusinessRules.formatShortRupiah(cashIn).replace("Rp ", ""),
                        caption = "Pembayaran diterima",
                        bgColor = CardMasukBg,
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkMetricTile(
                        title = "PENGELUARAN",
                        value = BusinessRules.formatShortRupiah(expenseTotal).replace("Rp ", ""),
                        caption = "Biaya tercatat",
                        bgColor = CardKeluarBg,
                        accent = Color(0xFFF9A8D4),
                        modifier = Modifier.weight(1f),
                    )
                    DarkMetricTile(
                        title = "KEUNTUNGAN",
                        value = BusinessRules.formatShortRupiah(profit).replace("Rp ", ""),
                        caption = "Uang masuk − pengeluaran",
                        bgColor = CardLabaBg,
                        accent = GoldBright,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 4. Grafik Performa Keuangan (3 Indikator: Omzet, Uang Masuk, Pengeluaran)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MidnightCard,
                border = BorderStroke(1.dp, MidnightBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Grafik Performa Keuangan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MidnightTextPrimary,
                        )
                        Surface(color = Color(0xFF064E3B), shape = RoundedCornerShape(50.dp)) {
                            Text(
                                text = "3 INDIKATOR",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ChartLegendDot("Omzet", LineOmzet)
                        ChartLegendDot("Uang Masuk", LineMasuk)
                        ChartLegendDot("Pengeluaran", LineKeluar)
                    }

                    if (chartPoints.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Belum ada data untuk grafik pada periode ini.", style = MaterialTheme.typography.bodySmall, color = MidnightTextMuted)
                        }
                    } else {
                        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp).padding(vertical = 8.dp)) {
                            val maxV = chartPoints.maxOf { maxOf(it.first, it.second, it.third) }.coerceAtLeast(1f)
                            val stepX = if (chartPoints.size <= 1) size.width else size.width / (chartPoints.size - 1)

                            fun drawSeries(values: List<Float>, color: Color) {
                                val path = Path()
                                values.forEachIndexed { idx, v ->
                                    val x = if (values.size == 1) size.width / 2f else idx * stepX
                                    val y = size.height - ((v / maxV) * (size.height * 0.88f))
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    drawCircle(color = color, radius = 5f, center = Offset(x, y))
                                }
                                if (values.size > 1) {
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    )
                                }
                            }

                            drawSeries(chartPoints.map { it.first }, LineOmzet)
                            drawSeries(chartPoints.map { it.second }, LineMasuk)
                            drawSeries(chartPoints.map { it.third }, LineKeluar)
                        }
                    }
                    Text(
                        text = "Dihitung langsung dari transaksi dan pengeluaran aktual yang tersimpan.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MidnightTextMuted,
                    )
                }
            }
        }

        // 5. Aktivitas Usaha Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MidnightCard,
                border = BorderStroke(1.dp, MidnightBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Aktivitas Usaha",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MidnightTextPrimary,
                    )
                    ActivityStatRow("Jumlah transaksi", filteredTx.size.toString())
                    ActivityStatRow("Total pelanggan", customers.size.toString())
                    ActivityStatRow("Pelanggan aktif 30 hari", activeCustomers30Days.toString())
                }
            }
        }

        // 6. Rincian Pengeluaran Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MidnightCard,
                border = BorderStroke(1.dp, MidnightBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Rincian Pengeluaran",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MidnightTextPrimary,
                    )
                    if (expenseBreakdown.isEmpty()) {
                        Text(
                            text = "Belum ada pengeluaran tercatat pada periode ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MidnightTextMuted,
                        )
                    } else {
                        expenseBreakdown.take(8).forEachIndexed { idx, (label, amount) ->
                            val pct = if (expenseTotal > 0L) (amount.toFloat() / expenseTotal.toFloat()).coerceIn(0f, 1f) else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MidnightTextMuted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (appSettings.enableExpenseCategories) {
                                            "${BusinessRules.formatRupiahCompact(amount)} (${(pct * 100).toInt()}%)"
                                        } else {
                                            BusinessRules.formatRupiahCompact(amount)
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MidnightTextPrimary,
                                    )
                                }
                                if (appSettings.enableExpenseCategories && expenseTotal > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50.dp))
                                            .background(MidnightSurface),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(50.dp))
                                                .background(LineKeluar),
                                        )
                                    }
                                }
                            }
                            if (idx < expenseBreakdown.lastIndex && idx < 7) {
                                HorizontalDivider(color = MidnightBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        // 7. LAPORAN INVESTOR Card (Image 15 & 16)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0E2F2A),
                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.verticalGradient(listOf(Color(0xFF103830), Color(0xFF0D2132)))
                    ).padding(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.BusinessCenter, contentDescription = null, tint = GoldBright, modifier = Modifier.size(20.dp))
                            Text(
                                text = "LAPORAN INVESTOR",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MidnightTextPrimary,
                            )
                        }
                        Text(
                            text = "Ringkasan kinerja usaha 7 bagian (Sampul, Profil, Keuangan, Operasional, Strategi, Rencana Dana, Kesimpulan).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MidnightTextMuted,
                        )
                        Text(
                            text = "PROFIL · KEUANGAN · OPERASIONAL · PENGEMBANGAN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldBright,
                        )

                        Button(
                            onClick = { exportInvestorPdf() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD9B26F), contentColor = MidnightBg),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("print_investor_report_button"),
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("CETAK LAPORAN INVESTOR", fontWeight = FontWeight.Bold)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = MidnightSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { exportInvestorPdf() },
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Color(0xFFFDA4AF), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("PDF", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MidnightTextPrimary)
                                }
                            }
                            Surface(
                                color = MidnightSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val csv = ReceiptAndExportUtil.buildTransactionsCsv(filteredTx, filteredExp)
                                        ReceiptAndExportUtil.shareExportFile(
                                            context = context,
                                            fileName = "Laporan_MamaDiba_${selectedTab.name}_$today.csv",
                                            mimeType = "text/csv",
                                            content = csv,
                                            title = "Ekspor Laporan Excel / CSV",
                                        )
                                    }
                                    .testTag("export_report_csv_button"),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Icon(Icons.Filled.GridOn, contentDescription = null, tint = EmeraldBright, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("EXCEL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MidnightTextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkMetricTile(
    title: String,
    value: String,
    caption: String,
    bgColor: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MidnightTextMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MidnightTextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MidnightTextMuted)
    }
}

@Composable
private fun ActivityStatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MidnightTextMuted)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MidnightTextPrimary)
    }
}
