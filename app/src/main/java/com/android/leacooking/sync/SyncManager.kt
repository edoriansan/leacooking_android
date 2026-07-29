package com.android.leacooking.sync

import android.util.Log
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
import com.android.leacooking.data.model.room.SyncMetadataEntity
import com.android.leacooking.network.dto.RecipeDto
import com.android.leacooking.network.dto.sync.RecipeIngredientSyncPayloadDto
import com.android.leacooking.network.dto.sync.RecipeSyncPayloadDto
import com.android.leacooking.network.dto.sync.SyncChangeDto
import com.android.leacooking.network.dto.sync.SyncPushRequestDto
import com.android.leacooking.network.service.ApiService
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Drives the offline-first sync cycle: push local changes queued in SyncQueue, then pull server
 * changes since the last cursor. Only "recipe" is a push-capable entity (RecipeIngredient rides
 * along inside its parent's payload) — categories/subcategories/ingredients are pull-only
 * reference data and are never read from SyncQueue.
 */
@Singleton
class SyncManager @Inject constructor(
    private val apiService: ApiService,
    private val recipeDao: RecipeDao,
    private val recipeIngredientDao: RecipeIngredientDao,
    private val recipeCategoryDao: RecipeCategoryDao,
    private val recipeSubcategoryDao: RecipeSubcategoryDao,
    private val ingredientDao: IngredientDao,
    private val syncQueueDao: SyncQueueDao,
    private val syncMetadataDao: SyncMetadataDao
) {

    suspend fun fullSync(): Boolean {
        // Push first so this same cycle's pull can pick up server-side effects (new versions,
        // resolved conflicts) of what was just pushed.
        val pushOk = push()
        val pullOk = pull()
        return pushOk && pullOk
    }

    suspend fun push(): Boolean {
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
                val ingredients = recipeIngredientDao.getByRecipeId(recipeId).map {
                    RecipeIngredientSyncPayloadDto(
                        id = it.id,
                        ingredientId = it.ingredientId,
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
            body.success.forEach { handledIds.add(it.id) }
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

            val recipeEntities = RecipeMapper.mapToEntities(body.recipes)
            val recipeIngredientEntities = RecipeIngredientMapper.mapToEntities(body.recipeIngredients)
            recipeDao.insertRecipeIngredients(recipeEntities, recipeIngredientEntities)

            syncMetadataDao.upsert(SyncMetadataEntity(KEY_LAST_SYNC_DATE, body.serverTime))
            true
        } catch (e: Exception) {
            Log.e(TAG, "pull failed: ${e.message}")
            false
        }
    }

    private suspend fun applyServerRecipe(dto: RecipeDto) {
        recipeDao.insertAll(listOf(RecipeMapper.mapTo(dto)))
        recipeIngredientDao.insertAll(RecipeIngredientMapper.mapToEntities(dto.recipeIngredients))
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
