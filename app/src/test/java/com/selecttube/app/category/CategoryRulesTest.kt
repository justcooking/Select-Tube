package com.selecttube.app.category

import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.repository.categoryIdsToDelete
import com.selecttube.app.data.repository.selectedCategoryAfterDeletion
import com.selecttube.app.data.repository.validateCategoryParent
import com.selecttube.app.domain.Channel
import com.selecttube.app.ui.feed.filterChannelsForCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CategoryRulesTest {
    private val categories = listOf(
        CategoryEntity("entertainment", "Entertainment", createdAt = 1),
        CategoryEntity("football", "Football", "entertainment", createdAt = 2),
        CategoryEntity("tech", "Tech", createdAt = 3),
    )

    @Test
    fun thirdLevelParentIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            validateCategoryParent(categories[1])
        }
    }

    @Test
    fun parentIncludesDirectAssignmentsAndSubcategories() {
        val selected = filterChannelsForCategory(
            channels = channels(),
            categories = categories,
            categorisationEnabled = true,
            selectedCategoryId = "entertainment",
        )
        assertEquals(setOf("direct", "child"), selected.map { it.channelId }.toSet())
    }

    @Test
    fun subcategoryIsStrictAndUncategorisedUsesNull() {
        assertEquals(
            listOf("child"),
            filterChannelsForCategory(channels(), categories, true, "football").map { it.channelId },
        )
        assertEquals(
            listOf("none"),
            filterChannelsForCategory(
                channels(),
                categories,
                true,
                "__uncategorised__",
            ).map { it.channelId },
        )
    }

    @Test
    fun disabledCategorisationShowsAllAndUnknownSelectionFallsBackToAll() {
        assertEquals(channels(), filterChannelsForCategory(channels(), categories, false, "football"))
        assertEquals(channels(), filterChannelsForCategory(channels(), categories, true, "deleted"))
    }

    @Test
    fun deletingCategoryIncludesChildrenAndClearsSelectedCategory() {
        val deleted = categoryIdsToDelete(categories, "entertainment")
        assertEquals(listOf("entertainment", "football"), deleted)
        assertNull(selectedCategoryAfterDeletion("football", deleted))
        assertEquals("tech", selectedCategoryAfterDeletion("tech", deleted))
    }

    private fun channels() = listOf(
        Channel("direct", "Direct", null, null, 1, "entertainment"),
        Channel("child", "Child", null, null, 2, "football"),
        Channel("other", "Other", null, null, 3, "tech"),
        Channel("none", "None", null, null, 4),
    )
}
