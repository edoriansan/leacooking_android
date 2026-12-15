package com.android.leacooking.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.android.leacooking.data.model.room.Ingredient

@Dao
interface IngredientDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ingredients: List<Ingredient>)

    @Query("SELECT count(*) FROM ingredient")
    suspend fun countIngredients(): Int

    @Query("SELECT * FROM ingredient WHERE deleted = 0")
    fun getAllIngredients(): List<Ingredient>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(ingredient: Ingredient)

    @Query("SELECT * FROM ingredient WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<Ingredient>

    @Query("SELECT * FROM ingredient WHERE deleted = 0 AND ingredient_label = :label COLLATE NOCASE LIMIT 1")
    suspend fun findByLabel(label: String): Ingredient?
}
