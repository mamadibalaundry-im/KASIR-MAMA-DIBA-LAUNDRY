package com.example.data

import com.example.util.ReceiptMasterConfig
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object BusinessRules {
    val WIB_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")
    private val ID_LOCALE = Locale.forLanguageTag("id-ID")
    const val REGULER_MAX_HOURS = 72
    const val EXPRESS_MAX_HOURS = 24
    private const val HOUR_MILLIS = 3_600_000L
    private const val MINUTE_MILLIS = 60_000L
    private const val PROCESSING_MARKER = "[MULAI PROSES]"
    private val INTERNAL_TAG_REGEX = Regex("\\s*\\[(?:SUDAH DIAMBIL|SUDAH DIANTAR|MULAI PROSES)[^\\]]*\\]")

    const val STORE_OPEN_HOUR = 6
    const val STORE_CLOSE_HOUR = 20

    enum class ServiceSpeed(
        val label: String,
        val shortLabel: String,
        val maxHours: Int,
        val durationDayLabel: String,
    ) {
        REGULER("Reguler", "REG 3 hari", REGULER_MAX_HOURS, "3 hari"),
        EXPRESS("Express", "EXP 1 hari", EXPRESS_MAX_HOURS, "1 hari"),
    }

    enum class HandoverMethod(val label: String, val tagPrefix: String) {
        DIAMBIL("SUDAH DIAMBIL", "SUDAH DIAMBIL"),
        DIANTAR("SUDAH DIANTAR", "SUDAH DIANTAR"),
    }

    data class DueDateInfo(
        val speed: ServiceSpeed,
        val maxHours: Int,
        val enteredMillis: Long,
        val enteredDateStr: String,
        val enteredTimeStr: String,
        val dueMillis: Long,
        val dueDateStr: String,
        val dueTimeStr: String,
        val isOverdue: Boolean,
        val isDueToday: Boolean,
        val diffMinutes: Long,
        val remainingLabel: String,
        val estimateDayLabel: String = speed.durationDayLabel,
    )

    /**
     * Pembulatan ke ribuan:
     * - Sisa kurang dari Rp400: bulatkan ke bawah.
     * - Sisa Rp400 atau lebih: bulatkan ke atas.
     * Diterapkan SATU KALI pada total akhir transaksi.
     */
    fun roundToThousand(amount: Long): Long {
        if (amount <= 0L) return 0L
        val remainder = amount % 1000L
        val base = amount - remainder
        return if (remainder < 400L) base else base + 1000L
    }

    fun calculateOrderTotals(
        items: List<CartLineItem>,
        discount: Long = 0L,
        deliveryFee: Long = 0L,
        expressFee: Long = 0L,
    ): Pair<Long, Long> {
        val exactSum = items.sumOf { it.quantity * it.service.price.toDouble() }
        val subtotal = Math.round(exactSum)
        val adjusted = (subtotal - discount.coerceAtLeast(0L) + deliveryFee.coerceAtLeast(0L) + expressFee.coerceAtLeast(0L))
            .coerceAtLeast(0L)
        val total = roundToThousand(adjusted)
        return subtotal to total
    }

    fun calculateReceivablesSummary(transactions: List<LaundryTransaction>): Pair<Int, Long> {
        val unpaid = transactions.filter { it.paymentStatus != PaymentStatus.LUNAS.key && it.total > it.amountPaid }
        val totalRemaining = unpaid.sumOf { (it.total - it.amountPaid).coerceAtLeast(0L) }
        return unpaid.size to totalRemaining
    }

    /**
     * Checks if a transaction with the same customer name and total was created within [windowMinutes].
     */
    fun findPossibleDuplicateOrder(
        transactions: List<LaundryTransaction>,
        customerName: String,
        total: Long,
        nowMillis: Long = System.currentTimeMillis(),
        windowMinutes: Long = 10L,
    ): LaundryTransaction? {
        val targetName = customerName.trim().lowercase()
        if (targetName.isBlank() || total <= 0L) return null
        val windowMs = windowMinutes * 60_000L
        return transactions.firstOrNull { tx ->
            if (!tx.customerName.trim().equals(targetName, ignoreCase = true) || tx.total != total) {
                false
            } else {
                val createdMs = tx.createdAt?.toDate()?.time
                if (createdMs != null) {
                    kotlin.math.abs(nowMillis - createdMs) <= windowMs
                } else {
                    tx.transactionDate == todayDateStr(Date(nowMillis)) &&
                        tx.transactionTime == currentTimeStr(Date(nowMillis))
                }
            }
        }
    }

    fun formatOrderNumber(dateKey: String, sequence: Long): String {
        val seqStr = sequence.coerceIn(1L, 999L).toString().padStart(3, '0')
        return "MDL-$dateKey-$seqStr"
    }

    fun todayDateStr(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = WIB_TIME_ZONE }.format(now)

    fun currentTimeStr(now: Date = Date()): String =
        SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = WIB_TIME_ZONE }.format(now)

    fun currentDateKey(now: Date = Date()): String =
        SimpleDateFormat("yyMMdd", Locale.US).apply { timeZone = WIB_TIME_ZONE }.format(now)

    fun currentSyncTimeStr(now: Date = Date()): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).apply { timeZone = WIB_TIME_ZONE }.format(now) + " WIB"

    fun addDaysToDate(dateStr: String, days: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = WIB_TIME_ZONE }
        val date = try { sdf.parse(dateStr) ?: Date() } catch (_: Exception) { Date() }
        val cal = Calendar.getInstance(WIB_TIME_ZONE).apply {
            time = date
            add(Calendar.DAY_OF_YEAR, days)
        }
        return sdf.format(cal.time)
    }

    fun currentMonthPrefix(now: Date = Date()): String =
        todayDateStr(now).take(7) // yyyy-MM

    fun currentYearPrefix(now: Date = Date()): String =
        todayDateStr(now).take(4) // yyyy

    fun formatReadableDate(dateStr: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = WIB_TIME_ZONE }
            val outFmt = SimpleDateFormat("dd MMM yyyy", ID_LOCALE).apply { timeZone = WIB_TIME_ZONE }
            val parsed = inFmt.parse(dateStr) ?: return dateStr
            outFmt.format(parsed)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun formatMonthLabel(yearMonth: String): String {
        return try {
            val inFmt = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = WIB_TIME_ZONE }
            val outFmt = SimpleDateFormat("MMMM yyyy", ID_LOCALE).apply { timeZone = WIB_TIME_ZONE }
            val parsed = inFmt.parse(yearMonth) ?: return yearMonth
            outFmt.format(parsed)
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun formatRupiah(amount: Long): String {
        val symbols = DecimalFormatSymbols(ID_LOCALE).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val formatted = DecimalFormat("#,##0", symbols).format(abs(amount))
        return if (amount < 0L) "-Rp $formatted" else "Rp $formatted"
    }

    /**
     * Format angka pendek seperti rb dan jt pada kartu ringkasan beranda.
     */
    fun formatShortRupiah(amount: Long): String {
        val sign = if (amount < 0L) "-" else ""
        val value = abs(amount)
        return when {
            value >= 1_000_000_000L -> {
                val m = value / 1_000_000_000.0
                "${sign}Rp ${cleanDecimal(m)}M"
            }
            value >= 1_000_000L -> {
                val jt = value / 1_000_000.0
                "${sign}Rp ${cleanDecimal(jt)} jt"
            }
            value >= 1_000L -> {
                val rb = value / 1_000.0
                "${sign}Rp ${cleanDecimal(rb)} rb"
            }
            else -> "${sign}Rp $value"
        }
    }

    private fun cleanDecimal(value: Double): String {
        val rounded = if (value >= 100.0) {
            Math.round(value).toString()
        } else {
            val str = String.format(Locale.US, "%.1f", value)
            if (str.endsWith(".0")) str.dropLast(2) else str.replace('.', ',')
        }
        return rounded
    }

    fun formatQuantity(qty: Double): String {
        return if (qty % 1.0 == 0.0) {
            qty.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.').replace('.', ',')
        }
    }

    fun matchesPeriod(
        dateStr: String,
        period: DateFilterPeriod,
        startDate: String?,
        endDate: String?,
        today: String = todayDateStr(),
    ): Boolean {
        return when (period) {
            DateFilterPeriod.HARI_INI -> dateStr == today
            DateFilterPeriod.BULAN_INI -> dateStr.startsWith(today.take(7))
            DateFilterPeriod.SEMUA -> true
            DateFilterPeriod.RENTANG -> {
                val afterStart = startDate.isNullOrBlank() || dateStr >= startDate
                val beforeEnd = endDate.isNullOrBlank() || dateStr <= endDate
                afterStart && beforeEnd
            }
        }
    }

    fun calculateFinancialSummary(
        transactions: List<LaundryTransaction>,
        expenses: List<Expense>,
    ): FinancialSummary {
        val omzet = transactions.sumOf { it.total }
        val cashIn = transactions.sumOf { it.amountPaid }
        val totalExpense = expenses.sumOf { it.totalPrice }
        val paidCount = transactions.count { it.paymentStatus == PaymentStatus.LUNAS.key }
        val unpaidCount = transactions.count { it.paymentStatus != PaymentStatus.LUNAS.key }
        return FinancialSummary(
            omzet = omzet,
            cashIn = cashIn,
            expenses = totalExpense,
            profit = omzet - totalExpense,
            transactionCount = transactions.size,
            paidCount = paidCount,
            unpaidCount = unpaidCount,
        )
    }

    fun formatRupiahCompact(amount: Long): String {
        val symbols = DecimalFormatSymbols(ID_LOCALE).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        val formatted = DecimalFormat("#,##0", symbols).format(abs(amount))
        return if (amount < 0L) "-Rp$formatted" else "Rp$formatted"
    }

    fun calculateTotalKg(
        transactions: List<LaundryTransaction>,
        details: List<TransactionDetail>,
    ): Double {
        val txIds = transactions.map { it.transactionId }.toSet()
        return details
            .filter { it.transactionId in txIds && it.unit.equals("KG", ignoreCase = true) }
            .sumOf { it.quantity }
    }

    fun isExpressOrder(tx: LaundryTransaction, details: List<TransactionDetail>): Boolean {
        if (tx.expressFee > 0L) return true
        return details.any { it.serviceName.contains("express", ignoreCase = true) }
    }

    fun parseOrderDateTimeMillis(dateStr: String, timeStr: String): Long {
        val safeDate = if (dateStr.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) dateStr else todayDateStr()
        val safeTime = Regex("^(\\d{1,2}):(\\d{2})").find(timeStr.trim())?.let {
            "${it.groupValues[1].padStart(2, '0')}:${it.groupValues[2]}"
        } ?: "09:00"
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = WIB_TIME_ZONE
            isLenient = false
        }
        return try {
            fmt.parse("$safeDate $safeTime")?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatDateTimeWib(dateStr: String, timeStr: String): String {
        val readableDate = formatReadableDate(dateStr)
        val cleanTime = timeStr.trim().ifBlank { "09:00" }
        return "$readableDate, $cleanTime WIB"
    }

    fun daysBetweenDates(startDateStr: String, endDateStr: String): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = WIB_TIME_ZONE
            isLenient = false
        }
        return try {
            val s = fmt.parse(startDateStr)?.time ?: return 0
            val e = fmt.parse(endDateStr)?.time ?: return 0
            Math.round((e - s).toDouble() / (24L * HOUR_MILLIS).toDouble()).toInt()
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Computes the estimated completion date (YYYY-MM-DD, Asia/Jakarta) using:
     * - Express: +24 hours from entered date/time
     * - Reguler: +72 hours from entered date/time
     * - Store closing rule: if target ready time falls after 20:00 WIB -> next day 06:00 WIB;
     *   if before 06:00 WIB -> same day 06:00 WIB.
     */
    fun calculateEstimatedDeliveryDate(
        enteredDateStr: String,
        enteredTimeStr: String = currentTimeStr(),
        isExpress: Boolean = false,
    ): String {
        val speed = if (isExpress) ServiceSpeed.EXPRESS else ServiceSpeed.REGULER
        val enteredMillis = parseOrderDateTimeMillis(enteredDateStr, enteredTimeStr)
        val dueMillis = applyStoreClosingRule(enteredMillis + (speed.maxHours * HOUR_MILLIS))
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = WIB_TIME_ZONE }
        return dateFmt.format(Date(dueMillis))
    }

    fun isAfterClosingHour(timeStr: String): Boolean {
        val match = Regex("^(\\d{1,2}):(\\d{2})").find(timeStr.trim()) ?: return false
        val hour = match.groupValues[1].toIntOrNull() ?: return false
        val minute = match.groupValues[2].toIntOrNull() ?: return false
        return hour > STORE_CLOSE_HOUR || (hour == STORE_CLOSE_HOUR && minute > 0)
    }

    private fun applyStoreClosingRule(rawDueMillis: Long): Long {
        val cal = Calendar.getInstance(WIB_TIME_ZONE).apply { timeInMillis = rawDueMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return when {
            hour > STORE_CLOSE_HOUR || (hour == STORE_CLOSE_HOUR && minute > 0) -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, STORE_OPEN_HOUR)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            hour < STORE_OPEN_HOUR -> {
                cal.set(Calendar.HOUR_OF_DAY, STORE_OPEN_HOUR)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            else -> rawDueMillis
        }
    }

    fun calculateDueDateInfo(
        tx: LaundryTransaction,
        details: List<TransactionDetail>,
        nowMillis: Long = System.currentTimeMillis(),
    ): DueDateInfo {
        val isExpress = isExpressOrder(tx, details)
        val speed = if (isExpress) ServiceSpeed.EXPRESS else ServiceSpeed.REGULER
        val enteredDate = tx.transactionDate.ifBlank { todayDateStr(Date(nowMillis)) }
        val enteredTime = tx.transactionTime.ifBlank { "09:00" }
        val enteredMillis = parseOrderDateTimeMillis(enteredDate, enteredTime)
        val defaultDueMillis = applyStoreClosingRule(enteredMillis + (speed.maxHours * HOUR_MILLIS))

        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = WIB_TIME_ZONE }
        val timeFmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = WIB_TIME_ZONE }
        val defaultDueDateStr = dateFmt.format(Date(defaultDueMillis))
        val defaultDueTimeStr = timeFmt.format(Date(defaultDueMillis))

        val hasCustomDeliveryDate = tx.deliveryDate.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) &&
            tx.deliveryDate != defaultDueDateStr
        val dueDateStr = if (hasCustomDeliveryDate) tx.deliveryDate else defaultDueDateStr
        val dueTimeStr = defaultDueTimeStr
        val dueMillis = if (hasCustomDeliveryDate) {
            parseOrderDateTimeMillis(dueDateStr, dueTimeStr)
        } else {
            defaultDueMillis
        }
        val todayStr = dateFmt.format(Date(nowMillis))

        val isOverdue = nowMillis > dueMillis
        val isDueToday = !isOverdue && dueDateStr == todayStr
        val rawDiffMinutes = (dueMillis - nowMillis) / MINUTE_MILLIS
        val absMinutes = abs(rawDiffMinutes)
        val remainingLabel = if (isOverdue) {
            "Terlambat ${formatDurationMinutes(absMinutes.coerceAtLeast(1L))}"
        } else {
            "Sisa ${formatDurationMinutes(absMinutes)}"
        }
        val estimateDayLabel = if (hasCustomDeliveryDate) {
            val d = daysBetweenDates(enteredDate, dueDateStr).coerceAtLeast(0)
            "$d hari"
        } else {
            speed.durationDayLabel
        }

        return DueDateInfo(
            speed = speed,
            maxHours = speed.maxHours,
            enteredMillis = enteredMillis,
            enteredDateStr = enteredDate,
            enteredTimeStr = enteredTime,
            dueMillis = dueMillis,
            dueDateStr = dueDateStr,
            dueTimeStr = dueTimeStr,
            isOverdue = isOverdue,
            isDueToday = isDueToday,
            diffMinutes = rawDiffMinutes,
            remainingLabel = remainingLabel,
            estimateDayLabel = estimateDayLabel,
        )
    }

    private fun formatDurationMinutes(totalMinutes: Long): String {
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val mins = totalMinutes % 60L
        return when {
            days > 0L && hours > 0L -> "$days hari $hours jam"
            days > 0L -> "$days hari"
            hours > 0L && mins > 0L -> "$hours jam $mins menit"
            hours > 0L -> "$hours jam"
            else -> "$mins menit"
        }
    }

    fun isOrderProcessingStarted(tx: LaundryTransaction, today: String = todayDateStr()): Boolean {
        if (tx.notes.contains(PROCESSING_MARKER, ignoreCase = true)) return true
        return tx.transactionDate.isNotBlank() && tx.transactionDate < today
    }

    fun appendProcessingMarker(existingNotes: String): String {
        val cleaned = existingNotes.trim()
        if (cleaned.contains(PROCESSING_MARKER, ignoreCase = true)) return cleaned.take(400)
        return listOf(cleaned, PROCESSING_MARKER).filter { it.isNotBlank() }.joinToString(" ").take(400)
    }

    fun extractHandoverTag(notes: String): String? {
        val match = Regex("\\[((?:SUDAH DIAMBIL|SUDAH DIANTAR)[^\\]]*)\\]").find(notes)
        return match?.groupValues?.getOrNull(1)?.trim()
    }

    fun appendHandoverNote(
        existingNotes: String,
        method: HandoverMethod,
        now: Date = Date(),
    ): String {
        val cleaned = cleanDisplayNotes(existingNotes)
        val stamp = SimpleDateFormat("dd/MM HH:mm", ID_LOCALE).apply { timeZone = WIB_TIME_ZONE }.format(now)
        val tag = "[${method.tagPrefix} • $stamp]"
        val maxBase = (400 - tag.length - 1).coerceAtLeast(0)
        return if (cleaned.isBlank()) tag else "${cleaned.take(maxBase)} $tag"
    }

    fun cleanDisplayNotes(notes: String): String =
        notes.replace(INTERNAL_TAG_REGEX, "").trim()

    /**
     * Categorize active reminders using exact elapsed-hours due date (Asia/Jakarta):
     * - Reguler: +72 hours from transactionDate + transactionTime
     * - Express: +24 hours from transactionDate + transactionTime
     * Handed-over (completed) orders are excluded from active reminders.
     */
    fun categorizeReminders(
        transactions: List<LaundryTransaction>,
        detailsByTx: Map<String, List<TransactionDetail>> = emptyMap(),
        today: String = todayDateStr(),
        nowMillis: Long = System.currentTimeMillis(),
    ): Map<ReminderCategory, List<LaundryTransaction>> {
        val late = mutableListOf<Pair<LaundryTransaction, DueDateInfo>>()
        val dueToday = mutableListOf<Pair<LaundryTransaction, DueDateInfo>>()
        val toProcess = mutableListOf<Pair<LaundryTransaction, DueDateInfo>>()
        val newOrders = mutableListOf<Pair<LaundryTransaction, DueDateInfo>>()

        transactions.filter { !it.completed }.forEach { tx ->
            val info = calculateDueDateInfo(tx, detailsByTx[tx.transactionId].orEmpty(), nowMillis)
            when {
                info.isOverdue -> late.add(tx to info)
                info.isDueToday -> dueToday.add(tx to info)
                tx.transactionDate == today && !isOrderProcessingStarted(tx, today) -> newOrders.add(tx to info)
                else -> toProcess.add(tx to info)
            }
        }

        return mapOf(
            ReminderCategory.TERLAMBAT to late.sortedBy { it.second.dueMillis }.map { it.first },
            ReminderCategory.HARI_INI_KIRIM to dueToday.sortedBy { it.second.dueMillis }.map { it.first },
            ReminderCategory.HARUS_DIPROSES to toProcess.sortedBy { it.second.dueMillis }.map { it.first },
            ReminderCategory.BARU_MASUK to newOrders.sortedBy { it.second.dueMillis }.map { it.first },
        )
    }

    /**
     * Assign customer tier based on rank/total paid:
     * Top 1 (or >= Rp 1.000.000) -> KING
     * Top 2 (or >= Rp 500.000) -> QUEEN
     * Top 3-5 (or >= Rp 200.000) -> PLATINUM
     */
    fun computeCustomerSummaries(
        customers: List<Customer>,
        transactions: List<LaundryTransaction>,
    ): List<CustomerSummary> {
        val txByCustomer = transactions.groupBy { it.customerId }
        val sorted = customers.map { cust ->
            val list = txByCustomer[cust.customerId].orEmpty()
                .sortedWith(compareByDescending<LaundryTransaction> { it.transactionDate }.thenByDescending { it.transactionTime })
            CustomerSummary(
                customer = cust,
                transactionCount = list.size,
                totalPaid = list.sumOf { it.amountPaid },
                totalSpent = list.sumOf { it.total },
                tier = CustomerTier.REGULAR,
                transactions = list,
            )
        }.sortedWith(compareByDescending<CustomerSummary> { it.totalPaid }.thenByDescending { it.transactionCount }.thenBy { it.customer.name.lowercase() })

        return sorted.mapIndexed { index, summary ->
            val tier = when {
                summary.totalPaid >= 1_000_000L || (index == 0 && summary.totalPaid > 0L) -> CustomerTier.KING
                summary.totalPaid >= 500_000L || (index == 1 && summary.totalPaid > 0L) -> CustomerTier.QUEEN
                summary.totalPaid >= 200_000L || (index in 2..4 && summary.totalPaid > 0L) -> CustomerTier.PLATINUM
                else -> CustomerTier.REGULAR
            }
            summary.copy(tier = tier)
        }
    }

    fun normalizeWhatsappNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.isNotEmpty() -> "62$digits"
            else -> ""
        }
    }

    fun buildReceiptText(
        identity: BusinessIdentity,
        receiptSettings: ReceiptSettings,
        tx: LaundryTransaction,
        details: List<TransactionDetail>,
        masterConfig: ReceiptMasterConfig = ReceiptMasterConfig(),
    ): String {
        val sb = StringBuilder()
        val displayTitle = masterConfig.headerTitle.trim().ifBlank { identity.name }.uppercase()
        sb.appendLine("*$displayTitle*")
        if (identity.slogan.isNotBlank()) sb.appendLine("_${identity.slogan}_")
        if (masterConfig.showAddress && identity.address.isNotBlank()) {
            sb.appendLine(identity.address)
        }
        val contactParts = buildList {
            if (masterConfig.showWhatsapp && identity.whatsapp.isNotBlank()) add("WA: ${identity.whatsapp}")
            if (masterConfig.showHours && identity.operatingHours.isNotBlank()) add("Jam: ${identity.operatingHours}")
        }
        if (contactParts.isNotEmpty()) {
            sb.appendLine(contactParts.joinToString(" | "))
        }
        if (masterConfig.headerNote.isNotBlank()) {
            sb.appendLine(masterConfig.headerNote.trim())
        }
        sb.appendLine("--------------------------------")
        val dueInfo = calculateDueDateInfo(tx, details)
        val estLabel = masterConfig.estimateLabel.trim().ifBlank { "Estimasi Selesai" }
        sb.appendLine("No. Order : *${tx.orderNumber}*")
        sb.appendLine("Masuk     : ${formatReadableDate(tx.transactionDate)}")
        sb.appendLine("Layanan   : ${dueInfo.speed.label} (${dueInfo.estimateDayLabel})")
        sb.appendLine("$estLabel : ${formatReadableDate(dueInfo.dueDateStr)}")
        sb.appendLine("Pelanggan : ${tx.customerName}")
        if (tx.customerWhatsapp.isNotBlank()) {
            sb.appendLine("WhatsApp  : ${tx.customerWhatsapp}")
        }
        if (tx.pieceCount > 0L) {
            sb.appendLine("Jumlah    : ${tx.pieceCount} potong")
        }
        val cleanNotes = cleanDisplayNotes(tx.notes)
        if (cleanNotes.isNotBlank()) {
            sb.appendLine("Catatan   : $cleanNotes")
        }
        sb.appendLine("--------------------------------")
        details.forEach { d ->
            sb.appendLine("${d.serviceName}")
            sb.appendLine("  ${formatQuantity(d.quantity)} ${d.unit} x ${formatRupiah(d.unitPrice)} = ${formatRupiah(d.subtotal)}")
        }
        sb.appendLine("--------------------------------")
        val hasAdjustments = tx.discount > 0L || tx.deliveryFee > 0L || tx.expressFee > 0L
        if (hasAdjustments) {
            sb.appendLine("Subtotal  : ${formatRupiah(tx.subtotal)}")
        }
        if (tx.discount > 0L) {
            sb.appendLine("Diskon    : -${formatRupiah(tx.discount)}")
        }
        if (tx.deliveryFee > 0L) {
            sb.appendLine("Ongkir    : +${formatRupiah(tx.deliveryFee)}")
        }
        if (tx.expressFee > 0L) {
            sb.appendLine("Express   : +${formatRupiah(tx.expressFee)}")
        }
        sb.appendLine("*TOTAL    : ${formatRupiah(tx.total)}*")
        val method = PaymentMethod.fromKey(tx.paymentMethod)
        val status = PaymentStatus.fromKey(tx.paymentStatus)
        sb.appendLine("Metode    : ${method.label}")
        sb.appendLine("Status    : *${status.label}*")
        sb.appendLine("Dibayar   : ${formatRupiah(tx.amountPaid)}")
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        if (status != PaymentStatus.LUNAS && remaining > 0L) {
            sb.appendLine("Sisa      : *${formatRupiah(remaining)}*")
        }
        if (masterConfig.showFooter && receiptSettings.footerMessage.isNotBlank()) {
            sb.appendLine("--------------------------------")
            sb.appendLine(receiptSettings.footerMessage)
        }
        return sb.toString().trim()
    }

    fun buildReadyForPickupWaMessage(identity: BusinessIdentity, tx: LaundryTransaction): String {
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        val payLine = if (tx.paymentStatus == PaymentStatus.LUNAS.key || remaining <= 0L) {
            "Status pembayaran: *LUNAS*"
        } else {
            "Sisa pembayaran: *${formatRupiah(remaining)}*"
        }
        return buildString {
            appendLine("Halo Kak *${tx.customerName}*,")
            appendLine()
            appendLine("Kabar baik dari *${identity.name}*. Cucian Kakak dengan nomor order *${tx.orderNumber}* sudah *selesai* dicuci, wangi, rapi, dan *siap diambil*.")
            if (tx.pieceCount > 0L) appendLine("Jumlah: ${tx.pieceCount} potong.")
            appendLine(payLine)
            appendLine()
            appendLine("Kakak dapat mengambil cucian langsung di *${identity.name}*:")
            appendLine("${identity.address}")
            appendLine("Jam buka: ${identity.operatingHours}")
            appendLine()
            append("Terima kasih banyak sudah mempercayakan pakaian Kakak kepada kami.")
        }
    }

    fun buildReadyForDeliveryWaMessage(identity: BusinessIdentity, tx: LaundryTransaction): String {
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        val payLine = if (tx.paymentStatus == PaymentStatus.LUNAS.key || remaining <= 0L) {
            "Status pembayaran: *LUNAS*"
        } else {
            "Sisa pembayaran: *${formatRupiah(remaining)}* (bisa dibayar saat cucian diterima)"
        }
        return buildString {
            appendLine("Halo Kak *${tx.customerName}*,")
            appendLine()
            appendLine("Cucian Kakak di *${identity.name}* dengan nomor order *${tx.orderNumber}* sudah *selesai* dan *siap diantar* ke rumah Kakak.")
            if (tx.pieceCount > 0L) appendLine("Jumlah: ${tx.pieceCount} potong.")
            appendLine(payLine)
            appendLine()
            appendLine("Mohon info ya Kak, apakah saat ini ada orang di rumah untuk menerima cucian?")
            appendLine("Kalau belum ada orang di rumah, kira-kira jam berapa cucian bisa kami antarkan?")
            appendLine()
            append("Terima kasih banyak ya Kak!")
        }
    }

    fun buildPaymentReminderWaMessage(identity: BusinessIdentity, tx: LaundryTransaction): String {
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        return buildString {
            appendLine("Halo Kak *${tx.customerName}*,")
            appendLine()
            appendLine("Pengingat ramah dari *${identity.name}* untuk pesanan *${tx.orderNumber}* (${formatReadableDate(tx.transactionDate)}).")
            appendLine("Total pesanan: ${formatRupiah(tx.total)}")
            if (tx.amountPaid > 0L) appendLine("Sudah dibayar (DP): ${formatRupiah(tx.amountPaid)}")
            appendLine("Sisa pembayaran: *${formatRupiah(remaining)}*")
            appendLine()
            append("Pembayaran bisa melalui Tunai, Transfer, atau QRIS. Terima kasih ya Kak!")
        }
    }

    fun quoteForToday(now: Date = Date()): String =
        EasterEggCatalog.messageForToday(now).text
}
