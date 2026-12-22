package com.selecttube.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.data.youtube.ChapterInfo
import com.selecttube.app.ui.common.LiquidGlassDragHandle
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.liquidGlassVideoPill
import com.selecttube.app.ui.theme.tactileClickable
import java.util.Locale

/**
 * Pure monochrome Liquid Glass chapters modal sheet with hairline-framed cards,
 * tabular chapter indices (01 / 09), and tactile press physics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerChaptersSheet(
    chapters: List<ChapterInfo>,
    currentPositionMs: Long,
    durationMs: Long,
    thumbnailUrl: String?,
    onSelectChapter: (ChapterInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val activeChapterIndex = remember(chapters, currentPositionMs) {
        val idx = chapters.indexOfLast { (it.startSeconds * 1000L) <= currentPositionMs }
        if (idx >= 0) idx else 0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassSurfaceStrong,
        contentColor = colors.textPrimary,
        dragHandle = { LiquidGlassDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 6.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CHAPTERS · ${String.format(Locale.US, "%02d", chapters.size)}",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.weight(1f))
                LiquidGlassIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close chapters",
                    size = 36.dp,
                    iconSize = 17.dp,
                    onClick = onDismiss,
                )
            }

            HorizontalDivider(
                thickness = SelectTubeSpacing.HairlineWidth,
                color = colors.hairline,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(chapters) { index, chapter ->
                    val isCurrent = index == activeChapterIndex
                    val nextStartSec = chapters.getOrNull(index + 1)?.startSeconds
                    val endMs = if (nextStartSec != null) nextStartSec * 1000L else durationMs
                    val chapterDurationSec = ((endMs - chapter.startSeconds * 1000L) / 1000L).coerceAtLeast(0L)
                    val cardShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
                    val thumbShape = RoundedCornerShape(SelectTubeRadius.Input)
                    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCurrent) {
                                    Modifier.liquidGlassShell(
                                        shape = cardShape,
                                        blurRadius = 18.dp,
                                        elevation = 0.dp,
                                    )
                                } else {
                                    Modifier
                                        .clip(cardShape)
                                        .background(colors.surface2.copy(alpha = 0.50f))
                                        .hairlineBorder(shape = cardShape, color = colors.hairline)
                                }
                            )
                            .tactileClickable(pressedScale = 0.98f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectChapter(chapter)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 104.dp, height = 58.dp)
                                    .clip(thumbShape)
                                    .background(Color.Black)
                                    .hairlineBorder(shape = thumbShape, color = colors.hairline),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!thumbnailUrl.isNullOrBlank()) {
                                    val req = remember(thumbnailUrl) {
                                        ImageRequest.Builder(context)
                                            .data(thumbnailUrl)
                                            .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = req,
                                        contentDescription = chapter.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .liquidGlassVideoPill(
                                            shape = badgeShape,
                                            showTopCaustic = false,
                                        )
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = formatPlayerTime(chapter.startSeconds * 1000L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFF2F0EB),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format(Locale.US, "%02d / %02d", index + 1, chapters.size),
                                    style = SelectTubeTextStyles.SectionHeader,
                                    color = if (isCurrent) colors.accent else colors.textMuted,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (chapterDurationSec > 0L || isCurrent) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    val meta = buildString {
                                        if (isCurrent) append("PLAYING")
                                        if (isCurrent && chapterDurationSec > 0L) append(" · ")
                                        if (chapterDurationSec > 0L) append(formatPlayerTime(chapterDurationSec * 1000L))
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) colors.textPrimary else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
