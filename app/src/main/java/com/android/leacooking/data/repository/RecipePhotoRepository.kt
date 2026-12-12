package com.android.leacooking.data.repository

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.android.leacooking.network.service.ApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

class RecipePhotoRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: ApiService
) {
    private val pendingPhotosDir: File
        get() = File(context.filesDir, "pending_photos").apply { mkdirs() }

    /**
     * Copies the picked/captured photo into durable, app-private storage (as opposed to the
     * cache dir) so it survives process death and can be retried by [SyncManager] if the
     * upload below fails or never runs (e.g. offline). Returns the local path to upload from
     */
    fun persistPickedPhoto(uri: Uri): String {
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val extension = mimeType.substringAfterLast('/', missingDelimiterValue = "jpg")
        val file = File(pendingPhotosDir, "${UUID.randomUUID()}.$extension")

        context.contentResolver.openInputStream(uri).use { input ->
            FileOutputStream(file).use { output ->
                checkNotNull(input) { "Impossible de lire la photo sélectionnée" }.copyTo(output)
            }
        }

        return file.absolutePath
    }

    /**
     * Uploads a photo previously persisted via [persistPickedPhoto] and returns the
     * server-resolved, display-ready URL. Leaves the file on disk on failure so the caller (the
     * screen, or [SyncManager] on a later sync cycle) can retry from the same local path
     */
    suspend fun uploadFromLocalPath(localPath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(localPath)
            check(file.exists()) { "Photo file not found: $localPath" }

            val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension) ?: "image/jpeg"
            val requestBody = file.asRequestBody(mimeType.toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", file.name, requestBody)

            val response = apiService.uploadRecipePhoto(part)
            if (!response.isSuccessful) {
                error("Photo upload failed: HTTP ${response.code()}")
            }
            val url = checkNotNull(response.body()) { "Empty response body from photo upload" }.url
            file.delete()
            url
        }
    }
}
