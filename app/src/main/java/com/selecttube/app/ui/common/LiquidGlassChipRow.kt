package com.selecttube.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selecttube.app.ui.theme.LiquidGlassPhysics
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.drawLiquidGlassPill
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.pressScale
import com.selecttube.app.ui.theme.rememberLiquidGlassPalette
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

data class LiquidGlassChipItem(
    val id: String?,
    val label: String,
    val badgeCount: Int? = null,
)

/**
 * Horizontal Fluid Glide liquid-glass filter bar for categories and feed scopes.
 *
 * - Variable-width chips housed inside a recessed optical glass track.
 * - A single Choreographer-synced 2nd-order spring liquid glass lens glides seamlessly
 *   between chips of different widths inside `Modifier.drawBehind` (zero recompositions/frame),
 *   complete with velocity stretch, motion sheen, specular rim, and razor-thin top caustic glint.
 */
@Composable
fun LiquidGlassChipRow(
    items: List<LiquidGlassChipItem>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
) {
    if (items.isEmpty()) return

    val colors = SelectTubeTheme.colors
    val palette = rememberLiquidGlassPalette(colors)
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    val selectedIndex = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val chipBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val pillLeftPx = remember { Animatable(0f) }
    val pillWidthPx = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }

    val selectedBounds = chipBounds[selectedIndex]
    LaunchedEffect(selectedIndex, selectedBounds) {
        val (targetLeft, targetWidth) = selectedBounds ?: return@LaunchedEffect
        if (!hasInitialized) {
            pillLeftPx.snapTo(targetLeft)
            pillWidthPx.snapTo(targetWidth)
            hasInitialized = true
        } else {
            launch { pillLeftPx.animateTo(targetLeft, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
            launch { pillWidthPx.animateTo(targetWidth, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
            val viewport = scrollState.viewportSize
            if (viewport > 0) {
                val desiredScroll = (targetLeft + targetWidth * 0.5f - viewport * 0.5f)
                    .toInt()
                    .coerceIn(0, scrollState.maxValue)
                launch { scrollState.animateScrollTo(desiredScroll) }
            }
        }
    }

    val labelStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 12.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        Box(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .height(40.dp)
                .liquidGlassShell(
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 18.dp,
                    elevation = 0.dp,
                )
                .padding(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .drawBehind {
                        drawLiquidGlassPill(
                            left = pillLeftPx.value,
                            width = pillWidthPx.value,
                            velocityPxPerSec = pillLeftPx.velocity,
                            palette = palette,
                            maxStretchX = 0.12f,
                            maxSquashY = 0.05f,
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else colors.textMuted,
                        animationSpec = SelectTubeMotion.snappySpring(),
                        label = "chipFg_$index",
                    )
                    val textScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.025f else 1f,
                        animationSpec = LiquidGlassPhysics.ExpandSpring,
                        label = "chipScale_$index",
                    )

                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .onPlaced { coords ->
                                chipBounds[index] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .pressScale(interactionSource = interactionSource, pressedScale = 0.96f)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(item.id)
                                    }
                                },
                            )
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.label,
                            style = labelStyle,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                scaleX = textScale
                                scaleY = textScale
                            },
                        )
                        if (item.badgeCount != null && item.badgeCount > 0) {
                            Text(
                                text = item.badgeCount.toString(),
                                style = labelStyle.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Normal,
                                ),
                                color = fgColor.copy(alpha = if (isSelected) 0.78f else 0.55f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@SelectTubePreviews
@Composable
private fun LiquidGlassChipRowPreview() {
    SelectTubeTheme {
        LiquidGlassChipRow(
            items = listOf(
                LiquidGlassChipItem(null, "All", 24),
                LiquidGlassChipItem("tech", "Engineering", 9),
                LiquidGlassChipItem("design", "Industrial", 6),
                LiquidGlassChipItem("music", "Audio", 5),
                LiquidGlassChipItem("other", "Uncategorised", 4),
            ),
            selectedId = "tech",
            onSelect = {},
        )
    }
}
