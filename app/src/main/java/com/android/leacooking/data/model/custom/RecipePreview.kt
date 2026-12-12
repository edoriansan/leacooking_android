package com.android.leacooking.data.model.custom

    data class RecipePreview(
        val id: String,
        val title: String,
        val imageUrl: String?,
        val recipeSubcategoryId: String,
        val pendingPhotoPath: String? = null
    ) {
        // same fallback as Recipe.displayImage, see there for why
        val displayImage: String?
            get() = imageUrl ?: pendingPhotoPath?.let { "file://$it" }
    }
