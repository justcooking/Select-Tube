package com.selecttube.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable
import dev.chrisbanes.haze.HazeState

/**
 * Style A Primary Action Pill — high-contrast warm-bone / obsidian solid pill with
 * optical top-edge specular sheen and tactile spring press physics.
 */
@Composable
fun LiquidGlassPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val topSheen = if (colors.isLight) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.55f)
    val rimColor = if (colors.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(CircleShape)
            .background(colors.accent)
            .background(
                Brush.verticalGradient(
                    0.0f to topSheen,
                    0.35f to Color.Transparent,
                ),
            )
            .border(
                width = 0.75.dp,
                color = rimColor,
                shape = CircleShape,
            )
            .tactileClickable(
                pressedScale = 0.96f,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                ),
                color = colors.onAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Style A Secondary Action Pill — smoked Liquid Glass capsule with directional specular rim,
 * razor-thin top caustic light catch, and tactile spring press physics.
 */
@Composable
fun LiquidGlassSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
    hazeState: HazeState? = null,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val causticColor = if (colors.isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.36f)

    Box(
        modifier = modifier
            .height(height)
            .liquidGlassShell(
                shape = CircleShape,
                hazeState = hazeState,
                blurRadius = 18.dp,
                elevation = 0.dp,
            )
            .drawWithContent {
                drawContent()
                val insetX = (size.height * 0.45f).coerceAtMost(size.width * 0.25f)
                val lineStart = insetX
                val lineEnd = size.width - insetX
                if (lineEnd > lineStart + 6f) {
                    val lineY = 0.9.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.5f to causticColor,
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
            .tactileClickable(
                pressedScale = 0.96f,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Recessed optical Liquid Glass circular medallion for monochrome empty states
 * (Search landing, No Results, Empty Playlists).
 */
@Composable
fun LiquidGlassEmptyMedallion(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    iconSize: Dp = 30.dp,
    iconTint: Color = SelectTubeTheme.colors.textPrimary,
) {
    val colors = SelectTubeTheme.colors
    val ambientGlow = if (colors.isLight) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.07f)

    Box(
        modifier = modifier
            .size(size)
            .liquidGlassShell(
                shape = CircleShape,
                elevation = 8.dp,
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(ambientGlow, Color.Transparent),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}
