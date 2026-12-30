package com.example.ui.components

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BusinessIdentity
import com.example.data.BusinessRules
import com.example.data.CustomerTier
import com.example.data.DateFilterPeriod
import com.example.data.LaundryTransaction
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.ReceiptSettings
import com.example.data.TransactionDetail
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IceBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayQris
import com.example.ui.theme.PayQrisBg
import com.example.ui.theme.PayTransfer
import com.example.ui.theme.PayTransferBg
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMist
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.TierKing
import com.example.ui.theme.TierPlatinum
import com.example.ui.theme.TierQueen
import com.example.util.AppLocalPrefs
import com.example.util.ReceiptAndExportUtil
import com.example.util.ReceiptMasterConfig
import java.util.Calendar
import java.util.Locale

data class PaymentVisualStyle(
    val color: Color,
    val containerColor: Color,
)

fun paymentMethodStyle(method: PaymentMethod): PaymentVisualStyle = when (method) {
    PaymentMethod.TUNAI -> PaymentVisualStyle(PayTunai, PayTunaiBg)
    PaymentMethod.TRANSFER -> PaymentVisualStyle(PayTransfer, PayTransferBg)
    PaymentMethod.QRIS -> PaymentVisualStyle(PayQris, PayQrisBg)
    PaymentMethod.BELUM_BAYAR -> PaymentVisualStyle(PayUnpaid, PayUnpaidBg)
}

@Composable
fun SyncLedBadge(isOnline: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "syncLed")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse",
    )
    val ledColor = if (isOnline) Color(0xFF22C55E) else Color(0xFFF59E0B)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(if (isOnline) pulse else 1f)
                .clip(CircleShape)
                .background(ledColor)
        )
        Text(
            text = if (isOnline) "ONLINE" else "OFFLINE",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
        )
    }
}

