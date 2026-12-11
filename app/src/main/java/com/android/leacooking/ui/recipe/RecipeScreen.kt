package com.android.leacooking.ui.recipe

import com.android.leacooking.ui.theme.LeaBordeaux
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.android.leacooking.ui.theme.customFontFamily
import com.android.leacooking.ui.utils.isLandscape
import kotlin.collections.forEach

@Composable
fun RecipeScreen(
    modifier: Modifier = Modifier,
    recipeId: String,
    onEditClick: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: RecipeViewModel = hiltViewModel(),
) {
    LaunchedEffect(recipeId) {
        viewModel.loadRecipe(recipeId)
    }

    val BOTTOM_CONTENT_PADDING = 32.dp
    val recipe by viewModel.recipe.collectAsStateWithLifecycle()
    val isLandscape = isLandscape()
    // hidden on the "recipe not found" placeholder, which has no id
    val canEdit = recipe.recipe.id.isNotEmpty()
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        DeleteRecipeDialog(
            recipeTitle = recipe.recipe.title,
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteRecipe(onDeleted)
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                SubcomposeAsyncImage(
                    model = recipe.recipe.displayImage,
                    contentDescription = "Image de la recette",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (painter.state) {
                        is coil.compose.AsyncImagePainter.State.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.LightGray)
                            )
                        }
                        else -> SubcomposeAsyncImageContent()
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(4f)
                        .fillMaxHeight()
                        .background(Color.White),
                    contentPadding = PaddingValues(bottom = BOTTOM_CONTENT_PADDING),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            color = Color(125,65,65),
                            text = recipe.recipe.title,
                            fontFamily = customFontFamily,
                            fontSize = 40.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .background(Color(251,194,181))
                                .padding(16.dp)
                                .fillMaxWidth()
                        )
                    }

                    item {
                        Row(
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp).fillMaxWidth()
                        ) {
                            recipe.recipe.parts?.let { parts ->
                                Text(
                                    text = parts.toString(),
                                    modifier = Modifier.padding(end = 8.dp),
                                    fontFamily = customFontFamily
                                )
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Person Icon"
                                )
                            }
                            if (canEdit) {
                                Spacer(modifier = Modifier.weight(1f))
                                RecipeActions(onEditClick = onEditClick, onDeleteClick = { showDeleteDialog = true })
                            }
                        }
                    }

                    item {
                        TitleWithLine(text = "Ingrédients")
                    }
                    if (recipe.ingredients.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .padding(32.dp, 8.dp)
                                    .fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    recipe.ingredients.forEach { ingredient ->
                                        Text(
                                            text = "${ingredient.quantity ?: ""} ${ingredient.ingredient_label.lowercase()}",
                                            fontSize = 18.sp,
                                            fontFamily = customFontFamily,
                                            fontWeight = FontWeight.Normal
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }

                    // recipes without steps have a null description: skip the whole section
                    recipe.recipe.description?.takeIf { it.isNotBlank() }?.let { description ->
                        item {
                            TitleWithLine(text = "Recette")
                        }
                        item {
                            Row(
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(32.dp, 8.dp)
                            ) {
                                Text(
                                    text = description,
                                    fontFamily = customFontFamily,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Color.White),
                contentPadding = PaddingValues(bottom = BOTTOM_CONTENT_PADDING),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // The image scrolls away with the rest of the recipe instead of staying pinned on top
                item {
                    SubcomposeAsyncImage(
                        model = recipe.recipe.displayImage,
                        contentDescription = "Image de la recette",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillParentMaxHeight(0.25f)
                    ) {
                        when (painter.state) {
                            is coil.compose.AsyncImagePainter.State.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.LightGray)
                                )
                            }
                            else -> SubcomposeAsyncImageContent()
                        }
                    }
                }

                item {
                    Text(
                        text = recipe.recipe.title,
                        fontFamily = customFontFamily,
                        fontSize = 40.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .background(Color(251,194,181))
                            .padding(16.dp)
                            .fillMaxWidth()

                    )
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp).fillMaxWidth()
                    ) {
                        recipe.recipe.parts?.let { parts ->
                            Text(
                                text = parts.toString(),
                                modifier = Modifier.padding(end = 8.dp),
                                fontFamily = customFontFamily,
                                fontSize = 18.sp,
                            )
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Person Icon"
                            )
                        }
                        if (canEdit) {
                            Spacer(modifier = Modifier.weight(1f))
                            RecipeActions(onEditClick = onEditClick, onDeleteClick = { showDeleteDialog = true })
                        }
                    }
                }

                item {
                    TitleWithLine(text = "Ingrédients")
                }
                if (recipe.ingredients.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .padding(32.dp, 8.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                recipe.ingredients.forEach { ingredient ->
                                    Text(
                                        text = "${ingredient.quantity ?: ""} ${ingredient.ingredient_label}",
                                        fontSize = 18.sp,
                                        fontFamily = customFontFamily,
                                        fontWeight = FontWeight.Normal
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                }

                // recipes without steps have a null description: skip the whole section
                recipe.recipe.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item {
                        TitleWithLine(text = "Recette")
                    }
                    item {
                        Row(
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(32.dp, 8.dp)
                        ) {
                            Text(
                                text = description,
                                fontFamily = customFontFamily,
                                fontSize = 18.sp,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeActions(onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    IconButton(onClick = onEditClick) {
        Icon(imageVector = Icons.Default.Edit, contentDescription = "Modifier la recette", tint = LeaBordeaux)
    }
    IconButton(onClick = onDeleteClick) {
        Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer la recette", tint = LeaBordeaux)
    }
}

@Composable
private fun DeleteRecipeDialog(recipeTitle: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supprimer la recette ?") },
        text = { Text("« $recipeTitle » sera supprimée définitivement.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Supprimer", color = Color(179, 38, 30))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = LeaBordeaux)
            }
        }
    )
}

@Composable
fun TitleWithLine(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
    ) {
        Text(
            text = text,
            fontFamily = customFontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .padding(end = 8.dp)
        )
        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .height(1.dp),
            color = Color.Gray
        )
    }
}
