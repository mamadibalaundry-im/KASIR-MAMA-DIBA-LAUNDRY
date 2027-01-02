package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AppSettings
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.CartLineItem
import com.example.data.Customer
import com.example.data.DEFAULT_SERVICES
import com.example.data.LaundryService
import com.example.data.LaundryTransaction
import com.example.data.PaymentMethod
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.components.showDatePickerDialog
import com.example.ui.theme.PayQris
import com.example.ui.theme.PayQrisBg
import com.example.ui.theme.PayTransfer
import com.example.ui.theme.PayTransferBg
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.util.AppLocalPrefs
import java.util.UUID

private val TxPageBg = Color(0xFFF3F8FD)
private val TxCardBorder = Color(0xFFD6E4F0)
private val TxBluePrimary = Color(0xFF1565C0)
private val TxNavy = Color(0xFF0F2A4A)
private val TxItemBg = Color(0xFFF0F6FC)
private val TxReadOnlyBg = Color(0xFFEEF3F8)
private val TxSaveGreen = Color(0xFF15803D)

@Composable
fun TransactionScreen(
    identity: BusinessIdentity,
    customers: List<Customer>,
    services: List<LaundryService>,
    existingTransactions: List<LaundryTransaction>,
    appSettings: AppSettings,
    isSaving: Boolean,
    onSubmitTransaction: (
        selectedCustomer: Customer?,
        customerName: String,
        customerWhatsapp: String,
        customerAddress: String,
        lineItems: List<CartLineItem>,
        paymentMethod: PaymentMethod,
        deliveryDate: String,
        notes: String,
        pieceCount: Long,
        discount: Long,
        deliveryFee: Long,
        expressFee: Long,
        dpAmount: Long,
        transactionDate: String,
        scalePhotoUri: Uri?,
        onDone: () -> Unit,
    ) -> Unit,
    easterEggEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val activeServices = remember(services) {
        val list = services.filter { it.active }
        if (list.isEmpty()) DEFAULT_SERVICES else list
    }

    var customerQuery by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var showSuggestions by remember { mutableStateOf(false) }
    var whatsappInput by remember { mutableStateOf("") }
    var addressInput by remember { mutableStateOf("") }
    var isNewCustomerExpanded by remember { mutableStateOf(false) }

    var selectedService by remember(activeServices) { mutableStateOf(activeServices.first()) }
    var qtyInput by remember { mutableStateOf("") }
    var unitPriceInput by remember(selectedService) { mutableStateOf(selectedService.price.toString()) }
    val cartItems = remember { mutableStateListOf<CartLineItem>() }

    var transactionDate by remember { mutableStateOf(BusinessRules.todayDateStr()) }
    var isDeliveryManuallySet by remember { mutableStateOf(false) }
    val hasExpressItem = cartItems.any { it.service.name.contains("express", ignoreCase = true) }
    val isExpressSelected = if (cartItems.isNotEmpty()) {
        hasExpressItem
    } else {
        selectedService.name.contains("express", ignoreCase = true)
    }
    var deliveryDate by remember {
        mutableStateOf(
            BusinessRules.calculateEstimatedDeliveryDate(
                enteredDateStr = BusinessRules.todayDateStr(),
                enteredTimeStr = BusinessRules.currentTimeStr(),
                isExpress = selectedService.name.contains("express", ignoreCase = true),
            )
        )
    }
    LaunchedEffect(transactionDate, isExpressSelected, isDeliveryManuallySet) {
        if (!isDeliveryManuallySet) {
            deliveryDate = BusinessRules.calculateEstimatedDeliveryDate(
                enteredDateStr = transactionDate,
                enteredTimeStr = BusinessRules.currentTimeStr(),
                isExpress = isExpressSelected,
            )
        }
    }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var notesInput by remember { mutableStateOf("") }
    var dpInput by remember { mutableStateOf("") }
    var scalePhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var duplicateMatch by remember { mutableStateOf<LaundryTransaction?>(null) }
    var validationMsg by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scalePhotoUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { saved ->
        if (saved && pendingCameraUri != null) {
            scalePhotoUri = pendingCameraUri
        }
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        try {
            val (_, uri) = AppLocalPrefs.createTempCameraPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCameraUri = null
            Toast.makeText(context, "Tidak dapat membuka kamera di perangkat ini.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(context, "Izin kamera diperlukan untuk memotret timbangan.", Toast.LENGTH_SHORT).show()
        }
    }

    val scalePhotoThumb: Bitmap? = remember(scalePhotoUri) {
        scalePhotoUri?.let { uri ->
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            } catch (_: Exception) {
                null
            }
        }
    }

    val matchingCustomers = remember(customers, customerQuery) {
        val q = customerQuery.trim()
        if (q.isBlank()) {
            customers.take(5)
        } else {
            val startsWith = customers.filter { it.name.startsWith(q, ignoreCase = true) }
            val contains = customers.filter {
                !it.name.startsWith(q, ignoreCase = true) &&
                    (it.name.contains(q, ignoreCase = true) || it.whatsapp.contains(q, ignoreCase = true))
            }
            (startsWith + contains).take(8)
        }
    }

    val notesVal = if (appSettings.enableOrderNotesAndPieces) notesInput.trim() else ""
    val (subtotal, grandTotal) = remember(cartItems.toList()) {
        BusinessRules.calculateOrderTotals(cartItems)
    }
    val roundingDiff = grandTotal - subtotal
    val dpVal = if (appSettings.enableReceivablesAndDp && selectedPayment == PaymentMethod.BELUM_BAYAR) {
        (dpInput.toLongOrNull() ?: 0L).coerceIn(0L, grandTotal)
    } else {
        0L
    }

    fun resetForm() {
        customerQuery = ""
        selectedCustomer = null
        showSuggestions = false
        whatsappInput = ""
        addressInput = ""
        isNewCustomerExpanded = false
        qtyInput = ""
        unitPriceInput = selectedService.price.toString()
        cartItems.clear()
        selectedPayment = PaymentMethod.TUNAI
        notesInput = ""
        dpInput = ""
        scalePhotoUri = null
        duplicateMatch = null
        validationMsg = null
        val today = BusinessRules.todayDateStr()
        transactionDate = today
        isDeliveryManuallySet = false
        deliveryDate = BusinessRules.calculateEstimatedDeliveryDate(
            enteredDateStr = today,
            enteredTimeStr = BusinessRules.currentTimeStr(),
            isExpress = selectedService.name.contains("express", ignoreCase = true),
        )
    }

    fun submitNow() {
        validationMsg = null
        onSubmitTransaction(
            selectedCustomer,
            customerQuery,
            whatsappInput,
            addressInput,
            cartItems.toList(),
            selectedPayment,
            deliveryDate,
            notesVal,
            0L,
            0L,
            0L,
            0L,
            dpVal,
            transactionDate,
            scalePhotoUri,
        ) {
            resetForm()
        }
    }

    duplicateMatch?.let { dup ->
        AlertDialog(
            onDismissRequest = { duplicateMatch = null },
            title = { Text("Kemungkinan Order Ganda") },
            text = {
                Text(
                    "Order ${dup.orderNumber} atas nama ${dup.customerName} dengan total ${BusinessRules.formatRupiahCompact(dup.total)} baru saja tercatat (${dup.transactionTime} WIB). Tetap simpan pesanan baru?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        duplicateMatch = null
                        submitNow()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TxSaveGreen),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("duplicate_confirm_save_button"),
                ) {
                    Text("TETAP SIMPAN", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { duplicateMatch = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("BATAL")
                }
            },
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = TxBluePrimary,
        unfocusedBorderColor = TxCardBorder,
        focusedContainerColor = PureWhite,
        unfocusedContainerColor = PureWhite,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TxPageBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Centered White Top Identity Card matching reference
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, TxCardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = identity.name.uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TxNavy,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = identity.slogan.trimEnd('.'),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // 1b. Breathing Easter Egg Quote Banner
        if (easterEggEnabled) {
            item {
                EasterEggQuoteBanner(
                    accentColor = TxBluePrimary,
                    borderColor = TxCardBorder,
                )
            }
        }

        // 2. Title: PESANAN BARU
        item {
            Text(
                text = "PESANAN BARU",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TxBluePrimary,
            )
        }

        // 2b. Tanggal Pesan & Estimasi Selesai di bagian atas agar langsung terlihat & mudah diubah
        item {
            val estDays = BusinessRules.daysBetweenDates(transactionDate, deliveryDate).coerceAtLeast(0)
            val nowTime = BusinessRules.currentTimeStr()
            val afterClose = BusinessRules.isAfterClosingHour(nowTime)
            val speedLabel = if (isExpressSelected) "Express (1 hari)" else "Reguler (3 hari)"

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, TxCardBorder),
                modifier = Modifier.fillMaxWidth().testTag("tx_dates_top_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TxItemBg,
                            border = BorderStroke(1.dp, TxCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showDatePickerDialog(context, transactionDate) { picked ->
                                        transactionDate = picked
                                        if (!isDeliveryManuallySet) {
                                            deliveryDate = BusinessRules.calculateEstimatedDeliveryDate(
                                                enteredDateStr = picked,
                                                enteredTimeStr = BusinessRules.currentTimeStr(),
                                                isExpress = isExpressSelected,
                                            )
                                        }
                                    }
                                }
                                .testTag("tx_input_date_button"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = TxBluePrimary,
                                    )
                                    Text(
                                        text = "Tanggal Pesan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                    )
                                }
                                Text(
                                    text = BusinessRules.formatReadableDate(transactionDate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TxNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, TxBluePrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showDatePickerDialog(context, deliveryDate) { picked ->
                                        deliveryDate = picked
                                        isDeliveryManuallySet = true
                                    }
                                }
                                .testTag("tx_delivery_date_button"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = TxBluePrimary,
                                    )
                                    Text(
                                        text = "Estimasi Selesai",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TxBluePrimary,
                                    )
                                }
                                Text(
                                    text = BusinessRules.formatReadableDate(deliveryDate),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TxNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val helperText = when {
                            isDeliveryManuallySet -> "Manual ($estDays hari dari tgl pesan)"
                            afterClose -> "Otomatis: $speedLabel • >20.00 masuk pagi berikutnya (+$estDays h)"
                            else -> "Otomatis: $speedLabel • $estDays hari dari tgl pesan"
                        }
                        Text(
                            text = helperText,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                            modifier = Modifier.weight(1f),
                        )
                        if (isDeliveryManuallySet) {
                            TextButton(
                                onClick = {
                                    isDeliveryManuallySet = false
                                    deliveryDate = BusinessRules.calculateEstimatedDeliveryDate(
                                        enteredDateStr = transactionDate,
                                        enteredTimeStr = BusinessRules.currentTimeStr(),
                                        isExpress = isExpressSelected,
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("tx_delivery_reset_auto_button"),
                            ) {
                                Text(
                                    text = "Otomatis",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TxBluePrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Nama Pelanggan + Full-row Autocomplete + Nomor WhatsApp
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, TxCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Nama Pelanggan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TxNavy,
                        )
                        if (selectedCustomer != null) {
                            Surface(color = TxItemBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = selectedCustomer!!.memberNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TxBluePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customerQuery,
                        onValueChange = {
                            customerQuery = it
                            selectedCustomer = null
                            showSuggestions = true
                            validationMsg = null
                        },
                        placeholder = { Text("Ketik nama pelanggan...") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_customer_name_input"),
                    )

                    AnimatedVisibility(visible = showSuggestions && matchingCustomers.isNotEmpty() && selectedCustomer == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TxItemBg,
                                border = BorderStroke(1.dp, TxCardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    matchingCustomers.forEachIndexed { idx, cust ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    selectedCustomer = cust
                                                    customerQuery = cust.name
                                                    whatsappInput = cust.whatsapp
                                                    addressInput = cust.address
                                                    showSuggestions = false
                                                    isNewCustomerExpanded = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = cust.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TxNavy,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (cust.whatsapp.isNotBlank()) {
                                                Text(
                                                    text = cust.whatsapp,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SlateMuted,
                                                )
                                            }
                                        }
                                        if (idx < matchingCustomers.lastIndex) {
                                            HorizontalDivider(color = TxCardBorder)
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "Seluruh baris nama bisa diklik untuk memilih pelanggan.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TxBluePrimary.copy(alpha = 0.85f),
                            )
                        }
                    }

                    Text(
                        text = "Nomor WhatsApp",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TxNavy,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    OutlinedTextField(
                        value = whatsappInput,
                        onValueChange = { whatsappInput = it },
                        placeholder = { Text("08xxxxxxxxxx") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_whatsapp_input"),
                    )

                    if (selectedCustomer == null && customerQuery.isNotBlank()) {
                        OutlinedButton(
                            onClick = { isNewCustomerExpanded = !isNewCustomerExpanded },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TxCardBorder),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = TxBluePrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isNewCustomerExpanded) "Sembunyikan Alamat Pelanggan Baru"
                                else "Tambah Alamat Pelanggan Baru (Opsional)",
                                color = TxBluePrimary,
                            )
                        }
                    }

                    AnimatedVisibility(visible = isNewCustomerExpanded && selectedCustomer == null) {
                        OutlinedTextField(
                            value = addressInput,
                            onValueChange = { addressInput = it },
                            placeholder = { Text("Alamat lengkap pelanggan") },
                            maxLines = 2,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // 4. LAYANAN — 2-Column Button Grid matching reference
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Layanan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TxNavy,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, TxCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "POP-UP PILIH LAYANAN",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TxNavy,
                            )
                            Surface(color = TxItemBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "${activeServices.size} Aktif",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TxBluePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        // 2-Column Service Grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeServices.chunked(2).forEach { rowServices ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowServices.forEach { svc ->
                                        val isSelected = selectedService.serviceId == svc.serviceId
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) Color(0xFFE0EEFF) else PureWhite,
                                            border = BorderStroke(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) TxBluePrimary else Color(0xFF93C5FD),
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedService = svc }
                                                .testTag("svc_btn_${svc.serviceId}"),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            ) {
                                                Text(
                                                    text = svc.name,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = TxBluePrimary,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    if (rowServices.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Layanan dikelola melalui Pengaturan. Hanya menampilkan layanan aktif.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }
            }
        }

        // 5. DETAIL LAYANAN CARD matching reference
        item {
            val previewQty = qtyInput.toDoubleOrNull() ?: 0.0
            val previewUnitPrice = (unitPriceInput.toLongOrNull() ?: 0L).coerceIn(0L, 10_000_000L)
            val isCustomPrice = previewUnitPrice != selectedService.price
            val previewSub = Math.round(previewQty * previewUnitPrice)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Detail Layanan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TxNavy,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = selectedService.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TxBluePrimary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Jumlah", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                                OutlinedTextField(
                                    value = qtyInput,
                                    onValueChange = { qtyInput = it.replace(',', '.') },
                                    placeholder = { Text("Contoh: 3", color = SlateMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("tx_quantity_input"),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Satuan", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = TxReadOnlyBg,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Text(
                                            text = selectedService.unit,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = TxNavy,
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Harga per satuan (Rp — bisa diedit)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SlateMuted,
                                )
                                if (isCustomPrice) {
                                    Surface(
                                        color = Color(0xFFFEF3C7),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = "Disesuaikan",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = unitPriceInput,
                                onValueChange = { raw ->
                                    unitPriceInput = raw.filter { it.isDigit() }.take(8)
                                },
                                prefix = { Text("Rp ", color = SlateMuted) },
                                placeholder = { Text(selectedService.price.toString()) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tx_unit_price_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val quickAdds = listOf(5_000L to "+5rb", 10_000L to "+10rb", 20_000L to "+20rb")
                                quickAdds.forEach { (delta, label) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = TxItemBg,
                                        border = BorderStroke(1.dp, TxCardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val base = unitPriceInput.toLongOrNull() ?: selectedService.price
                                                val next = (base + delta).coerceIn(0L, 10_000_000L)
                                                unitPriceInput = next.toString()
                                            }
                                            .testTag("tx_price_add_$delta"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = TxBluePrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                if (isCustomPrice) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(1.dp, TxCardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { unitPriceInput = selectedService.price.toString() }
                                            .testTag("tx_price_reset_button"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                            Text(
                                                text = "Reset",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = SlateMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            if (isCustomPrice) {
                                Text(
                                    text = "Harga dasar layanan: ${BusinessRules.formatRupiahCompact(selectedService.price)} (tidak mengubah daftar harga master).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                            Text(
                                text = BusinessRules.formatRupiahCompact(previewSub),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TxNavy,
                            )
                        }

                        Button(
                            onClick = {
                                val qty = qtyInput.toDoubleOrNull() ?: 0.0
                                val customPrice = unitPriceInput.toLongOrNull()
                                if (qty <= 0.0) {
                                    validationMsg = "Jumlah layanan harus lebih dari 0."
                                    return@Button
                                }
                                if (customPrice == null || customPrice < 0L || customPrice > 10_000_000L) {
                                    validationMsg = "Harga satuan tidak valid."
                                    return@Button
                                }
                                cartItems.add(
                                    CartLineItem(
                                        localId = UUID.randomUUID().toString(),
                                        service = selectedService.copy(price = customPrice),
                                        quantity = qty,
                                    )
                                )
                                qtyInput = ""
                                unitPriceInput = selectedService.price.toString()
                                validationMsg = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TxBluePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("tx_add_item_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("TAMBAH PESANAN", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 6. DAFTAR PESANAN CARD matching reference
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Daftar Pesanan",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TxNavy,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, TxCardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (cartItems.isEmpty()) {
                            Text(
                                text = "Belum ada layanan ditambahkan. Pilih layanan di atas lalu ketuk + TAMBAH PESANAN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            cartItems.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TxItemBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = item.service.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TxNavy,
                                        )
                                        Text(
                                            text = BusinessRules.formatRupiahCompact(item.lineSubtotal),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TxNavy,
                                        )
                                        Text(
                                            text = "${BusinessRules.formatQuantity(item.quantity)} ${item.service.unit} × ${BusinessRules.formatRupiahCompact(item.service.price)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF475569),
                                        )
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.CenterEnd,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { cartItems.removeAll { it.localId == item.localId } }
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "Hapus item",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color(0xFFB91C1C),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Single clean Catatan field (Toggle #1)
                        if (appSettings.enableOrderNotesAndPieces) {
                            OutlinedTextField(
                                value = notesInput,
                                onValueChange = { notesInput = it },
                                label = { Text("Catatan (opsional)") },
                                placeholder = { Text("Contoh: pisah baju putih, wangi ekstra") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("tx_notes_input"),
                            )
                        }

                        // Optional Foto Hasil Timbangan (Kamera / Galeri -> ikut terkirim bersama nota WA)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TxItemBg,
                            border = BorderStroke(1.dp, if (scalePhotoUri != null) TxBluePrimary.copy(alpha = 0.45f) else TxCardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Foto Hasil Timbangan (Opsional • ikut terkirim ke WA)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TxNavy,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val hasCam = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.CAMERA
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasCam) launchCameraCapture()
                                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tx_photo_camera_button"),
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = TxBluePrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Kamera", color = TxNavy, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            galleryLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tx_photo_gallery_button"),
                                    ) {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = TxBluePrimary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Galeri", color = TxNavy, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                if (scalePhotoThumb != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp)),
                                    ) {
                                        Image(
                                            bitmap = scalePhotoThumb.asImageBitmap(),
                                            contentDescription = "Foto timbangan terlampir",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.62f),
                                            shape = RoundedCornerShape(50.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(50.dp))
                                                .clickable { scalePhotoUri = null }
                                                .testTag("tx_photo_remove_button"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Hapus foto", tint = PureWhite, modifier = Modifier.size(16.dp))
                                                Text("Hapus", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = TxCardBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "TOTAL PESANAN",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TxNavy,
                            )
                            Text(
                                text = BusinessRules.formatRupiahCompact(grandTotal),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = TxBluePrimary,
                            )
                        }

                        // Optional DP / Partial payment right under TOTAL PESANAN (when enabled)
                        if (appSettings.enableReceivablesAndDp) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TxItemBg,
                                border = BorderStroke(1.dp, if (dpVal > 0L) TxBluePrimary.copy(alpha = 0.5f) else TxCardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OutlinedTextField(
                                        value = dpInput,
                                        onValueChange = {
                                            dpInput = it.filter { c -> c.isDigit() }
                                            if ((it.toLongOrNull() ?: 0L) > 0L) {
                                                selectedPayment = PaymentMethod.BELUM_BAYAR
                                            }
                                        },
                                        label = { Text("DP / Bayar Sebagian (Rp, opsional)") },
                                        placeholder = { Text("Kosongkan jika langsung lunas") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("tx_dp_input"),
                                    )
                                    if (dpVal > 0L && grandTotal > 0L) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "Sisa Tagihan",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = PayUnpaid,
                                            )
                                            Text(
                                                text = BusinessRules.formatRupiahCompact((grandTotal - dpVal).coerceAtLeast(0L)),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = PayUnpaid,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. METODE PEMBAYARAN (Single 4-column row matching reference)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Metode Pembayaran",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TxNavy,
                )
                val options = listOf(
                    PayTileSpec(PaymentMethod.TUNAI, "Tunai", Icons.Filled.Payments, PayTunai, PayTunaiBg),
                    PayTileSpec(PaymentMethod.TRANSFER, "Transfer", Icons.Filled.SwapHoriz, PayTransfer, PayTransferBg),
                    PayTileSpec(PaymentMethod.QRIS, "QRIS", Icons.Filled.QrCode2, PayQris, PayQrisBg),
                    PayTileSpec(PaymentMethod.BELUM_BAYAR, "Belum Bayar", Icons.Filled.Schedule, PayUnpaid, PayUnpaidBg),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    options.forEach { spec ->
                        val selected = selectedPayment == spec.method
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) spec.color else spec.bgColor,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) spec.color else spec.color.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedPayment = spec.method
                                    if (spec.method != PaymentMethod.BELUM_BAYAR) dpInput = ""
                                }
                                .testTag("pay_method_${spec.method.key.lowercase()}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = spec.label,
                                    tint = if (selected) PureWhite else spec.color,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) PureWhite else spec.color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Validation message
        if (!validationMsg.isNullOrBlank()) {
            item {
                Text(
                    text = validationMsg!!,
                    color = PayUnpaid,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }

        // 8. Bottom Action Row: KOSONGKAN | SIMPAN
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { resetForm() },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, TxBluePrimary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("tx_clear_button"),
                ) {
                    Text("KOSONGKAN", fontWeight = FontWeight.Bold, color = TxBluePrimary)
                }

                Button(
                    onClick = {
                        if (customerQuery.isBlank()) {
                            validationMsg = "Nama pelanggan wajib diisi."
                            return@Button
                        }
                        if (cartItems.isEmpty()) {
                            validationMsg = "Tambahkan minimal 1 layanan sebelum menyimpan."
                            return@Button
                        }
                        if (appSettings.enableDuplicateGuard) {
                            val possibleDup = BusinessRules.findPossibleDuplicateOrder(
                                transactions = existingTransactions,
                                customerName = customerQuery,
                                total = grandTotal,
                            )
                            if (possibleDup != null) {
                                duplicateMatch = possibleDup
                                return@Button
                            }
                        }
                        submitNow()
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = TxSaveGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("tx_save_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = PureWhite,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("MENYIMPAN...")
                    } else {
                        Text("SIMPAN", fontWeight = FontWeight.Bold, color = PureWhite)
                    }
                }
            }
        }
    }
}

private data class PayTileSpec(
    val method: PaymentMethod,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val bgColor: Color,
)
