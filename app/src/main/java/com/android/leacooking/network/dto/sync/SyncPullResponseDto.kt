package com.android.leacooking.network.dto.sync

import com.android.leacooking.network.dto.IngredientDto
import com.android.leacooking.network.dto.RecipeCategoryDto
import com.android.leacooking.network.dto.RecipeDto
import com.android.leacooking.network.dto.RecipeIngredientDto
import com.android.leacooking.network.dto.RecipeSubcategoryDto
import com.squareup.moshi.Json

data class SyncPullResponseDto(
    @Json(name = "serverTime") val serverTime: String,
    @Json(name = "categories") val categories: List<RecipeCategoryDto>,
    @Json(name = "subcategories") val subcategories: List<RecipeSubcategoryDto>,
    @Json(name = "ingredients") val ingredients: List<IngredientDto>,
    @Json(name = "recipes") val recipes: List<RecipeDto>,
    @Json(name = "recipeIngredients") val recipeIngredients: List<RecipeIngredientDto>
)