@Composable
fun TierSymbol(tier: CustomerTier, modifier: Modifier = Modifier) {
    if (tier == CustomerTier.REGULAR) return
    val (icon, color) = when (tier) {
        CustomerTier.KING -> Icons.Filled.WorkspacePremium to TierKing
        CustomerTier.QUEEN -> Icons.Filled.Star to TierQueen
        CustomerTier.PLATINUM -> Icons.Filled.Diamond to TierPlatinum
        CustomerTier.REGULAR -> return
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tier.label,
            tint = color,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = tier.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

fun showDatePickerDialog(
    context: Context,
    initialDate: String,
    onDateSelected: (String) -> Unit,
) {
    val parts = initialDate.split("-")
    val cal = Calendar.getInstance(BusinessRules.WIB_TIME_ZONE)
    val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
    val day = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)

    DatePickerDialog(
        context,
        { _, y, m, d ->
            onDateSelected(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
        },
        year,
        month,
        day,
    ).show()
}

@Composable
fun PeriodFilterBar(
    selectedPeriod: DateFilterPeriod,
    startDate: String,
    endDate: String,
    onSelectPeriod: (DateFilterPeriod) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    accentColor: Color = SkyPrimary,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DateFilterPeriod.entries.forEach { period ->
                val selected = selectedPeriod == period
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPeriod(period) },
                    label = { Text(period.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor,
                        selectedLabelColor = PureWhite,
                    ),
                    modifier = Modifier.testTag("filter_${period.name.lowercase()}"),
                )
            }
        }
        if (selectedPeriod == DateFilterPeriod.RENTANG) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showDatePickerDialog(context, startDate, onStartDateChange) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = BusinessRules.formatReadableDate(startDate),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick = { showDatePickerDialog(context, endDate, onEndDateChange) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = BusinessRules.formatReadableDate(endDate),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun FinanceSummaryBarChart(
    omzet: Long,
    cashIn: Long,
    expenses: Long,
    profit: Long,
    modifier: Modifier = Modifier,
) {
    val maxVal = maxOf(omzet, cashIn, expenses, kotlin.math.abs(profit), 1L).toFloat()
    val bars = listOf(
        Triple("Omzet", omzet, SkyPrimary),
        Triple("Masuk", cashIn, EmeraldPrimary),
        Triple("Keluar", expenses, PayUnpaid),
        Triple("Laba", profit.coerceAtLeast(0L), Color(0xFFD97706)),
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            val slotW = size.width / bars.size
            val barW = slotW * 0.48f
            val baseY = size.height
            bars.forEachIndexed { i, (_, value, color) ->
                val ratio = (value.coerceAtLeast(0L).toFloat() / maxVal).coerceIn(0.03f, 1f)
                val barH = size.height * ratio * 0.9f
                val left = i * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, baseY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(14f, 14f),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            bars.forEach { (label, value, color) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                    Text(
                        text = BusinessRules.formatShortRupiah(value),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = color,
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String = "Konfirmasi",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) PayUnpaid else SkyPrimary
                ),
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
fun ReceiptPreviewDialog(
    identity: BusinessIdentity,
    receiptSettings: ReceiptSettings,
    transaction: LaundryTransaction,
    details: List<TransactionDetail>,
    masterConfig: ReceiptMasterConfig = ReceiptMasterConfig(),
    onUpdatePayment: (PaymentMethod) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showImageMode by remember { mutableStateOf(receiptSettings.imageReceiptEnabled && !receiptSettings.textReceiptEnabled) }

    val scalePhotoUri = remember(transaction.transactionId) {
        AppLocalPrefs.getScalePhotoUri(context, transaction.transactionId)
    }

    val receiptText = remember(identity, receiptSettings, transaction, details, masterConfig) {
        BusinessRules.buildReceiptText(identity, receiptSettings, transaction, details, masterConfig)
    }

    val receiptBitmap: Bitmap? = remember(showImageMode, identity, receiptSettings, transaction, details, masterConfig) {
        if (receiptSettings.imageReceiptEnabled) {
            ReceiptAndExportUtil.generateReceiptBitmap(identity, receiptSettings, transaction, details, masterConfig)
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyDeep)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NOTA DIGITAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyLight,
                        )
                        Text(
                            text = transaction.orderNumber,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = PureWhite,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_receipt_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup nota", tint = PureWhite)
                    }
                }

                // Mode Switch
                if (receiptSettings.textReceiptEnabled && receiptSettings.imageReceiptEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = !showImageMode,
                            onClick = { showImageMode = false },
                            label = { Text("Nota Teks") },
                            leadingIcon = { Icon(Icons.Filled.TextSnippet, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = showImageMode,
                            onClick = { showImageMode = true },
                            label = { Text("Nota Gambar") },
                            leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showImageMode && receiptBitmap != null) {
                        Image(
                            bitmap = receiptBitmap.asImageBitmap(),
                            contentDescription = "Preview nota gambar ${transaction.orderNumber}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, IceBorder, RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.FillWidth,
                        )
                    } else if (receiptSettings.textReceiptEnabled) {
                        Surface(
                            color = SkyMist,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, IceBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = receiptText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = SlateText,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        Text(
                            text = "Nota teks dan gambar sedang dinonaktifkan di Pengaturan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                        )
                    }

                    // Quick payment status update
                    Text("Ubah Metode / Status Bayar", style = MaterialTheme.typography.labelLarge, color = NavyDeep)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val currentMethod = PaymentMethod.fromKey(transaction.paymentMethod)
                        PaymentMethod.entries.forEach { method ->
                            val st = paymentMethodStyle(method)
                            val isSelected = currentMethod == method
                            Surface(
                                color = if (isSelected) st.color else st.containerColor,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdatePayment(method) },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                    Text(
                                        text = if (method == PaymentMethod.BELUM_BAYAR) "BELUM" else method.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) PureWhite else st.color,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Catatan: Tombol WhatsApp membuka percakapan pelanggan dengan pesan nota terisi. Anda perlu menekan tombol Kirim di aplikasi WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }

                HorizontalDivider(color = IceBorder)

                // Action Buttons
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            ReceiptAndExportUtil.openWhatsAppReceiptWithOptionalPhoto(
                                context,
                                transaction.customerWhatsapp,
                                receiptText,
                                scalePhotoUri,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PayTunai),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("send_whatsapp_receipt_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (scalePhotoUri != null) "Kirim Nota + Foto Timbangan via WA"
                            else "Teruskan Nota via WhatsApp"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { ReceiptAndExportUtil.copyTextToClipboard(context, transaction.orderNumber, receiptText) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salin Teks")
                        }
                        if (receiptBitmap != null) {
                            OutlinedButton(
                                onClick = { ReceiptAndExportUtil.shareReceiptImage(context, receiptBitmap, transaction.orderNumber) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bagikan Gambar")
                            }
                        }
                    }
                }
            }
        }
    }
}
