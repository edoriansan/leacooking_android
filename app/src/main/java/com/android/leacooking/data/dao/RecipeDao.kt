package com.android.leacooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.android.leacooking.data.model.custom.FullRecipe
import com.android.leacooking.data.model.custom.RecipePreview
import com.android.leacooking.data.model.room.Recipe
import com.android.leacooking.data.model.room.RecipeIngredient
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Transaction
    @Query("""
        SELECT r.*
        FROM recipe r
        WHERE r.id = :recipeId AND r.deleted = 0
    """)
    suspend fun getFullRecipe(recipeId: String): FullRecipe

    // Emits again on every change to the recipe or its ingredients (local edit, sync), and null
    // once the recipe is deleted
    @Transaction
    @Query("SELECT * FROM recipe WHERE id = :recipeId AND deleted = 0")
    fun observeFullRecipe(recipeId: String): Flow<FullRecipe?>

    // Bulk overwrite used only when applying server data during a pull — never for local edits,
    // since REPLACE would clobber an edit still sitting unsynced in the SyncQueue.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipe: List<Recipe>)

    @Query("SELECT count(*) FROM recipe")
    suspend fun countRecipes(): Int

    @Query("SELECT * FROM recipe WHERE deleted = 0")
    fun getAllRecipes(): List<Recipe>

    @Query("SELECT id, title, image_url AS imageUrl, id_subcategory AS recipeSubcategoryId, pending_photo_path AS pendingPhotoPath FROM recipe WHERE id_subcategory = :recipeSubcategoryId AND deleted = 0")
    fun observeRecipesBySubcategoryId(recipeSubcategoryId: String): Flow<List<RecipePreview>>

    @Transaction
    suspend fun insertRecipeIngredients(
        recipes: List<Recipe>,
        recipeIngredients: List<RecipeIngredient>
    ) {
        insertAll(recipes)
        insertRecipeIngredients(recipeIngredients)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipeIngredients(recipeIngredients: List<RecipeIngredient>)

    @Query("SELECT * FROM recipe WHERE id = :recipeId")
    suspend fun getRecipeById(recipeId: String): Recipe?

    @Query("SELECT * FROM recipe WHERE pending_photo_path IS NOT NULL")
    suspend fun getRecipesWithPendingPhoto(): List<Recipe>

    @Query("""
    SELECT DISTINCT r.id, title, image_url AS imageUrl, id_subcategory AS recipeSubcategoryId, pending_photo_path AS pendingPhotoPath
    FROM recipe r
    JOIN recipe_ingredient ri ON r.id = ri.id_recipe
    JOIN ingredient i ON ri.id_ingredient = i.id
    WHERE (LOWER(r.title) LIKE LOWER('%' || :query || '%')
    OR LOWER(i.ingredient_label) LIKE LOWER('%' || :query || '%'))
    AND r.deleted = 0
    """)
    fun observeRecipeSearch(query: String): Flow<List<RecipePreview>>

    // local-edit path (no REPLACE): used by RecipeRepository so a concurrent pull can't silently
    // clobber an edit that's still sitting unsynced in the SyncQueue, and vice versa
    @Insert
    suspend fun insert(recipe: Recipe)

    @Update
    suspend fun update(recipe: Recipe)

    // Targeted column update (not a full-row @Update) so acknowledging a push can't overwrite a
    // local edit made while the request was in flight
    @Query("UPDATE recipe SET version = :version WHERE id = :recipeId")
    suspend fun updateVersion(recipeId: String, version: Long)
}
