package org.umn.utsmap.ui.screen.landing

import androidx.lifecycle.ViewModel
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole

class LandingViewModel : ViewModel() {
    fun selectTenantRole() {
        KostellaRepository.enterAsGuestTenant()
    }

    fun selectOwnerRole() {
        KostellaRepository.setRole(UserRole.OWNER)
    }
}
