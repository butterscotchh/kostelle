package org.umn.utsmap.ui.screen.rental

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.LockPerson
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.ui.components.GuestGateCard
import org.umn.utsmap.ui.components.KostellaBottomBar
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
    val isGuest by viewModel.isGuest.collectAsStateWithLifecycle()
    val rentals by viewModel.rentals.collectAsStateWithLifecycle()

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
        } else if (rentals.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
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
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(rentals, key = { it.application.id }) { item ->
                    val app = item.application
                    val isPendingAcc = app.status == "Menunggu ACC"
                    val isRejected = app.status == "Ditolak"
                    val isAllPaid = app.status == "Disetujui" && item.totalInvoicesCount > 0 && item.nextUnpaidInvoice == null

                    val badgeBg = when {
                        isRejected -> TerracottaError.copy(alpha = 0.14f)
                        isPendingAcc -> WarmOchre.copy(alpha = 0.16f)
                        isAllPaid -> MutedGreen.copy(alpha = 0.16f)
                        else -> EarthyBrown.copy(alpha = 0.14f)
                    }
                    val badgeTextColor = when {
                        isRejected -> TerracottaError
                        isPendingAcc -> WarmOchreDark
                        isAllPaid -> MutedGreenDark
                        else -> EarthyBrownDark
                    }
                    val badgeText = when {
                        isRejected -> "Ditolak Pemilik"
                        isPendingAcc -> "Menunggu ACC"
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isPendingAcc -> "Estimasi per bulan (${item.durationMonths} tagihan)"
                                            isRejected -> "Pengajuan tidak disetujui"
                                            item.nextUnpaidInvoice != null -> "Tagihan ${item.nextUnpaidInvoice.period}"
                                            else -> "Semua tagihan lunas"
                                        },
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatRupiah(item.nextUnpaidInvoice?.totalAmount ?: item.monthlyAmount),
                                        fontWeight = FontWeight.Bold,
                                        color = EarthyBrown,
                                        fontSize = 15.sp
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onDetailClick(app.kosId) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, OutlineBorder)
                                    ) {
                                        Text("Detail", color = EarthyBrown)
                                    }
                                    val payTarget = item.nextUnpaidInvoice ?: item.lastInvoice
                                    if (!isPendingAcc && !isRejected && payTarget != null) {
                                        Button(
                                            onClick = { onPayClick(payTarget.invoiceId) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isAllPaid) MutedGreen else EarthyBrown
                                            ),
                                            modifier = Modifier.testTag("btn_rental_pay_${payTarget.invoiceId}")
                                        ) {
                                            Text(
                                                text = if (isAllPaid) "Bukti Lunas" else "Bayar Bln ${payTarget.monthIndex}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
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
