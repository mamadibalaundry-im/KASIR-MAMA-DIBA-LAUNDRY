package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.BusinessRules
import com.example.data.DateFilterPeriod
import com.example.data.EXPENSE_CATEGORIES
import com.example.data.Expense
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.components.PeriodFilterBar
import com.example.ui.components.showDatePickerDialog
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDeep
import com.example.ui.theme.RoseLight
import com.example.ui.theme.RoseMist
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlateMuted

@Composable
fun ExpensesScreen(
    appSettings: AppSettings = AppSettings(),
    expenses: List<Expense>,
    isSaving: Boolean,
    onSaveExpense: (date: String, itemName: String, quantity: Double, unit: String, totalPrice: Long, existingId: String?, category: String, onDone: () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    easterEggEnabled: Boolean = true,
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current

    var date by remember { mutableStateOf(BusinessRules.todayDateStr()) }
    var itemName by remember { mutableStateOf("") }
    var qtyInput by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("PCS") }
    var totalPriceInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(EXPENSE_CATEGORIES.first()) }
    var editingExpenseId by remember { mutableStateOf<String?>(null) }
    var validationMsg by remember { mutableStateOf<String?>(null) }

    var pendingEditConfirm by remember { mutableStateOf<Expense?>(null) }
    var pendingDelete by remember { mutableStateOf<Expense?>(null) }

    var selectedPeriod by remember { mutableStateOf(DateFilterPeriod.BULAN_INI) }
    var startDate by remember { mutableStateOf(BusinessRules.currentMonthPrefix() + "-01") }
    var endDate by remember { mutableStateOf(BusinessRules.todayDateStr()) }

    val filtered = remember(expenses, selectedPeriod, startDate, endDate) {
        expenses.filter { BusinessRules.matchesPeriod(it.date, selectedPeriod, startDate, endDate) }
    }
    val totalAmount = remember(filtered) { filtered.sumOf { it.totalPrice } }

    fun resetForm() {
        date = BusinessRules.todayDateStr()
        itemName = ""
        qtyInput = ""
        unit = "PCS"
        totalPriceInput = ""
        selectedCategory = EXPENSE_CATEGORIES.first()
        editingExpenseId = null
        validationMsg = null
    }

    pendingEditConfirm?.let { exp ->
        ConfirmActionDialog(
            title = "Edit Data Pengeluaran?",
            message = "Muat \"${exp.itemName}\" (${BusinessRules.formatRupiah(exp.totalPrice)}) ke formulir untuk diperbarui?",
            confirmText = "Edit",
            onConfirm = {
                editingExpenseId = exp.expenseId
                date = exp.date
                itemName = exp.itemName
                qtyInput = BusinessRules.formatQuantity(exp.quantity).replace(',', '.')
                unit = exp.unit
                totalPriceInput = exp.totalPrice.toString()
                selectedCategory = exp.category.ifBlank { "Lainnya" }
                pendingEditConfirm = null
            },
            onDismiss = { pendingEditConfirm = null },
        )
    }

    pendingDelete?.let { exp ->
        ConfirmActionDialog(
            title = "Hapus Pengeluaran?",
            message = "Hapus catatan \"${exp.itemName}\" (${BusinessRules.formatRupiah(exp.totalPrice)})?",
            confirmText = "Hapus",
            isDestructive = true,
            onConfirm = {
                onDeleteExpense(exp.expenseId)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RoseMist),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Soft Blush Pink Header (calm, airy, white-pink aesthetic)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 2.dp,
                color = Color(0xFFFCE7F0),
                border = BorderStroke(1.dp, RoseLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFFFCE7F0), Color(0xFFFFF1F5), PureWhite)))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = RoseDeep)
                            }
                            Spacer(Modifier.width(4.dp))
                        } else {
                            Spacer(Modifier.width(6.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PENGELUARAN", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = RoseDeep)
                            Text("Catat belanja operasional dengan tenang", style = MaterialTheme.typography.bodySmall, color = RosePrimary)
                        }
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = RosePrimary.copy(alpha = 0.7f), modifier = Modifier.padding(end = 6.dp).size(28.dp))
                    }
                }
            }
        }

        // Easter Egg Quote Banner
        if (easterEggEnabled) {
            item {
                EasterEggQuoteBanner(
                    accentColor = RosePrimary,
                    borderColor = RoseLight,
                    sparkleColor = RosePrimary,
                )
            }
        }

        // Form Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, RoseLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (editingExpenseId == null) "Input Pengeluaran Baru" else "Edit Pengeluaran",
                            style = MaterialTheme.typography.titleLarge,
                            color = NavyDeep,
                        )
                        if (editingExpenseId != null) {
                            OutlinedButton(onClick = { resetForm() }) { Text("Batal Edit") }
                        }
                    }

                    OutlinedButton(
                        onClick = { showDatePickerDialog(context, date) { date = it } },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Tanggal: ${BusinessRules.formatReadableDate(date)}", color = NavyDeep)
                    }

                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it; validationMsg = null },
                        label = { Text("Keterangan / Nama Barang (Opsional)") },
                        placeholder = { Text("Kosongkan jika sama dengan kategori") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_item_input"),
                    )

                    if (appSettings.enableExpenseCategories) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Kategori Pengeluaran", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                EXPENSE_CATEGORIES.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RosePrimary,
                                            selectedLabelColor = PureWhite,
                                        ),
                                        modifier = Modifier.testTag("expense_cat_${cat.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = qtyInput,
                            onValueChange = { qtyInput = it.replace(',', '.') },
                            label = { Text("Jumlah") },
                            placeholder = { Text("Contoh: 1") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("expense_qty_input"),
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Satuan") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("expense_unit_input"),
                        )
                    }

                    OutlinedTextField(
                        value = totalPriceInput,
                        onValueChange = { totalPriceInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Total Harga (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_price_input"),
                    )

                    if (validationMsg != null) {
                        Text(validationMsg!!, color = PayUnpaid, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            val resolvedCategory = if (appSettings.enableExpenseCategories) selectedCategory else "Lainnya"
                            val resolvedName = itemName.trim().ifBlank { resolvedCategory }
                            val qty = qtyInput.toDoubleOrNull() ?: 0.0
                            val price = totalPriceInput.toLongOrNull() ?: -1L
                            when {
                                qty <= 0.0 -> validationMsg = "Jumlah harus diisi dan lebih dari 0."
                                unit.isBlank() -> validationMsg = "Satuan wajib diisi."
                                price < 0L -> validationMsg = "Total harga tidak valid."
                                else -> {
                                    onSaveExpense(
                                        date,
                                        resolvedName,
                                        qty,
                                        unit,
                                        price,
                                        editingExpenseId,
                                        resolvedCategory,
                                    ) {
                                        resetForm()
                                    }
                                }
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("expense_save_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (editingExpenseId == null) "Simpan Pengeluaran" else "Simpan Perubahan")
                    }
                }
            }
        }

        // Period Filter & Total Card
        item {
            PeriodFilterBar(
                selectedPeriod = selectedPeriod,
                startDate = startDate,
                endDate = endDate,
                onSelectPeriod = { selectedPeriod = it },
                onStartDateChange = { startDate = it },
                onEndDateChange = { endDate = it },
                accentColor = RosePrimary,
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFCEBF1),
                border = BorderStroke(1.dp, RoseLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("TOTAL PENGELUARAN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = RosePrimary)
                        Text("${filtered.size} catatan pada periode ini", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                    }
                    Text(
                        text = BusinessRules.formatRupiah(totalAmount),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = RoseDeep,
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, RoseLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                        Text("Belum ada catatan pengeluaran pada periode ini.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                }
            }
        } else {
            items(filtered.size, key = { filtered[it].expenseId }) { idx ->
                val exp = filtered[idx]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, RoseLight),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(exp.itemName, style = MaterialTheme.typography.titleMedium, color = NavyDeep)
                                if (appSettings.enableExpenseCategories && exp.category.isNotBlank()) {
                                    Surface(
                                        color = RoseMist,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = exp.category,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = RoseDeep,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                "${BusinessRules.formatReadableDate(exp.date)} • ${BusinessRules.formatQuantity(exp.quantity)} ${exp.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                            )
                        }
                        Text(
                            BusinessRules.formatRupiah(exp.totalPrice),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = RoseDeep,
                        )
                        IconButton(onClick = { pendingEditConfirm = exp }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit pengeluaran", tint = NavyDeep.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { pendingDelete = exp }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus pengeluaran", tint = RosePrimary.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
