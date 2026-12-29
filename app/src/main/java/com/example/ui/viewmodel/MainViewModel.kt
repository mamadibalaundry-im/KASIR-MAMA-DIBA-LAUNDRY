package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.CartLineItem
import com.example.data.Customer
import com.example.data.Expense
import com.example.data.FontSettings
import com.example.data.LaundryService
import com.example.data.LaundryTransaction
import com.example.data.MamaDibaRepository
import com.example.data.NotificationSettings
import com.example.data.PaymentMethod
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import com.example.data.friendlyErrorMessage
import com.example.util.GoogleSheetsSyncUtil
import com.example.util.ReceiptAndExportUtil
import com.example.util.SoundEffectUtil
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReceiptPreviewPayload(
    val transaction: LaundryTransaction,
    val details: List<TransactionDetail>,
)

class MainViewModel(
    private val repository: MamaDibaRepository,
    appContext: Context,
) : ViewModel() {
    private val context = appContext.applicationContext

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity(context))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _lastSyncTime = MutableStateFlow(BusinessRules.currentSyncTimeStr())
    val lastSyncTime: StateFlow<String> = _lastSyncTime.asStateFlow()

    private val _uiError = MutableStateFlow<String?>(null)
    val uiError: StateFlow<String?> = _uiError.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _pendingWritesCount = MutableStateFlow(0)
    val pendingWritesCount: StateFlow<Int> = _pendingWritesCount.asStateFlow()

    private val _activeReceipt = MutableStateFlow<ReceiptPreviewPayload?>(null)
    val activeReceipt: StateFlow<ReceiptPreviewPayload?> = _activeReceipt.asStateFlow()

    private val _soundEffectsEnabled = MutableStateFlow(SoundEffectUtil.isSoundEnabled(context))
    val soundEffectsEnabled: StateFlow<Boolean> = _soundEffectsEnabled.asStateFlow()

    fun setSoundEffectsEnabled(enabled: Boolean) {
        SoundEffectUtil.setSoundEnabled(context, enabled)
        _soundEffectsEnabled.value = enabled
        if (enabled) {
            SoundEffectUtil.playSettingsSaved(context, force = true)
        }
    }

    val customers: StateFlow<List<Customer>> = repository.observeCustomers()
        .onEachSync()
        .safeState(emptyList())

    val services: StateFlow<List<LaundryService>> = repository.observeServices()
        .onEachSync()
        .safeState(emptyList())

    val transactions: StateFlow<List<LaundryTransaction>> = repository.observeTransactionsWithSync()
        .map { (list, pending) ->
            _pendingWritesCount.value = pending
            _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
            list
        }
        .safeState(emptyList())

    val transactionDetails: StateFlow<List<TransactionDetail>> = repository.observeTransactionDetails()
        .onEachSync()
        .safeState(emptyList())

    val expenses: StateFlow<List<Expense>> = repository.observeExpenses()
        .onEachSync()
        .safeState(emptyList())

    val businessIdentity: StateFlow<BusinessIdentity> = repository.observeBusinessIdentity()
        .safeState(BusinessIdentity())

    val receiptSettings: StateFlow<ReceiptSettings> = repository.observeReceiptSettings()
        .safeState(ReceiptSettings())

    val notificationSettings: StateFlow<NotificationSettings> = repository.observeNotificationSettings()
        .safeState(NotificationSettings())

    val fontSettings: StateFlow<FontSettings> = repository.observeFontSettings()
        .safeState(FontSettings())

    val appSettings: StateFlow<AppSettings> = repository.observeAppSettings()
        .safeState(AppSettings())

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
            _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrentConnectivity(context)
        }
    }

    init {
        try {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(req, networkCallback)
        } catch (_: Exception) {
            // Fallback to initial connectivity snapshot
        }

        viewModelScope.launch {
            repository.ensureDefaultDataSeeded()
        }
    }

    private fun <T> Flow<T>.onEachSync(): Flow<T> = map { value ->
        _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
        value
    }

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> = this
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            _uiError.value = friendlyErrorMessage(root)
            emit(initial)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial,
        )

    fun clearError() {
        _uiError.value = null
    }

    fun manualRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            _isOnline.value = checkCurrentConnectivity(context)
            repository.forceServerRefresh()
                .onSuccess {
                    _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
                    _snackbarMessage.tryEmit("Data berhasil disinkronkan dari server.")
                }
                .onFailure {
                    _snackbarMessage.tryEmit("Gagal memuat ulang dari server — cek koneksi internet.")
                }
            _isRefreshing.value = false
        }
    }

    fun openReceipt(tx: LaundryTransaction) {
        val details = transactionDetails.value.filter { it.transactionId == tx.transactionId }
        _activeReceipt.value = ReceiptPreviewPayload(tx, details)
    }

    fun closeReceipt() {
        _activeReceipt.value = null
    }

    fun saveCustomer(
        name: String,
        whatsapp: String,
        address: String,
        existingCustomer: Customer? = null,
        onSaved: (Customer) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveCustomer(name, whatsapp, address, existingCustomer)
                .onSuccess { saved ->
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit(
                        if (existingCustomer == null) "Pelanggan ${saved.name} ditambahkan." else "Data pelanggan diperbarui."
                    )
                    onSaved(saved)
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menyimpan pelanggan.") }
            _isSaving.value = false
        }
    }

    fun createTransaction(
        selectedCustomer: Customer?,
        customerName: String,
        customerWhatsapp: String,
        customerAddress: String,
        lineItems: List<CartLineItem>,
        paymentMethod: PaymentMethod,
        deliveryDate: String,
        notes: String = "",
        pieceCount: Long = 0L,
        discount: Long = 0L,
        deliveryFee: Long = 0L,
        expressFee: Long = 0L,
        dpAmount: Long = 0L,
        onSuccess: (LaundryTransaction, List<TransactionDetail>) -> Unit = { _, _ -> },
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.createTransactionAtomic(
                selectedCustomer = selectedCustomer,
                customerNameInput = customerName,
                customerWhatsappInput = customerWhatsapp,
                customerAddressInput = customerAddress,
                lineItems = lineItems,
                paymentMethod = paymentMethod,
                deliveryDate = deliveryDate,
                notes = notes,
                pieceCount = pieceCount,
                discount = discount,
                deliveryFee = deliveryFee,
                expressFee = expressFee,
                dpAmount = dpAmount,
            ).onSuccess { (tx, details) ->
                _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
                _activeReceipt.value = ReceiptPreviewPayload(tx, details)
                _snackbarMessage.tryEmit("Order ${tx.orderNumber} tersimpan.")
                if (paymentMethod != PaymentMethod.BELUM_BAYAR) {
                    SoundEffectUtil.playPaymentIn(context)
                } else {
                    SoundEffectUtil.playOrderSaved(context)
                }

                val notif = notificationSettings.value
                if (notif.newOrder) {
                    ReceiptAndExportUtil.showCashierNotification(
                        context,
                        tx.orderNumber.hashCode(),
                        "Pesanan Baru Masuk",
                        "${tx.orderNumber} - ${tx.customerName} (${BusinessRules.formatRupiah(tx.total)})"
                    )
                }
                if (notif.paymentReceived && paymentMethod != PaymentMethod.BELUM_BAYAR) {
                    ReceiptAndExportUtil.showCashierNotification(
                        context,
                        tx.orderNumber.hashCode() + 1,
                        "Pembayaran Diterima",
                        "${tx.orderNumber} LUNAS via ${paymentMethod.label}"
                    )
                }
                // Auto-open WhatsApp with pre-filled receipt ONLY after Firestore save succeeds
                if (tx.customerWhatsapp.isNotBlank() && receiptSettings.value.textReceiptEnabled) {
                    val receiptText = BusinessRules.buildReceiptText(
                        identity = businessIdentity.value,
                        receiptSettings = receiptSettings.value,
                        tx = tx,
                        details = details,
                    )
                    ReceiptAndExportUtil.openWhatsAppReceipt(context, tx.customerWhatsapp, receiptText)
                }
                onSuccess(tx, details)
            }.onFailure {
                _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menyimpan transaksi.")
            }
            _isSaving.value = false
        }
    }

    fun updatePayment(tx: LaundryTransaction, method: PaymentMethod) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.updateTransactionPayment(tx, method)
                .onSuccess {
                    if (method != PaymentMethod.BELUM_BAYAR) {
                        SoundEffectUtil.playPaymentIn(context)
                    } else {
                        SoundEffectUtil.playSettingsSaved(context)
                    }
                    _snackbarMessage.tryEmit("Pembayaran ${tx.orderNumber} diperbarui ke ${method.label}.")
                    if (notificationSettings.value.paymentReceived && method != PaymentMethod.BELUM_BAYAR) {
                        ReceiptAndExportUtil.showCashierNotification(
                            context,
                            tx.orderNumber.hashCode() + 2,
                            "Pembayaran Diterima",
                            "${tx.orderNumber} diperbarui: ${method.label} (${BusinessRules.formatRupiah(tx.total)})"
                        )
                    }
                    // Refresh preview if open
                    val current = _activeReceipt.value
                    if (current?.transaction?.transactionId == tx.transactionId) {
                        val status = if (method == PaymentMethod.BELUM_BAYAR) "BELUM_LUNAS" else "LUNAS"
                        val paid = if (status == "LUNAS") tx.total else 0L
                        _activeReceipt.value = current.copy(
                            transaction = current.transaction.copy(
                                paymentMethod = method.key,
                                paymentStatus = status,
                                amountPaid = paid,
                            )
                        )
                    }
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal memperbarui pembayaran.") }
            _isSaving.value = false
        }
    }

    fun markTransactionCompleted(tx: LaundryTransaction) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.markTransactionCompleted(tx, true)
                .onSuccess {
                    SoundEffectUtil.playOrderCompleted(context)
                    _snackbarMessage.tryEmit("Pesanan ${tx.orderNumber} ditandai selesai.")
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menandai pesanan selesai.") }
            _isSaving.value = false
        }
    }

    fun updateOrder(
        existingTx: LaundryTransaction,
        customerName: String,
        customerWhatsapp: String,
        updatedItems: List<TransactionDetail>,
        paymentMethod: PaymentMethod,
        deliveryDate: String = existingTx.deliveryDate,
        notes: String = existingTx.notes,
        pieceCount: Long = existingTx.pieceCount,
        discount: Long = existingTx.discount,
        deliveryFee: Long = existingTx.deliveryFee,
        expressFee: Long = existingTx.expressFee,
        dpAmount: Long = existingTx.amountPaid,
        onSaved: (LaundryTransaction, List<TransactionDetail>) -> Unit = { _, _ -> },
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.updateOrderDetails(
                existingTx = existingTx,
                customerName = customerName,
                customerWhatsapp = customerWhatsapp,
                updatedItems = updatedItems,
                paymentMethod = paymentMethod,
                deliveryDate = deliveryDate,
                notes = notes,
                pieceCount = pieceCount,
                discount = discount,
                deliveryFee = deliveryFee,
                expressFee = expressFee,
                dpAmount = dpAmount,
            ).onSuccess { (updatedTx, updatedDetails) ->
                SoundEffectUtil.playOrderSaved(context)
                _snackbarMessage.tryEmit("Pesanan ${updatedTx.orderNumber} berhasil diperbarui.")
                if (_activeReceipt.value?.transaction?.transactionId == updatedTx.transactionId) {
                    _activeReceipt.value = ReceiptPreviewPayload(updatedTx, updatedDetails)
                }
                onSaved(updatedTx, updatedDetails)
            }.onFailure {
                _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal memperbarui pesanan.")
            }
            _isSaving.value = false
        }
    }

    fun deleteTransaction(tx: LaundryTransaction) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.deleteTransaction(tx.transactionId)
                .onSuccess {
                    _snackbarMessage.tryEmit("Transaksi ${tx.orderNumber} dihapus.")
                    if (_activeReceipt.value?.transaction?.transactionId == tx.transactionId) {
                        _activeReceipt.value = null
                    }
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menghapus transaksi.") }
            _isSaving.value = false
        }
    }

    fun saveExpense(
        date: String,
        itemName: String,
        quantity: Double,
        unit: String,
        totalPrice: Long,
        existingExpenseId: String? = null,
        category: String = "Lainnya",
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveExpense(date, itemName, quantity, unit, totalPrice, existingExpenseId, category)
                .onSuccess {
                    SoundEffectUtil.playExpenseSaved(context)
                    _snackbarMessage.tryEmit(
                        if (existingExpenseId == null) "Pengeluaran disimpan." else "Pengeluaran diperbarui."
                    )
                    if (existingExpenseId == null && notificationSettings.value.newExpense) {
                        ReceiptAndExportUtil.showCashierNotification(
                            context,
                            System.currentTimeMillis().toInt(),
                            "Pengeluaran Baru",
                            "$itemName - ${BusinessRules.formatRupiah(totalPrice)}"
                        )
                    }
                    onSaved()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menyimpan pengeluaran.") }
            _isSaving.value = false
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
                .onSuccess { _snackbarMessage.tryEmit("Pengeluaran dihapus.") }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menghapus pengeluaran.") }
        }
    }

    fun saveService(
        serviceId: String?,
        name: String,
        unit: String,
        price: Long,
        active: Boolean,
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveService(serviceId, name, unit, price, active)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Layanan \"$name\" berhasil disimpan.")
                    onSaved()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menyimpan layanan.") }
            _isSaving.value = false
        }
    }

    fun saveBusinessIdentity(identity: BusinessIdentity) {
        viewModelScope.launch {
            repository.saveBusinessIdentity(identity)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Identitas usaha diperbarui.")
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menyimpan identitas usaha.") }
        }
    }

    fun saveReceiptSettings(settings: ReceiptSettings) {
        viewModelScope.launch {
            repository.saveReceiptSettings(settings)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Pengaturan nota diperbarui.")
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menyimpan pengaturan nota.") }
        }
    }

    fun saveNotificationSettings(settings: NotificationSettings) {
        viewModelScope.launch {
            repository.saveNotificationSettings(settings)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Pengaturan notifikasi disimpan.")
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menyimpan notifikasi.") }
        }
    }

    fun saveFontSettings(settings: FontSettings) {
        viewModelScope.launch {
            repository.saveFontSettings(settings)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Ukuran font diterapkan ke seluruh aplikasi.")
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menyimpan ukuran font.") }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            repository.saveAppSettings(settings)
                .onSuccess { SoundEffectUtil.playSettingsSaved(context) }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menyimpan pengaturan aplikasi.") }
        }
    }

    fun markBackupTimestamp() {
        val stamp = "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"
        saveAppSettings(appSettings.value.copy(lastBackupAt = stamp))
    }

    fun saveGoogleSheetUrl(url: String) {
        saveAppSettings(appSettings.value.copy(googleSheetUrl = url.trim()))
        _snackbarMessage.tryEmit("Link Google Sheet disimpan.")
    }

    fun importCustomersFromGoogleSheet(url: String) {
        viewModelScope.launch {
            _isSaving.value = true
            GoogleSheetsSyncUtil.fetchCsv(url)
                .mapCatching { csv ->
                    val rows = GoogleSheetsSyncUtil.parseCustomersCsv(csv)
                    if (rows.isEmpty()) {
                        throw IllegalArgumentException("Tidak ditemukan kolom 'Nama' atau data pelanggan di Google Sheet tersebut.")
                    }
                    repository.importCustomersFromSheet(rows, customers.value).getOrThrow()
                }
                .onSuccess { count ->
                    _snackbarMessage.tryEmit("Berhasil sinkron $count pelanggan dari Google Sheet.")
                }
                .onFailure {
                    _uiError.value = it.message ?: "Gagal mengimpor pelanggan dari Google Sheet."
                }
            _isSaving.value = false
        }
    }

    fun importServicesFromGoogleSheet(url: String) {
        viewModelScope.launch {
            _isSaving.value = true
            GoogleSheetsSyncUtil.fetchCsv(url)
                .mapCatching { csv ->
                    val rows = GoogleSheetsSyncUtil.parseServicesCsv(csv)
                    if (rows.isEmpty()) {
                        throw IllegalArgumentException("Tidak ditemukan kolom 'Nama' & 'Harga' layanan di Google Sheet tersebut.")
                    }
                    repository.importServicesFromSheet(rows, services.value).getOrThrow()
                }
                .onSuccess { count ->
                    _snackbarMessage.tryEmit("Berhasil sinkron $count layanan dari Google Sheet.")
                }
                .onFailure {
                    _uiError.value = it.message ?: "Gagal mengimpor layanan dari Google Sheet."
                }
            _isSaving.value = false
        }
    }

    fun restoreBackupJson(jsonContent: String) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.restoreFromBackupJson(jsonContent)
                .onSuccess { count ->
                    _snackbarMessage.tryEmit("Pemulihan selesai: $count data disinkronkan.")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Format backup JSON tidak valid atau gagal memulihkan data.")
                }
            _isSaving.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    private fun checkCurrentConnectivity(ctx: Context): Boolean {
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }
}
