package com.android.leacooking.data.repository

import com.android.leacooking.data.dao.RecipeCategoryDao
import com.android.leacooking.data.model.room.RecipeCategory
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class RecipeCategoryRepository @Inject constructor(
    private val recipeCategoryDao: RecipeCategoryDao
) {
    fun getAllCategories(): Flow<List<RecipeCategory>> = recipeCategoryDao.getAllRecipeCategories()
}
