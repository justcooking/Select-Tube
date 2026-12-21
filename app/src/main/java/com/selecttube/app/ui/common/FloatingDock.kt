package com.selecttube.app.ui.common

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.player.LocalPlayerCollapseProgress
import com.selecttube.app.ui.player.PlayerMorphConstants
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.matteGlass
import com.selecttube.app.ui.theme.pressScale
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.abs
import kotlinx.coroutines.launch

data class DockDestination(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

private const val ActiveTabWeight = 1.85f
private const val InactiveTabWeight = 1.0f

private val DockGlassDarkFill = Color(0xD9121216)
private val DockGlassLightFill = Color(0xE0F2EFE9)

private val FluidGlideSpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 360f,
)

private val ExpandTabSpring = spring<Float>(
    dampingRatio = 0.78f,
    stiffness = 420f,
)

/**
 * Fluid Glide liquid-glass expanding-pill bottom dock with optional live Haze backdrop blur.
 *
 * - Active tab expands smoothly to reveal icon + label; inactive tabs collapse to compact icons.
 * - Uses real live backdrop blur via Haze (`20.dp` blur + subtle noise grain) on Android 12+
 *   when [hazeState] is provided, falling back cleanly to frosted glass on Android < 12 or previews.
 * - Draw-phase liquid glass capsule glides via Choreographer-synced 2nd-order spring physics
 *   (60/90/120/144Hz native, zero recompositions during flight) with velocity-coupled
 *   squash-and-stretch and a velocity-reactive caustic specular highlight.
 * - Supports both instant taps and continuous horizontal drag-scrubbing with haptic detents.
 * - Syncs vertically with the player morph (`p = 0.45f..1f`, translating from `+90.dp` to `0f`)
 *   purely inside `Modifier.graphicsLayer`.
 */
