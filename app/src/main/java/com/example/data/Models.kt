package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val AUTHORIZED_EMAIL = "mamadibalaundry@gmail.com"

enum class PaymentMethod(val label: String, val key: String) {
    TUNAI("TUNAI", "TUNAI"),
    TRANSFER("TRANSFER", "TRANSFER"),
    QRIS("QRIS", "QRIS"),
    BELUM_BAYAR("BELUM BAYAR", "BELUM_BAYAR");

    companion object {
        fun fromKey(raw: String?): PaymentMethod =
            entries.firstOrNull { it.key == raw } ?: BELUM_BAYAR
    }
}

enum class PaymentStatus(val label: String, val key: String) {
    LUNAS("Lunas", "LUNAS"),
    BELUM_LUNAS("Belum Lunas", "BELUM_LUNAS");

    companion object {
        fun fromKey(raw: String?): PaymentStatus =
            entries.firstOrNull { it.key == raw } ?: BELUM_LUNAS
    }
}

enum class FontSizeOption(val label: String, val key: String, val scale: Float) {
    KECIL("Kecil", "KECIL", 0.88f),
    NORMAL("Normal", "NORMAL", 1.0f),
    BESAR("Besar", "BESAR", 1.12f),
    EKSTRA_BESAR("Ekstra Besar", "EKSTRA_BESAR", 1.24f);

    companion object {
        fun fromKey(raw: String?): FontSizeOption =
            entries.firstOrNull { it.key == raw } ?: NORMAL
    }
}

enum class DateFilterPeriod(val label: String) {
    HARI_INI("Hari Ini"),
    BULAN_INI("Bulan Ini"),
    SEMUA("Semua"),
    RENTANG("Rentang"),
}

enum class ReportPeriod(val label: String) {
    HARIAN("Harian"),
    BULANAN("Bulanan"),
    TAHUNAN("Tahunan"),
}

enum class HistoryPaymentFilter(val label: String) {
    SEMUA("Semua"),
    LUNAS("Lunas"),
    BELUM_LUNAS("Belum Lunas"),
}

enum class CustomerTier(val label: String) {
    KING("KING"),
    QUEEN("QUEEN"),
    PLATINUM("PLATINUM"),
    REGULAR(""),
}

enum class ReminderCategory(val label: String) {
    TERLAMBAT("Terlambat"),
    HARI_INI_KIRIM("Hari Ini Harus Dikirim"),
    HARUS_DIPROSES("Harus Diproses"),
    BARU_MASUK("Baru Masuk"),
}

