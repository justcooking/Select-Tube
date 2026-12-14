package com.selecttube.app.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class PlayerSheetAnchor {
    COLLAPSED,
    EXPANDED,
}

/**
 * Staged, non-linear visual interpolation metrics for morphing the full portrait player
 * smoothly into the floating [IndustrialMiniPlayerCapsule] (and back).
 *
 * Uses `12.dp` horizontal inset when collapsed to align cleanly with `FloatingDock`.
 */
@Immutable
data class PlayerTransitionMetrics(
    val expandFraction: Float,
    val horizontalInset: Dp,
    val containerCornerRadius: Dp,
    val videoWidth: Dp,
    val videoHeight: Dp,
    val videoCornerRadius: Dp,
    val videoStartPadding: Dp,
    val videoTopPadding: Dp,
    val detailsAlpha: Float,
    val miniControlsAlpha: Float,
    val miniControlsSlideX: Dp,
    val glassChromeAlpha: Float,
    val backdropScrimAlpha: Float,
    val miniProgressAlpha: Float,
)

fun computePlayerTransitionMetrics(
    expandFraction: Float,
    screenWidth: Dp,
    expandedVideoHeight: Dp = screenWidth * (9f / 16f),
): PlayerTransitionMetrics {
    val p = expandFraction.coerceIn(0f, 1f)
    val geoP = 1f - (1f - p) * (1f - p) * 0.25f - (1f - p) * 0.75f
    val smoothP = geoP.coerceIn(0f, 1f)

    val detailsAlpha = ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)
    val miniControlsAlpha = ((0.34f - p) / 0.34f).coerceIn(0f, 1f)
    val glassChromeAlpha = ((0.45f - p) / 0.45f).coerceIn(0f, 1f)
    val miniProgressAlpha = ((0.25f - p) / 0.25f).coerceIn(0f, 1f)

    return PlayerTransitionMetrics(
        expandFraction        = p,
        horizontalInset       = lerp(12.dp, 0.dp, smoothP),
        containerCornerRadius = lerp(18.dp, 0.dp, smoothP),
        videoWidth            = lerp(84.dp, screenWidth, smoothP),
        videoHeight           = lerp(48.dp, expandedVideoHeight, smoothP),
        videoCornerRadius     = lerp(8.dp, 0.dp, smoothP),
        videoStartPadding     = lerp(8.dp, 0.dp, smoothP),
        videoTopPadding       = lerp(6.dp, 0.dp, smoothP),
        detailsAlpha          = detailsAlpha,
        miniControlsAlpha     = miniControlsAlpha,
        miniControlsSlideX    = lerp(0.dp, 12.dp, (1f - miniControlsAlpha)),
        glassChromeAlpha      = glassChromeAlpha,
        backdropScrimAlpha    = (p * 0.88f).coerceIn(0f, 0.88f),
        miniProgressAlpha     = miniProgressAlpha,
    )
}

@Stable
class PlayerSheetController(
    initialAnchor: PlayerSheetAnchor,
    private val scope: CoroutineScope,
) {
    private val animatable = Animatable(
        initialValue = if (initialAnchor == PlayerSheetAnchor.EXPANDED) 1f else 0f,
    )

    val expandFraction: Float
        get() = animatable.value

    val isSettledCollapsed: Boolean
        get() = animatable.value <= 0.01f && !animatable.isRunning

    val isSettledExpanded: Boolean
        get() = animatable.value >= 0.99f && !animatable.isRunning

    fun dragBy(deltaYPx: Float, travelDistancePx: Float) {
        if (travelDistancePx <= 1f) return
        val deltaFraction = -deltaYPx / travelDistancePx
        val next = (animatable.value + deltaFraction).coerceIn(0f, 1f)
        scope.launch {
            animatable.snapTo(next)
        }
    }

    fun settle(
        velocityYPxPerSec: Float,
        travelDistancePx: Float,
        flingThresholdPxPerSec: Float = 900f,
    ): PlayerSheetAnchor {
        val safeTravel = travelDistancePx.coerceAtLeast(1f)
        val target = when {
            velocityYPxPerSec >= flingThresholdPxPerSec  -> PlayerSheetAnchor.COLLAPSED
            velocityYPxPerSec <= -flingThresholdPxPerSec -> PlayerSheetAnchor.EXPANDED
            animatable.value >= 0.45f                    -> PlayerSheetAnchor.EXPANDED
            else                                         -> PlayerSheetAnchor.COLLAPSED
        }
        val normalizedVelocity = (-velocityYPxPerSec / safeTravel).coerceIn(-6f, 6f)
        animateTo(target, initialVelocity = normalizedVelocity)
        return target
    }

    fun animateTo(
        anchor: PlayerSheetAnchor,
        initialVelocity: Float = 0f,
    ) {
        val targetValue = if (anchor == PlayerSheetAnchor.EXPANDED) 1f else 0f
        scope.launch {
            animatable.animateTo(
                targetValue     = targetValue,
                initialVelocity = initialVelocity,
                animationSpec   = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness    = 420f,
                ),
            )
        }
    }
}

@Composable
fun rememberPlayerSheetController(
    initialExpanded: Boolean = true,
): PlayerSheetController {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        PlayerSheetController(
            initialAnchor = if (initialExpanded) PlayerSheetAnchor.EXPANDED else PlayerSheetAnchor.COLLAPSED,
            scope         = scope,
        )
    }
}
