package org.umn.utsmap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_accounts")
data class LocalAccountEntity(
    @PrimaryKey val email: String,
    val fullName: String,
    val role: String,
    val phoneNumber: String = "",
    val address: String = "",
    val occupationOrBusiness: String = "",
    val emergencyOrBankInfo: String = "",
    val bio: String = "",
    val profileImageUri: String = "",
    val isActiveSession: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
