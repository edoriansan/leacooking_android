package com.android.leacooking.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.android.leacooking.data.model.room.SyncQueueEntity

@Dao
interface SyncQueueDao {
    @Insert
    suspend fun insert(entry: SyncQueueEntity)

    @Query("SELECT * FROM sync_queue ORDER BY created_at ASC")
    suspend fun getAll(): List<SyncQueueEntity>

    @Query("SELECT DISTINCT entity_id FROM sync_queue WHERE entity_name = :entityName")
    suspend fun getPendingEntityIds(entityName: String): List<String>

    @Query("DELETE FROM sync_queue WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Delete
    suspend fun delete(entry: SyncQueueEntity)
}
