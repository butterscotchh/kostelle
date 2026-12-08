package org.umn.utsmap.ui.screen.rental

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.model.parseDurationMonths
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.SyncUiState

data class RentalItemUi(
    val application: RentalApplication,
    val nextUnpaidInvoice: Invoice?,
    val lastInvoice: Invoice?,
    val paidMonthsCount: Int,
    val totalInvoicesCount: Int,
    val durationMonths: Int,
    val monthlyAmount: Int,
    val isCurrentlyOccupied: Boolean,
    val kosAddress: String
)

class RentalStatusViewModel : ViewModel() {
    val syncState: StateFlow<SyncUiState> = KostellaRepository.syncState
    val pendingSyncCount: StateFlow<Int> = KostellaRepository.pendingSyncCount

    val isGuest: StateFlow<Boolean> = KostellaRepository.userSession
        .map { !it.isLoggedIn }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = !KostellaRepository.userSession.value.isLoggedIn
        )

    val rentals: StateFlow<List<RentalItemUi>> = combine(
        KostellaRepository.userSession,
        KostellaRepository.applications,
        KostellaRepository.invoices,
        KostellaRepository.kosList,
        KostellaRepository.roomUnits
    ) { session, applications, invoices, kosList, roomUnits ->
        if (!session.isLoggedIn) {
            emptyList()
        } else {
            val userEmail = session.email.trim()
            applications
                .filter { it.email.equals(userEmail, ignoreCase = true) }
                .map { app ->
                    val appInvoices = invoices
                        .filter { inv ->
                            inv.tenantEmail.equals(userEmail, ignoreCase = true) &&
                                (inv.applicationId == app.id ||
                                    (app.invoiceId.isNotBlank() && inv.invoiceId == app.invoiceId))
                        }
                        .sortedWith(compareBy({ it.dueDateEpochDay }, { it.monthIndex }))

                    val kos = kosList.find { it.id == app.kosId }
                    val matchingUnit = roomUnits.firstOrNull { unit ->
                        !unit.isDeleted &&
                            unit.kosId == app.kosId &&
                            unit.roomNumber.equals(app.roomNumber, ignoreCase = true)
                    }
                    val isRoomStillOccupied = matchingUnit?.isOccupied ?: true
                    val isCurrentlyOccupied = app.status == "Disetujui" && isRoomStillOccupied && kos != null

                    val monthlyEst = appInvoices.firstOrNull()?.totalAmount
                        ?: kos?.totalWithLaundry
                        ?: app.monthlyPrice

                    RentalItemUi(
                        application = app,
                        nextUnpaidInvoice = appInvoices.firstOrNull {
                            it.status != "Lunas" && it.status != "Dibatalkan"
                        },
                        lastInvoice = appInvoices.lastOrNull(),
                        paidMonthsCount = appInvoices.count { it.status == "Lunas" },
                        totalInvoicesCount = appInvoices.size,
                        durationMonths = parseDurationMonths(app.rentalDuration),
                        monthlyAmount = monthlyEst,
                        isCurrentlyOccupied = isCurrentlyOccupied,
                        kosAddress = kos?.address.orEmpty()
                    )
                }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun cancelPendingApplication(applicationId: String): Result<Unit> {
        return KostellaRepository.cancelPendingApplicationByTenant(applicationId)
    }

    fun requestManualSync() {
        KostellaRepository.requestManualSync()
    }
}
