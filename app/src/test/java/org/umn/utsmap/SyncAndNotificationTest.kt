package org.umn.utsmap

import androidx.work.WorkInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.utsmap.data.local.SyncStatus
import org.umn.utsmap.data.local.dao.InvoiceDao
import org.umn.utsmap.data.local.dao.KosDao
import org.umn.utsmap.data.local.dao.LocalAccountDao
import org.umn.utsmap.data.local.dao.NotificationDao
import org.umn.utsmap.data.local.dao.RentalApplicationDao
import org.umn.utsmap.data.local.dao.RoomUnitDao
import org.umn.utsmap.data.local.entity.InvoiceEntity
import org.umn.utsmap.data.local.entity.KosEntity
import org.umn.utsmap.data.local.entity.LocalAccountEntity
import org.umn.utsmap.data.local.entity.NotificationEntity
import org.umn.utsmap.data.local.entity.RentalApplicationEntity
import org.umn.utsmap.data.local.entity.RoomUnitEntity
import org.umn.utsmap.data.repository.KostellaLocalRepository
import org.umn.utsmap.data.repository.SyncUiState
import org.umn.utsmap.notification.KostellaNotificationHelper
import org.umn.utsmap.ui.components.SyncBadgeMode
import org.umn.utsmap.ui.components.resolveSyncBadgeMode
import org.umn.utsmap.worker.SyncScheduler

class SyncAndNotificationTest {

    @Test
    fun constants_matchContractForTagAndChannels() {
        assertEquals("TAG_SYNC", SyncScheduler.TAG_SYNC)
        assertEquals("kostella_billing", KostellaNotificationHelper.CHANNEL_BILLING_ID)
        assertEquals("kostella_sync", KostellaNotificationHelper.CHANNEL_SYNC_ID)
    }

    @Test
    fun resolveSyncBadgeMode_handlesAllConnectivityAndWorkStates() {
        assertEquals(
            SyncBadgeMode.LOCAL_ONLY,
            resolveSyncBadgeMode(
                isSupabaseConfigured = false,
                isOnline = true,
                isSyncing = false,
                workState = null,
                pendingSyncCount = 3
            )
        )
        assertEquals(
            SyncBadgeMode.SYNCING,
            resolveSyncBadgeMode(
                isSupabaseConfigured = true,
                isOnline = true,
                isSyncing = true,
                workState = WorkInfo.State.ENQUEUED,
                pendingSyncCount = 1
            )
        )
        assertEquals(
            SyncBadgeMode.SYNCING,
            resolveSyncBadgeMode(
                isSupabaseConfigured = true,
                isOnline = true,
                isSyncing = false,
                workState = WorkInfo.State.RUNNING,
                pendingSyncCount = 0
            )
        )
        assertEquals(
            SyncBadgeMode.OFFLINE,
            resolveSyncBadgeMode(
                isSupabaseConfigured = true,
                isOnline = false,
                isSyncing = false,
                workState = WorkInfo.State.ENQUEUED,
                pendingSyncCount = 2
            )
        )
        assertEquals(
            SyncBadgeMode.SYNCED,
            resolveSyncBadgeMode(
                isSupabaseConfigured = true,
                isOnline = true,
                isSyncing = false,
                workState = WorkInfo.State.ENQUEUED,
                pendingSyncCount = 0
            )
        )
        assertEquals(
            SyncBadgeMode.PENDING,
            resolveSyncBadgeMode(
                isSupabaseConfigured = true,
                isOnline = true,
                isSyncing = false,
                workState = WorkInfo.State.SUCCEEDED,
                pendingSyncCount = 2
            )
        )
        assertEquals(
            SyncBadgeMode.SYNCED,
            resolveSyncBadgeMode(
                isSupabaseConfigured = true,
                isOnline = true,
                isSyncing = false,
                workState = WorkInfo.State.SUCCEEDED,
                pendingSyncCount = 0
            )
        )
    }

