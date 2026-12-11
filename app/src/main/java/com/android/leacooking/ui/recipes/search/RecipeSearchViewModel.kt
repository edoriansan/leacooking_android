package com.android.leacooking.ui.recipes.search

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
class RecipeSearchViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _searchResults = MutableStateFlow<List<RecipePreview>>(emptyList())
    val searchResults: StateFlow<List<RecipePreview>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var observedQuery: String? = null
    private var observeJob: Job? = null

    /** Observes the results, so they follow recipes created, edited or deleted from the editor sheet. */
    fun searchRecipes(query: String) {
        if (query == observedQuery && observeJob?.isActive == true) return

        observedQuery = query
        observeJob?.cancel()
        _isLoading.value = true
        observeJob = viewModelScope.launch {
            recipeRepository.observeRecipeSearch(query).collect { result ->
                _searchResults.value = result
                _isLoading.value = false
            }
        }
    }
}
