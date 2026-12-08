package org.umn.utsmap.ui.screen.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.umn.utsmap.data.model.Invoice
import org.umn.utsmap.data.model.NotificationItem
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.SyncUiState

class NotificationViewModel : ViewModel() {
    private val _selectedFilter = MutableStateFlow("Semua")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val syncState: StateFlow<SyncUiState> = KostellaRepository.syncState
    val pendingSyncCount: StateFlow<Int> = KostellaRepository.pendingSyncCount

    val isGuest: StateFlow<Boolean> = KostellaRepository.userSession
        .map { !it.isLoggedIn }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = !KostellaRepository.userSession.value.isLoggedIn
        )

    val currentUserName: StateFlow<String> = KostellaRepository.userSession
        .map { session ->
            if (!session.isLoggedIn) "Guest · Mode Jelajah"
            else session.fullName.ifBlank { "Penghuni Kos" }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Guest · Mode Jelajah"
        )

    private val myInvoices = combine(
        KostellaRepository.userSession,
        KostellaRepository.invoices
    ) { session, invoices ->
        if (!session.isLoggedIn) {
            emptyList()
        } else {
            val email = session.email.trim()
            invoices
                .filter { it.tenantEmail.equals(email, ignoreCase = true) }
                .sortedWith(compareBy({ it.dueDateEpochDay }, { it.monthIndex }))
        }
    }

    val totalInvoiceCount: StateFlow<Int> = myInvoices
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val paidInvoiceCount: StateFlow<Int> = myInvoices
        .map { list -> list.count { it.status == "Lunas" } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val unpaidInvoiceCount: StateFlow<Int> = myInvoices
        .map { list -> list.count { it.status != "Lunas" && it.status != "Dibatalkan" } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val activeUnpaidInvoice: StateFlow<Invoice?> = myInvoices
        .map { list ->
            list.firstOrNull { it.status == "Belum dibayar" }
                ?: list.firstOrNull { it.status == "Menunggu Verifikasi" }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val filteredInvoices: StateFlow<List<Invoice>> = combine(
        myInvoices,
        _selectedFilter
    ) { invoices, filter ->
        invoices.filter { inv ->
            when (filter) {
                "Belum dibayar" -> inv.status != "Lunas" && inv.status != "Dibatalkan"
                "Lunas" -> inv.status == "Lunas"
                else -> true
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val myNotifications: StateFlow<List<NotificationItem>> = combine(
        KostellaRepository.userSession,
        KostellaRepository.notifications
    ) { session, notifications ->
        if (!session.isLoggedIn) {
            emptyList()
        } else {
            val email = session.email.trim()
            notifications.filter { it.recipientEmail.equals(email, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun requestManualSync() {
        KostellaRepository.requestManualSync()
    }
}