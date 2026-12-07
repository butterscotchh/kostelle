package org.umn.utsmap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.umn.utsmap.data.local.SyncStatus
import java.util.UUID

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val timestamp: String,
    val type: String,
    val statusBadge: String? = null,
    val isPaid: Boolean = false,
    val recipientEmail: String = "",
    val syncStatus: String = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
