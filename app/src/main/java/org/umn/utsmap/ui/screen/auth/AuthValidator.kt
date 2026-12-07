package org.umn.utsmap.ui.screen.auth

import android.util.Patterns

object AuthValidator {
    fun validateFullName(name: String): String? {
        return when {
            name.isBlank() -> "Nama lengkap wajib diisi"
            name.trim().length < 2 -> "Nama minimal 2 karakter"
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isBlank() -> "Email wajib diisi"
            !Patterns.EMAIL_ADDRESS.matcher(trimmed).matches() -> "Format email tidak valid"
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isBlank() -> "Kata sandi wajib diisi"
            password.length < 6 -> "Kata sandi minimal 6 karakter"
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirm: String): String? {
        return when {
            confirm.isBlank() -> "Konfirmasi kata sandi wajib diisi"
            password != confirm -> "Konfirmasi kata sandi tidak cocok"
            else -> null
        }
    }
}
