package com.selecttube.app.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Shared normalized player collapse progress (`p` in `[0f, 1f]`) exposed via CompositionLocal
 * so [com.selecttube.app.ui.common.FloatingDock] can slide vertically in sync across `p = 0.45f..1f`
 * inside `Modifier.graphicsLayer` with zero recompositions per drag frame.
 *
 * - `p = 0f`: Main Player fully expanded (Bottom Nav slid off-screen at `+90.dp`).
 * - `p = 1f`: Mini-Player docked (or no video playing) (Bottom Nav resting at `0.dp`).
 */
val LocalPlayerCollapseProgress = compositionLocalOf { mutableFloatStateOf(1f) }

enum class PlayerSheetAnchor {
    EXPANDED,
    COLLAPSED,
}

object PlayerMorphConstants {
    val MiniPlayerHeight: Dp      = 66.dp
    val MiniPlayerCornerRadius: Dp = 14.dp
    val MiniPlayerHorizontalMargin: Dp = 12.dp
    val MiniPlayerGapAboveNav: Dp = 10.dp
    val MiniVideoWidth: Dp        = 96.dp
    val MiniVideoHeight: Dp       = 54.dp
    val MiniVideoCornerRadius: Dp = 8.dp
    val MiniVideoInset: Dp        = 6.dp // (66dp - 54dp) / 2 = 6dp vertically centered, 6dp start margin
    val BottomNavSlideOffset: Dp  = 90.dp
    val FlingVelocityThresholdDp: Dp = 800.dp
}

/**
 * Strict, non-overlapping choreography metrics driven by a single normalized collapse
 * progress fraction [collapseProgress] (`p` in `[0f, 1f]`, where `0f` = expanded, `1f` = docked).
 */
@Immutable
data class PlayerTransitionMetrics(
    /** Normalized collapse progress `p`: `0f` = expanded Main Player, `1f` = docked Mini-Player. */
    val collapseProgress: Float,
    /** Inverse (`1f - p`) kept for convenience with existing callers. */
    val expandFraction: Float,
    /** Outer sheet horizontal margin: `0.dp -> 12.dp`. */
    val horizontalInset: Dp,
    /** Outer sheet bottom margin: `0.dp -> bottomNavHeight + systemBottomInset + 10.dp`. */
    val bottomMargin: Dp,
    /** Outer sheet height: `screenHeight -> 66.dp`. */
    val sheetHeight: Dp,
    /** Outer sheet corner radius: `0.dp -> 14.dp`. */
    val containerCornerRadius: Dp,
    /** Single persistent video container bounds: `(screenWidth x 16:9) -> (96.dp x 54.dp)`. */
    val videoWidth: Dp,
    val videoHeight: Dp,
    /** Video container corner radius: `0.dp -> 8.dp`. */
    val videoCornerRadius: Dp,
    /** Video start & top inset inside the sheet: `0.dp -> 6.dp`. */
    val videoStartPadding: Dp,
    val videoTopPadding: Dp,
    /** On-video overlay controls fade immediately across `p = 0f..0.08f`. */
    val overlayControlsAlpha: Float,
    val isOverlayControlsInteractive: Boolean,
    /** Expanded portrait details below video fade strictly across `p = 0f..0.25f` (fixed full width). */
    val detailsAlpha: Float,
    val isDetailsVisible: Boolean,
    /** Collapsed mini-player controls fade strictly across `p = 0.72f..1f` (clean dead-zone `0.25..0.72`). */
    val miniControlsAlpha: Float,
    val isMiniControlsVisible: Boolean,
    /** Subtle horizontal slide-in for mini-player controls during `p = 0.72f..1f`. */
    val miniControlsSlideX: Dp,
    /** Matte/high-contrast border & shadow elevation alpha (`0f` expanded -> `1f` docked). */
    val glassChromeAlpha: Float,
    /** Black dim scrim behind the player sheet over the Home Feed: `0.85f -> 0f`. */
    val backdropScrimAlpha: Float,
    /** Pass touches through to Home Feed once `p > 0.85f`. */
    val interceptsBackdropTouch: Boolean,
    /** Bottom 2dp progress hairline on the docked capsule (`0f -> 1f` across `p = 0.72f..1f`). */
    val miniProgressAlpha: Float,
    /** Floating Bottom Navigation pill vertical translation (`+90.dp -> 0.dp` across `p = 0.45f..1f`). */
    val bottomNavTranslationY: Dp,
)

