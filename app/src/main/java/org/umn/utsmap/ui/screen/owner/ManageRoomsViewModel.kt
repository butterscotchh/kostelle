package org.umn.utsmap.ui.screen.owner

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.local.entity.RoomUnitEntity
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.SyncUiState
import org.umn.utsmap.location.GpsUiState

data class RoomOccupantDetail(
    val unit: RoomUnitEntity,
    val displayTenantName: String,
    val tenantEmail: String = "",
    val tenantPhone: String = "",
    val rentalDuration: String = "",
    val latestInvoiceStatus: String? = null
)

data class OwnerKosDetail(
    val kos: Kos,
    val rooms: List<RoomOccupantDetail>,
    val occupiedCount: Int,
    val emptyCount: Int,
    val namedOccupantsPreview: List<String>
)

class ManageRoomsViewModel : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow("Semua")
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    private val _selectedKosId = MutableStateFlow<Int?>(null)
    val selectedKosId: StateFlow<Int?> = _selectedKosId.asStateFlow()

    private val _roomFilter = MutableStateFlow("Semua")
    val roomFilter: StateFlow<String> = _roomFilter.asStateFlow()

    val gpsState: StateFlow<GpsUiState> = KostellaRepository.gpsState
    val syncState: StateFlow<SyncUiState> = KostellaRepository.syncState
    val pendingSyncCount: StateFlow<Int> = KostellaRepository.pendingSyncCount

    fun requestManualSync() {
        KostellaRepository.requestManualSync()
    }

    private val allKosDetails: StateFlow<List<OwnerKosDetail>> = combine(
        KostellaRepository.kosList,
        KostellaRepository.roomUnits,
        KostellaRepository.applications,
        KostellaRepository.invoices
    ) { list, units, apps, invoices ->
        list.map { kos ->
            buildKosDetail(
                kos = kos,
                allUnits = units,
                allApps = apps,
                allInvoices = invoices
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KostellaRepository.kosList.value.map { kos ->
            buildKosDetail(
                kos = kos,
                allUnits = KostellaRepository.roomUnits.value,
                allApps = KostellaRepository.applications.value,
                allInvoices = KostellaRepository.invoices.value
            )
        }
    )

    val kosList: StateFlow<List<OwnerKosDetail>> = combine(
        allKosDetails,
        _searchQuery,
        _statusFilter
    ) { details, query, filter ->
        details.filter { detail ->
            val matchesQuery = query.isBlank() ||
                detail.kos.name.contains(query, ignoreCase = true) ||
                detail.kos.address.contains(query, ignoreCase = true) ||
                detail.rooms.any {
                    it.unit.isOccupied && it.displayTenantName.contains(query, ignoreCase = true)
                }
            val matchesStatus = when (filter) {
                "Kosong" -> detail.emptyCount > 0
                "Penuh" -> detail.emptyCount == 0
                else -> true
            }
            matchesQuery && matchesStatus
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = allKosDetails.value
    )

    val selectedKosDetail: StateFlow<OwnerKosDetail?> = combine(
        allKosDetails,
        _selectedKosId
    ) { details, selectedId ->
        if (selectedId == null) null else details.find { it.kos.id == selectedId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun selectKos(kosId: Int?) {
        _selectedKosId.value = kosId
        if (kosId == null) {
            _roomFilter.value = "Semua"
        }
    }

    fun setRoomFilter(filter: String) {
        _roomFilter.value = filter
    }

    fun refreshUserLocation(context: Context) {
        KostellaRepository.refreshUserLocation(context)
    }

    fun onLocationPermissionDenied(isPermanent: Boolean) {
        KostellaRepository.onLocationPermissionDenied(isPermanent)
    }

    fun updateRoomOccupant(roomUnitUuid: String, isOccupied: Boolean, tenantName: String) {
        KostellaRepository.updateRoomOccupant(
            roomUnitUuid = roomUnitUuid,
            isOccupied = isOccupied,
            tenantName = tenantName
        )
    }

    fun saveKos(
        editingId: Int?,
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
        latitude: Double? = null,
        longitude: Double? = null,
        imageUri: String? = null
    ) {
        KostellaRepository.addOrUpdateKos(
            editingId = editingId,
            name = name,
            address = address,
            roomType = roomType,
            priceInt = priceInt,
            electricityFee = electricityFee,
            waterFee = waterFee,
            laundryFee = laundryFee,
            availableRooms = availableRooms,
            totalRooms = totalRooms,
            distanceToCampus = distanceToCampus,
            facilities = facilities,
            latitude = latitude,
            longitude = longitude,
            imageUri = imageUri
        )
    }

    fun deleteKos(kosId: Int) {
        if (_selectedKosId.value == kosId) {
            _selectedKosId.value = null
        }
        KostellaRepository.deleteKos(kosId)
    }

    private fun buildKosDetail(
        kos: Kos,
        allUnits: List<RoomUnitEntity>,
        allApps: List<RentalApplication>,
        allInvoices: List<Invoice>
    ): OwnerKosDetail {
        val kosUnits = allUnits
            .filter { it.kosId == kos.id && !it.isDeleted }
            .sortedWith(
                compareBy<RoomUnitEntity>(
                    { it.roomNumber.substringBefore("-") },
                    { it.roomNumber.substringAfterLast("-").toIntOrNull() ?: Int.MAX_VALUE },
                    { it.roomNumber }
                )
            )

        val kosApps = allApps.filter { it.kosId == kos.id && it.status == "Disetujui" }
        val kosInvoices = allInvoices.filter { it.kosId == kos.id }

        val rooms = kosUnits.map { unit ->
            val matchedApp = kosApps.firstOrNull {
                it.roomNumber.equals(unit.roomNumber, ignoreCase = true)
            }
            val matchedInvoices = kosInvoices.filter {
                it.roomNumber.equals(unit.roomNumber, ignoreCase = true)
            }.sortedByDescending { it.dueDateEpochDay }
            val latestInvoice = matchedInvoices.firstOrNull()

            val rawName = unit.tenantName.trim()
            val resolvedName = when {
                !unit.isOccupied -> ""
                rawName.isNotBlank() && !rawName.startsWith("Penghuni ") -> rawName
                matchedApp?.fullName?.isNotBlank() == true -> matchedApp.fullName
                latestInvoice?.tenantName?.isNotBlank() == true -> latestInvoice.tenantName
                rawName.isNotBlank() -> rawName
                else -> "Penghuni ${unit.roomNumber}"
            }

            RoomOccupantDetail(
                unit = unit,
                displayTenantName = resolvedName,
                tenantEmail = matchedApp?.email ?: latestInvoice?.tenantEmail.orEmpty(),
                tenantPhone = matchedApp?.phoneNumber.orEmpty(),
                rentalDuration = matchedApp?.rentalDuration.orEmpty(),
                latestInvoiceStatus = if (unit.isOccupied) latestInvoice?.status else null
            )
        }

        val occupiedCount = if (rooms.isNotEmpty()) {
            rooms.count { it.unit.isOccupied }
        } else {
            kos.occupiedRooms
        }
        val emptyCount = if (rooms.isNotEmpty()) {
            rooms.count { !it.unit.isOccupied }
        } else {
            kos.availableRooms
        }

        val namedPreview = rooms
            .filter { it.unit.isOccupied && it.displayTenantName.isNotBlank() }
            .map { it.displayTenantName }
            .distinct()

        return OwnerKosDetail(
            kos = kos,
            rooms = rooms,
            occupiedCount = occupiedCount,
            emptyCount = emptyCount,
            namedOccupantsPreview = namedPreview
        )
    }
}
