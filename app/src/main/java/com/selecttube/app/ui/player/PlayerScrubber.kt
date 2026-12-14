package com.selecttube.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selecttube.app.data.youtube.ChapterInfo
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.liquidGlass
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Machined hardware timeline scrubber (Braun / NLE playhead aesthetic).
 *
 * Uses a stable normalized `SliderState` (`0f..1f`) so [durationMs] updates never destroy
 * active drag state or reset the playhead, plus a brief post-seek hold so the timecode
 * never snaps back to the pre-seek position while ExoPlayer seeks asynchronously.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerScrubber(
    currentPositionMs: Long,
    durationMs: Long,
    scrubPositionMs: Long?,
    chapters: List<ChapterInfo>,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    onOpenChapters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val isScrubbing = scrubPositionMs != null

    // Brief post-seek hold so the scrubber doesn't flash back to the old position while ExoPlayer buffers the seek
    var pendingSeekMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(pendingSeekMs, currentPositionMs) {
        val target = pendingSeekMs ?: return@LaunchedEffect
        if (abs(currentPositionMs - target) <= 1_500L) {
            pendingSeekMs = null
        }
    }
    LaunchedEffect(pendingSeekMs) {
        if (pendingSeekMs != null) {
            delay(1_500L)
            pendingSeekMs = null
        }
    }

    val rawActivePosMs = scrubPositionMs ?: pendingSeekMs ?: currentPositionMs
    val activePosMs = if (safeDurationMs > 0L) {
        rawActivePosMs.coerceIn(0L, safeDurationMs)
    } else {
        rawActivePosMs.coerceAtLeast(0L)
    }

    val targetFraction = if (safeDurationMs > 0L) {
        (activePosMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val activeChapterIndex = remember(chapters, activePosMs) {
        if (chapters.isEmpty()) -1
        else chapters.indexOfLast { (it.startSeconds * 1000L) <= activePosMs }.coerceAtLeast(0)
    }
    val activeChapter = chapters.getOrNull(activeChapterIndex)

    // Haptic detent whenever scrubbing crosses into a different chapter
    var lastScrubChapterIndex by remember { mutableIntStateOf(activeChapterIndex) }
    LaunchedEffect(activeChapterIndex, isScrubbing) {
        if (isScrubbing && activeChapterIndex >= 0 && activeChapterIndex != lastScrubChapterIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastScrubChapterIndex = activeChapterIndex
    }

    // Stable normalized 0f..1f SliderState — never recreated when durationMs loads or updates
    val scrubberState = remember {
        SliderState(
            value      = targetFraction,
            trackRange = 0f..1f,
        )
    }
    if (!isScrubbing) {
        scrubberState.value = targetFraction
    }

    val railHeight by animateDpAsState(
        targetValue   = if (isScrubbing) 4.dp else 2.dp,
        animationSpec = SelectTubeMotion.snappySpring(),
        label         = "railHeight",
    )
    val needleHeight by animateDpAsState(
        targetValue   = if (isScrubbing) 18.dp else 13.dp,
        animationSpec = SelectTubeMotion.snappySpring(),
        label         = "needleHeight",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // ── Liquid-Glass Floating Scrub Pill ────────────────────────────────
        AnimatedVisibility(
            visible  = isScrubbing,
            enter    = fadeIn(),
            exit     = fadeOut(),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            val pillShape = RoundedCornerShape(SelectTubeRadius.Pill)
            Row(
                modifier              = Modifier
                    .padding(bottom = 8.dp)
                    .liquidGlass(shape = pillShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text  = formatPlayerTime(activePosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF2F0EB),
                )
                if (activeChapter != null) {
                    Text(
                        text  = "·",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.45f),
                    )
                    Text(
                        text     = activeChapter.title,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = Color(0xFFF2F0EB).copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // ── Stacked Timecode + Chapter Bar (Full Width, Zero Clipping) ──────
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text  = formatPlayerTime(activePosMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFF2F0EB),
            )

            if (chapters.isNotEmpty() && activeChapter != null) {
                Text(
                    text  = "  ·  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.4f),
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenChapters)
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text     = activeChapter.title,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = Color(0xFFF2F0EB).copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector        = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open chapters",
                        tint               = Color.White.copy(alpha = 0.65f),
                        modifier           = Modifier.size(14.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Text(
                text  = formatPlayerTime(safeDurationMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFF2F0EB).copy(alpha = 0.6f),
            )
        }

        // ── Machined Timeline Track + Playhead Needle ───────────────────────
        Slider(
            state         = scrubberState,
            enabled       = safeDurationMs > 0L,
            onValueChange = { fraction ->
                val clampedFrac = fraction.coerceIn(0f, 1f)
                scrubberState.value = clampedFrac
                val newPosMs = (clampedFrac * safeDurationMs.toFloat()).toLong().coerceIn(0L, safeDurationMs)
                pendingSeekMs = null
                onScrubChange(newPosMs)
            },
            onValueChangeFinished = {
                val finalPosMs = (scrubberState.value.coerceIn(0f, 1f) * safeDurationMs.toFloat())
                    .toLong()
                    .coerceIn(0L, safeDurationMs)
                pendingSeekMs = finalPosMs
                onScrubFinished(finalPosMs)
            },
            thumb = {
                Spacer(modifier = Modifier.size(12.dp))
            },
            track = { sliderState ->
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                ) {
                    val trackPx = railHeight.toPx()
                    val centerY = size.height / 2f
                    val topY = centerY - trackPx / 2f
                    val corner = CornerRadius(trackPx / 2f, trackPx / 2f)
                    val fraction = sliderState.coercedValueAsFraction.coerceIn(0f, 1f)

                    val needleWidth = if (isScrubbing) 3.dp.toPx() else 2.5.dp.toPx()
                    val halfNeedle = needleWidth / 2f
                    val minX = halfNeedle + 1.dp.toPx()
                    val maxX = (size.width - minX).coerceAtLeast(minX)
                    val playheadX = minX + (maxX - minX) * fraction

                    // Subtle hardware calibration ticks below the rail
                    val tickCount = 24
                    for (i in 0..tickCount) {
                        val tx = minX + (maxX - minX) * (i.toFloat() / tickCount.toFloat())
                        val isMajor = i % 6 == 0
                        val tickH = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx()
                        drawLine(
                            color       = Color.White.copy(alpha = if (isMajor) 0.24f else 0.10f),
                            start       = Offset(tx, centerY + trackPx / 2f + 2.dp.toPx()),
                            end         = Offset(tx, centerY + trackPx / 2f + 2.dp.toPx() + tickH),
                            strokeWidth = 0.75.dp.toPx(),
                            cap         = StrokeCap.Round,
                        )
                    }

                    // Inactive razor rail
                    drawRoundRect(
                        color        = Color.White.copy(alpha = 0.22f),
                        topLeft      = Offset(minX, topY),
                        size         = Size(maxX - minX, trackPx),
                        cornerRadius = corner,
                    )

                    // Active warm-bone fill
                    val activeW = (playheadX - minX).coerceAtLeast(0f)
                    if (activeW > 0f) {
                        drawRoundRect(
                            color        = Color(0xFFF2F0EB),
                            topLeft      = Offset(minX, topY),
                            size         = Size(activeW, trackPx),
                            cornerRadius = corner,
                        )
                    }

                    // Chapter micro-gaps cut cleanly into the rail
                    if (chapters.isNotEmpty() && safeDurationMs > 0L) {
                        val gapWidth = 2.5.dp.toPx()
                        val durationF = safeDurationMs.toFloat()
                        chapters.forEach { chap ->
                            if (chap.startSeconds > 0L) {
                                val chapFrac = ((chap.startSeconds * 1000f) / durationF).coerceIn(0f, 1f)
                                val chapX = minX + (maxX - minX) * chapFrac
                                drawRect(
                                    color   = Color(0xFF09090B),
                                    topLeft = Offset(chapX - gapWidth / 2f, topY - 0.5.dp.toPx()),
                                    size    = Size(gapWidth, trackPx + 1.dp.toPx()),
                                )
                            }
                        }
                    }

                    // Vertical machined playhead needle
                    val needleH = needleHeight.toPx()
                    drawLine(
                        color       = Color(0xFFF2F0EB),
                        start       = Offset(playheadX, centerY - needleH / 2f),
                        end         = Offset(playheadX, centerY + needleH / 2f),
                        strokeWidth = needleWidth,
                        cap         = StrokeCap.Round,
                    )
                }
            },
            colors = SliderDefaults.colors(
                thumbColor         = Color.Transparent,
                activeTrackColor   = Color(0xFFF2F0EB),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        )
    }
}

@SelectTubePreviews
@Composable
private fun PlayerScrubberPreview() {
    SelectTubeTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF09090B))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            PlayerScrubber(
                currentPositionMs = 245_000L,
                durationMs        = 1_422_000L,
                scrubPositionMs   = 245_000L,
                chapters          = listOf(
                    ChapterInfo("Introduction", 0L),
                    ChapterInfo("Machined Enclosures", 180L),
                    ChapterInfo("Tactile Controls", 840L),
                ),
                onScrubChange     = {},
                onScrubFinished   = {},
                onOpenChapters    = {},
            )
        }
    }
}
