package com.android.leacooking.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.model.custom.FullRecipe
import com.android.leacooking.data.model.room.Recipe
import com.android.leacooking.data.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecipeViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _recipe = MutableStateFlow(notFoundRecipe())
    val recipe: StateFlow<FullRecipe> = _recipe.asStateFlow()

    private var observedRecipeId: String? = null
    private var observeJob: Job? = null

    /** Observes the recipe, so the screen follows edits made from the editor sheet or brought by a sync. */
    fun loadRecipe(recipeId: String) {
        if (recipeId == observedRecipeId && observeJob?.isActive == true) return

        observedRecipeId = recipeId
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            recipeRepository.observeFullRecipe(recipeId).collect { fullRecipe ->
                _recipe.value = fullRecipe ?: notFoundRecipe()
            }
        }
    }

    fun deleteRecipe(onDeleted: () -> Unit) {
        val recipeId = _recipe.value.recipe.id
        if (recipeId.isEmpty()) return

        // stop observing first, or the screen would flash "not found" before navigating back
        observeJob?.cancel()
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
