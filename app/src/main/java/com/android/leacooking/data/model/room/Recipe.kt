package com.android.leacooking.data.model.room

import androidx.room.*

@Entity(tableName = "recipe")
data class Recipe(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "parts")
    val parts: Int?,

    @ColumnInfo(name = "image_url")
    val recipeImg: String?,

    @ColumnInfo(name = "description")
    val description: String?,

    @ColumnInfo(name = "id_subcategory")
    val recipeSubcategoryId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "version")
    val version: Long,

    @ColumnInfo(name = "deleted")
    val deleted: Boolean,

    // local path of a photo that was picked/captured but couldnt be uploaded yet
    // resolved by SyncManager.resolvePendingPhotos() on the next sync cycle
    @ColumnInfo(name = "pending_photo_path")
    val pendingPhotoPath: String? = null
) {
    // not a constructor property, so Room doesnt treat it as column. falls back to the local
    // pending photo (as a file:// URI Coil can load directly) so the user still sees their photo
    // while offline instead of a blank image until the upload eventually succeeds
    val displayImage: String?
        get() = recipeImg ?: pendingPhotoPath?.let { "file://$it" }
}
