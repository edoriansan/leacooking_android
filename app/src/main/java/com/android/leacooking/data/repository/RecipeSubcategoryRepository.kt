package com.android.leacooking.data.repository

import com.android.leacooking.data.dao.RecipeSubcategoryDao
import com.android.leacooking.data.model.room.RecipeSubcategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RecipeSubcategoryRepository @Inject constructor(
    private val recipeSubcategoryDao: RecipeSubcategoryDao
) {
    suspend fun getAllSubcategories(): List<RecipeSubcategory> = withContext(Dispatchers.IO) {
        recipeSubcategoryDao.getAllRecipeSubcategories()
    }

    suspend fun getSubcategoriesByCategoryId(recipeCategoryId: String): List<RecipeSubcategory> =
        withContext(Dispatchers.IO) {
            recipeSubcategoryDao.getSubcategoriesByCategoryId(recipeCategoryId)
        }
}
