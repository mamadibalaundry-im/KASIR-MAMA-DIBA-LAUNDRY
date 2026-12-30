package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BusinessRules
import com.example.data.Customer
import com.example.data.CustomerSummary
import com.example.data.CustomerTier
import com.example.data.LaundryTransaction
import com.example.data.PaymentStatus
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.components.TierSymbol
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintBorder
import com.example.ui.theme.MintMist
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MintSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import java.text.SimpleDateFormat
import java.util.Locale

private val CustBlue = MintPrimary
private val CustBorder = MintBorder
private val CustSoftBg = MintMist

@Composable
fun CustomersScreen(
    customers: List<Customer>,
    transactions: List<LaundryTransaction>,
    onSaveCustomer: (name: String, whatsapp: String, address: String, existing: Customer?, onDone: () -> Unit) -> Unit,
    onDeleteCustomer: (customer: Customer, onDone: () -> Unit) -> Unit,
    onOpenTransaction: (LaundryTransaction) -> Unit,
    onBack: () -> Unit,
    easterEggEnabled: Boolean = true,
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var selectedSummary by remember { mutableStateOf<CustomerSummary?>(null) }
    var showCustomerHistoryFor by remember { mutableStateOf<CustomerSummary?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }

    // Confirmation & Success dialogs matching reference Images 1 & 10
    var pendingEditPayload by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingDeleteCustomer by remember { mutableStateOf<Customer?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val summaries = remember(customers, transactions) {
        BusinessRules.computeCustomerSummaries(customers, transactions)
    }
    val cutoff30Days = remember { BusinessRules.addDaysToDate(BusinessRules.todayDateStr(), -30) }
    val activeLast30DaysCount = remember(transactions, cutoff30Days) {
        transactions
            .filter { it.transactionDate.isNotBlank() && it.transactionDate >= cutoff30Days }
            .map { it.customerId }
            .filter { it.isNotBlank() }
            .toSet()
            .size
    }

    val filtered = remember(summaries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) summaries
        else summaries.filter {
            it.customer.name.contains(q, ignoreCase = true) ||
                it.customer.whatsapp.contains(q, ignoreCase = true) ||
                it.customer.memberNumber.contains(q, ignoreCase = true)
        }
    }

    // 1. Add / Edit Customer Form Popup
    if (showFormDialog) {
        CustomerFormPopup(
            existing = editingCustomer,
            onSubmit = { name, wa, addr ->
                if (editingCustomer != null) {
                    // Show confirmation popup #5 before updating existing customer
                    pendingEditPayload = Triple(name, wa, addr)
                    showFormDialog = false
                } else {
                    onSaveCustomer(name, wa, addr, null) {
                        showSuccessDialog = true
                    }
                    showFormDialog = false
                }
            },
            onDelete = {
                val target = editingCustomer
                showFormDialog = false
                editingCustomer = null
                if (target != null) {
                    pendingDeleteCustomer = target
                }
            },
            onDismiss = {
                showFormDialog = false
                editingCustomer = null
            },
        )
    }

    // Confirmation Delete Customer Popup
    pendingDeleteCustomer?.let { target ->
        Dialog(onDismissRequest = { pendingDeleteCustomer = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PureWhite,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(PayUnpaidBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = PayUnpaid, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = "Hapus pelanggan ini?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyDeep,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Data \"${target.name}\" akan dihapus dari daftar pelanggan. Riwayat transaksi lama tetap aman tersimpan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { pendingDeleteCustomer = null },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("BATAL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SlateMuted)
                            }
                        }
                        Button(
                            onClick = {
                                pendingDeleteCustomer = null
                                onDeleteCustomer(target) {}
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PayUnpaid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("cust_confirm_delete_button"),
                        ) {
                            Text("YA, HAPUS", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    // 5. Confirmation Edit Customer Popup
    pendingEditPayload?.let { (name, wa, addr) ->
        Dialog(onDismissRequest = { pendingEditPayload = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PureWhite,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MintSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.QuestionMark, contentDescription = null, tint = CustBlue, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = "Simpan perubahan pelanggan?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyDeep,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Data pelanggan akan diperbarui sesuai perubahan yang dibuat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    pendingEditPayload = null
                                    editingCustomer = null
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("BATAL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SlateMuted)
                            }
                        }
                        Button(
                            onClick = {
                                val target = editingCustomer
                                pendingEditPayload = null
                                editingCustomer = null
                                onSaveCustomer(name, wa, addr, target) {
                                    showSuccessDialog = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CustBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text("YA, SIMPAN", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }

    // 6. Success Saved Popup
    if (showSuccessDialog) {
        Dialog(onDismissRequest = { showSuccessDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PureWhite,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(PayTunaiBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = PayTunai, modifier = Modifier.size(30.dp))
                    }
                    Text(
                        text = "Pelanggan berhasil disimpan!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyDeep,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Data pelanggan sudah masuk ke database bersama.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { showSuccessDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CustBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) {
                        Text("SELESAI", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Detail Pelanggan Popup
    selectedSummary?.let { summary ->
        CustomerDetailPopup(
            summary = summary,
            onEdit = {
                selectedSummary = null
                editingCustomer = summary.customer
                showFormDialog = true
            },
            onOpenHistory = {
                selectedSummary = null
                showCustomerHistoryFor = summary
            },
            onDismiss = { selectedSummary = null },
        )
    }

    // 3. Riwayat Transaksi Pelanggan Popup
    showCustomerHistoryFor?.let { summary ->
        CustomerHistoryPopup(
            summary = summary,
            onOpenTransaction = { tx ->
                showCustomerHistoryFor = null
                onOpenTransaction(tx)
            },
            onDismiss = { showCustomerHistoryFor = null },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CustSoftBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MintSoft,
                border = BorderStroke(1.dp, MintBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = MintPrimary)
                    }
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("PELANGGAN", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFF0B4F4A))
                        Text(
                            text = "${customers.size} pelanggan • Urut pembayaran tertinggi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintPrimary,
                        )
                    }
                    Button(
                        onClick = {
                            editingCustomer = null
                            showFormDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("add_customer_button"),
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Compact Summary Stats: Total Pelanggan & Aktif 30 Hari Terakhir
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MintBorder),
                    modifier = Modifier.weight(1f).testTag("customers_stat_total"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "TOTAL PELANGGAN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SlateMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = customers.size.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = NavyDeep,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MintBorder),
                    modifier = Modifier.weight(1f).testTag("customers_stat_active_30d"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "AKTIF 30 HARI",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MintPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = activeLast30DaysCount.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MintPrimary,
                        )
                    }
                }
            }
        }

        // Breathing Easter Egg Quote Banner
        if (easterEggEnabled) {
            item {
                EasterEggQuoteBanner(
                    accentColor = MintPrimary,
                    borderColor = MintBorder,
                    sparkleColor = MintPrimary,
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama atau nomor WhatsApp") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("customer_search_input"),
            )
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CustBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.People, contentDescription = null, tint = MintPrimary.copy(alpha = 0.55f), modifier = Modifier.size(44.dp))
                        Text("Belum ada data pelanggan", style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                        Text("Pelanggan baru dapat ditambahkan di sini, dari Google Sheet, atau saat membuat transaksi.", style = MaterialTheme.typography.bodySmall, color = SlateMuted, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(filtered.size, key = { filtered[it].customer.customerId }) { idx ->
                val item = filtered[idx]
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CustBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedSummary = item }
                        .testTag("customer_card_${item.customer.memberNumber}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MintSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = item.customer.name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MintPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.customer.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NavyDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                TierSymbol(tier = item.tier)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = item.customer.whatsapp.ifBlank { "Tanpa WA" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted,
                                )
                                Text("•", color = SlateMuted)
                                Text(
                                    text = "${item.transactionCount} transaksi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = BusinessRules.formatShortRupiah(item.totalPaid),
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = CustBlue,
                            )
                            Text(
                                text = item.customer.memberNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerFormPopup(
    existing: Customer?,
    onSubmit: (name: String, whatsapp: String, address: String) -> Unit,
    onDelete: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var wa by remember { mutableStateOf(existing?.whatsapp ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (existing == null) "Tambah Pelanggan" else "Edit Pelanggan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = NavyDeep,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = SlateMuted)
                    }
                }
                Text(
                    text = if (existing == null) "Masukkan data pelanggan baru." else "Perbarui informasi pelanggan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )

                Text("Nama pelanggan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = NavyDeep)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    placeholder = { Text("Masukkan nama pelanggan...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("cust_form_name"),
                )

                Text("Nomor WhatsApp", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = NavyDeep)
                OutlinedTextField(
                    value = wa,
                    onValueChange = { wa = it },
                    placeholder = { Text("Masukkan nomor whatsapp...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("cust_form_wa"),
                )

                Text("Alamat pelanggan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = NavyDeep)
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    placeholder = { Text("Masukkan alamat pelanggan...") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (error != null) Text(error!!, color = PayUnpaid, style = MaterialTheme.typography.bodySmall)

                if (existing == null) {
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                error = "Nama pelanggan wajib diisi."
                                return@Button
                            }
                            onSubmit(name, wa, address)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CustBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Text("SIMPAN PELANGGAN", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onDismiss),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("BATAL", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SlateMuted)
                            }
                        }
                        Button(
                            onClick = {
                                if (name.isBlank()) {
                                    error = "Nama pelanggan wajib diisi."
                                    return@Button
                                }
                                onSubmit(name, wa, address)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CustBlue),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        ) {
                            Text("SIMPAN", fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PayUnpaid.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PayUnpaidBg.copy(alpha = 0.55f),
                            contentColor = PayUnpaid,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cust_form_delete_button"),
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("HAPUS PELANGGAN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerDetailPopup(
    summary: CustomerSummary,
    onEdit: () -> Unit,
    onOpenHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val regDate = remember(summary.customer.registeredAt) {
        val ts = summary.customer.registeredAt?.toDate() ?: return@remember "-"
        SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(ts)
    }

    val tierExplanation = when (summary.tier) {
        CustomerTier.KING -> "KING — Pelanggan dengan pembayaran tertinggi"
        CustomerTier.QUEEN -> "QUEEN — Pelanggan setia prioritas utama"
        CustomerTier.PLATINUM -> "PLATINUM — Pelanggan aktif langganan"
        CustomerTier.REGULAR -> "REGULAR — Pelanggan Mama Diba Laundry"
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.93f).heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 8.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Detail Pelanggan", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = SlateMuted)
                    }
                }
                HorizontalDivider(color = CustBorder)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Avatar + Name + Member + Tier
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(MintSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.PersonOutline, contentDescription = null, tint = CustBlue, modifier = Modifier.size(28.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(summary.customer.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(summary.customer.memberNumber, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                TierSymbol(tier = summary.tier)
                            }
                        }
                    }

                    // Info card
                    Surface(
                        color = CustSoftBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CustBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Nomor WhatsApp", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                Text(summary.customer.whatsapp.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                            }
                            HorizontalDivider(color = CustBorder)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Alamat", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                Text(
                                    summary.customer.address.ifBlank { "-" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = NavyDeep,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f, fill = false).padding(start = 12.dp),
                                )
                            }
                            HorizontalDivider(color = CustBorder)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Tanggal Daftar", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                Text(regDate, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                            }
                        }
                    }

                    // 2 Metric Cards
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = MintSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Total Transaksi", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Text(summary.transactionCount.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = CustBlue)
                            }
                        }
                        Surface(color = PayTunaiBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Total Dibayar", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                Text(
                                    BusinessRules.formatShortRupiah(summary.totalPaid).replace("Rp ", ""),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PayTunai,
                                )
                            }
                        }
                    }

                    // Status card
                    Surface(
                        color = PureWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CustBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Status pelanggan", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(tierExplanation, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                        }
                    }

                    Button(
                        onClick = onOpenHistory,
                        colors = ButtonDefaults.buttonColors(containerColor = CustBlue),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("customer_history_button"),
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RIWAYAT TRANSAKSI", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CustBorder),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = CustBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Data Pelanggan", color = CustBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerHistoryPopup(
    summary: CustomerSummary,
    onOpenTransaction: (LaundryTransaction) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.93f).heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            shadowElevation = 8.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Riwayat Transaksi", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = SlateMuted)
                    }
                }
                HorizontalDivider(color = CustBorder)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(summary.customer.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                    Text("Daftar seluruh pesanan pelanggan ini.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)

                    if (summary.transactions.isEmpty()) {
                        Text("Belum ada transaksi untuk pelanggan ini.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted, modifier = Modifier.padding(vertical = 16.dp))
                    } else {
                        summary.transactions.forEach { tx ->
                            val isPaid = tx.paymentStatus == PaymentStatus.LUNAS.key
                            Surface(
                                color = CustSoftBg,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CustBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenTransaction(tx) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(tx.orderNumber, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = NavyDeep)
                                        Text(BusinessRules.formatReadableDate(tx.transactionDate), style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            color = if (isPaid) PayTunaiBg else PayUnpaidBg,
                                            shape = RoundedCornerShape(50.dp),
                                        ) {
                                            Text(
                                                text = if (isPaid) "LUNAS" else "BELUM LUNAS",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isPaid) PayTunai else PayUnpaid,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text(
                                            BusinessRules.formatRupiahCompact(tx.total),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = NavyDeep,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Lihat detail", style = MaterialTheme.typography.labelSmall, color = CustBlue)
                                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = CustBlue, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
