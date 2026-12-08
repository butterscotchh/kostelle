package org.umn.utsmap.ui.screen.auth

import org.umn.utsmap.data.repository.UserRole

data class AuthUiState(
    val email: String = "",
    val fullName: String = "",
    val role: UserRole = UserRole.TENANT,
    val isLoading: Boolean = false,
    val isResettingPassword: Boolean = false,
    val resetPasswordError: String? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)
