package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.DateFilterPeriod
import com.example.data.HistoryPaymentFilter
import com.example.data.LaundryTransaction
import com.example.data.PaymentStatus
import com.example.data.TransactionDetail
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.components.showDatePickerDialog
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted

private val HistHeaderBg = Color(0xFFEEEBFA)
private val HistPageBg = Color(0xFFF6F7FC)
private val HistPrimary = Color(0xFF4F46E5)
private val HistPrimarySoft = Color(0xFFE9E6FB)
private val HistNavy = Color(0xFF1E293B)
private val HistBorder = Color(0xFFE2E5F3)

@Composable
fun HistoryScreen(
    identity: BusinessIdentity,
    appSettings: AppSettings = AppSettings(),
    transactions: List<LaundryTransaction>,
    transactionDetails: List<TransactionDetail>,
    onOpenTransaction: (LaundryTransaction) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var paymentFilter by remember { mutableStateOf(HistoryPaymentFilter.SEMUA) }
    var period by remember { mutableStateOf(DateFilterPeriod.BULAN_INI) }
    var periodMenuOpen by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf(BusinessRules.currentMonthPrefix() + "-01") }
    var endDate by remember { mutableStateOf(BusinessRules.todayDateStr()) }
    var visibleCount by remember { mutableIntStateOf(20) }

    val detailsByTx = remember(transactionDetails) {
        transactionDetails.groupBy { it.transactionId }
    }
    val receivablesSummary = remember(transactions) {
        BusinessRules.calculateReceivablesSummary(transactions)
    }

    val filtered = remember(transactions, searchQuery, paymentFilter, period, startDate, endDate) {
        transactions.filter { tx ->
            val matchPeriod = BusinessRules.matchesPeriod(tx.transactionDate, period, startDate, endDate)
            val matchPayment = when (paymentFilter) {
                HistoryPaymentFilter.SEMUA -> true
                HistoryPaymentFilter.LUNAS -> tx.paymentStatus == PaymentStatus.LUNAS.key
                HistoryPaymentFilter.BELUM_LUNAS -> tx.paymentStatus != PaymentStatus.LUNAS.key
            }
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                tx.customerName.contains(q, ignoreCase = true) ||
                tx.orderNumber.contains(q, ignoreCase = true)
            matchPeriod && matchPayment && matchQuery
        }
    }

    val displayedList = remember(filtered, visibleCount) {
        filtered.take(visibleCount)
    }

    val groupedByDate = remember(displayedList) {
        displayedList.groupBy { it.transactionDate }
            .toSortedMap(compareByDescending { it })
    }

    val periodDisplayLabel = remember(period) {
        when (period) {
            DateFilterPeriod.BULAN_INI -> BusinessRules.formatMonthLabel(BusinessRules.currentMonthPrefix())
            DateFilterPeriod.HARI_INI -> "Hari Ini"
            DateFilterPeriod.SEMUA -> "Semua Periode"
            DateFilterPeriod.RENTANG -> "Rentang Tanggal"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HistPageBg),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Lavender Header Card matching reference Image 3
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HistHeaderBg)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = identity.name.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = HistNavy,
                        )
                        Text(
                            text = identity.slogan.trimEnd('.'),
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0DCFA)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = HistPrimary, modifier = Modifier.size(22.dp))
                    }
                }

                // Breathing Easter Egg Quote Banner
                EasterEggQuoteBanner(
                    accentColor = HistPrimary,
                    borderColor = HistBorder,
                    sparkleColor = HistPrimary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "HISTORY",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = HistNavy,
                    )
                    Text(
                        text = "Arsip seluruh transaksi ${identity.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
            }
        }

        // Optional Rekap Piutang card (Toggle #4)
        if (appSettings.enableReceivablesAndDp && receivablesSummary.first > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { paymentFilter = HistoryPaymentFilter.BELUM_LUNAS }
                        .testTag("history_receivables_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = "Rekap Piutang (Belum Lunas)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF9A3412),
                                )
                                Text(
                                    text = "${receivablesSummary.first} transaksi · ketuk untuk filter",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB45309),
                                )
                            }
                        }
                        Text(
                            text = BusinessRules.formatRupiahCompact(receivablesSummary.second),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFC2410C),
                        )
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama pelanggan / nomor order") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SlateMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HistPrimary,
                    unfocusedBorderColor = HistBorder,
                    focusedContainerColor = PureWhite,
                    unfocusedContainerColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("history_search_input"),
            )
        }

        // 3 Compact Payment Filter Pills: SEMUA | LUNAS | BELUM LUNAS
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val chipSpecs = listOf(
                    Triple(HistoryPaymentFilter.SEMUA, "SEMUA", HistPrimarySoft to HistPrimary),
                    Triple(HistoryPaymentFilter.LUNAS, "LUNAS", PayTunaiBg to PayTunai),
                    Triple(HistoryPaymentFilter.BELUM_LUNAS, "BELUM LUNAS", PayUnpaidBg to PayUnpaid),
                )
                chipSpecs.forEach { (filter, label, colors) ->
                    val selected = paymentFilter == filter
                    Surface(
                        color = if (selected) colors.first else PureWhite,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) colors.second.copy(alpha = 0.5f) else HistBorder,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { paymentFilter = filter }
                            .testTag("history_filter_${filter.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) colors.second else SlateMuted,
                            )
                        }
                    }
                }
            }
        }

        // Period Dropdown Row: Periode Transaksi | [Calendar Desember 2026 v]
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Periode Transaksi",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = HistNavy,
                    )
                    Box {
                        Surface(
                            color = HistPrimarySoft,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { periodMenuOpen = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.DateRange, contentDescription = null, tint = HistPrimary, modifier = Modifier.size(15.dp))
                                Text(
                                    text = periodDisplayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HistPrimary,
                                )
                                Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = HistPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = periodMenuOpen,
                            onDismissRequest = { periodMenuOpen = false },
                        ) {
                            DateFilterPeriod.entries.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.label) },
                                    onClick = {
                                        period = p
                                        periodMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                if (period == DateFilterPeriod.RENTANG) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showDatePickerDialog(context, startDate) { startDate = it } },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(BusinessRules.formatReadableDate(startDate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showDatePickerDialog(context, endDate) { endDate = it } },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(BusinessRules.formatReadableDate(endDate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Empty State or Grouped Date Cards
        if (groupedByDate.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, HistBorder),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = HistPrimary.copy(alpha = 0.5f), modifier = Modifier.size(44.dp))
                        Text("Belum ada riwayat transaksi", style = MaterialTheme.typography.titleMedium, color = HistNavy)
                        Text("Coba ubah kata kunci pencarian atau filter periode.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                }
            }
        } else {
            groupedByDate.forEach { (dateStr, itemsForDate) ->
                item(key = "hdr_$dateStr") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = BusinessRules.formatReadableDate(dateStr),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HistNavy,
                        )
                        Text(
                            text = "${itemsForDate.size} transaksi",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }

                items(itemsForDate.size, key = { itemsForDate[it].transactionId }) { i ->
                    val tx = itemsForDate[i]
                    val items = detailsByTx[tx.transactionId].orEmpty()
                    val isPaid = tx.paymentStatus == PaymentStatus.LUNAS.key
                    val summaryLine = if (items.isNotEmpty()) {
                        val first = items.first()
                        val extra = if (items.size > 1) " +${items.size - 1}" else ""
                        "${tx.transactionTime} · ${first.serviceName} · ${BusinessRules.formatQuantity(first.quantity)} ${first.unit.lowercase()}$extra"
                    } else {
                        "${tx.transactionTime} · Target ${BusinessRules.formatReadableDate(tx.deliveryDate)}"
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        contentColor = HistNavy,
                        border = BorderStroke(1.dp, HistBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenTransaction(tx) }
                            .testTag("history_card_${tx.orderNumber}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(HistPrimarySoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = HistPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = tx.customerName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = HistNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = tx.orderNumber,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Lihat detail", tint = SlateMuted)
                            }

                            HorizontalDivider(color = HistBorder.copy(alpha = 0.7f))

                            Text(
                                text = summaryLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (tx.pieceCount > 0L || tx.notes.isNotBlank()) {
                                val extraParts = buildList {
                                    if (tx.pieceCount > 0L) add("${tx.pieceCount} pcs")
                                    if (tx.notes.isNotBlank()) add("Catatan: ${tx.notes}")
                                }
                                Text(
                                    text = extraParts.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HistPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = BusinessRules.formatRupiahCompact(tx.total),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = HistNavy,
                                    )
                                    val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
                                    if (!isPaid && tx.amountPaid > 0L && remaining > 0L) {
                                        Text(
                                            text = "DP ${BusinessRules.formatRupiahCompact(tx.amountPaid)} · Sisa ${BusinessRules.formatRupiahCompact(remaining)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PayUnpaid,
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isPaid) PayTunaiBg else PayUnpaidBg,
                                    shape = RoundedCornerShape(50.dp),
                                ) {
                                    Text(
                                        text = if (isPaid) "LUNAS" else "BELUM LUNAS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPaid) PayTunai else PayUnpaid,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filtered.size > visibleCount) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = { visibleCount += 20 },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "MUAT LEBIH BANYAK",
                                color = HistPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = HistPrimary)
                        }
                    }
                }
            }
        }
    }
}
