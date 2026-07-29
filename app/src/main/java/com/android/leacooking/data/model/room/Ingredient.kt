package com.android.leacooking.data.model.room

import androidx.room.*

@Entity(tableName = "ingredient")
data class Ingredient(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "ingredient_label")
    val label: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "version")
    val version: Long,

    @ColumnInfo(name = "deleted")
    val deleted: Boolean
)
