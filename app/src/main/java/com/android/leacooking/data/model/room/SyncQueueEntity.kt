package com.android.leacooking.data.model.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "entity_name")
    val entityName: String,

    @ColumnInfo(name = "entity_id")
    val entityId: String,

    /** Stores the SyncOperation enum name (CREATE | UPDATE | DELETE) as a plain string. */
    @ColumnInfo(name = "operation")
    val operation: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
