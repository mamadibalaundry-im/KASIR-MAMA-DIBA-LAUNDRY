package com.example

import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.LaundryTransaction
import com.example.data.PaymentStatus
import com.example.data.ReminderCategory
import com.example.data.TransactionDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DueDateAndWhatsAppTest {

    private val identity = BusinessIdentity()

    private fun sampleTx(
        id: String = "tx_1",
        orderNumber: String = "MDL-261229-001",
        date: String = "2026-12-29",
        time: String = "19:00",
        completed: Boolean = false,
        notes: String = "",
        expressFee: Long = 0L,
        paymentStatus: String = PaymentStatus.LUNAS.key,
    ) = LaundryTransaction(
        transactionId = id,
        orderNumber = orderNumber,
        transactionDate = date,
        transactionTime = time,
        customerName = "Budi Santoso",
        customerWhatsapp = "081234567890",
        total = 25_000L,
        amountPaid = if (paymentStatus == PaymentStatus.LUNAS.key) 25_000L else 0L,
        paymentStatus = paymentStatus,
        completed = completed,
        notes = notes,
        expressFee = expressFee,
    )

    private fun expressDetail(txId: String) = TransactionDetail(
        detailId = "${txId}_d1",
        transactionId = txId,
        serviceId = "L003",
        serviceName = "Cuci+Setrika Express",
        quantity = 2.0,
        unit = "KG",
        unitPrice = 10_000L,
        subtotal = 20_000L,
    )

    private fun regulerDetail(txId: String) = TransactionDetail(
        detailId = "${txId}_d1",
        transactionId = txId,
        serviceId = "L001",
        serviceName = "Cuci+Setrika Reguler",
        quantity = 3.0,
        unit = "KG",
        unitPrice = 7_000L,
        subtotal = 21_000L,
    )

    @Test
    fun reguler72Hours_rollsOverMonthAndYearAccurately() {
        val tx = sampleTx(date = "2026-12-29", time = "19:00")
        val now = BusinessRules.parseOrderDateTimeMillis("2026-12-30", "10:00")
        val info = BusinessRules.calculateDueDateInfo(tx, listOf(regulerDetail(tx.transactionId)), now)

        assertEquals(BusinessRules.ServiceSpeed.REGULER, info.speed)
        assertEquals(72, info.maxHours)
        assertEquals("2027-01-01", info.dueDateStr)
        assertEquals("19:00", info.dueTimeStr)
        assertFalse(info.isOverdue)
        assertFalse(info.isDueToday)
    }

    @Test
    fun express24Hours_calculatesExactNextDayTime() {
        val tx = sampleTx(date = "2026-12-29", time = "19:00")
        val now = BusinessRules.parseOrderDateTimeMillis("2026-12-30", "10:00")
        val info = BusinessRules.calculateDueDateInfo(tx, listOf(expressDetail(tx.transactionId)), now)

        assertEquals(BusinessRules.ServiceSpeed.EXPRESS, info.speed)
        assertEquals(24, info.maxHours)
        assertEquals("2026-12-30", info.dueDateStr)
        assertEquals("19:00", info.dueTimeStr)
        assertFalse(info.isOverdue)
        assertTrue(info.isDueToday)
        assertTrue(info.remainingLabel.contains("Sisa"))
    }

    @Test
    fun regulerMorningAndNoon_preserveExactHourAcrossYearRollover() {
        val morning = sampleTx(id = "m", date = "2026-12-29", time = "07:00")
        val noon = sampleTx(id = "n", date = "2026-12-29", time = "12:00")
        val now = BusinessRules.parseOrderDateTimeMillis("2026-12-29", "13:00")

        val mInfo = BusinessRules.calculateDueDateInfo(morning, listOf(regulerDetail("m")), now)
        val nInfo = BusinessRules.calculateDueDateInfo(noon, listOf(regulerDetail("n")), now)

        assertEquals("2027-01-01", mInfo.dueDateStr)
        assertEquals("07:00", mInfo.dueTimeStr)
        assertEquals("2027-01-01", nInfo.dueDateStr)
        assertEquals("12:00", nInfo.dueTimeStr)
    }

    @Test
    fun exactMinuteBoundary_triggersOverdueOnlyAfterDueTime() {
        val tx = sampleTx(date = "2026-12-29", time = "19:00")
        val exactDue = BusinessRules.parseOrderDateTimeMillis("2027-01-01", "19:00")
        val oneMinLate = BusinessRules.parseOrderDateTimeMillis("2027-01-01", "19:01")

        val atDue = BusinessRules.calculateDueDateInfo(tx, listOf(regulerDetail(tx.transactionId)), exactDue)
        val afterDue = BusinessRules.calculateDueDateInfo(tx, listOf(regulerDetail(tx.transactionId)), oneMinLate)

        assertFalse(atDue.isOverdue)
        assertTrue(atDue.isDueToday)
        assertTrue(afterDue.isOverdue)
        assertFalse(afterDue.isDueToday)
        assertTrue(afterDue.remainingLabel.startsWith("Terlambat"))
    }

    @Test
    fun categorizeReminders_placesOrdersIntoAllFourGroupsAndHidesCompleted() {
        val now = BusinessRules.parseOrderDateTimeMillis("2026-12-30", "12:00")
        val today = "2026-12-30"

        val lateTx = sampleTx(id = "late", date = "2026-12-29", time = "10:00", expressFee = 5_000L) // due 2026-12-30 10:00 -> late
        val dueTodayTx = sampleTx(id = "today", date = "2026-12-29", time = "19:00") // express via detail -> due 2026-12-30 19:00
        val processTx = sampleTx(id = "proc", date = "2026-12-29", time = "12:00") // reg -> due 2027-01-01 12:00
        val newTx = sampleTx(id = "new", date = "2026-12-30", time = "11:00") // reg today, not started -> BARU_MASUK
        val startedTodayTx = sampleTx(id = "started", date = "2026-12-30", time = "09:00", notes = "Pisah putih [MULAI PROSES]")
        val doneTx = sampleTx(id = "done", date = "2026-12-28", time = "08:00", completed = true)

        val details = mapOf(
            "today" to listOf(expressDetail("today")),
            "proc" to listOf(regulerDetail("proc")),
            "new" to listOf(regulerDetail("new")),
            "started" to listOf(regulerDetail("started")),
        )

        val grouped = BusinessRules.categorizeReminders(
            transactions = listOf(lateTx, dueTodayTx, processTx, newTx, startedTodayTx, doneTx),
            detailsByTx = details,
            today = today,
            nowMillis = now,
        )

        assertEquals(listOf("late"), grouped[ReminderCategory.TERLAMBAT]?.map { it.transactionId })
        assertEquals(listOf("today"), grouped[ReminderCategory.HARI_INI_KIRIM]?.map { it.transactionId })
        assertEquals(listOf("proc", "started"), grouped[ReminderCategory.HARUS_DIPROSES]?.map { it.transactionId })
        assertEquals(listOf("new"), grouped[ReminderCategory.BARU_MASUK]?.map { it.transactionId })
    }

    @Test
    fun whatsappTemplates_containRequiredKeyPoints() {
        val tx = sampleTx(orderNumber = "MDL-261229-007")
        val pickupMsg = BusinessRules.buildReadyForPickupWaMessage(identity, tx)
        val deliveryMsg = BusinessRules.buildReadyForDeliveryWaMessage(identity, tx)

        assertTrue(pickupMsg.contains("Budi Santoso"))
        assertTrue(pickupMsg.contains("MDL-261229-007"))
        assertTrue(pickupMsg.contains("selesai", ignoreCase = true))
        assertTrue(pickupMsg.contains("siap diambil", ignoreCase = true))
        assertTrue(pickupMsg.contains(identity.name))

        assertTrue(deliveryMsg.contains("Budi Santoso"))
        assertTrue(deliveryMsg.contains("MDL-261229-007"))
        assertTrue(deliveryMsg.contains("siap diantar", ignoreCase = true))
        assertTrue(deliveryMsg.contains("ada orang di rumah", ignoreCase = true))
        assertTrue(deliveryMsg.contains("jam berapa", ignoreCase = true))
    }

    @Test
    fun handoverNotes_syncTagAndCleanDisplayNotesForReceipt() {
        val updated = BusinessRules.appendHandoverNote("Pisah baju putih", BusinessRules.HandoverMethod.DIANTAR)
        val tag = BusinessRules.extractHandoverTag(updated)

        assertTrue(tag != null && tag.startsWith("SUDAH DIANTAR"))
        assertEquals("Pisah baju putih", BusinessRules.cleanDisplayNotes(updated))
        assertNull(BusinessRules.extractHandoverTag("Catatan biasa"))
    }
}
