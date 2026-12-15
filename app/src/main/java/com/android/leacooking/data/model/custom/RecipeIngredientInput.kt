package com.android.leacooking.data.model.custom

/**
 * One ingredient line of the recipe form. [ingredientId] is null when the user typed a label
 * that isn't in the ingredient list: the repository then creates that ingredient on save.
 */
data class RecipeIngredientInput(
    val ingredientId: String?,
    val label: String,
    val quantity: String?
)
