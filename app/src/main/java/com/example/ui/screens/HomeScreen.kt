package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.DateFilterPeriod
import com.example.data.Expense
import com.example.data.LaundryTransaction
import com.example.data.ReminderCategory
import com.example.data.TransactionDetail
import com.example.ui.components.BlinkingLedDot
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.components.OrderCompletionDialog
import com.example.ui.components.showDatePickerDialog
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlateMuted

private val BerandaBlueDeep = Color(0xFF0A4B94)
private val BerandaBluePrimary = Color(0xFF1565C0)
private val BerandaBlueLight = Color(0xFFEAF3FC)
private val BerandaPageBg = Color(0xFFF3F8FD)
private val BerandaBorder = Color(0xFFD6E4F0)
private val BerandaIncomeBlue = Color(0xFF1D4ED8)
private val BerandaExpenseRose = RosePrimary
private val BerandaBalanceGreen = Color(0xFF15803D)
private val BerandaActivityPurple = Color(0xFF6D28D9)
private val BerandaDoneBg = Color(0xFFD1FAE5)
private val BerandaDoneText = Color(0xFF065F46)

private val GroupLateColor = Color(0xFFDC2626)
private val GroupLateBg = Color(0xFFFEE2E2)
private val GroupTodayColor = Color(0xFFD97706)
private val GroupTodayBg = Color(0xFFFFEDD5)
private val GroupProcessColor = Color(0xFF2563EB)
private val GroupProcessBg = Color(0xFFDBEAFE)
private val GroupNewColor = Color(0xFF059669)
private val GroupNewBg = Color(0xFFD1FAE5)

