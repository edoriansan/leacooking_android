package com.android.leacooking.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.android.leacooking.data.LeaCookingDatabase
import com.android.leacooking.data.dao.IngredientDao
import com.android.leacooking.data.dao.RecipeDao
import com.android.leacooking.data.dao.RecipeIngredientDao
import com.android.leacooking.data.dao.SyncQueueDao
import com.android.leacooking.data.model.custom.FullRecipe
import com.android.leacooking.data.model.custom.RecipeIngredientInput
import com.android.leacooking.data.model.custom.RecipePreview
import com.android.leacooking.data.model.room.Ingredient
import com.android.leacooking.data.model.room.Recipe
import com.android.leacooking.data.model.room.RecipeIngredient
import com.android.leacooking.data.model.room.SyncQueueEntity
import com.android.leacooking.sync.SyncOperation
import com.android.leacooking.sync.SyncScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * A local write (create/update/delete) and its SyncQueue entry must land in the same transaction
 * (spans two DAOs, so a DAO-level @Transaction alone isn't enough) or a crash between the two
 * could silently drop a change without ever queuing it for sync.
 */
class RecipeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: LeaCookingDatabase,
    private val recipeDao: RecipeDao,
    private val recipeIngredientDao: RecipeIngredientDao,
    private val ingredientDao: IngredientDao,
    private val syncQueueDao: SyncQueueDao
) {
    suspend fun getFullRecipe(recipeId: String): FullRecipe = recipeDao.getFullRecipe(recipeId)

    // The observe* reads below are Flows: screens follow local edits and sync results live instead
    // of reloading, which matters since the recipe editor is a sheet drawn over them

    /** Null once the recipe is deleted. */
    fun observeFullRecipe(recipeId: String): Flow<FullRecipe?> = recipeDao.observeFullRecipe(recipeId)

    fun observeRecipesBySubcategoryId(recipeSubcategoryId: String): Flow<List<RecipePreview>> =
        recipeDao.observeRecipesBySubcategoryId(recipeSubcategoryId)

    /** Matches the query against recipe titles and ingredient labels. */
    fun observeRecipeSearch(query: String): Flow<List<RecipePreview>> = recipeDao.observeRecipeSearch(query)

    suspend fun createRecipe(
        title: String,
        description: String?,
        parts: Int?,
        recipeImg: String?,
        pendingPhotoPath: String?,
        recipeSubcategoryId: String,
        ingredientInputs: List<RecipeIngredientInput>
    ): String {
        val recipeId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        database.withTransaction {
            val ingredients = resolveIngredients(ingredientInputs, now)
            recipeDao.insert(
                Recipe(
                    id = recipeId,
                    title = title,
                    parts = parts,
                    recipeImg = recipeImg,
                    pendingPhotoPath = pendingPhotoPath,
                    description = description,
                    recipeSubcategoryId = recipeSubcategoryId,
                    createdAt = now,
                    updatedAt = now,
                    version = 0L,
                    deleted = false
                )
            )

            ingredients.forEach { (ingredientId, quantity) ->
                recipeIngredientDao.insert(
                    RecipeIngredient(
                        id = UUID.randomUUID().toString(),
                        recipeId = recipeId,
                        ingredientId = ingredientId,
                        quantity = quantity,
                        createdAt = now,
                        updatedAt = now,
                        version = 0L,
                        deleted = false
                    )
                )
            }

            enqueue(recipeId, SyncOperation.CREATE, now)
        }

        SyncScheduler.scheduleAfterWrite(context)
        return recipeId
    }

    suspend fun updateRecipe(
        recipeId: String,
        title: String,
        description: String?,
        parts: Int?,
        recipeImg: String?,
        pendingPhotoPath: String?,
        recipeSubcategoryId: String,
        ingredientInputs: List<RecipeIngredientInput>
    ) {
        val now = System.currentTimeMillis()

        database.withTransaction {
            val existing = recipeDao.getRecipeById(recipeId) ?: return@withTransaction

            // The form sends the full photo state it wants: the uploaded image (recipeImg), a local
            // photo waiting for upload (pendingPhotoPath), or neither when the photo was removed.
            // If the pending photo it sends is gone, a sync uploaded it while the form was open:
            // keep the image that upload set instead of dropping it
            val pendingPhotoUploadedMeanwhile = pendingPhotoPath != null && !File(pendingPhotoPath).exists()
            val newRecipeImg = if (pendingPhotoUploadedMeanwhile) existing.recipeImg else recipeImg
            val newPendingPhotoPath = if (pendingPhotoUploadedMeanwhile) existing.pendingPhotoPath else pendingPhotoPath
            // a replaced or removed photo that never got uploaded is no longer needed
            existing.pendingPhotoPath
                ?.takeIf { it != newPendingPhotoPath }
                ?.let { File(it).delete() }

            // Never bump `version` locally — it must keep reflecting the last version the server
            // told us about, since that's exactly what push sends for the optimistic-concurrency check.
            recipeDao.update(
                existing.copy(
                    title = title,
                    description = description,
                    parts = parts,
                    recipeImg = newRecipeImg,
                    pendingPhotoPath = newPendingPhotoPath,
                    recipeSubcategoryId = recipeSubcategoryId,
                    updatedAt = now
                )
            )

            val ingredients = resolveIngredients(ingredientInputs, now)
            val currentIngredients = recipeIngredientDao.getByRecipeId(recipeId)
            val currentByIngredientId = currentIngredients.associateBy { it.ingredientId }
            val keptIngredientIds = ingredients.map { it.first }.toSet()

            ingredients.forEach { (ingredientId, quantity) ->
                val current = currentByIngredientId[ingredientId]
                if (current != null) {
                    recipeIngredientDao.update(current.copy(quantity = quantity, updatedAt = now))
                } else {
                    recipeIngredientDao.insert(
                        RecipeIngredient(
                            id = UUID.randomUUID().toString(),
                            recipeId = recipeId,
                            ingredientId = ingredientId,
                            quantity = quantity,
                            createdAt = now,
                            updatedAt = now,
                            version = 0L,
                            deleted = false
                        )
                    )
                }
            }

            currentIngredients
                .filter { it.ingredientId !in keptIngredientIds }
                .forEach { recipeIngredientDao.update(it.copy(deleted = true, updatedAt = now)) }

            enqueue(recipeId, SyncOperation.UPDATE, now)
        }

        SyncScheduler.scheduleAfterWrite(context)
    }

    suspend fun deleteRecipe(recipeId: String) {
        val now = System.currentTimeMillis()

        database.withTransaction {
            val existing = recipeDao.getRecipeById(recipeId) ?: return@withTransaction

            // deleting the recipe means its pending photo (if any) will never be needed
            // drop the local file now instead of leaving SyncManager to retry an upload for
            // an entity thats about to be deleted server-side
            existing.pendingPhotoPath?.let { File(it).delete() }

            recipeDao.update(existing.copy(deleted = true, updatedAt = now, pendingPhotoPath = null))
            enqueue(recipeId, SyncOperation.DELETE, now)
        }

        SyncScheduler.scheduleAfterWrite(context)
    }

    /**
     * Turns the form lines into ingredientId -> quantity pairs, creating locally the ingredients the
     * user typed but that don't exist yet (reusing one with the same label, case ignored, if any).
     * They're synced through the recipe payload, which carries their label.
     */
    private suspend fun resolveIngredients(
        inputs: List<RecipeIngredientInput>,
        now: Long
    ): List<Pair<String, String?>> {
        val createdByLabel = mutableMapOf<String, String>()
        return inputs.map { input ->
            val ingredientId = input.ingredientId
                ?: createdByLabel[input.label.lowercase()]
                ?: ingredientDao.findByLabel(input.label)?.id
                ?: UUID.randomUUID().toString().also { newId ->
                    ingredientDao.insert(
                        Ingredient(
                            id = newId,
                            label = input.label,
                            createdAt = now,
                            updatedAt = now,
                            version = 0L,
                            deleted = false
                        )
                    )
                    createdByLabel[input.label.lowercase()] = newId
                }
            ingredientId to input.quantity
        }
    }

    private suspend fun enqueue(recipeId: String, operation: SyncOperation, now: Long) {
        syncQueueDao.insert(
            SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityName = "recipe",
                entityId = recipeId,
                operation = operation.name,
                createdAt = now
            )
        )
    }
}
