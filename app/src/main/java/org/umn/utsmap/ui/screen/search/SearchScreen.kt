package org.umn.utsmap.ui.screen.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.location.rememberLocationPermissionLauncher
import org.umn.utsmap.ui.components.KosCard
import org.umn.utsmap.ui.components.KosMapView
import org.umn.utsmap.ui.components.KostellaBottomBar
import org.umn.utsmap.ui.components.KostellaPullToRefreshBox
import org.umn.utsmap.ui.components.SyncProgressStrip
import org.umn.utsmap.ui.components.SyncStatusPill
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchreDark

private val SEARCH_ROOM_TYPES = listOf("Putri", "Putra", "Campur")
private val SEARCH_FACILITIES = listOf("AC", "Wi-Fi", "KM dalam", "Parkir", "Dapur")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = viewModel(),
    onKosClick: (Int) -> Unit,
    onTabSelected: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val kosList by viewModel.kosList.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val userDistanceLabels by viewModel.userDistanceLabels.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()

    var showFilterSheet by remember { mutableStateOf(false) }
    var showMapDialog by remember { mutableStateOf(false) }
    var pendingSortNearestAfterPermission by remember { mutableStateOf(false) }

    val launchLocationPermission = rememberLocationPermissionLauncher(
        onGranted = {
            viewModel.refreshUserLocation(context)
            if (pendingSortNearestAfterPermission) {
                viewModel.setSortByNearest(true)
            }
            pendingSortNearestAfterPermission = false
        },
        onDenied = { isPermanent ->
            viewModel.onLocationPermissionDenied(isPermanent = isPermanent)
            pendingSortNearestAfterPermission = false
        }
    )

    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context) && gpsState is GpsUiState.Idle) {
            viewModel.refreshUserLocation(context)
        }
    }

    val requestLocationOrRefresh: (Boolean) -> Unit = { sortNearest ->
        if (LocationHelper.hasLocationPermission(context)) {
            viewModel.refreshUserLocation(context)
            if (sortNearest) viewModel.setSortByNearest(true)
        } else {
            pendingSortNearestAfterPermission = sortNearest
            launchLocationPermission()
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = EarthyBrown.copy(alpha = 0.14f),
        selectedLabelColor = EarthyBrown
    )

    Scaffold(
        bottomBar = {
            KostellaBottomBar(selectedTab = 0, onTabSelected = onTabSelected)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SyncProgressStrip(
                isSyncing = syncState.isSyncing,
                workState = syncState.workState
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mau ngekos di mana?",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Info kamar akurat & biaya transparan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SyncStatusPill(
                    isOnline = syncState.isOnline,
                    isSyncing = syncState.isSyncing,
                    isSupabaseConfigured = syncState.isSupabaseConfigured,
                    pendingSyncCount = pendingSyncCount,
                    workState = syncState.workState
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input"),
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                    placeholder = {
                        Text(
                            text = "Cari kos atau lokasi...",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = EarthyBrown,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EarthyBrown,
                        unfocusedBorderColor = OutlineBorder
                    ),
                    singleLine = true
                )

                IconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier
                        .size(52.dp)
                        .border(1.dp, OutlineBorder, RoundedCornerShape(12.dp))
                        .testTag("btn_open_filter")
                ) {
                    if (filterState.activeFilterCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = EarthyBrown) {
                                    Text("${filterState.activeFilterCount}", color = Color.White)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = "Filter", tint = EarthyBrown)
                        }
                    } else {
                        Icon(Icons.Default.Tune, contentDescription = "Filter", tint = EarthyBrown)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            GpsStatusBanner(
                gpsState = gpsState,
                onActivateClick = { requestLocationOrRefresh(false) },
                onRefreshClick = { requestLocationOrRefresh(false) },
                onOpenAppSettings = { LocationHelper.openAppLocationSettings(context) },
                onOpenLocationSettings = { LocationHelper.openDeviceLocationSettings(context) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterState.sortByNearest,
                    onClick = {
                        if (!filterState.sortByNearest && gpsState !is GpsUiState.Ready) {
                            requestLocationOrRefresh(true)
                        } else {
                            viewModel.toggleSortByNearest()
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.NearMe,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = EarthyBrown
                        )
                    },
                    label = { Text("Terdekat") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_nearest")
                )
                FilterChip(
                    selected = filterState.underBudget15,
                    onClick = { viewModel.toggleBudgetFilter() },
                    label = { Text("≤ Rp1,5 juta") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_budget")
                )
                FilterChip(
                    selected = filterState.selectedType != "Semua",
                    onClick = { showFilterSheet = true },
                    label = {
                        Text(
                            if (filterState.selectedType == "Semua") "Tipe Kos"
                            else "Tipe: ${filterState.selectedType}"
                        )
                    },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_type")
                )
                FilterChip(
                    selected = filterState.selectedFacility != "Semua",
                    onClick = { showFilterSheet = true },
                    label = {
                        Text(
                            if (filterState.selectedFacility == "Semua") "Fasilitas"
                            else filterState.selectedFacility
                        )
                    },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_facility")
                )
                FilterChip(
                    selected = filterState.onlyFavorites,
                    onClick = { viewModel.toggleOnlyFavorites() },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = EarthyBrown
                        )
                    },
                    label = { Text("Favorit") },
                    colors = chipColors,
                    modifier = Modifier.testTag("chip_favorites")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Menampilkan ${kosList.size} kos pilihan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                TextButton(
                    onClick = { showMapDialog = true },
                    modifier = Modifier.testTag("btn_open_map")
                ) {
                    Icon(
                        imageVector = Icons.Default.Map,
                        contentDescription = null,
                        tint = EarthyBrown,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Peta", color = EarthyBrown, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            KostellaPullToRefreshBox(
                isSyncing = syncState.isSyncing,
                onRefresh = { viewModel.requestManualSync() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (kosList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = EarthyBrown.copy(alpha = 0.6f),
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "Belum ada kos yang sesuai",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Sesuaikan filter atau kata kunci untuk melihat pilihan kamar lain.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = { viewModel.resetFilters() },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, EarthyBrown),
                                modifier = Modifier.testTag("btn_reset_filter")
                            ) {
                                Text("Reset Filter", color = EarthyBrown, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(kosList, key = { it.id }) { kos ->
                            KosCard(
                                kos = kos,
                                onClick = { onKosClick(kos.id) },
                                onFavoriteClick = { viewModel.toggleFavorite(kos.id) },
                                userDistanceLabel = userDistanceLabels[kos.id]
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter Pencarian Kos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    TextButton(onClick = { viewModel.resetFilters() }) {
                        Text("Reset", color = EarthyBrown)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Urutan & Jarak", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FilterChip(
                        selected = filterState.sortByNearest,
                        onClick = {
                            if (!filterState.sortByNearest && gpsState !is GpsUiState.Ready) {
                                requestLocationOrRefresh(true)
                            } else {
                                viewModel.toggleSortByNearest()
                            }
                        },
                        label = { Text("Urutkan dari lokasi terdekat (GPS)") },
                        colors = chipColors
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Budget Sewa", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FilterChip(
                        selected = filterState.underBudget15,
                        onClick = { viewModel.toggleBudgetFilter() },
                        label = { Text("≤ Rp1.500.000 / bulan") },
                        colors = chipColors
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tipe Kos", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SEARCH_ROOM_TYPES.forEach { type ->
                            FilterChip(
                                selected = filterState.selectedType == type,
                                onClick = { viewModel.selectRoomType(type) },
                                label = { Text(type) },
                                colors = chipColors
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fasilitas Utama", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SEARCH_FACILITIES.forEach { facility ->
                            FilterChip(
                                selected = filterState.selectedFacility == facility,
                                onClick = { viewModel.selectFacility(facility) },
                                label = { Text(facility) },
                                colors = chipColors
                            )
                        }
                    }
                }

                Button(
                    onClick = { showFilterSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown)
                ) {
                    Text("Tampilkan ${kosList.size} Kos", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showMapDialog) {
        var selectedMapKosId by remember(kosList) { mutableStateOf<Int?>(null) }
        val userCoordinates = (gpsState as? GpsUiState.Ready)?.coordinates

        Dialog(
            onDismissRequest = { showMapDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .padding(vertical = 20.dp),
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
                            Text("Peta Lokasi Kos", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = if (userCoordinates != null) {
                                    "Menampilkan ${kosList.size} kos & posisi GPS Anda"
                                } else {
                                    "Aktifkan GPS untuk melihat jarak aktual"
                                },
                                fontSize = 11.sp,
                                color = if (userCoordinates != null) MutedGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (userCoordinates == null) {
                            TextButton(onClick = { requestLocationOrRefresh(false) }) {
                                Text("Aktifkan GPS", color = EarthyBrown, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = { showMapDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup peta")
                        }
                    }

                    KosMapView(
                        kosList = kosList,
                        userCoordinates = userCoordinates,
                        selectedKosId = selectedMapKosId,
                        isSingleKosMode = false,
                        onKosMarkerClick = { clicked ->
                            selectedMapKosId = clicked.id
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )

                    Text(
                        text = "Ketuk pin atau daftar untuk fokus, lalu buka detail:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        kosList.forEach { kos ->
                            val isSelected = selectedMapKosId == kos.id
                            val distanceLabel = userDistanceLabels[kos.id]?.let { "$it dari lokasi Anda" }
                                ?: kos.distanceToCampus
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) EarthyBrown.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) EarthyBrown else OutlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isSelected) {
                                            showMapDialog = false
                                            onKosClick(kos.id)
                                        } else {
                                            selectedMapKosId = kos.id
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(kos.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            text = "$distanceLabel · ${LocationHelper.formatCoordinates(kos.latitude, kos.longitude)}",
                                            fontSize = 11.sp,
                                            color = if (userDistanceLabels[kos.id] != null) MutedGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(kos.price, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EarthyBrown)
                                        TextButton(
                                            onClick = {
                                                showMapDialog = false
                                                onKosClick(kos.id)
                                            },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                        ) {
                                            Text("Detail", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EarthyBrown)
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

@Composable
private fun GpsStatusBanner(
    gpsState: GpsUiState,
    onActivateClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit
) {
    val containerColor = when (gpsState) {
        is GpsUiState.Ready -> MutedGreen.copy(alpha = 0.1f)
        is GpsUiState.PermissionDenied -> TerracottaError.copy(alpha = 0.08f)
        is GpsUiState.Unavailable -> WarmOchreDark.copy(alpha = 0.09f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when (gpsState) {
        is GpsUiState.Ready -> MutedGreen.copy(alpha = 0.35f)
        is GpsUiState.PermissionDenied -> TerracottaError.copy(alpha = 0.35f)
        is GpsUiState.Unavailable -> WarmOchreDark.copy(alpha = 0.35f)
        else -> OutlineBorder
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (gpsState) {
                GpsUiState.Idle -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = EarthyBrown,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Aktifkan GPS untuk jarak aktual",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onActivateClick,
                        modifier = Modifier.testTag("btn_request_gps")
                    ) {
                        Text("Aktifkan", color = EarthyBrown, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                GpsUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = EarthyBrown
                        )
                        Text(
                            text = "Mendeteksi koordinat GPS Anda...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is GpsUiState.Ready -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = MutedGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "GPS aktif · Jarak dihitung otomatis",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MutedGreenDark
                            )
                            Text(
                                text = "Koordinat ${LocationHelper.formatCoordinates(gpsState.coordinates.latitude, gpsState.coordinates.longitude)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier.testTag("btn_refresh_gps")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Perbarui lokasi GPS",
                            tint = MutedGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                is GpsUiState.PermissionDenied -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = TerracottaError,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Izin lokasi ditolak. Menggunakan jarak ke kampus.",
                            fontSize = 12.sp,
                            color = TerracottaError
                        )
                    }
                    TextButton(
                        onClick = if (gpsState.isPermanent) onOpenAppSettings else onActivateClick,
                        modifier = Modifier.testTag("btn_retry_gps")
                    ) {
                        Text(
                            text = if (gpsState.isPermanent) "Pengaturan" else "Izinkan",
                            color = TerracottaError,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                is GpsUiState.Unavailable -> {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = WarmOchreDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = gpsState.message,
                            fontSize = 12.sp,
                            color = WarmOchreDark
                        )
                    }
                    TextButton(
                        onClick = onOpenLocationSettings,
                        modifier = Modifier.testTag("btn_open_gps_settings")
                    ) {
                        Text("Buka GPS", color = WarmOchreDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}