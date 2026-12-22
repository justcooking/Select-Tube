package com.selecttube.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.abs

/**
 * Shared Fluid Glide spring constants calibrated to match FloatingDock on 60/90/120/144Hz displays.
 */
object LiquidGlassPhysics {
    val FluidGlideSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 360f,
    )

    val ExpandSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 420f,
    )

    val PressSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 520f,
    )
}

/**
 * Calibrated optical glass tokens shared across FloatingDock, Segmented Tabs, Category Bar,
 * Mini-Player, and Player HUD pills.
 */
@Immutable
data class LiquidGlassPalette(
    val shellFallback: Color,
    val blurTint: Color,
    val shellTopSheen: Color,
    val shellBorderTop: Color,
    val shellBorderMid: Color,
    val shellBorderBottom: Color,
    val pillFillTop: Color,
    val pillFillBottom: Color,
    val pillRimTop: Color,
    val pillRimMid: Color,
    val pillRimBottom: Color,
    val pillSpecularLine: Color,
    val pillMotionGlow: Color,
)

@Composable
fun rememberLiquidGlassPalette(
    colors: SelectTubeExtendedColors = SelectTubeTheme.colors,
): LiquidGlassPalette {
    val isLight = colors.isLight
    val isOled = !isLight && colors.surface0 == Color.Black
    return remember(isLight, isOled) {
        if (isLight) {
            LiquidGlassPalette(
                shellFallback = Color(0xDDF2EFE9),
                blurTint = Color(0xFFF4F1EB).copy(alpha = 0.62f),
                shellTopSheen = Color.White.copy(alpha = 0.38f),
                shellBorderTop = Color.White.copy(alpha = 0.85f),
                shellBorderMid = Color.Black.copy(alpha = 0.06f),
                shellBorderBottom = Color.Black.copy(alpha = 0.10f),
                pillFillTop = Color.White.copy(alpha = 0.72f),
                pillFillBottom = Color.White.copy(alpha = 0.46f),
                pillRimTop = Color.White.copy(alpha = 0.92f),
                pillRimMid = Color.Black.copy(alpha = 0.06f),
                pillRimBottom = Color.Black.copy(alpha = 0.10f),
                pillSpecularLine = Color.White.copy(alpha = 0.95f),
                pillMotionGlow = Color.White.copy(alpha = 0.32f),
            )
        } else {
            LiquidGlassPalette(
                shellFallback = if (isOled) Color(0xCC0A0A0D) else Color(0xCC111114),
                blurTint = if (isOled) Color(0xFF0A0A0D).copy(alpha = 0.54f) else Color(0xFF141418).copy(alpha = 0.50f),
                shellTopSheen = Color.White.copy(alpha = 0.045f),
                shellBorderTop = Color.White.copy(alpha = 0.22f),
                shellBorderMid = Color.White.copy(alpha = 0.07f),
                shellBorderBottom = Color.White.copy(alpha = 0.03f),
                pillFillTop = Color.White.copy(alpha = 0.115f),
                pillFillBottom = Color.White.copy(alpha = 0.035f),
                pillRimTop = Color.White.copy(alpha = 0.28f),
                pillRimMid = Color.White.copy(alpha = 0.08f),
                pillRimBottom = Color.White.copy(alpha = 0.04f),
                pillSpecularLine = Color.White.copy(alpha = 0.48f),
                pillMotionGlow = Color.White.copy(alpha = 0.10f),
            )
        }
    }
}

/**
 * Outer optical glass container with optional Haze 1.7.2 live backdrop blur (Android 12+),
 * smoked-glass fallback on API <31 / previews, subtle top sheen, and directional specular rim.
 */
@Composable
fun Modifier.liquidGlassShell(
    shape: Shape,
    hazeState: HazeState? = null,
    blurRadius: Dp = 20.dp,
    elevation: Dp = 0.dp,
    borderWidth: Dp = 0.75.dp,
): Modifier {
    val colors = SelectTubeTheme.colors
    val palette = rememberLiquidGlassPalette(colors)
    val useLiveBlur = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val blurStyle = remember(colors.surface0, palette.blurTint, blurRadius) {
        HazeStyle(
            backgroundColor = colors.surface0,
            tint = HazeTint(palette.blurTint),
            blurRadius = blurRadius,
            noiseFactor = 0.03f,
        )
    }

    val shadowMod = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.40f),
            spotColor = Color.Black.copy(alpha = 0.50f),
        )
    } else {
        Modifier
    }

    val backdropMod = if (useLiveBlur && hazeState != null) {
        Modifier.hazeEffect(state = hazeState, style = blurStyle)
    } else {
        Modifier.background(palette.shellFallback)
    }

    return this
        .then(shadowMod)
        .clip(shape)
        .then(backdropMod)
        .background(
            Brush.verticalGradient(
                0.0f to palette.shellTopSheen,
                0.28f to Color.Transparent,
            ),
        )
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(
                0.0f to palette.shellBorderTop,
                0.5f to palette.shellBorderMid,
                1.0f to palette.shellBorderBottom,
            ),
            shape = shape,
        )
}

