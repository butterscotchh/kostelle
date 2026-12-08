package org.umn.utsmap.ui.screen.application

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.R
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.ui.components.KosImagePreview
import org.umn.utsmap.ui.components.KosPhoto
import org.umn.utsmap.ui.components.MessageBanner
import org.umn.utsmap.ui.components.rememberCameraCaptureLauncher
import org.umn.utsmap.ui.components.rememberDocumentUploadLauncher
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.util.DateTimeUtils
import org.umn.utsmap.util.ImageStorageHelper

private val RENTAL_DURATIONS = listOf("1 Bulan", "3 Bulan", "6 Bulan", "12 Bulan")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApplicationScreen(
    viewModel: ApplicationViewModel = viewModel(),
    onBackClick: () -> Unit,
    onSubmitSuccess: () -> Unit
) {
    val context = LocalContext.current
    val selectedKos = viewModel.selectedKos
    var showDatePicker by remember { mutableStateOf(false) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val pickKtpFile = rememberDocumentUploadLauncher(
        folder = "ktp",
        prefix = "ktp",
        errorMessage = "Gagal memproses file KTP"
    ) { uploaded ->
        cameraPermissionDenied = false
        viewModel.updateKtpImageUri(uploaded.displayPathOrUrl)
        Toast.makeText(context, "File KTP siap dilampirkan", Toast.LENGTH_SHORT).show()
    }

    val captureKtpPhoto = rememberCameraCaptureLauncher(
        folder = "ktp",
        prefix = "ktp_cam",
        errorMessage = "Gagal menyimpan foto KTP dari kamera",
        onPermissionDenied = {
            cameraPermissionDenied = true
            Toast.makeText(
                context,
                "Izin kamera ditolak. Anda masih bisa memilih file dari perangkat.",
                Toast.LENGTH_SHORT
            ).show()
        }
    ) { uploaded ->
        cameraPermissionDenied = false
        viewModel.updateKtpImageUri(uploaded.displayPathOrUrl)
        Toast.makeText(context, "Foto KTP dari kamera siap dilampirkan", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ajukan Sewa Kos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(selectedKos.name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("application_back_btn")) {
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
                            viewModel.submitApplication {
                                Toast.makeText(
                                    context,
                                    "Pengajuan sewa dikirim (Pending konfirmasi pemilik kos).",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onSubmitSuccess()
                            }
                        },
                        enabled = viewModel.isFormValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_kirim_pengajuan"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EarthyBrown,
                            disabledContainerColor = OutlineBorder
                        )
                    ) {
                        Text(
                            text = if (viewModel.hasPendingApplication) "Pengajuan Pending Aktif" else "Kirim Pengajuan Sewa",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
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
            val pendingApp = viewModel.activePendingApplication
            if (pendingApp != null) {
                MessageBanner(
                    message = "Anda masih memiliki pengajuan Pending untuk ${pendingApp.kosName} (${pendingApp.roomNumber}). Tunggu konfirmasi pemilik sebelum mengajukan sewa baru.",
                    isError = true
                )
            } else if (viewModel.submitError != null) {
                MessageBanner(
                    message = viewModel.submitError.orEmpty(),
                    isError = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepItem(step = "1", title = "Isi Data", active = true)
                HorizontalDivider(modifier = Modifier.width(30.dp), color = EarthyBrown)
                StepItem(step = "2", title = "Konfirmasi Pemilik", active = false)
                HorizontalDivider(modifier = Modifier.width(30.dp), color = OutlineBorder)
                StepItem(step = "3", title = "Bayar Tagihan", active = false)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KosPhoto(
                        kosId = selectedKos.id,
                        imageRes = selectedKos.imageRes,
                        imageUri = selectedKos.imageUri,
                        contentDescription = selectedKos.name,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = selectedKos.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = "${selectedKos.roomType} · ${formatRupiah(selectedKos.priceInt)} / bulan",
                            fontSize = 13.sp,
                            color = EarthyBrown,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Total per bulan: ${formatRupiah(viewModel.monthlyTotal)} (termasuk utilitas)",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Durasi ${viewModel.rentalDuration}: ${viewModel.durationMonths} tagihan bulanan setelah disetujui",
                            fontSize = 11.sp,
                            color = EarthyBrown
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Data Penghuni", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                OutlinedTextField(
                    value = viewModel.fullName,
                    onValueChange = { viewModel.updateFullName(it) },
                    label = { Text("Nama Lengkap *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_full_name"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = viewModel.phoneNumber,
                    onValueChange = { viewModel.updatePhoneNumber(it) },
                    label = { Text("Nomor WhatsApp *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_phone"),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = viewModel.phoneNumber.isNotEmpty() && !viewModel.isPhoneValid,
                    supportingText = {
                        if (viewModel.phoneNumber.isNotEmpty() && !viewModel.isPhoneValid) {
                            Text("Minimal 9 digit angka", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = viewModel.email,
                    onValueChange = { viewModel.updateEmail(it) },
                    label = { Text("Alamat Email *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_email"),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = !viewModel.isEmailValid,
                    supportingText = {
                        if (!viewModel.isEmailValid) {
                            Text("Format email tidak valid", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Durasi Sewa", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RENTAL_DURATIONS.forEach { dur ->
                            FilterChip(
                                selected = viewModel.rentalDuration == dur,
                                onClick = { viewModel.updateRentalDuration(dur) },
                                label = { Text(dur) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EarthyBrown.copy(alpha = 0.14f),
                                    selectedLabelColor = EarthyBrown
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = viewModel.startDate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Mulai Ngekos") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_start_date"),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = "Pilih tanggal mulai")
                            }
                        },
                        singleLine = true
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                OutlinedTextField(
                    value = viewModel.notes,
                    onValueChange = { viewModel.updateNotes(it) },
                    label = { Text("Catatan untuk Pemilik (Opsional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Lampiran Identitas / KTP (Opsional)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Pilih file gambar/PDF dari perangkat atau ambil langsung dengan kamera.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cameraPermissionDenied) {
                        MessageBanner(
                            message = "Izin kamera ditolak. Aktifkan izin kamera di pengaturan perangkat atau gunakan tombol Pilih File.",
                            isError = true
                        )
                    }
                    if (viewModel.ktpImageUri.isNotBlank()) {
                        if (ImageStorageHelper.isPdfFile(viewModel.ktpImageUri)) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = EarthyBrown.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, OutlineBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PictureAsPdf,
                                        contentDescription = "Dokumen KTP PDF",
                                        tint = EarthyBrown,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Dokumen KTP (PDF) terlampir",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = ImageStorageHelper.extractFileName(viewModel.ktpImageUri),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.updateKtpImageUri("") },
                                        modifier = Modifier.testTag("btn_remove_ktp")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Hapus lampiran KTP",
                                            tint = TerracottaError
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                KosImagePreview(
                                    imageUri = viewModel.ktpImageUri,
                                    fallbackResId = R.drawable.kos1,
                                    contentDescription = "Preview Foto KTP",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Surface(
                                    onClick = { viewModel.updateKtpImageUri("") },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .testTag("btn_remove_ktp")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Hapus lampiran KTP",
                                            tint = TerracottaError,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Hapus",
                                            color = TerracottaError,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = pickKtpFile,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_upload_ktp"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EarthyBrown)
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = EarthyBrown,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pilih File",
                                color = EarthyBrown,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = captureKtpPhoto,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_camera_ktp"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EarthyBrown)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = EarthyBrown,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Buka Kamera",
                                color = EarthyBrown,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = EarthyBrown.copy(alpha = 0.1f)
            ) {
                Text(
                    text = if (viewModel.durationMonths > 1) {
                        "Pengajuan akan diperiksa pemilik kos terlebih dahulu. Setelah disetujui, ${viewModel.durationMonths} tagihan bulanan terpisah (@ ${formatRupiah(viewModel.monthlyTotal)}/bulan) akan terbit di menu Tagihan."
                    } else {
                        "Pengajuan akan diperiksa pemilik kos terlebih dahulu. Setelah disetujui, tagihan bulan pertama (${formatRupiah(viewModel.monthlyTotal)}) akan terbit di menu Tagihan."
                    },
                    modifier = Modifier.padding(12.dp),
                    color = EarthyBrown,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(viewModel.startDateIso) {
            DateTimeUtils.localDateToUtcMillis(DateTimeUtils.parseIsoDateOrToday(viewModel.startDateIso))
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.updateStartDateFromPicker(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih", color = EarthyBrown, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun StepItem(step: String, title: String, active: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (active) EarthyBrown else OutlineBorder,
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = step,
                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = title, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
    }
}