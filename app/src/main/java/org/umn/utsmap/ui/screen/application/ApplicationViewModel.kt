package org.umn.utsmap.ui.screen.application

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import org.umn.utsmap.data.model.ApplicationForm
import org.umn.utsmap.data.model.Kos
import org.umn.utsmap.data.model.RentalApplication
import org.umn.utsmap.data.model.parseDurationMonths
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.util.DateTimeUtils
import java.time.LocalDate

class ApplicationViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val kosId: Int = savedStateHandle.get<String>("kosId")?.toIntOrNull() ?: 1
    val selectedKos: Kos = KostellaRepository.getKosById(kosId)
    private val session = KostellaRepository.userSession.value
    private val initialDate: LocalDate = DateTimeUtils.today()

    var fullName by mutableStateOf(session.fullName)
        private set

    var phoneNumber by mutableStateOf(session.phoneNumber)
        private set

    var email by mutableStateOf(session.email)
        private set

    var rentalDuration by mutableStateOf("6 Bulan")
        private set

    var startDateIso by mutableStateOf(initialDate.toString())
        private set

    var startDate by mutableStateOf(DateTimeUtils.formatShortDate(initialDate))
        private set

    var notes by mutableStateOf("")
        private set

    var ktpImageUri by mutableStateOf("")
        private set

    var submitError by mutableStateOf<String?>(null)
        private set

    val activePendingApplication: RentalApplication?
        get() = KostellaRepository.getActivePendingApplication(email)
            ?: KostellaRepository.getActivePendingApplication()

    val hasPendingApplication: Boolean
        get() = activePendingApplication != null

    val durationMonths: Int
        get() = parseDurationMonths(rentalDuration)

    val monthlyTotal: Int
        get() = selectedKos.totalWithLaundry

    val isEmailValid: Boolean
        get() = email.isEmpty() || android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

    val isPhoneValid: Boolean
        get() = phoneNumber.length >= 9 && phoneNumber.all { it.isDigit() }

    val isFormValid: Boolean
        get() = !hasPendingApplication &&
            selectedKos.availableRooms > 0 &&
            fullName.isNotBlank() &&
            phoneNumber.isNotBlank() &&
            isPhoneValid &&
            email.isNotBlank() &&
            isEmailValid &&
            rentalDuration.isNotBlank() &&
            startDate.isNotBlank()

    fun updateFullName(value: String) {
        fullName = value
        submitError = null
    }

    fun updatePhoneNumber(value: String) {
        if (value.all { it.isDigit() }) {
            phoneNumber = value
            submitError = null
        }
    }

    fun updateEmail(value: String) {
        email = value
        submitError = null
    }

    fun updateRentalDuration(value: String) { rentalDuration = value }

    fun updateStartDateFromPicker(dateMillis: Long) {
        val localDate = DateTimeUtils.millisToLocalDate(dateMillis)
        startDateIso = localDate.toString()
        startDate = DateTimeUtils.formatShortDate(localDate)
    }

    fun updateNotes(value: String) { notes = value }
    fun updateKtpImageUri(value: String) { ktpImageUri = value }

    fun submitApplication(onSuccess: () -> Unit = {}) {
        val form = ApplicationForm(
            fullName = fullName.trim(),
            phoneNumber = phoneNumber.trim(),
            email = email.trim(),
            rentalDuration = rentalDuration.trim(),
            startDate = startDate.trim(),
            startDateIso = startDateIso,
            notes = notes.trim(),
            ktpImageUri = ktpImageUri
        )
        KostellaRepository.submitApplication(selectedKos.id, form)
            .onSuccess {
                submitError = null
                onSuccess()
            }
            .onFailure { err ->
                submitError = err.message ?: "Pengajuan sewa tidak dapat dikirim."
            }
    }
}