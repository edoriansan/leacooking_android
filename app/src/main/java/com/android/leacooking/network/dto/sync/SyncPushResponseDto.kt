package com.android.leacooking.network.dto.sync

import com.squareup.moshi.Json

data class SyncPushResponseDto(
    @Json(name = "success") val success: List<SyncResultDto>,
    @Json(name = "conflicts") val conflicts: List<SyncConflictDto>
)
