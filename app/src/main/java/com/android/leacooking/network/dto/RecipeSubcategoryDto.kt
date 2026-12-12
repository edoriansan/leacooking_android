package com.android.leacooking.network.dto

import com.squareup.moshi.Json

data class RecipeSubcategoryDto(
    @Json(name = "id") val id: String,
    @Json(name = "recipeSubcategoryLabel") val recipeSubcategoryLabel: String,
    @Json(name = "recipeCategoryId") val recipeCategoryId: String,
    @Json(name = "recipeSubcategoryImg") val recipeSubcategoryImg: String,
    @Json(name = "createdAt") val createdAt: String,
    @Json(name = "updatedAt") val updatedAt: String,
    @Json(name = "version") val version: Long,
    @Json(name = "deleted") val deleted: Boolean
)
