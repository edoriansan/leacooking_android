package com.android.leacooking.data.mapper

import com.android.leacooking.data.model.room.RecipeIngredient
import com.android.leacooking.network.dto.RecipeIngredientDto
import java.time.Instant

object RecipeIngredientMapper {
    fun mapTo(dto: RecipeIngredientDto): RecipeIngredient {
        return RecipeIngredient(
            id = dto.id,
            recipeId = dto.recipeId,
            ingredientId = dto.ingredientId,
            quantity = dto.quantity,
            createdAt = Instant.parse(dto.createdAt).toEpochMilli(),
            updatedAt = Instant.parse(dto.updatedAt).toEpochMilli(),
            version = dto.version,
            deleted = dto.deleted
        )
    }

    fun mapToEntities(dtos: List<RecipeIngredientDto>): List<RecipeIngredient> {
        return dtos.map { mapTo(it) }
    }
}
