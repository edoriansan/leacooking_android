package com.android.leacooking.data.mapper

import com.android.leacooking.data.model.room.RecipeCategory
import com.android.leacooking.network.dto.RecipeCategoryDto
import java.time.Instant

object RecipeCategoryMapper {
    fun mapTo(dto: RecipeCategoryDto): RecipeCategory {
        return RecipeCategory(
            id = dto.id,
            recipeCategoryLabel = dto.recipeCategoryLabel,
            recipeCategoryImg = dto.recipeCategoryImg,
            createdAt = Instant.parse(dto.createdAt).toEpochMilli(),
            updatedAt = Instant.parse(dto.updatedAt).toEpochMilli(),
            version = dto.version,
            deleted = dto.deleted
        )
    }

    fun mapToEntities(dtos: List<RecipeCategoryDto>): List<RecipeCategory> {
        return dtos.map { mapTo(it) }
    }
}
