package com.android.leacooking.ui.recipes.add

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.leacooking.data.model.custom.RecipeIngredientInput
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

    // The recipe photo is never uploaded from the form: a picked photo is only kept on the device
    // (pendingPhotoPath) and SyncManager uploads it once the recipe is saved. Picking several photos
    // or removing one therefore never sends or stores anything on the server.

    /** Server URL of the recipe's current, already uploaded photo. */
    private val _recipeImg = MutableStateFlow<String?>(null)
    val recipeImg: StateFlow<String?> = _recipeImg.asStateFlow()

    /** Local photo waiting to be uploaded; takes precedence over [recipeImg]. */
    private val _pendingPhotoPath = MutableStateFlow<String?>(null)
    val pendingPhotoPath: StateFlow<String?> = _pendingPhotoPath.asStateFlow()

    private val _photoError = MutableStateFlow<String?>(null)
    val photoError: StateFlow<String?> = _photoError.asStateFlow()

    // Pending photo the recipe already had when the form opened: it belongs to the saved recipe,
    // so only photos picked in this form may be deleted when replaced, removed or abandoned
    private var initialPendingPhotoPath: String? = null

    // Set once the recipe is saved: from then on the pending photo belongs to the recipe
    @Volatile
    private var isSaved = false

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
        _recipeImg.value = fullRecipe.recipe.recipeImg
        _pendingPhotoPath.value = fullRecipe.recipe.pendingPhotoPath
        initialPendingPhotoPath = fullRecipe.recipe.pendingPhotoPath
        _initialForm.value = RecipeForm(
            title = fullRecipe.recipe.title,
            description = fullRecipe.recipe.description.orEmpty(),
            parts = fullRecipe.recipe.parts,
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
        recipeSubcategoryId: String,
        ingredientInputs: List<RecipeIngredientInput>,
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
                        recipeImg = _recipeImg.value,
                        pendingPhotoPath = _pendingPhotoPath.value,
                        recipeSubcategoryId = recipeSubcategoryId,
                        ingredientInputs = ingredientInputs
                    )
                } else {
                    recipeRepository.createRecipe(
                        title = title,
                        description = description,
                        parts = parts,
                        recipeImg = _recipeImg.value,
                        pendingPhotoPath = _pendingPhotoPath.value,
                        recipeSubcategoryId = recipeSubcategoryId,
                        ingredientInputs = ingredientInputs
                    )
                }
                isSaved = true
                withContext(Dispatchers.Main) { onSaved() }
            } finally {
                _isSaving.value = false
            }
        }
    }

    /**
     * Keeps the picked photo on the device until the recipe is saved. [temporaryFile] is the
     * camera's capture file, deleted once copied.
     */
    fun onPhotoPicked(uri: Uri, temporaryFile: File? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            _photoError.value = null
            try {
                val localPath = recipePhotoRepository.persistPickedPhoto(uri)
                deletePhotoPickedHere(_pendingPhotoPath.value)
                _pendingPhotoPath.value = localPath
                _recipeImg.value = null
            } catch (e: Exception) {
                Log.e(TAG, "Picked photo could not be read: ${e.message}")
                _photoError.value = PHOTO_READ_ERROR_MESSAGE
            } finally {
                temporaryFile?.delete()
            }
        }
    }

    /** Leaves the recipe without photo; the server deletes the old one when the change is synced. */
    fun removePhoto() {
        deletePhotoPickedHere(_pendingPhotoPath.value)
        _pendingPhotoPath.value = null
        _recipeImg.value = null
        _photoError.value = null
    }

    private fun deletePhotoPickedHere(path: String?) {
        if (path != null && path != initialPendingPhotoPath) {
            File(path).delete()
        }
    }

    /** Sheet closed without saving: a photo picked here is attached to nothing. */
    override fun onCleared() {
        if (!isSaved) {
            deletePhotoPickedHere(_pendingPhotoPath.value)
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(recipeId: String?): AddRecipeViewModel
    }

    companion object {
        private const val TAG = "AddRecipeViewModel"
        // user-facing, hence French like the rest of the UI
        private const val PHOTO_READ_ERROR_MESSAGE = "Impossible de lire la photo"
    }
}
