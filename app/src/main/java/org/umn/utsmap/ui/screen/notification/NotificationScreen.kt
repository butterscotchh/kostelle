package org.umn.utsmap.ui.screen.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.ui.components.GuestGateCard
import org.umn.utsmap.ui.components.KostellaBottomBar
import org.umn.utsmap.ui.components.KostellaPullToRefreshBox
import org.umn.utsmap.ui.components.NotificationCard
import org.umn.utsmap.ui.components.NotificationPermissionPromptCard
import org.umn.utsmap.ui.components.SyncProgressStrip
import org.umn.utsmap.ui.components.SyncStatusPill
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark

private val TENANT_BILL_FILTERS = listOf("Semua", "Belum dibayar", "Lunas")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel = viewModel(),
    onPayInvoiceClick: (String) -> Unit = {},
    onLoginClick: () -> Unit = {},
    onRegisterClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val isGuest by viewModel.isGuest.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val currentUserName by viewModel.currentUserName.collectAsStateWithLifecycle()
    val activeBill by viewModel.activeUnpaidInvoice.collectAsStateWithLifecycle()
    val monthlyInvoices by viewModel.filteredInvoices.collectAsStateWithLifecycle()
    val allInvoicesCount by viewModel.totalInvoiceCount.collectAsStateWithLifecycle()
    val paidInvoicesCount by viewModel.paidInvoiceCount.collectAsStateWithLifecycle()
    val unpaidInvoicesCount by viewModel.unpaidInvoiceCount.collectAsStateWithLifecycle()
    val notifications by viewModel.myNotifications.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Tagihan & Aktivitas", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = currentUserName,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    SyncStatusPill(
                        isOnline = syncState.isOnline,
                        isSyncing = syncState.isSyncing,
                        isSupabaseConfigured = syncState.isSupabaseConfigured,
                        pendingSyncCount = pendingSyncCount,
                        workState = syncState.workState
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            KostellaBottomBar(
                selectedTab = 2,
                onTabSelected = onTabSelected
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (isGuest) {
            GuestGateCard(
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                title = "Masuk untuk melihat tagihan",
                description = "Tagihan sewa bulanan, bukti pembayaran lunas, dan notifikasi konfirmasi pemilik akan muncul setelah Anda masuk.",
                registerButtonTag = "btn_notif_guest_register",
                loginButtonTag = "btn_notif_guest_login",
                onRegisterClick = onRegisterClick,
                onLoginClick = onLoginClick,
                modifier = Modifier.padding(paddingValues)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                SyncProgressStrip(
                    isSyncing = syncState.isSyncing,
                    workState = syncState.workState
                )
                KostellaPullToRefreshBox(
                    isSyncing = syncState.isSyncing,
                    onRefresh = { viewModel.requestManualSync() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                    item {
                        NotificationPermissionPromptCard()
                    }
                    item {
                    if (activeBill != null) {
                        val bill = activeBill!!
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EarthyBrown)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.White.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = bill.period,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = TerracottaError.copy(alpha = 0.36f)
                                    ) {
                                        Text(
                                            text = "Jatuh tempo ${bill.dueDate}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Text(
                                    text = formatRupiah(bill.totalAmount),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "${bill.invoiceId} · ${bill.kosName}, Kamar ${bill.roomNumber}",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                val isAwaitingVerify = bill.status == "Menunggu Verifikasi"
                                Button(
                                    onClick = { onPayInvoiceClick(bill.invoiceId) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = EarthyBrown
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_pay_active_bill")
                                ) {
                                    Text(
                                        text = if (isAwaitingVerify) "Menunggu Verifikasi Pemilik" else "Bayar Tagihan Ini",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MutedGreen.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MutedGreen,
                                    modifier = Modifier.size(32.dp)
                                )
                                Column {
                                    Text(
                                        text = if (allInvoicesCount == 0) "Belum ada tagihan sewa" else "Semua tagihan lunas",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MutedGreenDark
                                    )
                                    Text(
                                        text = if (allInvoicesCount == 0) {
                                            "Ajukan sewa kos dan tunggu konfirmasi pemilik agar tagihan bulanan terbit."
                                        } else {
                                            "Tidak ada tagihan jatuh tempo saat ini."
                                        },
                                        fontSize = 12.sp,
                                        color = MutedGreenDark
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = EarthyBrown.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = EarthyBrown)
                            Text(
                                text = "Setiap bulan sewa dicatat sebagai tagihan terpisah dengan tanggal jatuh tempo bulanan.",
                                fontSize = 12.sp,
                                color = EarthyBrown,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TENANT_BILL_FILTERS.forEach { filter ->
                            val label = when (filter) {
                                "Belum dibayar" -> "Belum dibayar ($unpaidInvoicesCount)"
                                "Lunas" -> "Lunas ($paidInvoicesCount)"
                                else -> "Semua ($allInvoicesCount)"
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { viewModel.setFilter(filter) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EarthyBrown,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Daftar Tagihan Bulanan (${monthlyInvoices.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                if (monthlyInvoices.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Text(
                                text = "Belum ada tagihan pada filter ini.",
                                modifier = Modifier.padding(16.dp),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(monthlyInvoices, key = { it.invoiceId }) { inv ->
                        TenantMonthlyInvoiceCard(
                            invoice = inv,
                            onPayClick = { onPayInvoiceClick(inv.invoiceId) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Riwayat Aktivitas (${notifications.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                if (notifications.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = EarthyBrown.copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Belum ada aktivitas akun", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(notifications, key = { "${it.id}_${it.type}_${it.isPaid}" }) { item ->
                        NotificationCard(
                            item = item,
                            onClick = if (!item.isPaid && item.type == "BILL" && item.id.startsWith("INV-")) {
                                { onPayInvoiceClick(item.id) }
                            } else {
                                null
                            }
                        )
                    }
                }
                }
                }
            }
        }
    }
}

@Composable
private fun TenantMonthlyInvoiceCard(
    invoice: Invoice,
    onPayClick: () -> Unit
) {
    val isPaid = invoice.status == "Lunas"
    val isWaitingVerification = invoice.status == "Menunggu Verifikasi"
    val isCancelled = invoice.status == "Dibatalkan"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = invoice.period, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        text = "${invoice.kosName} · Kamar ${invoice.roomNumber}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when {
                        isPaid -> MutedGreen.copy(alpha = 0.16f)
                        isCancelled -> TerracottaError.copy(alpha = 0.14f)
                        isWaitingVerification -> EarthyBrown.copy(alpha = 0.14f)
                        else -> WarmOchre.copy(alpha = 0.16f)
                    }
                ) {
                    Text(
                        text = invoice.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isPaid -> MutedGreenDark
                            isCancelled -> TerracottaError
                            isWaitingVerification -> EarthyBrown
                            else -> WarmOchreDark
                        }
                    )
                }
            }

            Text(
                text = "${invoice.invoiceId} · Jatuh tempo ${invoice.dueDate}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = OutlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRupiah(invoice.totalAmount),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = when {
                        isPaid -> MutedGreenDark
                        isCancelled -> TerracottaError
                        else -> EarthyBrown
                    }
                )
                if (!isCancelled) {
                    Button(
                        onClick = onPayClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isPaid -> MutedGreen
                                isWaitingVerification -> WarmOchreDark
                                else -> EarthyBrown
                            }
                        ),
                        modifier = Modifier.testTag("btn_tenant_pay_${invoice.invoiceId}")
                    ) {
                        Text(
                            text = when {
                                isPaid -> "Bukti Lunas"
                                isWaitingVerification -> "Status Bayar"
                                else -> "Bayar"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}