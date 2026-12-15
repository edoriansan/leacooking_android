package com.android.leacooking.data.mapper

import com.android.leacooking.data.model.room.Ingredient
import com.android.leacooking.network.dto.IngredientDto
import java.time.Instant

object IngredientMapper {
    fun mapTo(dto: IngredientDto): Ingredient {
        return Ingredient(
            id = dto.id,
            label = dto.label,
            createdAt = Instant.parse(dto.createdAt).toEpochMilli(),
            updatedAt = Instant.parse(dto.updatedAt).toEpochMilli(),
            version = dto.version,
            deleted = dto.deleted
        )
    }

    fun mapToEntities(dtos: List<IngredientDto>): List<Ingredient> {
        return dtos.map { mapTo(it) }
    }
}
