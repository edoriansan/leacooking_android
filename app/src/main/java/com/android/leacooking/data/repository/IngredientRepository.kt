package com.android.leacooking.data.repository

import com.android.leacooking.data.dao.IngredientDao
import com.android.leacooking.data.model.room.Ingredient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class IngredientRepository @Inject constructor(
    private val ingredientDao: IngredientDao
) {
    suspend fun getAllIngredients(): List<Ingredient> = withContext(Dispatchers.IO) {
        ingredientDao.getAllIngredients()
    }
}