/**
 * Computes YouTube-grade 60fps shared-container morph metrics from a single normalized
 * collapse progress `p` (`0f` = expanded Main Player, `1f` = docked Mini-Player).
 */
fun computePlayerTransitionMetrics(
    collapseProgress: Float,
    screenWidth: Dp,
    screenHeight: Dp = 800.dp,
    expandedVideoHeight: Dp = screenWidth * (9f / 16f),
    dockedBottomMargin: Dp = 88.dp,
): PlayerTransitionMetrics {
    val p = collapseProgress.coerceIn(0f, 1f)

    // Strict non-overlapping alpha choreography:
    // 1. Video overlay controls: 0f -> 0.08f
    val overlayControlsAlpha = (1f - p / 0.08f).coerceIn(0f, 1f)
    // 2. Expanded portrait details: 0f -> 0.25f (dead-zone 0.25f..0.72f stays completely clean)
    val detailsAlpha = (1f - p / 0.25f).coerceIn(0f, 1f)
    // 3. Collapsed mini-player controls: 0.72f -> 1.0f
    val miniControlsAlpha = ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)
    // 4. Bottom Navigation pill slide-in: 0.45f -> 1.0f (+90dp -> 0dp)
    val navSlideFraction = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)

    return PlayerTransitionMetrics(
        collapseProgress             = p,
        expandFraction               = 1f - p,
        horizontalInset              = lerp(0.dp, PlayerMorphConstants.MiniPlayerHorizontalMargin, p),
        bottomMargin                 = lerp(0.dp, dockedBottomMargin, p),
        sheetHeight                  = lerp(screenHeight, PlayerMorphConstants.MiniPlayerHeight, p),
        containerCornerRadius        = lerp(0.dp, PlayerMorphConstants.MiniPlayerCornerRadius, p),
        videoWidth                   = lerp(screenWidth, PlayerMorphConstants.MiniVideoWidth, p),
        videoHeight                  = lerp(expandedVideoHeight, PlayerMorphConstants.MiniVideoHeight, p),
        videoCornerRadius            = lerp(0.dp, PlayerMorphConstants.MiniVideoCornerRadius, p),
        videoStartPadding            = lerp(0.dp, PlayerMorphConstants.MiniVideoInset, p),
        videoTopPadding              = lerp(0.dp, PlayerMorphConstants.MiniVideoInset, p),
        overlayControlsAlpha         = overlayControlsAlpha,
        isOverlayControlsInteractive = p < 0.08f,
        detailsAlpha                 = detailsAlpha,
        isDetailsVisible             = p < 0.25f,
        miniControlsAlpha            = miniControlsAlpha,
        isMiniControlsVisible        = p > 0.72f,
        miniControlsSlideX           = lerp(10.dp, 0.dp, miniControlsAlpha),
        glassChromeAlpha             = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f),
        backdropScrimAlpha           = ((1f - p) * 0.85f).coerceIn(0f, 0.85f),
        interceptsBackdropTouch      = p <= 0.85f,
        miniProgressAlpha            = miniControlsAlpha,
        bottomNavTranslationY        = lerp(PlayerMorphConstants.BottomNavSlideOffset, 0.dp, navSlideFraction),
    )
}

/**
 * Backwards-compatible overload accepting `expandFraction` (`1f` = expanded, `0f` = docked).
 */
fun computePlayerTransitionMetrics(
    expandFraction: Float,
    screenWidth: Dp,
    expandedVideoHeight: Dp = screenWidth * (9f / 16f),
): PlayerTransitionMetrics = computePlayerTransitionMetrics(
    collapseProgress    = 1f - expandFraction.coerceIn(0f, 1f),
    screenWidth         = screenWidth,
    expandedVideoHeight = expandedVideoHeight,
)

