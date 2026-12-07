package org.umn.utsmap.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.umn.utsmap.data.local.entity.RentalApplicationEntity

@Dao
interface RentalApplicationDao {
    @Query("SELECT * FROM rental_applications WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun getAllApplications(): Flow<List<RentalApplicationEntity>>

    @Query("SELECT COUNT(*) FROM rental_applications")
    suspend fun getApplicationCount(): Int

    @Query("SELECT * FROM rental_applications WHERE id = :id LIMIT 1")
    suspend fun getApplicationById(id: String): RentalApplicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApplication(application: RentalApplicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllApplications(list: List<RentalApplicationEntity>)

    @Delete
    suspend fun deleteApplication(application: RentalApplicationEntity)

    @Query("SELECT * FROM rental_applications WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncApplications(): List<RentalApplicationEntity>

    @Query("UPDATE rental_applications SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markSynced(id: String)
}
