package com.selecttube.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared spring physics for Select Tube.
 * Critically damped springs feel like machined hardware — fast, deliberate, zero wobble.
 */
object SelectTubeMotion {
    fun <T> snappySpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness    = Spring.StiffnessMedium,
    )

    fun <T> gentleSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness    = Spring.StiffnessMediumLow,
    )

    fun <T> tactileSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness    = Spring.StiffnessMedium,
    )

    const val DefaultPressedScale = 0.97f
    const val ImageCrossfadeMs    = 250
}

/**
 * Scales a composable down subtly while pressed using a hardware-like spring.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = SelectTubeMotion.DefaultPressedScale,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue   = if (isPressed) pressedScale else 1f,
        animationSpec = SelectTubeMotion.snappySpring(),
        label         = "pressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Tactile click target with spring press-down physics and no loud gray ripple flash.
 */
@Composable
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = SelectTubeMotion.DefaultPressedScale,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .pressScale(interactionSource = interactionSource, pressedScale = pressedScale)
        .clickable(
            interactionSource = interactionSource,
            indication        = null,
            enabled           = enabled,
            onClickLabel      = onClickLabel,
            role              = role,
            onClick           = onClick,
        )
}

/**
 * Crisp 0.5dp inner hairline border so dark thumbnails and floating surfaces
 * stay defined against dark backgrounds without heavy drop shadows.
 */
@Composable
fun Modifier.hairlineBorder(
    shape: Shape,
    color: Color = SelectTubeTheme.colors.hairline,
    width: Dp = SelectTubeSpacing.HairlineWidth,
): Modifier = this.border(width = width, color = color, shape = shape)

/**
 * Matte glass surface treatment for floating docks, mini-players, cards, and modal chrome.
 * Combines a translucent obsidian/parchment base, a subtle top-edge inner sheen,
 * and a directional specular rim border that catches light like frosted glass.
 */
@Composable
fun Modifier.matteGlass(
    shape: Shape,
    elevated: Boolean = false,
    borderWidth: Dp = 0.75.dp,
): Modifier {
    val colors = SelectTubeTheme.colors
    val baseFill = if (elevated) colors.glassSurfaceStrong else colors.glassSurface
    return this
        .clip(shape)
        .background(baseFill)
        .background(
            Brush.verticalGradient(
                0.0f to colors.glassInnerSheen,
                0.45f to Color.Transparent,
            ),
        )
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(
                0.0f to colors.glassSpecularTop,
                0.5f to colors.hairline,
                1.0f to colors.glassSpecularBottom,
            ),
            shape = shape,
        )
}

/**
 * Compact liquid-glass pill treatment for video overlays, duration pills, and floating HUD badges.
 * Slightly darker obsidian backing so text stays 100% legible over bright video frames.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    borderWidth: Dp = 0.75.dp,
): Modifier = this
    .clip(shape)
    .background(Color(0xB809090B))
    .background(
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.14f),
            0.55f to Color.Transparent,
        ),
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.28f),
            0.5f to Color.White.copy(alpha = 0.09f),
            1.0f to Color.White.copy(alpha = 0.04f),
        ),
        shape = shape,
    )
