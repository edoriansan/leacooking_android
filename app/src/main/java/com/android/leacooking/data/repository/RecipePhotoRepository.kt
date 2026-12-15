package com.android.leacooking.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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
import kotlin.math.max

class RecipePhotoRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: ApiService
) {
    private val pendingPhotosDir: File
        get() = File(context.filesDir, "pending_photos").apply { mkdirs() }

    /**
     * Saves the picked/captured photo into durable, app-private storage (as opposed to the
     * cache dir) so it survives process death and can be retried by [SyncManager] if the
     * upload fails or never runs (e.g. offline). Returns the local path to upload from.
     *
     * The photo is compressed on the way: a phone photo (often several MB, above the server's
     * upload limit) becomes a JPEG of at most [MAX_DIMENSION_PX] px on its longest side, upright.
     */
    fun persistPickedPhoto(uri: Uri): String {
        val file = File(pendingPhotosDir, "${UUID.randomUUID()}.jpg")
        val bitmap = decodeUprightScaled(uri)
        try {
            FileOutputStream(file).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) { "Photo compression failed" }
            }
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            bitmap.recycle()
        }
        return file.absolutePath
    }

    private fun decodeUprightScaled(uri: Uri): Bitmap {
        val resolver = context.contentResolver

        // read the size first, to decode a downsampled bitmap instead of the full-size photo
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unreadable photo: $uri" }

        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= MAX_DIMENSION_PX) {
            sampleSize *= 2
        }
        val decoded = resolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        } ?: error("Unreadable photo: $uri")

        // camera photos are often stored sideways with an EXIF orientation flag that a re-encoded
        // JPEG would lose, so the rotation is applied to the pixels
        val scale = MAX_DIMENSION_PX.toFloat() / max(decoded.width, decoded.height)
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            val rotation = readExifRotation(uri)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        if (matrix.isIdentity) return decoded

        val transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (transformed !== decoded) decoded.recycle()
        return transformed
    }

    private fun readExifRotation(uri: Uri): Int = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)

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

    private companion object {
        // same bounds as the server's own resizing (app.file-storage.max-width-px / jpeg-quality)
        const val MAX_DIMENSION_PX = 1920
        const val JPEG_QUALITY = 80
    }
}
