package com.android.leacooking.ui.subcategories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.model.room.RecipeSubcategory
import com.android.leacooking.data.repository.RecipeSubcategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SubCategoriesViewModel @Inject constructor(
    private val recipeSubcategoryRepository: RecipeSubcategoryRepository
) : ViewModel() {

    private val _subCategories = MutableStateFlow<List<RecipeSubcategory>>(emptyList())
    val subCategories: StateFlow<List<RecipeSubcategory>> get() = _subCategories.asStateFlow()

    fun loadSubCategories(recipeCategoryId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = recipeSubcategoryRepository.getSubcategoriesByCategoryId(recipeCategoryId)
            withContext(Dispatchers.Main) {
                _subCategories.value = result
            }
        }
    }
}
