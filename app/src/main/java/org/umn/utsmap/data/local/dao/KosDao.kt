package org.umn.utsmap.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.umn.utsmap.data.local.SyncStatus
import org.umn.utsmap.data.local.entity.KosEntity

@Dao
interface KosDao {
    @Query("SELECT * FROM kos WHERE isDeleted = 0 ORDER BY id DESC")
    fun getAllKos(): Flow<List<KosEntity>>

    @Query("SELECT * FROM kos WHERE isDeleted = 0 ORDER BY id DESC")
    suspend fun getAllKosOnce(): List<KosEntity>

    @Query("SELECT COUNT(*) FROM kos")
    suspend fun getKosCount(): Int

    @Query("SELECT COALESCE(MAX(id), 0) FROM kos")
    suspend fun getMaxKosId(): Int

    @Query("SELECT * FROM kos WHERE id = :id LIMIT 1")
    suspend fun getKosById(id: Int): KosEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKos(kos: KosEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllKos(list: List<KosEntity>)

    @Delete
    suspend fun deleteKos(kos: KosEntity)

    @Query("UPDATE kos SET isDeleted = 1, syncStatus = :syncStatus, updatedAt = :updatedAt WHERE id = :kosId")
    suspend fun markKosDeleted(
        kosId: Int,
        syncStatus: String = SyncStatus.PENDING_DELETE,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM kos WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncKos(): List<KosEntity>

    @Query("UPDATE kos SET syncStatus = 'SYNCED' WHERE id = :kosId")
    suspend fun markSynced(kosId: Int)

    @Query("UPDATE kos SET isFavorite = :isFavorite WHERE id = :kosId")
    suspend fun updateFavorite(kosId: Int, isFavorite: Boolean)
}
