package org.umn.utsmap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.umn.utsmap.data.local.SyncStatus
import java.util.UUID

@Entity(tableName = "rental_applications")
data class RentalApplicationEntity(
    @PrimaryKey val id: String,
    val uuid: String = UUID.randomUUID().toString(),
    val kosId: Int,
    val kosName: String,
    val roomNumber: String,
    val monthlyPrice: Int,
    val fullName: String,
    val phoneNumber: String,
    val email: String,
    val rentalDuration: String,
    val startDate: String,
    val startDateIso: String = "",
    val notes: String,
    val status: String,
    val invoiceId: String,
    val submittedAt: String,
    val ktpImageUri: String = "",
    val syncStatus: String = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
