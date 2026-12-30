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
import kotlin.math.pow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Shared normalized player collapse progress (`p` in `[0f, 1f]`) exposed via CompositionLocal
 * so [com.selecttube.app.ui.common.FloatingDock] can slide vertically in sync across `p = 0.42f..1f`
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
    val MiniPlayerHeight: Dp = 66.dp
    val MiniPlayerCornerRadius: Dp = 14.dp
    val MiniPlayerHorizontalMargin: Dp = 12.dp
    val MiniPlayerGapAboveNav: Dp = 10.dp
    val MiniVideoWidth: Dp = 96.dp
    val MiniVideoHeight: Dp = 54.dp
    val MiniVideoCornerRadius: Dp = 8.dp
    val MiniVideoInset: Dp = 6.dp // (66dp - 54dp) / 2 = 6dp vertically centered, 6dp start margin
    val BottomNavSlideOffset: Dp = 90.dp
    val FlingVelocityThresholdDp: Dp = 800.dp

    /** Continuous deceleration exponent (`q = 1 - (1 - p)^1.45`) for kink-free monotonic video shrink. */
    const val ContinuousShrinkExponent: Float = 1.45f
    val DetailsDetachTravel: Dp = 36.dp
    val MiniControlsGapFromVideo: Dp = 10.dp
}

/**
 * Continuous, zero-void Liquid Glass morph choreography metrics driven by a single normalized
 * collapse progress fraction [collapseProgress] (`p` in `[0f, 1f]`, where `0f` = expanded, `1f` = docked).
 *
 * Every frozen intermediate scroll position `p` maintains:
 * 1. Continuous monotonic 16:9 video scaling (`q = 1 - (1 - p)^1.45`) with zero mid-transition kink.
 * 2. Zero dead void: [capsuleHeight] hugs `videoHeight + 2 * videoInset` throughout the drag, and
 *    [videoTopOffset] absorbs `statusBarHeight` in lockstep with details detaching (`p = 0..0.16`)
 *    so the video is always vertically centered with zero bottom clipping.
 * 3. Concentric corner radii: `videoCornerRadius = (containerCornerRadius - videoInset).coerceAtLeast(0.dp)`.
 * 4. Width-aware progressive capsule controls: play/close fade in first, then title/channel once room opens.
 */
@Immutable
data class PlayerTransitionMetrics(
    /** Normalized collapse progress `p`: `0f` = expanded Main Player, `1f` = docked Mini-Player. */
    val collapseProgress: Float,
    /** Inverse (`1f - p`) kept for convenience with existing callers. */
    val expandFraction: Float,
    /** Outer sheet horizontal margin: `0.dp -> 12.dp` smoothly across `p = 0f..0.24f`. */
    val horizontalInset: Dp,
    /** Outer sheet bottom margin: `0.dp -> dockedBottomMargin`. */
    val bottomMargin: Dp,
    /**
     * Outer sheet height. Collapses cleanly from `screenHeight` into [capsuleHeight] over `p = 0f..0.16f`
     * (in lockstep with [detailsAlpha]) so there is zero dead black void at every intermediate position.
     */
    val sheetHeight: Dp,
    /** Exact zero-void Liquid Glass capsule height (`videoHeight + 2 * videoTopPadding`) at any `p`. */
    val capsuleHeight: Dp,
    /** Outer sheet corner radius: `0.dp -> 14.dp` smoothly across `p = 0f..0.22f`. */
    val containerCornerRadius: Dp,
    /** Single persistent 16:9 video container bounds: `(screenWidth x 16:9) -> (96.dp x 54.dp)`. */
    val videoWidth: Dp,
    val videoHeight: Dp,
    /** Concentric inner video corner radius: `max(0.dp, containerCornerRadius - videoInset)` (`0.dp -> 8.dp`). */
    val videoCornerRadius: Dp,
    /** Video start & top inset inside the capsule: `0.dp -> 6.dp` smoothly across `p = 0f..0.22f`. */
    val videoStartPadding: Dp,
    val videoTopPadding: Dp,
    /**
     * Actual Y-offset of the video container inside the morphing sheet:
     * transitions from `statusBarHeight` (`p = 0`) to `videoTopPadding` (`p >= 0.16`)
     * in lockstep with [sheetHeight] collapsing to [capsuleHeight], preventing bottom clipping.
     */
    val videoTopOffset: Dp,
    /** On-video overlay controls fade immediately across `p = 0f..0.08f`. */
    val overlayControlsAlpha: Float,
    val isOverlayControlsInteractive: Boolean,
    /** Expanded portrait details below video fade cleanly across `p = 0f..0.16f`. */
    val detailsAlpha: Float,
    val isDetailsVisible: Boolean,
    /** Downward detach translation (`0.dp -> 36.dp`) for the details sheet as it releases from the capsule. */
    val detailsDetachOffsetY: Dp,
    /** Width-aware progressive alpha for capsule play/pause & close buttons (`availW: 92dp -> 132dp`). */
    val actionButtonsAlpha: Float,
    /** Width-aware progressive alpha for capsule title/channel stack (`availW: 168dp -> 212dp`). */
    val titleColumnAlpha: Float,
    /** Aggregate mini-player controls alpha (tracks [actionButtonsAlpha] for backwards compatibility). */
    val miniControlsAlpha: Float,
    val isMiniControlsVisible: Boolean,
    /** Subtle horizontal settle slide (`8.dp -> 0.dp`) as capsule controls enter. */
    val miniControlsSlideX: Dp,
    /** Dynamic start padding (`videoStartPadding + videoWidth + 10.dp`) so controls stay flush with the shrinking video. */
    val miniControlsStartPadding: Dp,
    /** Liquid Glass shell + specular rim + top caustic alpha (`0f -> 1f` across `p = 0.04f..0.26f`). */
    val glassChromeAlpha: Float,
    /** Black dim scrim behind the player sheet over the Home Feed: `0.85f -> 0f`. */
    val backdropScrimAlpha: Float,
    /** Pass touches through to Home Feed once `p > 0.85f`. */
    val interceptsBackdropTouch: Boolean,
    /** Luminous 2dp bottom progress hairline on the morphing capsule (`0f -> 1f` across `p = 0.10f..0.30f`). */
    val miniProgressAlpha: Float,
    /** Floating Bottom Navigation pill vertical translation (`+90.dp -> 0.dp` across `p = 0.42f..1f`). */
    val bottomNavTranslationY: Dp,
)

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Computes continuous, zero-void Liquid Glass morph metrics from a single normalized
 * collapse progress `p` (`0f` = expanded Main Player, `1f` = docked Mini-Player).
 */
