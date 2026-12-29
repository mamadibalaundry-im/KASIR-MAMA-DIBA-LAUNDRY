package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessIdentity
import com.example.ui.components.EasterEggQuoteBanner
import com.example.ui.theme.PayTunai
import com.example.ui.theme.PayTunaiBg
import com.example.ui.theme.PayUnpaid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted

private val MorePageBg = Color(0xFFF3F6FB)
private val MoreCardBorder = Color(0xFFD8E0EC)
private val MoreBluePrimary = Color(0xFF475569)
private val MoreNavy = Color(0xFF1E293B)
private val MoreIconBg = Color(0xFFEDF2F8)

@Composable
fun MoreScreen(
    identity: BusinessIdentity,
    isOnline: Boolean,
    isDesktopLayout: Boolean,
    onOpenCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MorePageBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // White Identity Top Card matching reference image
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MoreCardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = identity.name.uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MoreNavy,
                    )
                    Text(
                        text = identity.slogan.trimEnd('.'),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = if (isOnline) PayTunaiBg else Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(50.dp),
                        ) {
                            Text(
                                text = if (isOnline) "DATA BERSAMA" else "OFFLINE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isOnline) PayTunai else Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = if (isDesktopLayout) "DESKTOP" else "HP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SlateMuted,
                        )
                    }
                }
            }
        }

        // Easter Egg Quote Banner
        item {
            EasterEggQuoteBanner(
                accentColor = MoreBluePrimary,
                borderColor = MoreCardBorder,
            )
        }

        // Heading
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Menu Lainnya",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MoreBluePrimary,
                )
                Text(
                    text = "Pengelolaan dan pengaturan aplikasi ${identity.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
            }
        }

        // Section 1: PENGELOLAAN (Pelanggan, Laporan)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MoreCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "PENGELOLAAN",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MoreNavy,
                    )
                    MoreSubMenuRow(
                        icon = Icons.Filled.PeopleOutline,
                        title = "Pelanggan",
                        subtitle = "Data pelanggan, member, dan riwayat transaksi.",
                        onClick = onOpenCustomers,
                        testTag = "more_customers_card",
                    )
                    MoreSubMenuRow(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        title = "Laporan",
                        subtitle = "Keuangan, aktivitas usaha, dan laporan investor.",
                        onClick = onOpenReports,
                        testTag = "more_reports_card",
                    )
                }
            }
        }

        // Section 2: PENGATURAN APLIKASI (Pengaturan)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, MoreCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "PENGATURAN APLIKASI",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MoreNavy,
                    )
                    MoreSubMenuRow(
                        icon = Icons.Filled.Settings,
                        title = "Pengaturan",
                        subtitle = "Identitas laundry, nota, notifikasi, Google Sheet, dan backup.",
                        onClick = onOpenSettings,
                        testTag = "more_settings_card",
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PayUnpaid),
                border = BorderStroke(1.dp, PayUnpaid.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("more_sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MoreSubMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MorePageBg,
        border = BorderStroke(1.dp, MoreCardBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoreIconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MoreBluePrimary, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MoreNavy,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SlateMuted)
        }
    }
}
