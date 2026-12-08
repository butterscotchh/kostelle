package org.umn.utsmap.ui.screen.payment

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.TextButton
import kotlinx.coroutines.launch
import org.umn.utsmap.R
import org.umn.utsmap.ui.components.KosImagePreview
import org.umn.utsmap.ui.components.rememberImageUploadLauncher
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.EarthyBrownDark
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.WarmOchre
import org.umn.utsmap.ui.theme.WarmOchreDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    viewModel: PaymentViewModel = viewModel(),
    onBackClick: () -> Unit,
    onPaymentSuccess: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val inv = viewModel.invoice
    val isPaid = viewModel.paymentStatus == "Lunas"
    val isWaitingVerification = viewModel.paymentStatus == "Menunggu Verifikasi"
    val isCancelled = viewModel.paymentStatus == "Dibatalkan"
    val canPay = !isPaid && !isWaitingVerification && !isCancelled

    val pickProofImage = rememberImageUploadLauncher(
        folder = "payments",
        prefix = "proof_${inv.invoiceId}",
        errorMessage = "Gagal memproses bukti pembayaran"
    ) { uploaded ->
        viewModel.updatePaymentProofUri(uploaded.displayPathOrUrl)
        Toast.makeText(context, "Bukti pembayaran siap dilampirkan", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pembayaran Tagihan", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = "${inv.period} · Jatuh tempo ${inv.dueDate}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("payment_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = {
                            Toast.makeText(context, "Mengirim konfirmasi pembayaran...", Toast.LENGTH_SHORT).show()
                            viewModel.payNow(onSuccess = onPaymentSuccess)
                        },
                        enabled = !viewModel.isLoading && canPay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_bayar_sekarang"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isPaid -> MutedGreen
                                isWaitingVerification -> WarmOchreDark
                                else -> EarthyBrown
                            },
                            disabledContainerColor = when {
                                isPaid -> MutedGreen.copy(alpha = 0.7f)
                                isWaitingVerification -> WarmOchreDark.copy(alpha = 0.8f)
                                else -> OutlineBorder
                            }
                        )
                    ) {
                        when {
                            viewModel.isLoading -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = "Mengirim...", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            isPaid -> {
                                Text(text = "Tagihan Lunas", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            isWaitingVerification -> {
                                Text(text = "Menunggu Verifikasi Pemilik", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            isCancelled -> {
                                Text(text = "Tagihan Dibatalkan", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            else -> {
                                Text(
                                    text = "Kirim Pembayaran · ${formatRupiah(inv.totalAmount)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = when {
                    isWaitingVerification -> WarmOchre.copy(alpha = 0.16f)
                    else -> MutedGreen.copy(alpha = 0.14f)
                }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isWaitingVerification) Icons.Default.Info else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (isWaitingVerification) WarmOchreDark else MutedGreen
                    )
                    Text(
                        text = when {
                            isPaid -> "Pembayaran ${inv.kosName} (Kamar ${inv.roomNumber}) telah dikonfirmasi dan berstatus Lunas."
                            isWaitingVerification -> "Bukti pembayaran sudah dikirim. Menunggu konfirmasi lunas dari pemilik kos."
                            isCancelled -> "Tagihan ini telah dibatalkan karena hunian kamar dikosongkan."
                            else -> "Pengajuan ${inv.tenantName} disetujui. Kamar ${inv.roomNumber} di ${inv.kosName} siap ditempati (${inv.period})."
                        },
                        fontSize = 12.sp,
                        color = if (isWaitingVerification) WarmOchreDark else MutedGreenDark,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = inv.invoiceId, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (viewModel.paymentStatus) {
                                "Menunggu Verifikasi" -> EarthyBrown.copy(alpha = 0.14f)
                                "Lunas" -> MutedGreen.copy(alpha = 0.16f)
                                else -> WarmOchre.copy(alpha = 0.16f)
                            }
                        ) {
                            Text(
                                text = viewModel.paymentStatus,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (viewModel.paymentStatus) {
                                    "Menunggu Verifikasi" -> EarthyBrownDark
                                    "Lunas" -> MutedGreenDark
                                    else -> WarmOchreDark
                                }
                            )
                        }
                    }

                    Text(
                        text = "${inv.kosName} · Kamar ${inv.roomNumber}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Periode ${inv.period} · Jatuh tempo ${inv.dueDate}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = OutlineBorder)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sewa kamar", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text(formatRupiah(inv.rentAmount), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Listrik (tarif tetap)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text(formatRupiah(inv.electricityFee), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Air", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text(formatRupiah(inv.waterFee), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Laundry 5 kg", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text(formatRupiah(inv.laundryFee), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = OutlineBorder)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Pembayaran", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = formatRupiah(inv.totalAmount),
                            fontWeight = FontWeight.Bold,
                            color = EarthyBrown,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Metode Pembayaran", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                PrimaryTabRow(
                    selectedTabIndex = viewModel.selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = EarthyBrown
                ) {
                    Tab(
                        selected = viewModel.selectedTab == 0,
                        onClick = { viewModel.selectTab(0) },
                        text = { Text("BCA Virtual Account", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = viewModel.selectedTab == 1,
                        onClick = { viewModel.selectTab(1) },
                        text = { Text("QRIS", fontWeight = FontWeight.SemiBold) }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (viewModel.selectedTab == 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(text = "BCA Virtual Account", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Nomor Virtual Account", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(inv.vaNumber, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EarthyBrown)
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("va_number", inv.vaNumber)))
                                        }
                                        Toast.makeText(context, "Nomor VA disalin", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Salin Kode", color = EarthyBrown)
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = "Bayar dengan QRIS", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Image(
                                painter = painterResource(id = R.drawable.qris),
                                contentDescription = "QRIS Pembayaran",
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Text(
                                text = "Pindai kode QR melalui aplikasi bank atau dompet digital pilihan Anda.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Bukti Pembayaran (Opsional)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (viewModel.paymentProofUri.isNotBlank()) {
                        KosImagePreview(
                            imageUri = viewModel.paymentProofUri,
                            fallbackResId = R.drawable.qris,
                            contentDescription = "Preview Bukti Pembayaran",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (canPay) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = pickProofImage,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_upload_payment_proof"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EarthyBrown)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = EarthyBrown,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (viewModel.paymentProofUri.isBlank()) "Upload Bukti Transfer / QRIS" else "Ganti Bukti Pembayaran",
                                    color = EarthyBrown,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                            if (viewModel.paymentProofUri.isNotBlank()) {
                                TextButton(onClick = { viewModel.updatePaymentProofUri("") }) {
                                    Text("Hapus", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            }
                        }
                    } else if (viewModel.paymentProofUri.isBlank()) {
                        Text(
                            text = if (isWaitingVerification) {
                                "Konfirmasi pembayaran dikirim tanpa lampiran gambar."
                            } else {
                                "Pembayaran telah diproses tanpa lampiran gambar."
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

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
                        text = "Setelah mengirim pembayaran, pemilik kos akan memverifikasi dan mengonfirmasi status lunas tagihan Anda.",
                        fontSize = 12.sp,
                        color = EarthyBrown,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
