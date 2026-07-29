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
    val description: String,

    @ColumnInfo(name = "id_subcategory")
    val recipeSubcategoryId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "version")
    val version: Long,

    @ColumnInfo(name = "deleted")
    val deleted: Boolean
)
