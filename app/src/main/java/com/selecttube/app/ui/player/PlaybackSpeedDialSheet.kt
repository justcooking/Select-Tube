package com.selecttube.app.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.tactileClickable
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MinSpeed = 0.25f
private const val MaxSpeed = 3.00f
private const val SpeedStep = 0.05f

/**
 * Hardware-inspired playback speed dial & skip silence sheet.
 *
 * Replaces static speed buttons with a precision horizontal ruler dial in Compose Canvas:
 * - Fine ticks every 0.05×, major ticks every 0.25×
 * - Crisp haptic tick on every 0.05× notch crossed
 * - Monochrome warm-bone center needle + edge fade masks
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaybackSpeedDialSheet(
    playbackSpeed: Float,
    skipSilenceEnabled: Boolean,
    onSpeedChange: (Float) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SelectTubeTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = colors.surface1,
        contentColor     = colors.textPrimary,
        dragHandle       = null,
    ) {
        PlaybackSpeedDialContent(
            playbackSpeed       = playbackSpeed,
            skipSilenceEnabled  = skipSilenceEnabled,
            onSpeedChange       = onSpeedChange,
            onSkipSilenceChange = onSkipSilenceChange,
            onDismiss           = onDismiss,
        )
    }
}

@Composable
internal fun PlaybackSpeedDialContent(
    playbackSpeed: Float,
    skipSilenceEnabled: Boolean,
    onSpeedChange: (Float) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val presets = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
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
                Surface(
                    shape    = RoundedCornerShape(SelectTubeRadius.Badge),
                    color    = colors.surface2,
                    modifier = Modifier
                        .hairlineBorder(RoundedCornerShape(SelectTubeRadius.Badge), colors.hairlineStrong)
                        .tactileClickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSpeedChange(1.0f)
                        },
                ) {
                    Text(
                        text     = "RESET",
                        style    = SelectTubeTextStyles.SectionHeader,
                        color    = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
            Surface(
                shape    = CircleShape,
                color    = colors.surface2,
                modifier = Modifier
                    .size(44.dp)
                    .hairlineBorder(CircleShape, colors.hairline)
                    .tactileClickable(enabled = playbackSpeed > MinSpeed + 0.001f) {
                        val next = ((playbackSpeed - SpeedStep).coerceAtLeast(MinSpeed) * 20f).roundToInt() / 20f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpeedChange(next)
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector        = Icons.Default.Remove,
                        contentDescription = "Decrease speed by 0.05x",
                        tint               = colors.textPrimary,
                        modifier           = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text      = formatPlaybackSpeed(playbackSpeed),
                style     = SelectTubeTextStyles.CountdownDisplay,
                color     = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier  = Modifier.width(124.dp),
            )

            Surface(
                shape    = CircleShape,
                color    = colors.surface2,
                modifier = Modifier
                    .size(44.dp)
                    .hairlineBorder(CircleShape, colors.hairline)
                    .tactileClickable(enabled = playbackSpeed < MaxSpeed - 0.001f) {
                        val next = ((playbackSpeed + SpeedStep).coerceAtMost(MaxSpeed) * 20f).roundToInt() / 20f
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpeedChange(next)
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector        = Icons.Default.Add,
                        contentDescription = "Increase speed by 0.05x",
                        tint               = colors.textPrimary,
                        modifier           = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ── Hardware Horizontal Speed Ruler Dial ────────────────────────────
        SpeedRulerDial(
            speed         = playbackSpeed,
            onSpeedChange = onSpeedChange,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ── Quick Presets ───────────────────────────────────────────────────
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { preset ->
                val isSelected = abs(playbackSpeed - preset) < 0.01f
                val chipShape = RoundedCornerShape(SelectTubeRadius.Input)
                Surface(
                    shape    = chipShape,
                    color    = if (isSelected) colors.accent else colors.surface2,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (!isSelected) Modifier.hairlineBorder(chipShape, colors.hairline)
                            else Modifier
                        )
                        .tactileClickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSpeedChange(preset)
                        },
                ) {
                    Text(
                        text      = formatPlaybackSpeed(preset),
                        style     = MaterialTheme.typography.labelSmall,
                        color     = if (isSelected) colors.onAccent else colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines  = 1,
                        modifier  = Modifier.padding(vertical = 10.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ── Skip Silence Toggle ─────────────────────────────────────────────
        val toggleShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
        Surface(
            shape    = toggleShape,
            color    = colors.surface2,
            modifier = Modifier
                .fillMaxWidth()
                .hairlineBorder(
                    shape = toggleShape,
                    color = if (skipSilenceEnabled) colors.hairlineStrong else colors.hairline,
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
                        checkedThumbColor   = colors.onAccent,
                        checkedTrackColor   = colors.accent,
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.surface1,
                        uncheckedBorderColor = colors.hairlineStrong,
                    ),
                )
            }
        }
    }
}

/**
 * Machined horizontal exposure-style dial with 0.05× tick spacing and haptic detents.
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

    val pxPerStep = with(density) { 14.dp.toPx() }
    var rawSpeed by remember(speed) { mutableFloatStateOf(speed) }
    var lastSnappedStep by remember(speed) {
        mutableFloatStateOf((speed / SpeedStep).roundToInt() * SpeedStep)
    }

    val dialShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(dialShape)
            .background(colors.surface0)
            .hairlineBorder(shape = dialShape, color = colors.hairline)
            .draggable(
                orientation = Orientation.Horizontal,
                state       = rememberDraggableState { deltaPx ->
                    // Dragging left increases speed, dragging right decreases speed (like a physical wheel)
                    val deltaSpeed = (-deltaPx / pxPerStep) * SpeedStep
                    rawSpeed = (rawSpeed + deltaSpeed).coerceIn(MinSpeed, MaxSpeed)
                    val snapped = ((rawSpeed / SpeedStep).roundToInt() * SpeedStep)
                        .coerceIn(MinSpeed, MaxSpeed)
                    if (abs(snapped - lastSnappedStep) >= 0.001f) {
                        lastSnappedStep = snapped
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSpeedChange(snapped)
                    }
                },
                onDragStopped = {
                    rawSpeed = lastSnappedStep
                },
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val totalSteps = ((MaxSpeed - MinSpeed) / SpeedStep).roundToInt()

            for (i in 0..totalSteps) {
                val tickSpeed = MinSpeed + i * SpeedStep
                val stepsFromCurrent = (tickSpeed - rawSpeed) / SpeedStep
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
                    isUnity -> colors.accent.copy(alpha = 0.9f * distanceFade)
                    isMajor -> colors.textSecondary.copy(alpha = 0.8f * distanceFade)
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

            // Fixed center needle
            drawLine(
                color       = colors.accent,
                start       = Offset(centerX, 6.dp.toPx()),
                end         = Offset(centerX, size.height - 6.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap         = StrokeCap.Round,
            )
            drawCircle(
                color  = colors.accent,
                radius = 3.dp.toPx(),
                center = Offset(centerX, 7.dp.toPx()),
            )
        }

        // Edge fade masks for tactile depth
        Box(
            modifier = Modifier
                .width(36.dp)
                .fillMaxSize()
                .align(Alignment.CenterStart)
                .background(Brush.horizontalGradient(listOf(colors.surface0, Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .width(36.dp)
                .fillMaxSize()
                .align(Alignment.CenterEnd)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, colors.surface0))),
        )
    }
}

@SelectTubePreviews
@Composable
private fun PlaybackSpeedDialPreview() {
    SelectTubeTheme {
        Surface(color = SelectTubeTheme.colors.surface1) {
            PlaybackSpeedDialContent(
                playbackSpeed       = 1.45f,
                skipSilenceEnabled  = true,
                onSpeedChange       = {},
                onSkipSilenceChange = {},
                onDismiss           = {},
            )
        }
    }
}
