package com.selecttube.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    enabled: Boolean = true,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val topSheen = if (colors.isLight) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.55f)
    val rimColor = if (colors.isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
    val fillColor = if (enabled) colors.accent else colors.accent.copy(alpha = 0.35f)
    val contentColor = if (enabled) colors.onAccent else colors.onAccent.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.45f),
            )
            .clip(CircleShape)
            .background(fillColor)
            .background(
                Brush.verticalGradient(
                    0.0f to if (enabled) topSheen else Color.Transparent,
                    0.35f to Color.Transparent,
                ),
            )
            .border(
                width = 0.75.dp,
                color = if (enabled) rimColor else colors.hairline,
                shape = CircleShape,
            )
            .tactileClickable(
                enabled = enabled,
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
                    tint = contentColor,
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
                color = contentColor,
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
    enabled: Boolean = true,
    hazeState: HazeState? = null,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val causticColor = if (colors.isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.36f)
    val contentColor = if (enabled) colors.textPrimary else colors.textMuted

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
                if (enabled) {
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
            }
            .tactileClickable(
                enabled = enabled,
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
                    tint = contentColor,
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
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Destructive confirmation pill (Clear History, Delete Playlist, etc.) with optical rim.
 */
@Composable
fun LiquidGlassDestructivePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val fill = colors.destructive.copy(alpha = if (colors.isLight) 0.12f else 0.18f)
    val rim = colors.destructive.copy(alpha = if (colors.isLight) 0.35f else 0.45f)

    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(fill)
            .border(width = 0.75.dp, color = rim, shape = CircleShape)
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
                    tint = colors.destructive,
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
                color = colors.destructive,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Circular Liquid Glass icon button (Back, Close, More, Clear, etc.).
 */
@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 19.dp,
    tint: Color = SelectTubeTheme.colors.textPrimary,
    hazeState: HazeState? = null,
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .size(size)
            .liquidGlassShell(
                shape = CircleShape,
                hazeState = hazeState,
                blurRadius = 18.dp,
                elevation = 0.dp,
            )
            .tactileClickable(
                pressedScale = 0.92f,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Subtle smoked-glass drag handle for ModalBottomSheet containers.
 */
@Composable
fun LiquidGlassDragHandle(
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val handleColor = if (colors.isLight) {
        Color.Black.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.26f)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(handleColor),
        )
    }
}

/**
 * Recessed optical Liquid Glass circular medallion for monochrome empty states
 * and dialog header icons.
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

/**
 * Smoked Liquid Glass text input pill with optional leading icon and clear button.
 */
@Composable
fun LiquidGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    height: Dp = 46.dp,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .liquidGlassShell(
                shape = RoundedCornerShape(14.dp),
                blurRadius = 18.dp,
                elevation = 0.dp,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.textMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = singleLine,
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    keyboardActions = KeyboardActions(onAny = { onImeAction() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (value.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.surface2)
                        .tactileClickable(
                            pressedScale = 0.90f,
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onValueChange("")
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

/**
 * Tactile monochrome list row for Liquid Glass bottom sheets.
 */
@Composable
fun LiquidGlassSheetRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tint: Color = SelectTubeTheme.colors.textSecondary,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = 0.98f,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Smoked Liquid Glass modal dialog with directional specular rim and top caustic edge.
 */
@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = SelectTubeTheme.colors.textPrimary,
    properties: DialogProperties = DialogProperties(),
    buttons: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val dialogShape = RoundedCornerShape(24.dp)
    val causticColor = if (colors.isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.34f)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .liquidGlassShell(
                    shape = dialogShape,
                    blurRadius = 24.dp,
                    elevation = 20.dp,
                )
                .drawWithContent {
                    drawContent()
                    val insetX = 36.dp.toPx()
                    val lineEnd = size.width - insetX
                    if (lineEnd > insetX + 8f) {
                        val lineY = 1.dp.toPx()
                        drawLine(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Transparent,
                                0.5f to causticColor,
                                1.0f to Color.Transparent,
                                startX = insetX,
                                endX = lineEnd,
                            ),
                            start = Offset(insetX, lineY),
                            end = Offset(lineEnd, lineY),
                            strokeWidth = 1.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    LiquidGlassEmptyMedallion(
                        icon = icon,
                        size = 48.dp,
                        iconSize = 22.dp,
                        iconTint = iconTint,
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                ),
                color = colors.textPrimary,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )

            if (buttons != null) {
                Spacer(modifier = Modifier.height(4.dp))
                buttons()
            }
        }
    }
}
