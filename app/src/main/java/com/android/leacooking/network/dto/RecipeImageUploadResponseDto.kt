package com.android.leacooking.network.dto

import com.squareup.moshi.Json

data class RecipeImageUploadResponseDto(
    @Json(name = "url") val url: String
)
