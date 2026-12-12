package com.android.leacooking.sync

import android.util.Log
import androidx.room.withTransaction
import com.android.leacooking.data.LeaCookingDatabase
import com.android.leacooking.data.dao.IngredientDao
import com.android.leacooking.data.dao.RecipeCategoryDao
import com.android.leacooking.data.dao.RecipeDao
import com.android.leacooking.data.dao.RecipeIngredientDao
import com.android.leacooking.data.dao.RecipeSubcategoryDao
import com.android.leacooking.data.dao.SyncMetadataDao
import com.android.leacooking.data.dao.SyncQueueDao
import com.android.leacooking.data.mapper.IngredientMapper
import com.android.leacooking.data.mapper.RecipeCategoryMapper
import com.android.leacooking.data.mapper.RecipeIngredientMapper
import com.android.leacooking.data.mapper.RecipeMapper
import com.android.leacooking.data.mapper.RecipeSubcategoryMapper
import com.android.leacooking.data.model.room.Recipe
import com.android.leacooking.data.model.room.SyncMetadataEntity
import com.android.leacooking.data.model.room.SyncQueueEntity
import com.android.leacooking.data.repository.RecipePhotoRepository
import com.android.leacooking.network.dto.RecipeDto
import com.android.leacooking.network.dto.sync.RecipeIngredientSyncPayloadDto
import com.android.leacooking.network.dto.sync.RecipeSyncPayloadDto
import com.android.leacooking.network.dto.sync.SyncChangeDto
import com.android.leacooking.network.dto.sync.SyncPushRequestDto
import com.android.leacooking.network.service.ApiService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Drives the offline-first sync cycle: push local changes queued in SyncQueue, then pull server
 * changes since the last cursor. Only "recipe" is a push-capable entity (RecipeIngredient rides
 * along inside its parent's payload) — categories/subcategories/ingredients are pull-only
 * reference data and are never read from SyncQueue. An ingredient created offline from the recipe
 * form is the exception: its label rides along in the recipe payload and the server creates it.
 */
@Singleton
class SyncManager @Inject constructor(
    private val apiService: ApiService,
    private val database: LeaCookingDatabase,
    private val recipeDao: RecipeDao,
    private val recipeIngredientDao: RecipeIngredientDao,
    private val recipeCategoryDao: RecipeCategoryDao,
    private val recipeSubcategoryDao: RecipeSubcategoryDao,
    private val ingredientDao: IngredientDao,
    private val syncQueueDao: SyncQueueDao,
    private val syncMetadataDao: SyncMetadataDao,
    private val recipePhotoRepository: RecipePhotoRepository
) {
    // SyncScheduler enqueues WORK_ON_START, WORK_AFTER_WRITE and WORK_PERIODIC as independent
    // WorkManager unique-work chains, so they can run concurrently
    // without this lock, two overlapping runs can both read the same queued CREATE before either commits it
    // and bothpush it, tripping the server's recipe_pkey unique constraint
    private val syncMutex = Mutex()

    suspend fun fullSync(): Boolean = syncMutex.withLock {
        // Push first so this same cycle's pull can pick up server-side effects (new versions,
        // resolved conflicts) of what was just pushed.
        val pushOk = push()
        val pullOk = pull()
        pushOk && pullOk
    }

    suspend fun push(): Boolean {
        resolvePendingPhotos()

        val queueEntries = syncQueueDao.getAll()
        if (queueEntries.isEmpty()) return true

        val queueIdsByEntityId = mutableMapOf<String, MutableList<String>>()
        queueEntries.forEach { entry ->
            queueIdsByEntityId.getOrPut(entry.entityId) { mutableListOf() }.add(entry.id)
        }

        val latestByEntity = queueEntries
            .filter { it.entityName == ENTITY_RECIPE }
            .groupBy { it.entityId }
            .mapValues { (_, entries) -> entries.maxBy { it.createdAt } }

        // Anything queued that this manager doesn't know how to push (only "recipe" is
        // supported today) would otherwise jam the queue forever — drop it.
        val unsupportedIds = queueEntries.filter { it.entityName != ENTITY_RECIPE }.map { it.id }
        if (unsupportedIds.isNotEmpty()) {
            syncQueueDao.deleteByIds(unsupportedIds)
        }

        if (latestByEntity.isEmpty()) return true

        val changes = latestByEntity.mapNotNull { (recipeId, latestEntry) ->
            val recipe = recipeDao.getRecipeById(recipeId) ?: return@mapNotNull null

            val operation = when {
                latestEntry.operation == SyncOperation.DELETE.name -> SyncOperation.DELETE
                recipe.version == 0L -> SyncOperation.CREATE
                else -> SyncOperation.UPDATE
            }

            val data = if (operation == SyncOperation.DELETE) {
                null
            } else {
                val recipeIngredients = recipeIngredientDao.getByRecipeId(recipeId)
                val labelsById = ingredientDao.getByIds(recipeIngredients.map { it.ingredientId }.distinct())
                    .associate { it.id to it.label }
                val ingredients = recipeIngredients.map {
                    RecipeIngredientSyncPayloadDto(
                        id = it.id,
                        ingredientId = it.ingredientId,
                        ingredientLabel = labelsById[it.ingredientId],
                        quantity = it.quantity
                    )
                }
                RecipeSyncPayloadDto(
                    title = recipe.title,
                    description = recipe.description,
                    parts = recipe.parts,
                    recipeImg = recipe.recipeImg,
                    recipeSubcategoryId = recipe.recipeSubcategoryId,
                    recipeIngredients = ingredients
                )
            }

            SyncChangeDto(
                entity = ENTITY_RECIPE,
                id = recipe.id,
                operation = operation,
                version = recipe.version,
                updatedAt = Instant.ofEpochMilli(recipe.updatedAt).toString(),
                data = data
            )
        }

        if (changes.isEmpty()) return true

        return try {
            val response = apiService.push(
                SyncPushRequestDto(deviceId = getOrCreateDeviceId(), changes = changes)
            )
            if (!response.isSuccessful) {
                Log.e(TAG, "push failed: HTTP ${response.code()}")
                return false
            }
            val body = response.body() ?: return false

            val handledIds = mutableSetOf<String>()
            body.success.forEach { result ->
                // Record the server-assigned version right away: if this cycle's pull fails, the
                // recipe would otherwise stay at version 0 and the next push would resend a
                // CREATE for a row the server already has (recipe_pkey violation)
                recipeDao.updateVersion(result.id, result.version)
                handledIds.add(result.id)
            }
            body.conflicts.forEach { conflict ->
                handledIds.add(conflict.id)
                conflict.serverState?.let { applyServerRecipe(it) }
            }

            val queueIdsToClear = handledIds.flatMap { queueIdsByEntityId[it].orEmpty() }
            if (queueIdsToClear.isNotEmpty()) {
                syncQueueDao.deleteByIds(queueIdsToClear)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "push failed: ${e.message}")
            false
        }
    }

    /**
     * Retries uploading any recipe photo that couldn't be sent when it was picked (e.g. offline)
     * — see AddRecipeViewModel.uploadPhoto. Runs before the push payload is built so a photo that
     * resolves here rides along in the same cycle's push. An UPDATE is always queued: `version`
     * can't tell whether the recipe already reached the server (the server's first version is
     * also 0), and without a queue entry the new URL would never be pushed — the next pull would
     * then overwrite the local recipe with the server's image-less copy. If a CREATE is still
     * queued, push() still sends a CREATE (it derives the operation from the recipe, not the entry). Recipes deleted before their photo made it out (normally already
     * cleaned up by RecipeRepository.deleteRecipe — this is a defensive fallback) are skipped
     * and cleaned up here instead, since there's no point uploading a photo for a dead recipe.
     */
    private suspend fun resolvePendingPhotos() {
        val recipesWithPendingPhoto = recipeDao.getRecipesWithPendingPhoto()

        recipesWithPendingPhoto.forEach { recipe ->
            val localPath = recipe.pendingPhotoPath ?: return@forEach

            if (recipe.deleted) {
                File(localPath).delete()
                recipeDao.update(recipe.copy(pendingPhotoPath = null))
                return@forEach
            }

            recipePhotoRepository.uploadFromLocalPath(localPath)
                .onSuccess { url ->
                    database.withTransaction {
                        // re-read: the recipe may have been edited while the photo was uploading
                        val current = recipeDao.getRecipeById(recipe.id) ?: return@withTransaction
                        // the photo was replaced or removed meanwhile: this upload is obsolete (the
                        // server's orphan cleanup drops the file), don't overwrite the newer choice
                        if (current.pendingPhotoPath != localPath) return@withTransaction
                        recipeDao.update(current.copy(recipeImg = url, pendingPhotoPath = null))
                        syncQueueDao.insert(
                            SyncQueueEntity(
                                id = UUID.randomUUID().toString(),
                                entityName = ENTITY_RECIPE,
                                entityId = recipe.id,
                                operation = SyncOperation.UPDATE.name,
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
                .onFailure { e -> Log.e(TAG, "pending photo upload failed for recipe ${recipe.id}: ${e.message}") }
        }
    }

    suspend fun pull(): Boolean {
        return try {
            val lastSyncDate = syncMetadataDao.get(KEY_LAST_SYNC_DATE)
            val response = apiService.pull(lastSyncDate)
            if (!response.isSuccessful) {
                Log.e(TAG, "pull failed: HTTP ${response.code()}")
                return false
            }
            val body = response.body() ?: return false

            recipeCategoryDao.insertAll(RecipeCategoryMapper.mapToEntities(body.categories))
            recipeSubcategoryDao.insertAll(RecipeSubcategoryMapper.mapToEntities(body.subcategories))
            ingredientDao.insertAll(IngredientMapper.mapToEntities(body.ingredients))

            // insertRecipeIngredients REPLACEs the whole recipe row, and the server DTO has no
            // notion of pendingPhotoPath (it's purely local), mapTo would otherwise reset it to
            // null here, silently orphaning a photo still waiting to be uploaded/retried.
            //
            // Recipes still in the SyncQueue (push failed or was edited mid-cycle) are skipped:
            // REPLACE would overwrite the unsynced local edit, and the next push would then send
            // the server's own data back, silently losing it. Skipping them is safe even though
            // the cursor moves past them: if the server changed one meanwhile, the next push
            // carries a stale version and the server answers with a conflict whose serverState
            // is applied in push().
            val pendingRecipeIds = syncQueueDao.getPendingEntityIds(ENTITY_RECIPE).toSet()
            val recipeEntities = RecipeMapper.mapToEntities(body.recipes)
                .filterNot { it.id in pendingRecipeIds }
            val recipeEntitiesPreservingPendingPhotos = preservePendingPhotoPaths(recipeEntities)
            val recipeIngredientEntities = RecipeIngredientMapper.mapToEntities(body.recipeIngredients)
                .filterNot { it.recipeId in pendingRecipeIds }
            recipeDao.insertRecipeIngredients(recipeEntitiesPreservingPendingPhotos, recipeIngredientEntities)

            syncMetadataDao.upsert(SyncMetadataEntity(KEY_LAST_SYNC_DATE, body.serverTime))
            true
        } catch (e: Exception) {
            Log.e(TAG, "pull failed: ${e.message}")
            false
        }
    }

    private suspend fun applyServerRecipe(dto: RecipeDto) {
        database.withTransaction {
            recipeDao.insertAll(preservePendingPhotoPaths(listOf(RecipeMapper.mapTo(dto))))
            recipeIngredientDao.insertAll(RecipeIngredientMapper.mapToEntities(dto.recipeIngredients))
            recipeIngredientDao.deleteByRecipeIdExcept(dto.id, dto.recipeIngredients.map { it.id })
        }
    }

    /**
     * Server-sourced [Recipe] entities know nothing about pendingPhotoPath (a local-only field),
     * so REPLACE-inserting them as-is would wipe it for any recipe still waiting on a photo
     * upload retry. Carries the current local value over onto the incoming entities instead.
     */
    private suspend fun preservePendingPhotoPaths(recipes: List<Recipe>): List<Recipe> {
        if (recipes.isEmpty()) return recipes
        val pendingPhotoPathsByRecipeId = recipeDao.getRecipesWithPendingPhoto().associate { it.id to it.pendingPhotoPath }
        if (pendingPhotoPathsByRecipeId.isEmpty()) return recipes

        return recipes.map { recipe ->
            pendingPhotoPathsByRecipeId[recipe.id]?.let { recipe.copy(pendingPhotoPath = it) } ?: recipe
        }
    }

    private suspend fun getOrCreateDeviceId(): String {
        syncMetadataDao.get(KEY_DEVICE_ID)?.let { return it }
        val newId = UUID.randomUUID().toString()
        syncMetadataDao.upsert(SyncMetadataEntity(KEY_DEVICE_ID, newId))
        return newId
    }

    companion object {
        private const val TAG = "SyncManager"
        private const val ENTITY_RECIPE = "recipe"
        private const val KEY_LAST_SYNC_DATE = "lastSyncDate"
        private const val KEY_DEVICE_ID = "deviceId"
    }
}
