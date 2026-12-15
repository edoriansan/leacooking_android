package com.android.leacooking.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.android.leacooking.data.model.room.SyncMetadataEntity

@Dao
interface SyncMetadataDao {
    @Query("SELECT value FROM sync_metadata WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun upsert(entity: SyncMetadataEntity)
}
