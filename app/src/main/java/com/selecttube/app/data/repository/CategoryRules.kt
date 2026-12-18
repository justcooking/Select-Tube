package com.selecttube.app.data.repository

import com.selecttube.app.data.db.CategoryEntity

internal fun validateCategoryParent(parent: CategoryEntity?) {
    require(parent != null) { "Parent category not found" }
    require(parent.parentId == null) { "Categories cannot be nested beyond two levels" }
}

internal fun categoryIdsToDelete(categories: List<CategoryEntity>, id: String): List<String> {
    if (categories.none { it.id == id }) return emptyList()
    return listOf(id) + categories.filter { it.parentId == id }.map { it.id }
}

internal fun selectedCategoryAfterDeletion(selectedId: String?, deletedIds: List<String>): String? =
    selectedId?.takeUnless { it in deletedIds }
