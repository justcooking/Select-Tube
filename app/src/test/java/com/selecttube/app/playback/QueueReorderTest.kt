package com.selecttube.app.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class QueueReorderTest {

    @Test
    fun `moving currently playing item updates currentIndex to target`() {
        val res = moveQueueItemInList(
            items = listOf("A", "B", "C", "D"),
            currentIndex = 1,
            fromIndex = 1,
            toIndex = 3,
        )
        assertEquals(listOf("A", "C", "D", "B"), res.items)
        assertEquals(3, res.newCurrentIndex)
        assertEquals("B", res.items[res.newCurrentIndex])
    }

    @Test
    fun `moving item from above current to below decrements currentIndex`() {
        val res = moveQueueItemInList(
            items = listOf("A", "B", "C", "D"),
            currentIndex = 1,
            fromIndex = 0,
            toIndex = 2,
        )
        assertEquals(listOf("B", "C", "A", "D"), res.items)
        assertEquals(0, res.newCurrentIndex)
        assertEquals("B", res.items[res.newCurrentIndex])
    }

    @Test
    fun `moving item from below current to above increments currentIndex`() {
        val res = moveQueueItemInList(
            items = listOf("A", "B", "C", "D"),
            currentIndex = 1,
            fromIndex = 3,
            toIndex = 0,
        )
        assertEquals(listOf("D", "A", "B", "C"), res.items)
        assertEquals(2, res.newCurrentIndex)
        assertEquals("B", res.items[res.newCurrentIndex])
    }

    @Test
    fun `moving item within upcoming section keeps currentIndex unchanged`() {
        val res = moveQueueItemInList(
            items = listOf("A", "B", "C", "D"),
            currentIndex = 1,
            fromIndex = 3,
            toIndex = 2,
        )
        assertEquals(listOf("A", "B", "D", "C"), res.items)
        assertEquals(1, res.newCurrentIndex)
        assertEquals("B", res.items[res.newCurrentIndex])
    }

    @Test
    fun `invalid or no-op moves leave queue and currentIndex unchanged`() {
        val same = moveQueueItemInList(listOf("A", "B"), 0, 1, 1)
        assertEquals(listOf("A", "B"), same.items)
        assertEquals(0, same.newCurrentIndex)

        val outOfBounds = moveQueueItemInList(listOf("A", "B"), 0, -1, 1)
        assertEquals(listOf("A", "B"), outOfBounds.items)
        assertEquals(0, outOfBounds.newCurrentIndex)
    }
}
