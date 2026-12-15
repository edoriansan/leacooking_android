package com.android.leacooking.network.dto

import com.squareup.moshi.Json

data class RecipeIngredientDto(
    @Json(name = "id") val id: String,
    @Json(name = "recipeId") val recipeId: String,
    @Json(name = "ingredientId") val ingredientId: String,
    @Json(name = "quantity") val quantity: String,
    @Json(name = "createdAt") val createdAt: String,
    @Json(name = "updatedAt") val updatedAt: String,
    @Json(name = "version") val version: Long,
    @Json(name = "deleted") val deleted: Boolean
)
