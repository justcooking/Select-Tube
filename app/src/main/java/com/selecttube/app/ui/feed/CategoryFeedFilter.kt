package com.selecttube.app.ui.feed

import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.repository.CategoryRepository
import com.selecttube.app.domain.Channel

fun filterChannelsForCategory(
    channels: List<Channel>,
    categories: List<CategoryEntity>,
    categorisationEnabled: Boolean,
    selectedCategoryId: String?,
): List<Channel> {
    if (!categorisationEnabled || selectedCategoryId == null) return channels
    if (selectedCategoryId == CategoryRepository.UNCATEGORISED_CATEGORY_ID) {
        return channels.filter { it.categoryId == null }
    }

    val selected = categories.firstOrNull { it.id == selectedCategoryId } ?: return channels
    val matchingIds = if (selected.parentId == null) {
        categories.asSequence()
            .filter { it.parentId == selected.id }
            .map { it.id }
            .toSet() + selected.id
    } else {
        setOf(selected.id)
    }
    return channels.filter { it.categoryId in matchingIds }
}
