package org.umn.utsmap.ui.screen.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.umn.utsmap.data.dummy.formatRupiah
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.ui.components.KosPhoto
import org.umn.utsmap.ui.components.KostellaPullToRefreshBox
import org.umn.utsmap.ui.components.OwnerBottomBar
import org.umn.utsmap.ui.components.SyncProgressStrip
import org.umn.utsmap.ui.components.SyncStatusPill
import org.umn.utsmap.ui.theme.EarthyBrown
import org.umn.utsmap.ui.theme.EarthyBrownDark
import org.umn.utsmap.ui.theme.MutedGreen
import org.umn.utsmap.ui.theme.MutedGreenDark
import org.umn.utsmap.ui.theme.OutlineBorder
import org.umn.utsmap.ui.theme.TerracottaError
import org.umn.utsmap.ui.theme.WarmOchreDark
import org.umn.utsmap.ui.theme.WarmSand

private val OWNER_STATUS_FILTERS = listOf("Semua", "Kosong", "Penuh")
private val ROOM_OCCUPANCY_FILTERS = listOf("Semua", "Terisi", "Kosong")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageRoomsScreen(
    viewModel: ManageRoomsViewModel = viewModel(),
    onTabSelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val kosDetails by viewModel.kosList.collectAsStateWithLifecycle()
    val selectedKosDetail by viewModel.selectedKosDetail.collectAsStateWithLifecycle()
    val roomFilter by viewModel.roomFilter.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingKos by remember { mutableStateOf<Kos?>(null) }
    var kosToDelete by remember { mutableStateOf<Kos?>(null) }
    var roomToEdit by remember { mutableStateOf<RoomOccupantDetail?>(null) }

    BackHandler(enabled = selectedKosDetail != null) {
        viewModel.selectKos(null)
    }

    Scaffold(
        topBar = {
            val activeDetail = selectedKosDetail
            TopAppBar(
                title = {
                    if (activeDetail != null) {
                        Text(
                            text = activeDetail.kos.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text("Kamar & Properti", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                },
                navigationIcon = {
                    if (activeDetail != null) {
                        IconButton(
                            onClick = { viewModel.selectKos(null) },
                            modifier = Modifier.testTag("btn_back_manage_kos")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali ke daftar kos")
                        }
                    }
                },
                actions = {
                    if (activeDetail != null) {
                        IconButton(
                            onClick = {
                                editingKos = activeDetail.kos
                                showEditorSheet = true
                            },
                            modifier = Modifier.testTag("btn_edit_kos_${activeDetail.kos.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit kos", tint = EarthyBrown)
                        }
                        IconButton(
                            onClick = { kosToDelete = activeDetail.kos },
                            modifier = Modifier.testTag("btn_delete_kos_${activeDetail.kos.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus kos", tint = TerracottaError)
                        }
                    } else {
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
            OwnerBottomBar(selectedTab = 1, onTabSelected = onTabSelected)
        },
        floatingActionButton = {
            if (selectedKosDetail == null) {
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
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        val activeDetail = selectedKosDetail
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            SyncProgressStrip(
                isSyncing = syncState.isSyncing,
                workState = syncState.workState
            )
            if (activeDetail != null) {
                KostellaPullToRefreshBox(
                    isSyncing = syncState.isSyncing,
                    onRefresh = { viewModel.requestManualSync() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    OwnerKosDetailView(
                        detail = activeDetail,
                        roomFilter = roomFilter,
                        onRoomFilterSelected = { viewModel.setRoomFilter(it) },
                        onRoomClick = { room -> roomToEdit = room },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            placeholder = {
                                Text(
                                    text = "Cari kos atau penghuni...",
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EarthyBrown) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_search_kos")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OWNER_STATUS_FILTERS.forEach { filter ->
                                FilterChip(
                                    selected = statusFilter == filter,
                                    onClick = { viewModel.setStatusFilter(filter) },
                                    label = {
                                        Text(
                                            when (filter) {
                                                "Kosong" -> "Ada Kamar Kosong"
                                                "Penuh" -> "Penuh"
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

                        KostellaPullToRefreshBox(
                            isSyncing = syncState.isSyncing,
                            onRefresh = { viewModel.requestManualSync() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (kosDetails.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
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
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 84.dp)
                                ) {
                                    items(kosDetails, key = { it.kos.id }) { detail ->
                                        SimpleOwnerKosRow(
                                            detail = detail,
                                            onClick = { viewModel.selectKos(detail.kos.id) }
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

    if (showEditorSheet) {
        OwnerKosFormSheet(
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

    roomToEdit?.let { targetRoom ->
        RoomOccupantEditDialog(
            room = targetRoom,
            onDismiss = { roomToEdit = null },
            onSave = { isOccupied, tenantName ->
                viewModel.updateRoomOccupant(
                    roomUnitUuid = targetRoom.unit.uuid,
                    isOccupied = isOccupied,
                    tenantName = tenantName
                )
                roomToEdit = null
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
private fun SimpleOwnerKosRow(
    detail: OwnerKosDetail,
    onClick: () -> Unit
) {
    val kos = detail.kos
    val total = kos.totalRooms.coerceAtLeast(1)
    val occupancyFraction = (detail.occupiedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val occupantSummary = when {
        detail.namedOccupantsPreview.isEmpty() -> "${detail.occupiedCount} terisi · ${detail.emptyCount} kosong"
        detail.namedOccupantsPreview.size <= 2 -> detail.namedOccupantsPreview.joinToString(", ")
        else -> "${detail.namedOccupantsPreview.take(2).joinToString(", ")} +${detail.namedOccupantsPreview.size - 2} lainnya"
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_kos_card_${kos.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, OutlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KosPhoto(
                kosId = kos.id,
                imageRes = kos.imageRes,
                imageUri = kos.imageUri,
                contentDescription = kos.name,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = kos.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = EarthyBrownDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (detail.emptyCount > 0) "${detail.emptyCount} kosong" else "Penuh",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (detail.emptyCount > 0) MutedGreenDark else TerracottaError
                    )
                }
                Text(
                    text = "${kos.roomType} · ${formatRupiah(kos.priceInt)}/bln",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                LinearProgressIndicator(
                    progress = { occupancyFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (detail.emptyCount == 0) EarthyBrown else MutedGreen,
                    trackColor = WarmSand
                )
                Text(
                    text = occupantSummary,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Lihat detail kamar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OwnerKosDetailView(
    detail: OwnerKosDetail,
    roomFilter: String,
    onRoomFilterSelected: (String) -> Unit,
    onRoomClick: (RoomOccupantDetail) -> Unit,
    modifier: Modifier = Modifier
) {
    val kos = detail.kos
    val filteredRooms = remember(detail.rooms, roomFilter) {
        when (roomFilter) {
            "Terisi" -> detail.rooms.filter { it.unit.isOccupied }
            "Kosong" -> detail.rooms.filter { !it.unit.isOccupied }
            else -> detail.rooms
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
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
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "${kos.roomType} · ${formatRupiah(kos.priceInt)} / bulan",
                            fontWeight = FontWeight.Bold,
                            color = EarthyBrown,
                            fontSize = 14.sp
                        )
                        Text(
                            text = kos.address,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (kos.facilities.isNotEmpty()) {
                            Text(
                                text = kos.facilities.joinToString(" · "),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = WarmSand.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatCounter(label = "Total Kamar", value = "${kos.totalRooms}")
                        StatCounter(label = "Terisi", value = "${detail.occupiedCount}", accentColor = EarthyBrownDark)
                        StatCounter(label = "Kosong", value = "${detail.emptyCount}", accentColor = MutedGreenDark)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Daftar Kamar & Penghuni",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = EarthyBrownDark
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ROOM_OCCUPANCY_FILTERS.forEach { filter ->
                            FilterChip(
                                selected = roomFilter == filter,
                                onClick = { onRoomFilterSelected(filter) },
                                label = { Text(filter, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EarthyBrown,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            if (filteredRooms.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Text(
                            text = "Tidak ada kamar pada kategori ini.",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, OutlineBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredRooms.forEachIndexed { index, room ->
                                RoomOccupantRow(
                                    room = room,
                                    onClick = { onRoomClick(room) }
                                )
                                if (index < filteredRooms.lastIndex) {
                                    HorizontalDivider(color = OutlineBorder.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatCounter(
    label: String,
    value: String,
    accentColor: Color = EarthyBrownDark
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = accentColor
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RoomOccupantRow(
    room: RoomOccupantDetail,
    onClick: () -> Unit
) {
    val isOccupied = room.unit.isOccupied
    val subLine = buildList {
        if (room.tenantPhone.isNotBlank()) add(room.tenantPhone)
        if (room.rentalDuration.isNotBlank()) add(room.rentalDuration)
        if (room.latestInvoiceStatus != null) add(room.latestInvoiceStatus)
    }.joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("room_unit_row_${room.unit.roomNumber}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.width(58.dp),
            shape = RoundedCornerShape(8.dp),
            color = if (isOccupied) WarmSand else MaterialTheme.colorScheme.background,
            border = if (isOccupied) null else BorderStroke(1.dp, OutlineBorder)
        ) {
            Box(
                modifier = Modifier.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = room.unit.roomNumber,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isOccupied) EarthyBrownDark else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isOccupied) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = EarthyBrown,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = if (isOccupied) room.displayTenantName else "Kamar kosong",
                    fontWeight = if (isOccupied) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 14.sp,
                    color = if (isOccupied) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isOccupied && subLine.isNotBlank()) {
                Text(
                    text = subLine,
                    fontSize = 11.sp,
                    color = if (room.latestInvoiceStatus == "Belum dibayar") WarmOchreDark else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = if (isOccupied) "Terisi" else "Tersedia",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isOccupied) EarthyBrown else MutedGreenDark
        )
    }
}

@Composable
private fun RoomOccupantEditDialog(
    room: RoomOccupantDetail,
    onDismiss: () -> Unit,
    onSave: (isOccupied: Boolean, tenantName: String) -> Unit
) {
    var isOccupied by remember { mutableStateOf(room.unit.isOccupied) }
    var tenantName by remember {
        mutableStateOf(
            if (room.unit.isOccupied) room.displayTenantName else ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Kamar ${room.unit.roomNumber}", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (room.tenantEmail.isNotBlank() || room.tenantPhone.isNotBlank() || room.latestInvoiceStatus != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = WarmSand.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (room.tenantEmail.isNotBlank()) {
                                Text("Email: ${room.tenantEmail}", fontSize = 12.sp)
                            }
                            if (room.tenantPhone.isNotBlank()) {
                                Text("No. HP: ${room.tenantPhone}", fontSize = 12.sp)
                            }
                            if (room.rentalDuration.isNotBlank()) {
                                Text("Durasi sewa: ${room.rentalDuration}", fontSize = 12.sp)
                            }
                            if (room.latestInvoiceStatus != null) {
                                Text("Tagihan terakhir: ${room.latestInvoiceStatus}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status kamar terisi", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = isOccupied,
                        onCheckedChange = { isOccupied = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EarthyBrown)
                    )
                }

                if (isOccupied) {
                    OutlinedTextField(
                        value = tenantName,
                        onValueChange = { tenantName = it },
                        label = { Text("Nama Penghuni") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_room_tenant_name")
                    )
                } else {
                    Text(
                        text = if (room.unit.isOccupied) {
                            "Mengosongkan kamar akan membatalkan sewa aktif dan tagihan belum lunas milik penghuni terkait."
                        } else {
                            "Kamar akan ditandai kosong dan menambah jumlah kamar tersedia."
                        },
                        fontSize = 12.sp,
                        color = if (room.unit.isOccupied) TerracottaError else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(isOccupied, tenantName) },
                colors = ButtonDefaults.buttonColors(containerColor = EarthyBrown),
                modifier = Modifier.testTag("btn_save_room_occupant")
            ) {
                Text("Simpan", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = EarthyBrown)
            }
        }
    )
}
