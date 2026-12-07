package org.umn.utsmap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.umn.utsmap.data.local.SyncStatus
import java.util.UUID

@Entity(tableName = "kos")
data class KosEntity(
    @PrimaryKey val id: Int,
    val uuid: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String,
    val address: String,
    val price: String,
    val rating: Double,
    val reviewCount: Int,
    val distanceToCampus: String,
    val facilities: List<String>,
    val imageRes: String,
    val imageUri: String = "",
    val priceInt: Int,
    val electricityFee: Int,
    val waterFee: Int,
    val laundryFee: Int,
    val availableRooms: Int,
    val totalRooms: Int,
    val roomType: String,
    val distanceMeters: Int,
    val latitude: Double = -7.7689,
    val longitude: Double = 110.3765,
    val isFavorite: Boolean = false,
    val syncStatus: String = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
