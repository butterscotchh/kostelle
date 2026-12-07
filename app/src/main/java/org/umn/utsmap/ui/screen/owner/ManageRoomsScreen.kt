package org.umn.utsmap.ui.screen.owner

import android.Manifest
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.ui.components.KosImagePreview
import org.umn.utsmap.ui.components.KosMapView
import org.umn.utsmap.ui.components.KosPhoto
import org.umn.utsmap.ui.components.OwnerBottomBar
import org.umn.utsmap.ui.components.resolveKosImageRes
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.util.ImageStorageHelper

private val OWNER_STATUS_FILTERS = listOf("Semua", "Kosong", "Penuh")
private val OWNER_ROOM_TYPES = listOf("Putri", "Putra", "Campur")
private val OWNER_FACILITIES = listOf("AC", "Wi-Fi", "KM dalam", "Parkir", "Dapur", "Meja Kerja")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageRoomsScreen(
    viewModel: ManageRoomsViewModel = viewModel(),
    onTabSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val kosList by viewModel.kosList.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingKos by remember { mutableStateOf<Kos?>(null) }
    var kosToDelete by remember { mutableStateOf<Kos?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Kelola Properti", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            text = "${kosList.size} properti kos terdaftar",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            OwnerBottomBar(selectedTab = 1, onTabSelected = onTabSelected)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingKos = null
                    showEditorSheet = true
                },
                containerColor = EarthyBrown,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_add_kos")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Kos")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Cari nama kos atau alamat...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EarthyBrown) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_search_kos")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OWNER_STATUS_FILTERS.forEach { filter ->
                    FilterChip(
                        selected = statusFilter == filter,
                        onClick = { viewModel.setStatusFilter(filter) },
                        label = {
                            Text(
                                when (filter) {
                                    "Kosong" -> "Kamar Tersedia"
                                    "Penuh" -> "Penuh"
                                    else -> "Semua"
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EarthyBrown,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (kosList.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MeetingRoom,
                            contentDescription = null,
                            tint = EarthyBrown.copy(alpha = 0.55f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text("Belum ada properti yang cocok", fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(kosList, key = { it.id }) { kos ->
                        OwnerKosManageCard(
                            kos = kos,
                            onEditClick = {
                                editingKos = kos
                                showEditorSheet = true
                            },
                            onDeleteClick = { kosToDelete = kos }
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        KosFormBottomSheet(
            initialKos = editingKos,
            gpsState = gpsState,
            onRequestGps = { viewModel.refreshUserLocation(context) },
            onPermissionDenied = { isPermanent -> viewModel.onLocationPermissionDenied(isPermanent) },
            onDismiss = { showEditorSheet = false },
            onSave = { name, address, roomType, priceInt, elec, water, laundry, avail, total, dist, facilities, lat, lng, imageUri ->
                viewModel.saveKos(
                    editingId = editingKos?.id,
                    name = name,
                    address = address,
                    roomType = roomType,
                    priceInt = priceInt,
                    electricityFee = elec,
                    waterFee = water,
                    laundryFee = laundry,
                    availableRooms = avail,
                    totalRooms = total,
                    distanceToCampus = dist,
                    facilities = facilities,
                    latitude = lat,
                    longitude = lng,
                    imageUri = imageUri
                )
                showEditorSheet = false
            }
        )
    }

    kosToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { kosToDelete = null },
            title = { Text("Hapus Properti Kos?", fontWeight = FontWeight.Bold) },
            text = { Text("Properti \"${target.name}\" akan dihapus dari daftar Pemilik dan Pencari Kos.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteKos(target.id)
                        kosToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("btn_confirm_delete_kos")
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { kosToDelete = null }) {
                    Text("Batal", color = EarthyBrown)
                }
            }
        )
    }
}

@Composable
private fun OwnerKosManageCard(
    kos: Kos,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KosPhoto(
                    kosId = kos.id,
                    imageRes = kos.imageRes,
                    imageUri = kos.imageUri,
                    contentDescription = kos.name,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = kos.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (kos.availableRooms > 0) MutedGreen.copy(alpha = 0.16f) else TerracottaError.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (kos.availableRooms > 0) "Sisa ${kos.availableRooms}/${kos.totalRooms} kamar" else "Penuh",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (kos.availableRooms > 0) MutedGreenDark else TerracottaError
                            )
                        }
                    }
                    Text(
                        text = "${kos.roomType} · ${kos.address}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "GPS: ${LocationHelper.formatCoordinates(kos.latitude, kos.longitude)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatRupiah(kos.priceInt)} / bulan",
                        fontWeight = FontWeight.Bold,
                        color = EarthyBrown,
                        fontSize = 14.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_edit_kos_${kos.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = EarthyBrown, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Properti", color = EarthyBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_delete_kos_${kos.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TerracottaError.copy(alpha = 0.45f))
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Hapus kos",
                        tint = TerracottaError,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun KosFormBottomSheet(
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
                val savedPath = ImageStorageHelper.copyUriToInternalStorage(context, uri, "kos")
                if (savedPath != null) {
                    imageUri = savedPath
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