    @Test
    fun syncUiState_tracksOfflineAndSyncFlagsCorrectly() {
        val initial = SyncUiState(isOnline = false, isSupabaseConfigured = true)
        assertFalse(initial.isOnline)
        assertFalse(initial.isSyncing)
        assertTrue(initial.isSupabaseConfigured)

        val running = initial.copy(isOnline = true, isSyncing = true, workState = WorkInfo.State.RUNNING)
        assertTrue(running.isOnline)
        assertTrue(running.isSyncing)
        assertEquals(WorkInfo.State.RUNNING, running.workState)
    }

    @Test
    fun localRepository_lastWriteWinsAndUuidAntiDuplication() = runBlocking {
        val kosDao = FakeKosDao()
        val roomDao = FakeRoomUnitDao()
        val appDao = FakeApplicationDao()
        val invDao = FakeInvoiceDao()
        val notifDao = FakeNotificationDao()
        val accountDao = FakeLocalAccountDao()

        val repo = KostellaLocalRepository(
            kosDao = kosDao,
            roomUnitDao = roomDao,
            applicationDao = appDao,
            invoiceDao = invDao,
            notificationDao = notifDao,
            localAccountDao = accountDao
        )

        val localPendingKos = KosEntity(
            id = 101,
            uuid = "uuid-kos-101",
            name = "Kos Lokal Baru",
            category = "Putri",
            address = "Jl. Lokal",
            price = "Rp1.500.000 /bulan",
            rating = 4.8,
            reviewCount = 0,
            distanceToCampus = "300 m",
            facilities = listOf("AC"),
            imageRes = "kos1",
            priceInt = 1500000,
            electricityFee = 100000,
            waterFee = 50000,
            laundryFee = 0,
            availableRooms = 2,
            totalRooms = 4,
            roomType = "Putri",
            distanceMeters = 300,
            isFavorite = true,
            syncStatus = SyncStatus.PENDING_UPDATE,
            updatedAt = 2_000L
        )
        kosDao.insertKos(localPendingKos)
        assertEquals(1, repo.pendingSyncCount.first())

        val olderRemote = localPendingKos.copy(
            name = "Kos Remote Lama",
            isFavorite = false,
            syncStatus = SyncStatus.SYNCED,
            updatedAt = 1_500L
        )
        repo.mergeRemoteKos(listOf(olderRemote))
        assertEquals("Kos Lokal Baru", kosDao.getKosById(101)?.name)
        assertEquals(SyncStatus.PENDING_UPDATE, kosDao.getKosById(101)?.syncStatus)

        val newerRemote = localPendingKos.copy(
            name = "Kos Remote Terbaru",
            isFavorite = false,
            syncStatus = SyncStatus.SYNCED,
            updatedAt = 3_000L
        )
        repo.mergeRemoteKos(listOf(newerRemote))
        val merged = kosDao.getKosById(101)
        assertEquals("Kos Remote Terbaru", merged?.name)
        assertTrue(merged?.isFavorite == true)
        assertEquals(SyncStatus.SYNCED, merged?.syncStatus)
        assertEquals(0, repo.pendingSyncCount.first())

        val inv1 = InvoiceEntity(
            invoiceId = "INV-2026-01",
            uuid = "uuid-inv-1",
            kosName = "Kos Melati",
            roomNumber = "A-01",
            period = "Des 2026",
            dueDate = "10 Des 2026",
            rentAmount = 1500000,
            electricityFee = 0,
            waterFee = 0,
            laundryFee = 0,
            totalAmount = 1500000,
            status = "Belum dibayar",
            vaNumber = "88081234",
            kosId = 101,
            tenantName = "Andini",
            syncStatus = SyncStatus.PENDING_CREATE,
            updatedAt = 1_000L
        )
        repo.upsertInvoice(inv1)
        repo.upsertInvoice(inv1.copy(status = "Lunas", syncStatus = SyncStatus.PENDING_UPDATE))
        assertEquals(1, invDao.getInvoiceCount())
        assertEquals(SyncStatus.PENDING_CREATE, invDao.getInvoiceById("INV-2026-01")?.syncStatus)
    }
}

private class FakeKosDao : KosDao {
    private val store = LinkedHashMap<Int, KosEntity>()
    private val flow = MutableStateFlow<List<KosEntity>>(emptyList())

    private fun emit() {
        flow.value = store.values.filter { !it.isDeleted }.sortedByDescending { it.id }
    }

