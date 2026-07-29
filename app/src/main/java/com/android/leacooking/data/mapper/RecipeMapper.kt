package com.android.leacooking.data.mapper

import com.android.leacooking.data.model.room.Recipe
import com.android.leacooking.network.dto.RecipeDto
import java.time.Instant

object RecipeMapper {
    fun mapTo(dto: RecipeDto): Recipe {
        return Recipe(
            id = dto.id,
            title = dto.title,
            description = dto.description,
            recipeImg = dto.recipeImg,
            parts = dto.parts,
            recipeSubcategoryId = dto.recipeSubcategoryId,
            createdAt = Instant.parse(dto.createdAt).toEpochMilli(),
            updatedAt = Instant.parse(dto.updatedAt).toEpochMilli(),
            version = dto.version,
            deleted = dto.deleted
        )
    }

    fun mapToEntities(dtos: List<RecipeDto>): List<Recipe> {
        return dtos.map { mapTo(it) }
    }
}
