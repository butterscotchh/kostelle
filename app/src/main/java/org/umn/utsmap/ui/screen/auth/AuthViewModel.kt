package org.umn.utsmap.ui.screen.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.UserRole

class AuthViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val fixedRole = when (savedStateHandle.get<String>("role")?.uppercase()) {
        "OWNER" -> UserRole.OWNER
        else -> UserRole.TENANT
    }

    private val _uiState = MutableStateFlow(AuthUiState(role = fixedRole))
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun updateEmail(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun updateFullName(fullName: String) {
        _uiState.update { it.copy(fullName = fullName, errorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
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

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val roleError = KostellaRepository.signInWithRole(
            email = current.email,
            role = current.role
        )
        if (roleError != null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = roleError) }
            return
        }
        _uiState.update { it.copy(isLoading = false) }
        onSuccess(current.role)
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

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        val roleError = KostellaRepository.registerWithRole(
            email = current.email,
            fullName = current.fullName,
            role = current.role
        )
        if (roleError != null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = roleError) }
            return
        }
        _uiState.update { it.copy(isLoading = false) }
        onSuccess(current.role)
    }
}
