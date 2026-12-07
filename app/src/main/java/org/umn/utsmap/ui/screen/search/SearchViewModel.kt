package org.umn.utsmap.ui.screen.search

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
import org.umn.utsmap.data.repository.SyncUiState
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper
import org.umn.utsmap.location.UserCoordinates

data class SearchFilterState(
    val underBudget15: Boolean = false,
    val selectedType: String = "Semua",
    val selectedFacility: String = "Semua",
    val onlyFavorites: Boolean = false,
    val sortByNearest: Boolean = false
) {
    val activeFilterCount: Int
        get() = listOf(
            underBudget15,
            selectedType != "Semua",
            selectedFacility != "Semua",
            onlyFavorites,
            sortByNearest
        ).count { it }
}

internal fun filterAndSortKos(
    allKos: List<Kos>,
    query: String,
    filter: SearchFilterState,
    userCoordinates: UserCoordinates?
): List<Kos> {
    val filtered = allKos.filter { kos ->
        val matchesQuery = query.isBlank() ||
            kos.name.contains(query, ignoreCase = true) ||
            kos.address.contains(query, ignoreCase = true) ||
            kos.roomType.contains(query, ignoreCase = true)

        val matchesBudget = !filter.underBudget15 || kos.priceInt <= 1_500_000
        val matchesType = filter.selectedType == "Semua" ||
            kos.roomType.equals(filter.selectedType, ignoreCase = true)
        val matchesFacility = filter.selectedFacility == "Semua" ||
            kos.facilities.any { it.equals(filter.selectedFacility, ignoreCase = true) }
        val matchesFavorite = !filter.onlyFavorites || kos.isFavorite

        matchesQuery && matchesBudget && matchesType && matchesFacility && matchesFavorite
    }

    if (!filter.sortByNearest) return filtered

    return if (userCoordinates != null) {
        filtered.sortedBy { kos ->
            LocationHelper.calculateDistanceMeters(
                userCoordinates.latitude,
                userCoordinates.longitude,
                kos.latitude,
                kos.longitude
            )
        }
    } else {
        filtered.sortedBy { it.distanceMeters }
    }
}

class SearchViewModel : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterState = MutableStateFlow(SearchFilterState())
    val filterState: StateFlow<SearchFilterState> = _filterState.asStateFlow()

    val gpsState: StateFlow<GpsUiState> = KostellaRepository.gpsState
    val syncState: StateFlow<SyncUiState> = KostellaRepository.syncState
    val pendingSyncCount: StateFlow<Int> = KostellaRepository.pendingSyncCount

    val kosList: StateFlow<List<Kos>> = combine(
        KostellaRepository.kosList,
        _searchQuery,
        _filterState,
        gpsState
    ) { allKos, query, filter, gps ->
        val coords = (gps as? GpsUiState.Ready)?.coordinates
        filterAndSortKos(allKos, query, filter, coords)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KostellaRepository.kosList.value
    )

    val userDistanceLabels: StateFlow<Map<Int, String>> = combine(
        KostellaRepository.kosList,
        gpsState
    ) { allKos, gps ->
        val coords = (gps as? GpsUiState.Ready)?.coordinates ?: return@combine emptyMap()
        allKos.associate { kos ->
            val meters = LocationHelper.calculateDistanceMeters(
                coords.latitude,
                coords.longitude,
                kos.latitude,
                kos.longitude
            )
            kos.id to LocationHelper.formatDistanceLabel(meters)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleBudgetFilter() {
        _filterState.value = _filterState.value.copy(
            underBudget15 = !_filterState.value.underBudget15
        )
    }

    fun selectRoomType(type: String) {
        _filterState.value = _filterState.value.copy(
            selectedType = if (_filterState.value.selectedType == type) "Semua" else type
        )
    }

    fun selectFacility(facility: String) {
        _filterState.value = _filterState.value.copy(
            selectedFacility = if (_filterState.value.selectedFacility == facility) "Semua" else facility
        )
    }

    fun toggleOnlyFavorites() {
        _filterState.value = _filterState.value.copy(
            onlyFavorites = !_filterState.value.onlyFavorites
        )
    }

    fun setSortByNearest(enabled: Boolean) {
        _filterState.value = _filterState.value.copy(sortByNearest = enabled)
    }

    fun toggleSortByNearest() {
        setSortByNearest(!_filterState.value.sortByNearest)
    }

    fun refreshUserLocation(context: Context) {
        KostellaRepository.refreshUserLocation(context)
    }

    fun onLocationPermissionDenied(isPermanent: Boolean) {
        KostellaRepository.onLocationPermissionDenied(isPermanent)
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _filterState.value = SearchFilterState()
    }

    fun toggleFavorite(kosId: Int) {
        KostellaRepository.toggleFavorite(kosId)
    }

    fun requestManualSync() {
        KostellaRepository.requestManualSync()
    }
}