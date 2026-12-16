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
}
