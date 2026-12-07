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

data class AccountUiState(
    val isGuest: Boolean = true,
    val userName: String = "Guest",
    val userEmail: String = "Mode Tamu · Belum masuk akun",
    val phoneNumber: String = "",
    val address: String = "",
    val occupationOrBusiness: String = "",
    val emergencyOrBankInfo: String = "",
    val bio: String = "",
    val activeRole: UserRole = UserRole.TENANT,
    val favoriteKos: List<Kos> = emptyList(),
    val activeApplicationCount: Int = 0,
    val unpaidInvoiceCount: Int = 0
)

class AccountViewModel : ViewModel() {
    val uiState: StateFlow<AccountUiState> = combine(
        KostellaRepository.userSession,
        KostellaRepository.kosList,
        KostellaRepository.applications,
        KostellaRepository.invoices
    ) { session, kosList, apps, invoices ->
        val isGuest = !session.isLoggedIn
        AccountUiState(
            isGuest = isGuest,
            userName = if (isGuest) "Guest" else session.fullName.ifBlank { "Penghuni Kos" },
            userEmail = if (isGuest) "Masuk atau daftar untuk mengajukan sewa" else session.email,
            phoneNumber = if (isGuest) "" else session.phoneNumber,
            address = if (isGuest) "" else session.address,
            occupationOrBusiness = if (isGuest) "" else session.occupationOrBusiness,
            emergencyOrBankInfo = if (isGuest) "" else session.emergencyOrBankInfo,
            bio = if (isGuest) "" else session.bio,
            activeRole = if (session.role == UserRole.NONE) UserRole.TENANT else session.role,
            favoriteKos = kosList.filter { it.isFavorite },
            activeApplicationCount = if (isGuest) 0 else apps.count {
                it.email.equals(session.email.trim(), ignoreCase = true)
            },
            unpaidInvoiceCount = if (isGuest) 0 else invoices.count {
                it.tenantEmail.equals(session.email.trim(), ignoreCase = true) && it.status != "Lunas"
            }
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
        bio: String
    ) {
        KostellaRepository.updateProfile(
            fullName = fullName,
            phoneNumber = phoneNumber,
            address = address,
            occupationOrBusiness = occupationOrBusiness,
            emergencyOrBankInfo = emergencyOrBankInfo,
            bio = bio
        )
    }

    fun logoutToLanding() {
        KostellaRepository.signOut()
    }
}
