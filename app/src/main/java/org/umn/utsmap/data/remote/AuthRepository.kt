package org.umn.utsmap.data.remote

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.umn.utsmap.data.local.SessionPreferences
import org.umn.utsmap.data.repository.RegisteredAccount
import org.umn.utsmap.data.repository.UserRole
import java.util.concurrent.ConcurrentHashMap

sealed interface AuthOutcome {
    data class Success(
        val userId: String,
        val account: RegisteredAccount
    ) : AuthOutcome

    data class RequiresEmailConfirmation(
        val email: String,
        val message: String
    ) : AuthOutcome

    data class Error(val message: String) : AuthOutcome
}

class AuthRepository(
    private val remoteDataSource: SupabaseRemoteDataSource,
    private val sessionPreferences: SessionPreferences
) {
    private val verifiedProfileUserIds = ConcurrentHashMap.newKeySet<String>()

    private val client
        get() = SupabaseConfig.clientOrNull

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured && client != null

    val sessionStatusFlow: Flow<SessionStatus>
        get() = client?.auth?.sessionStatus ?: emptyFlow()

    suspend fun signIn(
        email: String,
        password: String,
        expectedRole: UserRole,
        cachedAccount: RegisteredAccount? = null
    ): AuthOutcome {
        val supabase = client
            ?: return AuthOutcome.Error(
                "Supabase belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_ANON_KEY di .env local mu."
            )

        val normalizedEmail = email.trim().lowercase()
        if (cachedAccount != null && cachedAccount.role != expectedRole) {
            val expectedLabel = if (cachedAccount.role == UserRole.OWNER) "Pemilik Kos" else "Pencari Kos"
            return AuthOutcome.Error("Email ini sudah terdaftar sebagai $expectedLabel. Gunakan portal yang sesuai.")
        }

        return try {
            supabase.auth.signInWith(Email) {
                this.email = normalizedEmail
                this.password = password
            }

            val user = supabase.auth.currentUserOrNull()
                ?: return AuthOutcome.Error("Sesi login tidak ditemukan. Silakan coba lagi.")

            val remoteProfileResult = remoteDataSource.fetchProfile(user.id)
            val remoteProfile = remoteProfileResult.getOrNull()
            if (remoteProfile != null) {
                verifiedProfileUserIds.add(user.id)
            }
            val resolvedRole = resolveRole(user, remoteProfile, expectedRole)
            if (resolvedRole != expectedRole) {
                runCatching { supabase.auth.signOut() }
                val actualLabel = if (resolvedRole == UserRole.OWNER) "Pemilik Kos" else "Pencari Kos"
                return AuthOutcome.Error(
                    "Email ini terdaftar sebagai $actualLabel. Silakan masuk melalui portal $actualLabel."
                )
            }

            val resolvedName = remoteProfile?.fullName?.takeIf { it.isNotBlank() }
                ?: user.metadataString("full_name")
                ?: cachedAccount?.fullName?.takeIf { it.isNotBlank() }
                ?: deriveNameFromEmail(normalizedEmail, resolvedRole)

            val account = RegisteredAccount(
                email = normalizedEmail,
                fullName = resolvedName,
                role = resolvedRole,
                phoneNumber = remoteProfile?.phoneNumber ?: cachedAccount?.phoneNumber.orEmpty(),
                address = remoteProfile?.address ?: cachedAccount?.address.orEmpty(),
                occupationOrBusiness = remoteProfile?.occupationOrBusiness ?: cachedAccount?.occupationOrBusiness.orEmpty(),
                emergencyOrBankInfo = remoteProfile?.emergencyOrBankInfo ?: cachedAccount?.emergencyOrBankInfo.orEmpty(),
                bio = remoteProfile?.bio ?: cachedAccount?.bio.orEmpty(),
                profileImageUri = remoteProfile?.profileImageUrl ?: cachedAccount?.profileImageUri.orEmpty()
            )

            if (remoteProfileResult.isSuccess && remoteProfile == null) {
                remoteDataSource.upsertProfile(
                    ProfileDto(
                        id = user.id,
                        email = normalizedEmail,
                        fullName = account.fullName,
                        role = account.role.name,
                        phoneNumber = account.phoneNumber,
                        address = account.address,
                        occupationOrBusiness = account.occupationOrBusiness,
                        emergencyOrBankInfo = account.emergencyOrBankInfo,
                        bio = account.bio,
                        profileImageUrl = account.profileImageUri,
                        updatedAt = System.currentTimeMillis()
                    )
                ).onSuccess { verifiedProfileUserIds.add(user.id) }
            }

            sessionPreferences.saveAuthenticatedSession(
                userId = user.id,
                email = normalizedEmail,
                fullName = account.fullName,
                role = account.role.name
            )
            AuthOutcome.Success(userId = user.id, account = account)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AuthOutcome.Error(t.toUserFriendlyMessage())
        }
    }

    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        role: UserRole,
        cachedAccount: RegisteredAccount? = null
    ): AuthOutcome {
        val supabase = client
            ?: return AuthOutcome.Error(
                "Supabase belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_ANON_KEY di panel Secrets AI Studio."
            )

        val normalizedEmail = email.trim().lowercase()
        val cleanName = fullName.trim()

        if (cachedAccount != null && cachedAccount.role != role) {
            val expectedLabel = if (cachedAccount.role == UserRole.OWNER) "Pemilik Kos" else "Pencari Kos"
            return AuthOutcome.Error(
                "Email ini sudah digunakan oleh akun $expectedLabel. Pencari dan Pemilik menggunakan akun terpisah."
            )
        }

        return try {
            val signedUpUser = supabase.auth.signUpWith(Email) {
                this.email = normalizedEmail
                this.password = password
                data = buildJsonObject {
                    put("full_name", JsonPrimitive(cleanName))
                    put("role", JsonPrimitive(role.name))
                }
            }

            val activeSession = supabase.auth.currentSessionOrNull()
            val currentUser = supabase.auth.currentUserOrNull() ?: signedUpUser
            val userId = currentUser?.id.orEmpty()

            if (activeSession == null) {
                return AuthOutcome.RequiresEmailConfirmation(
                    email = normalizedEmail,
                    message = "Pendaftaran berhasil! Cek kotak masuk email $normalizedEmail untuk verifikasi akun sebelum masuk."
                )
            }

            val profileDto = ProfileDto(
                id = userId,
                email = normalizedEmail,
                fullName = cleanName,
                role = role.name,
                phoneNumber = cachedAccount?.phoneNumber.orEmpty(),
                address = cachedAccount?.address.orEmpty(),
                occupationOrBusiness = cachedAccount?.occupationOrBusiness.orEmpty(),
                emergencyOrBankInfo = cachedAccount?.emergencyOrBankInfo.orEmpty(),
                bio = cachedAccount?.bio.orEmpty(),
                profileImageUrl = cachedAccount?.profileImageUri.orEmpty(),
                updatedAt = System.currentTimeMillis()
            )
            remoteDataSource.upsertProfile(profileDto)
                .onSuccess { verifiedProfileUserIds.add(userId) }

            val account = RegisteredAccount(
                email = normalizedEmail,
                fullName = cleanName,
                role = role,
                phoneNumber = profileDto.phoneNumber,
                address = profileDto.address,
                occupationOrBusiness = profileDto.occupationOrBusiness,
                emergencyOrBankInfo = profileDto.emergencyOrBankInfo,
                bio = profileDto.bio,
                profileImageUri = profileDto.profileImageUrl
            )

            sessionPreferences.saveAuthenticatedSession(
                userId = userId,
                email = normalizedEmail,
                fullName = cleanName,
                role = role.name
            )
            AuthOutcome.Success(userId = userId, account = account)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            AuthOutcome.Error(t.toUserFriendlyMessage())
        }
    }

    suspend fun fetchAccountFromAuthenticatedUser(user: UserInfo): Pair<String, RegisteredAccount>? {
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email.isBlank()) return null

        val remoteProfileResult = remoteDataSource.fetchProfile(user.id)
        val remoteProfile = remoteProfileResult.getOrNull()
        if (remoteProfile != null) {
            verifiedProfileUserIds.add(user.id)
        }
        val role = resolveRole(user, remoteProfile, UserRole.TENANT)
        val name = remoteProfile?.fullName?.takeIf { it.isNotBlank() }
            ?: user.metadataString("full_name")
            ?: deriveNameFromEmail(email, role)

        val account = RegisteredAccount(
            email = email,
            fullName = name,
            role = role,
            phoneNumber = remoteProfile?.phoneNumber.orEmpty(),
            address = remoteProfile?.address.orEmpty(),
            occupationOrBusiness = remoteProfile?.occupationOrBusiness.orEmpty(),
            emergencyOrBankInfo = remoteProfile?.emergencyOrBankInfo.orEmpty(),
            bio = remoteProfile?.bio.orEmpty(),
            profileImageUri = remoteProfile?.profileImageUrl.orEmpty()
        )
        if (remoteProfileResult.isSuccess && remoteProfile == null) {
            remoteDataSource.upsertProfile(
                ProfileDto(
                    id = user.id,
                    email = email,
                    fullName = account.fullName,
                    role = account.role.name,
                    phoneNumber = account.phoneNumber,
                    address = account.address,
                    occupationOrBusiness = account.occupationOrBusiness,
                    emergencyOrBankInfo = account.emergencyOrBankInfo,
                    bio = account.bio,
                    profileImageUrl = account.profileImageUri,
                    updatedAt = System.currentTimeMillis()
                )
            ).onSuccess { verifiedProfileUserIds.add(user.id) }
        }
        sessionPreferences.saveAuthenticatedSession(
            userId = user.id,
            email = email,
            fullName = account.fullName,
            role = account.role.name
        )
        return user.id to account
    }

    suspend fun ensureProfileRowExists(fallbackRole: UserRole) {
        val supabase = client ?: return
        val user = supabase.auth.currentUserOrNull() ?: return
        if (verifiedProfileUserIds.contains(user.id)) return

        val existingResult = remoteDataSource.fetchProfile(user.id)
        if (existingResult.isFailure) return
        if (existingResult.getOrNull() != null) {
            verifiedProfileUserIds.add(user.id)
            return
        }

        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email.isBlank()) return
        val effectiveFallback = if (fallbackRole == UserRole.NONE) UserRole.TENANT else fallbackRole
        val role = resolveRole(user, null, effectiveFallback)
        val fullName = user.metadataString("full_name") ?: deriveNameFromEmail(email, role)

        remoteDataSource.upsertProfile(
            ProfileDto(
                id = user.id,
                email = email,
                fullName = fullName,
                role = role.name,
                updatedAt = System.currentTimeMillis()
            )
        ).onSuccess { verifiedProfileUserIds.add(user.id) }
    }

    suspend fun pushProfileUpdate(account: RegisteredAccount) {
        val supabase = client ?: return
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        remoteDataSource.upsertProfile(
            ProfileDto(
                id = userId,
                email = account.email.trim().lowercase(),
                fullName = account.fullName,
                role = account.role.name,
                phoneNumber = account.phoneNumber,
                address = account.address,
                occupationOrBusiness = account.occupationOrBusiness,
                emergencyOrBankInfo = account.emergencyOrBankInfo,
                bio = account.bio,
                profileImageUrl = account.profileImageUri,
                updatedAt = System.currentTimeMillis()
            )
        ).onSuccess { verifiedProfileUserIds.add(userId) }
        sessionPreferences.saveAuthenticatedSession(
            userId = userId,
            email = account.email.trim().lowercase(),
            fullName = account.fullName,
            role = account.role.name
        )
    }

    suspend fun resetPasswordDirect(email: String, newPassword: String): Result<String> {
        val supabase = client
            ?: return Result.failure(
                IllegalStateException(
                    "Supabase belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_ANON_KEY di .env local mu."
                )
            )

        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail.isBlank() || !normalizedEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Masukkan format email yang valid."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("Kata sandi baru minimal 6 karakter."))
        }

        return try {
            withContext(Dispatchers.IO) {
                supabase.postgrest.rpc(
                    function = "reset_password_direct",
                    parameters = buildJsonObject {
                        put("target_email", JsonPrimitive(normalizedEmail))
                        put("new_password", JsonPrimitive(newPassword))
                    }
                )
            }
            Result.success("Kata sandi untuk $normalizedEmail berhasil diubah. Silakan masuk sekarang.")
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(IllegalStateException(t.toUserFriendlyMessage(), t))
        }
    }

    suspend fun signOut() {
        verifiedProfileUserIds.clear()
        runCatching { client?.auth?.signOut() }
        sessionPreferences.clearSession()
    }

    private fun resolveRole(
        user: UserInfo,
        remoteProfile: ProfileDto?,
        fallback: UserRole
    ): UserRole {
        val rawRole = remoteProfile?.role?.takeIf { it.isNotBlank() }
            ?: user.metadataString("role")
            ?: fallback.name
        return when (rawRole.uppercase()) {
            UserRole.OWNER.name -> UserRole.OWNER
            UserRole.TENANT.name -> UserRole.TENANT
            else -> fallback
        }
    }

    private fun UserInfo.metadataString(key: String): String? {
        return userMetadata?.get(key)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }

    private fun deriveNameFromEmail(email: String, role: UserRole): String {
        return email.substringBefore("@")
            .replace('.', ' ')
            .replace('_', ' ')
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifBlank { if (role == UserRole.OWNER) "Pemilik Kos" else "Penghuni Kos" }
    }
}