    override fun getAllKos(): Flow<List<KosEntity>> = flow
    override suspend fun getAllKosOnce(): List<KosEntity> = flow.value
    override suspend fun getKosCount(): Int = store.size
    override suspend fun getMaxKosId(): Int = store.keys.maxOrNull() ?: 0
    override suspend fun getKosById(id: Int): KosEntity? = store[id]
    override suspend fun insertKos(kos: KosEntity) {
        store[kos.id] = kos
        emit()
    }
    override suspend fun insertAllKos(list: List<KosEntity>) {
        list.forEach { store[it.id] = it }
        emit()
    }
    override suspend fun deleteKos(kos: KosEntity) {
        store.remove(kos.id)
        emit()
    }
    override suspend fun markKosDeleted(kosId: Int, syncStatus: String, updatedAt: Long) {
        store[kosId]?.let { store[kosId] = it.copy(isDeleted = true, syncStatus = syncStatus, updatedAt = updatedAt) }
        emit()
    }
    override suspend fun getPendingSyncKos(): List<KosEntity> = store.values.filter { it.syncStatus != SyncStatus.SYNCED }
    override suspend fun markSynced(kosId: Int) {
        store[kosId]?.let { store[kosId] = it.copy(syncStatus = SyncStatus.SYNCED) }
        emit()
    }
    override suspend fun updateFavorite(kosId: Int, isFavorite: Boolean) {
        store[kosId]?.let { store[kosId] = it.copy(isFavorite = isFavorite) }
        emit()
    }
}

private class FakeRoomUnitDao : RoomUnitDao {
    private val store = LinkedHashMap<String, RoomUnitEntity>()
    private val flow = MutableStateFlow<List<RoomUnitEntity>>(emptyList())

    private fun emit() {
        flow.value = store.values.filter { !it.isDeleted }
    }

    override fun getAllRoomUnits(): Flow<List<RoomUnitEntity>> = flow
    override fun getRoomUnitsByKos(kosId: Int): Flow<List<RoomUnitEntity>> =
        flow.map { list -> list.filter { it.kosId == kosId } }
    override suspend fun getRoomUnitsByKosOnce(kosId: Int): List<RoomUnitEntity> =
        store.values.filter { it.kosId == kosId && !it.isDeleted }
    override suspend fun getRoomUnitByUuid(uuid: String): RoomUnitEntity? = store[uuid]
    override suspend fun getRoomUnitCount(): Int = store.size
    override suspend fun insertRoomUnit(roomUnit: RoomUnitEntity) {
        store[roomUnit.uuid] = roomUnit
        emit()
    }
    override suspend fun insertAllRoomUnits(list: List<RoomUnitEntity>) {
        list.forEach { store[it.uuid] = it }
        emit()
    }
    override suspend fun markRoomUnitsDeletedByKos(kosId: Int, syncStatus: String, updatedAt: Long) {
        store.entries.forEach { (k, v) ->
            if (v.kosId == kosId) store[k] = v.copy(isDeleted = true, syncStatus = syncStatus, updatedAt = updatedAt)
        }
        emit()
    }
    override suspend fun getPendingSyncRoomUnits(): List<RoomUnitEntity> =
        store.values.filter { it.syncStatus != SyncStatus.SYNCED }
    override suspend fun markSynced(uuid: String) {
        store[uuid]?.let { store[uuid] = it.copy(syncStatus = SyncStatus.SYNCED) }
        emit()
    }
}

private class FakeApplicationDao : RentalApplicationDao {
    private val store = LinkedHashMap<String, RentalApplicationEntity>()
    private val flow = MutableStateFlow<List<RentalApplicationEntity>>(emptyList())

    private fun emit() {
        flow.value = store.values.filter { !it.isDeleted }
    }

