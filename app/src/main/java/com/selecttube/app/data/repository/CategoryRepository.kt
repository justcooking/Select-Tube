package com.selecttube.app.data.repository

import androidx.room.withTransaction
import com.selecttube.app.data.db.AppDatabase
import com.selecttube.app.data.db.CategoryDao
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.db.ChannelDao
import com.selecttube.app.data.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val database: AppDatabase,
    private val categoryDao: CategoryDao,
    private val channelDao: ChannelDao,
    private val preferences: AppPreferences,
) {
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val selectedCategoryId: Flow<String?> = preferences.selectedCategoryId
    val categorisationEnabled: Flow<Boolean> = preferences.categorisationEnabled

    suspend fun createCategory(name: String, parentId: String? = null): String {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Category name cannot be empty" }
        if (parentId != null) {
            validateCategoryParent(categoryDao.getById(parentId))
        }
        val id = UUID.randomUUID().toString()
        categoryDao.insert(
            CategoryEntity(
                id = id,
                name = normalizedName,
                parentId = parentId,
                sortOrder = categoryDao.getAll().count { it.parentId == parentId },
                createdAt = System.currentTimeMillis(),
            )
        )
        return id
    }

    suspend fun renameCategory(id: String, name: String) {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Category name cannot be empty" }
        requireNotNull(categoryDao.getById(id)) { "Category not found" }
        categoryDao.rename(id, normalizedName)
    }

    suspend fun deleteCategory(id: String) {
        var deletedIds = emptyList<String>()
        database.withTransaction {
            deletedIds = categoryIdsToDelete(categoryDao.getAll(), id)
            if (deletedIds.isEmpty()) return@withTransaction
            channelDao.clearCategories(deletedIds)
            categoryDao.deleteByIdOrParentId(id)
        }
        val previousSelectedId = preferences.selectedCategoryId.first()
        val selectedId = selectedCategoryAfterDeletion(previousSelectedId, deletedIds)
        if (selectedId != previousSelectedId) {
            preferences.setSelectedCategoryId(selectedId)
        }
    }

    suspend fun assignChannel(channelId: String, categoryId: String?) {
        if (categoryId != null) requireNotNull(categoryDao.getById(categoryId)) { "Category not found" }
        channelDao.updateCategory(channelId, categoryId)
    }

    suspend fun assignChannels(channelIds: List<String>, categoryId: String?) {
        if (categoryId != null) requireNotNull(categoryDao.getById(categoryId)) { "Category not found" }
        channelDao.updateCategories(channelIds, categoryId)
    }

    suspend fun setCategorisationEnabled(enabled: Boolean) =
        preferences.setCategorisationEnabled(enabled)

    suspend fun setSelectedCategoryId(categoryId: String?) {
        if (categoryId != null && categoryId != UNCATEGORISED_CATEGORY_ID) {
            if (categoryDao.getById(categoryId) == null) {
                preferences.setSelectedCategoryId(null)
                return
            }
        }
        preferences.setSelectedCategoryId(categoryId)
    }

    companion object {
        const val UNCATEGORISED_CATEGORY_ID = "__uncategorised__"
    }
}
