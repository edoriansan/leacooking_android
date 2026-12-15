package com.android.leacooking.data.mapper

import com.android.leacooking.data.model.room.RecipeSubcategory
import com.android.leacooking.network.dto.RecipeSubcategoryDto
import java.time.Instant

object RecipeSubcategoryMapper {
    fun mapTo(dto: RecipeSubcategoryDto): RecipeSubcategory {
        return RecipeSubcategory(
            id = dto.id,
            recipeSubcategoryLabel = dto.recipeSubcategoryLabel,
            recipeSubcategoryImg = dto.recipeSubcategoryImg,
            recipeCategoryId = dto.recipeCategoryId,
            createdAt = Instant.parse(dto.createdAt).toEpochMilli(),
            updatedAt = Instant.parse(dto.updatedAt).toEpochMilli(),
            version = dto.version,
            deleted = dto.deleted
        )
    }

    fun mapToEntities(dtos: List<RecipeSubcategoryDto>): List<RecipeSubcategory> {
        return dtos.map { mapTo(it) }
    }
}
