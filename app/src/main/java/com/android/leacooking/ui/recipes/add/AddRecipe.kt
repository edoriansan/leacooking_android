package com.android.leacooking.ui.recipes.add

import com.android.leacooking.ui.theme.LeaBurgundy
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import com.android.leacooking.data.model.custom.RecipeIngredientInput
import com.android.leacooking.data.model.room.Ingredient
import java.io.File
import java.util.UUID

private const val NEW_RECIPE_KEY = "new_recipe"

/** [label] is what's typed; [ingredient] is null while it matches no existing ingredient (new one). */
private data class IngredientRow(
    val key: Long,
    val label: String = "",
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
    val recipeImg by viewModel.recipeImg.collectAsStateWithLifecycle()
    val pendingPhotoPath by viewModel.pendingPhotoPath.collectAsStateWithLifecycle()
    val photoError by viewModel.photoError.collectAsStateWithLifecycle()
    val initialForm by viewModel.initialForm.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var parts by remember { mutableStateOf("") }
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
        selectedSubcategoryId = form.recipeSubcategoryId

        ingredientRows.clear()
        form.ingredients.forEach { (ingredient, quantity) ->
            ingredientRows.add(
                IngredientRow(key = nextRowKey, label = ingredient.label, ingredient = ingredient, quantity = quantity ?: "")
            )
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
                    // a local photo waiting to be uploaded wins over the recipe's uploaded one
                    photoModel = pendingPhotoPath?.let { File(it) } ?: recipeImg,
                    error = photoError,
                    onPhotoPicked = viewModel::onPhotoPicked,
                    onRemovePhoto = viewModel::removePhoto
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
                    onLabelChanged = { label ->
                        val index = ingredientRows.indexOfFirst { it.key == row.key }
                        if (index >= 0) {
                            // typing an existing label exactly links that ingredient, anything else is a new one
                            val match = availableIngredients.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) }
                            ingredientRows[index] = row.copy(label = label, ingredient = match)
                        }
                    },
                    onIngredientSelected = { ingredient ->
                        val index = ingredientRows.indexOfFirst { it.key == row.key }
                        if (index >= 0) ingredientRows[index] = row.copy(label = ingredient.label, ingredient = ingredient)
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
                    Text("+ Ajouter un ingrédient", color = LeaBurgundy)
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

                // a typed label matching no ingredient is kept: the repository creates that ingredient
                val ingredientInputs = ingredientRows
                    .filter { it.label.isNotBlank() }
                    .map { row ->
                        RecipeIngredientInput(
                            ingredientId = row.ingredient?.id,
                            label = row.label.trim(),
                            quantity = row.quantity.ifBlank { null }
                        )
                    }

                viewModel.saveRecipe(
                    title = title.trim(),
                    description = description.trim().ifBlank { null },
                    parts = parts.toIntOrNull(),
                    recipeSubcategoryId = subcategory.id,
                    ingredientInputs = ingredientInputs,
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
    photoModel: Any?,
    error: String?,
    onPhotoPicked: (Uri, File?) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onPhotoPicked(it, null) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile ?: return@rememberLauncherForActivityResult
        pendingCameraFile = null
        if (success) {
            onPhotoPicked(cameraPhotoUri(context, file), file)
        } else {
            file.delete()
        }
    }

    fun launchCamera() {
        val file = createCameraPhotoFile(context)
        pendingCameraFile = file
        cameraLauncher.launch(cameraPhotoUri(context, file))
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(context, "Permission caméra refusée", Toast.LENGTH_SHORT).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                .clickable {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            contentAlignment = Alignment.Center
        ) {
            if (photoModel == null) {
                Icon(
                    painter = painterResource(R.drawable.ic_image_placeholder),
                    contentDescription = "Aucune photo",
                    tint = Color.Gray,
                    modifier = Modifier.size(56.dp)
                )
            } else {
                SubcomposeAsyncImage(
                    model = photoModel,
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

                IconButton(
                    onClick = onRemovePhoto,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Retirer la photo",
                        tint = Color.White
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            ) {
                Text("Galerie", color = LeaBurgundy)
            }

            OutlinedButton(
                onClick = {
                    val hasCameraPermission = context.checkSelfPermission(Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                    if (hasCameraPermission) {
                        launchCamera()
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            ) {
                Text("Appareil photo", color = LeaBurgundy)
            }
        }

        if (error != null) {
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun createCameraPhotoFile(context: android.content.Context): File {
    val directory = File(context.cacheDir, "recipe_photos").apply { mkdirs() }
    return File(directory, "${UUID.randomUUID()}.jpg")
}

private fun cameraPhotoUri(context: android.content.Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientRowEditor(
    row: IngredientRow,
    availableIngredients: List<Ingredient>,
    onLabelChanged: (String) -> Unit,
    onIngredientSelected: (Ingredient) -> Unit,
    onQuantityChanged: (String) -> Unit,
    onRemove: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val query = row.label
    val isNewIngredient = query.isNotBlank() && row.ingredient == null

    val filteredIngredients = remember(query, availableIngredients) {
        if (query.isBlank()) {
            availableIngredients
        } else {
            availableIngredients.filter { it.label.contains(query.trim(), ignoreCase = true) }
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
                    onLabelChanged(value)
                    expanded = true
                },
                label = { Text("Ingrédient") },
                supportingText = if (isNewIngredient) {
                    { Text("Nouvel ingrédient") }
                } else {
                    null
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryEditable)
            )
            ExposedDropdownMenu(
                expanded = expanded && (filteredIngredients.isNotEmpty() || isNewIngredient),
                onDismissRequest = { expanded = false }
            ) {
                if (isNewIngredient) {
                    // the typed label is already kept as a new ingredient: this just confirms it
                    DropdownMenuItem(
                        text = { Text("Ajouter « ${query.trim()} »", color = LeaBurgundy) },
                        onClick = { expanded = false }
                    )
                }
                filteredIngredients.forEach { ingredient ->
                    DropdownMenuItem(
                        text = { Text(ingredient.label) },
                        onClick = {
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
