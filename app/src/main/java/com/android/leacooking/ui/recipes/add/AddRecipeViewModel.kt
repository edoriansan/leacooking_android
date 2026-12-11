package com.android.leacooking.ui.recipes.add

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.model.room.Ingredient
import com.android.leacooking.data.model.room.RecipeSubcategory
import com.android.leacooking.data.repository.IngredientRepository
import com.android.leacooking.data.repository.RecipePhotoRepository
import com.android.leacooking.data.repository.RecipeRepository
import com.android.leacooking.data.repository.RecipeSubcategoryRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Values of an existing recipe, used to prefill the form in edit mode. */
data class RecipeForm(
    val title: String,
    val description: String,
    val parts: Int?,
    val recipeImg: String?,
    val recipeSubcategoryId: String,
    val ingredients: List<Pair<Ingredient, String?>>
)

/**
 * Backs the recipe editor sheet. [recipeId] is passed in by the sheet (it isn't a navigation
 * destination, so there are no route arguments): null to create a recipe, an id to edit one.
 */
@HiltViewModel(assistedFactory = AddRecipeViewModel.Factory::class)
class AddRecipeViewModel @AssistedInject constructor(
    @Assisted private val recipeId: String?,
    private val recipeRepository: RecipeRepository,
    private val recipePhotoRepository: RecipePhotoRepository,
    private val recipeSubcategoryRepository: RecipeSubcategoryRepository,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {

    val isEditing: Boolean = recipeId != null

    private val _initialForm = MutableStateFlow<RecipeForm?>(null)
    val initialForm: StateFlow<RecipeForm?> = _initialForm.asStateFlow()

    private val _subcategories = MutableStateFlow<List<RecipeSubcategory>>(emptyList())
    val subcategories: StateFlow<List<RecipeSubcategory>> = _subcategories.asStateFlow()

    private val _ingredients = MutableStateFlow<List<Ingredient>>(emptyList())
    val ingredients: StateFlow<List<Ingredient>> = _ingredients.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isUploadingPhoto = MutableStateFlow(false)
    val isUploadingPhoto: StateFlow<Boolean> = _isUploadingPhoto.asStateFlow()

    private val _photoUploadError = MutableStateFlow<String?>(null)
    val photoUploadError: StateFlow<String?> = _photoUploadError.asStateFlow()

    // Local path of a photo that couldnt be uploaded yet, saved on the recipe
    // so SyncManager can retry the upload on the next sync cycle instead of losing the photo
    private val _pendingPhotoPath = MutableStateFlow<String?>(null)
    val pendingPhotoPath: StateFlow<String?> = _pendingPhotoPath.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedSubcategories = recipeSubcategoryRepository.getAllSubcategories()
            val loadedIngredients = ingredientRepository.getAllIngredients()
            _subcategories.value = loadedSubcategories
            _ingredients.value = loadedIngredients

            recipeId?.let { loadRecipeForm(it, loadedIngredients) }
        }
    }

    private suspend fun loadRecipeForm(recipeId: String, availableIngredients: List<Ingredient>) {
        val fullRecipe = runCatching { recipeRepository.getFullRecipe(recipeId) }
            .onFailure { Log.e(TAG, "Recipe $recipeId not found for editing: ${it.message}") }
            .getOrNull() ?: return

        val ingredientsById = availableIngredients.associateBy { it.id }
        _initialForm.value = RecipeForm(
            title = fullRecipe.recipe.title,
            description = fullRecipe.recipe.description.orEmpty(),
            parts = fullRecipe.recipe.parts,
            recipeImg = fullRecipe.recipe.recipeImg,
            recipeSubcategoryId = fullRecipe.recipe.recipeSubcategoryId,
            ingredients = fullRecipe.ingredients.mapNotNull { line ->
                ingredientsById[line.id_ingredient]?.let { it to line.quantity }
            }
        )
    }

    fun saveRecipe(
        title: String,
        description: String?,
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
                val editedRecipeId = recipeId
                if (editedRecipeId != null) {
                    recipeRepository.updateRecipe(
                        recipeId = editedRecipeId,
                        title = title,
                        description = description,
                        parts = parts,
                        recipeImg = recipeImg,
                        pendingPhotoPath = _pendingPhotoPath.value,
                        recipeSubcategoryId = recipeSubcategoryId,
                        ingredients = selectedIngredients
                    )
                } else {
                    recipeRepository.createRecipe(
                        title = title,
                        description = description,
                        parts = parts,
                        recipeImg = recipeImg,
                        pendingPhotoPath = _pendingPhotoPath.value,
                        recipeSubcategoryId = recipeSubcategoryId,
                        ingredients = selectedIngredients
                    )
                }
                isSaved = true
                withContext(Dispatchers.Main) { onSaved() }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun uploadPhoto(uri: Uri, onUploaded: (String) -> Unit) {
        if (_isUploadingPhoto.value) return
        val supersededPendingPath = _pendingPhotoPath.value

        viewModelScope.launch(Dispatchers.IO) {
            _isUploadingPhoto.value = true
            _photoUploadError.value = null
            try {
                val localPath = recipePhotoRepository.persistPickedPhoto(uri)
                recipePhotoRepository.uploadFromLocalPath(localPath)
                    .onSuccess { url ->
                        _pendingPhotoPath.value = null
                        withContext(Dispatchers.Main) { onUploaded(url) }
                    }
                    .onFailure { error ->
                        // kept locally instead of dropped: SyncManager retries it on the next
                        // sync cycle (app start/after write/periodic), same as everything else
                        _pendingPhotoPath.value = localPath
                        Log.e(TAG, "Photo upload failed, kept locally for retry: ${error.message}")
                        _photoUploadError.value = PHOTO_UPLOAD_ERROR_MESSAGE
                    }
                supersededPendingPath?.let { File(it).delete() }
            } catch (e: Exception) {
                Log.e(TAG, "Photo upload failed: ${e.message}")
                _photoUploadError.value = PHOTO_UPLOAD_ERROR_MESSAGE
            } finally {
                _isUploadingPhoto.value = false
            }
        }
    }

    // Set once the recipe is saved: from then on the pending photo belongs to the recipe
    @Volatile
    private var isSaved = false

    /** Sheet closed without saving: a photo kept for a later upload is now attached to nothing. */
    override fun onCleared() {
        if (!isSaved) {
            _pendingPhotoPath.value?.let { File(it).delete() }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(recipeId: String?): AddRecipeViewModel
    }

    companion object {
        private const val TAG = "AddRecipeViewModel"
        // user-facing, hence French like the rest of the UI
        private const val PHOTO_UPLOAD_ERROR_MESSAGE = "Échec de l'envoi de la photo"
    }
}
