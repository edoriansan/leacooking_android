package com.android.leacooking.ui.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner

/**
 * A ViewModelStoreOwner that lives as long as the composable remembering it, and clears its
 * ViewModels when that composable leaves the composition.
 *
 * Needed for content shown outside the NavHost, like the recipe editor sheet: its ViewModels
 * would otherwise land in the Activity's store and survive every close, so reopening the sheet
 * would show the previous session's form.
 */
@Composable
fun rememberScopedViewModelStoreOwner(): ViewModelStoreOwner {
    val parent = checkNotNull(LocalViewModelStoreOwner.current) { "No ViewModelStoreOwner in composition" }
    val owner = remember(parent) { ScopedViewModelStoreOwner(parent) }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    return owner
}

private class ScopedViewModelStoreOwner(
    private val parent: ViewModelStoreOwner
) : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {

    override val viewModelStore = ViewModelStore()

    // hiltViewModel() only builds Hilt's factory for owners exposing these defaults (application,
    // saved state...): borrow the parent's (the Activity)
    private val parentDefaults: HasDefaultViewModelProviderFactory
        get() = parent as? HasDefaultViewModelProviderFactory
            ?: error("Parent ViewModelStoreOwner must provide default ViewModel factory")

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = parentDefaults.defaultViewModelProviderFactory

    override val defaultViewModelCreationExtras: CreationExtras
        get() = parentDefaults.defaultViewModelCreationExtras
}
