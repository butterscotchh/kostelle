package org.umn.utsmap.ui.screen.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.umn.utsmap.data.remote.AuthOutcome
import org.umn.utsmap.data.remote.SupabaseConfig
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole

class AuthViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val fixedRole = when (savedStateHandle.get<String>("role")?.uppercase()) {
        "OWNER" -> UserRole.OWNER
        else -> UserRole.TENANT
    }

    private val _uiState = MutableStateFlow(
        AuthUiState(
            role = fixedRole,
            infoMessage = if (!SupabaseConfig.isConfigured) {
                "Konfigurasi Supabase belum diisi di Secrets AI Studio (SUPABASE_URL & SUPABASE_ANON_KEY)."
            } else {
                null
            }
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun updateEmail(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun updateFullName(fullName: String) {
        _uiState.update { it.copy(fullName = fullName, errorMessage = null) }
    }

    fun updateRole(role: UserRole) {
        if (role == UserRole.NONE || _uiState.value.role == role) return
        KostellaRepository.setRole(role)
        _uiState.update { it.copy(role = role, errorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun clearResetError() {
        _uiState.update { it.copy(resetPasswordError = null) }
    }

    fun resetPasswordDirect(
        email: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        val emailError = AuthValidator.validateEmail(email)
        val passError = AuthValidator.validatePassword(newPassword)
        val confirmError = AuthValidator.validateConfirmPassword(newPassword, confirmPassword)
        val validationError = emailError ?: passError ?: confirmError
        if (validationError != null) {
            _uiState.update { it.copy(resetPasswordError = validationError) }
            return
        }

        val cleanEmail = email.trim().lowercase()
        viewModelScope.launch {
            _uiState.update { it.copy(isResettingPassword = true, resetPasswordError = null) }
            val result = KostellaRepository.resetPasswordDirect(cleanEmail, newPassword)
            result.onSuccess { message ->
                _uiState.update {
                    it.copy(
                        email = cleanEmail,
                        isResettingPassword = false,
                        resetPasswordError = null,
                        errorMessage = null,
                        infoMessage = message
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isResettingPassword = false,
                        resetPasswordError = err.message ?: "Gagal mengubah kata sandi."
                    )
                }
            }
        }
    }

    fun login(password: String, onSuccess: (UserRole) -> Unit) {
        val current = _uiState.value
        val emailError = AuthValidator.validateEmail(current.email)
        val passwordError = AuthValidator.validatePassword(password)
        val validationError = emailError ?: passwordError
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (
                val outcome = KostellaRepository.signInWithRole(
                    email = current.email,
                    password = password,
                    role = current.role
                )
            ) {
                is AuthOutcome.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(outcome.account.role)
                }
                is AuthOutcome.RequiresEmailConfirmation -> {
                    _uiState.update {
                        it.copy(isLoading = false, infoMessage = outcome.message)
                    }
                }
                is AuthOutcome.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun register(password: String, confirmPassword: String, onSuccess: (UserRole) -> Unit) {
        val current = _uiState.value
        val nameError = AuthValidator.validateFullName(current.fullName)
        val emailError = AuthValidator.validateEmail(current.email)
        val passwordError = AuthValidator.validatePassword(password)
        val confirmError = AuthValidator.validateConfirmPassword(password, confirmPassword)
        val validationError = nameError ?: emailError ?: passwordError ?: confirmError
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (
                val outcome = KostellaRepository.registerWithRole(
                    email = current.email,
                    password = password,
                    fullName = current.fullName,
                    role = current.role
                )
            ) {
                is AuthOutcome.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(outcome.account.role)
                }
                is AuthOutcome.RequiresEmailConfirmation -> {
                    _uiState.update {
                        it.copy(isLoading = false, infoMessage = outcome.message)
                    }
                }
                is AuthOutcome.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }
}
