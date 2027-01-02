package com.selecttube.app.player

import android.content.pm.ActivityInfo
import android.view.OrientationEventListener
import com.selecttube.app.ui.player.DeviceAngleZone
import com.selecttube.app.ui.player.OrientationLockState
import com.selecttube.app.ui.player.classifyDeviceAngle
import com.selecttube.app.ui.player.resolveSensorOrientationDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerOrientationControllerTest {

    @Test
    fun `classifyDeviceAngle maps portrait, landscape, and neutral ranges`() {
        assertEquals(DeviceAngleZone.PORTRAIT, classifyDeviceAngle(0))
        assertEquals(DeviceAngleZone.PORTRAIT, classifyDeviceAngle(45))
        assertEquals(DeviceAngleZone.PORTRAIT, classifyDeviceAngle(315))
        assertEquals(DeviceAngleZone.PORTRAIT, classifyDeviceAngle(359))

        assertEquals(DeviceAngleZone.LANDSCAPE, classifyDeviceAngle(90))
        assertEquals(DeviceAngleZone.LANDSCAPE, classifyDeviceAngle(60))
        assertEquals(DeviceAngleZone.LANDSCAPE, classifyDeviceAngle(270))
        assertEquals(DeviceAngleZone.LANDSCAPE, classifyDeviceAngle(300))

        assertEquals(DeviceAngleZone.NEUTRAL, classifyDeviceAngle(50))
        assertEquals(DeviceAngleZone.NEUTRAL, classifyDeviceAngle(180))
        assertEquals(DeviceAngleZone.NEUTRAL, classifyDeviceAngle(OrientationEventListener.ORIENTATION_UNKNOWN))
    }

    @Test
    fun `natural auto-rotate does not hard-lock activity to landscape`() {
        val decision = resolveSensorOrientationDecision(
            currentLockState = OrientationLockState.NONE,
            angleZone = DeviceAngleZone.LANDSCAPE,
            autoRotateEnabled = true,
            isVerticalVideo = false,
        )

        assertEquals(OrientationLockState.NONE, decision.nextLockState)
        assertNull(decision.requestedOrientation)
        assertFalse(decision.clearManualFullscreenFlag)
    }

    @Test
    fun `manual landscape lock releases to UNSPECIFIED once phone is physically rotated horizontal`() {
        val decision = resolveSensorOrientationDecision(
            currentLockState = OrientationLockState.MANUAL_LANDSCAPE,
            angleZone = DeviceAngleZone.LANDSCAPE,
            autoRotateEnabled = true,
            isVerticalVideo = false,
        )

        assertEquals(OrientationLockState.NONE, decision.nextLockState)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, decision.requestedOrientation)
        assertTrue(decision.clearManualFullscreenFlag)
    }

    @Test
    fun `manual landscape lock stays active while phone is still vertical`() {
        val decision = resolveSensorOrientationDecision(
            currentLockState = OrientationLockState.MANUAL_LANDSCAPE,
            angleZone = DeviceAngleZone.PORTRAIT,
            autoRotateEnabled = true,
            isVerticalVideo = false,
        )

        assertEquals(OrientationLockState.MANUAL_LANDSCAPE, decision.nextLockState)
        assertNull(decision.requestedOrientation)
        assertFalse(decision.clearManualFullscreenFlag)
    }

    @Test
    fun `manual portrait lock releases to UNSPECIFIED once phone returns upright`() {
        val decision = resolveSensorOrientationDecision(
            currentLockState = OrientationLockState.MANUAL_PORTRAIT,
            angleZone = DeviceAngleZone.PORTRAIT,
            autoRotateEnabled = true,
            isVerticalVideo = false,
        )

        assertEquals(OrientationLockState.NONE, decision.nextLockState)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, decision.requestedOrientation)
        assertFalse(decision.clearManualFullscreenFlag)
    }

    @Test
    fun `sensor updates are ignored when system auto-rotate is disabled`() {
        val decision = resolveSensorOrientationDecision(
            currentLockState = OrientationLockState.MANUAL_LANDSCAPE,
            angleZone = DeviceAngleZone.LANDSCAPE,
            autoRotateEnabled = false,
            isVerticalVideo = false,
        )

        assertEquals(OrientationLockState.MANUAL_LANDSCAPE, decision.nextLockState)
        assertNull(decision.requestedOrientation)
        assertFalse(decision.clearManualFullscreenFlag)
    }
}
