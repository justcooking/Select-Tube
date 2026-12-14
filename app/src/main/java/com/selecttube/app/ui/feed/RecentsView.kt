package com.selecttube.app.ui.feed

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.data.db.WatchHistoryEntity
import com.selecttube.app.ui.common.VideoActionTarget
import com.selecttube.app.ui.common.formatDuration
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.pressScale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsView(
    history: List<WatchHistoryEntity>,
    onVideoClick: (WatchHistoryEntity) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onMoreOptions: ((VideoActionTarget) -> Unit)? = null,
    bottomPadding: Dp = 112.dp,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    var showClearConfirmation by remember { mutableStateOf(false) }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            containerColor   = colors.surface1,
            title            = { Text("Clear watch history?", color = colors.textPrimary) },
            text             = {
                Text(
                    text  = "This will remove all recently watched videos from your history.",
                    color = colors.textSecondary,
                )
            },
            confirmButton    = {
                TextButton(
                    onClick = {
                        showClearConfirmation = false
                        onClearHistory()
                    },
                ) {
                    Text("Clear All", color = colors.destructive)
                }
            },
            dismissButton    = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }

    if (history.isEmpty()) {
        Box(
            modifier         = modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector        = Icons.Default.History,
                    contentDescription = null,
                    modifier           = Modifier.size(56.dp),
                    tint               = colors.textMuted,
                )
                Text(
                    text  = "No Recently Watched Videos",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text      = "Videos you watch will appear here so you can easily resume or rewatch them.",
                    style     = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color     = colors.textSecondary,
                )
            }
        }
    } else {
        LazyColumn(
            modifier            = modifier.fillMaxSize(),
            contentPadding      = PaddingValues(top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(SelectTubeSpacing.FeedCardGap),
        ) {
            item(key = "recents_header") {
                Row(
                    modifier              = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically,
                ) {
                    Text(
                        text  = "RECENTLY WATCHED · ${history.size}",
                        style = SelectTubeTextStyles.SectionHeader,
                        color = colors.textMuted,
                    )
                    TextButton(onClick = { showClearConfirmation = true }) {
                        Text(
                            text  = "Clear History",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.destructive,
                        )
                    }
                }
            }

            items(history, key = { it.videoId }) { item ->
                RecentsItem(
                    item          = item,
                    onClick       = { onVideoClick(item) },
                    onDelete      = { onDeleteItem(item.videoId) },
                    onMoreOptions = onMoreOptions,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentsItem(
    item: WatchHistoryEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onMoreOptions: ((VideoActionTarget) -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    val totalMs = item.durationSeconds * 1000L
    val progress = if (totalMs > 0L) {
        (item.lastPositionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val target = remember(item) {
        VideoActionTarget(
            videoId         = item.videoId,
            title           = item.title,
            channelName     = item.channelName,
            channelId       = item.channelId,
            thumbnailUrl    = item.thumbnailUrl,
            durationSeconds = item.durationSeconds,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interactionSource = interactionSource)
            .semantics(mergeDescendants = true) {}
            .combinedClickable(
                interactionSource = interactionSource,
                indication        = null,
                onClick           = onClick,
                onLongClick       = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMoreOptions?.invoke(target)
                },
            )
            .padding(horizontal = SelectTubeSpacing.Lg),
    ) {
        Box(
            modifier         = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(colors.surface1)
                .hairlineBorder(shape = thumbShape, color = colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                val req = remember(item.thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(item.thumbnailUrl)
                        .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                        .build()
                }
                AsyncImage(
                    model              = req,
                    contentDescription = item.title,
                    modifier           = Modifier.fillMaxSize(),
                    contentScale       = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector        = Icons.Default.PlayCircleOutline,
                    contentDescription = null,
                    modifier           = Modifier.size(40.dp),
                    tint               = colors.textMuted,
                )
            }

            if (item.durationSeconds > 0 || progress > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.42f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f))),
                        ),
                )
            }

            if (item.durationSeconds > 0) {
                Surface(
                    shape    = badgeShape,
                    color    = Color(0xD909090B),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .hairlineBorder(shape = badgeShape, color = Color.White.copy(alpha = 0.12f)),
                ) {
                    Text(
                        text     = formatDuration(item.durationSeconds),
                        style    = MaterialTheme.typography.labelSmall,
                        color    = Color(0xFFF2F0EB),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            if (progress > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.18f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(Color(0xFFF2F0EB)),
                    )
                }
            }
        }

        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = item.title,
                    style    = MaterialTheme.typography.titleSmall,
                    color    = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text     = "${item.channelName} · ${formatRelativeTime(item.watchedAt)}",
                    style    = MaterialTheme.typography.bodySmall,
                    color    = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (item.lastPositionMs > 5000L && progress < 0.95f) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color    = colors.surface2,
                        shape    = badgeShape,
                        modifier = Modifier.hairlineBorder(shape = badgeShape, color = colors.hairlineStrong),
                    ) {
                        Row(
                            modifier              = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector        = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint               = colors.accent,
                                modifier           = Modifier.size(12.dp),
                            )
                            Text(
                                text  = "Resume ${formatDuration(item.lastPositionMs / 1000L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }

            if (onMoreOptions != null) {
                IconButton(
                    onClick  = { onMoreOptions(target) },
                    modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                ) {
                    Icon(
                        imageVector        = Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint               = colors.textMuted,
                        modifier           = Modifier.size(18.dp),
                    )
                }
            }

            IconButton(
                onClick  = onDelete,
                modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
            ) {
                Icon(
                    imageVector        = Icons.Default.DeleteOutline,
                    contentDescription = "Remove from history",
                    tint               = colors.textMuted,
                    modifier           = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)

    return when {
        days > 30  -> "${days / 30}mo ago"
        days > 0   -> "${days}d ago"
        hours > 0  -> "${hours}h ago"
        minutes > 0 -> "${minutes}m ago"
        else       -> "Just now"
    }
}
