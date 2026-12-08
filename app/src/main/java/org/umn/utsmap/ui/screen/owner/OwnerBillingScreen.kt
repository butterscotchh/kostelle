package org.umn.utsmap.ui.screen.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.R
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.ui.components.KosImagePreview
import org.umn.utsmap.ui.components.KostellaPullToRefreshBox
import org.umn.utsmap.ui.components.OwnerBottomBar
import org.umn.utsmap.ui.components.SyncProgressStrip
import org.umn.utsmap.ui.components.SyncStatusPill
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark
import org.umn.utsmap.util.DateTimeUtils

private val BILLING_FILTERS = listOf("Semua", "Belum dibayar", "Lunas")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerBillingScreen(
    viewModel: OwnerBillingViewModel = viewModel(),
    onTabSelected: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    var showCreateBillSheet by remember { mutableStateOf(false) }
    val totalBilling = (state.totalPaid + state.totalUnpaid).coerceAtLeast(1)
    val paidRatio = (state.totalPaid.toFloat() / totalBilling.toFloat()).coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Tagihan Penghuni", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = "${state.paidCount} lunas · ${state.unpaidCount} belum dibayar",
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
            OwnerBottomBar(selectedTab = 2, onTabSelected = onTabSelected)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateBillSheet = true },
                containerColor = EarthyBrown,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_create_bill")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Buat Tagihan")
            }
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
            KostellaPullToRefreshBox(
                isSyncing = syncState.isSyncing,
                onRefresh = { viewModel.requestManualSync() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Ringkasan Tagihan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Sudah Diterima", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = formatRupiah(state.totalPaid),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = MutedGreenDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Menunggu Pembayaran", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = formatRupiah(state.totalUnpaid),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = WarmOchreDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { paidRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                color = MutedGreen,
                                trackColor = WarmOchre.copy(alpha = 0.2f)
                            )
                            Text(
                                text = "${(paidRatio * 100).toInt()}% tagihan telah lunas",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BILLING_FILTERS.forEach { filter ->
                            FilterChip(
                                selected = state.selectedFilter == filter,
                                onClick = { viewModel.setFilter(filter) },
                                label = {
                                    Text(
                                        text = when (filter) {
                                            "Belum dibayar" -> "Belum dibayar (${state.unpaidCount})"
                                            "Lunas" -> "Riwayat Lunas (${state.paidCount})"
                                            else -> "Semua"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EarthyBrown,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    if (state.invoices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = EarthyBrown.copy(alpha = 0.55f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Text("Belum ada tagihan pada kategori ini", fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(state.invoices, key = { it.invoiceId }) { inv ->
                                OwnerInvoiceCard(
                                    invoice = inv,
                                    onMarkPaid = { viewModel.markPaidByOwner(inv.invoiceId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateBillSheet && state.kosOptions.isNotEmpty()) {
        CreateBillBottomSheet(
            kosOptions = state.kosOptions,
            onDismiss = { showCreateBillSheet = false },
            onSubmit = { kosId, tenantName, roomNumber, period, dueDate, rent, elec, water, laundry ->
                viewModel.createBill(
                    kosId = kosId,
                    tenantName = tenantName,
                    roomNumber = roomNumber,
                    period = period,
                    dueDate = dueDate,
                    rentAmount = rent,
                    electricityFee = elec,
                    waterFee = water,
                    laundryFee = laundry
                )
                showCreateBillSheet = false
            }
        )
    }
}

@Composable
private fun OwnerInvoiceCard(
    invoice: Invoice,
    onMarkPaid: () -> Unit
) {
    val isPaid = invoice.status == "Lunas"
    val isWaitingVerification = invoice.status == "Menunggu Verifikasi"
    val isCancelled = invoice.status == "Dibatalkan"

    val statusBg = when {
        isPaid -> MutedGreen.copy(alpha = 0.16f)
        isCancelled -> TerracottaError.copy(alpha = 0.14f)
        isWaitingVerification -> EarthyBrown.copy(alpha = 0.14f)
        else -> WarmOchre.copy(alpha = 0.16f)
    }
    val statusColor = when {
        isPaid -> MutedGreenDark
        isCancelled -> TerracottaError
        isWaitingVerification -> EarthyBrown
        else -> WarmOchreDark
    }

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
                    Text(text = invoice.tenantName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        text = "${invoice.kosName} · Kamar ${invoice.roomNumber}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = statusBg
                ) {
                    Text(
                        text = invoice.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Text(
                text = "${invoice.invoiceId} · Periode ${invoice.period} (Jatuh tempo ${invoice.dueDate})",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (invoice.paymentProofUri.isNotBlank() && !isCancelled) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = EarthyBrown.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KosImagePreview(
                            imageUri = invoice.paymentProofUri,
                            fallbackResId = R.drawable.kos1,
                            contentDescription = "Bukti transfer ${invoice.tenantName}",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bukti pembayaran diunggah",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EarthyBrown
                            )
                            Text(
                                text = "Periksa dana masuk sebelum menekan Konfirmasi Lunas",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = OutlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatRupiah(invoice.totalAmount),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = when {
                        isPaid -> MutedGreenDark
                        isCancelled -> TerracottaError
                        else -> EarthyBrown
                    }
                )
                when {
                    !isPaid && !isCancelled -> {
                        OutlinedButton(
                            onClick = onMarkPaid,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MutedGreen),
                            modifier = Modifier
                                .height(44.dp)
                                .testTag("btn_owner_mark_paid_${invoice.invoiceId}")
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MutedGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Konfirmasi Lunas",
                                color = MutedGreenDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    isPaid -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MutedGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Terverifikasi",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MutedGreenDark
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "Dibatalkan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TerracottaError
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBillBottomSheet(
    kosOptions: List<Kos>,
    onDismiss: () -> Unit,
    onSubmit: (
        kosId: Int,
        tenantName: String,
        roomNumber: String,
        period: String,
        dueDate: String,
        rentAmount: Int,
        electricityFee: Int,
        waterFee: Int,
        laundryFee: Int
    ) -> Unit
) {
    var selectedKosId by remember { mutableIntStateOf(kosOptions.first().id) }
    val selectedKos = kosOptions.find { it.id == selectedKosId } ?: kosOptions.first()

    var tenantName by remember { mutableStateOf("") }
    var roomNumber by remember { mutableStateOf("A-08") }
    val today = remember { DateTimeUtils.today() }
    var period by remember { mutableStateOf(DateTimeUtils.formatMonthYear(today)) }
    var dueDate by remember { mutableStateOf(DateTimeUtils.formatShortDate(today)) }
    var rentText by remember { mutableStateOf(selectedKos.priceInt.toString()) }
    var elecText by remember { mutableStateOf(selectedKos.electricityFee.toString()) }
    var waterText by remember { mutableStateOf(selectedKos.waterFee.toString()) }
    var laundryText by remember { mutableStateOf(selectedKos.laundryFee.toString()) }

    val total = (rentText.toIntOrNull() ?: 0) +
        (elecText.toIntOrNull() ?: 0) +
        (waterText.toIntOrNull() ?: 0) +
        (laundryText.toIntOrNull() ?: 0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Buat Tagihan Penghuni", fontWeight = FontWeight.Bold, fontSize = 18.sp)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pilih Properti Kos", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    kosOptions.forEach { kos ->
                        FilterChip(
                            selected = kos.id == selectedKosId,
                            onClick = {
                                selectedKosId = kos.id
                                rentText = kos.priceInt.toString()
                                elecText = kos.electricityFee.toString()
                                waterText = kos.waterFee.toString()
                                laundryText = kos.laundryFee.toString()
                            },
                            label = { Text(kos.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EarthyBrown.copy(alpha = 0.14f),
                                selectedLabelColor = EarthyBrown
                            )
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tenantName,
                    onValueChange = { tenantName = it },
                    label = { Text("Nama Penghuni *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("bill_tenant_name")
                )
                OutlinedTextField(
                    value = roomNumber,
                    onValueChange = { roomNumber = it },
                    label = { Text("Kamar *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = period,
                    onValueChange = { period = it },
                    label = { Text("Periode") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Jatuh Tempo") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = rentText,
                    onValueChange = { if (it.all(Char::isDigit)) rentText = it },
                    label = { Text("Sewa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = elecText,
                    onValueChange = { if (it.all(Char::isDigit)) elecText = it },
                    label = { Text("Listrik") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = waterText,
                    onValueChange = { if (it.all(Char::isDigit)) waterText = it },
                    label = { Text("Air") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = laundryText,
                    onValueChange = { if (it.all(Char::isDigit)) laundryText = it },
                    label = { Text("Laundry") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = EarthyBrown.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Tagihan", fontWeight = FontWeight.SemiBold, color = EarthyBrown)
                    Text(formatRupiah(total), fontWeight = FontWeight.ExtraBold, color = EarthyBrown, fontSize = 16.sp)
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        selectedKosId,
                        tenantName,
                        roomNumber,
                        period,
                        dueDate,
                        rentText.toIntOrNull() ?: 0,
                        elecText.toIntOrNull() ?: 0,
                        waterText.toIntOrNull() ?: 0,
                        laundryText.toIntOrNull() ?: 0
                    )
                },
                enabled = tenantName.isNotBlank() && total > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_bill"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
            ) {
                Text("Kirim Tagihan ke Penghuni", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
