package org.umn.utsmap.ui.screen.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.SyncUiState

data class OwnerBillingUiState(
    val selectedFilter: String = "Semua",
    val invoices: List<Invoice> = emptyList(),
    val kosOptions: List<Kos> = emptyList(),
    val totalPaid: Int = 0,
    val totalUnpaid: Int = 0,
    val paidCount: Int = 0,
    val unpaidCount: Int = 0
)

class OwnerBillingViewModel : ViewModel() {
    private val _selectedFilter = MutableStateFlow("Semua")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val syncState: StateFlow<SyncUiState> = KostellaRepository.syncState
    val pendingSyncCount: StateFlow<Int> = KostellaRepository.pendingSyncCount

    val uiState: StateFlow<OwnerBillingUiState> = combine(
        KostellaRepository.invoices,
        KostellaRepository.kosList,
        _selectedFilter
    ) { allInvoices, kosList, filter ->
        val filtered = allInvoices
            .filter { inv ->
                when (filter) {
                    "Belum dibayar" -> inv.status != "Lunas" && inv.status != "Dibatalkan"
                    "Lunas" -> inv.status == "Lunas"
                    else -> true
                }
            }
            .sortedWith(
                compareBy(
                    {
                        when (it.status) {
                            "Menunggu Verifikasi" -> 0
                            "Belum dibayar" -> 1
                            "Lunas" -> 2
                            else -> 3
                        }
                    },
                    { it.dueDateEpochDay },
                    { it.monthIndex }
                )
            )
        val paidInvoices = allInvoices.filter { it.status == "Lunas" }
        val unpaidInvoices = allInvoices.filter { it.status != "Lunas" && it.status != "Dibatalkan" }

        OwnerBillingUiState(
            selectedFilter = filter,
            invoices = filtered,
            kosOptions = kosList,
            totalPaid = paidInvoices.sumOf { it.totalAmount },
            totalUnpaid = unpaidInvoices.sumOf { it.totalAmount },
            paidCount = paidInvoices.size,
            unpaidCount = unpaidInvoices.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OwnerBillingUiState()
    )

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun markPaidByOwner(invoiceId: String) {
        KostellaRepository.verifyInvoicePaidByOwner(invoiceId)
    }

    fun requestManualSync() {
        KostellaRepository.requestManualSync()
    }

    fun createBill(
        kosId: Int,
        tenantName: String,
        roomNumber: String,
        period: String,
        dueDate: String,
        rentAmount: Int,
        electricityFee: Int,
        waterFee: Int,
        laundryFee: Int
    ) {
        KostellaRepository.createOwnerInvoice(
            kosId = kosId,
            tenantName = tenantName,
            roomNumber = roomNumber,
            period = period,
            dueDate = dueDate,
            rentAmount = rentAmount,
            electricityFee = electricityFee,
            waterFee = waterFee,
            laundryFee = laundryFee
        )
    }
}
