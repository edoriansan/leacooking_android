package com.android.leacooking.ui.recipes.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.dao.IngredientDao
import com.android.leacooking.data.dao.RecipeSubcategoryDao
import com.android.leacooking.data.model.room.Ingredient
import com.android.leacooking.data.model.room.RecipeSubcategory
import com.android.leacooking.data.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AddRecipeViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val recipeSubcategoryDao: RecipeSubcategoryDao,
    private val ingredientDao: IngredientDao
) : ViewModel() {

    private val _subcategories = MutableStateFlow<List<RecipeSubcategory>>(emptyList())
    val subcategories: StateFlow<List<RecipeSubcategory>> = _subcategories.asStateFlow()

    private val _ingredients = MutableStateFlow<List<Ingredient>>(emptyList())
    val ingredients: StateFlow<List<Ingredient>> = _ingredients.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedSubcategories = recipeSubcategoryDao.getAllRecipeSubcategories()
            val loadedIngredients = ingredientDao.getAllIngredients()
            _subcategories.value = loadedSubcategories
            _ingredients.value = loadedIngredients
        }
    }

    fun saveRecipe(
        title: String,
        description: String,
        parts: Int?,
        recipeImg: String?,
        recipeSubcategoryId: String,
        selectedIngredients: List<Pair<String, String?>>,
        onSaved: () -> Unit
    ) {
        if (_isSaving.value) return

        viewModelScope.launch(Dispatchers.IO) {
            _isSaving.value = true
            try {
                recipeRepository.createRecipe(
                    title = title,
                    description = description,
                    parts = parts,
                    recipeImg = recipeImg,
                    recipeSubcategoryId = recipeSubcategoryId,
                    ingredients = selectedIngredients
                )
                withContext(Dispatchers.Main) { onSaved() }
            } finally {
                _isSaving.value = false
            }
        }
    }
}
