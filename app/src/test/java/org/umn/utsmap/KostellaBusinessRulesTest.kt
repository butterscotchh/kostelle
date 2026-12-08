package org.umn.utsmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.utsmap.data.dummy.DummyData
import org.umn.utsmap.data.local.entity.RoomUnitEntity
import org.umn.utsmap.data.model.ApplicationForm
import org.umn.utsmap.data.repository.KostellaRepository
import org.umn.utsmap.data.repository.isPendingApplicationStatus
import java.util.UUID

class KostellaBusinessRulesTest {

    @Test
    fun isPendingApplicationStatus_recognizesPendingAndLegacyAliases() {
        assertTrue(isPendingApplicationStatus("Pending"))
        assertTrue(isPendingApplicationStatus("pending"))
        assertTrue(isPendingApplicationStatus("Menunggu ACC"))
        assertFalse(isPendingApplicationStatus("Disetujui"))
        assertFalse(isPendingApplicationStatus("Ditolak"))
        assertFalse(isPendingApplicationStatus("Dibatalkan"))
    }

    @Test
    fun submitApplication_blocksApplyingToAnyKosWhilePending() {
        val uniqueEmail = "tenant-${UUID.randomUUID()}@example.com"
        val form = ApplicationForm(
            fullName = "Sinta Uji",
            phoneNumber = "081299988877",
            email = uniqueEmail,
            rentalDuration = "1 Bulan",
            startDate = "10 Des 2026",
            startDateIso = "2026-12-10",
            notes = ""
        )

        val firstResult = KostellaRepository.submitApplication(kosId = 1, form = form)
        assertTrue(firstResult.isSuccess)
        val createdApp = firstResult.getOrThrow()
        assertEquals("Pending", createdApp.status)

        val secondSameKos = KostellaRepository.submitApplication(kosId = 1, form = form)
        assertTrue(secondSameKos.isFailure)

        val secondDifferentKos = KostellaRepository.submitApplication(kosId = 2, form = form)
        assertTrue(secondDifferentKos.isFailure)
        assertTrue(secondDifferentKos.exceptionOrNull()?.message?.contains("Pending") == true)

        KostellaRepository.rejectApplication(createdApp.id)

        val afterDecision = KostellaRepository.submitApplication(kosId = 2, form = form)
        assertTrue(afterDecision.isSuccess)
        KostellaRepository.rejectApplication(afterDecision.getOrThrow().id)
    }

    @Test
    fun paymentFlow_setsWaitingVerificationThenRequiresManualOwnerConfirmation() {
        val invoice = KostellaRepository.createOwnerInvoice(
            kosId = 1,
            tenantName = "Budi Verifikasi",
            roomNumber = "A-09",
            period = "Desember 2026",
            dueDate = "20 Des 2026",
            rentAmount = 1200000,
            electricityFee = 100000,
            waterFee = 50000,
            laundryFee = 0
        )
        assertEquals("Belum dibayar", invoice.status)

        KostellaRepository.submitInvoicePayment(
            invoiceId = invoice.invoiceId,
            paymentMethod = "QRIS Instan",
            paymentProofUri = "https://cdn.example.com/bukti-bayar.jpg"
        )
        val waitingInvoice = KostellaRepository.getInvoiceById(invoice.invoiceId)
        assertEquals("Menunggu Verifikasi", waitingInvoice.status)
        assertEquals("https://cdn.example.com/bukti-bayar.jpg", waitingInvoice.paymentProofUri)

        KostellaRepository.verifyInvoicePaidByOwner(invoice.invoiceId)
        val paidInvoice = KostellaRepository.getInvoiceById(invoice.invoiceId)
        assertEquals("Lunas", paidInvoice.status)
    }

    @Test
    fun cancelPendingApplicationByTenant_unblocksRentAndBlocksOwnerApproval() {
        val uniqueEmail = "cancel-${UUID.randomUUID()}@example.com"
        val form = ApplicationForm(
            fullName = "Rina Batal",
            phoneNumber = "081234567890",
            email = uniqueEmail,
            rentalDuration = "3 Bulan",
            startDate = "12 Des 2026",
            startDateIso = "2026-12-12",
            notes = ""
        )

        val submitted = KostellaRepository.submitApplication(kosId = 1, form = form).getOrThrow()
        assertTrue(KostellaRepository.hasPendingApplication(uniqueEmail))

        val cancelResult = KostellaRepository.cancelPendingApplicationByTenant(submitted.id)
        assertTrue(cancelResult.isSuccess)
        assertFalse(KostellaRepository.hasPendingApplication(uniqueEmail))

        val cancelledApp = KostellaRepository.applications.value.first { it.id == submitted.id }
        assertEquals("Dibatalkan", cancelledApp.status)
        assertEquals("", cancelledApp.invoiceId)

        val approveAfterCancel = KostellaRepository.approveApplication(submitted.id)
        assertTrue(approveAfterCancel.isFailure)

        val retrySubmit = KostellaRepository.submitApplication(kosId = 2, form = form)
        assertTrue(retrySubmit.isSuccess)
        val secondApp = retrySubmit.getOrThrow()
        assertTrue(KostellaRepository.approveApplication(secondApp.id).isSuccess)

        val cancelApproved = KostellaRepository.cancelPendingApplicationByTenant(secondApp.id)
        assertTrue(cancelApproved.isFailure)
    }

    @Test
    fun reconcileKosWithRoomUnits_syncsStaleKosAvailabilityToActualRoomUnits() {
        val staleKos = DummyData.kosList.first().copy(
            id = 999,
            roomType = "Putri",
            totalRooms = 4,
            availableRooms = 1,
            category = "Putri · 1 kamar"
        )
        val roomUnits = listOf(
            RoomUnitEntity(uuid = "u1", kosId = 999, roomNumber = "K999-01", isOccupied = true, tenantName = "Ayu"),
            RoomUnitEntity(uuid = "u2", kosId = 999, roomNumber = "K999-02", isOccupied = false, tenantName = ""),
            RoomUnitEntity(uuid = "u3", kosId = 999, roomNumber = "K999-03", isOccupied = false, tenantName = ""),
            RoomUnitEntity(uuid = "u4", kosId = 999, roomNumber = "K999-04", isOccupied = false, tenantName = "")
        )

        val reconciled = KostellaRepository.reconcileKosWithRoomUnits(listOf(staleKos), roomUnits).first()
        assertEquals(3, reconciled.availableRooms)
        assertEquals(4, reconciled.totalRooms)
        assertEquals("Putri · 3 kamar", reconciled.category)
    }
}