/**
 * Dark-calibrated Liquid Glass pill for live video overlays (top HUD pills, 2× speed pill,
 * seek feedback, brightness/volume edge meters).
 *
 * Intentionally avoids Haze live capture over `TextureView` so 60/120/144Hz video playback
 * stays completely stutter-free with zero surface-capture artifacts while retaining the exact
 * smoked-obsidian lens fill, inner top sheen, directional specular rim, and razor-thin caustic glint.
 */
@Composable
fun Modifier.liquidGlassVideoPill(
    shape: Shape,
    containerColor: Color = Color(0xA609090C),
    borderWidth: Dp = 0.75.dp,
    showTopCaustic: Boolean = true,
): Modifier = this
    .clip(shape)
    .background(containerColor)
    .background(
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.12f),
            0.42f to Color.Transparent,
        ),
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.30f),
            0.48f to Color.White.copy(alpha = 0.10f),
            1.0f to Color.White.copy(alpha = 0.04f),
        ),
        shape = shape,
    )
    .then(
        if (showTopCaustic) {
            Modifier.drawWithContent {
                drawContent()
                val insetX = (size.height * 0.35f).coerceAtMost(size.width * 0.28f)
                val lineStart = insetX
                val lineEnd = size.width - insetX
                if (lineEnd > lineStart + 6f) {
                    val lineY = 0.85.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.5f to Color.White.copy(alpha = 0.48f),
                            1.0f to Color.Transparent,
                            startX = lineStart,
                            endX = lineEnd,
                        ),
                        start = Offset(lineStart, lineY),
                        end = Offset(lineEnd, lineY),
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        } else {
            Modifier
        },
    )

/**
 * Morph-aware Liquid Glass shell for the unified PlayerSheet <-> MiniPlayer transition.
 *
 * - When `glassAlpha <= 0.005f` (expanded player): renders plain opaque `colors.surface0`
 *   with zero Haze GPU cost during video playback.
 * - As `glassAlpha` ramps `0f -> 1f` (docking into the 66dp capsule): smoothly dissolves
 *   from opaque `surface0` into calibrated Haze 1.7.2 live backdrop blur (matching FloatingDock),
 *   directional specular rim, elevation shadow, and a razor-thin top caustic light catch.
 */
@Composable
fun Modifier.liquidGlassMorphShell(
    shape: Shape,
    glassAlpha: Float,
    hazeState: HazeState? = null,
    blurRadius: Dp = 22.dp,
    maxElevation: Dp = 16.dp,
    borderWidth: Dp = 0.75.dp,
): Modifier {
    val colors = SelectTubeTheme.colors
    val clampedAlpha = glassAlpha.coerceIn(0f, 1f)

    if (clampedAlpha <= 0.005f) {
        return this
            .graphicsLayer {
                clip = true
                this.shape = shape
            }
            .background(colors.surface0)
    }

    val palette = rememberLiquidGlassPalette(colors)
    val useLiveBlur = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val blurStyle = remember(colors.surface0, palette.blurTint, blurRadius) {
        HazeStyle(
            backgroundColor = colors.surface0,
            tint = HazeTint(palette.blurTint),
            blurRadius = blurRadius,
            noiseFactor = 0.03f,
        )
    }

    val backdropMod = if (useLiveBlur && hazeState != null) {
        Modifier.hazeEffect(state = hazeState, style = blurStyle)
    } else {
        Modifier.background(palette.shellFallback)
    }

    val opaqueOverlayAlpha = (1f - clampedAlpha).coerceIn(0f, 1f)

    return this
        .shadow(
            elevation = (maxElevation.value * clampedAlpha).dp,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.45f * clampedAlpha),
            spotColor = Color.Black.copy(alpha = 0.55f * clampedAlpha),
        )
        .clip(shape)
        .then(backdropMod)
        .then(
            if (opaqueOverlayAlpha > 0.005f) {
                Modifier.background(colors.surface0.copy(alpha = opaqueOverlayAlpha))
            } else {
                Modifier
            },
        )
        .background(
            Brush.verticalGradient(
                0.0f to palette.shellTopSheen.copy(alpha = palette.shellTopSheen.alpha * clampedAlpha),
                0.30f to Color.Transparent,
            ),
        )
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(
                0.0f to palette.shellBorderTop.copy(alpha = palette.shellBorderTop.alpha * clampedAlpha),
                0.5f to palette.shellBorderMid.copy(alpha = palette.shellBorderMid.alpha * clampedAlpha),
                1.0f to palette.shellBorderBottom.copy(alpha = palette.shellBorderBottom.alpha * clampedAlpha),
            ),
            shape = shape,
        )
        .drawWithContent {
            drawContent()
            // Razor-thin top caustic light catch matching FloatingDock
            val insetX = 18.dp.toPx()
            val lineStart = insetX
            val lineEnd = size.width - insetX
            if (lineEnd > lineStart + 8f) {
                val lineY = 0.9.dp.toPx()
                val glintColor = palette.pillSpecularLine.copy(
                    alpha = palette.pillSpecularLine.alpha * 0.72f * clampedAlpha,
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.32f to glintColor,
                        0.68f to glintColor,
                        1.0f to Color.Transparent,
                        startX = lineStart,
                        endX = lineEnd,
                    ),
                    start = Offset(lineStart, lineY),
                    end = Offset(lineEnd, lineY),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
}

/**
 * Razor-thin 2dp liquid-glass bottom progress hairline for the docked Mini-Player capsule,
 * featuring a subtle luminous leading-edge specular tip in draw-phase Canvas.
 */
@Composable
fun LiquidGlassMiniProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    val colors = SelectTubeTheme.colors
    val clampedProgress = progress.coerceIn(0f, 1f)
    val trackColor = colors.hairline.copy(alpha = if (colors.isLight) 0.35f else 0.55f)
    val fillColor = colors.accent
    val tipGlowColor = if (colors.isLight) colors.accent else Color.White

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .graphicsLayer { this.alpha = alpha },
    ) {
        drawRect(color = trackColor)
        val fillWidth = size.width * clampedProgress
        if (fillWidth > 0.5f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to fillColor.copy(alpha = 0.78f),
                    0.85f to fillColor,
                    1.0f to tipGlowColor,
                    startX = 0f,
                    endX = fillWidth,
                ),
                size = Size(fillWidth, size.height),
            )
        }
    }
}

