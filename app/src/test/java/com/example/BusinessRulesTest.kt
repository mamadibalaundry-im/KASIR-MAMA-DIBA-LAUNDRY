package com.example

import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.CartLineItem
import com.example.data.Customer
import com.example.data.CustomerTier
import com.example.data.DEFAULT_SERVICES
import com.example.data.EasterEggCatalog
import com.example.data.Expense
import com.example.data.LaundryTransaction
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.ReceiptSettings
import com.example.data.ReminderCategory
import com.example.data.TransactionDetail
import com.example.util.GoogleSheetsSyncUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessRulesTest {

    @Test
    fun roundToThousand_follows400Threshold() {
        assertEquals(0L, BusinessRules.roundToThousand(0L))
        assertEquals(10000L, BusinessRules.roundToThousand(10399L))
        assertEquals(11000L, BusinessRules.roundToThousand(10400L))
        assertEquals(11000L, BusinessRules.roundToThousand(10750L))
        assertEquals(21000L, BusinessRules.roundToThousand(21000L))
        assertEquals(15000L, BusinessRules.roundToThousand(15350L))
        assertEquals(16000L, BusinessRules.roundToThousand(15400L))
    }

    @Test
    fun calculateOrderTotals_roundsOnlyOnceOnGrandTotal() {
        val svc = DEFAULT_SERVICES.first() // L001 Rp 7000/KG
        val items = listOf(
            CartLineItem("1", svc, 1.05), // 7350 (remainder 350)
            CartLineItem("2", svc, 1.05), // 7350 (remainder 350)
        )
        // Exact sum = 14700 -> rounded ONCE = 15000 (NOT 7000 + 7000 = 14000!)
        val (subtotal, total) = BusinessRules.calculateOrderTotals(items)
        assertEquals(14700L, subtotal)
        assertEquals(15000L, total)
    }

    @Test
    fun formatOrderNumber_matchesMdlPattern() {
        assertEquals("MDL-261228-001", BusinessRules.formatOrderNumber("261228", 1L))
        assertEquals("MDL-261228-042", BusinessRules.formatOrderNumber("261228", 42L))
        assertEquals("MDL-261228-999", BusinessRules.formatOrderNumber("261228", 999L))
    }

    @Test
    fun formatShortRupiah_formatsRbAndJt() {
        assertEquals("Rp 500", BusinessRules.formatShortRupiah(500L))
        assertEquals("Rp 25 rb", BusinessRules.formatShortRupiah(25_000L))
        assertEquals("Rp 1,5 jt", BusinessRules.formatShortRupiah(1_500_000L))
        assertEquals("-Rp 20 rb", BusinessRules.formatShortRupiah(-20_000L))
    }

    @Test
    fun categorizeReminders_usesElapsedHoursAndHidesCompleted() {
        val today = "2026-12-28"
        val now = BusinessRules.parseOrderDateTimeMillis(today, "12:00")
        val tLate = LaundryTransaction(transactionId = "1", transactionDate = "2026-12-25", transactionTime = "10:00", deliveryDate = "2026-12-27") // +72h = 2026-12-28 10:00 -> TERLAMBAT
        val tToday = LaundryTransaction(transactionId = "2", transactionDate = "2026-12-25", transactionTime = "19:00", deliveryDate = "2026-12-28") // +72h = 2026-12-28 19:00 -> HARI_INI_KIRIM
        val tProcess = LaundryTransaction(transactionId = "3", transactionDate = "2026-12-27", transactionTime = "10:00", deliveryDate = "2026-12-30") // +72h = 2026-12-30 10:00 -> HARUS_DIPROSES
        val tNew = LaundryTransaction(transactionId = "4", transactionDate = "2026-12-28", transactionTime = "10:00", deliveryDate = "2026-12-31") // today, not started -> BARU_MASUK
        val tDone = LaundryTransaction(transactionId = "5", transactionDate = "2026-12-25", transactionTime = "08:00", deliveryDate = "2026-12-27", completed = true)

        val result = BusinessRules.categorizeReminders(
            transactions = listOf(tLate, tToday, tProcess, tNew, tDone),
            detailsByTx = emptyMap(),
            today = today,
            nowMillis = now,
        )
        assertEquals(listOf("1"), result[ReminderCategory.TERLAMBAT]?.map { it.transactionId })
        assertEquals(listOf("2"), result[ReminderCategory.HARI_INI_KIRIM]?.map { it.transactionId })
        assertEquals(listOf("3"), result[ReminderCategory.HARUS_DIPROSES]?.map { it.transactionId })
        assertEquals(listOf("4"), result[ReminderCategory.BARU_MASUK]?.map { it.transactionId })
    }

    @Test
    fun totalKgAndCompactRupiah_matchBerandaReference() {
        val txs = listOf(
            LaundryTransaction(transactionId = "t1"),
            LaundryTransaction(transactionId = "t2"),
        )
        val details = listOf(
            TransactionDetail(transactionId = "t1", unit = "KG", quantity = 3.5),
            TransactionDetail(transactionId = "t1", unit = "PCS", quantity = 2.0),
            TransactionDetail(transactionId = "t2", unit = "kg", quantity = 4.0),
            TransactionDetail(transactionId = "other", unit = "KG", quantity = 10.0),
        )
        assertEquals(7.5, BusinessRules.calculateTotalKg(txs, details), 0.001)
        assertEquals("Rp10.000.000", BusinessRules.formatRupiahCompact(10_000_000L))
        assertEquals("Rp25.000", BusinessRules.formatRupiahCompact(25_000L))
    }

    @Test
    fun customerSummaries_sortsByTotalPaidAndAssignsTiers() {
        val customers = listOf(
            Customer(customerId = "c1", name = "Andi"),
            Customer(customerId = "c2", name = "Budi"),
            Customer(customerId = "c3", name = "Citra"),
        )
        val txs = listOf(
            LaundryTransaction(transactionId = "t1", customerId = "c1", amountPaid = 250_000L, total = 250_000L),
            LaundryTransaction(transactionId = "t2", customerId = "c2", amountPaid = 1_200_000L, total = 1_200_000L),
            LaundryTransaction(transactionId = "t3", customerId = "c3", amountPaid = 600_000L, total = 600_000L),
        )
        val summaries = BusinessRules.computeCustomerSummaries(customers, txs)
        assertEquals("c2", summaries[0].customer.customerId)
        assertEquals(CustomerTier.KING, summaries[0].tier)
        assertEquals("c3", summaries[1].customer.customerId)
        assertEquals(CustomerTier.QUEEN, summaries[1].tier)
        assertEquals("c1", summaries[2].customer.customerId)
        assertEquals(CustomerTier.PLATINUM, summaries[2].tier)
    }

    @Test
    fun financialSummary_computesRealMetrics() {
        val txs = listOf(
            LaundryTransaction(total = 50_000L, amountPaid = 50_000L, paymentStatus = PaymentStatus.LUNAS.key),
            LaundryTransaction(total = 30_000L, amountPaid = 0L, paymentStatus = PaymentStatus.BELUM_LUNAS.key),
        )
        val exps = listOf(Expense(totalPrice = 20_000L))
        val summary = BusinessRules.calculateFinancialSummary(txs, exps)
        assertEquals(80_000L, summary.omzet)
        assertEquals(50_000L, summary.cashIn)
        assertEquals(20_000L, summary.expenses)
        assertEquals(60_000L, summary.profit)
        assertEquals(1, summary.paidCount)
        assertEquals(1, summary.unpaidCount)
    }

    @Test
    fun normalizeWhatsappAndReceiptText() {
        assertEquals("6288224045550", BusinessRules.normalizeWhatsappNumber("08822-404-5550"))
        val text = BusinessRules.buildReceiptText(
            identity = BusinessIdentity(),
            receiptSettings = ReceiptSettings(),
            tx = LaundryTransaction(
                orderNumber = "MDL-261228-001",
                transactionDate = "2026-12-28",
                transactionTime = "09:15",
                deliveryDate = "2026-12-30",
                customerName = "Ibu Sari",
                subtotal = 21_000L,
                total = 21_000L,
                amountPaid = 21_000L,
                paymentMethod = PaymentMethod.QRIS.key,
                paymentStatus = PaymentStatus.LUNAS.key,
            ),
            details = listOf(
                TransactionDetail(
                    serviceName = "Cuci+Setrika Reguler",
                    quantity = 3.0,
                    unit = "KG",
                    unitPrice = 7_000L,
                    subtotal = 21_000L,
                )
            ),
        )
        assertTrue(text.contains("MDL-261228-001"))
        assertTrue(text.contains("QRIS"))
        assertTrue(text.contains("Ibu Sari"))
        assertTrue(text.contains("Rp 21.000"))
    }

    @Test
    fun easterEggCatalog_hasOver6000UniqueMessages() {
        assertTrue(EasterEggCatalog.TOTAL_MESSAGES > 6000)
        val seenTexts = HashSet<String>(EasterEggCatalog.TOTAL_MESSAGES)
        val seenCategories = HashSet<EasterEggCatalog.Category>()
        for (i in 0 until EasterEggCatalog.TOTAL_MESSAGES) {
            val msg = EasterEggCatalog.getByIndex(i)
            assertTrue(msg.text.isNotBlank())
            assertEquals(i + 1, msg.index)
            assertEquals(EasterEggCatalog.TOTAL_MESSAGES, msg.total)
            seenTexts.add(msg.text)
            seenCategories.add(msg.category)
        }
        assertEquals(EasterEggCatalog.TOTAL_MESSAGES, seenTexts.size)
        assertEquals(EasterEggCatalog.Category.entries.size, seenCategories.size)
    }

    @Test
    fun googleSheetsSyncUtil_parsesMasterDatabasePelangganAndLayananHeaders() {
        val url = GoogleSheetsSyncUtil.buildCsvExportUrl(
            "https://docs.google.com/spreadsheets/d/abc123XYZ_99/edit#gid=456789"
        )
        assertEquals(
            "https://docs.google.com/spreadsheets/d/abc123XYZ_99/export?format=csv&gid=456789",
            url,
        )

        val customersCsv = """
            ID Pelanggan,Nama Pelanggan,Nomor WA,Nomor Member,Alamat,Tanggal Daftar
            P0001,"Siti Aminah",081234567890,MD0001,"Kp Hijrah RT 7 RW 4",2026-12-01
            P0002,Andi Pratama,088224045550,MD0002,Panunggangan Utara,2026-12-10
        """.trimIndent()
        val parsedCustomers = GoogleSheetsSyncUtil.parseCustomersCsv(customersCsv)
        assertEquals(2, parsedCustomers.size)
        assertEquals("Siti Aminah", parsedCustomers[0].name)
        assertEquals("081234567890", parsedCustomers[0].whatsapp)
        assertEquals("MD0001", parsedCustomers[0].memberNumber)
        assertEquals("Kp Hijrah RT 7 RW 4", parsedCustomers[0].address)

        val servicesCsv = """
            ID Layanan,Nama Layanan,Satuan,Harga,Status
            L001,Cuci + Setrika,KG,"Rp 7.000",Aktif
            L002,Bed Cover,PCS,25000,Nonaktif
        """.trimIndent()
        val parsedServices = GoogleSheetsSyncUtil.parseServicesCsv(servicesCsv)
        assertEquals(2, parsedServices.size)
        assertEquals("L001", parsedServices[0].serviceId)
        assertEquals("Cuci + Setrika", parsedServices[0].name)
        assertEquals("KG", parsedServices[0].unit)
        assertEquals(7000L, parsedServices[0].price)
        assertEquals(true, parsedServices[0].active)
        assertEquals("L002", parsedServices[1].serviceId)
        assertEquals(false, parsedServices[1].active)
    }

    @Test
    fun calculateOrderTotals_appliesDiscountDeliveryExpressBeforeSingleRounding() {
        val svc = DEFAULT_SERVICES.first() // Rp 7000/KG
        val items = listOf(CartLineItem("1", svc, 2.0)) // 14000
        // 14000 - 1500 + 5000 + 2800 = 20300 -> rounded down to 20000
        val (subtotal, total) = BusinessRules.calculateOrderTotals(
            items = items,
            discount = 1500L,
            deliveryFee = 5000L,
            expressFee = 2800L,
        )
        assertEquals(14000L, subtotal)
        assertEquals(20000L, total)

        // 14000 - 0 + 0 + 400 = 14400 -> rounded up to 15000
        val (_, totalUp) = BusinessRules.calculateOrderTotals(items, expressFee = 400L)
        assertEquals(15000L, totalUp)
    }

    @Test
    fun receivablesSummary_andDuplicateGuard_workAccurately() {
        val now = System.currentTimeMillis()
        val txUnpaid = LaundryTransaction(
            orderNumber = "MDL-261228-001",
            customerName = "Bu Sari",
            total = 50_000L,
            amountPaid = 20_000L,
            paymentStatus = PaymentStatus.BELUM_LUNAS.key,
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 2 * 60_000L)),
        )
        val txPaid = LaundryTransaction(
            orderNumber = "MDL-261228-002",
            customerName = "Pak Budi",
            total = 30_000L,
            amountPaid = 30_000L,
            paymentStatus = PaymentStatus.LUNAS.key,
            createdAt = com.google.firebase.Timestamp(java.util.Date(now - 30 * 60_000L)),
        )

        val (count, remaining) = BusinessRules.calculateReceivablesSummary(listOf(txUnpaid, txPaid))
        assertEquals(1, count)
        assertEquals(30_000L, remaining)

        // Within 10 min window
        val dup = BusinessRules.findPossibleDuplicateOrder(listOf(txUnpaid, txPaid), "bu sari", 50_000L, now)
        assertEquals("MDL-261228-001", dup?.orderNumber)

        // Older than 10 min window
        val noDup = BusinessRules.findPossibleDuplicateOrder(listOf(txUnpaid, txPaid), "Pak Budi", 30_000L, now)
        assertEquals(null, noDup)
    }

    @Test
    fun quickWaMessages_andSixSheetCsv_andThermalEscPos() {
        val identity = BusinessIdentity()
        val tx = LaundryTransaction(
            transactionId = "tx1",
            orderNumber = "MDL-261228-005",
            transactionDate = "2026-12-28",
            transactionTime = "10:00",
            customerId = "c1",
            customerName = "Ibu Ani",
            customerWhatsapp = "08123456789",
            subtotal = 28_000L,
            total = 30_000L,
            amountPaid = 10_000L,
            paymentMethod = PaymentMethod.BELUM_BAYAR.key,
            paymentStatus = PaymentStatus.BELUM_LUNAS.key,
            deliveryDate = "2026-12-30",
            pieceCount = 12L,
            notes = "Pisah baju putih",
            expressFee = 2_000L,
        )
        val detail = TransactionDetail(
            detailId = "d1",
            transactionId = "tx1",
            serviceId = "L001",
            serviceName = "Cuci+Setrika Reguler",
            quantity = 4.0,
            unit = "KG",
            unitPrice = 7_000L,
            subtotal = 28_000L,
        )

        val readyMsg = BusinessRules.buildReadyForPickupWaMessage(identity, tx)
        assertTrue(readyMsg.contains("selesai", ignoreCase = true))
        assertTrue(readyMsg.contains("12 potong"))
        assertTrue(readyMsg.contains("Rp 20.000"))

        val reminderMsg = BusinessRules.buildPaymentReminderWaMessage(identity, tx)
        assertTrue(reminderMsg.contains("Sudah dibayar (DP): Rp 10.000"))
        assertTrue(reminderMsg.contains("Rp 20.000"))

        val csvMap = com.example.util.ReceiptAndExportUtil.buildSixSheetCsvMap(
            identity = identity,
            customers = listOf(Customer(customerId = "c1", name = "Ibu Ani", whatsapp = "08123456789", memberNumber = "MD001", address = "RT 7")),
            services = DEFAULT_SERVICES.take(1),
            transactions = listOf(tx),
            details = listOf(detail),
            expenses = listOf(Expense(expenseId = "e1", date = "2026-12-28", itemName = "Deterjen", quantity = 1.0, unit = "PCS", totalPrice = 25000L, category = "Deterjen")),
        )
        assertEquals(6, csvMap.size)
        assertTrue(csvMap["Pelanggan.csv"]!!.startsWith("ID Pelanggan,Nama Pelanggan,Nomor WA,Nomor Member,Alamat,Tanggal Daftar"))
        assertTrue(csvMap["Layanan.csv"]!!.startsWith("ID Layanan,Nama Layanan,Satuan,Harga,Status"))
        assertTrue(csvMap["Transaksi.csv"]!!.startsWith("ID Transaksi,Nomor Order,Tanggal,Jam,ID Pelanggan,Nama Pelanggan,Total,Harga Dibayar,Metode Pembayaran,Status"))
        assertTrue(csvMap["Detail_Transaksi.csv"]!!.startsWith("ID Detail,ID Transaksi,ID Layanan,Nama Layanan,Jumlah,Satuan,Harga Satuan,Subtotal"))
        assertTrue(csvMap["Pengeluaran.csv"]!!.startsWith("ID Pengeluaran,Tanggal,Nama Barang,Jumlah,Satuan,Total Harga"))
        assertTrue(csvMap["PETUNJUK.csv"]!!.startsWith("KETERANGAN,ISI"))

        val thermal = com.example.util.ThermalPrinterUtil.buildEscPosReceipt(
            identity = identity,
            receiptSettings = ReceiptSettings(),
            tx = tx,
            details = listOf(detail),
            paperWidthMm = 58,
        )
        assertTrue(thermal.contains("MDL-261228-005"))
        assertTrue(thermal.contains("Pisah baju putih"))
        assertTrue(thermal.contains("Express"))
        assertTrue(thermal.contains("Sisa"))
    }
}
