package com.selecttube.app.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTrackPolicyTest {

    @Test
    fun `video track is enabled only in foreground outside audio-only mode`() {
        assertFalse(shouldDisableVideoTrack(isAppInBackground = false, isBackgroundOnly = false))
        assertTrue(shouldDisableVideoTrack(isAppInBackground = true, isBackgroundOnly = false))
        assertTrue(shouldDisableVideoTrack(isAppInBackground = false, isBackgroundOnly = true))
        assertTrue(shouldDisableVideoTrack(isAppInBackground = true, isBackgroundOnly = true))
    }

    @Test
    fun `service stays active during resolution or playback and stops only when idle and paused`() {
        assertTrue(shouldKeepPlaybackForeground(true, isResolving = false, playWhenReady = false))
        assertTrue(shouldKeepPlaybackForeground(false, isResolving = true, playWhenReady = false))
        assertTrue(shouldKeepPlaybackForeground(false, isResolving = false, playWhenReady = true))
        assertFalse(shouldKeepPlaybackForeground(false, isResolving = false, playWhenReady = false))

        assertFalse(shouldStopPlaybackService(isIdle = false, playWhenReady = false, isResolving = false))
        assertFalse(shouldStopPlaybackService(isIdle = true, playWhenReady = true, isResolving = false))
        assertFalse(shouldStopPlaybackService(isIdle = true, playWhenReady = false, isResolving = true))
        assertTrue(shouldStopPlaybackService(isIdle = true, playWhenReady = false, isResolving = false))
    }
}