/**
 * Draw-phase inner liquid glass lens pill with velocity-coupled squash-and-stretch,
 * motion-reactive internal sheen, crisp directional specular rim, and razor-thin top caustic glint.
 */
fun DrawScope.drawLiquidGlassPill(
    left: Float,
    width: Float,
    velocityPxPerSec: Float,
    palette: LiquidGlassPalette,
    pressScale: Float = 1f,
    top: Float = 0f,
    height: Float = size.height,
    maxStretchX: Float = 0.14f,
    maxSquashY: Float = 0.06f,
    alpha: Float = 1f,
) {
    val clampedAlpha = alpha.coerceIn(0f, 1f)
    if (width <= 1f || height <= 1f || clampedAlpha <= 0.005f) return

    val speed = abs(velocityPxPerSec)
    val stretchX = (1f + (speed / 3600f).coerceIn(0f, maxStretchX)) * pressScale
    val squashY = (1f - (speed / 7200f).coerceIn(0f, maxSquashY)) * pressScale
    val motionIntensity = (speed / 1800f).coerceIn(0f, 1f)

    val radiusPx = height * 0.5f
    val corner = CornerRadius(radiusPx, radiusPx)
    val pillSize = Size(width, height)
    val topLeft = Offset(left, top)
    val pivot = Offset(left + width * 0.5f, top + height * 0.5f)
    val glintShift = (velocityPxPerSec / 2600f).coerceIn(-0.35f, 0.35f)

    withTransform({
        scale(scaleX = stretchX, scaleY = squashY, pivot = pivot)
    }) {
        // Translucent smoked-glass lens fill
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.0f to palette.pillFillTop.copy(alpha = palette.pillFillTop.alpha * clampedAlpha),
                1.0f to palette.pillFillBottom.copy(alpha = palette.pillFillBottom.alpha * clampedAlpha),
                startY = top,
                endY = top + height,
            ),
            topLeft = topLeft,
            size = pillSize,
            cornerRadius = corner,
        )

        // Subtle velocity-reactive internal sheen only while gliding
        if (motionIntensity > 0.02f) {
            val causticCenter = Offset(
                x = left + width * (0.5f + glintShift),
                y = top + height * 0.25f,
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.pillMotionGlow.copy(
                            alpha = palette.pillMotionGlow.alpha * motionIntensity * clampedAlpha,
                        ),
                        Color.Transparent,
                    ),
                    center = causticCenter,
                    radius = (width * 0.42f).coerceAtLeast(1f),
                ),
                topLeft = topLeft,
                size = pillSize,
                cornerRadius = corner,
            )
        }

        // Crisp directional specular rim border
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.0f to palette.pillRimTop.copy(alpha = palette.pillRimTop.alpha * clampedAlpha),
                0.45f to palette.pillRimMid.copy(alpha = palette.pillRimMid.alpha * clampedAlpha),
                1.0f to palette.pillRimBottom.copy(alpha = palette.pillRimBottom.alpha * clampedAlpha),
                startY = top,
                endY = top + height,
            ),
            topLeft = topLeft,
            size = pillSize,
            cornerRadius = corner,
            style = Stroke(width = 0.75.dp.toPx()),
        )

        // Razor-thin top caustic light catch (shifts with velocity)
        val insetX = radiusPx * 0.65f
        val lineStart = left + insetX
        val lineEnd = left + width - insetX
        if (lineEnd > lineStart + 4f) {
            val glintCenterFraction = (0.5f + glintShift * 0.7f).coerceIn(0.2f, 0.8f)
            val lineY = top + 0.9.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    glintCenterFraction to palette.pillSpecularLine.copy(
                        alpha = palette.pillSpecularLine.alpha * clampedAlpha,
                    ),
                    1.0f to Color.Transparent,
                    startX = lineStart,
                    endX = lineEnd,
                ),
                start = Offset(lineStart, lineY),
                end = Offset(lineEnd, lineY),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
