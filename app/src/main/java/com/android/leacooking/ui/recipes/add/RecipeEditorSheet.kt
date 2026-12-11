package com.android.leacooking.ui.recipes.add

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.android.leacooking.ui.shared.rememberScopedViewModelStoreOwner
import kotlinx.coroutines.launch

/** Darkens what's behind the sheet; MainNavigation also blurs it on Android 12+. */
private val SheetScrimColor = Color.Black.copy(alpha = 0.45f)

/**
 * Recipe create/edit form shown as a modal bottom sheet: slides up from the bottom, rounded top
 * corners, takes 90% of the height. Closes on swipe down, tap outside, back, or after saving.
 *
 * @param recipeId null to create a recipe, the id of the recipe to edit otherwise
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorSheet(
    recipeId: String?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // one ViewModel per opening, cleared when the sheet goes away
    val viewModelStoreOwner = rememberScopedViewModelStoreOwner()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        scrimColor = SheetScrimColor
    ) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelStoreOwner) {
            AddRecipeScreen(
                recipeId = recipeId,
                onSaved = {
                    // play the slide-down animation before removing the sheet
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                },
                modifier = Modifier.fillMaxHeight(0.9f)
            )
        }
    }
}
