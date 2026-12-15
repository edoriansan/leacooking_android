package com.android.leacooking.network.dto.sync

import com.android.leacooking.sync.SyncOperation
import com.squareup.moshi.Json

data class SyncChangeDto(
    @Json(name = "entity") val entity: String,
    @Json(name = "id") val id: String,
    @Json(name = "operation") val operation: SyncOperation,
    @Json(name = "version") val version: Long,
    @Json(name = "updatedAt") val updatedAt: String,
    @Json(name = "data") val data: RecipeSyncPayloadDto?
)