@Composable
fun HomeScreen(
    identity: BusinessIdentity,
    appSettings: AppSettings,
    transactions: List<LaundryTransaction>,
    transactionDetails: List<TransactionDetail>,
    expenses: List<Expense>,
    isOnline: Boolean,
    lastSyncTime: String,
    isDesktopLayout: Boolean,
    pendingWritesCount: Int = 0,
    isRefreshing: Boolean = false,
    onManualRefresh: () -> Unit = {},
    onOpenTransaction: (LaundryTransaction) -> Unit,
    onMarkCompleted: (LaundryTransaction) -> Unit,
    onConfirmHandover: (LaundryTransaction, BusinessRules.HandoverMethod) -> Unit = { tx, _ -> onMarkCompleted(tx) },
    easterEggEnabled: Boolean = true,
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(DateFilterPeriod.HARI_INI) }
    var startDate by remember { mutableStateOf(BusinessRules.currentMonthPrefix() + "-01") }
    var endDate by remember { mutableStateOf(BusinessRules.todayDateStr()) }
    var pendingComplete by remember { mutableStateOf<LaundryTransaction?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Keep elapsed-hours due status live every minute
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val filteredTx = remember(transactions, selectedPeriod, startDate, endDate) {
        transactions.filter { BusinessRules.matchesPeriod(it.transactionDate, selectedPeriod, startDate, endDate) }
    }
    val filteredExpenses = remember(expenses, selectedPeriod, startDate, endDate) {
        expenses.filter { BusinessRules.matchesPeriod(it.date, selectedPeriod, startDate, endDate) }
    }
    val summary = remember(filteredTx, filteredExpenses) {
        BusinessRules.calculateFinancialSummary(filteredTx, filteredExpenses)
    }
    val saldo = remember(summary) { summary.cashIn - summary.expenses }
    val totalKg = remember(filteredTx, transactionDetails) {
        BusinessRules.calculateTotalKg(filteredTx, transactionDetails)
    }
    val detailsByTx = remember(transactionDetails) {
        transactionDetails.groupBy { it.transactionId }
    }
    val reminders = remember(transactions, detailsByTx, nowMillis) {
        BusinessRules.categorizeReminders(
            transactions = transactions,
            detailsByTx = detailsByTx,
            nowMillis = nowMillis,
        )
    }
    val totalActiveReminders = remember(reminders) {
        reminders.values.sumOf { it.size }
    }
    val currentMonthLabel = remember {
        BusinessRules.formatMonthLabel(BusinessRules.currentMonthPrefix())
    }

    val ledTransition = rememberInfiniteTransition(label = "berandaLed")
    val ledAlpha by ledTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "berandaLedAlpha",
    )

    pendingComplete?.let { tx ->
        OrderCompletionDialog(
            identity = identity,
            transaction = tx,
            onConfirmHandover = { method ->
                onConfirmHandover(tx, method)
                pendingComplete = null
            },
            onDismiss = { pendingComplete = null },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BerandaPageBg),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. MASTER BERANDA TOP HEADER BANNER
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(BerandaBlueDeep, BerandaBluePrimary, Color(0xFF1E7BD6))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = identity.name.uppercase(),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp,
                                ),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = identity.slogan.trimEnd('.'),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDBEAFE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // White pill status box matching reference + optional live queue & manual refresh
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (appSettings.enableSyncIndicatorAndRefresh) {
                                Surface(
                                    color = PureWhite.copy(alpha = 0.2f),
                                    shape = CircleShape,
                                ) {
                                    IconButton(
                                        onClick = onManualRefresh,
                                        enabled = !isRefreshing,
                                        modifier = Modifier.testTag("home_manual_refresh_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Muat ulang data dari server",
                                            tint = if (isRefreshing) PureWhite.copy(alpha = 0.5f) else PureWhite,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = PureWhite,
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 2.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.Start,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        val hasPending = appSettings.enableSyncIndicatorAndRefresh && pendingWritesCount > 0
                                        val isRedOffline = !isOnline
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .alpha(ledAlpha)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isRedOffline -> Color(0xFFDC2626)
                                                        hasPending -> Color(0xFFF59E0B)
                                                        else -> Color(0xFF16A34A)
                                                    }
                                                ),
                                        )
                                        Text(
                                            text = when {
                                                isRedOffline -> "TIDAK SINKRON"
                                                hasPending -> "$pendingWritesCount ANTREAN"
                                                else -> "DATA BERSAMA"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = when {
                                                isRedOffline -> Color(0xFFB91C1C)
                                                hasPending -> Color(0xFFB45309)
                                                else -> Color(0xFF15803D)
                                            },
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(Icons.Filled.Sync, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(11.dp))
                                            Text(
                                                text = lastSyncTime.replace(" WIB", ""),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = SlateMuted,
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isDesktopLayout) Icons.Filled.Computer else Icons.Filled.PhoneAndroid,
                                                contentDescription = null,
                                                tint = SlateMuted,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Text(
                                                text = if (isDesktopLayout) "DESKTOP" else "HP",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                color = SlateMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Motivational Quote Banner (Easter Egg — 6,480 unique messages)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    EasterEggQuoteBanner(
                        accentColor = BerandaBluePrimary,
                        borderColor = BerandaBorder,
                    )
                }
                HorizontalDivider(color = BerandaBorder, thickness = 1.dp)
            }
        }

        // 2. RINGKASAN KEUANGAN SECTION
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ringkasan Keuangan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F2A4A),
                    )
                    Text(
                        text = currentMonthLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted,
                    )
                }

                // Segmented 4-tab bar matching reference
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE5EEF8),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        DateFilterPeriod.entries.forEach { period ->
                            val selected = selectedPeriod == period
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) BerandaBluePrimary else Color.Transparent)
                                    .clickable { selectedPeriod = period }
                                    .testTag("filter_${period.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = period.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) PureWhite else Color(0xFF334155),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Optional Range Date Pickers
                if (selectedPeriod == DateFilterPeriod.RENTANG) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showDatePickerDialog(context, startDate) { startDate = it } },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(BusinessRules.formatReadableDate(startDate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showDatePickerDialog(context, endDate) { endDate = it } },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(BusinessRules.formatReadableDate(endDate), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                // 2x2 Summary Cards Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BerandaFinanceCard(
                        icon = Icons.Filled.AccountBalanceWallet,
                        label = "PEMASUKAN",
                        value = BusinessRules.formatRupiahCompact(summary.cashIn),
                        caption = "Uang diterima",
                        accent = BerandaIncomeBlue,
                        modifier = Modifier.weight(1f),
                    )
                    BerandaFinanceCard(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        label = "PENGELUARAN",
                        value = BusinessRules.formatRupiahCompact(summary.expenses),
                        caption = "Total biaya",
                        accent = BerandaExpenseRose,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BerandaFinanceCard(
                        icon = Icons.Filled.AccountBalanceWallet,
                        label = "SALDO",
                        value = BusinessRules.formatRupiahCompact(saldo),
                        caption = "Pemasukan − pengeluaran",
                        accent = BerandaBalanceGreen,
                        modifier = Modifier.weight(1f),
                    )

                    // AKTIVITAS Card with Order + Kg side-by-side
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BerandaBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BarChart,
                                    contentDescription = null,
                                    tint = BerandaActivityPurple,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "AKTIVITAS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BerandaActivityPurple,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ShoppingBag,
                                            contentDescription = null,
                                            tint = BerandaActivityPurple,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = summary.transactionCount.toString(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = BerandaActivityPurple,
                                        )
                                    }
                                    Text("Order", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Checkroom,
                                            contentDescription = null,
                                            tint = BerandaActivityPurple,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = BusinessRules.formatQuantity(totalKg),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = BerandaActivityPurple,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text("Kg", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                }
                            }
                        }
                    }
                }

            }
        }

        // 3. PENGINGAT CUCIAN HEADER
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pengingat Cucian",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF0F2A4A),
                )
                Text(
                    text = "$totalActiveReminders pesanan aktif",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateMuted,
                )
            }
        }

        // 4. FOUR COLOR-CODED REMINDER GROUPS (Expanded vertically like reference)
        val groupSpecs = listOf(
            ReminderGroupSpec(
                category = ReminderCategory.TERLAMBAT,
                title = "TERLAMBAT",
                icon = Icons.Filled.ErrorOutline,
                color = GroupLateColor,
                badgeBg = GroupLateBg,
                isLate = true,
            ),
            ReminderGroupSpec(
                category = ReminderCategory.HARI_INI_KIRIM,
                title = "HARUS KIRIM HARI INI",
                icon = Icons.Filled.LocalShipping,
                color = GroupTodayColor,
                badgeBg = GroupTodayBg,
                isLate = false,
            ),
            ReminderGroupSpec(
                category = ReminderCategory.HARUS_DIPROSES,
                title = "HARUS DIPROSES",
                icon = Icons.Filled.LocalLaundryService,
                color = GroupProcessColor,
                badgeBg = GroupProcessBg,
                isLate = false,
            ),
            ReminderGroupSpec(
                category = ReminderCategory.BARU_MASUK,
                title = "BARU MASUK",
                icon = Icons.Filled.Inbox,
                color = GroupNewColor,
                badgeBg = GroupNewBg,
                isLate = false,
            ),
        )

        groupSpecs.forEach { spec ->
            val list = reminders[spec.category].orEmpty()
            item(key = "grp_${spec.category.name}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (spec.isLate && list.isNotEmpty()) {
                            BlinkingLedDot(color = GroupLateColor, size = 10.dp)
                        } else {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = spec.color,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = spec.color,
                        )
                    }
                    Surface(
                        color = spec.badgeBg,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Text(
                            text = "${list.size} Order",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = spec.color,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (list.isEmpty()) {
                item(key = "empty_${spec.category.name}") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, BerandaBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = "Tidak ada pesanan pada kategori ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            } else {
                items(list.size, key = { "tx_${spec.category.name}_${list[it].transactionId}" }) { idx ->
                    val tx = list[idx]
                    val items = detailsByTx[tx.transactionId].orEmpty()
                    val dueInfo = remember(tx, items, nowMillis) {
                        BusinessRules.calculateDueDateInfo(tx, items, nowMillis)
                    }
                    BerandaOrderCard(
                        tx = tx,
                        details = items,
                        dueInfo = dueInfo,
                        accentColor = spec.color,
                        isLate = spec.isLate,
                        onOpen = { onOpenTransaction(tx) },
                        onMarkDone = { pendingComplete = tx },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

private data class ReminderGroupSpec(
    val category: ReminderCategory,
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val badgeBg: Color,
    val isLate: Boolean,
)

@Composable
private fun BerandaFinanceCard(
    icon: ImageVector,
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BerandaBorder),
        shadowElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BerandaOrderCard(
    tx: LaundryTransaction,
    details: List<TransactionDetail>,
    dueInfo: BusinessRules.DueDateInfo,
    accentColor: Color,
    isLate: Boolean,
    onOpen: () -> Unit,
    onMarkDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BerandaBorder),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Top Row: dot + order number + speed badge + optional TERLAMBAT warning
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isLate) {
                        BlinkingLedDot(color = accentColor, size = 9.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                    }
                    Text(
                        text = tx.orderNumber,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                    )
                    Surface(
                        color = if (dueInfo.speed == BusinessRules.ServiceSpeed.EXPRESS) GroupTodayBg else BerandaBlueLight,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = dueInfo.speed.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (dueInfo.speed == BusinessRules.ServiceSpeed.EXPRESS) GroupTodayColor else BerandaBluePrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (isLate) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Terlambat",
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "TERLAMBAT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFB45309),
                        )
                    }
                }
            }

            // Middle Row: customer + services on left, SELESAI button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = tx.customerName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F2A4A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (details.isEmpty()) {
                        Text(
                            text = "Estimasi selesai: ${BusinessRules.formatReadableDate(dueInfo.dueDateStr)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    } else {
                        details.take(3).forEach { d ->
                            Text(
                                text = "${d.serviceName} : ${BusinessRules.formatQuantity(d.quantity)} ${d.unit.lowercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (details.size > 3) {
                            Text(
                                text = "+${details.size - 3} layanan lainnya",
                                style = MaterialTheme.typography.labelSmall,
                                color = BerandaBluePrimary,
                            )
                        }
                    }
                    Text(
                        text = "Estimasi: ${BusinessRules.formatReadableDate(dueInfo.dueDateStr)} • ${dueInfo.remainingLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // SELESAI action button (minimum 48dp touch height)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onMarkDone)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = BerandaDoneBg,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "SELESAI",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = BerandaDoneText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
