package com.selecttube.app.watchprogress

import com.selecttube.app.data.repository.calculateWatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchProgressTest {
    @Test
    fun zeroPositionHasNoProgress() {
        val progress = calculateWatchProgress(positionMs = 0L, durationMs = 60_000L)

        assertEquals(0f, progress.fraction, 0f)
        assertFalse(progress.isWatched)
    }

    @Test
    fun partialPositionCalculatesFractionAndResumePoint() {
        val progress = calculateWatchProgress(positionMs = 30_000L, durationMs = 60_000L)

        assertEquals(0.5f, progress.fraction, 0f)
        assertFalse(progress.isWatched)
        assertEquals(30_000L, progress.resumePositionMs)
    }

    @Test
    fun ninetyPercentIsWatchedAndRestartsAtZero() {
        val progress = calculateWatchProgress(positionMs = 54_000L, durationMs = 60_000L)

        assertTrue(progress.isWatched)
        assertEquals(0L, progress.resumePositionMs)
    }

    @Test
    fun zeroDurationIsSafe() {
        val progress = calculateWatchProgress(positionMs = 12_000L, durationMs = 0L)

        assertEquals(0f, progress.fraction, 0f)
        assertFalse(progress.isWatched)
    }
}