@Keep
@IgnoreExtraProperties
data class Customer(
    val customerId: String = "",
    val name: String = "",
    val whatsapp: String = "",
    val memberNumber: String = "",
    val address: String = "",
    @ServerTimestamp val registeredAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LaundryService(
    val serviceId: String = "",
    val name: String = "",
    val unit: String = "KG",
    val price: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LaundryTransaction(
    val transactionId: String = "",
    val orderNumber: String = "",
    val transactionDate: String = "",
    val transactionTime: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerWhatsapp: String = "",
    val subtotal: Long = 0L,
    val total: Long = 0L,
    val amountPaid: Long = 0L,
    val paymentMethod: String = PaymentMethod.BELUM_BAYAR.key,
    val paymentStatus: String = PaymentStatus.BELUM_LUNAS.key,
    val deliveryDate: String = "",
    val completed: Boolean = false,
    val notes: String = "",
    val pieceCount: Long = 0L,
    val discount: Long = 0L,
    val deliveryFee: Long = 0L,
    val expressFee: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TransactionDetail(
    val detailId: String = "",
    val transactionId: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val quantity: Double = 0.0,
    val unit: String = "KG",
    val unitPrice: Long = 0L,
    val subtotal: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Expense(
    val expenseId: String = "",
    val date: String = "",
    val itemName: String = "",
    val quantity: Double = 0.0,
    val unit: String = "PCS",
    val totalPrice: Long = 0L,
    val category: String = "Lainnya",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BusinessIdentity(
    val settingKey: String = "businessIdentity",
    val name: String = "Mama Diba Laundry",
    val slogan: String = "Laundry Rumahan Rasa Bintang 5.",
    val email: String = "mamadibalaundry@gmail.com",
    val whatsapp: String = "08822-404-5550",
    val address: String = "Kp Hijrah Sawah Dalam RT 7 RW 4 No.117, Panunggangan Utara, Kec. Pinang.",
    val serviceArea: String = "Panunggangan Utara dan sekitarnya saja.",
    val operatingHours: String = "06.00–20.00 WIB",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReceiptSettings(
    val settingKey: String = "receiptSettings",
    val imageReceiptEnabled: Boolean = true,
    val textReceiptEnabled: Boolean = true,
    val footerMessage: String = "Terima kasih telah mempercayakan pakaian Anda di Mama Diba Laundry. Wangi, rapi, dan bersih rasa bintang 5!",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationSettings(
    val settingKey: String = "notificationSettings",
    val newOrder: Boolean = true,
    val toProcess: Boolean = true,
    val dueToday: Boolean = true,
    val late: Boolean = true,
    val paymentReceived: Boolean = true,
    val newExpense: Boolean = true,
    val dataSync: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FontSettings(
    val settingKey: String = "fontSettings",
    val fontSize: String = FontSizeOption.NORMAL.key,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    val settingKey: String = "appSettings",
    val defaultDeliveryDays: Long = 2L,
    val showChartByDefault: Boolean = false,
    val lastBackupAt: String = "",
    val googleSheetUrl: String = "",
    // 10 Optional Feature Toggles (all configurable in Pengaturan -> Fitur Tambahan)
    val enableOrderNotesAndPieces: Boolean = true,
    val enableQuickWaMessages: Boolean = true,
    val enableFullOrderEdit: Boolean = true,
    val enableReceivablesAndDp: Boolean = true,
    val enableDiscountDeliveryExpress: Boolean = true,
    val enableExpenseCategories: Boolean = true,
    val enableSyncIndicatorAndRefresh: Boolean = true,
    val enableSixSheetExport: Boolean = true,
    val enableThermalPrinter: Boolean = true,
    val enableDuplicateGuard: Boolean = true,
    val printerWidthMm: Long = 58L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PinConfig(
    val settingKey: String = "pinConfig",
    val enabled: Boolean = false,
    val salt: String = "",
    val hash: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AccessControlConfig(
    val settingKey: String = "accessControl",
    val allowedEmails: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActiveDevice(
    val deviceId: String = "",
    val label: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val appVersion: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AccessRequest(
    val uid: String = "",
    val email: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val requestedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CartLineItem(
    val localId: String,
    val service: LaundryService,
    val quantity: Double,
) {
    val lineSubtotal: Long
        get() = Math.round(quantity * service.price)
}

data class CustomerSummary(
    val customer: Customer,
    val transactionCount: Int,
    val totalPaid: Long,
    val totalSpent: Long,
    val tier: CustomerTier,
    val transactions: List<LaundryTransaction>,
)

data class FinancialSummary(
    val omzet: Long = 0L,
    val cashIn: Long = 0L,
    val expenses: Long = 0L,
    val profit: Long = 0L,
    val transactionCount: Int = 0,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0,
)

val EXPENSE_CATEGORIES: List<String> = listOf(
    "Deterjen",
    "Pewangi",
    "Gas",
    "Listrik",
    "Plastik",
    "Gaji",
    "Lainnya",
)

val DEFAULT_SERVICES: List<LaundryService> = listOf(
    LaundryService(serviceId = "L001", name = "Cuci+Setrika Reguler", unit = "KG", price = 7000L, active = true),
    LaundryService(serviceId = "L002", name = "Cuci+Lipat Reguler", unit = "KG", price = 5000L, active = true),
    LaundryService(serviceId = "L003", name = "Cuci+Setrika Express", unit = "KG", price = 10000L, active = true),
    LaundryService(serviceId = "L004", name = "Cuci+Lipat Express", unit = "KG", price = 8000L, active = true),
    LaundryService(serviceId = "L005", name = "Bed Cover", unit = "PCS", price = 25000L, active = true),
    LaundryService(serviceId = "L006", name = "Selimut", unit = "PCS", price = 10000L, active = true),
    LaundryService(serviceId = "L007", name = "Sprei", unit = "PCS", price = 10000L, active = true),
)
