package org.umn.utsmap.ui.screen.payment

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.umn.utsmap.data.repository.KostellaRepository

class PaymentViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val invoiceIdArg: String? = savedStateHandle.get<String>("invoiceId")

    var selectedTab by mutableStateOf(0)
        private set

    var invoice by mutableStateOf(KostellaRepository.getInvoiceById(invoiceIdArg))
        private set

    var paymentStatus by mutableStateOf(invoice.status)
        private set

    var paymentProofUri by mutableStateOf(invoice.paymentProofUri)
        private set

    var isLoading by mutableStateOf(false)
        private set

    fun selectTab(index: Int) {
        selectedTab = index
    }

    fun updatePaymentProofUri(uriOrPath: String) {
        paymentProofUri = uriOrPath
    }

    fun payNow(onSuccess: () -> Unit = {}) {
        if (isLoading || paymentStatus == "Lunas") return
        val method = if (selectedTab == 0) "BCA Virtual Account" else "QRIS"
        viewModelScope.launch {
            isLoading = true
            paymentStatus = "Menunggu Verifikasi"
            delay(800)
            KostellaRepository.markInvoicePaid(
                invoiceId = invoice.invoiceId,
                paymentMethod = method,
                paymentProofUri = paymentProofUri
            )
            invoice = KostellaRepository.getInvoiceById(invoice.invoiceId)
            paymentStatus = invoice.status
            isLoading = false
            onSuccess()
        }
    }
}
