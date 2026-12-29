package com.example.data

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

    /**
     * Categorize active reminders strictly using transactionDate and deliveryDate.
     * Completed orders are hidden from active reminders while remaining in Riwayat & Laporan.
     */
    fun categorizeReminders(
        transactions: List<LaundryTransaction>,
        today: String = todayDateStr(),
    ): Map<ReminderCategory, List<LaundryTransaction>> {
        val late = mutableListOf<LaundryTransaction>()
        val dueToday = mutableListOf<LaundryTransaction>()
        val toProcess = mutableListOf<LaundryTransaction>()
        val newOrders = mutableListOf<LaundryTransaction>()

        transactions.filter { !it.completed }.forEach { tx ->
            when {
                tx.deliveryDate.isNotBlank() && tx.deliveryDate < today -> late.add(tx)
                tx.deliveryDate == today -> dueToday.add(tx)
                tx.transactionDate == today -> newOrders.add(tx)
                tx.deliveryDate > today -> toProcess.add(tx)
            }
        }

        return mapOf(
            ReminderCategory.TERLAMBAT to late.sortedBy { it.deliveryDate },
            ReminderCategory.HARI_INI_KIRIM to dueToday.sortedBy { it.transactionTime },
            ReminderCategory.HARUS_DIPROSES to toProcess.sortedBy { it.deliveryDate },
            ReminderCategory.BARU_MASUK to newOrders.sortedByDescending { it.transactionTime },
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
    ): String {
        val sb = StringBuilder()
        sb.appendLine("*${identity.name.uppercase()}*")
        if (identity.slogan.isNotBlank()) sb.appendLine("_${identity.slogan}_")
        sb.appendLine(identity.address)
        sb.appendLine("WA: ${identity.whatsapp} | Jam: ${identity.operatingHours}")
        sb.appendLine("--------------------------------")
        sb.appendLine("No. Order : *${tx.orderNumber}*")
        sb.appendLine("Tanggal   : ${formatReadableDate(tx.transactionDate)} ${tx.transactionTime} WIB")
        sb.appendLine("Target    : ${formatReadableDate(tx.deliveryDate)}")
        sb.appendLine("Pelanggan : ${tx.customerName}")
        if (tx.customerWhatsapp.isNotBlank()) {
            sb.appendLine("WhatsApp  : ${tx.customerWhatsapp}")
        }
        if (tx.pieceCount > 0L) {
            sb.appendLine("Jumlah    : ${tx.pieceCount} potong")
        }
        if (tx.notes.isNotBlank()) {
            sb.appendLine("Catatan   : ${tx.notes}")
        }
        sb.appendLine("--------------------------------")
        details.forEach { d ->
            sb.appendLine("${d.serviceName}")
            sb.appendLine("  ${formatQuantity(d.quantity)} ${d.unit} x ${formatRupiah(d.unitPrice)} = ${formatRupiah(d.subtotal)}")
        }
        sb.appendLine("--------------------------------")
        val hasAdjustments = tx.discount > 0L || tx.deliveryFee > 0L || tx.expressFee > 0L
        if (hasAdjustments || tx.subtotal != tx.total) {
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
        val adjusted = (tx.subtotal - tx.discount + tx.deliveryFee + tx.expressFee).coerceAtLeast(0L)
        if (adjusted != tx.total) {
            val diff = tx.total - adjusted
            val diffLabel = if (diff >= 0) "+${formatRupiah(diff)}" else formatRupiah(diff)
            sb.appendLine("Pembulatan: $diffLabel")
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
        if (receiptSettings.footerMessage.isNotBlank()) {
            sb.appendLine("--------------------------------")
            sb.appendLine(receiptSettings.footerMessage)
        }
        return sb.toString().trim()
    }

    fun buildReadyForPickupWaMessage(identity: BusinessIdentity, tx: LaundryTransaction): String {
        val remaining = (tx.total - tx.amountPaid).coerceAtLeast(0L)
        val payLine = if (tx.paymentStatus == PaymentStatus.LUNAS.key || remaining <= 0L) {
            "Status pembayaran: *LUNAS*."
        } else {
            "Sisa tagihan: *${formatRupiah(remaining)}*."
        }
        return buildString {
            appendLine("Halo Kak *${tx.customerName}*,")
            appendLine()
            appendLine("Cucian Kakak di *${identity.name}* dengan nomor order *${tx.orderNumber}* sudah *SELESAI* — wangi, rapi, dan siap diambil/diantar.")
            if (tx.pieceCount > 0L) appendLine("Jumlah: ${tx.pieceCount} potong.")
            appendLine(payLine)
            appendLine()
            appendLine("Jam operasional: ${identity.operatingHours}")
            append("Terima kasih sudah mempercayakan pakaian Anda kepada kami!")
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