fun computePlayerTransitionMetrics(
    collapseProgress: Float,
    screenWidth: Dp,
    screenHeight: Dp = 800.dp,
    expandedVideoHeight: Dp = screenWidth * (9f / 16f),
    dockedBottomMargin: Dp = 88.dp,
    statusBarHeight: Dp = 0.dp,
): PlayerTransitionMetrics {
    val p = collapseProgress.coerceIn(0f, 1f)

    // 1. Single continuous monotonic curve (zero mid-transition kink)
    val q = 1f - (1f - p).pow(PlayerMorphConstants.ContinuousShrinkExponent)

    // 2. Continuous 16:9 video geometry (screenWidth -> 96dp, expandedVideoHeight -> 54dp)
    val videoWidth = lerp(screenWidth, PlayerMorphConstants.MiniVideoWidth, q)
    val videoHeight = lerp(expandedVideoHeight, PlayerMorphConstants.MiniVideoHeight, q)

    // 3. Concentric outer/inner framing geometry (R_out - inset = R_in at every p)
    val frameCurve = smoothstep(0f, 0.22f, p)
    val horizontalInset = lerp(0.dp, PlayerMorphConstants.MiniPlayerHorizontalMargin, smoothstep(0f, 0.24f, p))
    val videoInset = lerp(0.dp, PlayerMorphConstants.MiniVideoInset, frameCurve)
    val containerCornerRadius = lerp(0.dp, PlayerMorphConstants.MiniPlayerCornerRadius, frameCurve)
    val videoCornerRadius = (containerCornerRadius - videoInset).coerceAtLeast(0.dp)

    // 4. Zero-void capsule height hugging the video at every intermediate position
    //    and absorbing statusBarHeight over p = 0..0.16 so videoTopOffset == videoInset for all p >= 0.16
    val capsuleHeight = videoHeight + videoInset * 2
    val detailsDetachCurve = smoothstep(0f, 0.16f, p)
    val sheetHeight = if (p <= 0.001f) {
        screenHeight
    } else {
        lerp(screenHeight, capsuleHeight, detailsDetachCurve)
    }
    val videoTopOffset = lerp(statusBarHeight, videoInset, detailsDetachCurve)

    // 5. Detaching expanded details & immediate on-video controls fade
    val overlayControlsAlpha = (1f - p / 0.08f).coerceIn(0f, 1f)
    val detailsAlpha = (1f - detailsDetachCurve).coerceIn(0f, 1f)
    val detailsDetachOffsetY = lerp(0.dp, PlayerMorphConstants.DetailsDetachTravel, detailsDetachCurve)

    // 6. Width-aware progressive capsule controls (accounts for two 48dp IconButtons = 96dp)
    val capsuleWidth = (screenWidth - horizontalInset * 2)
        .coerceAtLeast(PlayerMorphConstants.MiniVideoWidth + PlayerMorphConstants.MiniVideoInset * 2)
    val availableRightWidthDp = (capsuleWidth - videoWidth - videoInset * 2).value.coerceAtLeast(0f)
    val actionButtonsAlpha = smoothstep(92f, 132f, availableRightWidthDp)
    val titleColumnAlpha = smoothstep(168f, 212f, availableRightWidthDp)
    val miniControlsStartPadding = videoInset + videoWidth + PlayerMorphConstants.MiniControlsGapFromVideo

    // 7. Liquid Glass shell & luminous hairline alive across every intermediate stage
    val glassChromeAlpha = smoothstep(0.04f, 0.26f, p)
    val miniProgressAlpha = smoothstep(0.10f, 0.30f, p)

    // 8. FloatingDock slide-in
    val navSlideFraction = smoothstep(0.42f, 1f, p)

    return PlayerTransitionMetrics(
        collapseProgress = p,
        expandFraction = 1f - p,
        horizontalInset = horizontalInset,
        bottomMargin = lerp(0.dp, dockedBottomMargin, p),
        sheetHeight = sheetHeight,
        capsuleHeight = capsuleHeight,
        containerCornerRadius = containerCornerRadius,
        videoWidth = videoWidth,
        videoHeight = videoHeight,
        videoCornerRadius = videoCornerRadius,
        videoStartPadding = videoInset,
        videoTopPadding = videoInset,
        videoTopOffset = videoTopOffset,
        overlayControlsAlpha = overlayControlsAlpha,
        isOverlayControlsInteractive = p < 0.08f,
        detailsAlpha = detailsAlpha,
        isDetailsVisible = p < 0.18f,
        detailsDetachOffsetY = detailsDetachOffsetY,
        actionButtonsAlpha = actionButtonsAlpha,
        titleColumnAlpha = titleColumnAlpha,
        miniControlsAlpha = actionButtonsAlpha,
        isMiniControlsVisible = actionButtonsAlpha > 0.01f,
        miniControlsSlideX = lerp(8.dp, 0.dp, actionButtonsAlpha),
        miniControlsStartPadding = miniControlsStartPadding,
        glassChromeAlpha = glassChromeAlpha,
        backdropScrimAlpha = ((1f - p) * 0.85f).coerceIn(0f, 0.85f),
        interceptsBackdropTouch = p <= 0.85f,
        miniProgressAlpha = miniProgressAlpha,
        bottomNavTranslationY = lerp(PlayerMorphConstants.BottomNavSlideOffset, 0.dp, navSlideFraction),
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
    collapseProgress = 1f - expandFraction.coerceIn(0f, 1f),
    screenWidth = screenWidth,
    expandedVideoHeight = expandedVideoHeight,
)

/**
 * Velocity-aware, interruptible spring controller for the single normalized collapse
 * progress `p` (`0f` = expanded, `1f` = docked Mini-Player).
 *
 * Uses critically-damped hardware spring physics (`stiffness = 380f`, `dampingRatio = DampingRatioNoBouncy`).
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
            velocityYPxPerSec > flingThresholdPxPerSec -> PlayerSheetAnchor.COLLAPSED
            velocityYPxPerSec < -flingThresholdPxPerSec -> PlayerSheetAnchor.EXPANDED
            animatable.value > 0.35f -> PlayerSheetAnchor.COLLAPSED
            else -> PlayerSheetAnchor.EXPANDED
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
                targetValue = targetP,
                initialVelocity = initialVelocity,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 380f,
                ),
            )
        }
    }

    fun snapTo(anchor: PlayerSheetAnchor) {
        val targetP = if (anchor == PlayerSheetAnchor.EXPANDED) 0f else 1f
        scope.launch {
            animatable.snapTo(targetP)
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
            scope = scope,
        )
    }
}

@Composable
fun rememberPlayerSheetController(
    initialAnchor: PlayerSheetAnchor,
): PlayerSheetController {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        PlayerSheetController(initialAnchor = initialAnchor, scope = scope)
    }
}
