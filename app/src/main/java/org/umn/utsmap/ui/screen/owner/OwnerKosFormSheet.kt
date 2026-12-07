package org.umn.utsmap.ui.screen.owner

import android.Manifest
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.launch
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.remote.ImageRepository
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.ui.components.KosImagePreview
import org.umn.utsmap.ui.components.KosMapView
import org.umn.utsmap.ui.components.resolveKosImageRes
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError

private val OWNER_ROOM_TYPES = listOf("Putri", "Putra", "Campur")
private val OWNER_FACILITIES = listOf("AC", "Wi-Fi", "KM dalam", "Parkir", "Dapur", "Meja Kerja")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun OwnerKosFormSheet(
    initialKos: Kos?,
    gpsState: GpsUiState,
    onRequestGps: () -> Unit,
    onPermissionDenied: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        address: String,
        roomType: String,
        priceInt: Int,
        electricityFee: Int,
        waterFee: Int,
        laundryFee: Int,
        availableRooms: Int,
        totalRooms: Int,
        distanceToCampus: String,
        facilities: List<String>,
        latitude: Double?,
        longitude: Double?,
        imageUri: String
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initialKos?.name ?: "") }
    var address by remember { mutableStateOf(initialKos?.address ?: "") }
    var roomType by remember { mutableStateOf(initialKos?.roomType ?: "Putri") }
    var priceText by remember { mutableStateOf((initialKos?.priceInt ?: 1250000).toString()) }
    var elecText by remember { mutableStateOf((initialKos?.electricityFee ?: 100000).toString()) }
    var waterText by remember { mutableStateOf((initialKos?.waterFee ?: 50000).toString()) }
    var laundryText by remember { mutableStateOf((initialKos?.laundryFee ?: 75000).toString()) }
    var availText by remember { mutableStateOf((initialKos?.availableRooms ?: 3).toString()) }
    var totalText by remember { mutableStateOf((initialKos?.totalRooms ?: 8).toString()) }
    var distanceText by remember { mutableStateOf(initialKos?.distanceToCampus ?: "900 m ke UGM") }
    var latText by remember { mutableStateOf((initialKos?.latitude ?: -7.7689).toString()) }
    var lngText by remember { mutableStateOf((initialKos?.longitude ?: 110.3765).toString()) }
    var imageUri by remember { mutableStateOf(initialKos?.imageUri ?: "") }
    var fillCoordinatesFromGps by remember { mutableStateOf(false) }
    var selectedFacilities by remember {
        mutableStateOf(initialKos?.facilities?.toSet() ?: setOf("AC", "Wi-Fi", "KM dalam"))
    }

    val kosPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val uploaded = ImageRepository.saveAndUploadImage(
                    context = context,
                    sourceUri = uri,
                    folder = "kos",
                    prefix = "kos"
                )
                if (uploaded != null) {
                    imageUri = uploaded.displayPathOrUrl
                } else {
                    Toast.makeText(context, "Gagal memproses foto kos", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fillCoordinatesFromGps = true
            onRequestGps()
        } else {
            val activity = context as? Activity
            val canAskAgain = activity != null && (
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION) ||
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
                )
            onPermissionDenied(!canAskAgain)
            Toast.makeText(context, "Izin lokasi ditolak.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(gpsState, fillCoordinatesFromGps) {
        if (fillCoordinatesFromGps && gpsState is GpsUiState.Ready) {
            latText = String.format(java.util.Locale.US, "%.5f", gpsState.coordinates.latitude)
            lngText = String.format(java.util.Locale.US, "%.5f", gpsState.coordinates.longitude)
            fillCoordinatesFromGps = false
        }
    }

    val parsedTotal = totalText.toIntOrNull() ?: 0
    val parsedAvail = availText.toIntOrNull() ?: -1
    val roomCountInvalid = parsedTotal >= 1 && parsedAvail > parsedTotal
    val isValid = name.isNotBlank() &&
        address.isNotBlank() &&
        (priceText.toIntOrNull() ?: 0) > 0 &&
        parsedTotal >= 1 &&
        parsedAvail in 0..parsedTotal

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
            Text(
                text = if (initialKos == null) "Tambah Kos Baru" else "Edit Info Kos",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Foto Properti Kos", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                KosImagePreview(
                    imageUri = imageUri,
                    fallbackResId = resolveKosImageRes(initialKos?.id ?: 1, initialKos?.imageRes ?: "kos1"),
                    contentDescription = "Preview Foto Kos",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            kosPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_pick_kos_photo"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EarthyBrown)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = EarthyBrown,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (imageUri.isBlank()) "Upload / Ganti Foto Kos" else "Ganti Foto Kos",
                            color = EarthyBrown,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (imageUri.isNotBlank()) {
                        TextButton(onClick = { imageUri = "" }) {
                            Text("Reset", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Kos *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("form_kos_name")
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Alamat Lengkap *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("form_kos_address")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tipe Kos", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OWNER_ROOM_TYPES.forEach { type ->
                        FilterChip(
                            selected = roomType == type,
                            onClick = { roomType = type },
                            label = { Text(type) },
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
                    value = priceText,
                    onValueChange = { if (it.all(Char::isDigit)) priceText = it },
                    label = { Text("Harga / bln") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = distanceText,
                    onValueChange = { distanceText = it },
                    label = { Text("Jarak Kampus") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = availText,
                    onValueChange = { if (it.all(Char::isDigit)) availText = it },
                    label = { Text("Kamar Tersedia") },
                    isError = roomCountInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { if (it.all(Char::isDigit)) totalText = it },
                    label = { Text("Total Kamar") },
                    isError = roomCountInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            if (roomCountInvalid) {
                Text(
                    text = "Jumlah kamar tersedia tidak boleh melebihi total kamar.",
                    color = TerracottaError,
                    fontSize = 12.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = elecText,
                    onValueChange = { if (it.all(Char::isDigit)) elecText = it },
                    label = { Text("Listrik") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Koordinat GPS Properti", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        if (LocationHelper.hasLocationPermission(context)) {
                            fillCoordinatesFromGps = true
                            onRequestGps()
                        } else {
                            gpsLauncher.launch(LocationHelper.locationPermissions)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_owner_use_gps"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EarthyBrown)
                ) {
                    if (gpsState is GpsUiState.Loading && fillCoordinatesFromGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = EarthyBrown
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mengambil koordinat GPS...", color = EarthyBrown, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = EarthyBrown, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gunakan Lokasi Saat Ini (GPS)", color = EarthyBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                val previewLat = latText.toDoubleOrNull()
                val previewLng = lngText.toDoubleOrNull()
                if (previewLat != null && previewLng != null) {
                    val previewKos = (initialKos ?: Kos(
                        id = 0,
                        name = name.ifBlank { "Properti Baru" },
                        category = "",
                        address = address,
                        price = "${formatRupiah(priceText.toIntOrNull() ?: 1200000)} /bulan",
                        rating = 5.0,
                        reviewCount = 1,
                        distanceToCampus = distanceText,
                        facilities = selectedFacilities.toList(),
                        imageRes = "kos1"
                    )).copy(
                        name = name.ifBlank { initialKos?.name ?: "Properti Baru" },
                        latitude = previewLat,
                        longitude = previewLng
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        KosMapView(
                            kosList = listOf(previewKos),
                            userCoordinates = (gpsState as? GpsUiState.Ready)?.coordinates,
                            selectedKosId = previewKos.id,
                            isSingleKosMode = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Fasilitas", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OWNER_FACILITIES.forEach { fac ->
                        val selected = selectedFacilities.contains(fac)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedFacilities = if (selected) selectedFacilities - fac else selectedFacilities + fac
                            },
                            label = { Text(fac) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EarthyBrown.copy(alpha = 0.14f),
                                selectedLabelColor = EarthyBrown
                            )
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        name,
                        address,
                        roomType,
                        priceText.toIntOrNull() ?: 1200000,
                        elecText.toIntOrNull() ?: 100000,
                        waterText.toIntOrNull() ?: 50000,
                        laundryText.toIntOrNull() ?: 75000,
                        availText.toIntOrNull() ?: 1,
                        totalText.toIntOrNull() ?: 1,
                        distanceText,
                        selectedFacilities.toList(),
                        latText.toDoubleOrNull(),
                        lngText.toDoubleOrNull(),
                        imageUri
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_save_kos"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
            ) {
                Text(
                    text = if (initialKos == null) "Simpan Kos Baru" else "Perbarui Info Kos",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
