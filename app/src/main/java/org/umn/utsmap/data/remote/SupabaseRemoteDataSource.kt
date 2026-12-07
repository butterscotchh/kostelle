package org.umn.utsmap.data.remote

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SupabaseRemoteDataSource {
    private val client
        get() = SupabaseConfig.clientOrNull

    val isAvailable: Boolean
        get() = client != null

    fun currentUserId(): String? = client?.auth?.currentUserOrNull()?.id

    private suspend inline fun <T> safeRemoteCall(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (c: CancellationException) {
            throw c
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchProfile(userId: String): Result<ProfileDto?> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("profiles")
                .select {
                    filter { eq("id", userId) }
                }
                .decodeList<ProfileDto>()
                .firstOrNull()
        }
    }

    suspend fun fetchProfileByEmail(email: String): Result<ProfileDto?> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("profiles")
                .select {
                    filter { eq("email", email.trim().lowercase()) }
                }
                .decodeList<ProfileDto>()
                .firstOrNull()
        }
    }

    suspend fun upsertProfile(profile: ProfileDto): Result<Unit> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("profiles").upsert(profile)
            Unit
        }
    }

    suspend fun fetchAllKos(): Result<List<KosDto>> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("kos")
                .select()
                .decodeList<KosDto>()
        }
    }

    suspend fun upsertKos(kos: KosDto): Result<Unit> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("kos").upsert(kos)
            Unit
        }
    }

    suspend fun softDeleteKos(kosId: Int, updatedAt: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("kos").update(
                {
                    set("is_deleted", true)
                    set("updated_at", updatedAt)
                }
            ) {
                filter { eq("id", kosId) }
            }
            Unit
        }
    }

    suspend fun fetchRoomUnits(): Result<List<RoomUnitDto>> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("room_units")
                .select()
                .decodeList<RoomUnitDto>()
        }
    }

    suspend fun upsertRoomUnits(units: List<RoomUnitDto>): Result<Unit> = withContext(Dispatchers.IO) {
        if (units.isEmpty()) return@withContext Result.success(Unit)
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("room_units").upsert(units)
            Unit
        }
    }

    suspend fun fetchApplications(): Result<List<RentalApplicationDto>> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("rental_applications")
                .select()
                .decodeList<RentalApplicationDto>()
        }
    }

    suspend fun upsertApplication(application: RentalApplicationDto): Result<Unit> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("rental_applications").upsert(application)
            Unit
        }
    }

    suspend fun fetchInvoices(): Result<List<InvoiceDto>> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("invoices")
                .select()
                .decodeList<InvoiceDto>()
        }
    }

    suspend fun upsertInvoice(invoice: InvoiceDto): Result<Unit> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("invoices").upsert(invoice)
            Unit
        }
    }

    suspend fun upsertInvoices(invoices: List<InvoiceDto>): Result<Unit> = withContext(Dispatchers.IO) {
        if (invoices.isEmpty()) return@withContext Result.success(Unit)
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("invoices").upsert(invoices)
            Unit
        }
    }

    suspend fun fetchNotifications(): Result<List<NotificationDto>> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("notifications")
                .select()
                .decodeList<NotificationDto>()
        }
    }

    suspend fun upsertNotification(notification: NotificationDto): Result<Unit> = withContext(Dispatchers.IO) {
        val supabase = client ?: return@withContext Result.failure(IllegalStateException("Supabase belum dikonfigurasi"))
        safeRemoteCall {
            supabase.from("notifications").upsert(notification)
            Unit
        }
    }
}
