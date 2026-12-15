package com.android.leacooking.network.dto

import com.squareup.moshi.Json

data class IngredientDto(
    @Json(name = "id") val id: String,
    @Json(name = "label") val label: String,
    @Json(name = "createdAt") val createdAt: String,
    @Json(name = "updatedAt") val updatedAt: String,
    @Json(name = "version") val version: Long,
    @Json(name = "deleted") val deleted: Boolean
)
