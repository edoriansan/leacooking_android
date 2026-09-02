package com.android.leacooking.network.service

import com.android.leacooking.network.dto.IngredientDto
import com.android.leacooking.network.dto.RecipeCategoryDto
import com.android.leacooking.network.dto.RecipeDto
import com.android.leacooking.network.dto.RecipeImageUploadResponseDto
import com.android.leacooking.network.dto.RecipeSubcategoryDto
import com.android.leacooking.network.dto.sync.SyncPullResponseDto
import com.android.leacooking.network.dto.sync.SyncPushRequestDto
import com.android.leacooking.network.dto.sync.SyncPushResponseDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface ApiService {
    @GET("/api/ingredient")
    suspend fun getIngredients(): Response<List<IngredientDto>>

    @GET("/api/recipe")
    suspend fun getRecipes(): Response<List<RecipeDto>>

    @GET("/api/category")
    suspend fun getCategories(): Response<List<RecipeCategoryDto>>

    @GET("/api/subcategory")
    suspend fun getSubcategories(): Response<List<RecipeSubcategoryDto>>

    @Multipart
    @POST("/api/recipe/photo")
    suspend fun uploadRecipePhoto(@Part file: MultipartBody.Part): Response<RecipeImageUploadResponseDto>

    @POST("/sync/push")
    suspend fun push(@Body body: SyncPushRequestDto): Response<SyncPushResponseDto>

    @GET("/sync/pull")
    suspend fun pull(@Query("lastSyncDate") lastSyncDate: String?): Response<SyncPullResponseDto>
}
