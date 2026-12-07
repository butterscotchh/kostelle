package org.umn.utsmap.ui.screen.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.SyncUiState
import org.umn.utsmap.util.DateTimeUtils

data class MonthlyCashflowPoint(
    val monthLabel: String,
    val incomeAmount: Int
)

data class OwnerDashboardUiState(
    val ownerName: String = "Pemilik Kos",
    val totalProperties: Int = 0,
    val totalRooms: Int = 0,
    val occupiedRooms: Int = 0,
    val availableRooms: Int = 0,
    val monthlyRevenue: Int = 0,
    val pendingRevenue: Int = 0,
    val cashflowPoints: List<MonthlyCashflowPoint> = emptyList(),
    val incomingApplications: List<RentalApplication> = emptyList()
)

class OwnerDashboardViewModel : ViewModel() {
    val syncState: StateFlow<SyncUiState> = KostellaRepository.syncState
    val pendingSyncCount: StateFlow<Int> = KostellaRepository.pendingSyncCount

    val uiState: StateFlow<OwnerDashboardUiState> = combine(
        KostellaRepository.userSession,
        KostellaRepository.kosList,
        KostellaRepository.invoices,
        KostellaRepository.applications
    ) { session, kosList, invoices, applications ->
        val totalRooms = kosList.sumOf { it.totalRooms }
        val availableRooms = kosList.sumOf { it.availableRooms }
        val occupiedRooms = kosList.sumOf { it.occupiedRooms }
        val paidRevenue = invoices.filter { it.status == "Lunas" }.sumOf { it.totalAmount }
        val unpaidRevenue = invoices.filter { it.status != "Lunas" }.sumOf { it.totalAmount }

        val today = DateTimeUtils.today()
        val cashflow = listOf(
            MonthlyCashflowPoint(DateTimeUtils.formatShortMonth(today.minusMonths(3)), 2650000),
            MonthlyCashflowPoint(DateTimeUtils.formatShortMonth(today.minusMonths(2)), 2950000),
            MonthlyCashflowPoint(DateTimeUtils.formatShortMonth(today.minusMonths(1)), 3120000),
            MonthlyCashflowPoint(DateTimeUtils.formatShortMonth(today), paidRevenue)
        )

        val sortedApplications = applications.sortedBy {
            when (it.status) {
                "Menunggu ACC" -> 0
                "Disetujui" -> 1
                else -> 2
            }
        }

        OwnerDashboardUiState(
            ownerName = session.fullName.ifBlank { "Pemilik Kos" },
            totalProperties = kosList.size,
            totalRooms = totalRooms,
            occupiedRooms = occupiedRooms,
            availableRooms = availableRooms,
            monthlyRevenue = paidRevenue,
            pendingRevenue = unpaidRevenue,
            cashflowPoints = cashflow,
            incomingApplications = sortedApplications
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OwnerDashboardUiState()
    )

    fun approveApplication(applicationId: String) {
        KostellaRepository.approveApplication(applicationId)
    }

    fun rejectApplication(applicationId: String) {
        KostellaRepository.rejectApplication(applicationId)
    }

    fun requestManualSync() {
        KostellaRepository.requestManualSync()
    }
}
