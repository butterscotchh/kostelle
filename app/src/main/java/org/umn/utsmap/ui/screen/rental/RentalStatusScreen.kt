package org.umn.utsmap.ui.screen.rental

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.repository.isPendingApplicationStatus
import org.umn.utsmap.ui.components.GuestGateCard
import org.umn.utsmap.ui.components.KostellaBottomBar
import org.umn.utsmap.ui.components.KostellaPullToRefreshBox
import org.umn.utsmap.ui.components.SyncProgressStrip
import org.umn.utsmap.ui.components.SyncStatusPill
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.EarthyBrownDark
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentalStatusScreen(
    viewModel: RentalStatusViewModel = viewModel(),
    onPayClick: (String) -> Unit,
    onDetailClick: (Int) -> Unit,
    onExploreClick: () -> Unit,
    onLoginClick: () -> Unit = {},
    onRegisterClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val isGuest by viewModel.isGuest.collectAsStateWithLifecycle()
    val rentals by viewModel.rentals.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val occupiedRentals = rentals.filter { it.isCurrentlyOccupied }
    var applicationToCancel by remember { mutableStateOf<RentalApplication?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Kos Saya", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = if (isGuest) {
                                "Belum masuk akun"
                            } else {
                                "${rentals.size} pengajuan sewa"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (!isGuest) {
                        SyncStatusPill(
                            isOnline = syncState.isOnline,
                            isSyncing = syncState.isSyncing,
                            isSupabaseConfigured = syncState.isSupabaseConfigured,
                            pendingSyncCount = pendingSyncCount,
                            workState = syncState.workState
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            KostellaBottomBar(selectedTab = 1, onTabSelected = onTabSelected)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (isGuest) {
            GuestGateCard(
                icon = Icons.Default.LockPerson,
                title = "Masuk untuk melihat status sewa",
                description = "Pantau persetujuan pemilik dan kontrak kos Anda di satu tempat. Daftar atau masuk dengan akun Pencari Kos.",
                registerButtonTag = "btn_rental_guest_register",
                loginButtonTag = "btn_rental_guest_login",
                onRegisterClick = onRegisterClick,
                onLoginClick = onLoginClick,
                secondaryActionLabel = "Lanjut Cari Kos",
                onSecondaryActionClick = onExploreClick,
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
                    if (rentals.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HomeWork,
                                    contentDescription = null,
                                    tint = EarthyBrown.copy(alpha = 0.6f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Text("Belum ada pengajuan sewa", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = "Cari kamar yang sesuai, ajukan sewa, dan pantau konfirmasi pemilik langsung dari sini.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onExploreClick,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                                ) {
                                    Text("Cari Kos Sekarang", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 600.dp)
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                if (occupiedRentals.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Kos yang Sedang Ditempati",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = EarthyBrownDark
                            )
                            occupiedRentals.forEach { active ->
                                val app = active.application
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("occupied_kos_card_${app.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MutedGreen.copy(alpha = 0.14f)),
                                    border = BorderStroke(1.dp, MutedGreen.copy(alpha = 0.45f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = app.kosName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = EarthyBrownDark,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MutedGreen
                                            ) {
                                                Text(
                                                    text = "Sedang Ditempati",
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Kamar ${app.roomNumber} · Mulai ${app.startDate} (${app.rentalDuration})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MutedGreenDark
                                        )
                                        if (active.kosAddress.isNotBlank()) {
                                            Text(
                                                text = active.kosAddress,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Riwayat Pengajuan & Sewa (${rentals.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                items(rentals, key = { it.application.id }) { item ->
                    val app = item.application
                    val isPending = isPendingApplicationStatus(app.status)
                    val isRejected = app.status == "Ditolak"
                    val isCancelled = app.status == "Dibatalkan"
                    val isWaitingVerification = item.nextUnpaidInvoice?.status == "Menunggu Verifikasi"
                    val isAllPaid = app.status == "Disetujui" && item.totalInvoicesCount > 0 && item.nextUnpaidInvoice == null

                    val badgeBg = when {
                        isCancelled || isRejected -> TerracottaError.copy(alpha = 0.14f)
                        isPending -> WarmOchre.copy(alpha = 0.16f)
                        item.isCurrentlyOccupied -> MutedGreen.copy(alpha = 0.16f)
                        isAllPaid -> MutedGreen.copy(alpha = 0.16f)
                        else -> EarthyBrown.copy(alpha = 0.14f)
                    }
                    val badgeTextColor = when {
                        isCancelled || isRejected -> TerracottaError
                        isPending -> WarmOchreDark
                        item.isCurrentlyOccupied || isAllPaid -> MutedGreenDark
                        else -> EarthyBrownDark
                    }
                    val badgeText = when {
                        isCancelled -> "Dibatalkan"
                        isRejected -> "Ditolak Pemilik"
                        isPending -> "Pending"
                        item.isCurrentlyOccupied && isAllPaid -> "Sedang Ditempati · Lunas"
                        item.isCurrentlyOccupied -> "Sedang Ditempati"
                        isAllPaid -> "Lunas (${item.paidMonthsCount}/${item.totalInvoicesCount} bln)"
                        item.totalInvoicesCount > 0 -> "Disetujui · ${item.paidMonthsCount}/${item.totalInvoicesCount} Lunas"
                        else -> "Disetujui"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineBorder)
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
                                Text(
                                    text = app.kosName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = badgeText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeTextColor
                                    )
                                }
                            }

                            Text(
                                text = "Kamar ${app.roomNumber} · Mulai ${app.startDate} (${app.rentalDuration})",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Diajukan ${app.submittedAt} · ${app.fullName}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = OutlineBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        isPending -> "Estimasi per bulan (${item.durationMonths} tagihan)"
                                        isCancelled -> if (app.invoiceId.isBlank()) {
                                            "Dibatalkan oleh Anda"
                                        } else {
                                            "Hunian dibatalkan oleh pemilik"
                                        }
                                        isRejected -> "Pengajuan tidak disetujui"
                                        isWaitingVerification -> "Menunggu verifikasi pemilik"
                                        item.nextUnpaidInvoice != null -> "Tagihan ${item.nextUnpaidInvoice.period}"
                                        else -> "Semua tagihan lunas"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatRupiah(item.nextUnpaidInvoice?.totalAmount ?: item.monthlyAmount),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCancelled) TerracottaError else EarthyBrown,
                                    fontSize = 15.sp,
                                    maxLines = 1
                                )
                            }

                            val payTarget = item.nextUnpaidInvoice ?: item.lastInvoice
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onDetailClick(app.kosId) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, OutlineBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = "Detail",
                                        color = EarthyBrown,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isPending) {
                                    OutlinedButton(
                                        onClick = { applicationToCancel = app },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, TerracottaError),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("btn_cancel_application_${app.id}")
                                    ) {
                                        Text(
                                            text = "Batalkan",
                                            color = TerracottaError,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else if (!isRejected && !isCancelled && payTarget != null) {
                                    Button(
                                        onClick = { onPayClick(payTarget.invoiceId) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = when {
                                                isAllPaid -> MutedGreen
                                                isWaitingVerification -> WarmOchreDark
                                                else -> EarthyBrown
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("btn_rental_pay_${payTarget.invoiceId}")
                                    ) {
                                        Text(
                                            text = when {
                                                isAllPaid -> "Bukti Lunas"
                                                isWaitingVerification -> "Status Bayar"
                                                else -> "Bayar Bln ${payTarget.monthIndex}"
                                            },
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
        }
    }

    applicationToCancel?.let { pendingApp ->
        AlertDialog(
            onDismissRequest = { applicationToCancel = null },
            title = {
                Text(
                    text = "Batalkan Pengajuan Sewa?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Pengajuan untuk ${pendingApp.kosName} (Kamar ${pendingApp.roomNumber}) akan dibatalkan dan dihapus dari daftar permintaan pemilik."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelPendingApplication(pendingApp.id)
                            .onSuccess {
                                Toast.makeText(
                                    context,
                                    "Pengajuan sewa dibatalkan",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message ?: "Gagal membatalkan pengajuan",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        applicationToCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaError),
                    modifier = Modifier.testTag("btn_confirm_cancel_application")
                ) {
                    Text("Ya, Batalkan", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { applicationToCancel = null }) {
                    Text("Kembali", color = EarthyBrown)
                }
            }
        )
    }
}
}
