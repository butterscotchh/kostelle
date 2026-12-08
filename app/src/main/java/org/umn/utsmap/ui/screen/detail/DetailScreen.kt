package org.umn.utsmap.ui.screen.detail

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import org.umn.utsmap.R
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.location.rememberLocationPermissionLauncher
import org.umn.utsmap.ui.components.KosMapView
import org.umn.utsmap.ui.components.KosPhoto
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchre

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel = viewModel(),
    onBackClick: () -> Unit,
    onRentClick: (Int) -> Unit,
    onRequireRegister: (Int) -> Unit = {},
    onRequireLogin: (Int) -> Unit = {}
) {
    val kos by viewModel.kos.collectAsStateWithLifecycle()
    val isLoggedInTenant by viewModel.isLoggedInTenant.collectAsStateWithLifecycle()
    val pendingApplication by viewModel.pendingApplication.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    var showAuthPromptDialog by remember { mutableStateOf(false) }
    var showExpandedMapDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context) && gpsState is GpsUiState.Idle) {
            viewModel.refreshUserLocation(context)
        }
    }

    val launchLocationPermission = rememberLocationPermissionLauncher(
        onGranted = { viewModel.refreshUserLocation(context) },
        onDenied = { isPermanent ->
            viewModel.onLocationPermissionDenied(isPermanent = isPermanent)
            Toast.makeText(context, "Izin lokasi diperlukan untuk menghitung jarak dari posisi Anda.", Toast.LENGTH_SHORT).show()
        }
    )

    val currentKos = kos ?: return
    val userCoordinates = (gpsState as? GpsUiState.Ready)?.coordinates
    val liveDistanceLabel = remember(gpsState, currentKos.latitude, currentKos.longitude) {
        val ready = gpsState as? GpsUiState.Ready ?: return@remember null
        val meters = LocationHelper.calculateDistanceMeters(
            ready.coordinates.latitude,
            ready.coordinates.longitude,
            currentKos.latitude,
            currentKos.longitude
        )
        LocationHelper.formatDistanceLabel(meters)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Properti", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleFavorite() },
                        modifier = Modifier.testTag("detail_favorite_btn")
                    ) {
                        Icon(
                            imageVector = if (currentKos.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorit",
                            tint = if (currentKos.isFavorite) EarthyBrown else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Lainnya")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Salin info kos") },
                                onClick = {
                                    val info = "${currentKos.name} - ${currentKos.price} (${currentKos.address})"
                                    coroutineScope.launch {
                                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("info_kos", info)))
                                    }
                                    Toast.makeText(context, "Info kos disalin", Toast.LENGTH_SHORT).show()
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            val activePending = pendingApplication
            val hasPending = activePending != null
            val hasAvailableRooms = currentKos.availableRooms > 0
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activePending != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = WarmOchre.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Pengajuan ${activePending.kosName} (${activePending.roomNumber}) masih Pending. Tunggu keputusan pemilik sebelum mengajukan kos lagi.",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                fontSize = 12.sp,
                                color = EarthyBrown,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (isLoggedInTenant) {
                                onRentClick(currentKos.id)
                            } else {
                                showAuthPromptDialog = true
                            }
                        },
                        enabled = !hasPending && hasAvailableRooms,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_ajukan_sewa"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EarthyBrown,
                            disabledContainerColor = OutlineBorder
                        )
                    ) {
                        Text(
                            text = when {
                                hasPending -> "Pengajuan Pending Aktif"
                                !hasAvailableRooms -> "Kamar Penuh"
                                else -> "Ajukan Sewa"
                            },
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
        val sideImageRes = if (currentKos.id % 2 != 0) R.drawable.kos3 else R.drawable.kos4

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KosPhoto(
                        kosId = currentKos.id,
                        imageRes = currentKos.imageRes,
                        imageUri = currentKos.imageUri,
                        contentDescription = currentKos.name,
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Image(
                        painter = painterResource(id = sideImageRes),
                        contentDescription = "${currentKos.name} Detail",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                Surface(
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.BottomEnd),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "Galeri kamar",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentKos.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    val hasRooms = currentKos.availableRooms > 0
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasRooms) MutedGreen.copy(alpha = 0.16f) else TerracottaError.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (hasRooms) "Sisa ${currentKos.availableRooms} kamar" else "Kamar penuh",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasRooms) MutedGreenDark else TerracottaError
                        )
                    }
                }
                Text(
                    text = currentKos.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = WarmOchre, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${currentKos.rating} (${currentKos.reviewCount} ulasan) · ${currentKos.roomType}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider(color = OutlineBorder)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, OutlineBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Estimasi Biaya Bulanan", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sewa kamar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatRupiah(currentKos.priceInt), fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Listrik (tarif tetap)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatRupiah(currentKos.electricityFee), fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Air", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatRupiah(currentKos.waterFee), fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Laundry (opsional 5 kg)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatRupiah(currentKos.laundryFee), fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = OutlineBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total per bulan", fontWeight = FontWeight.Bold)
                        Text(
                            text = formatRupiah(currentKos.totalWithLaundry),
                            fontWeight = FontWeight.Bold,
                            color = EarthyBrown,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Fasilitas Kamar & Kos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currentKos.facilities.forEach { facility ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EarthyBrown.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = facility,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = EarthyBrown,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Akses & Lingkungan Sekitar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (liveDistanceLabel != null) {
                    Text(
                        text = "• $liveDistanceLabel dari posisi GPS Anda saat ini",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MutedGreenDark
                    )
                }
                Text(text = "• ${currentKos.distanceToCampus}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "• 100 m ke warung makan & minimarket", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "• 50 m ke jalan utama & transportasi umum", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Lokasi Properti", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = LocationHelper.formatCoordinates(currentKos.latitude, currentKos.longitude),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { showExpandedMapDialog = true },
                        modifier = Modifier.testTag("btn_expand_detail_map")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = null,
                            tint = EarthyBrown,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Perbesar Peta", color = EarthyBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OutlineBorder)
                ) {
                    KosMapView(
                        kosList = listOf(currentKos),
                        userCoordinates = userCoordinates,
                        selectedKosId = currentKos.id,
                        isSingleKosMode = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (liveDistanceLabel == null) {
                        OutlinedButton(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    viewModel.refreshUserLocation(context)
                                } else {
                                    launchLocationPermission()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_detail_check_gps"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, OutlineBorder)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = EarthyBrown, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cek Jarak GPS", color = EarthyBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val opened = LocationHelper.openMapsDirections(
                                context = context,
                                latitude = currentKos.latitude,
                                longitude = currentKos.longitude,
                                label = currentKos.name
                            )
                            if (!opened) {
                                Toast.makeText(context, "Aplikasi peta tidak tersedia di perangkat.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_open_directions"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EarthyBrown)
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null, tint = EarthyBrown, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Rute di Maps", color = EarthyBrown, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showAuthPromptDialog) {
        AlertDialog(
            onDismissRequest = { showAuthPromptDialog = false },
            title = { Text("Masuk untuk Ajukan Sewa", fontWeight = FontWeight.Bold) },
            text = {
                Text("Daftar atau masuk menggunakan akun Pencari Kos agar pengajuan sewa ${currentKos.name} tersimpan dan dapat diproses pemilik.")
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showAuthPromptDialog = false
                            onRequireRegister(currentKos.id)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_gate_register"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                    ) {
                        Text("Daftar Akun Pencari Kos", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            showAuthPromptDialog = false
                            onRequireLogin(currentKos.id)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_gate_login"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EarthyBrown)
                    ) {
                        Text("Sudah Punya Akun (Masuk)", color = EarthyBrown, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAuthPromptDialog = false }) {
                    Text("Nanti saja", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showExpandedMapDialog) {
        Dialog(
            onDismissRequest = { showExpandedMapDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .padding(vertical = 24.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentKos.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = liveDistanceLabel?.let { "$it dari posisi GPS Anda" } ?: currentKos.address,
                                fontSize = 12.sp,
                                color = if (liveDistanceLabel != null) MutedGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showExpandedMapDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup peta")
                        }
                    }

                    KosMapView(
                        kosList = listOf(currentKos),
                        userCoordinates = userCoordinates,
                        selectedKosId = currentKos.id,
                        isSingleKosMode = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }
    }
}