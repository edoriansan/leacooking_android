package com.android.leacooking.network.dto.sync

import com.android.leacooking.network.dto.RecipeDto
import com.squareup.moshi.Json

data class SyncConflictDto(
    @Json(name = "id") val id: String,
    @Json(name = "reason") val reason: String,
    @Json(name = "serverState") val serverState: RecipeDto?
)
