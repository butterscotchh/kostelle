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
            val knownOccupantsByKosAndRoom = buildMap<Pair<Int, String>, String> {
                DummyData.initialApplications
                    .filter { it.status == "Disetujui" && it.fullName.isNotBlank() }
                    .forEach { put(it.kosId to it.roomNumber, it.fullName) }
                DummyData.invoiceList
                    .filter { it.tenantName.isNotBlank() }
                    .forEach { putIfAbsent(it.kosId to it.roomNumber, it.tenantName) }
            }
            val roomEntities = buildList {
                DummyData.kosList.forEach { kos ->
                    val prefix = kosPrefix(kos.id)
                    val total = kos.totalRooms
                    val targetOccupied = kos.occupiedRooms.coerceIn(0, total)
                    val knownRoomsForKos = knownOccupantsByKosAndRoom
                        .filterKeys { it.first == kos.id }
                        .mapKeys { it.key.second }
                    val slots = (1..total).map { index ->
                        val roomNum = "$prefix-${index.toString().padStart(2, '0')}"
                        val knownName = knownRoomsForKos[roomNum]
                        Triple(index, roomNum, knownName)
                    }
                    var remainingGeneric = (targetOccupied - slots.count { it.third != null }).coerceAtLeast(0)
                    slots.forEach { (_, roomNum, knownName) ->
                        val occupied = knownName != null || remainingGeneric > 0
                        if (knownName == null && occupied) {
                            remainingGeneric--
                        }
                        add(
                            RoomUnitEntity(
                                uuid = UUID.nameUUIDFromBytes("room-${kos.id}-$roomNum".toByteArray()).toString(),
                                kosId = kos.id,
                                roomNumber = roomNum,
                                isOccupied = occupied,
                                tenantName = knownName ?: if (occupied) "Penghuni $roomNum" else "",
                                syncStatus = SyncStatus.SYNCED,
                                updatedAt = now
                            )
                        )
                    }
                }
            }
            roomUnitDao.insertAllRoomUnits(roomEntities)
        } else {
            // Pastikan kamar yang sudah punya data pengajuan disetujui / tagihan menampilkan nama asli penghuni
            val knownOccupants = buildList {
                DummyData.initialApplications
                    .filter { it.status == "Disetujui" && it.fullName.isNotBlank() }
                    .forEach { add(Triple(it.kosId, it.roomNumber, it.fullName)) }
                DummyData.invoiceList
                    .filter { it.tenantName.isNotBlank() }
                    .forEach { add(Triple(it.kosId, it.roomNumber, it.tenantName)) }
            }
            knownOccupants.forEach { (kosId, roomNum, tenantName) ->
                val units = roomUnitDao.getRoomUnitsByKosOnce(kosId)
                val target = units.find { it.roomNumber.equals(roomNum, ignoreCase = true) }
                if (target != null && (target.tenantName.isBlank() || target.tenantName.startsWith("Penghuni "))) {
                    roomUnitDao.insertRoomUnit(
                        target.copy(
                            isOccupied = true,
                            tenantName = tenantName,
                            updatedAt = now
                        )
                    )
                }
            }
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

    suspend fun updateKosFavorite(kosId: Int, isFavorite: Boolean) {
        kosDao.updateFavorite(kosId = kosId, isFavorite = isFavorite)
    }

    suspend fun replaceRoomUnitsForKos(kosId: Int, totalRooms: Int, availableRooms: Int) {
        val existingUnits = roomUnitDao.getRoomUnitsByKosOnce(kosId)
        val prefix = kosPrefix(kosId)
        val safeTotal = totalRooms.coerceAtLeast(1)
        val targetOccupied = (safeTotal - availableRooms).coerceIn(0, safeTotal)
        val now = System.currentTimeMillis()

        val existingByRoom = existingUnits.associateBy { it.roomNumber.uppercase() }
        val toMarkDeleted = existingUnits.filter { unit ->
            val indexNum = unit.roomNumber.substringAfterLast("-").toIntOrNull()
            indexNum == null || indexNum > safeTotal
        }
        toMarkDeleted.forEach { unit ->
            roomUnitDao.insertRoomUnit(
                unit.copy(
                    isDeleted = true,
                    syncStatus = SyncStatus.PENDING_DELETE,
                    updatedAt = now
                )
            )
        }

        val namedOccupiedCount = (1..safeTotal).count { idx ->
            val roomNum = "$prefix-${idx.toString().padStart(2, '0')}"
            val existing = existingByRoom[roomNum.uppercase()]
            existing != null && existing.isOccupied && existing.tenantName.isNotBlank() && !existing.tenantName.startsWith("Penghuni ")
        }
        var genericNeeded = (targetOccupied - namedOccupiedCount).coerceAtLeast(0)

        val updatedUnits = (1..safeTotal).map { idx ->
            val roomNum = "$prefix-${idx.toString().padStart(2, '0')}"
            val existing = existingByRoom[roomNum.uppercase()]
            val hasNamedOccupant = existing != null &&
                existing.isOccupied &&
                existing.tenantName.isNotBlank() &&
                !existing.tenantName.startsWith("Penghuni ")

            val shouldOccupy = hasNamedOccupant || (genericNeeded > 0).also { if (it) genericNeeded-- }
            val resolvedName = when {
                hasNamedOccupant -> existing!!.tenantName
                shouldOccupy -> existing?.tenantName?.takeIf { it.isNotBlank() } ?: "Penghuni $roomNum"
                else -> ""
            }
            val changed = existing == null || existing.isOccupied != shouldOccupy || existing.tenantName != resolvedName
            RoomUnitEntity(
                uuid = existing?.uuid ?: UUID.randomUUID().toString(),
                kosId = kosId,
                roomNumber = roomNum,
                isOccupied = shouldOccupy,
                tenantName = resolvedName,
                syncStatus = when {
                    existing == null -> SyncStatus.PENDING_CREATE
                    changed && existing.syncStatus == SyncStatus.SYNCED -> SyncStatus.PENDING_UPDATE
                    else -> existing.syncStatus
                },
                updatedAt = if (changed) now else existing?.updatedAt ?: now
            )
        }
        roomUnitDao.insertAllRoomUnits(updatedUnits)
    }

    suspend fun assignOccupantToRoom(kosId: Int, roomNumber: String, tenantName: String) {
        val now = System.currentTimeMillis()
        val existingUnits = roomUnitDao.getRoomUnitsByKosOnce(kosId)
        val matched = existingUnits.find { it.roomNumber.equals(roomNumber.trim(), ignoreCase = true) }
        val cleanName = tenantName.trim()
        if (matched != null) {
            roomUnitDao.insertRoomUnit(
                matched.copy(
                    isOccupied = cleanName.isNotEmpty(),
                    tenantName = cleanName,
                    syncStatus = if (matched.syncStatus == SyncStatus.PENDING_CREATE) {
                        SyncStatus.PENDING_CREATE
                    } else {
                        SyncStatus.PENDING_UPDATE
                    },
                    updatedAt = now
                )
            )
        } else {
            roomUnitDao.insertRoomUnit(
                RoomUnitEntity(
                    uuid = UUID.randomUUID().toString(),
                    kosId = kosId,
                    roomNumber = roomNumber.trim().ifBlank { "${kosPrefix(kosId)}-01" },
                    isOccupied = cleanName.isNotEmpty(),
                    tenantName = cleanName,
                    syncStatus = SyncStatus.PENDING_CREATE,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun updateRoomOccupant(
        roomUnitUuid: String,
        isOccupied: Boolean,
        tenantName: String
    ): RoomUnitEntity? {
        val existing = roomUnitDao.getRoomUnitByUuid(roomUnitUuid) ?: return null
        val now = System.currentTimeMillis()
        val cleanName = if (isOccupied) tenantName.trim().ifBlank { "Penghuni ${existing.roomNumber}" } else ""
        val updated = existing.copy(
            isOccupied = isOccupied,
            tenantName = cleanName,
            syncStatus = if (existing.syncStatus == SyncStatus.PENDING_CREATE) {
                SyncStatus.PENDING_CREATE
            } else {
                SyncStatus.PENDING_UPDATE
            },
            updatedAt = now
        )
        roomUnitDao.insertRoomUnit(updated)
        return updated
    }

    suspend fun getOccupiedRoomCount(kosId: Int): Int {
        return roomUnitDao.getRoomUnitsByKosOnce(kosId).count { it.isOccupied }
    }

    private fun kosPrefix(kosId: Int): String = when (kosId) {
        1 -> "A"
        2 -> "B"
        3 -> "C"
        else -> "D"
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

    suspend fun getPendingSyncKos(): List<KosEntity> = kosDao.getPendingSyncKos()
    suspend fun getPendingSyncRoomUnits(): List<RoomUnitEntity> = roomUnitDao.getPendingSyncRoomUnits()
    suspend fun getPendingSyncApplications(): List<RentalApplicationEntity> = applicationDao.getPendingSyncApplications()
    suspend fun getPendingSyncInvoices(): List<InvoiceEntity> = invoiceDao.getPendingSyncInvoices()
    suspend fun getPendingSyncNotifications(): List<NotificationEntity> = notificationDao.getPendingSyncNotifications()

    suspend fun markKosSynced(kosId: Int) = kosDao.markSynced(kosId)
    suspend fun markRoomUnitSynced(uuid: String) = roomUnitDao.markSynced(uuid)
    suspend fun markApplicationSynced(id: String) = applicationDao.markSynced(id)
    suspend fun markInvoiceSynced(invoiceId: String) = invoiceDao.markSynced(invoiceId)
    suspend fun markNotificationSynced(id: String) = notificationDao.markSynced(id)

    suspend fun mergeRemoteKos(remoteList: List<KosEntity>) {
        if (remoteList.isEmpty()) return
        val toInsert = mutableListOf<KosEntity>()
        remoteList.forEach { remote ->
            val local = kosDao.getKosById(remote.id)
            if (local == null || local.syncStatus == SyncStatus.SYNCED || remote.updatedAt >= local.updatedAt) {
                toInsert += remote.copy(
                    isFavorite = local?.isFavorite ?: remote.isFavorite,
                    syncStatus = SyncStatus.SYNCED
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            kosDao.insertAllKos(toInsert)
        }
    }

    suspend fun mergeRemoteRoomUnits(remoteList: List<RoomUnitEntity>) {
        if (remoteList.isEmpty()) return
        val pendingIds = roomUnitDao.getPendingSyncRoomUnits().associateBy { it.uuid }
        val toInsert = remoteList.filter { remote ->
            val localPending = pendingIds[remote.uuid]
            localPending == null || remote.updatedAt >= localPending.updatedAt
        }.map { it.copy(syncStatus = SyncStatus.SYNCED) }
        if (toInsert.isNotEmpty()) {
            roomUnitDao.insertAllRoomUnits(toInsert)
        }
    }

    suspend fun mergeRemoteApplications(remoteList: List<RentalApplicationEntity>) {
        if (remoteList.isEmpty()) return
        val toInsert = mutableListOf<RentalApplicationEntity>()
        remoteList.forEach { remote ->
            val local = applicationDao.getApplicationById(remote.id)
            if (local == null || local.syncStatus == SyncStatus.SYNCED || remote.updatedAt >= local.updatedAt) {
                toInsert += remote.copy(syncStatus = SyncStatus.SYNCED)
            }
        }
        if (toInsert.isNotEmpty()) {
            applicationDao.insertAllApplications(toInsert)
        }
    }

    suspend fun mergeRemoteInvoices(remoteList: List<InvoiceEntity>) {
        if (remoteList.isEmpty()) return
        val toInsert = mutableListOf<InvoiceEntity>()
        remoteList.forEach { remote ->
            val local = invoiceDao.getInvoiceById(remote.invoiceId)
            if (local == null || local.syncStatus == SyncStatus.SYNCED || remote.updatedAt >= local.updatedAt) {
                toInsert += remote.copy(syncStatus = SyncStatus.SYNCED)
            }
        }
        if (toInsert.isNotEmpty()) {
            invoiceDao.insertAllInvoices(toInsert)
        }
    }

    suspend fun mergeRemoteNotifications(remoteList: List<NotificationEntity>) {
        if (remoteList.isEmpty()) return
        val toInsert = mutableListOf<NotificationEntity>()
        remoteList.forEach { remote ->
            val local = notificationDao.getNotificationById(remote.id)
            if (local == null || local.syncStatus == SyncStatus.SYNCED || remote.updatedAt >= local.updatedAt) {
                toInsert += remote.copy(syncStatus = SyncStatus.SYNCED)
            }
        }
        if (toInsert.isNotEmpty()) {
            notificationDao.insertAllNotifications(toInsert)
        }
    }
}