/**
 * Velocity-aware, interruptible spring controller for the single normalized collapse
 * progress `p` (`0f` = expanded, `1f` = docked Mini-Player).
 *
 * Uses `spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)`.
 * Snaps to `1f` (COLLAPSED) when downward fling velocity exceeds `800.dp/s` or release `p > 0.35f`;
 * otherwise snaps cleanly back to `0f` (EXPANDED).
 */
@Stable
class PlayerSheetController(
    initialAnchor: PlayerSheetAnchor,
    private val scope: CoroutineScope,
) {
    private val animatable = Animatable(
        initialValue = if (initialAnchor == PlayerSheetAnchor.EXPANDED) 0f else 1f,
    )

    /** Single normalized collapse progress `p` in `[0f, 1f]` (`0f` = expanded, `1f` = docked). */
    val collapseProgress: Float
        get() = animatable.value

    /** Inverse (`1f - p`) kept for backwards compatibility. */
    val expandFraction: Float
        get() = 1f - animatable.value

    val isSettledCollapsed: Boolean
        get() = animatable.value >= 0.99f && !animatable.isRunning

    val isSettledExpanded: Boolean
        get() = animatable.value <= 0.01f && !animatable.isRunning

    /** Stops any in-flight spring so the user can catch the sheet mid-motion with zero jump. */
    fun stopAnimation() {
        scope.launch { animatable.stop() }
    }

    /**
     * Applies a 1:1 vertical drag delta in pixels, normalized against [travelDistancePx].
     * Downward drag (`deltaYPx > 0`) increases `p` toward `1f` (docked);
     * upward drag (`deltaYPx < 0`) decreases `p` toward `0f` (expanded).
     */
    fun dragBy(deltaYPx: Float, travelDistancePx: Float) {
        if (travelDistancePx <= 1f) return
        val deltaP = deltaYPx / travelDistancePx
        val next = (animatable.value + deltaP).coerceIn(0f, 1f)
        scope.launch {
            animatable.snapTo(next)
        }
    }

    /**
     * Settles to [PlayerSheetAnchor.COLLAPSED] (`p = 1f`) or [PlayerSheetAnchor.EXPANDED] (`p = 0f`)
     * using pointer release velocity (`velocityYPxPerSec`, positive = downward fling).
     *
     * Snaps to `1f` if downward fling velocity > `flingThresholdPxPerSec` (`800.dp/s`) or
     * release position `p > 0.35f` (unless flinging upward faster than `-flingThresholdPxPerSec`).
     */
    fun settle(
        velocityYPxPerSec: Float,
        travelDistancePx: Float,
        flingThresholdPxPerSec: Float = 2000f,
    ): PlayerSheetAnchor {
        val safeTravel = travelDistancePx.coerceAtLeast(1f)
        val target = when {
            velocityYPxPerSec > flingThresholdPxPerSec  -> PlayerSheetAnchor.COLLAPSED
            velocityYPxPerSec < -flingThresholdPxPerSec -> PlayerSheetAnchor.EXPANDED
            animatable.value > 0.35f                    -> PlayerSheetAnchor.COLLAPSED
            else                                        -> PlayerSheetAnchor.EXPANDED
        }
        val normalizedVelocity = (velocityYPxPerSec / safeTravel).coerceIn(-6f, 6f)
        animateTo(target, initialVelocity = normalizedVelocity)
        return target
    }

    fun animateTo(
        anchor: PlayerSheetAnchor,
        initialVelocity: Float = 0f,
    ) {
        val targetP = if (anchor == PlayerSheetAnchor.EXPANDED) 0f else 1f
        scope.launch {
            animatable.animateTo(
                targetValue     = targetP,
                initialVelocity = initialVelocity,
                animationSpec   = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness    = Spring.StiffnessMediumLow,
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
