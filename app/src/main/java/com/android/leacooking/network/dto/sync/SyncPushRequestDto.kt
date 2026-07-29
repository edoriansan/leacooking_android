package com.android.leacooking.network.dto.sync

import com.squareup.moshi.Json

data class SyncPushRequestDto(
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "changes") val changes: List<SyncChangeDto>
)