@Composable
fun FloatingDock(
    destinations: List<DockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
) {
    if (destinations.isEmpty()) return

    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val collapseProgressState = LocalPlayerCollapseProgress.current
    val slideOffsetPx = with(density) { PlayerMorphConstants.BottomNavSlideOffset.toPx() }
    val gapPx = with(density) { 4.dp.toPx() }
    val dockShape = RoundedCornerShape(SelectTubeRadius.Dock)

    val safeSelected = selectedIndex.coerceIn(0, destinations.lastIndex)
    var scrubIndex by remember { mutableIntStateOf(-1) }
    var isPressing by remember { mutableStateOf(false) }
    var innerWidthPx by remember { mutableFloatStateOf(0f) }

    val activeIndex = if (scrubIndex in destinations.indices) scrubIndex else safeSelected
    val currentSelected by rememberUpdatedState(safeSelected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    val pillLeftPx = remember { Animatable(0f) }
    val pillWidthPx = remember { Animatable(0f) }
    var hasInitializedPill by remember { mutableStateOf(false) }

    val pressScale by animateFloatAsState(
        targetValue = if (isPressing) 1.035f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 520f),
        label = "dockPressScale",
    )

    fun computePillBounds(index: Int, totalWidth: Float): Pair<Float, Float> {
        val count = destinations.size
        if (count <= 0 || totalWidth <= 0f) return 0f to 0f
        val avail = (totalWidth - gapPx * (count - 1)).coerceAtLeast(0f)
        val totalWeight = (count - 1) * InactiveTabWeight + ActiveTabWeight
        val inactiveW = avail * (InactiveTabWeight / totalWeight)
        val activeW = avail * (ActiveTabWeight / totalWeight)
        val left = index.coerceIn(0, count - 1) * (inactiveW + gapPx)
        return left to activeW
    }

    fun indexForX(x: Float, totalWidth: Float, currentIdx: Int): Int {
        val count = destinations.size
        if (count <= 1 || totalWidth <= 0f) return 0
        val avail = (totalWidth - gapPx * (count - 1)).coerceAtLeast(1f)
        val totalWeight = (count - 1) * InactiveTabWeight + ActiveTabWeight
        val inactiveW = avail * (InactiveTabWeight / totalWeight)
        val activeW = avail * (ActiveTabWeight / totalWeight)

        var cursor = 0f
        for (i in 0 until count) {
            val w = if (i == currentIdx) activeW else inactiveW
            val end = cursor + w + (if (i < count - 1) gapPx * 0.5f else 0f)
            if (x <= end) return i
            cursor += w + gapPx
        }
        return count - 1
    }

    LaunchedEffect(activeIndex, innerWidthPx) {
        if (innerWidthPx <= 0f) return@LaunchedEffect
        val (targetLeft, targetWidth) = computePillBounds(activeIndex, innerWidthPx)
        if (!hasInitializedPill) {
            pillLeftPx.snapTo(targetLeft)
            pillWidthPx.snapTo(targetWidth)
            hasInitializedPill = true
        } else if (scrubIndex == -1) {
            launch { pillLeftPx.animateTo(targetLeft, animationSpec = FluidGlideSpring) }
            launch { pillWidthPx.animateTo(targetWidth, animationSpec = FluidGlideSpring) }
        }
    }

    val isLight = colors.isLight
    val isOled = !isLight && colors.surface0 == Color.Black
    val useLiveBlur = hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val shellFill = if (isLight) DockGlassLightFill else DockGlassDarkFill
    val blurTint = when {
        isLight -> Color(0xFFF2EFE9).copy(alpha = 0.62f)
        isOled -> Color(0xFF0A0A0D).copy(alpha = 0.58f)
        else -> Color(0xFF121216).copy(alpha = 0.56f)
    }
    val blurStyle = remember(colors.surface0, blurTint) {
        HazeBlurStyle {
            blurRadius(20.dp)
            noiseFactor(0.035f)
            backgroundColor(colors.surface0)
            colorEffects(listOf(HazeColorEffect.tint(blurTint)))
        }
    }
    val dockBackdropModifier = if (useLiveBlur && hazeState != null) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = blurStyle,
        )
    } else {
        Modifier.background(shellFill)
    }
    val bottomFadeBrush = if (useLiveBlur) {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.55f to colors.surface0.copy(alpha = 0.35f),
            1.0f to colors.surface0.copy(alpha = 0.72f),
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.45f to colors.surface0.copy(alpha = 0.80f),
            1.0f to colors.surface0,
        )
    }

    val shellTopSheen = if (isLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)
    val shellBorderTop = if (isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.28f)
    val shellBorderMid = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.09f)
    val shellBorderBottom = if (isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f)

    val pillBaseFill = if (isLight) Color.Black.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.13f)
    val pillTopGlaze = if (isLight) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)
    val pillCausticColor = if (isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.34f)
    val pillRimTop = if (isLight) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.36f)
    val pillRimMid = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
    val pillRimBottom = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.05f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = collapseProgressState.floatValue.coerceIn(0f, 1f)
                val slideFraction = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                translationY = slideOffsetPx * (1f - slideFraction)
                alpha = slideFraction
            }
            .background(bottomFadeBrush)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(elevation = 14.dp, shape = dockShape, clip = false)
                .clip(dockShape)
                .then(dockBackdropModifier)
                .background(
                    Brush.verticalGradient(
                        0.0f to shellTopSheen,
                        0.45f to Color.Transparent,
                    ),
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        0.0f to shellBorderTop,
                        0.5f to shellBorderMid,
                        1.0f to shellBorderBottom,
                    ),
                    shape = dockShape,
                )
                .padding(horizontal = 5.dp, vertical = 5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .onSizeChanged { size ->
                        innerWidthPx = size.width.toFloat()
                    }
                    .pointerInput(destinations.size) {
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
                                        indexForX(change.position.x, innerWidthPx, currentSelected)
                                    }

                                    isPressing = false
                                    scrubIndex = -1

                                    if (finalTarget != currentSelected) {
                                        if (!dragging) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        currentOnSelect(finalTarget)
                                    }

                                    val (targetLeft, targetWidth) = computePillBounds(finalTarget, innerWidthPx)
                                    scope.launch {
                                        pillLeftPx.animateTo(
                                            targetValue = targetLeft,
                                            initialVelocity = releaseVx.coerceIn(-4500f, 4500f),
                                            animationSpec = FluidGlideSpring,
                                        )
                                    }
                                    scope.launch {
                                        pillWidthPx.animateTo(
                                            targetValue = targetWidth,
                                            animationSpec = FluidGlideSpring,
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
                                    val hovered = indexForX(change.position.x, innerWidthPx, lastHovered)
                                    if (hovered != lastHovered) {
                                        lastHovered = hovered
                                        scrubIndex = hovered
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (scrubIndex == -1) {
                                        scrubIndex = hovered
                                    }

                                    val (_, activeW) = computePillBounds(hovered, innerWidthPx)
                                    val maxLeft = (innerWidthPx - activeW).coerceAtLeast(0f)
                                    val rawLeft = change.position.x - activeW * 0.5f
                                    val clampedLeft = when {
                                        rawLeft < 0f -> rawLeft * 0.22f
                                        rawLeft > maxLeft -> maxLeft + (rawLeft - maxLeft) * 0.22f
                                        else -> rawLeft
                                    }
                                    scope.launch {
                                        pillLeftPx.snapTo(clampedLeft)
                                        pillWidthPx.snapTo(activeW)
                                    }
                                }
                            }
                        }
                    }
                    .drawBehind {
                        val left = pillLeftPx.value
                        val width = pillWidthPx.value
                        if (width <= 1f || size.height <= 1f) return@drawBehind

                        val velocity = pillLeftPx.velocity
                        val speed = abs(velocity)
                        val stretchX = (1f + (speed / 3600f).coerceIn(0f, 0.14f)) * pressScale
                        val squashY = (1f - (speed / 7200f).coerceIn(0f, 0.06f)) * pressScale

                        val radiusPx = size.height * 0.5f
                        val corner = CornerRadius(radiusPx, radiusPx)
                        val pillSize = Size(width, size.height)
                        val topLeft = Offset(left, 0f)
                        val pivot = Offset(left + width * 0.5f, size.height * 0.5f)
                        val glintShift = (velocity / 2600f).coerceIn(-0.42f, 0.42f)
                        val causticCenter = Offset(
                            x = left + width * (0.5f + glintShift),
                            y = size.height * 0.12f,
                        )

                        withTransform({
                            scale(scaleX = stretchX, scaleY = squashY, pivot = pivot)
                        }) {
                            drawRoundRect(
                                color = pillBaseFill,
                                topLeft = topLeft,
                                size = pillSize,
                                cornerRadius = corner,
                            )

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to pillTopGlaze,
                                    0.55f to Color.Transparent,
                                    startY = 0f,
                                    endY = size.height,
                                ),
                                topLeft = topLeft,
                                size = pillSize,
                                cornerRadius = corner,
                            )

                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(pillCausticColor, Color.Transparent),
                                    center = causticCenter,
                                    radius = (width * 0.62f).coerceAtLeast(1f),
                                ),
                                topLeft = topLeft,
                                size = pillSize,
                                cornerRadius = corner,
                            )

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    0.0f to pillRimTop,
                                    0.5f to pillRimMid,
                                    1.0f to pillRimBottom,
                                    startY = 0f,
                                    endY = size.height,
                                ),
                                topLeft = topLeft,
                                size = pillSize,
                                cornerRadius = corner,
                                style = Stroke(width = 0.85.dp.toPx()),
                            )
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEachIndexed { index, dest ->
                    val isSelected = index == activeIndex
                    val expandProgress by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = ExpandTabSpring,
                        label = "dockTabExpand_$index",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else colors.textMuted,
                        animationSpec = SelectTubeMotion.snappySpring(),
                        label = "dockTabFg_$index",
                    )
                    val tabWeight = InactiveTabWeight + (ActiveTabWeight - InactiveTabWeight) * expandProgress
                    val labelAlpha = ((expandProgress - 0.28f) / 0.72f).coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier
                            .weight(tabWeight)
                            .fillMaxHeight()
                            .semantics {
                                selected = isSelected
                                role = Role.Tab
                                onClick(label = dest.label) {
                                    if (index != currentSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSelect(index)
                                    }
                                    true
                                }
                            }
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    val s = 1f + 0.08f * expandProgress
                                    scaleX = s
                                    scaleY = s
                                },
                        )
                        if (expandProgress > 0.06f) {
                            Spacer(modifier = Modifier.width((6f * expandProgress).dp))
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.graphicsLayer {
                                    alpha = labelAlpha
                                    translationX = (1f - labelAlpha) * 6f
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Adaptive monochrome navigation rail for tablets, foldables, and landscape phones (>= 600dp).
 */
@Composable
fun SelectTubeNavRail(
    destinations: List<DockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(84.dp)
                .fillMaxHeight()
                .background(colors.surface0)
                .padding(vertical = 20.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val itemShape = RoundedCornerShape(14.dp)

                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.textMuted,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label = "railFg",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(interactionSource = interactionSource, pressedScale = 0.95f)
                        .then(
                            if (isSelected) Modifier.matteGlass(itemShape, elevated = false)
                            else Modifier.clip(itemShape)
                        )
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                        )
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = fgColor,
                        modifier = Modifier.size(21.dp),
                    )
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(colors.accent),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(0.5.dp)
                .fillMaxHeight()
                .background(colors.hairline),
        )
    }
}

@SelectTubePreviews
@Composable
private fun FloatingDockPreview() {
    SelectTubeTheme {
        FloatingDock(
            destinations = listOf(
                DockDestination("Feed", Icons.Default.Subscriptions),
                DockDestination("Playlists", Icons.Default.PlaylistPlay, badgeCount = 4),
                DockDestination("Recents", Icons.Default.History, badgeCount = 12),
            ),
            selectedIndex = 0,
            onSelect = {},
        )
    }
}
