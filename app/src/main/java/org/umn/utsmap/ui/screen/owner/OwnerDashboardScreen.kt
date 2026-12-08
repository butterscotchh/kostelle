package org.umn.utsmap.ui.screen.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.R
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.repository.isPendingApplicationStatus
import org.umn.utsmap.ui.components.KosImagePreview
import org.umn.utsmap.ui.components.KostellaPullToRefreshBox
import org.umn.utsmap.ui.components.MessageBanner
import org.umn.utsmap.ui.components.OwnerBottomBar
import org.umn.utsmap.ui.components.SyncProgressStrip
import org.umn.utsmap.ui.components.SyncStatusPill
import org.umn.utsmap.util.ImageStorageHelper
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    viewModel: OwnerDashboardViewModel = viewModel(),
    onTabSelected: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Beranda Mitra", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = "Halo, ${state.ownerName} · ${state.totalProperties} properti kos",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
            OwnerBottomBar(selectedTab = 0, onTabSelected = onTabSelected)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            SyncProgressStrip(
                isSyncing = syncState.isSyncing,
                workState = syncState.workState
            )
            actionError?.let { errorMsg ->
                MessageBanner(
                    message = errorMsg,
                    isError = true,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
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
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EarthyBrown)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Pemasukan Terverifikasi",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MutedGreen.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "Lunas",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = formatRupiah(state.monthlyRevenue),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Menunggu pembayaran: ${formatRupiah(state.pendingRevenue)}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OwnerMetricCard(
                        icon = Icons.Default.Apartment,
                        label = "Total Kamar",
                        value = state.totalRooms.toString(),
                        accent = EarthyBrown,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerMetricCard(
                        icon = Icons.Default.Bed,
                        label = "Terisi",
                        value = state.occupiedRooms.toString(),
                        accent = MutedGreen,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerMetricCard(
                        icon = Icons.Default.MeetingRoom,
                        label = "Tersedia",
                        value = state.availableRooms.toString(),
                        accent = WarmOchre,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ringkasan Pemasukan 4 Bulan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Icon(Icons.Default.Payments, contentDescription = null, tint = EarthyBrown, modifier = Modifier.size(18.dp))
                        }

                        val maxVal = (state.cashflowPoints.maxOfOrNull { it.incomeAmount } ?: 1).coerceAtLeast(1)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            val barCount = state.cashflowPoints.size.coerceAtLeast(1)
                            val slotWidth = size.width / barCount
                            val barWidth = slotWidth * 0.45f
                            state.cashflowPoints.forEachIndexed { index, point ->
                                val ratio = point.incomeAmount.toFloat() / maxVal.toFloat()
                                val barHeight = (size.height - 12.dp.toPx()) * ratio
                                val x = slotWidth * index + (slotWidth - barWidth) / 2f
                                val y = size.height - barHeight
                                val isLatest = index == barCount - 1
                                drawRoundRect(
                                    color = if (isLatest) MutedGreen else EarthyBrown.copy(alpha = 0.72f),
                                    topLeft = Offset(x, y),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            state.cashflowPoints.forEach { point ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(point.monthLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(
                                        text = "${point.incomeAmount / 1_000_000}.${(point.incomeAmount % 1_000_000) / 100_000}jt",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                val pendingCount = state.incomingApplications.count { isPendingApplicationStatus(it.status) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pengajuan Sewa Masuk (${state.incomingApplications.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (pendingCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WarmOchre.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$pendingCount pending",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WarmOchreDark
                            )
                        }
                    }
                }
            }

            if (state.incomingApplications.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text(
                            text = "Belum ada pengajuan sewa masuk.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(state.incomingApplications, key = { it.id }) { app ->
                    OwnerApplicationCard(
                        app = app,
                        onApprove = { viewModel.approveApplication(app.id) },
                        onReject = { viewModel.rejectApplication(app.id) }
                    )
                }
            }
            }
        }
    }
}
}

@Composable
private fun OwnerMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(text = value, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OwnerApplicationCard(
    app: RentalApplication,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val isPending = isPendingApplicationStatus(app.status)
    val displayStatus = if (isPending) "Pending" else app.status
    val statusBg = when {
        app.status == "Disetujui" -> MutedGreen.copy(alpha = 0.16f)
        app.status == "Ditolak" || app.status == "Dibatalkan" -> TerracottaError.copy(alpha = 0.14f)
        else -> WarmOchre.copy(alpha = 0.16f)
    }
    val statusTextColor = when {
        app.status == "Disetujui" -> MutedGreenDark
        app.status == "Ditolak" || app.status == "Dibatalkan" -> TerracottaError
        else -> WarmOchreDark
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = app.fullName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        text = "${app.kosName} · Kamar ${app.roomNumber}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusBg
                ) {
                    Text(
                        text = displayStatus,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusTextColor
                    )
                }
            }

            Text(
                text = "Durasi: ${app.rentalDuration} · Mulai ${app.startDate}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (app.notes.isNotBlank()) {
                Text(
                    text = "Catatan: ${app.notes}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (app.ktpImageUri.isNotBlank()) {
                if (ImageStorageHelper.isPdfFile(app.ktpImageUri)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EarthyBrown.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Lampiran KTP PDF",
                                tint = EarthyBrown,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "KTP terlampir (${ImageStorageHelper.extractFileName(app.ktpImageUri)})",
                                fontSize = 11.sp,
                                color = EarthyBrown,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KosImagePreview(
                            imageUri = app.ktpImageUri,
                            fallbackResId = R.drawable.kos1,
                            contentDescription = "Lampiran KTP ${app.fullName}",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                tint = EarthyBrown,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Foto KTP terlampir",
                                fontSize = 11.sp,
                                color = EarthyBrown,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (isPending) {
                HorizontalDivider(color = OutlineBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_reject_${app.id}"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TerracottaError)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = null,
                            tint = TerracottaError,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Tolak", color = TerracottaError, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_approve_${app.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MutedGreen)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("ACC & Tagih", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
