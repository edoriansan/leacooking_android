package com.android.leacooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.android.leacooking.data.model.room.RecipeIngredient

@Dao
interface RecipeIngredientDao {
    @Transaction
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipeIngredients: List<RecipeIngredient>)

    @Query("SELECT count(*) FROM recipe_ingredient")
    suspend fun countRecipeIngredients(): Int

    @Query("SELECT * FROM recipe_ingredient WHERE deleted = 0")
    fun getAllRecipeIngredients(): List<RecipeIngredient>

    @Query("SELECT * FROM recipe_ingredient WHERE id_recipe = :recipeId AND deleted = 0")
    suspend fun getByRecipeId(recipeId: String): List<RecipeIngredient>

    // Local-edit path (no REPLACE) — see RecipeDao for why pull and local edits use separate methods.
    @Insert
    suspend fun insert(recipeIngredient: RecipeIngredient)

    @Update
    suspend fun update(recipeIngredient: RecipeIngredient)

    // Used when the server's version of a recipe wins a conflict: rows it doesn't know about only
    // exist locally (added by the rejected edit) and must go, or they'd show up as phantom ingredients
    @Query("DELETE FROM recipe_ingredient WHERE id_recipe = :recipeId AND id NOT IN (:keptIds)")
    suspend fun deleteByRecipeIdExcept(recipeId: String, keptIds: List<String>)
}
