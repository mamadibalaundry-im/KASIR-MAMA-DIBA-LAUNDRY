package com.example.ui

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AUTHORIZED_EMAIL
import com.example.data.FontSizeOption
import com.example.data.LaundryTransaction
import com.example.data.MamaDibaRepository
import com.example.data.signOutUser
import com.example.ui.components.EditOrderDialog
import com.example.ui.components.FloatingLaundryBubbles
import com.example.ui.components.LocalEasterEggEnabled
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.TransactionDetailDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionScreen
import com.example.ui.screens.UnauthorizedAccountScreen
import com.example.util.DeviceInfoUtil
import com.example.util.PinLockUtil
import kotlinx.coroutines.launch
import com.example.ui.theme.MamaDibaTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMist
import com.example.ui.theme.SkyPrimary
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MainDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    TRANSAKSI("Transaksi", Icons.Filled.AddShoppingCart, Icons.Outlined.AddShoppingCart),
    PENGELUARAN("Pengeluaran", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    RIWAYAT("Riwayat", Icons.Filled.History, Icons.Outlined.History),
    LAINNYA("Lainnya", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
    PELANGGAN("Pelanggan", Icons.Filled.People, Icons.Outlined.People),
    LAPORAN("Laporan", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
    PENGATURAN("Pengaturan", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz),
}

private val primaryTabs = listOf(
    MainDestination.HOME,
    MainDestination.TRANSAKSI,
    MainDestination.PENGELUARAN,
    MainDestination.RIWAYAT,
    MainDestination.LAINNYA,
)

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user == null -> {
            MamaDibaTheme {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            }
        }
        else -> {
            val uid = user.uid
            val isOwnerEmail = user.email.equals(AUTHORIZED_EMAIL, ignoreCase = true)
            key(uid) {
                val repo = remember(uid) {
                    val dbId = context.getString(R.string.firestore_database_id)
                    MamaDibaRepository(FirebaseFirestore.getInstance(dbId))
                }
                var accessState by remember(uid) {
                    mutableStateOf<Boolean?>(if (isOwnerEmail) true else null)
                }
                var retryTick by remember(uid) { mutableStateOf(0) }

                LaunchedEffect(uid, isOwnerEmail, retryTick) {
                    if (isOwnerEmail) {
                        accessState = true
                    } else {
                        accessState = null
                        val result = repo.verifyCurrentUserAccess()
                        accessState = result.getOrDefault(false)
                    }
                }

                when (accessState) {
                    null -> {
                        MamaDibaTheme {
                            Box(
                                modifier = Modifier.fillMaxSize().background(SkyMist),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.foundation.layout.Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(color = SkyPrimary)
                                    Text(
                                        text = "Memeriksa izin akses kasir...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NavyDeep,
                                    )
                                }
                            }
                        }
                    }
                    false -> {
                        val deviceModel = remember { DeviceInfoUtil.getDeviceModel() }
                        val androidVersion = remember { DeviceInfoUtil.getAndroidVersion() }
                        var requestStatus by remember(uid) { mutableStateOf<String?>(null) }
                        var previousStatus by remember(uid) { mutableStateOf<String?>(null) }
                        var isSubmittingRequest by remember(uid) { mutableStateOf(false) }
                        var requestError by remember(uid) { mutableStateOf<String?>(null) }

                        LaunchedEffect(uid) {
                            isSubmittingRequest = true
                            requestError = null
                            repo.submitOrRefreshAccessRequest(deviceModel, androidVersion, forceResubmit = false)
                                .onSuccess { status -> requestStatus = status }
                                .onFailure { requestError = "Gagal mengirim permintaan izin: pastikan koneksi internet aktif & email Google sudah terverifikasi." }
                            isSubmittingRequest = false
                        }

                        LaunchedEffect(uid) {
                            repo.observeMyAccessRequestStatus(uid).collect { status ->
                                val prev = previousStatus
                                previousStatus = status
                                if (status != null) {
                                    requestStatus = status
                                }
                                if (prev != null && prev != "APPROVED" && status == "APPROVED") {
                                    retryTick++
                                }
                            }
                        }

                        MamaDibaTheme {
                            UnauthorizedAccountScreen(
                                currentEmail = user.email ?: "(tidak diketahui)",
                                deviceModel = "$deviceModel • $androidVersion",
                                requestStatus = requestStatus,
                                isSubmittingRequest = isSubmittingRequest,
                                requestError = requestError,
                                onResubmitRequest = {
                                    scope.launch {
                                        isSubmittingRequest = true
                                        requestError = null
                                        repo.submitOrRefreshAccessRequest(deviceModel, androidVersion, forceResubmit = true)
                                            .onSuccess { status -> requestStatus = status }
                                            .onFailure { requestError = "Gagal mengirim ulang permintaan. Periksa koneksi internet." }
                                        isSubmittingRequest = false
                                    }
                                },
                                onRetry = { retryTick++ },
                                onSignOut = {
                                    signOutUser(credentialManager, scope) {
                                        currentUser = null
                                    }
                                },
                            )
                        }
                    }
                    true -> {
                        val vm: MainViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                                    MainViewModel(repo, app)
                                }
                            }
                        )
                        val identity by vm.businessIdentity.collectAsStateWithLifecycle()
                        var isUnlocked by remember(uid) { mutableStateOf(!PinLockUtil.isPinEnabled(context)) }
                        var stoppedAtMs by remember(uid) { mutableStateOf(0L) }
                        var screenTurnedOffSinceStop by remember(uid) { mutableStateOf(false) }
                        val lifecycleOwner = LocalLifecycleOwner.current

                        // Detect phone screen turning off / locking so PIN locks only after long absence or screen lock
                        DisposableEffect(context, uid) {
                            val screenReceiver = object : BroadcastReceiver() {
                                override fun onReceive(ctx: Context?, intent: Intent?) {
                                    if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                                        screenTurnedOffSinceStop = true
                                    }
                                }
                            }
                            try {
                                context.registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
                            } catch (_: Exception) {
                                // Ignore registration issues on unusual ROMs
                            }
                            onDispose {
                                try {
                                    context.unregisterReceiver(screenReceiver)
                                } catch (_: Exception) {
                                }
                            }
                        }

                        DisposableEffect(lifecycleOwner) {
                            val observer = LifecycleEventObserver { _, event ->
                                when (event) {
                                    Lifecycle.Event.ON_STOP -> {
                                        stoppedAtMs = System.currentTimeMillis()
                                        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                                        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                                        if (pm?.isInteractive == false || km?.isKeyguardLocked == true) {
                                            screenTurnedOffSinceStop = true
                                        }
                                    }
                                    Lifecycle.Event.ON_START -> {
                                        val awayMs = if (stoppedAtMs > 0L) System.currentTimeMillis() - stoppedAtMs else 0L
                                        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                                        val shouldLock = screenTurnedOffSinceStop ||
                                            km?.isKeyguardLocked == true ||
                                            awayMs > 5L * 60_000L
                                        if (PinLockUtil.isPinEnabled(context) && shouldLock) {
                                            isUnlocked = false
                                        }
                                        screenTurnedOffSinceStop = false
                                        vm.onAppResumed()
                                    }
                                    else -> Unit
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                        }

                        if (PinLockUtil.isPinEnabled(context) && !isUnlocked) {
                            MamaDibaTheme {
                                PinLockScreen(
                                    businessName = identity.name,
                                    onUnlockSuccess = { isUnlocked = true },
                                    onForgotPinSignOut = {
                                        signOutUser(credentialManager, scope) {
                                            currentUser = null
                                        }
                                    },
                                )
                            }
                        } else {
                            AuthenticatedShell(
                                viewModel = vm,
                                onSignOut = {
                                    signOutUser(credentialManager, scope) {
                                        currentUser = null
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: MainViewModel,
    onSignOut: () -> Unit,
) {
    val fontSettings by viewModel.fontSettings.collectAsStateWithLifecycle()
    val fontOption = FontSizeOption.fromKey(fontSettings.fontSize)

    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val details by viewModel.transactionDetails.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val identity by viewModel.businessIdentity.collectAsStateWithLifecycle()
    val receiptSettings by viewModel.receiptSettings.collectAsStateWithLifecycle()
    val notificationSettings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val soundEffectsEnabled by viewModel.soundEffectsEnabled.collectAsStateWithLifecycle()
    val easterEggEnabled by viewModel.easterEggEnabled.collectAsStateWithLifecycle()
    val receiptMasterConfig by viewModel.receiptMasterConfig.collectAsStateWithLifecycle()
    val pinEnabled by viewModel.pinEnabled.collectAsStateWithLifecycle()
    val activeDevices by viewModel.activeDevices.collectAsStateWithLifecycle()
    val allowedEmails by viewModel.allowedEmails.collectAsStateWithLifecycle()
    val pendingAccessRequests by viewModel.pendingAccessRequests.collectAsStateWithLifecycle()
    val activeApprovalPrompt by viewModel.activeApprovalPrompt.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val lastSyncTime by viewModel.lastSyncTime.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val pendingWritesCount by viewModel.pendingWritesCount.collectAsStateWithLifecycle()
    val uiError by viewModel.uiError.collectAsStateWithLifecycle()
    val activeReceipt by viewModel.activeReceipt.collectAsStateWithLifecycle()
    val sheetsConnected by viewModel.sheetsConnected.collectAsStateWithLifecycle()
    val isSyncingSheets by viewModel.isSyncingSheets.collectAsStateWithLifecycle()
    val sheetsStatusMessage by viewModel.sheetsStatusMessage.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()

    var currentDest by remember { mutableStateOf(MainDestination.HOME) }
    var selectedDetailTxId by remember { mutableStateOf<String?>(null) }
    var editingOrderTxId by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedDetailTx = remember(selectedDetailTxId, transactions) {
        selectedDetailTxId?.let { id -> transactions.firstOrNull { it.transactionId == id } }
    }
    val editingOrderTx = remember(editingOrderTxId, transactions) {
        editingOrderTxId?.let { id -> transactions.firstOrNull { it.transactionId == id } }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isSubScreen = currentDest in listOf(
        MainDestination.PELANGGAN,
        MainDestination.LAPORAN,
        MainDestination.PENGATURAN,
    )

    // Return to HOME on back press from other primary tabs
    if (currentDest != MainDestination.HOME && !isSubScreen) {
        BackHandler { currentDest = MainDestination.HOME }
    }

    MamaDibaTheme(fontScaleMultiplier = fontOption.scale) {
        CompositionLocalProvider(LocalEasterEggEnabled provides easterEggEnabled) {
        selectedDetailTx?.let { tx ->
            val txDetails = details.filter { it.transactionId == tx.transactionId }
            TransactionDetailDialog(
                identity = identity,
                receiptSettings = receiptSettings,
                appSettings = appSettings,
                transaction = tx,
                details = txDetails,
                onEditOrder = {
                    editingOrderTxId = tx.transactionId
                    selectedDetailTxId = null
                },
                onOpenStruk = {
                    selectedDetailTxId = null
                    viewModel.openReceipt(tx)
                },
                onUpdatePayment = { payMethod ->
                    viewModel.updatePayment(tx, payMethod)
                },
                onMarkInProgress = { toStart ->
                    viewModel.markOrderInProgress(toStart)
                },
                onConfirmHandover = { toConfirm, handoverMethod ->
                    viewModel.confirmOrderHandover(toConfirm, handoverMethod)
                    selectedDetailTxId = null
                },
                onDeleteOrder = { toDelete ->
                    selectedDetailTxId = null
                    viewModel.deleteTransaction(toDelete)
                },
                onDismiss = { selectedDetailTxId = null },
                masterConfig = receiptMasterConfig,
            )
        }

        editingOrderTx?.let { tx ->
            val txDetails = details.filter { it.transactionId == tx.transactionId }
            EditOrderDialog(
                transaction = tx,
                details = txDetails,
                services = services,
                appSettings = appSettings,
                isSaving = isSaving,
                onSave = { name, wa, items, method, txDate, delDate, notes, pieceCount, discount, deliveryFee, expressFee, dpAmount ->
                    viewModel.updateOrder(
                        existingTx = tx,
                        customerName = name,
                        customerWhatsapp = wa,
                        updatedItems = items,
                        paymentMethod = method,
                        transactionDate = txDate,
                        deliveryDate = delDate,
                        notes = notes,
                        pieceCount = pieceCount,
                        discount = discount,
                        deliveryFee = deliveryFee,
                        expressFee = expressFee,
                        dpAmount = dpAmount,
                    ) { updatedTx, _ ->
                        editingOrderTxId = null
                        selectedDetailTxId = updatedTx.transactionId
                    }
                },
                onDismiss = { editingOrderTxId = null },
            )
        }

        activeReceipt?.let { payload ->
            ReceiptPreviewDialog(
                identity = identity,
                receiptSettings = receiptSettings,
                transaction = payload.transaction,
                details = payload.details,
                masterConfig = receiptMasterConfig,
                onUpdatePayment = { method -> viewModel.updatePayment(payload.transaction, method) },
                onDismiss = { viewModel.closeReceipt() },
            )
        }

        if (viewModel.isOwner && activeApprovalPrompt != null) {
            val req = activeApprovalPrompt!!
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { viewModel.dismissApprovalPrompt() },
                title = {
                    Text(
                        text = "Permintaan Login Baru",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyDeep,
                    )
                },
                text = {
                    androidx.compose.foundation.layout.Column(
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Ada perangkat baru meminta izin masuk ke kasir Mama Diba Laundry:",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = SkyMist,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            androidx.compose.foundation.layout.Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = req.email,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NavyDeep,
                                )
                                Text(
                                    text = "${req.deviceModel} • ${req.androidVersion}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = com.example.ui.theme.SlateMuted,
                                )
                            }
                        }
                        Text(
                            text = "Ketuk ACC jika ini memang HP keluarga / kasir Anda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.ui.theme.SlateMuted,
                        )
                    }
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = { viewModel.approveAccessRequest(req) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = com.example.ui.theme.PayTunai,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier.testTag("approval_popup_acc_button"),
                    ) {
                        Text("ACC / Izinkan")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { viewModel.dismissApprovalPrompt() },
                            modifier = Modifier.testTag("approval_popup_later_button"),
                        ) {
                            Text("Nanti")
                        }
                        TextButton(
                            onClick = { viewModel.rejectAccessRequest(req) },
                            modifier = Modifier.testTag("approval_popup_reject_button"),
                        ) {
                            Text("Tolak", color = PayUnpaid)
                        }
                    }
                },
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(SkyMist)) {
            val isDesktopLayout = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(snackbarData = data, containerColor = NavyDeep, contentColor = PureWhite)
                    }
                },
                floatingActionButton = {
                    if (currentDest != MainDestination.TRANSAKSI && !isSubScreen) {
                        FloatingActionButton(
                            onClick = { currentDest = MainDestination.TRANSAKSI },
                            shape = CircleShape,
                            containerColor = SkyPrimary,
                            contentColor = PureWhite,
                            modifier = Modifier.testTag("fab_new_transaction"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Pesanan Baru")
                        }
                    }
                },
                bottomBar = {
                    if (!isDesktopLayout && !isSubScreen) {
                        NavigationBar(
                            containerColor = PureWhite,
                            tonalElevation = 6.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            primaryTabs.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SkyPrimary,
                                        selectedTextColor = NavyDeep,
                                        unselectedIconColor = com.example.ui.theme.SlateText,
                                        unselectedTextColor = com.example.ui.theme.SlateText,
                                        indicatorColor = SkyLight,
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                ) {
                    if (isDesktopLayout && !isSubScreen) {
                        NavigationRail(
                            containerColor = PureWhite,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.weight(0.2f))
                            primaryTabs.forEach { dest ->
                                val selected = currentDest == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDest = dest },
                                    icon = {
                                        Icon(
                                            if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (currentDest) {
                            MainDestination.HOME -> HomeScreen(
                                identity = identity,
                                appSettings = appSettings,
                                transactions = transactions,
                                transactionDetails = details,
                                expenses = expenses,
                                isOnline = isOnline,
                                lastSyncTime = lastSyncTime,
                                isDesktopLayout = isDesktopLayout,
                                pendingWritesCount = pendingWritesCount,
                                isRefreshing = isRefreshing,
                                onManualRefresh = { viewModel.manualRefresh() },
                                onOpenTransaction = { selectedDetailTxId = it.transactionId },
                                onMarkCompleted = { viewModel.markTransactionCompleted(it) },
                                onConfirmHandover = { tx, method -> viewModel.confirmOrderHandover(tx, method) },
                                easterEggEnabled = easterEggEnabled,
                            )
                            MainDestination.TRANSAKSI -> TransactionScreen(
                                identity = identity,
                                customers = customers,
                                services = services,
                                existingTransactions = transactions,
                                appSettings = appSettings,
                                isSaving = isSaving,
                                onSubmitTransaction = { cust, name, wa, addr, items, method, delDate, notes, pieceCount, discount, deliveryFee, expressFee, dpAmount, txDate, photoUri, onDone ->
                                    viewModel.createTransaction(
                                        selectedCustomer = cust,
                                        customerName = name,
                                        customerWhatsapp = wa,
                                        customerAddress = addr,
                                        lineItems = items,
                                        paymentMethod = method,
                                        deliveryDate = delDate,
                                        notes = notes,
                                        pieceCount = pieceCount,
                                        discount = discount,
                                        deliveryFee = deliveryFee,
                                        expressFee = expressFee,
                                        dpAmount = dpAmount,
                                        transactionDate = txDate,
                                        scalePhotoUri = photoUri,
                                    ) { _, _ -> onDone() }
                                },
                                easterEggEnabled = easterEggEnabled,
                            )
                            MainDestination.PENGELUARAN -> ExpensesScreen(
                                appSettings = appSettings,
                                expenses = expenses,
                                isSaving = isSaving,
                                onSaveExpense = { d, item, qty, unit, total, existingId, category, onDone ->
                                    viewModel.saveExpense(d, item, qty, unit, total, existingId, category, onDone)
                                },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onBack = null,
                                easterEggEnabled = easterEggEnabled,
                            )
                            MainDestination.RIWAYAT -> HistoryScreen(
                                identity = identity,
                                appSettings = appSettings,
                                transactions = transactions,
                                transactionDetails = details,
                                onOpenTransaction = { selectedDetailTxId = it.transactionId },
                            )
                            MainDestination.LAINNYA -> MoreScreen(
                                identity = identity,
                                isOnline = isOnline,
                                isDesktopLayout = isDesktopLayout,
                                onOpenCustomers = { currentDest = MainDestination.PELANGGAN },
                                onOpenReports = { currentDest = MainDestination.LAPORAN },
                                onOpenSettings = { currentDest = MainDestination.PENGATURAN },
                                onSignOut = onSignOut,
                            )
                            MainDestination.PELANGGAN -> CustomersScreen(
                                customers = customers,
                                transactions = transactions,
                                onSaveCustomer = { n, w, a, existing, onDone ->
                                    viewModel.saveCustomer(n, w, a, existing) { onDone() }
                                },
                                onDeleteCustomer = { cust, onDone ->
                                    viewModel.deleteCustomer(cust) { onDone() }
                                },
                                onOpenTransaction = { selectedDetailTxId = it.transactionId },
                                onBack = { currentDest = MainDestination.LAINNYA },
                                easterEggEnabled = easterEggEnabled,
                            )
                            MainDestination.LAPORAN -> ReportsScreen(
                                identity = identity,
                                appSettings = appSettings,
                                customers = customers,
                                transactions = transactions,
                                expenses = expenses,
                                isOnline = isOnline,
                                onBack = { currentDest = MainDestination.LAINNYA },
                            )
                            MainDestination.PENGATURAN -> SettingsScreen(
                                identity = identity,
                                receiptSettings = receiptSettings,
                                receiptMasterConfig = receiptMasterConfig,
                                onSaveReceiptMasterConfig = { viewModel.saveReceiptMasterConfig(it) },
                                notificationSettings = notificationSettings,
                                fontSettings = fontSettings,
                                appSettings = appSettings,
                                services = services,
                                customers = customers,
                                transactions = transactions,
                                details = details,
                                expenses = expenses,
                                onSaveIdentity = { viewModel.saveBusinessIdentity(it) },
                                onSaveReceipt = { viewModel.saveReceiptSettings(it) },
                                onSaveNotifications = { viewModel.saveNotificationSettings(it) },
                                onSaveFont = { viewModel.saveFontSettings(it) },
                                onSaveAppSettings = { viewModel.saveAppSettings(it) },
                                onSaveService = { id, n, u, p, a -> viewModel.saveService(id, n, u, p, a) },
                                onSaveGoogleSheetUrl = { viewModel.saveGoogleSheetUrl(it) },
                                onImportCustomersFromSheet = { viewModel.importCustomersFromGoogleSheet(it) },
                                onImportServicesFromSheet = { viewModel.importServicesFromGoogleSheet(it) },
                                isSyncingSheet = isSaving || isSyncingSheets,
                                sheetsConnected = sheetsConnected,
                                isSyncingSheets = isSyncingSheets,
                                sheetsStatusMessage = sheetsStatusMessage,
                                onSheetsTokenReady = { token, triggerBackup ->
                                    viewModel.onSheetsTokenReady(token, triggerBackup)
                                },
                                onSheetsAuthError = { viewModel.onSheetsAuthError(it) },
                                onCreateMasterSheet = { token -> viewModel.createMasterGoogleSheet(token) },
                                onPushAllToSheet = { url -> viewModel.pushAllDataToGoogleSheet(urlOverride = url, silent = false) },
                                onPullAllFromSheet = { url -> viewModel.pullAllDataFromGoogleSheet(urlOverride = url) },
                                backupStatus = backupStatus,
                                onToggleAutoArchive90 = { viewModel.toggleAutoArchive90(it) },
                                onToggleDailyDriveBackup = { viewModel.toggleDailyDriveBackup(it) },
                                onUploadBackupToDrive = { token -> viewModel.uploadBackupToGoogleDrive(token, silent = false) },
                                onArchiveOldRecords = { token -> viewModel.archiveOldRecordsAfterSheetsBackup(token) },
                                onBackupExported = { viewModel.markBackupTimestamp() },
                                onRestoreBackupJson = { viewModel.restoreBackupJson(it) },
                                soundEffectsEnabled = soundEffectsEnabled,
                                onToggleSoundEffects = { viewModel.setSoundEffectsEnabled(it) },
                                easterEggEnabled = easterEggEnabled,
                                onToggleEasterEgg = { viewModel.setEasterEggEnabled(it) },
                                pinEnabled = pinEnabled,
                                onSavePin = { viewModel.saveAndSyncPin(it) },
                                onDisablePin = { viewModel.disableAndSyncPin() },
                                activeDevices = activeDevices,
                                currentDeviceId = viewModel.currentDeviceId,
                                onRenameDevice = { id, label -> viewModel.renameActiveDevice(id, label) },
                                onRemoveDevice = { dev -> viewModel.removeActiveDevice(dev) },
                                isOwner = viewModel.isOwner,
                                allowedEmails = allowedEmails,
                                pendingAccessRequests = pendingAccessRequests,
                                onApproveAccessRequest = { viewModel.approveAccessRequest(it) },
                                onRejectAccessRequest = { viewModel.rejectAccessRequest(it) },
                                onAddAllowedEmail = { viewModel.addAllowedEmail(it) },
                                onRemoveAllowedEmail = { viewModel.removeAllowedEmail(it) },
                                onSignOut = onSignOut,
                                onBack = { currentDest = MainDestination.LAINNYA },
                            )
                        }

                        // Subtle idle floating soap bubbles & animals across all screens (non-interactive)
                        val bubbleTint = when (currentDest) {
                            MainDestination.PENGELUARAN -> Color(0xFFF4A9C1)
                            MainDestination.RIWAYAT -> Color(0xFFA78BFA)
                            MainDestination.PELANGGAN -> Color(0xFF2DD4BF)
                            MainDestination.LAPORAN -> Color(0xFF34D399)
                            MainDestination.LAINNYA -> Color(0xFF94A3B8)
                            else -> Color(0xFF38BDF8)
                        }
                        FloatingLaundryBubbles(tintColor = bubbleTint, enabled = easterEggEnabled)

                        // Error Banner overlay if Firestore error occurred
                        if (!uiError.isNullOrBlank()) {
                            Surface(
                                color = PayUnpaidBg,
                                shape = MaterialTheme.shapes.medium,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = uiError!!,
                                        color = PayUnpaid,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { viewModel.clearError() }) {
                                        Text("Tutup", color = PayUnpaid)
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
