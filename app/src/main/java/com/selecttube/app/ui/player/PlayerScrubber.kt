package com.selecttube.app.ui.player

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selecttube.app.data.youtube.ChapterInfo
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder

/**
 * Isolated recomposition scope for the player progress scrubber.
 *
 * Features:
 * - Material 3 1.5.0 SliderState API
 * - Pure monochrome warm-bone track with precision micro-gaps cut at chapter timestamps
 * - Haptic detent whenever the user scrubs across a chapter boundary
 * - Floating frosted timestamp + chapter title pill while scrubbing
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
    val activePosMs = scrubPositionMs ?: currentPositionMs
    val isScrubbing = scrubPositionMs != null
    val duration = maxOf(durationMs.toFloat(), 1f)
    val clampedValue = activePosMs.toFloat().coerceIn(0f, duration)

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

    val scrubberState = remember(duration) {
        SliderState(
            value      = clampedValue,
            trackRange = 0f..duration,
        )
    }
    if (!isScrubbing) {
        scrubberState.value = clampedValue
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // ── Floating Scrub Preview Pill (while actively dragging) ───────────
        AnimatedVisibility(
            visible  = isScrubbing,
            enter    = fadeIn(),
            exit     = fadeOut(),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            val pillShape = RoundedCornerShape(SelectTubeRadius.Input)
            Surface(
                shape    = pillShape,
                color    = Color(0xE609090B),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .hairlineBorder(shape = pillShape, color = Color.White.copy(alpha = 0.16f)),
            ) {
                Row(
                    modifier              = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
        }

        // ── Timecode + Chapter Header Row ───────────────────────────────────
        if (chapters.isNotEmpty() && activeChapter != null) {
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text  = "${formatPlayerTime(activePosMs)} / ${formatPlayerTime(durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFF2F0EB),
                )
                Text(
                    text  = "  ·  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.45f),
                )
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenChapters)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text     = activeChapter.title,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = Color(0xFFF2F0EB).copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector        = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open chapters",
                        tint               = Color.White.copy(alpha = 0.7f),
                        modifier           = Modifier.size(16.dp),
                    )
                }
            }
        }

        // ── Scrubber Track Row ──────────────────────────────────────────────
        Row(
            modifier          = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (chapters.isEmpty()) {
                Text(
                    text  = formatPlayerTime(activePosMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFF2F0EB),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            Slider(
                state         = scrubberState,
                onValueChange = {
                    scrubberState.value = it
                    onScrubChange(it.toLong())
                },
                onValueChangeFinished = {
                    onScrubFinished(scrubberState.value.toLong())
                },
                thumb = {
                    Spacer(modifier = Modifier.size(12.dp))
                },
                track = { sliderState ->
                    val trackHeightDp = if (isScrubbing) 8.dp else 5.dp
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                    ) {
                        val trackHeight = trackHeightDp.toPx()
                        val topY = (size.height - trackHeight) / 2f
                        val cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                        val fraction = sliderState.coercedValueAsFraction.coerceIn(0f, 1f)

                        // Inactive track
                        drawRoundRect(
                            color        = Color.White.copy(alpha = 0.24f),
                            topLeft      = Offset(0f, topY),
                            size         = Size(size.width, trackHeight),
                            cornerRadius = cornerRadius,
                        )

                        // Active warm-bone fill
                        val thumbRadius = if (isScrubbing) 6.dp.toPx() else 4.dp.toPx()
                        val minX = thumbRadius
                        val maxX = (size.width - thumbRadius).coerceAtLeast(minX)
                        val thumbX = minX + (maxX - minX) * fraction
                        val activeWidth = thumbX.coerceIn(0f, size.width)

                        if (activeWidth > 0f) {
                            drawRoundRect(
                                color        = Color(0xFFF2F0EB),
                                topLeft      = Offset(0f, topY),
                                size         = Size(activeWidth, trackHeight),
                                cornerRadius = cornerRadius,
                            )
                        }

                        // Chapter micro-gaps cut cleanly into the track
                        if (chapters.isNotEmpty() && duration > 1f) {
                            val gapWidth = 2.5.dp.toPx()
                            chapters.forEach { chap ->
                                if (chap.startSeconds > 0L) {
                                    val chapFrac = ((chap.startSeconds * 1000f) / duration).coerceIn(0f, 1f)
                                    val chapX = minX + (maxX - minX) * chapFrac
                                    drawRect(
                                        color   = Color(0xFF09090B),
                                        topLeft = Offset(chapX - gapWidth / 2f, topY),
                                        size    = Size(gapWidth, trackHeight),
                                    )
                                }
                            }
                        }

                        // Crisp bone-white hardware thumb
                        drawCircle(
                            color  = Color(0xFFF2F0EB),
                            radius = thumbRadius,
                            center = Offset(thumbX, size.height / 2f),
                        )
                    }
                },
                colors = SliderDefaults.colors(
                    thumbColor         = Color.Transparent,
                    activeTrackColor   = Color(0xFFF2F0EB),
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                ),
                modifier = Modifier.weight(1f),
            )

            if (chapters.isEmpty()) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text  = formatPlayerTime(durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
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
                .padding(16.dp),
        ) {
            PlayerScrubber(
                currentPositionMs = 245_000L,
                durationMs        = 900_000L,
                scrubPositionMs   = 245_000L,
                chapters          = listOf(
                    ChapterInfo("Introduction", 0L),
                    ChapterInfo("Machined Enclosures", 180L),
                    ChapterInfo("Tactile Controls", 540L),
                ),
                onScrubChange     = {},
                onScrubFinished   = {},
                onOpenChapters    = {},
            )
        }
    }
}
