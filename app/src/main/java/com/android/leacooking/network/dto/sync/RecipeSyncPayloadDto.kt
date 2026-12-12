package com.android.leacooking.network.dto.sync

import com.squareup.moshi.Json

data class RecipeSyncPayloadDto(
    @Json(name = "title") val title: String,
    @Json(name = "description") val description: String?,
    @Json(name = "parts") val parts: Int?,
    @Json(name = "recipeImg") val recipeImg: String?,
    @Json(name = "recipeSubcategoryId") val recipeSubcategoryId: String,
    @Json(name = "recipeIngredients") val recipeIngredients: List<RecipeIngredientSyncPayloadDto>
)
