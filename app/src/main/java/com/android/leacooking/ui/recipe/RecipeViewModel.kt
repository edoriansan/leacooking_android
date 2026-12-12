package com.android.leacooking.ui.recipe

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.model.custom.FullRecipe
import com.android.leacooking.data.model.room.Recipe
import com.android.leacooking.data.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecipeViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _recipe = MutableStateFlow<FullRecipe>(notFoundRecipe())
    val recipe: StateFlow<FullRecipe> get() = _recipe

    fun loadRecipe(recipeId: String) {
        viewModelScope.launch {
            try {
                val fullRecipe = recipeRepository.getFullRecipe(recipeId)
                Log.d("RecipeViewModel", "FullRecipe: $fullRecipe")
                _recipe.value = fullRecipe
            } catch (e: Exception) {
                _recipe.value = notFoundRecipe()
            }
        }
    }

    fun deleteRecipe(onDeleted: () -> Unit) {
        val recipeId = _recipe.value.recipe.id
        if (recipeId.isEmpty()) return

        viewModelScope.launch {
            recipeRepository.deleteRecipe(recipeId)
            onDeleted()
        }
    }

    private fun notFoundRecipe(): FullRecipe = FullRecipe(
        recipe = Recipe(
            id = "",
            title = "Recette non trouvée",
            recipeImg = "",
            parts = 0,
            recipeSubcategoryId = "",
            description = "",
            createdAt = 0L,
            updatedAt = 0L,
            version = 0L,
            deleted = false
        ),
        ingredients = listOf()
    )
}

