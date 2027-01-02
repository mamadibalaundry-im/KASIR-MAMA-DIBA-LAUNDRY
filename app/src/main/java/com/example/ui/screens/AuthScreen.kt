package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AUTHORIZED_EMAIL
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.IceBorder
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PayUnpaidBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyMist
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Stay on interactive sign-in screen */ },
            scope = scope,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkyLight, SkyMist, PureWhite)
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Hero Banner
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                color = PureWhite,
                border = BorderStroke(1.dp, IceBorder),
            ) {
                Box {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.laundry_hero_banner_1798471734769)
                    } else null
                    AsyncImage(
                        model = R.drawable.laundry_hero_banner_1798471734769,
                        contentDescription = "Ilustrasi Mama Diba Laundry",
                        placeholder = previewPainter,
                        error = previewPainter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        contentScale = ContentScale.Crop,
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, NavyDeep.copy(alpha = 0.85f))
                                )
                            )
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Text(
                            text = "MAMA DIBA LAUNDRY",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PureWhite,
                        )
                        Text(
                            text = "Laundry Rumahan Rasa Bintang 5.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SkyLight,
                        )
                    }
                }
            }

            // Login Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, IceBorder),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, IceBorder),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.mama_diba_logo_v2_1798562129833),
                            contentDescription = "Logo Mama Diba Laundry",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp),
                        )
                    }
                    Text(
                        text = "Sistem Kasir Digital",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyDeep,
                    )
                    Text(
                        text = "Masuk menggunakan akun pemilik atau email keluarga/kasir yang sudah diizinkan untuk menyinkronkan data kasir secara real-time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        textAlign = TextAlign.Center,
                    )

                    Surface(
                        color = SkyMist,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, IceBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = AUTHORIZED_EMAIL,
                                style = MaterialTheme.typography.labelLarge,
                                color = NavyDeep,
                            )
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = PayUnpaidBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = PayUnpaid,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            errorMsg = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                },
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Menghubungkan...")
                        } else {
                            Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Masuk dengan Google")
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Database Bersama • Cloud Firestore Real-Time",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }
            }

            Text(
                text = "Kp Hijrah Sawah Dalam RT 7 RW 4 No.117\nPanunggangan Utara • 06.00–20.00 WIB",
                style = MaterialTheme.typography.bodySmall,
                color = SlateText,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun UnauthorizedAccountScreen(
    currentEmail: String,
    deviceModel: String = "",
    requestStatus: String? = "PENDING",
    isSubmittingRequest: Boolean = false,
    requestError: String? = null,
    onResubmitRequest: () -> Unit = {},
    onRetry: () -> Unit = {},
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val isRejected = requestStatus == "REJECTED"
    val isPending = requestStatus == "PENDING" || requestStatus == null
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyMist)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PureWhite,
            border = BorderStroke(
                1.dp,
                if (isRejected) PayUnpaid.copy(alpha = 0.35f) else SkyPrimary.copy(alpha = 0.35f)
            ),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isRejected) PayUnpaidBg else SkyLight,
                ) {
                    if (isPending && !isRejected) {
                        Box(
                            modifier = Modifier.padding(14.dp).size(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = SkyPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Permintaan ditolak",
                            tint = PayUnpaid,
                            modifier = Modifier.padding(14.dp).size(32.dp),
                        )
                    }
                }
                Text(
                    text = when {
                        isRejected -> "Permintaan Ditolak"
                        requestStatus == "APPROVED" -> "Akses Diizinkan, Memuat..."
                        else -> "Menunggu ACC Pemilik"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = NavyDeep,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SkyMist,
                    border = BorderStroke(1.dp, IceBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = currentEmail,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = NavyDeep,
                            textAlign = TextAlign.Center,
                        )
                        if (deviceModel.isNotBlank()) {
                            Text(
                                text = deviceModel,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                Text(
                    text = when {
                        isRejected -> "Pemilik ($AUTHORIZED_EMAIL) belum mengizinkan akun ini masuk ke kasir. Jika ini HP keluarga/kasir, tekan \"Minta Izin Ulang\"."
                        requestStatus == "APPROVED" -> "Izin sudah disetujui! Sedang membuka halaman kasir..."
                        else -> "Notifikasi izin otomatis sudah dikirim ke HP pemilik ($AUTHORIZED_EMAIL).\n\nMinta pemilik membuka aplikasi Mama Diba Laundry lalu ketuk tombol \"ACC\". Layar ini akan otomatis masuk sendiri tanpa perlu mengetik apa pun."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateText,
                    textAlign = TextAlign.Center,
                )
                if (!requestError.isNullOrBlank()) {
                    Surface(
                        color = PayUnpaidBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = requestError,
                            style = MaterialTheme.typography.bodySmall,
                            color = PayUnpaid,
                            modifier = Modifier.padding(10.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (isRejected || !isPending) {
                    Button(
                        onClick = onResubmitRequest,
                        enabled = !isSubmittingRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unauthorized_resubmit_button"),
                    ) {
                        Text(if (isSubmittingRequest) "Mengirim..." else "Minta Izin Ulang")
                    }
                } else {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unauthorized_retry_button"),
                    ) {
                        Text("Cek Status ACC Sekarang")
                    }
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Email Kasir", currentEmail))
                        android.widget.Toast.makeText(context, "Email disalin: $currentEmail", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unauthorized_copy_email_button"),
                ) {
                    Text("Salin Email Saya")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("unauthorized_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar & Ganti Akun")
                }
            }
        }
    }
}
