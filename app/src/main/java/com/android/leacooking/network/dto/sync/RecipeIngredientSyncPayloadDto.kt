package com.android.leacooking.network.dto.sync

import com.squareup.moshi.Json

data class RecipeIngredientSyncPayloadDto(
    @Json(name = "id") val id: String,
    @Json(name = "ingredientId") val ingredientId: String,
    @Json(name = "quantity") val quantity: String?
)
