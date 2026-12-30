package com.selecttube.app.player

import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.player.PlayerMorphConstants
import com.selecttube.app.ui.player.computePlayerTransitionMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTransitionPhysicsTest {

    private val screenWidth = 390.dp
    private val screenHeight = 844.dp
    private val statusBarHeight = 44.dp

    @Test
    fun expandedAndDockedEndpointsMatchExactGeometry() {
        val expanded = computePlayerTransitionMetrics(
            collapseProgress = 0f,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            statusBarHeight = statusBarHeight,
        )
        assertEquals(screenWidth.value, expanded.videoWidth.value, 0.01f)
        assertEquals(screenWidth.value * (9f / 16f), expanded.videoHeight.value, 0.01f)
        assertEquals(screenHeight.value, expanded.sheetHeight.value, 0.01f)
        assertEquals(statusBarHeight.value, expanded.videoTopOffset.value, 0.01f)
        assertEquals(0f, expanded.containerCornerRadius.value, 0.01f)
        assertEquals(0f, expanded.videoCornerRadius.value, 0.01f)
        assertEquals(1f, expanded.detailsAlpha, 0.001f)
        assertEquals(0f, expanded.actionButtonsAlpha, 0.001f)
        assertEquals(0f, expanded.titleColumnAlpha, 0.001f)

        val docked = computePlayerTransitionMetrics(
            collapseProgress = 1f,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            statusBarHeight = statusBarHeight,
        )
        assertEquals(PlayerMorphConstants.MiniVideoWidth.value, docked.videoWidth.value, 0.01f)
        assertEquals(PlayerMorphConstants.MiniVideoHeight.value, docked.videoHeight.value, 0.01f)
        assertEquals(PlayerMorphConstants.MiniPlayerHeight.value, docked.capsuleHeight.value, 0.01f)
        assertEquals(PlayerMorphConstants.MiniPlayerHeight.value, docked.sheetHeight.value, 0.01f)
        assertEquals(PlayerMorphConstants.MiniVideoInset.value, docked.videoTopOffset.value, 0.01f)
        assertEquals(PlayerMorphConstants.MiniPlayerCornerRadius.value, docked.containerCornerRadius.value, 0.01f)
        assertEquals(PlayerMorphConstants.MiniVideoCornerRadius.value, docked.videoCornerRadius.value, 0.01f)
        assertEquals(0f, docked.detailsAlpha, 0.001f)
        assertEquals(1f, docked.actionButtonsAlpha, 0.001f)
        assertEquals(1f, docked.titleColumnAlpha, 0.001f)
        assertEquals(1f, docked.glassChromeAlpha, 0.001f)
    }

    @Test
    fun videoShrinksContinuouslyAndMonotonicallyWithNoKink() {
        var prevWidth = Float.MAX_VALUE
        var prevHeight = Float.MAX_VALUE
        for (step in 0..100) {
            val p = step / 100f
            val m = computePlayerTransitionMetrics(
                collapseProgress = p,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                statusBarHeight = statusBarHeight,
            )
            assertTrue("videoWidth must strictly decrease at p=$p", m.videoWidth.value < prevWidth)
            assertTrue("videoHeight must strictly decrease at p=$p", m.videoHeight.value < prevHeight)
            val aspectRatio = m.videoWidth.value / m.videoHeight.value
            assertEquals("16:9 aspect ratio must hold at p=$p", 16f / 9f, aspectRatio, 0.01f)
            prevWidth = m.videoWidth.value
            prevHeight = m.videoHeight.value
        }
    }

    @Test
    fun concentricCornerRadiusZeroVoidAndNoBottomClippingHoldAtEveryStage() {
        for (step in 0..100) {
            val p = step / 100f
            val m = computePlayerTransitionMetrics(
                collapseProgress = p,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                statusBarHeight = statusBarHeight,
            )
            val expectedInnerRadius = (m.containerCornerRadius.value - m.videoTopPadding.value).coerceAtLeast(0f)
            assertEquals(
                "Concentric radius law R_in = max(0, R_out - inset) must hold at p=$p",
                expectedInnerRadius,
                m.videoCornerRadius.value,
                0.01f,
            )

            val expectedCapsuleHeight = m.videoHeight.value + m.videoTopPadding.value * 2f
            assertEquals(
                "Zero-void capsuleHeight must hug video + 2*inset at p=$p",
                expectedCapsuleHeight,
                m.capsuleHeight.value,
                0.01f,
            )

            val videoBottom = m.videoTopOffset.value + m.videoHeight.value
            assertTrue(
                "Video must never overflow bottom of sheet at p=$p (bottom=$videoBottom, sheet=${m.sheetHeight.value})",
                videoBottom <= m.sheetHeight.value + 0.01f,
            )

            if (p >= 0.16f) {
                assertEquals(
                    "sheetHeight must equal zero-void capsuleHeight once details detach (p=$p)",
                    m.capsuleHeight.value,
                    m.sheetHeight.value,
                    0.01f,
                )
                assertEquals(
                    "videoTopOffset must equal videoTopPadding once capsule forms so video is vertically centered (p=$p)",
                    m.videoTopPadding.value,
                    m.videoTopOffset.value,
                    0.01f,
                )
            }
        }
    }

    @Test
    fun progressiveControlsRevealButtonsBeforeTitleAndReachFullAlphaOnCompactPhones() {
        var sawButtonsBeforeTitle = false
        for (step in 0..100) {
            val p = step / 100f
            val m = computePlayerTransitionMetrics(
                collapseProgress = p,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                statusBarHeight = statusBarHeight,
            )
            assertTrue(
                "Action buttons must never lag behind title column at p=$p",
                m.actionButtonsAlpha >= m.titleColumnAlpha - 0.001f,
            )
            if (m.actionButtonsAlpha > 0.2f && m.titleColumnAlpha < 0.05f) {
                sawButtonsBeforeTitle = true
            }
        }
        assertTrue("Play/close buttons should appear cleanly before title/channel", sawButtonsBeforeTitle)

        val compactDocked = computePlayerTransitionMetrics(
            collapseProgress = 1f,
            screenWidth = 360.dp,
            screenHeight = 780.dp,
            statusBarHeight = statusBarHeight,
        )
        assertEquals(1f, compactDocked.actionButtonsAlpha, 0.001f)
        assertEquals(1f, compactDocked.titleColumnAlpha, 0.001f)
    }
}
