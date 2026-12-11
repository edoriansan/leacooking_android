package com.android.leacooking.ui.recipes.add

import com.android.leacooking.ui.theme.LeaBordeaux
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.android.leacooking.R
import com.android.leacooking.data.model.room.Ingredient
import java.io.File
import java.util.UUID

private const val NEW_RECIPE_KEY = "new_recipe"

private data class IngredientRow(
    val key: Long,
    val ingredient: Ingredient? = null,
    val quantity: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecipeScreen(
    recipeId: String?,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddRecipeViewModel = hiltViewModel<AddRecipeViewModel, AddRecipeViewModel.Factory>(
        key = recipeId ?: NEW_RECIPE_KEY
    ) { factory -> factory.create(recipeId) }
) {
    val context = LocalContext.current
    val subcategories by viewModel.subcategories.collectAsStateWithLifecycle()
    val availableIngredients by viewModel.ingredients.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isUploadingPhoto by viewModel.isUploadingPhoto.collectAsStateWithLifecycle()
    val photoUploadError by viewModel.photoUploadError.collectAsStateWithLifecycle()
    val initialForm by viewModel.initialForm.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var parts by remember { mutableStateOf("") }
    var recipeImg by remember { mutableStateOf("") }
    var selectedSubcategoryId by remember { mutableStateOf<String?>(null) }
    val selectedSubcategory = subcategories.firstOrNull { it.id == selectedSubcategoryId }

    var nextRowKey by remember { mutableStateOf(1L) }
    val ingredientRows = remember { mutableStateListOf(IngredientRow(key = 0L)) }

    // Edit mode: fill the form once with the recipe's current values
    var isPrefilled by remember { mutableStateOf(false) }
    LaunchedEffect(initialForm) {
        val form = initialForm ?: return@LaunchedEffect
        if (isPrefilled) return@LaunchedEffect

        title = form.title
        description = form.description
        parts = form.parts?.toString() ?: ""
        recipeImg = form.recipeImg ?: ""
        selectedSubcategoryId = form.recipeSubcategoryId

        ingredientRows.clear()
        form.ingredients.forEach { (ingredient, quantity) ->
            ingredientRows.add(IngredientRow(key = nextRowKey, ingredient = ingredient, quantity = quantity ?: ""))
            nextRowKey += 1
        }
        if (ingredientRows.isEmpty()) {
            ingredientRows.add(IngredientRow(key = nextRowKey))
            nextRowKey += 1
        }
        isPrefilled = true
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        Text(
            text = if (viewModel.isEditing) "Modifier la recette" else "Nouvelle recette",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nom de la recette") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = parts,
                    onValueChange = { value -> if (value.all { it.isDigit() }) parts = value },
                    label = { Text("Nombre de parts") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                RecipeImagePicker(
                    recipeImg = recipeImg,
                    isUploading = isUploadingPhoto,
                    uploadError = photoUploadError,
                    onPhotoPicked = { uri -> viewModel.uploadPhoto(uri) { url -> recipeImg = url } }
                )
            }

            item {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedSubcategory?.recipeSubcategoryLabel ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sous-catégorie") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        subcategories.forEach { subcategory ->
                            DropdownMenuItem(
                                text = { Text(subcategory.recipeSubcategoryLabel) },
                                onClick = {
                                    selectedSubcategoryId = subcategory.id
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                Text("Ingrédients")
            }

            items(ingredientRows, key = { it.key }) { row ->
                IngredientRowEditor(
                    row = row,
                    availableIngredients = availableIngredients,
                    onIngredientSelected = { ingredient ->
                        val index = ingredientRows.indexOfFirst { it.key == row.key }
                        if (index >= 0) ingredientRows[index] = row.copy(ingredient = ingredient)
                    },
                    onQuantityChanged = { quantity ->
                        val index = ingredientRows.indexOfFirst { it.key == row.key }
                        if (index >= 0) ingredientRows[index] = row.copy(quantity = quantity)
                    },
                    onRemove = {
                        if (ingredientRows.size > 1) {
                            ingredientRows.removeAll { it.key == row.key }
                        }
                    }
                )
            }

            item {
                TextButton(onClick = {
                    ingredientRows.add(IngredientRow(key = nextRowKey))
                    nextRowKey += 1
                }) {
                    Text("+ Ajouter un ingrédient", color = LeaBordeaux)
                }
            }
        }

        Button(
            // in edit mode, wait for the form to be filled so an empty form can't overwrite the recipe
            enabled = !isSaving && (!viewModel.isEditing || isPrefilled),
            onClick = {
                if (title.isBlank()) {
                    Toast.makeText(context, "Le nom de la recette est obligatoire", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val subcategory = selectedSubcategory
                if (subcategory == null) {
                    Toast.makeText(context, "Veuillez choisir une sous-catégorie", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                val selectedIngredients = ingredientRows
                    .mapNotNull { row -> row.ingredient?.let { it.id to row.quantity.ifBlank { null } } }

                viewModel.saveRecipe(
                    title = title.trim(),
                    description = description.trim().ifBlank { null },
                    parts = parts.toIntOrNull(),
                    recipeImg = recipeImg.trim().ifBlank { null },
                    recipeSubcategoryId = subcategory.id,
                    selectedIngredients = selectedIngredients,
                    onSaved = onSaved
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp))
            } else {
                Text("Enregistrer")
            }
        }
    }
}

@Composable
private fun RecipeImagePicker(
    recipeImg: String,
    isUploading: Boolean,
    uploadError: String?,
    onPhotoPicked: (Uri) -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    // Shows the picked photo right away, independently of the upload — the upload can still be
    // in flight (or have failed, e.g. offline) while this preview is already visible.
    var localPreviewUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            localPreviewUri = it
            onPhotoPicked(it)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let {
                localPreviewUri = it
                onPhotoPicked(it)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createCameraPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Permission caméra refusée", Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val previewModel = localPreviewUri ?: recipeImg.ifBlank { null }
        val photoSlotShape = RoundedCornerShape(8.dp)
        // Photo slot: empty placeholder until a photo is picked, then its preview.
        // Tapping it opens the gallery, like the "Galerie" button below
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(photoSlotShape)
                .background(Color(0xFFF2F2F2))
                .border(1.dp, Color.LightGray, photoSlotShape)
                .clickable(enabled = !isUploading) {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            contentAlignment = Alignment.Center
        ) {
            if (previewModel == null) {
                Icon(
                    painter = painterResource(R.drawable.ic_image_placeholder),
                    contentDescription = "Aucune photo",
                    tint = Color.Gray,
                    modifier = Modifier.size(56.dp)
                )
            } else {
                SubcomposeAsyncImage(
                    model = previewModel,
                    contentDescription = "Photo de la recette",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (painter.state) {
                        is AsyncImagePainter.State.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is AsyncImagePainter.State.Error -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.LightGray),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Image illisible")
                            }
                        }
                        else -> SubcomposeAsyncImageContent()
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                enabled = !isUploading,
                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            ) {
                Text("Galerie", color = LeaBordeaux)
            }

            OutlinedButton(
                enabled = !isUploading,
                onClick = {
                    val hasCameraPermission = context.checkSelfPermission(Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    if (hasCameraPermission) {
                        val uri = createCameraPhotoUri(context)
                        pendingCameraUri = uri
                        cameraLauncher.launch(uri)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            ) {
                Text("Appareil photo", color = LeaBordeaux)
            }

            if (isUploading) {
                CircularProgressIndicator(modifier = Modifier.height(20.dp))
            }
        }

        if (uploadError != null) {
            Text(
                text = "Échec de l'envoi de la photo : $uploadError. La photo ne sera pas enregistrée avec la recette tant que l'envoi n'a pas réussi.",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun createCameraPhotoUri(context: android.content.Context): Uri {
    val directory = File(context.cacheDir, "recipe_photos").apply { mkdirs() }
    val file = File(directory, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientRowEditor(
    row: IngredientRow,
    availableIngredients: List<Ingredient>,
    onIngredientSelected: (Ingredient?) -> Unit,
    onQuantityChanged: (String) -> Unit,
    onRemove: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember(row.ingredient) { mutableStateOf(row.ingredient?.label ?: "") }

    val filteredIngredients = remember(query, availableIngredients) {
        if (query.isBlank()) {
            availableIngredients
        } else {
            availableIngredients.filter { it.label.contains(query, ignoreCase = true) }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(2f)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { value ->
                    query = value
                    expanded = true
                    if (row.ingredient != null && value != row.ingredient.label) {
                        onIngredientSelected(null)
                    }
                },
                label = { Text("Ingrédient") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryEditable)
            )
            ExposedDropdownMenu(
                expanded = expanded && filteredIngredients.isNotEmpty(),
                onDismissRequest = { expanded = false }
            ) {
                filteredIngredients.forEach { ingredient ->
                    DropdownMenuItem(
                        text = { Text(ingredient.label) },
                        onClick = {
                            query = ingredient.label
                            onIngredientSelected(ingredient)
                            expanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = row.quantity,
            onValueChange = onQuantityChanged,
            label = { Text("Qté") },
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onRemove) {
            Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer l'ingrédient")
        }
    }
}
