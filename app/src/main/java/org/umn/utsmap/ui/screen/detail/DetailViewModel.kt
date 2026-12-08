package org.umn.utsmap.ui.screen.detail

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.data.repository.isPendingApplicationStatus
import org.umn.utsmap.location.GpsUiState

class DetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val kosId: Int = savedStateHandle.get<String>("kosId")?.toIntOrNull() ?: 1

    val kos: StateFlow<Kos?> = combine(
        KostellaRepository.kosList,
        KostellaRepository.roomUnits
    ) { list, units ->
        val reconciled = KostellaRepository.reconcileKosWithRoomUnits(list, units)
        reconciled.find { it.id == kosId } ?: reconciled.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KostellaRepository.reconcileKosWithRoomUnits(
            KostellaRepository.kosList.value,
            KostellaRepository.roomUnits.value
        ).let { list -> list.find { it.id == kosId } ?: KostellaRepository.getKosById(kosId) }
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

    val pendingApplication: StateFlow<RentalApplication?> = combine(
        KostellaRepository.userSession,
        KostellaRepository.applications
    ) { session, applications ->
        if (!session.isLoggedIn || session.role != UserRole.TENANT) {
            null
        } else {
            val email = session.email.trim().lowercase()
            applications.firstOrNull { app ->
                isPendingApplicationStatus(app.status) &&
                    app.email.trim().lowercase() == email
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KostellaRepository.getActivePendingApplication()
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