package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessRequest
import com.example.data.ActiveDevice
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
import com.example.data.PinConfig
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import com.example.data.friendlyErrorMessage
import com.example.util.AppLocalPrefs
import com.example.util.BackupStatusSnapshot
import com.example.util.BackupStatusStore
import com.example.util.DeviceInfoUtil
import com.example.util.GoogleSheetsApiUtil
import com.example.util.GoogleSheetsSyncUtil
import com.example.util.PinLockUtil
import com.example.util.ReceiptAndExportUtil
import com.example.util.ReceiptMasterConfig
import com.example.util.SheetsAuthExpiredException
import com.example.util.SoundEffectUtil
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

    private val _easterEggEnabled = MutableStateFlow(AppLocalPrefs.isEasterEggEnabled(context))
    val easterEggEnabled: StateFlow<Boolean> = _easterEggEnabled.asStateFlow()

    private val _receiptMasterConfig = MutableStateFlow(AppLocalPrefs.getReceiptMasterConfig(context))
    val receiptMasterConfig: StateFlow<ReceiptMasterConfig> = _receiptMasterConfig.asStateFlow()

    val currentDeviceId: String = DeviceInfoUtil.getDeviceId(context)
    val isOwner: Boolean = repository.isCurrentUserOwner()

    private val _pinEnabled = MutableStateFlow(PinLockUtil.isPinEnabled(context))
    val pinEnabled: StateFlow<Boolean> = _pinEnabled.asStateFlow()

    private var hasMigratedLocalPinToCloud = false

    // Live Google Sheets OAuth session (token kept in memory only, never persisted plaintext)
    private var sheetsAccessToken: String? = null
    private var autoBackupJob: Job? = null
    private var isAutoSyncRunning = false
    private var lastSilentAutoAttemptMs = 0L
    private var hasPushedSheetsThisSession = false

    @Volatile private var hasLoadedCustomers = false
    @Volatile private var hasLoadedServices = false
    @Volatile private var hasLoadedTransactions = false
    @Volatile private var hasLoadedDetails = false
    @Volatile private var hasLoadedExpenses = false

    private val _sheetsConnected = MutableStateFlow(false)
    val sheetsConnected: StateFlow<Boolean> = _sheetsConnected.asStateFlow()

    private val _isSyncingSheets = MutableStateFlow(false)
    val isSyncingSheets: StateFlow<Boolean> = _isSyncingSheets.asStateFlow()

    private val _sheetsStatusMessage = MutableStateFlow<String?>(null)
    val sheetsStatusMessage: StateFlow<String?> = _sheetsStatusMessage.asStateFlow()

    private val _backupStatus = MutableStateFlow(BackupStatusStore.read(context))
    val backupStatus: StateFlow<BackupStatusSnapshot> = _backupStatus.asStateFlow()

    init {
        if (_backupStatus.value.dailyDriveBackupEnabled) {
            BackupStatusStore.scheduleDaily02WibAlarm(context)
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        SoundEffectUtil.setSoundEnabled(context, enabled)
        _soundEffectsEnabled.value = enabled
        if (enabled) {
            SoundEffectUtil.playSettingsSaved(context, force = true)
        }
    }

    fun setEasterEggEnabled(enabled: Boolean) {
        AppLocalPrefs.setEasterEggEnabled(context, enabled)
        _easterEggEnabled.value = enabled
        SoundEffectUtil.playSettingsSaved(context)
        _snackbarMessage.tryEmit(
            if (enabled) "Easter Egg & animasi hewan diaktifkan."
            else "Easter Egg & animasi hewan dimatikan."
        )
    }

    fun saveReceiptMasterConfig(config: ReceiptMasterConfig) {
        AppLocalPrefs.saveReceiptMasterConfig(context, config)
        _receiptMasterConfig.value = AppLocalPrefs.getReceiptMasterConfig(context)
        SoundEffectUtil.playSettingsSaved(context)
        _snackbarMessage.tryEmit("Master Nota berhasil disimpan.")
    }

    val customers: StateFlow<List<Customer>> = repository.observeCustomers()
        .map { list ->
            hasLoadedCustomers = true
            list
        }
        .onEachSync()
        .safeState(emptyList())

    val services: StateFlow<List<LaundryService>> = repository.observeServices()
        .map { list ->
            hasLoadedServices = true
            list
        }
        .onEachSync()
        .safeState(emptyList())

    val transactions: StateFlow<List<LaundryTransaction>> = repository.observeTransactionsWithSync()
        .map { (list, pending) ->
            hasLoadedTransactions = true
            _pendingWritesCount.value = pending
            if (_isOnline.value && pending == 0) {
                _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
            }
            list
        }
        .safeState(emptyList())

    val transactionDetails: StateFlow<List<TransactionDetail>> = repository.observeTransactionDetails()
        .map { list ->
            hasLoadedDetails = true
            list
        }
        .onEachSync()
        .safeState(emptyList())

    val expenses: StateFlow<List<Expense>> = repository.observeExpenses()
        .map { list ->
            hasLoadedExpenses = true
            list
        }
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

    val activeDevices: StateFlow<List<ActiveDevice>> = repository.observeActiveDevices()
        .safeState(emptyList())

    val allowedEmails: StateFlow<List<String>> = repository.observeAccessControl()
        .safeState(emptyList())

    private val _pendingAccessRequests = MutableStateFlow<List<AccessRequest>>(emptyList())
    val pendingAccessRequests: StateFlow<List<AccessRequest>> = _pendingAccessRequests.asStateFlow()

    private val _activeApprovalPrompt = MutableStateFlow<AccessRequest?>(null)
    val activeApprovalPrompt: StateFlow<AccessRequest?> = _activeApprovalPrompt.asStateFlow()

    private val notifiedRequestIds = mutableSetOf<String>()
    private val dismissedPromptIds = mutableSetOf<String>()

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasOnline = _isOnline.value
            val online = checkCurrentConnectivity(context)
            _isOnline.value = online
            if (online && _pendingWritesCount.value == 0) {
                _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
            }
            if (!wasOnline && online) {
                trySilentAutoSync("network", forceSheetsPush = true)
            }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val wasOnline = _isOnline.value
            val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            _isOnline.value = online
            if (online && _pendingWritesCount.value == 0) {
                _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
            }
            if (!wasOnline && online) {
                trySilentAutoSync("network", forceSheetsPush = true)
            }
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
            heartbeatCurrentDevice()
            trySilentAutoSync("init")
        }

        viewModelScope.launch {
            repository.observePinConfig()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { remotePin: PinConfig? ->
                    if (remotePin == null) {
                        // Migrate existing on-device PIN to cloud once so new phones inherit it automatically
                        if (!hasMigratedLocalPinToCloud && PinLockUtil.isPinEnabled(context)) {
                            hasMigratedLocalPinToCloud = true
                            val (enabled, salt, hash) = PinLockUtil.getCurrentPinHashPair(context)
                            repository.savePinConfig(enabled, salt, hash)
                        }
                    } else {
                        hasMigratedLocalPinToCloud = true
                        PinLockUtil.applySyncedPin(context, remotePin.enabled, remotePin.salt, remotePin.hash)
                        _pinEnabled.value = PinLockUtil.isPinEnabled(context)
                    }
                }
        }

        if (isOwner) {
            viewModelScope.launch {
                repository.observePendingAccessRequests()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                    }
                    .collect { requests ->
                        _pendingAccessRequests.value = requests
                        val activeUids = requests.map { it.uid }.toSet()
                        dismissedPromptIds.retainAll(activeUids)
                        notifiedRequestIds.retainAll(activeUids)

                        var hasNew = false
                        requests.forEach { req ->
                            if (notifiedRequestIds.add(req.uid)) {
                                hasNew = true
                                ReceiptAndExportUtil.showCashierNotification(
                                    context,
                                    ("access_req_${req.uid}").hashCode(),
                                    "Permintaan Login Baru",
                                    "${req.email} (${req.deviceModel}) meminta izin masuk. Buka aplikasi untuk ACC atau Tolak."
                                )
                            }
                        }
                        if (hasNew) {
                            SoundEffectUtil.playSettingsSaved(context)
                        }
                        _activeApprovalPrompt.value = requests.firstOrNull { it.uid !in dismissedPromptIds }
                    }
            }
        }
    }

    fun heartbeatCurrentDevice() {
        viewModelScope.launch {
            repository.registerOrHeartbeatDevice(
                deviceId = currentDeviceId,
                fallbackLabel = DeviceInfoUtil.getDefaultLabel(context),
                model = DeviceInfoUtil.getDeviceModel(),
                androidVersion = DeviceInfoUtil.getAndroidVersion(),
                appVersion = DeviceInfoUtil.getAppVersion(),
            )
        }
    }

    fun renameActiveDevice(deviceId: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) {
            _snackbarMessage.tryEmit("Nama perangkat tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            if (deviceId == currentDeviceId) {
                DeviceInfoUtil.saveLocalLabel(context, clean)
            }
            repository.renameDevice(deviceId, clean)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Nama perangkat disimpan: $clean")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Gagal mengubah nama perangkat.")
                }
            _isSaving.value = false
        }
    }

    fun removeActiveDevice(device: ActiveDevice) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.removeDevice(device.deviceId)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Perangkat ${device.label} dihapus dari daftar.")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Gagal menghapus perangkat.")
                }
            _isSaving.value = false
        }
    }

    fun addAllowedEmail(rawEmail: String) {
        val clean = rawEmail.trim().lowercase()
        if (clean.isEmpty() || !clean.contains("@") || !clean.contains(".") || clean.contains(" ")) {
            _snackbarMessage.tryEmit("Format email belum valid (contoh: nama@gmail.com).")
            return
        }
        if (clean == com.example.data.AUTHORIZED_EMAIL.lowercase()) {
            _snackbarMessage.tryEmit("Email pemilik sudah otomatis diizinkan.")
            return
        }
        val current = allowedEmails.value
        if (clean in current) {
            _snackbarMessage.tryEmit("Email $clean sudah ada di daftar.")
            return
        }
        if (current.size >= 20) {
            _snackbarMessage.tryEmit("Maksimal 20 email tambahan yang bisa diizinkan.")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveAllowedEmails(current + clean)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Email $clean diizinkan masuk ke kasir!")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Gagal menyimpan email yang diizinkan.")
                }
            _isSaving.value = false
        }
    }

    fun removeAllowedEmail(email: String) {
        val target = email.trim().lowercase()
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveAllowedEmails(allowedEmails.value.filterNot { it.equals(target, ignoreCase = true) })
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Akses email $target dicabut.")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Gagal menghapus email.")
                }
            _isSaving.value = false
        }
    }

    fun dismissApprovalPrompt() {
        _activeApprovalPrompt.value?.let { req ->
            dismissedPromptIds.add(req.uid)
        }
        _activeApprovalPrompt.value = _pendingAccessRequests.value.firstOrNull { it.uid !in dismissedPromptIds }
    }

    fun approveAccessRequest(request: AccessRequest) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.approveAccessRequest(request, allowedEmails.value)
                .onSuccess {
                    dismissedPromptIds.remove(request.uid)
                    notifiedRequestIds.remove(request.uid)
                    SoundEffectUtil.playOrderCompleted(context)
                    _snackbarMessage.tryEmit("ACC berhasil! ${request.email} sekarang boleh masuk.")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Gagal menyetujui izin akses.")
                }
            _isSaving.value = false
        }
    }

    fun rejectAccessRequest(request: AccessRequest) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.rejectAccessRequest(request)
                .onSuccess {
                    dismissedPromptIds.remove(request.uid)
                    notifiedRequestIds.remove(request.uid)
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Permintaan dari ${request.email} ditolak.")
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Gagal menolak permintaan akses.")
                }
            _isSaving.value = false
        }
    }

    fun saveAndSyncPin(newPin: String) {
        if (!PinLockUtil.savePin(context, newPin)) {
            _snackbarMessage.tryEmit("Format PIN harus 4 angka.")
            return
        }
        _pinEnabled.value = true
        SoundEffectUtil.playSettingsSaved(context)
        val (_, salt, hash) = PinLockUtil.getCurrentPinHashPair(context)
        viewModelScope.launch {
            repository.savePinConfig(enabled = true, salt = salt, hash = hash)
                .onSuccess {
                    _snackbarMessage.tryEmit("PIN kasir tersimpan & otomatis tersinkron ke semua HP!")
                }
                .onFailure {
                    _snackbarMessage.tryEmit("PIN aktif di HP ini (sinkron cloud tertunda sampai online).")
                }
        }
    }

    fun disableAndSyncPin() {
        PinLockUtil.disablePin(context)
        _pinEnabled.value = false
        SoundEffectUtil.playSettingsSaved(context)
        viewModelScope.launch {
            repository.savePinConfig(enabled = false, salt = "", hash = "")
                .onSuccess {
                    _snackbarMessage.tryEmit("Kunci PIN dinonaktifkan di semua HP.")
                }
                .onFailure {
                    _snackbarMessage.tryEmit("Kunci PIN dinonaktifkan di HP ini.")
                }
        }
    }

    fun onAppResumed() {
        _isOnline.value = checkCurrentConnectivity(context)
        _backupStatus.value = BackupStatusStore.read(context)
        if (_backupStatus.value.dailyDriveBackupEnabled) {
            BackupStatusStore.scheduleDaily02WibAlarm(context)
        }
        heartbeatCurrentDevice()
        trySilentAutoSync("resume")
    }

    /**
     * Runs completely silent background automation after 1-time Google consent:
     * 1. Silently refreshes OAuth token (no popup ever).
     * 2. Syncs Google Sheets if URL is set and needed.
     * 3. Automatically runs >90-day archive once per day right after Sheets backup succeeds.
     * 4. Automatically uploads today's JSON backup to Google Drive if not yet backed up today
     *    (guarantees daily backup even if Redmi 9C/MIUI delays the 02:00 WIB alarm).
     */
    fun trySilentAutoSync(reason: String, forceSheetsPush: Boolean = false) {
        if (!_isOnline.value || isAutoSyncRunning) return
        val now = System.currentTimeMillis()
        if (!forceSheetsPush && (now - lastSilentAutoAttemptMs) < 20_000L) return
        lastSilentAutoAttemptMs = now

        viewModelScope.launch {
            isAutoSyncRunning = true
            try {
                val token = sheetsAccessToken?.takeIf { it.isNotBlank() }
                    ?: GoogleSheetsApiUtil.requestSilentToken(context)
                if (token.isNullOrBlank()) {
                    _sheetsConnected.value = false
                    BackupStatusStore.setSheetsNeedsConsent(context, true)
                    _backupStatus.value = BackupStatusStore.read(context)
                    return@launch
                }

                sheetsAccessToken = token
                _sheetsConnected.value = true
                BackupStatusStore.setSheetsNeedsConsent(context, false)
                _backupStatus.value = BackupStatusStore.read(context)

                // Wait briefly for initial Firestore snapshots so we never push/backup empty pre-load state
                var waited = 0
                while (waited < 25 && !(hasLoadedCustomers && hasLoadedServices && hasLoadedTransactions && hasLoadedDetails && hasLoadedExpenses)) {
                    delay(200L)
                    waited++
                }
                if (!(hasLoadedCustomers && hasLoadedServices && hasLoadedTransactions && hasLoadedDetails && hasLoadedExpenses)) {
                    return@launch
                }

                val snap = BackupStatusStore.read(context)
                val today = BusinessRules.todayDateStr()
                val sheetId = GoogleSheetsApiUtil.extractSpreadsheetId(appSettings.value.googleSheetUrl.trim())
                val needArchiveCheck = snap.autoArchive90Enabled && snap.lastAutoArchiveDate != today
                val needSheetsPush = sheetId != null && (
                    forceSheetsPush ||
                        !hasPushedSheetsThisSession ||
                        !snap.lastSheetsSyncAt.startsWith(today) ||
                        needArchiveCheck
                    )

                if (needSheetsPush && sheetId != null) {
                    pushAllDataToGoogleSheetSuspend(token = token, sheetId = sheetId, silent = true)
                }

                val latestSnap = BackupStatusStore.read(context)
                if (latestSnap.dailyDriveBackupEnabled && latestSnap.lastDriveBackupDate != today) {
                    uploadBackupToGoogleDriveSuspend(token = token, silent = true)
                }
            } finally {
                isAutoSyncRunning = false
            }
        }
    }

    private fun <T> Flow<T>.onEachSync(): Flow<T> = map { value ->
        if (_isOnline.value && _pendingWritesCount.value == 0) {
            _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
        }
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
                    scheduleAutoSheetsBackup()
                    onSaved(saved)
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menyimpan pelanggan.") }
            _isSaving.value = false
        }
    }

    fun deleteCustomer(customer: Customer, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.deleteCustomer(customer.customerId)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Pelanggan ${customer.name} berhasil dihapus.")
                    scheduleAutoSheetsBackup()
                    onDeleted()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menghapus pelanggan.") }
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
        transactionDate: String? = null,
        scalePhotoUri: Uri? = null,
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
                transactionDateOverride = transactionDate,
            ).onSuccess { (tx, details) ->
                val persistedPhotoUri = scalePhotoUri?.let {
                    AppLocalPrefs.persistScalePhotoLocally(context, it, tx.transactionId)
                }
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
                // Auto-open WhatsApp with pre-filled receipt (+ optional scale photo) ONLY after Firestore save succeeds
                if (tx.customerWhatsapp.isNotBlank() && receiptSettings.value.textReceiptEnabled) {
                    val receiptText = BusinessRules.buildReceiptText(
                        identity = businessIdentity.value,
                        receiptSettings = receiptSettings.value,
                        tx = tx,
                        details = details,
                        masterConfig = _receiptMasterConfig.value,
                    )
                    ReceiptAndExportUtil.openWhatsAppReceiptWithOptionalPhoto(
                        context = context,
                        phoneRaw = tx.customerWhatsapp,
                        message = receiptText,
                        photoUri = persistedPhotoUri,
                    )
                }
                onSuccess(tx, details)
                scheduleAutoSheetsBackup()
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
                    scheduleAutoSheetsBackup()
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
                    scheduleAutoSheetsBackup()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal menandai pesanan selesai.") }
            _isSaving.value = false
        }
    }

    fun confirmOrderHandover(tx: LaundryTransaction, method: BusinessRules.HandoverMethod) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.confirmOrderHandover(tx, method)
                .onSuccess {
                    SoundEffectUtil.playOrderCompleted(context)
                    val label = if (method == BusinessRules.HandoverMethod.DIAMBIL) "SUDAH DIAMBIL" else "SUDAH DIANTAR"
                    _snackbarMessage.tryEmit("Pesanan ${tx.orderNumber} dikonfirmasi $label.")
                    scheduleAutoSheetsBackup()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal mengonfirmasi penyerahan pesanan.") }
            _isSaving.value = false
        }
    }

    fun markOrderInProgress(tx: LaundryTransaction) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.markOrderInProgress(tx)
                .onSuccess {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Pesanan ${tx.orderNumber} dipindahkan ke Harus Diproses.")
                    scheduleAutoSheetsBackup()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, "Gagal memperbarui status proses.") }
            _isSaving.value = false
        }
    }

    fun updateOrder(
        existingTx: LaundryTransaction,
        customerName: String,
        customerWhatsapp: String,
        updatedItems: List<TransactionDetail>,
        paymentMethod: PaymentMethod,
        transactionDate: String = existingTx.transactionDate,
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
                transactionDate = transactionDate,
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
                scheduleAutoSheetsBackup()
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
                    scheduleAutoSheetsBackup()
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
                    scheduleAutoSheetsBackup()
                    onSaved()
                }
                .onFailure { _uiError.value = friendlyErrorMessage(it, it.message ?: "Gagal menyimpan pengeluaran.") }
            _isSaving.value = false
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
                .onSuccess {
                    _snackbarMessage.tryEmit("Pengeluaran dihapus.")
                    scheduleAutoSheetsBackup()
                }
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
                    scheduleAutoSheetsBackup()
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
                    scheduleAutoSheetsBackup()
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
        val trimmed = url.trim()
        saveAppSettings(appSettings.value.copy(googleSheetUrl = trimmed))
        _snackbarMessage.tryEmit("Link Google Sheet disimpan — menyinkronkan otomatis...")
        if (GoogleSheetsApiUtil.extractSpreadsheetId(trimmed) != null) {
            trySilentAutoSync("url_saved", forceSheetsPush = true)
        }
    }

    fun onSheetsTokenReady(token: String, triggerBackup: Boolean = false) {
        sheetsAccessToken = token
        _sheetsConnected.value = true
        BackupStatusStore.setSheetsNeedsConsent(context, false)
        _backupStatus.value = BackupStatusStore.read(context)
        _sheetsStatusMessage.value = "Terhubung • Semua sinkron & backup berjalan otomatis."
        _snackbarMessage.tryEmit("Otomatisasi Google Sheets & Drive aktif!")
        if (triggerBackup && appSettings.value.googleSheetUrl.isNotBlank()) {
            pushAllDataToGoogleSheet(silent = false)
        } else {
            trySilentAutoSync("consent")
        }
    }

    fun onSheetsAuthError(message: String) {
        _sheetsConnected.value = false
        _sheetsStatusMessage.value = message
        _uiError.value = message
    }

    fun scheduleAutoSheetsBackup() {
        val url = appSettings.value.googleSheetUrl.trim()
        if (url.isBlank() || !_isOnline.value) return
        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            delay(3_000L)
            val sheetId = GoogleSheetsApiUtil.extractSpreadsheetId(appSettings.value.googleSheetUrl.trim())
                ?: return@launch
            val token = sheetsAccessToken?.takeIf { it.isNotBlank() }
                ?: GoogleSheetsApiUtil.requestSilentToken(context)
            if (token.isNullOrBlank()) {
                _sheetsConnected.value = false
                BackupStatusStore.setSheetsNeedsConsent(context, true)
                _backupStatus.value = BackupStatusStore.read(context)
                return@launch
            }
            sheetsAccessToken = token
            _sheetsConnected.value = true
            pushAllDataToGoogleSheetSuspend(token = token, sheetId = sheetId, silent = true)
        }
    }

    fun createMasterGoogleSheet(token: String) {
        sheetsAccessToken = token
        _sheetsConnected.value = true
        BackupStatusStore.setSheetsNeedsConsent(context, false)
        _backupStatus.value = BackupStatusStore.read(context)
        viewModelScope.launch {
            _isSyncingSheets.value = true
            _sheetsStatusMessage.value = "Membuat spreadsheet master 6 sheet..."
            GoogleSheetsApiUtil.createMasterSpreadsheet(token)
                .onSuccess { created ->
                    val updated = appSettings.value.copy(googleSheetUrl = created.spreadsheetUrl)
                    repository.saveAppSettings(updated)
                    _sheetsStatusMessage.value = "Spreadsheet master siap! Menyalin data..."
                    _snackbarMessage.tryEmit("Spreadsheet master 6 sheet berhasil dibuat!")
                    pushAllDataToGoogleSheet(urlOverride = created.spreadsheetUrl, silent = false)
                }
                .onFailure { err ->
                    handleSheetsFailure(err, "Gagal membuat spreadsheet master.")
                }
            _isSyncingSheets.value = false
        }
    }

    fun pushAllDataToGoogleSheet(urlOverride: String? = null, silent: Boolean = false) {
        val rawUrl = (urlOverride ?: appSettings.value.googleSheetUrl).trim()
        val sheetId = GoogleSheetsApiUtil.extractSpreadsheetId(rawUrl)
        if (sheetId == null) {
            if (!silent) _uiError.value = "Link Google Sheets tidak valid atau belum diisi."
            return
        }
        viewModelScope.launch {
            val token = sheetsAccessToken?.takeIf { it.isNotBlank() }
                ?: if (silent) GoogleSheetsApiUtil.requestSilentToken(context) else null
            if (token.isNullOrBlank()) {
                if (!silent) _uiError.value = "Hubungkan akun Google Sheets terlebih dahulu."
                return@launch
            }
            sheetsAccessToken = token
            _sheetsConnected.value = true
            pushAllDataToGoogleSheetSuspend(token = token, sheetId = sheetId, silent = silent)
        }
    }

    private suspend fun pushAllDataToGoogleSheetSuspend(
        token: String,
        sheetId: String,
        silent: Boolean,
    ) {
        _isSyncingSheets.value = true
        try {
            GoogleSheetsApiUtil.pushAllDataToSheet(
                accessToken = token,
                spreadsheetId = sheetId,
                identity = businessIdentity.value,
                customers = customers.value,
                services = services.value,
                transactions = transactions.value,
                details = transactionDetails.value,
                expenses = expenses.value,
            ).onSuccess { rowSummary ->
                val stamp = "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"
                hasPushedSheetsThisSession = true
                _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
                _sheetsStatusMessage.value = "Otomatis tersinkron • $stamp ($rowSummary)"
                BackupStatusStore.recordSheetsSuccess(context, stamp, rowSummary)
                _backupStatus.value = BackupStatusStore.read(context)
                repository.saveAppSettings(appSettings.value.copy(lastBackupAt = stamp))
                if (!silent) {
                    SoundEffectUtil.playSettingsSaved(context)
                    _snackbarMessage.tryEmit("Semua data berhasil di-backup ke Google Sheets ($rowSummary).")
                }
                maybeAutoArchiveAfterSheetsSuccess(stamp)
            }.onFailure { err ->
                BackupStatusStore.recordSheetsFailure(context, err.localizedMessage ?: "Gagal sinkron")
                _backupStatus.value = BackupStatusStore.read(context)
                handleSheetsFailure(err, "Gagal mengirim data ke Google Sheets.", silent = silent)
            }
        } finally {
            _isSyncingSheets.value = false
        }
    }

    /**
     * Runs once per day automatically right after a confirmed Google Sheets merge-backup succeeds.
     * Deletes ONLY completed + fully paid transactions and expenses strictly older than 90 days.
     */
    private suspend fun maybeAutoArchiveAfterSheetsSuccess(stamp: String) {
        val snap = BackupStatusStore.read(context)
        val today = BusinessRules.todayDateStr()
        if (!snap.autoArchive90Enabled || snap.lastAutoArchiveDate == today) return

        val cutoffDate = BusinessRules.addDaysToDate(today, -90)
        repository.archiveOlderThanDate(transactions.value, expenses.value, cutoffDate)
            .onSuccess { (txCount, expCount) ->
                if (txCount > 0 || expCount > 0) {
                    val summary = "$txCount transaksi & $expCount pengeluaran (< $cutoffDate) otomatis diarsipkan dari Firebase"
                    BackupStatusStore.recordFirebaseCleanup(context, stamp, summary)
                } else {
                    BackupStatusStore.recordAutoArchiveCheckDate(context, today)
                }
                _backupStatus.value = BackupStatusStore.read(context)
            }
            .onFailure {
                // Keep lastAutoArchiveDate unchanged so it safely retries next sync
            }
    }

    fun toggleDailyDriveBackup(enabled: Boolean) {
        BackupStatusStore.setDailyDriveBackupEnabled(context, enabled)
        _backupStatus.value = BackupStatusStore.read(context)
        _snackbarMessage.tryEmit(
            if (enabled) "Backup otomatis Google Drive 02:00 WIB diaktifkan."
            else "Backup otomatis harian Google Drive dimatikan."
        )
        if (enabled) {
            trySilentAutoSync("drive_toggle")
        }
    }

    fun toggleAutoArchive90(enabled: Boolean) {
        BackupStatusStore.setAutoArchive90Enabled(context, enabled)
        _backupStatus.value = BackupStatusStore.read(context)
        _snackbarMessage.tryEmit(
            if (enabled) "Arsip otomatis Firebase >90 hari (pasca-backup Sheets) diaktifkan."
            else "Arsip otomatis Firebase >90 hari dimatikan."
        )
    }

    fun uploadBackupToGoogleDrive(tokenOverride: String? = null, silent: Boolean = false) {
        val token = tokenOverride ?: sheetsAccessToken
        if (token.isNullOrBlank()) {
            if (!silent) _uiError.value = "Hubungkan akun Google terlebih dahulu untuk backup ke Drive."
            return
        }
        if (tokenOverride != null) {
            sheetsAccessToken = tokenOverride
            _sheetsConnected.value = true
        }
        viewModelScope.launch {
            uploadBackupToGoogleDriveSuspend(token = token, silent = silent)
        }
    }

    private suspend fun uploadBackupToGoogleDriveSuspend(token: String, silent: Boolean) {
        _isSyncingSheets.value = true
        if (!silent) _sheetsStatusMessage.value = "Mengunggah backup JSON ke Google Drive..."
        try {
            val fileName = "Backup_MamaDiba_${BusinessRules.todayDateStr()}.json"
            val json = ReceiptAndExportUtil.buildBackupJson(
                businessIdentity.value,
                receiptSettings.value,
                notificationSettings.value,
                fontSettings.value,
                appSettings.value,
                customers.value,
                services.value,
                transactions.value,
                transactionDetails.value,
                expenses.value,
            )
            GoogleSheetsApiUtil.uploadJsonBackupToDrive(token, fileName, json)
                .onSuccess { savedName ->
                    val stamp = "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"
                    BackupStatusStore.recordDriveBackupSuccess(context, stamp, savedName)
                    _backupStatus.value = BackupStatusStore.read(context)
                    _sheetsStatusMessage.value = "Backup otomatis Google Drive sukses • $stamp"
                    if (!silent) {
                        SoundEffectUtil.playSettingsSaved(context)
                        _snackbarMessage.tryEmit("Backup $savedName tersimpan di Google Drive!")
                    }
                }
                .onFailure { err ->
                    BackupStatusStore.recordDriveBackupFailure(context, err.localizedMessage ?: "Gagal upload")
                    _backupStatus.value = BackupStatusStore.read(context)
                    handleSheetsFailure(err, "Gagal mengunggah backup ke Google Drive.", silent = silent)
                }
        } finally {
            _isSyncingSheets.value = false
        }
    }

    /**
     * Safety-first 90-day cleanup:
     * 1. Runs permanent merge-backup to Google Sheets FIRST.
     * 2. Only if Sheets backup SUCCEEDS, deletes completed+paid transactions & expenses older than 90 days from Firestore.
     */
    fun archiveOldRecordsAfterSheetsBackup(tokenOverride: String? = null) {
        val token = tokenOverride ?: sheetsAccessToken
        if (token.isNullOrBlank()) {
            _uiError.value = "Hubungkan Google Sheets terlebih dahulu agar data >90 hari pasti ter-backup."
            return
        }
        val sheetId = GoogleSheetsApiUtil.extractSpreadsheetId(appSettings.value.googleSheetUrl.trim())
        if (sheetId == null) {
            _uiError.value = "Tautkan URL Google Sheets Master terlebih dahulu sebelum membersihkan data."
            return
        }
        if (tokenOverride != null) {
            sheetsAccessToken = tokenOverride
            _sheetsConnected.value = true
        }
        val cutoffDate = BusinessRules.addDaysToDate(BusinessRules.todayDateStr(), -90)
        viewModelScope.launch {
            _isSyncingSheets.value = true
            _sheetsStatusMessage.value = "Memverifikasi backup Google Sheets sebelum arsip >90 hari..."
            val pushResult = GoogleSheetsApiUtil.pushAllDataToSheet(
                accessToken = token,
                spreadsheetId = sheetId,
                identity = businessIdentity.value,
                customers = customers.value,
                services = services.value,
                transactions = transactions.value,
                details = transactionDetails.value,
                expenses = expenses.value,
            )
            pushResult.onSuccess { rowSummary ->
                val stamp = "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"
                BackupStatusStore.recordSheetsSuccess(context, stamp, rowSummary)
                repository.archiveOlderThanDate(transactions.value, expenses.value, cutoffDate)
                    .onSuccess { (txCount, expCount) ->
                        val summary = if (txCount == 0 && expCount == 0) {
                            "Tidak ada data selesai & lunas sebelum $cutoffDate"
                        } else {
                            "$txCount transaksi & $expCount pengeluaran (< $cutoffDate) dibersihkan dari Firebase"
                        }
                        BackupStatusStore.recordFirebaseCleanup(context, stamp, summary)
                        _backupStatus.value = BackupStatusStore.read(context)
                        _sheetsStatusMessage.value = "Arsip selesai: $summary"
                        SoundEffectUtil.playSettingsSaved(context)
                        _snackbarMessage.tryEmit("Backup aman! $summary.")
                    }
                    .onFailure { err ->
                        _backupStatus.value = BackupStatusStore.read(context)
                        _uiError.value = friendlyErrorMessage(err, "Backup Sheets sukses, namun pembersihan Firebase gagal.")
                    }
            }.onFailure { err ->
                BackupStatusStore.recordSheetsFailure(context, err.localizedMessage ?: "Gagal backup")
                _backupStatus.value = BackupStatusStore.read(context)
                handleSheetsFailure(err, "Pembersihan dibatalkan karena backup Google Sheets gagal.")
            }
            _isSyncingSheets.value = false
        }
    }

    fun pullAllDataFromGoogleSheet(urlOverride: String? = null) {
        val token = sheetsAccessToken
        if (token.isNullOrBlank()) {
            _uiError.value = "Hubungkan akun Google Sheets terlebih dahulu."
            return
        }
        val rawUrl = (urlOverride ?: appSettings.value.googleSheetUrl).trim()
        val sheetId = GoogleSheetsApiUtil.extractSpreadsheetId(rawUrl)
        if (sheetId == null) {
            _uiError.value = "Link Google Sheets tidak valid atau belum diisi."
            return
        }
        viewModelScope.launch {
            _isSyncingSheets.value = true
            _sheetsStatusMessage.value = "Menarik data lama dari Google Sheets..."
            GoogleSheetsApiUtil.pullAllDataFromSheet(token, sheetId)
                .mapCatching { snapshot ->
                    repository.importFullSnapshotFromSheet(
                        snapshot = snapshot,
                        existingCustomers = customers.value,
                        existingServices = services.value,
                        existingTransactions = transactions.value,
                        existingExpenses = expenses.value,
                    ).getOrThrow()
                }
                .onSuccess { summaryMsg ->
                    SoundEffectUtil.playSettingsSaved(context)
                    val stamp = "${BusinessRules.todayDateStr()} ${BusinessRules.currentTimeStr()} WIB"
                    _lastSyncTime.value = BusinessRules.currentSyncTimeStr()
                    _sheetsStatusMessage.value = summaryMsg
                    repository.saveAppSettings(appSettings.value.copy(lastBackupAt = stamp))
                    _snackbarMessage.tryEmit(summaryMsg)
                }
                .onFailure { err ->
                    handleSheetsFailure(err, "Gagal menarik data dari Google Sheets.")
                }
            _isSyncingSheets.value = false
        }
    }

    private fun handleSheetsFailure(err: Throwable, fallback: String, silent: Boolean = false) {
        if (err is SheetsAuthExpiredException) {
            sheetsAccessToken = null
            _sheetsConnected.value = false
            _sheetsStatusMessage.value = "Izin Google Sheets berakhir — ketuk Hubungkan ulang."
            if (!silent) _uiError.value = _sheetsStatusMessage.value
        } else {
            val msg = err.localizedMessage ?: fallback
            _sheetsStatusMessage.value = msg
            if (!silent) _uiError.value = msg
        }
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
                    scheduleAutoSheetsBackup()
                }
                .onFailure {
                    _uiError.value = friendlyErrorMessage(it, "Format backup JSON tidak valid atau gagal memulihkan data.")
                }
            _isSaving.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoBackupJob?.cancel()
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
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }
}
