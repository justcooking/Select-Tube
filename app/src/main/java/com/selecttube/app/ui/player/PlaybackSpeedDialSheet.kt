package com.selecttube.app.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selecttube.app.ui.theme.LiquidGlassPhysics
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.drawLiquidGlassPill
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.pressScale
import com.selecttube.app.ui.theme.rememberLiquidGlassPalette
import com.selecttube.app.ui.theme.tactileClickable
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val MinSpeed = 0.25f
private const val MaxSpeed = 3.00f
private const val SpeedStep = 0.05f

/**
 * Hardware-inspired Liquid Glass playback speed dial, skip silence & stable volume sheet.
 *
 * - Precision horizontal ruler dial in Compose Canvas with 0.05× fine ticks, 0.25× major ticks,
 *   luminous center needle, spring-snapped detent release, and haptic feedback on every notch.
 * - Fluid Glide liquid-glass segmented preset bar with velocity-coupled lens physics.
 * - Optical glass sheet chrome with directional specular rim and audio modifier toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaybackSpeedDialSheet(
    playbackSpeed: Float,
    skipSilenceEnabled: Boolean,
    stableVolumeEnabled: Boolean,
    onSpeedChange: (Float) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onStableVolumeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SelectTubeTheme.colors
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = Color.Transparent,
        contentColor     = colors.textPrimary,
        dragHandle       = null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassShell(
                    shape = sheetShape,
                    elevation = 16.dp,
                ),
        ) {
            PlaybackSpeedDialContent(
                playbackSpeed        = playbackSpeed,
                skipSilenceEnabled   = skipSilenceEnabled,
                stableVolumeEnabled  = stableVolumeEnabled,
                onSpeedChange        = onSpeedChange,
                onSkipSilenceChange  = onSkipSilenceChange,
                onStableVolumeChange = onStableVolumeChange,
                onDismiss            = onDismiss,
            )
        }
    }
}

@Composable
internal fun PlaybackSpeedDialContent(
    playbackSpeed: Float,
    skipSilenceEnabled: Boolean,
    stableVolumeEnabled: Boolean,
    onSpeedChange: (Float) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onStableVolumeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val presets = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        // Subtle machined grabber pill
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(36.dp)
                .height(3.5.dp)
                .clip(CircleShape)
                .background(colors.textMuted.copy(alpha = 0.35f)),
        )

        Spacer(modifier = Modifier.height(12.dp))

        // ── Sheet Header ────────────────────────────────────────────────────
        Row(
            modifier          = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text     = "PLAYBACK ENGINE",
                style    = SelectTubeTextStyles.SectionHeader,
                color    = colors.textMuted,
                modifier = Modifier.weight(1f),
            )
            if (abs(playbackSpeed - 1.0f) > 0.01f) {
                Box(
                    modifier = Modifier
                        .liquidGlassShell(shape = CircleShape)
                        .tactileClickable(pressedScale = 0.94f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSpeedChange(1.0f)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text  = "RESET",
                        style = SelectTubeTextStyles.SectionHeader,
                        color = colors.accent,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            IconButton(
                onClick  = onDismiss,
                modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
            ) {
                Icon(
                    imageVector        = Icons.Default.Close,
                    contentDescription = "Close",
                    tint               = colors.textMuted,
                    modifier           = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // ── Precision Readout + Fine Steppers ───────────────────────────────
        Row(
            modifier              = Modifier.fillMaxWidth(),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidGlassShell(shape = CircleShape)
                    .tactileClickable(
                        enabled = playbackSpeed > MinSpeed + 0.001f,
                        pressedScale = 0.92f,
                    ) {
                        val next = ((playbackSpeed - SpeedStep).coerceAtLeast(MinSpeed) * 20f).roundToInt() / 20f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpeedChange(next)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector        = Icons.Default.Remove,
                    contentDescription = "Decrease speed by 0.05x",
                    tint               = colors.textPrimary,
                    modifier           = Modifier.size(18.dp),
                )
            }

            Text(
                text      = formatPlaybackSpeed(playbackSpeed),
                style     = SelectTubeTextStyles.CountdownDisplay,
                color     = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier  = Modifier.width(124.dp),
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidGlassShell(shape = CircleShape)
                    .tactileClickable(
                        enabled = playbackSpeed < MaxSpeed - 0.001f,
                        pressedScale = 0.92f,
                    ) {
                        val next = ((playbackSpeed + SpeedStep).coerceAtMost(MaxSpeed) * 20f).roundToInt() / 20f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpeedChange(next)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector        = Icons.Default.Add,
                    contentDescription = "Increase speed by 0.05x",
                    tint               = colors.textPrimary,
                    modifier           = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Hardware Horizontal Speed Ruler Dial ────────────────────────────
        SpeedRulerDial(
            speed         = playbackSpeed,
            onSpeedChange = onSpeedChange,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ── Fluid Glide Liquid Glass Quick Presets ──────────────────────────
        LiquidGlassSpeedPresetBar(
            presets       = presets,
            currentSpeed  = playbackSpeed,
            onSelectSpeed = onSpeedChange,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // ── Skip Silence Toggle ─────────────────────────────────────────────
        val toggleShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassShell(shape = toggleShape)
                .then(
                    if (skipSilenceEnabled) {
                        Modifier.hairlineBorder(shape = toggleShape, color = colors.hairlineStrong)
                    } else {
                        Modifier
                    },
                )
                .semantics {
                    stateDescription = if (skipSilenceEnabled) "On" else "Off"
                }
                .tactileClickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSkipSilenceChange(!skipSilenceEnabled)
                },
        ) {
            Row(
                modifier          = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector        = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint               = if (skipSilenceEnabled) colors.accent else colors.textMuted,
                    modifier           = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text  = "Skip silence",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text  = "Trim silent pauses automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Switch(
                    checked         = skipSilenceEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipSilenceChange(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor    = colors.onAccent,
                        checkedTrackColor    = colors.accent,
                        uncheckedThumbColor  = colors.textMuted,
                        uncheckedTrackColor  = colors.surface1,
                        uncheckedBorderColor = colors.hairlineStrong,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ── Stable Volume Toggle ────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassShell(shape = toggleShape)
                .then(
                    if (stableVolumeEnabled) {
                        Modifier.hairlineBorder(shape = toggleShape, color = colors.hairlineStrong)
                    } else {
                        Modifier
                    },
                )
                .semantics {
                    stateDescription = if (stableVolumeEnabled) "On" else "Off"
                }
                .tactileClickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onStableVolumeChange(!stableVolumeEnabled)
                },
        ) {
            Row(
                modifier          = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector        = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint               = if (stableVolumeEnabled) colors.accent else colors.textMuted,
                    modifier           = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text  = "Stable volume",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text  = "Balance loud and quiet videos evenly",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Switch(
                    checked         = stableVolumeEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStableVolumeChange(it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor    = colors.onAccent,
                        checkedTrackColor    = colors.accent,
                        uncheckedThumbColor  = colors.textMuted,
                        uncheckedTrackColor  = colors.surface1,
                        uncheckedBorderColor = colors.hairlineStrong,
                    ),
                )
            }
        }
    }
}

/**
 * Fluid Glide liquid-glass segmented preset selector for quick speed jumps.
 * Glides a draw-phase liquid glass lens across presets, and fades the lens out
 * cleanly when the user dials a custom intermediate speed (e.g. 1.45×).
 */
