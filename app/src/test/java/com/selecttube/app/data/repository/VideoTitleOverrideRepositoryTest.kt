package com.selecttube.app.data.repository

import com.selecttube.app.data.db.VideoTitleOverrideDao
import com.selecttube.app.data.db.VideoTitleOverrideEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoTitleOverrideRepositoryTest {

    private class FakeVideoTitleOverrideDao : VideoTitleOverrideDao {
        private val items = MutableStateFlow<Map<String, VideoTitleOverrideEntity>>(emptyMap())

        override fun observeAll(): Flow<List<VideoTitleOverrideEntity>> =
            items.map { it.values.toList() }

        override suspend fun upsert(entity: VideoTitleOverrideEntity) {
            items.value = items.value + (entity.videoId to entity)
        }

        override suspend fun deleteByVideoId(videoId: String) {
            items.value = items.value - videoId
        }
    }

    @Test
    fun `setCustomTitle trims whitespace and updates existing override`() = runTest {
        val dao = FakeVideoTitleOverrideDao()
        val repo = VideoTitleOverrideRepository(dao, TestScope(UnconfinedTestDispatcher(testScheduler)))

        repo.setCustomTitle("vid1", "  DP - Knapsack  ", "Lec 07_final_v2")
        assertEquals("DP - Knapsack", repo.overrides.value["vid1"])
        assertEquals("DP - Knapsack", repo.resolveTitle("vid1", "Lec 07_final_v2"))

        repo.setCustomTitle("vid1", "0/1 Knapsack DP", "Lec 07_final_v2")
        assertEquals("0/1 Knapsack DP", repo.overrides.value["vid1"])
        assertEquals("0/1 Knapsack DP", repo.resolveTitle("vid1", "Lec 07_final_v2"))
    }

    @Test
    fun `setCustomTitle with blank title clears override`() = runTest {
        val dao = FakeVideoTitleOverrideDao()
        val repo = VideoTitleOverrideRepository(dao, TestScope(UnconfinedTestDispatcher(testScheduler)))

        repo.setCustomTitle("vid1", "Custom Name", "Original Name")
        assertEquals("Custom Name", repo.overrides.value["vid1"])

        repo.setCustomTitle("vid1", "   ", "Original Name")
        assertNull(repo.overrides.value["vid1"])
        assertEquals("Original Name", repo.resolveTitle("vid1", "Original Name"))
    }

    @Test
    fun `setCustomTitle matching originalTitle clears override`() = runTest {
        val dao = FakeVideoTitleOverrideDao()
        val repo = VideoTitleOverrideRepository(dao, TestScope(UnconfinedTestDispatcher(testScheduler)))

        repo.setCustomTitle("vid1", "Custom Name", "Original Name")
        assertEquals("Custom Name", repo.overrides.value["vid1"])

        repo.setCustomTitle("vid1", "  Original Name  ", "Original Name")
        assertNull(repo.overrides.value["vid1"])
        assertEquals("Original Name", repo.resolveTitle("vid1", "Original Name"))
    }

    @Test
    fun `resetTitle deletes override and falls back to original`() = runTest {
        val dao = FakeVideoTitleOverrideDao()
        val repo = VideoTitleOverrideRepository(dao, TestScope(UnconfinedTestDispatcher(testScheduler)))

        repo.setCustomTitle("vid1", "Custom Name", "Original Name")
        repo.resetTitle("vid1")

        assertNull(repo.overrides.value["vid1"])
        assertEquals("Original Name", repo.resolveTitle("vid1", "Original Name"))
    }
}
