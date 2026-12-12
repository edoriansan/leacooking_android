package com.android.leacooking.network.dto

import com.squareup.moshi.Json

data class RecipeDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "description") val description: String?,
    @Json(name = "parts") val parts: Int?,
    @Json(name = "recipeImg") val recipeImg: String?,
    @Json(name = "recipeSubcategoryId") val recipeSubcategoryId: String,
    @Json(name = "recipeIngredients") val recipeIngredients: List<RecipeIngredientDto>,
    @Json(name = "createdAt") val createdAt: String,
    @Json(name = "updatedAt") val updatedAt: String,
    @Json(name = "version") val version: Long,
    @Json(name = "deleted") val deleted: Boolean
)
