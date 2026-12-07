package org.umn.utsmap.ui.screen.detail

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.location.GpsUiState

class DetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val kosId: Int = savedStateHandle.get<String>("kosId")?.toIntOrNull() ?: 1

    val kos: StateFlow<Kos?> = KostellaRepository.kosList
        .map { list -> list.find { it.id == kosId } ?: list.firstOrNull() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = KostellaRepository.getKosById(kosId)
        )

    val isLoggedInTenant: StateFlow<Boolean> = KostellaRepository.userSession
        .map { it.isLoggedIn && it.role == UserRole.TENANT }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = KostellaRepository.userSession.value.let {
                it.isLoggedIn && it.role == UserRole.TENANT
            }
        )

    val gpsState: StateFlow<GpsUiState> = KostellaRepository.gpsState

    fun toggleFavorite() {
        val current = kos.value ?: return
        KostellaRepository.toggleFavorite(current.id)
    }

    fun refreshUserLocation(context: Context) {
        KostellaRepository.refreshUserLocation(context)
    }

    fun onLocationPermissionDenied(isPermanent: Boolean) {
        KostellaRepository.onLocationPermissionDenied(isPermanent)
    }
}