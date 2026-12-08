package org.umn.utsmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.utsmap.data.local.SyncStatus
import org.umn.utsmap.data.local.entity.InvoiceEntity
import org.umn.utsmap.data.local.entity.KosEntity
import org.umn.utsmap.data.local.entity.RentalApplicationEntity
import org.umn.utsmap.data.remote.KosDto
import org.umn.utsmap.data.remote.SupabaseConfig
import org.umn.utsmap.data.remote.toLocalEntity
import org.umn.utsmap.data.remote.toRemoteDto
import org.umn.utsmap.data.remote.toUserFriendlyMessage
import java.net.UnknownHostException

class SupabaseSerializationAndConfigTest {

    @Test
    fun configValidation_rejectsPlaceholdersAndAcceptsRealSupabaseConfig() {
        assertFalse(SupabaseConfig.isValidConfig("https://your-project.supabase.co", "your_supabase_key"))
        assertFalse(SupabaseConfig.isValidConfig("https://abc.supabase.co", ""))
        assertFalse(SupabaseConfig.isValidConfig("http://abc.supabase.co", "sb_publishable_123"))
        assertTrue(SupabaseConfig.isValidConfig("https://pqiqvznfwugfcjqngqdl.supabase.co", "sb_publishable_abc123"))
    }

    @Test
    fun kosDtoSerialization_roundTripsWithSnakeCaseFields() {
        val entity = KosEntity(
            id = 10,
            uuid = "uuid-kos-10",
            name = "Kos Asri",
            category = "Putri · 2 kamar",
            address = "Jl. Kaliurang",
            price = "Rp1.500.000 /bulan",
            rating = 4.9,
            reviewCount = 12,
            distanceToCampus = "500 m ke UGM",
            facilities = listOf("AC", "Wi-Fi"),
            imageRes = "kos1",
            imageUri = "https://example.supabase.co/storage/v1/object/public/kostella-media/kos/1.jpg",
            priceInt = 1500000,
            electricityFee = 100000,
            waterFee = 50000,
            laundryFee = 75000,
            availableRooms = 2,
            totalRooms = 6,
            roomType = "Putri",
            distanceMeters = 500,
            latitude = -7.761,
            longitude = 110.375,
            isFavorite = true,
            syncStatus = SyncStatus.PENDING_CREATE,
            updatedAt = 123456789L
        )
        val dto = entity.toRemoteDto(ownerId = "owner-uuid")
        val json = SupabaseConfig.jsonConfig.encodeToString(KosDto.serializer(), dto)
        assertTrue(json.contains("\"price_int\":1500000"))
        assertTrue(json.contains("\"image_url\""))
        assertTrue(json.contains("\"available_rooms\":2"))

        val decoded = SupabaseConfig.jsonConfig.decodeFromString(KosDto.serializer(), json)
        val restored = decoded.toLocalEntity()
        assertEquals(entity.id, restored.id)
        assertEquals(entity.name, restored.name)
        assertEquals(entity.imageUri, restored.imageUri)
        assertEquals(entity.facilities, restored.facilities)
        assertEquals(SyncStatus.SYNCED, restored.syncStatus)
    }

    @Test
    fun applicationAndInvoiceMappers_preserveKtpAndPaymentProofUrls() {
        val appEntity = RentalApplicationEntity(
            id = "APP-1",
            uuid = "app-uuid-1",
            kosId = 1,
            kosName = "Kos Cemara",
            roomNumber = "A-01",
            monthlyPrice = 1200000,
            fullName = "Budi",
            phoneNumber = "081234567890",
            email = "budi@example.com",
            rentalDuration = "3 Bulan",
            startDate = "1 Des 2026",
            startDateIso = "2026-12-01",
            notes = "",
            status = "Pending",
            invoiceId = "",
            submittedAt = "1 Des 2026",
            ktpImageUri = "https://cdn.example.com/ktp.jpg"
        )
        val restoredApp = appEntity.toRemoteDto(tenantUserId = "user-1").toLocalEntity()
        assertEquals("Pending", restoredApp.status)
        assertEquals("https://cdn.example.com/ktp.jpg", restoredApp.ktpImageUri)

        val invoiceEntity = InvoiceEntity(
            invoiceId = "INV-1",
            uuid = "inv-uuid-1",
            kosName = "Kos Cemara",
            roomNumber = "A-01",
            period = "Bulan 1/3",
            dueDate = "1 Des 2026",
            rentAmount = 1200000,
            electricityFee = 100000,
            waterFee = 50000,
            laundryFee = 75000,
            totalAmount = 1425000,
            status = "Lunas",
            vaNumber = "8808 0123",
            kosId = 1,
            tenantName = "Budi",
            tenantEmail = "budi@example.com",
            paymentProofUri = "https://cdn.example.com/proof.jpg"
        )
        val restoredInvoice = invoiceEntity.toRemoteDto(tenantUserId = "user-1").toLocalEntity()
        assertEquals("https://cdn.example.com/proof.jpg", restoredInvoice.paymentProofUri)
    }

    @Test
    fun exceptionMapper_translatesNetworkAndAuthMessages() {
        val offlineMsg = UnknownHostException("Unable to resolve host").toUserFriendlyMessage()
        assertTrue(offlineMsg.contains("koneksi internet", ignoreCase = true))

        val credsMsg = IllegalStateException("Invalid login credentials").toUserFriendlyMessage()
        assertEquals("Email atau kata sandi salah.", credsMsg)

        val verifyMsg = IllegalStateException("Email not confirmed").toUserFriendlyMessage()
        assertTrue(verifyMsg.contains("verifikasi", ignoreCase = true))
    }
}
