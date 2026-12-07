package org.umn.utsmap.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.umn.utsmap.data.local.entity.LocalAccountEntity

@Dao
interface LocalAccountDao {
    @Query("SELECT * FROM local_accounts")
    fun getAllAccounts(): Flow<List<LocalAccountEntity>>

    @Query("SELECT * FROM local_accounts")
    suspend fun getAllAccountsOnce(): List<LocalAccountEntity>

    @Query("SELECT * FROM local_accounts WHERE email = :email LIMIT 1")
    suspend fun getAccountByEmail(email: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE isActiveSession = 1 LIMIT 1")
    suspend fun getActiveAccount(): LocalAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: LocalAccountEntity)

    @Query("UPDATE local_accounts SET isActiveSession = 0")
    suspend fun clearActiveSessions()
}
