package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.FloatingLaundryBubbles
import com.example.ui.theme.IceBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMist
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SlateMuted
import com.example.util.PinLockUtil
import com.example.util.SoundEffectUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Calm Soft Blue Serenity 4-digit PIN unlock screen shown when PIN lock is enabled.
 * Keeps the existing Google Sign-In session protected without forcing repeated email logins.
 */
@Composable
fun PinLockScreen(
    businessName: String,
    onUnlockSuccess: () -> Unit,
    onForgotPinSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showForgotConfirm by remember { mutableStateOf(false) }
    val shakeX = remember { Animatable(0f) }

    if (showForgotConfirm) {
        AlertDialog(
            onDismissRequest = { showForgotConfirm = false },
            title = { Text("Lupa PIN Kasir?") },
            text = {
                Text(
                    "Untuk keamanan, Anda perlu keluar lalu masuk ulang dengan akun Google pemilik usaha. PIN lama akan dinonaktifkan.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotConfirm = false
                        PinLockUtil.disablePin(context)
                        onForgotPinSignOut()
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pin_forgot_confirm_button"),
                ) {
                    Text("Masuk Ulang Google")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Batal")
                }
            },
        )
    }

    fun handleDigit(digit: String) {
        if (entered.length >= PinLockUtil.PIN_LENGTH) return
        errorMsg = null
        val next = entered + digit
        entered = next
        if (next.length == PinLockUtil.PIN_LENGTH) {
            if (PinLockUtil.verifyPin(context, next)) {
                SoundEffectUtil.playSettingsSaved(context)
                onUnlockSuccess()
            } else {
                errorMsg = "PIN salah, silakan coba lagi."
                scope.launch {
                    listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                        shakeX.animateTo(target, tween(45))
                    }
                    delay(180)
                    entered = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFEAF4FD), SkyMist, PureWhite))),
    ) {
        FloatingLaundryBubbles(tintColor = Color(0xFF38BDF8))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = SkyLight,
                border = BorderStroke(1.5.dp, IceBorder),
                modifier = Modifier.size(68.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Kunci PIN",
                        tint = SkyPrimary,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = businessName.uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NavyDeep,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Masukkan 4 angka PIN kasir",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(26.dp))

            // 4 dot indicators
            Row(
                modifier = Modifier.offset { IntOffset(shakeX.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(PinLockUtil.PIN_LENGTH) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    errorMsg != null && filled -> PayUnpaid
                                    filled -> SkyPrimary
                                    else -> Color(0xFFDBEAFE)
                                }
                            ),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(28.dp)
                    .padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = PayUnpaid,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Numeric keypad (comfortable 68.dp touch targets for Redmi 9C)
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "DEL"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { key ->
                            Surface(
                                shape = CircleShape,
                                color = if (key == "C" || key == "DEL") Color.Transparent else PureWhite,
                                border = if (key == "C" || key == "DEL") null else BorderStroke(1.dp, IceBorder),
                                shadowElevation = if (key == "C" || key == "DEL") 0.dp else 1.dp,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        when (key) {
                                            "C" -> {
                                                entered = ""
                                                errorMsg = null
                                            }
                                            "DEL" -> {
                                                if (entered.isNotEmpty()) {
                                                    entered = entered.dropLast(1)
                                                    errorMsg = null
                                                }
                                            }
                                            else -> handleDigit(key)
                                        }
                                    }
                                    .testTag("pin_key_${key.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (key) {
                                        "DEL" -> Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Hapus angka",
                                            tint = NavyDeep,
                                            modifier = Modifier.size(24.dp),
                                        )
                                        "C" -> Text(
                                            text = "C",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SlateMuted,
                                        )
                                        else -> Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyDeep,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            TextButton(
                onClick = { showForgotConfirm = true },
                modifier = Modifier.heightIn(min = 48.dp).testTag("pin_forgot_button"),
            ) {
                Text(
                    text = "Lupa PIN? Verifikasi Ulang Akun Google",
                    style = MaterialTheme.typography.labelLarge,
                    color = SkyPrimary,
                )
            }
        }
    }
}

/**
 * Clean 2-step dialog to create or change the 4-digit cashier PIN.
 */
@Composable
fun PinSetupDialog(
    isChanging: Boolean,
    onPinSaved: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var firstPin by remember { mutableStateOf("") }
    var currentInput by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun handleDigit(digit: String) {
        if (currentInput.length >= PinLockUtil.PIN_LENGTH) return
        errorMsg = null
        val next = currentInput + digit
        currentInput = next
        if (next.length == PinLockUtil.PIN_LENGTH) {
            if (!confirming) {
                firstPin = next
                currentInput = ""
                confirming = true
            } else {
                if (next == firstPin) {
                    onPinSaved(next)
                } else {
                    errorMsg = "PIN tidak cocok, ulangi dari awal."
                    firstPin = ""
                    currentInput = ""
                    confirming = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    confirming -> "Ulangi PIN Baru"
                    isChanging -> "Ganti PIN Kasir (4 Angka)"
                    else -> "Buat PIN Kasir (4 Angka)"
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NavyDeep,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (confirming) "Masukkan kembali 4 angka yang sama." else "Pilih 4 angka yang mudah diingat untuk membuka aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(PinLockUtil.PIN_LENGTH) { idx ->
                        val filled = idx < currentInput.length
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(if (filled) SkyPrimary else Color(0xFFDBEAFE)),
                        )
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = PayUnpaid, style = MaterialTheme.typography.labelSmall)
                }
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "DEL"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            row.forEach { key ->
                                Surface(
                                    shape = CircleShape,
                                    color = if (key == "C" || key == "DEL") Color.Transparent else SkyMist,
                                    border = if (key == "C" || key == "DEL") null else BorderStroke(1.dp, IceBorder),
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            when (key) {
                                                "C" -> { currentInput = ""; errorMsg = null }
                                                "DEL" -> if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                                                else -> handleDigit(key)
                                            }
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when (key) {
                                            "DEL" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Hapus", tint = NavyDeep, modifier = Modifier.size(18.dp))
                                            "C" -> Text("C", fontWeight = FontWeight.Bold, color = SlateMuted)
                                            else -> Text(key, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NavyDeep)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Batal")
            }
        },
    )
}
