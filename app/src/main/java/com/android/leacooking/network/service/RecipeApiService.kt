package com.android.leacooking.network.service

import com.android.leacooking.network.dto.RecipeImageUploadResponseDto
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
    @Multipart
    @POST("/api/recipe/photo")
    suspend fun uploadRecipePhoto(@Part file: MultipartBody.Part): Response<RecipeImageUploadResponseDto>

    @POST("/sync/push")
    suspend fun push(@Body body: SyncPushRequestDto): Response<SyncPushResponseDto>

    @GET("/sync/pull")
    suspend fun pull(@Query("lastSyncDate") lastSyncDate: String?): Response<SyncPullResponseDto>
}
