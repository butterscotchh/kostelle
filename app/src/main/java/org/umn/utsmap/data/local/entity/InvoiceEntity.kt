package org.umn.utsmap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.umn.utsmap.data.local.SyncStatus
import java.util.UUID

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val invoiceId: String,
    val uuid: String = UUID.randomUUID().toString(),
    val kosName: String,
    val roomNumber: String,
    val period: String,
    val dueDate: String,
    val rentAmount: Int,
    val electricityFee: Int,
    val waterFee: Int,
    val laundryFee: Int,
    val totalAmount: Int,
    val status: String,
    val vaNumber: String,
    val kosId: Int,
    val tenantName: String,
    val tenantEmail: String = "",
    val applicationId: String = "",
    val monthIndex: Int = 1,
    val durationMonths: Int = 1,
    val dueDateEpochDay: Long = 0L,
    val paymentProofUri: String = "",
    val syncStatus: String = SyncStatus.SYNCED,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
