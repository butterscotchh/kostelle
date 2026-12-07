package org.umn.utsmap.ui.screen.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole
import org.umn.utsmap.location.GpsUiState
import org.umn.utsmap.location.LocationHelper

data class AccountUiState(
    val isGuest: Boolean = true,
    val userName: String = "Guest",
    val userEmail: String = "Mode Tamu · Belum masuk akun",
    val phoneNumber: String = "",
    val address: String = "",
    val occupationOrBusiness: String = "",
    val emergencyOrBankInfo: String = "",
    val bio: String = "",
    val profileImageUri: String = "",
    val activeRole: UserRole = UserRole.TENANT,
    val favoriteKos: List<Kos> = emptyList(),
    val favoriteDistanceLabels: Map<Int, String> = emptyMap(),
    val activeApplicationCount: Int = 0,
    val unpaidInvoiceCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val lastSyncedAtLabel: String = "",
    val syncError: String? = null
)

class AccountViewModel : ViewModel() {
    private val syncInfoFlow = combine(
        KostellaRepository.pendingSyncCount,
        KostellaRepository.syncState
    ) { pendingCount, syncState ->
        pendingCount to syncState
    }

    val uiState: StateFlow<AccountUiState> = combine(
        KostellaRepository.userSession,
        KostellaRepository.kosList,
        KostellaRepository.applications,
        KostellaRepository.invoices,
        combine(KostellaRepository.gpsState, syncInfoFlow) { gps, sync -> gps to sync }
    ) { session, kosList, apps, invoices, gpsAndSync ->
        val (gps, syncInfo) = gpsAndSync
        val (pendingCount, syncState) = syncInfo
        val isGuest = !session.isLoggedIn
        val favoriteKos = kosList.filter { it.isFavorite }
        val coords = (gps as? GpsUiState.Ready)?.coordinates
        val distanceLabels = if (coords != null) {
            favoriteKos.associate { kos ->
                val meters = LocationHelper.calculateDistanceMeters(
                    coords.latitude,
                    coords.longitude,
                    kos.latitude,
                    kos.longitude
                )
                kos.id to LocationHelper.formatDistanceLabel(meters)
            }
        } else {
            emptyMap()
        }
        AccountUiState(
            isGuest = isGuest,
            userName = if (isGuest) "Guest" else session.fullName.ifBlank { "Penghuni Kos" },
            userEmail = if (isGuest) "Masuk atau daftar untuk mengajukan sewa" else session.email,
            phoneNumber = if (isGuest) "" else session.phoneNumber,
            address = if (isGuest) "" else session.address,
            occupationOrBusiness = if (isGuest) "" else session.occupationOrBusiness,
            emergencyOrBankInfo = if (isGuest) "" else session.emergencyOrBankInfo,
            bio = if (isGuest) "" else session.bio,
            profileImageUri = if (isGuest) "" else session.profileImageUri,
            activeRole = if (session.role == UserRole.NONE) UserRole.TENANT else session.role,
            favoriteKos = favoriteKos,
            favoriteDistanceLabels = distanceLabels,
            activeApplicationCount = if (isGuest) 0 else apps.count {
                it.email.equals(session.email.trim(), ignoreCase = true)
            },
            unpaidInvoiceCount = if (isGuest) 0 else invoices.count {
                it.tenantEmail.equals(session.email.trim(), ignoreCase = true) && it.status != "Lunas"
            },
            pendingSyncCount = pendingCount,
            isSyncing = syncState.isSyncing,
            isSupabaseConfigured = syncState.isSupabaseConfigured,
            lastSyncedAtLabel = syncState.lastSyncedAtLabel,
            syncError = syncState.lastError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AccountUiState()
    )

    fun updateProfile(
        fullName: String,
        phoneNumber: String,
        address: String,
        occupationOrBusiness: String,
        emergencyOrBankInfo: String,
        bio: String,
        profileImageUri: String? = null
    ) {
        KostellaRepository.updateProfile(
            fullName = fullName,
            phoneNumber = phoneNumber,
            address = address,
            occupationOrBusiness = occupationOrBusiness,
            emergencyOrBankInfo = emergencyOrBankInfo,
            bio = bio,
            profileImageUri = profileImageUri
        )
    }

    fun updateProfileImage(profileImageUri: String) {
        KostellaRepository.updateProfileImage(profileImageUri)
    }

    fun triggerSyncNow() {
        KostellaRepository.triggerBackgroundSync()
    }

    fun logoutToLanding() {
        KostellaRepository.signOut()
    }
}
