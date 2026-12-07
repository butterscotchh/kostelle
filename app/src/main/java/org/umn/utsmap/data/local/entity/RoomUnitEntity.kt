package org.umn.utsmap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.umn.utsmap.data.local.SyncStatus
import java.util.UUID

@Entity(tableName = "room_units")
data class RoomUnitEntity(
    @PrimaryKey val uuid: String = UUID.randomUUID().toString(),
    val kosId: Int,
    val roomNumber: String,
    val isOccupied: Boolean = false,
    val tenantName: String = "",
    val syncStatus: String = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
