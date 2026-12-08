package org.umn.utsmap.data.remote

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.serialization.SerializationException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

fun Throwable.toUserFriendlyMessage(): String {
    val raw = message.orEmpty()
    val lower = raw.lowercase()
    return when {
        this is UnknownHostException || this is ConnectException || this is SocketTimeoutException ||
            this is HttpRequestException || lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") || lower.contains("timeout") ->
            "Tidak dapat terhubung ke server. Periksa koneksi internet Anda dan coba lagi."

        lower.contains("invalid login credentials") || lower.contains("invalid_credentials") ->
            "Email atau kata sandi salah."

        lower.contains("email not confirmed") ->
            "Email belum diverifikasi. Silakan cek kotak masuk email Anda terlebih dahulu."

        lower.contains("user already registered") || lower.contains("already been registered") ||
            lower.contains("already exists") ->
            "Email ini sudah terdaftar. Silakan masuk menggunakan akun Anda."

        lower.contains("password should be at least") || lower.contains("weak_password") ->
            "Kata sandi terlalu lemah. Gunakan minimal 6 karakter."

        lower.contains("invalid email") || lower.contains("unable to validate email") ->
            "Format email tidak valid."

        lower.contains("rate limit") || lower.contains("too many requests") ->
            "Terlalu banyak percobaan. Tunggu beberapa saat sebelum mencoba lagi."

        lower.contains("row-level security") || lower.contains("permission denied") ||
            lower.contains("jwt") -> {
            val detail = raw.lineSequence().firstOrNull()?.trim()?.take(90)
            if (!detail.isNullOrBlank()) {
                "Akses ditolak kebijakan RLS/sesi server ($detail)."
            } else {
                "Akses ditolak oleh kebijakan keamanan server. Pastikan akun Anda aktif dan skema RLS sudah dijalankan."
            }
        }

        lower.contains("akun dengan email tersebut tidak ditemukan") ->
            "Akun dengan email tersebut tidak ditemukan."

        lower.contains("kata sandi minimal 6 karakter") ->
            "Kata sandi minimal 6 karakter."

        lower.contains("reset_password_direct") &&
            (lower.contains("could not find") || lower.contains("does not exist")) ->
            "Fungsi lupa kata sandi belum aktif di Supabase. Jalankan skrip schema.sql terbaru."

        lower.contains("relation") && lower.contains("does not exist") ->
            "Tabel database Supabase belum dibuat. Jalankan skrip schema.sql di SQL Editor Supabase."

        this is RestException ->
            raw.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
                ?: "Terjadi kesalahan layanan (${statusCode})."

        this is SerializationException ->
            "Format respons server tidak sesuai."

        else ->
            raw.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
                ?: "Terjadi kesalahan tidak terduga. Silakan coba lagi."
    }
}
