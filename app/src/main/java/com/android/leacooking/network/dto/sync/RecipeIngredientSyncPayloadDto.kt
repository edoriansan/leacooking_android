package com.android.leacooking.network.dto.sync

import com.squareup.moshi.Json

data class RecipeIngredientSyncPayloadDto(
    @Json(name = "id") val id: String,
    @Json(name = "ingredientId") val ingredientId: String,
    // lets the server create an ingredient added offline that it doesn't know yet
    @Json(name = "ingredientLabel") val ingredientLabel: String?,
    @Json(name = "quantity") val quantity: String?
)
