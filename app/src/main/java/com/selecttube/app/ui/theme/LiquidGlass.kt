package com.selecttube.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
) {
    if (width <= 1f || height <= 1f) return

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
                0.0f to palette.pillFillTop,
                1.0f to palette.pillFillBottom,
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
                        palette.pillMotionGlow.copy(alpha = palette.pillMotionGlow.alpha * motionIntensity),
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
                0.0f to palette.pillRimTop,
                0.45f to palette.pillRimMid,
                1.0f to palette.pillRimBottom,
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
                    glintCenterFraction to palette.pillSpecularLine,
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