@Composable
private fun LiquidGlassSpeedPresetBar(
    presets: List<Float>,
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (presets.isEmpty()) return

    val colors = SelectTubeTheme.colors
    val palette = rememberLiquidGlassPalette(colors)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val gapPx = with(density) { 2.dp.toPx() }

    val selectedIndex = presets.indexOfFirst { abs(currentSpeed - it) < 0.01f }
    var innerWidthPx by remember { mutableFloatStateOf(0f) }
    val pillLeftPx = remember { Animatable(0f) }
    val pillWidthPx = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }

    val pillAlpha by animateFloatAsState(
        targetValue = if (selectedIndex >= 0) 1f else 0f,
        animationSpec = SelectTubeMotion.snappySpring(),
        label = "speedPresetPillAlpha",
    )

    LaunchedEffect(selectedIndex, innerWidthPx, presets.size) {
        if (innerWidthPx <= 0f || selectedIndex < 0) return@LaunchedEffect
        val count = presets.size
        val avail = (innerWidthPx - gapPx * (count - 1)).coerceAtLeast(0f)
        val segW = avail / count
        val targetLeft = selectedIndex * (segW + gapPx)
        if (!hasInitialized) {
            pillLeftPx.snapTo(targetLeft)
            pillWidthPx.snapTo(segW)
            hasInitialized = true
        } else {
            launch { pillLeftPx.animateTo(targetLeft, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
            launch { pillWidthPx.animateTo(segW, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .liquidGlassShell(shape = CircleShape)
            .padding(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { innerWidthPx = it.width.toFloat() }
                .drawBehind {
                    drawLiquidGlassPill(
                        left = pillLeftPx.value,
                        width = pillWidthPx.value,
                        velocityPxPerSec = pillLeftPx.velocity,
                        palette = palette,
                        maxStretchX = 0.12f,
                        maxSquashY = 0.05f,
                        alpha = pillAlpha,
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            presets.forEachIndexed { index, preset ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.textMuted,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label = "presetFg_$index",
                )
                val textScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1f,
                    animationSpec = LiquidGlassPhysics.ExpandSpring,
                    label = "presetScale_$index",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(interactionSource = interactionSource, pressedScale = 0.94f)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSpeed(preset)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text       = formatPlaybackSpeed(preset),
                        style      = MaterialTheme.typography.labelSmall,
                        fontSize   = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color      = fgColor,
                        textAlign  = TextAlign.Center,
                        maxLines   = 1,
                        modifier   = Modifier.graphicsLayer {
                            scaleX = textScale
                            scaleY = textScale
                        },
                    )
                }
            }
        }
    }
}

/**
 * Machined horizontal exposure-style Liquid Glass dial with 0.05× tick spacing,
 * spring-snapped detent release, luminous center needle, and haptic ticks.
 */
@Composable
private fun SpeedRulerDial(
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val pxPerStep = with(density) { 14.dp.toPx() }
    val dialSpeed = remember { Animatable(speed) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSnappedStep by remember {
        mutableFloatStateOf((speed / SpeedStep).roundToInt() * SpeedStep)
    }

    LaunchedEffect(speed, isDragging) {
        if (!isDragging && abs(dialSpeed.value - speed) > 0.002f) {
            lastSnappedStep = (speed / SpeedStep).roundToInt() * SpeedStep
            dialSpeed.animateTo(speed, animationSpec = LiquidGlassPhysics.FluidGlideSpring)
        }
    }

    val dialShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val edgeFadeColor = if (colors.isLight) Color(0xE6EAE6DF) else Color(0xE60B0B0E)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .liquidGlassShell(shape = dialShape)
            .draggable(
                orientation = Orientation.Horizontal,
                onDragStarted = {
                    isDragging = true
                    scope.launch { dialSpeed.stop() }
                },
                state = rememberDraggableState { deltaPx ->
                    // Dragging left increases speed, dragging right decreases speed (like a physical wheel)
                    val deltaSpeed = (-deltaPx / pxPerStep) * SpeedStep
                    val nextRaw = (dialSpeed.value + deltaSpeed).coerceIn(MinSpeed, MaxSpeed)
                    scope.launch { dialSpeed.snapTo(nextRaw) }
                    val snapped = ((nextRaw / SpeedStep).roundToInt() * SpeedStep)
                        .coerceIn(MinSpeed, MaxSpeed)
                    if (abs(snapped - lastSnappedStep) >= 0.001f) {
                        lastSnappedStep = snapped
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpeedChange(snapped)
                    }
                },
                onDragStopped = {
                    isDragging = false
                    scope.launch {
                        dialSpeed.animateTo(
                            targetValue = lastSnappedStep,
                            animationSpec = LiquidGlassPhysics.FluidGlideSpring,
                        )
                    }
                },
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val currentVal = dialSpeed.value
            val totalSteps = ((MaxSpeed - MinSpeed) / SpeedStep).roundToInt()

            // Subtle luminous glow behind the fixed center needle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = if (colors.isLight) 0.14f else 0.11f),
                        Color.Transparent,
                    ),
                    center = Offset(centerX, centerY),
                    radius = 28.dp.toPx(),
                ),
                radius = 28.dp.toPx(),
                center = Offset(centerX, centerY),
            )

            for (i in 0..totalSteps) {
                val tickSpeed = MinSpeed + i * SpeedStep
                val stepsFromCurrent = (tickSpeed - currentVal) / SpeedStep
                val x = centerX + stepsFromCurrent * pxPerStep
                if (x < -16f || x > size.width + 16f) continue

                val isMajor = i % 5 == 0      // every 0.25x
                val isUnity = abs(tickSpeed - 1.0f) < 0.001f

                val tickHeight = when {
                    isUnity -> 26.dp.toPx()
                    isMajor -> 20.dp.toPx()
                    else    -> 11.dp.toPx()
                }
                val tickStroke = when {
                    isUnity -> 2.dp.toPx()
                    isMajor -> 1.5.dp.toPx()
                    else    -> 1.dp.toPx()
                }
                val distanceFade = (1f - (abs(x - centerX) / (size.width * 0.52f))).coerceIn(0.15f, 1f)
                val tickColor = when {
                    isUnity -> colors.accent.copy(alpha = 0.92f * distanceFade)
                    isMajor -> colors.textSecondary.copy(alpha = 0.82f * distanceFade)
                    else    -> colors.textMuted.copy(alpha = 0.45f * distanceFade)
                }

                drawLine(
                    color       = tickColor,
                    start       = Offset(x, centerY - tickHeight / 2f),
                    end         = Offset(x, centerY + tickHeight / 2f),
                    strokeWidth = tickStroke,
                    cap         = StrokeCap.Round,
                )
            }

            // Fixed center needle with specular top cap
            drawLine(
                color       = colors.accent,
                start       = Offset(centerX, 7.dp.toPx()),
                end         = Offset(centerX, size.height - 7.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap         = StrokeCap.Round,
            )
            drawCircle(
                color  = colors.accent,
                radius = 3.2.dp.toPx(),
                center = Offset(centerX, 7.5.dp.toPx()),
            )
        }

        // Edge fade masks for optical depth
        Box(
            modifier = Modifier
                .width(38.dp)
                .fillMaxSize()
                .align(Alignment.CenterStart)
                .background(Brush.horizontalGradient(listOf(edgeFadeColor, Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .width(38.dp)
                .fillMaxSize()
                .align(Alignment.CenterEnd)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, edgeFadeColor))),
        )
    }
}

@SelectTubePreviews
@Composable
private fun PlaybackSpeedDialPreview() {
    SelectTubeTheme {
        Surface(color = SelectTubeTheme.colors.surface1) {
            PlaybackSpeedDialContent(
                playbackSpeed        = 1.45f,
                skipSilenceEnabled   = true,
                stableVolumeEnabled  = true,
                onSpeedChange        = {},
                onSkipSilenceChange  = {},
                onStableVolumeChange = {},
                onDismiss            = {},
            )
        }
    }
}
