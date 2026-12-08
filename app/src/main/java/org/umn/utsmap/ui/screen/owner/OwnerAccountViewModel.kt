package org.umn.utsmap.ui.screen.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.isPendingApplicationStatus

data class OwnerAccountUiState(
    val ownerName: String = "Pemilik Kos",
    val ownerEmail: String = "",
    val phoneNumber: String = "",
    val address: String = "",
    val occupationOrBusiness: String = "",
    val emergencyOrBankInfo: String = "",
    val bio: String = "",
    val profileImageUri: String = "",
    val totalProperties: Int = 0,
    val totalRooms: Int = 0,
    val pendingApplications: Int = 0,
    val totalRevenue: Int = 0
)

class OwnerAccountViewModel : ViewModel() {
    val uiState: StateFlow<OwnerAccountUiState> = combine(
        KostellaRepository.userSession,
        KostellaRepository.kosList,
        KostellaRepository.applications,
        KostellaRepository.invoices
    ) { session, kosList, apps, invoices ->
        OwnerAccountUiState(
            ownerName = session.fullName.ifBlank { "Pemilik Kos" },
            ownerEmail = session.email.ifBlank { "Belum masuk akun" },
            phoneNumber = session.phoneNumber,
            address = session.address,
            occupationOrBusiness = session.occupationOrBusiness,
            emergencyOrBankInfo = session.emergencyOrBankInfo,
            bio = session.bio,
            profileImageUri = session.profileImageUri,
            totalProperties = kosList.size,
            totalRooms = kosList.sumOf { it.totalRooms },
            pendingApplications = apps.count { isPendingApplicationStatus(it.status) },
            totalRevenue = invoices.filter { it.status == "Lunas" }.sumOf { it.totalAmount }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OwnerAccountUiState()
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

    fun logout() {
        KostellaRepository.signOut()
    }
}