    override fun getAllApplications(): Flow<List<RentalApplicationEntity>> = flow
    override suspend fun getApplicationCount(): Int = store.size
    override suspend fun getApplicationById(id: String): RentalApplicationEntity? = store[id]
    override suspend fun insertApplication(application: RentalApplicationEntity) {
        store[application.id] = application
        emit()
    }
    override suspend fun insertAllApplications(list: List<RentalApplicationEntity>) {
        list.forEach { store[it.id] = it }
        emit()
    }
    override suspend fun deleteApplication(application: RentalApplicationEntity) {
        store.remove(application.id)
        emit()
    }
    override suspend fun getPendingSyncApplications(): List<RentalApplicationEntity> =
        store.values.filter { it.syncStatus != SyncStatus.SYNCED }
    override suspend fun markSynced(id: String) {
        store[id]?.let { store[id] = it.copy(syncStatus = SyncStatus.SYNCED) }
        emit()
    }
}

private class FakeInvoiceDao : InvoiceDao {
    private val store = LinkedHashMap<String, InvoiceEntity>()
    private val flow = MutableStateFlow<List<InvoiceEntity>>(emptyList())

    private fun emit() {
        flow.value = store.values.filter { !it.isDeleted }
    }

    override fun getAllInvoices(): Flow<List<InvoiceEntity>> = flow
    override suspend fun getInvoiceCount(): Int = store.size
    override suspend fun getInvoiceById(invoiceId: String): InvoiceEntity? = store[invoiceId]
    override suspend fun insertInvoice(invoice: InvoiceEntity) {
        store[invoice.invoiceId] = invoice
        emit()
    }
    override suspend fun insertAllInvoices(list: List<InvoiceEntity>) {
        list.forEach { store[it.invoiceId] = it }
        emit()
    }
    override suspend fun deleteInvoice(invoice: InvoiceEntity) {
        store.remove(invoice.invoiceId)
        emit()
    }
    override suspend fun getPendingSyncInvoices(): List<InvoiceEntity> =
        store.values.filter { it.syncStatus != SyncStatus.SYNCED }
    override suspend fun markSynced(invoiceId: String) {
        store[invoiceId]?.let { store[invoiceId] = it.copy(syncStatus = SyncStatus.SYNCED) }
        emit()
    }
}

private class FakeNotificationDao : NotificationDao {
    private val store = LinkedHashMap<String, NotificationEntity>()
    private val flow = MutableStateFlow<List<NotificationEntity>>(emptyList())

    private fun emit() {
        flow.value = store.values.filter { !it.isDeleted }
    }

    override fun getAllNotifications(): Flow<List<NotificationEntity>> = flow
    override suspend fun getNotificationCount(): Int = store.size
    override suspend fun getNotificationById(id: String): NotificationEntity? = store[id]
    override suspend fun insertNotification(notification: NotificationEntity) {
        store[notification.id] = notification
        emit()
    }
    override suspend fun insertAllNotifications(list: List<NotificationEntity>) {
        list.forEach { store[it.id] = it }
        emit()
    }
    override suspend fun deleteNotification(notification: NotificationEntity) {
        store.remove(notification.id)
        emit()
    }
    override suspend fun getPendingSyncNotifications(): List<NotificationEntity> =
        store.values.filter { it.syncStatus != SyncStatus.SYNCED }
    override suspend fun markSynced(id: String) {
        store[id]?.let { store[id] = it.copy(syncStatus = SyncStatus.SYNCED) }
        emit()
    }
}

private class FakeLocalAccountDao : LocalAccountDao {
    private val store = LinkedHashMap<String, LocalAccountEntity>()
    private val flow = MutableStateFlow<List<LocalAccountEntity>>(emptyList())

    private fun emit() {
        flow.value = store.values.toList()
    }

    override fun getAllAccounts(): Flow<List<LocalAccountEntity>> = flow
    override suspend fun getAllAccountsOnce(): List<LocalAccountEntity> = store.values.toList()
    override suspend fun getAccountByEmail(email: String): LocalAccountEntity? = store[email]
    override suspend fun getActiveAccount(): LocalAccountEntity? = store.values.firstOrNull { it.isActiveSession }
    override suspend fun upsertAccount(account: LocalAccountEntity) {
        store[account.email] = account
        emit()
    }
    override suspend fun clearActiveSessions() {
        store.entries.forEach { (k, v) ->
            if (v.isActiveSession) store[k] = v.copy(isActiveSession = false)
        }
        emit()
    }
}
