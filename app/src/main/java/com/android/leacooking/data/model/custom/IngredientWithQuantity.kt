package com.android.leacooking.data.model.custom

import androidx.room.DatabaseView

@DatabaseView("""
    SELECT
        ri.id_recipe,
        i.id AS id_ingredient,
        i.ingredient_label,
        ri.quantity
    FROM recipe_ingredient ri
    JOIN ingredient i ON ri.id_ingredient = i.id
    WHERE ri.deleted = 0 AND i.deleted = 0
""")
data class IngredientWithQuantity(
    val id_recipe: String,
    val id_ingredient: String,
    val ingredient_label: String,
    val quantity: String?
)
