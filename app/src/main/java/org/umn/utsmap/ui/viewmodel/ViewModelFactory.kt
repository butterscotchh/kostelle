package org.umn.utsmap.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import org.umn.utsmap.data.repository.KostellaLocalRepository
import org.umn.utsmap.ui.screen.account.AccountViewModel
import org.umn.utsmap.ui.screen.application.ApplicationViewModel
import org.umn.utsmap.ui.screen.auth.AuthViewModel
import org.umn.utsmap.ui.screen.detail.DetailViewModel
import org.umn.utsmap.ui.screen.landing.LandingViewModel
import org.umn.utsmap.ui.screen.notification.NotificationViewModel
import org.umn.utsmap.ui.screen.owner.ManageRoomsViewModel
import org.umn.utsmap.ui.screen.owner.OwnerAccountViewModel
import org.umn.utsmap.ui.screen.owner.OwnerBillingViewModel
import org.umn.utsmap.ui.screen.owner.OwnerDashboardViewModel
import org.umn.utsmap.ui.screen.payment.PaymentViewModel
import org.umn.utsmap.ui.screen.rental.RentalStatusViewModel
import org.umn.utsmap.ui.screen.search.SearchViewModel

class ViewModelFactory(
    private val localRepository: KostellaLocalRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val savedStateHandle = extras.createSavedStateHandle()
        return when {
            modelClass.isAssignableFrom(LandingViewModel::class.java) -> LandingViewModel() as T
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> AuthViewModel(savedStateHandle) as T
            modelClass.isAssignableFrom(SearchViewModel::class.java) -> SearchViewModel() as T
            modelClass.isAssignableFrom(DetailViewModel::class.java) -> DetailViewModel(savedStateHandle) as T
            modelClass.isAssignableFrom(ApplicationViewModel::class.java) -> ApplicationViewModel(savedStateHandle) as T
            modelClass.isAssignableFrom(PaymentViewModel::class.java) -> PaymentViewModel(savedStateHandle) as T
            modelClass.isAssignableFrom(NotificationViewModel::class.java) -> NotificationViewModel() as T
            modelClass.isAssignableFrom(RentalStatusViewModel::class.java) -> RentalStatusViewModel() as T
            modelClass.isAssignableFrom(AccountViewModel::class.java) -> AccountViewModel() as T
            modelClass.isAssignableFrom(OwnerDashboardViewModel::class.java) -> OwnerDashboardViewModel() as T
            modelClass.isAssignableFrom(ManageRoomsViewModel::class.java) -> ManageRoomsViewModel() as T
            modelClass.isAssignableFrom(OwnerBillingViewModel::class.java) -> OwnerBillingViewModel() as T
            modelClass.isAssignableFrom(OwnerAccountViewModel::class.java) -> OwnerAccountViewModel() as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}, repo=$localRepository")
        }
    }
}
