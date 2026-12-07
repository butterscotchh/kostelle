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
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.location.GpsUiState

class ManageRoomsViewModel : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow("Semua")
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    val gpsState: StateFlow<GpsUiState> = KostellaRepository.gpsState

    val kosList: StateFlow<List<Kos>> = combine(
        KostellaRepository.kosList,
        _searchQuery,
        _statusFilter
    ) { list, query, filter ->
        list.filter { kos ->
            val matchesQuery = query.isBlank() ||
                kos.name.contains(query, ignoreCase = true) ||
                kos.address.contains(query, ignoreCase = true)
            val matchesStatus = when (filter) {
                "Kosong" -> kos.availableRooms > 0
                "Penuh" -> kos.availableRooms == 0
                else -> true
            }
            matchesQuery && matchesStatus
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KostellaRepository.kosList.value
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun refreshUserLocation(context: Context) {
        KostellaRepository.refreshUserLocation(context)
    }

    fun onLocationPermissionDenied(isPermanent: Boolean) {
        KostellaRepository.onLocationPermissionDenied(isPermanent)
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
        KostellaRepository.deleteKos(kosId)
    }
}
