package com.android.leacooking.ui

import com.android.leacooking.ui.theme.OnLeaPink
import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.android.leacooking.ui.shared.topBar.TopBar
import com.android.leacooking.ui.shared.topBar.SearchDialog
import com.android.leacooking.ui.home.HomeScreen
import com.android.leacooking.ui.recipe.RecipeScreen
import com.android.leacooking.ui.recipes.RecipesScreen
import com.android.leacooking.ui.recipes.add.RecipeEditorSheet
import com.android.leacooking.ui.recipes.search.RecipesSearchScreen
import com.android.leacooking.ui.subcategories.SubCategoriesScreen

enum class Screen(val route: String) {
    HOME("home"),
    SUBCATEGORIES("subcategories"),
    RECIPES("recipes"),
    RECIPE("recipe"),
    RECIPE_SEARCH("recipes_search");

    override fun toString(): String {
        return route
    }
}

/** An open recipe editor sheet: [recipeId] is null to create a recipe, set to edit one. */
private data class RecipeEditorRequest(val recipeId: String?)

/** Blur applied behind the editor sheet. Only rendered on Android 12+ (no-op below). */
private val EditorBackgroundBlur = 12.dp

@Composable
fun MainNavigation() {
    val navController = rememberNavController()
    var isSearchDialogOpen by remember { mutableStateOf(false) }
    var recipeEditor by remember { mutableStateOf<RecipeEditorRequest?>(null) }
    val context = LocalContext.current

    val backgroundBlur by animateDpAsState(
        targetValue = if (recipeEditor != null) EditorBackgroundBlur else 0.dp,
        label = "editorBackgroundBlur"
    )

    fun handleSearch(query: String) {
        if (query.isEmpty()) {
            Toast.makeText(context, "Veuillez saisir quelque chose pour la recherche...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Recherche pour : $query", Toast.LENGTH_SHORT).show()
            isSearchDialogOpen = false
            navController.navigate("recipes_search/$query")
        }
    }

    Scaffold(
        modifier = Modifier.blur(backgroundBlur),
        topBar = {
            TopBar(
                onSearchClick = { isSearchDialogOpen = true },
                onHomeClick = {
                    navController.navigate(Screen.HOME.route) {
                        popUpTo(Screen.HOME.route) { inclusive = true }
                    }
                }
            )
        },

        floatingActionButton = {
            FloatingActionButton(
                onClick = { recipeEditor = RecipeEditorRequest(recipeId = null) },
                containerColor = Color.White,
                contentColor = OnLeaPink
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Ajouter une recette"
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.HOME.route,
            modifier = Modifier.padding(innerPadding).background(Color(251, 194, 181))
        ) {
            composable(Screen.HOME.route) {
                HomeScreen(navController = navController)
            }

            composable(
                route = "${Screen.SUBCATEGORIES.route}/{categoryId}",
                arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val categoryId = backStackEntry.arguments?.getString("categoryId")
                    ?: error("Missing categoryId")
                SubCategoriesScreen(categoryId = categoryId, navController = navController)
            }

            composable("${Screen.RECIPES.route}/{recipeSubcategoryId}",
                arguments = listOf(navArgument("recipeSubcategoryId") { type = NavType.StringType })
            ) { backStackEntry ->
                val recipeSubcategoryId = backStackEntry.arguments?.getString("recipeSubcategoryId")
                    ?: error("Missing recipeSubcategoryId")
                RecipesScreen(recipeSubcategoryId = recipeSubcategoryId, navController = navController)
            }

            composable("${Screen.RECIPE.route}/{recipeId}",
                arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
            ) { backStackEntry ->
                val recipeId = backStackEntry.arguments?.getString("recipeId")
                    ?: error("Missing recipeId")
                RecipeScreen(
                    recipeId = recipeId,
                    onEditClick = { recipeEditor = RecipeEditorRequest(recipeId = recipeId) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable("${Screen.RECIPE_SEARCH.route}/{query}") { backStackEntry ->
                val query = backStackEntry.arguments?.getString("query") ?: ""
                RecipesSearchScreen(query = query, navController = navController)
            }
        }
    }

    recipeEditor?.let { request ->
        RecipeEditorSheet(
            recipeId = request.recipeId,
            onDismiss = { recipeEditor = null }
        )
    }

    if (isSearchDialogOpen) {
        SearchDialog(
            isOpen = isSearchDialogOpen,
            onDismiss = { isSearchDialogOpen = false },
            onSearch = { query -> handleSearch(query) }
        )
    }
}
