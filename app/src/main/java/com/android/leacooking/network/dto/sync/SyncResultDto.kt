package com.android.leacooking.network.dto.sync

import com.squareup.moshi.Json

data class SyncResultDto(
    @Json(name = "id") val id: String,
    @Json(name = "version") val version: Long,
    @Json(name = "resolvedBy") val resolvedBy: String?
)
