package org.umn.utsmap.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.umn.utsmap.data.local.SyncStatus
import org.umn.utsmap.data.local.entity.RoomUnitEntity

@Dao
interface RoomUnitDao {
    @Query("SELECT * FROM room_units WHERE isDeleted = 0 ORDER BY kosId ASC, roomNumber ASC")
    fun getAllRoomUnits(): Flow<List<RoomUnitEntity>>

    @Query("SELECT * FROM room_units WHERE kosId = :kosId AND isDeleted = 0 ORDER BY roomNumber ASC")
    fun getRoomUnitsByKos(kosId: Int): Flow<List<RoomUnitEntity>>

    @Query("SELECT * FROM room_units WHERE kosId = :kosId AND isDeleted = 0 ORDER BY roomNumber ASC")
    suspend fun getRoomUnitsByKosOnce(kosId: Int): List<RoomUnitEntity>

    @Query("SELECT * FROM room_units WHERE uuid = :uuid LIMIT 1")
    suspend fun getRoomUnitByUuid(uuid: String): RoomUnitEntity?

    @Query("SELECT COUNT(*) FROM room_units")
    suspend fun getRoomUnitCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoomUnit(roomUnit: RoomUnitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRoomUnits(list: List<RoomUnitEntity>)

    @Query("UPDATE room_units SET isDeleted = 1, syncStatus = :syncStatus, updatedAt = :updatedAt WHERE kosId = :kosId")
    suspend fun markRoomUnitsDeletedByKos(
        kosId: Int,
        syncStatus: String = SyncStatus.PENDING_DELETE,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("SELECT * FROM room_units WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncRoomUnits(): List<RoomUnitEntity>

    @Query("UPDATE room_units SET syncStatus = 'SYNCED' WHERE uuid = :uuid")
    suspend fun markSynced(uuid: String)
}
