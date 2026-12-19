package com.android.leacooking.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.model.custom.RecipePreview
import com.android.leacooking.data.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecipesViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _recipes = MutableStateFlow<List<RecipePreview>>(emptyList())
    val recipes: StateFlow<List<RecipePreview>> = _recipes.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var observedSubcategoryId: String? = null
    private var observeJob: Job? = null

    /** Observes the list, so recipes created, edited or deleted from the editor sheet show up right away. */
    fun loadRecipes(recipeSubcategoryId: String) {
        if (recipeSubcategoryId == observedSubcategoryId && observeJob?.isActive == true) return

        observedSubcategoryId = recipeSubcategoryId
        observeJob?.cancel()
        _isLoading.value = true
        observeJob = viewModelScope.launch {
            recipeRepository.observeRecipesBySubcategoryId(recipeSubcategoryId).collect { result ->
                _recipes.value = result
                _isLoading.value = false
            }
        }
    }
}
