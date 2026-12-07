package org.umn.utsmap.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.umn.utsmap.data.dummy.DummyData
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
import org.umn.utsmap.data.local.toEntity
import java.util.UUID

class KostellaLocalRepository(
    private val kosDao: KosDao,
    private val roomUnitDao: RoomUnitDao,
    private val applicationDao: RentalApplicationDao,
    private val invoiceDao: InvoiceDao,
    private val notificationDao: NotificationDao,
    private val localAccountDao: LocalAccountDao
) {
    private val seedMutex = Mutex()

    val allKos: Flow<List<KosEntity>> = kosDao.getAllKos()
    val allRoomUnits: Flow<List<RoomUnitEntity>> = roomUnitDao.getAllRoomUnits()
    val allApplications: Flow<List<RentalApplicationEntity>> = applicationDao.getAllApplications()
    val allInvoices: Flow<List<InvoiceEntity>> = invoiceDao.getAllInvoices()
    val allNotifications: Flow<List<NotificationEntity>> = notificationDao.getAllNotifications()
    val allAccounts: Flow<List<LocalAccountEntity>> = localAccountDao.getAllAccounts()

    val pendingSyncCount: Flow<Int> = combine(
        allKos,
        allApplications,
        allInvoices,
        allNotifications
    ) { kos, apps, invoices, notifs ->
        kos.count { it.syncStatus != SyncStatus.SYNCED } +
            apps.count { it.syncStatus != SyncStatus.SYNCED } +
            invoices.count { it.syncStatus != SyncStatus.SYNCED } +
            notifs.count { it.syncStatus != SyncStatus.SYNCED }
    }

    suspend fun seedInitialDataIfNeeded() = seedMutex.withLock {
        val now = System.currentTimeMillis()

        if (kosDao.getKosCount() == 0) {
            val kosEntities = DummyData.kosList.mapIndexed { idx, kos ->
                kos.toEntity(
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = now - idx * 1000L
                )
            }
            kosDao.insertAllKos(kosEntities)
        } else {
            DummyData.kosList.forEach { dummy ->
                val existing = kosDao.getKosById(dummy.id)
                if (existing != null &&
                    kotlin.math.abs(existing.latitude - (-7.7689)) < 0.0001 &&
                    kotlin.math.abs(existing.longitude - 110.3765) < 0.0001
                ) {
                    kosDao.insertKos(
                        existing.copy(
                            latitude = dummy.latitude,
                            longitude = dummy.longitude,
                            distanceMeters = dummy.distanceMeters,
                            distanceToCampus = dummy.distanceToCampus
                        )
                    )
                }
            }
        }

        if (roomUnitDao.getRoomUnitCount() == 0) {
            val roomEntities = buildList {
                DummyData.kosList.forEach { kos ->
                    val prefix = when (kos.id) {
                        1 -> "A"
                        2 -> "B"
                        3 -> "C"
                        else -> "D"
                    }
                    val occupiedCount = kos.occupiedRooms
                    for (index in 1..kos.totalRooms) {
                        val isOccupied = index <= occupiedCount
                        add(
                            RoomUnitEntity(
                                uuid = UUID.nameUUIDFromBytes("room-${kos.id}-$index".toByteArray()).toString(),
                                kosId = kos.id,
                                roomNumber = "$prefix-${index.toString().padStart(2, '0')}",
                                isOccupied = isOccupied,
                                tenantName = if (isOccupied) "Penghuni $prefix-$index" else "",
                                syncStatus = SyncStatus.SYNCED,
                                updatedAt = now
                            )
                        )
                    }
                }
            }
            roomUnitDao.insertAllRoomUnits(roomEntities)
        }

        if (applicationDao.getApplicationCount() == 0) {
            val appEntities = DummyData.initialApplications.mapIndexed { idx, app ->
                app.toEntity(
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = now - idx * 1000L
                )
            }
            applicationDao.insertAllApplications(appEntities)
        }

        if (invoiceDao.getInvoiceCount() == 0) {
            val invEntities = DummyData.invoiceList.mapIndexed { idx, inv ->
                inv.toEntity(
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = now - idx * 1000L
                )
            }
            invoiceDao.insertAllInvoices(invEntities)
        }

        if (notificationDao.getNotificationCount() == 0) {
            val notifEntities = DummyData.notificationList.mapIndexed { idx, notif ->
                notif.toEntity(
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = now - idx * 1000L
                )
            }
            notificationDao.insertAllNotifications(notifEntities)
        }
    }

    suspend fun upsertKos(entity: KosEntity) {
        val existing = kosDao.getKosById(entity.id)
        val resolvedSyncStatus = when {
            existing == null -> SyncStatus.PENDING_CREATE
            existing.syncStatus == SyncStatus.PENDING_CREATE -> SyncStatus.PENDING_CREATE
            else -> entity.syncStatus
        }
        kosDao.insertKos(
            entity.copy(
                uuid = existing?.uuid ?: entity.uuid,
                syncStatus = resolvedSyncStatus,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun replaceRoomUnitsForKos(kosId: Int, totalRooms: Int, availableRooms: Int) {
        roomUnitDao.markRoomUnitsDeletedByKos(kosId)
        val prefix = when (kosId) {
            1 -> "A"
            2 -> "B"
            3 -> "C"
            else -> "D"
        }
        val occupiedCount = (totalRooms - availableRooms).coerceAtLeast(0)
        val now = System.currentTimeMillis()
        val units = (1..totalRooms).map { idx ->
            RoomUnitEntity(
                uuid = UUID.randomUUID().toString(),
                kosId = kosId,
                roomNumber = "$prefix-${idx.toString().padStart(2, '0')}",
                isOccupied = idx <= occupiedCount,
                tenantName = if (idx <= occupiedCount) "Penghuni $prefix-$idx" else "",
                syncStatus = SyncStatus.PENDING_CREATE,
                updatedAt = now
            )
        }
        roomUnitDao.insertAllRoomUnits(units)
    }

    suspend fun softDeleteKos(kosId: Int) {
        val now = System.currentTimeMillis()
        kosDao.markKosDeleted(kosId = kosId, syncStatus = SyncStatus.PENDING_DELETE, updatedAt = now)
        roomUnitDao.markRoomUnitsDeletedByKos(kosId = kosId, syncStatus = SyncStatus.PENDING_DELETE, updatedAt = now)
    }

    suspend fun upsertApplication(entity: RentalApplicationEntity) {
        val existing = applicationDao.getApplicationById(entity.id)
        val resolvedSync = if (existing?.syncStatus == SyncStatus.PENDING_CREATE) {
            SyncStatus.PENDING_CREATE
        } else {
            entity.syncStatus
        }
        applicationDao.insertApplication(
            entity.copy(
                uuid = existing?.uuid ?: entity.uuid,
                syncStatus = resolvedSync,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertInvoice(entity: InvoiceEntity) {
        val existing = invoiceDao.getInvoiceById(entity.invoiceId)
        val resolvedSync = if (existing?.syncStatus == SyncStatus.PENDING_CREATE) {
            SyncStatus.PENDING_CREATE
        } else {
            entity.syncStatus
        }
        invoiceDao.insertInvoice(
            entity.copy(
                uuid = existing?.uuid ?: entity.uuid,
                syncStatus = resolvedSync,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertInvoices(entities: List<InvoiceEntity>) {
        if (entities.isEmpty()) return
        val now = System.currentTimeMillis()
        val prepared = entities.mapIndexed { idx, entity ->
            val existing = invoiceDao.getInvoiceById(entity.invoiceId)
            val resolvedSync = if (existing?.syncStatus == SyncStatus.PENDING_CREATE) {
                SyncStatus.PENDING_CREATE
            } else {
                entity.syncStatus
            }
            entity.copy(
                uuid = existing?.uuid ?: entity.uuid,
                syncStatus = resolvedSync,
                updatedAt = now + idx
            )
        }
        invoiceDao.insertAllInvoices(prepared)
    }

    suspend fun upsertNotification(entity: NotificationEntity) {
        val existing = notificationDao.getNotificationById(entity.id)
        val resolvedSync = if (existing?.syncStatus == SyncStatus.PENDING_CREATE) {
            SyncStatus.PENDING_CREATE
        } else {
            entity.syncStatus
        }
        notificationDao.insertNotification(
            entity.copy(
                uuid = existing?.uuid ?: entity.uuid,
                syncStatus = resolvedSync,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveAccount(
        email: String,
        fullName: String,
        role: String,
        setActive: Boolean,
        phoneNumber: String? = null,
        address: String? = null,
        occupationOrBusiness: String? = null,
        emergencyOrBankInfo: String? = null,
        bio: String? = null,
        profileImageUri: String? = null
    ) {
        if (setActive) {
            localAccountDao.clearActiveSessions()
        }
        val existing = localAccountDao.getAccountByEmail(email)
        localAccountDao.upsertAccount(
            LocalAccountEntity(
                email = email,
                fullName = fullName,
                role = role,
                phoneNumber = phoneNumber ?: existing?.phoneNumber.orEmpty(),
                address = address ?: existing?.address.orEmpty(),
                occupationOrBusiness = occupationOrBusiness ?: existing?.occupationOrBusiness.orEmpty(),
                emergencyOrBankInfo = emergencyOrBankInfo ?: existing?.emergencyOrBankInfo.orEmpty(),
                bio = bio ?: existing?.bio.orEmpty(),
                profileImageUri = profileImageUri ?: existing?.profileImageUri.orEmpty(),
                isActiveSession = setActive,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearActiveAccountSessions() {
        localAccountDao.clearActiveSessions()
    }

    suspend fun getActiveAccount(): LocalAccountEntity? = localAccountDao.getActiveAccount()
    suspend fun getAllAccountsOnce(): List<LocalAccountEntity> = localAccountDao.getAllAccountsOnce()
}
