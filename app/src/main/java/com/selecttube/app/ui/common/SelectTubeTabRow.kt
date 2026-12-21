package com.selecttube.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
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
import com.selecttube.app.ui.theme.rememberLiquidGlassPalette
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Fluid Glide liquid-glass segmented tab bar used across Feed, Playlists, and Settings.
 *
 * - Calibrated smoked-glass capsule matching FloatingDock's optical bevel and specular rim.
 * - Draw-phase sliding liquid glass lens glides via Choreographer-synced 2nd-order spring physics
 *   (60/90/120/144Hz native, zero recompositions during flight) with velocity-coupled
 *   squash-and-stretch and a razor-thin top caustic light catch.
 * - Supports both instant taps and continuous horizontal drag-scrubbing with haptic detents.
 */
@Composable
fun SelectTubeTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
) {
    if (tabs.isEmpty()) return

    val colors = SelectTubeTheme.colors
    val palette = rememberLiquidGlassPalette(colors)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val gapPx = with(density) { 4.dp.toPx() }

    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)
    var scrubIndex by remember { mutableIntStateOf(-1) }
    var isPressing by remember { mutableStateOf(false) }
    var innerWidthPx by remember { mutableFloatStateOf(0f) }

    val activeIndex = if (scrubIndex in tabs.indices) scrubIndex else safeIndex
    val currentSelected by rememberUpdatedState(safeIndex)
    val currentOnSelect by rememberUpdatedState(onTabSelected)

    val pillLeftPx = remember { Animatable(0f) }
    val pillWidthPx = remember { Animatable(0f) }
    var hasInitializedPill by remember { mutableStateOf(false) }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressing) 1.028f else 1f,
        animationSpec = LiquidGlassPhysics.PressSpring,
        label = "tabPressScale",
    )

    fun computeSegmentBounds(index: Int, totalWidth: Float): Pair<Float, Float> {
        val count = tabs.size
        if (count <= 0 || totalWidth <= 0f) return 0f to 0f
        val avail = (totalWidth - gapPx * (count - 1)).coerceAtLeast(0f)
        val segW = avail / count
        val left = index.coerceIn(0, count - 1) * (segW + gapPx)
        return left to segW
    }

    fun indexForX(x: Float, totalWidth: Float): Int {
        val count = tabs.size
        if (count <= 1 || totalWidth <= 0f) return 0
        val step = totalWidth / count
        return (x / step).toInt().coerceIn(0, count - 1)
    }

    LaunchedEffect(activeIndex, innerWidthPx, tabs.size) {
        if (innerWidthPx <= 0f) return@LaunchedEffect
        val (targetLeft, targetWidth) = computeSegmentBounds(activeIndex, innerWidthPx)
        if (!hasInitializedPill) {
            pillLeftPx.snapTo(targetLeft)
            pillWidthPx.snapTo(targetWidth)
            hasInitializedPill = true
        } else if (scrubIndex == -1) {
            launch { pillLeftPx.animateTo(targetLeft, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
            launch { pillWidthPx.animateTo(targetWidth, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
        }
    }

    val labelStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 12.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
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
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .onSizeChanged { size ->
                        innerWidthPx = size.width.toFloat()
                    }
                    .pointerInput(tabs.size) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downX = down.position.x
                            val touchSlop = viewConfiguration.touchSlop
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            isPressing = true
                            var dragging = false
                            var lastHovered = currentSelected

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val releaseVx = velocityTracker.calculateVelocity().x
                                    val finalTarget = if (dragging) {
                                        lastHovered
                                    } else {
                                        indexForX(change.position.x, innerWidthPx)
                                    }

                                    isPressing = false
                                    scrubIndex = -1

                                    if (finalTarget != currentSelected) {
                                        if (!dragging) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        currentOnSelect(finalTarget)
                                    }

                                    val (targetLeft, targetWidth) = computeSegmentBounds(finalTarget, innerWidthPx)
                                    scope.launch {
                                        pillLeftPx.animateTo(
                                            targetValue = targetLeft,
                                            initialVelocity = releaseVx.coerceIn(-4500f, 4500f),
                                            animationSpec = LiquidGlassPhysics.FluidGlideSpring,
                                        )
                                    }
                                    scope.launch {
                                        pillWidthPx.animateTo(
                                            targetValue = targetWidth,
                                            animationSpec = LiquidGlassPhysics.FluidGlideSpring,
                                        )
                                    }
                                    break
                                }

                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val dx = change.position.x - downX
                                if (!dragging && abs(dx) > touchSlop) {
                                    dragging = true
                                }

                                if (dragging && innerWidthPx > 0f) {
                                    change.consume()
                                    val hovered = indexForX(change.position.x, innerWidthPx)
                                    if (hovered != lastHovered) {
                                        lastHovered = hovered
                                        scrubIndex = hovered
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (scrubIndex == -1) {
                                        scrubIndex = hovered
                                    }

                                    val (_, segW) = computeSegmentBounds(hovered, innerWidthPx)
                                    val maxLeft = (innerWidthPx - segW).coerceAtLeast(0f)
                                    val rawLeft = change.position.x - segW * 0.5f
                                    val clampedLeft = when {
                                        rawLeft < 0f -> rawLeft * 0.22f
                                        rawLeft > maxLeft -> maxLeft + (rawLeft - maxLeft) * 0.22f
                                        else -> rawLeft
                                    }
                                    scope.launch {
                                        pillLeftPx.snapTo(clampedLeft)
                                        pillWidthPx.snapTo(segW)
                                    }
                                }
                            }
                        }
                    }
                    .drawBehind {
                        drawLiquidGlassPill(
                            left = pillLeftPx.value,
                            width = pillWidthPx.value,
                            velocityPxPerSec = pillLeftPx.velocity,
                            palette = palette,
                            pressScale = pressScale,
                            maxStretchX = 0.12f,
                            maxSquashY = 0.05f,
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, label ->
                    val isSelected = index == activeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else colors.textMuted,
                        animationSpec = SelectTubeMotion.snappySpring(),
                        label = "tabTextColor_$index",
                    )
                    val textScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.03f else 1f,
                        animationSpec = LiquidGlassPhysics.ExpandSpring,
                        label = "tabTextScale_$index",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                selected = isSelected
                                role = Role.Tab
                                onClick(label = label) {
                                    if (index != currentSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSelect(index)
                                    }
                                    true
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = labelStyle,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .graphicsLayer {
                                    scaleX = textScale
                                    scaleY = textScale
                                },
                        )
                    }
                }
            }
        }
    }
}

@SelectTubePreviews
@Composable
private fun SelectTubeTabRowPreview() {
    SelectTubeTheme {
        SelectTubeTabRow(
            tabs = listOf("All (6)", "My Playlists (2)", "YouTube (4)"),
            selectedIndex = 1,
            onTabSelected = {},
        )
    }
}
