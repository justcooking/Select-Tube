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
 * smoothly into the floating matte-glass [IndustrialMiniPlayerCapsule] (and back).
 *
 * Driven by a single continuous [expandFraction] in `0f..1f` (`0f` = collapsed capsule,
 * `1f` = expanded full player) so the live `PlayerView` never recreates or snaps.
 */
@Immutable
data class PlayerTransitionMetrics(
    /** `0f` = collapsed floating capsule, `1f` = expanded full player. */
    val expandFraction: Float,
    /** Outer horizontal inset: `16.dp` floating capsule -> `0.dp` edge-to-edge full player. */
    val horizontalInset: Dp,
    /** Outer corner radius: `18.dp` floating capsule -> `0.dp` full player. */
    val containerCornerRadius: Dp,
    /** Video viewport width: `84.dp` capsule slot -> full screen width. */
    val videoWidth: Dp,
    /** Video viewport height: `48.dp` capsule slot -> 16:9 expanded player height. */
    val videoHeight: Dp,
    /** Video thumbnail inner corner radius: `8.dp` -> `0.dp`. */
    val videoCornerRadius: Dp,
    /** Video start/top padding inside the capsule: `8.dp`/`6.dp` -> `0.dp`. */
    val videoStartPadding: Dp,
    val videoTopPadding: Dp,
    /** Portrait details (title, actions, queue) fade out early (`0.60..1.0`) before the video shrinks. */
    val detailsAlpha: Float,
    /** Mini-player title + controls fade in cleanly during the final `35%` of collapse (`0.0..0.35`). */
    val miniControlsAlpha: Float,
    /** Subtle horizontal slide-in (`10.dp -> 0.dp`) for mini-player controls as it docks. */
    val miniControlsSlideX: Dp,
    /** Matte-glass specular rim & shadow intensity (`1f` when floating capsule, `0f` when full screen). */
    val glassChromeAlpha: Float,
    /** Background scrim behind the expanding player sheet. */
    val backdropScrimAlpha: Float,
    /** Bottom 2dp progress hairline on the floating capsule (`1f` collapsed -> `0f` expanded). */
    val miniProgressAlpha: Float,
)

/**
 * Computes YouTube-grade staged transition values for [expandFraction] (`0f..1f`).
 */
fun computePlayerTransitionMetrics(
    expandFraction: Float,
    screenWidth: Dp,
    expandedVideoHeight: Dp = screenWidth * (9f / 16f),
): PlayerTransitionMetrics {
    val p = expandFraction.coerceIn(0f, 1f)
    // Slight ease-out curve on geometry makes the final settle into the floating capsule feel weightless
    val geoP = 1f - (1f - p) * (1f - p) * 0.25f - (1f - p) * 0.75f
    val smoothP = geoP.coerceIn(0f, 1f)

    val detailsAlpha = ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)
    val miniControlsAlpha = ((0.34f - p) / 0.34f).coerceIn(0f, 1f)
    val glassChromeAlpha = ((0.45f - p) / 0.45f).coerceIn(0f, 1f)
    val miniProgressAlpha = ((0.25f - p) / 0.25f).coerceIn(0f, 1f)

    return PlayerTransitionMetrics(
        expandFraction        = p,
        horizontalInset       = lerp(16.dp, 0.dp, smoothP),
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

/**
 * Velocity-aware, interruptible spring controller for dragging the player smoothly
 * between [PlayerSheetAnchor.EXPANDED] (`1f`) and [PlayerSheetAnchor.COLLAPSED] (`0f`).
 *
 * Carrying the user's real finger fling velocity into Compose's critically damped spring
 * eliminates the jarring velocity reset that makes manual `Animatable` sheets feel stiff.
 */
@Stable
class PlayerSheetController(
    initialAnchor: PlayerSheetAnchor,
    private val scope: CoroutineScope,
) {
    private val animatable = Animatable(
        initialValue = if (initialAnchor == PlayerSheetAnchor.EXPANDED) 1f else 0f,
    )

    /** Current continuous expansion progress (`0f` = collapsed capsule, `1f` = expanded). */
    val expandFraction: Float
        get() = animatable.value

    val isSettledCollapsed: Boolean
        get() = animatable.value <= 0.01f && !animatable.isRunning

    val isSettledExpanded: Boolean
        get() = animatable.value >= 0.99f && !animatable.isRunning

    /**
     * Applies a 1:1 vertical drag delta in pixels, normalized against [travelDistancePx].
     * Downward drag (`deltaY > 0`) decreases [expandFraction] toward `0f` (collapsed);
     * upward drag (`deltaY < 0`) increases [expandFraction] toward `1f` (expanded).
     */
    fun dragBy(deltaYPx: Float, travelDistancePx: Float) {
        if (travelDistancePx <= 1f) return
        val deltaFraction = -deltaYPx / travelDistancePx
        val next = (animatable.value + deltaFraction).coerceIn(0f, 1f)
        scope.launch {
            animatable.snapTo(next)
        }
    }

    /**
     * Settles to [PlayerSheetAnchor.EXPANDED] or [PlayerSheetAnchor.COLLAPSED] using
     * the pointer's release velocity (`velocityYPxPerSec`, positive = downward fling).
     * Returns the chosen target anchor so the caller can sync ViewModel state & haptics.
     */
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
