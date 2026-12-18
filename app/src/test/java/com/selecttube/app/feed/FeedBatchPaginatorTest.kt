package com.selecttube.app.feed

import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.ui.feed.FeedBatchPaginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FeedBatchPaginatorTest {
    @Test
    fun appendingDeduplicatesAndAvoidsAdjacentVideosFromSameChannel() {
        val paginator = FeedBatchPaginator(Random(4))
        paginator.reset("all", listOf("a", "b", "c"))
        paginator.append(
            listOf(
                video("1", "a"),
                video("2", "b"),
            ),
        )
        val firstPage = paginator.takeVideos(10)
        paginator.append(
            listOf(
                video("1", "a"),
                video("3", "a"),
                video("4", "c"),
            ),
        )

        val batch = firstPage + paginator.takeVideos(10)

        assertEquals(4, batch.map { it.videoId }.distinct().size)
        assertEquals(4, batch.size)
        assertTrue(batch.zipWithNext().all { (first, second) -> first.channelId != second.channelId })
    }

    @Test
    fun channelSelectionRotatesAndSkipsExhaustedChannels() {
        val paginator = FeedBatchPaginator()
        paginator.reset("all", listOf("a", "b", "c", "d"))
        assertEquals(listOf("a", "b"), paginator.nextChannels(2))
        assertEquals(listOf("c", "d"), paginator.nextChannels(2))
        paginator.markExhausted("a")
        paginator.markExhausted("c")

        assertEquals(listOf("b", "d"), paginator.nextChannels(4))
        paginator.markExhausted("b")
        paginator.markExhausted("d")
        assertTrue(paginator.isExhausted())
    }

    @Test
    fun resettingForAnotherCategoryClearsCursorAndDeduplication() {
        val paginator = FeedBatchPaginator()
        paginator.reset("category-a", listOf("a"))
        paginator.append(listOf(video("seen", "a")))
        assertEquals(1, paginator.takeVideos(1).size)

        paginator.reset("category-b", listOf("b"))
        paginator.append(listOf(video("seen", "b")))

        assertEquals("category-b", paginator.activeSessionKey())
        assertEquals("seen", paginator.takeVideos(1).single().videoId)
        assertEquals(listOf("b"), paginator.nextChannels(1))
    }

    private fun video(id: String, channel: String) = VideoFeedItem(
        videoId = id,
        title = id,
        channelName = channel,
        channelId = channel,
    )
}
