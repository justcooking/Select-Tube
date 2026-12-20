package com.selecttube.app.feed

import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.ui.feed.FeedBatchPaginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FeedBatchPaginatorTest {
    @Test
    fun latestPrioritySortsNewestFirstAndCapsVideosPerChannel() {
        val paginator = FeedBatchPaginator(Random(4))
        val latest = paginator.selectLatest(
            items = listOf(
                video("a1", "a", 100),
                video("b1", "b", 95),
                video("a2", "a", 90),
                video("b2", "b", 85),
                video("a3", "a", 80),
                video("c1", "c", 75),
            ),
            limit = 25,
            maxPerChannel = 2,
        )

        assertEquals(listOf("a1", "b1", "a2", "b2", "c1"), latest.map { it.videoId })
        assertTrue(latest.groupingBy { it.channelId }.eachCount().values.all { it <= 2 })
    }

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
    fun priorityAndShuffledWavesNeverRepeatVideoIds() {
        val paginator = FeedBatchPaginator(Random(4))
        paginator.reset("all", listOf("a", "b"))
        val priority = listOf(video("priority", "a", 100))
        paginator.enqueuePriority(priority)
        paginator.append(
            listOf(
                video("priority", "a", 100),
                video("tail", "b", 90),
                video("tail", "b", 90),
            ),
        )
        val firstWave = paginator.takeVideos(10)
        paginator.append(listOf(video("tail", "b", 90), video("later", "a", 80)))

        val allVideos = firstWave + paginator.takeVideos(10)
        assertEquals(allVideos.size, allVideos.map { it.videoId }.distinct().size)
    }

    @Test
    fun shuffledTailAvoidsClumpingWithLastPriorityChannel() {
        val paginator = FeedBatchPaginator(Random(4))
        paginator.reset("all", listOf("a", "b"))
        paginator.enqueuePriority(listOf(video("latest-a", "a", 100)))
        paginator.append(listOf(video("tail-a", "a"), video("tail-b", "b")))

        val videos = paginator.takeVideos(10)

        assertEquals("a", videos.first().channelId)
        assertEquals("b", videos[1].channelId)
    }

    @Test
    fun channelSelectionRotatesAndSkipsExhaustedChannels() {
        val channels = listOf("a", "b", "c", "d")
        val seed = 12
        val expectedOrder = channels.shuffled(Random(seed))
        assertNotEquals(channels, expectedOrder)

        val paginator = FeedBatchPaginator(Random(seed))
        paginator.reset("all", channels)
        assertEquals(expectedOrder.take(2), paginator.nextChannels(2))
        assertEquals(expectedOrder.drop(2), paginator.nextChannels(2))
        paginator.markExhausted("a")
        paginator.markExhausted("c")

        assertEquals(setOf("b", "d"), paginator.nextChannels(4).toSet())
        paginator.markExhausted("b")
        paginator.markExhausted("d")
        assertTrue(paginator.isExhausted())
    }

    @Test
    fun resetShufflesChannelRotationDeterministically() {
        val channels = listOf("a", "b", "c", "d", "e")
        val seed = 42
        val first = FeedBatchPaginator(Random(seed))
        val second = FeedBatchPaginator(Random(seed))
        first.reset("all", channels)
        second.reset("all", channels)

        assertEquals(channels.shuffled(Random(seed)), first.nextChannels(channels.size))
        assertEquals(first.nextChannels(channels.size), second.nextChannels(channels.size))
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

    private fun video(id: String, channel: String, uploadTimestamp: Long = 0L) = VideoFeedItem(
        videoId = id,
        title = id,
        channelName = channel,
        channelId = channel,
        uploadTimestamp = uploadTimestamp,
    )
}
