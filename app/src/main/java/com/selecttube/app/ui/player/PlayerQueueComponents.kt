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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.selecttube.app.playback.PlayQueueItem
import com.selecttube.app.playback.SleepTimerInfo
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.tactileClickable
import java.util.Locale

/**
 * Monochrome inline queue preview card shown in portrait player mode.
 */
@Composable
internal fun PlayerQueueSection(
    queue: List<PlayQueueItem>,
    currentQueueIndex: Int,
    isPlaying: Boolean,
    sleepTimer: SleepTimerInfo,
    onPlayItem: (Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onShuffleQueue: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSaveAsPlaylist: () -> Unit,
    onOpenFullQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val upcomingCount = if (currentQueueIndex in queue.indices) {
        (queue.size - 1 - currentQueueIndex).coerceAtLeast(0)
    } else {
        queue.size
    }
    val cardShape = RoundedCornerShape(SelectTubeRadius.Card)

    Surface(
        shape    = cardShape,
        color    = colors.surface1,
        modifier = modifier
            .fillMaxWidth()
            .hairlineBorder(shape = cardShape, color = colors.hairline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier          = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text  = "QUEUE",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.width(8.dp))
                val countBadge = if (currentQueueIndex in queue.indices) {
                    "${currentQueueIndex + 1}/${queue.size}"
                } else {
                    "${queue.size}"
                }
                Text(
                    text  = countBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (queue.size > 1) {
                    TextButton(onClick = onClearQueue) {
                        Text(
                            text  = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.destructive,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick utility pills
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QueuePillButton(
                    icon    = Icons.Default.Shuffle,
                    label   = "Shuffle",
                    enabled = upcomingCount >= 2,
                    active  = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShuffleQueue()
                    },
                )
                QueuePillButton(
                    icon    = Icons.Default.Bedtime,
                    label   = formatSleepTimer(sleepTimer),
                    enabled = true,
                    active  = sleepTimer.isActive,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSleepTimer()
                    },
                )
                QueuePillButton(
                    icon    = Icons.Default.PlaylistAdd,
                    label   = "Save",
                    enabled = true,
                    active  = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveAsPlaylist()
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val previewStart = if (queue.size <= 4 || currentQueueIndex <= 1) {
                0
            } else {
                (currentQueueIndex - 1).coerceAtMost(queue.size - 4)
            }
            val previewItems = queue.subList(previewStart, (previewStart + 4).coerceAtMost(queue.size))

            previewItems.forEachIndexed { localIdx, item ->
                val actualIdx = previewStart + localIdx
                val isCurrent = actualIdx == currentQueueIndex
                val isPlayed = currentQueueIndex >= 0 && actualIdx < currentQueueIndex
                QueueRowItem(
                    index     = actualIdx,
                    item      = item,
                    isCurrent = isCurrent,
                    isPlayed  = isPlayed,
                    isPlaying = isPlaying,
                    onClick   = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayItem(actualIdx)
                    },
                    onRemove  = if (!isCurrent) {
                        { onRemoveItem(actualIdx) }
                    } else null,
                )
            }

            if (queue.size > 4) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick  = onOpenFullQueue,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text  = "VIEW ALL ${queue.size} VIDEOS",
                        style = SelectTubeTextStyles.SectionHeader,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Full monochrome Queue ModalBottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerQueueBottomSheet(
    queue: List<PlayQueueItem>,
    currentQueueIndex: Int,
    isPlaying: Boolean,
    sleepTimer: SleepTimerInfo,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onShuffleQueue: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSaveAsPlaylist: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val upcomingCount = if (currentQueueIndex in queue.indices) {
        (queue.size - 1 - currentQueueIndex).coerceAtLeast(0)
    } else {
        queue.size
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = colors.surface1,
        contentColor     = colors.textPrimary,
        dragHandle       = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 16.dp, bottom = 12.dp),
        ) {
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val badge = if (currentQueueIndex in queue.indices) {
                    "QUEUE · ${currentQueueIndex + 1}/${queue.size}"
                } else {
                    "QUEUE · ${queue.size}"
                }
                Text(
                    text  = badge,
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (queue.size > 1) {
                    TextButton(onClick = onClearQueue) {
                        Text(
                            text  = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.destructive,
                        )
                    }
                }
                IconButton(
                    onClick  = onDismiss,
                    modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                ) {
                    Icon(
                        imageVector        = Icons.Default.Close,
                        contentDescription = "Close queue",
                        tint               = colors.textMuted,
                        modifier           = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QueuePillButton(
                    icon    = Icons.Default.Shuffle,
                    label   = "Shuffle",
                    enabled = upcomingCount >= 2,
                    active  = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShuffleQueue()
                    },
                )
                QueuePillButton(
                    icon    = Icons.Default.Bedtime,
                    label   = formatSleepTimer(sleepTimer),
                    enabled = true,
                    active  = sleepTimer.isActive,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSleepTimer()
                    },
                )
                QueuePillButton(
                    icon    = Icons.Default.PlaylistAdd,
                    label   = "Save",
                    enabled = queue.isNotEmpty(),
                    active  = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveAsPlaylist()
                    },
                )
            }

            HorizontalDivider(
                thickness = SelectTubeSpacing.HairlineWidth,
                color     = colors.hairline,
                modifier  = Modifier.padding(vertical = 8.dp),
            )

            if (queue.isEmpty()) {
                Column(
                    modifier            = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector        = Icons.Default.QueueMusic,
                        contentDescription = null,
                        tint               = colors.textMuted,
                        modifier           = Modifier.size(40.dp),
                    )
                    Text(
                        text  = "Queue is empty",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                }
            } else {
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = currentQueueIndex.coerceIn(0, queue.lastIndex),
                )
                LazyColumn(
                    state    = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .padding(horizontal = 12.dp),
                ) {
                    itemsIndexed(queue) { index, item ->
                        val isCurrent = index == currentQueueIndex
                        val isPlayed = currentQueueIndex >= 0 && index < currentQueueIndex
                        QueueRowItem(
                            index     = index,
                            item      = item,
                            isCurrent = isCurrent,
                            isPlayed  = isPlayed,
                            isPlaying = isPlaying,
                            onClick   = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPlayIndex(index)
                                onDismiss()
                            },
                            onRemove  = if (!isCurrent) {
                                { onRemoveIndex(index) }
                            } else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePillButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val shape = RoundedCornerShape(SelectTubeRadius.Pill)
    val bg = when {
        active   -> colors.accent
        enabled  -> colors.surface2
        else     -> colors.surface2.copy(alpha = 0.45f)
    }
    val fg = when {
        active   -> colors.onAccent
        enabled  -> colors.textPrimary
        else     -> colors.textMuted.copy(alpha = 0.45f)
    }

    Surface(
        shape    = shape,
        color    = bg,
        modifier = Modifier
            .then(
                if (!active) Modifier.hairlineBorder(shape, colors.hairline)
                else Modifier
            )
            .tactileClickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier              = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector        = icon,
                contentDescription = label,
                tint               = fg,
                modifier           = Modifier.size(14.dp),
            )
            Text(
                text  = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
            )
        }
    }
}

@Composable
private fun QueueRowItem(
    index: Int,
    item: PlayQueueItem,
    isCurrent: Boolean,
    isPlayed: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val colors = SelectTubeTheme.colors
    val rowShape = RoundedCornerShape(SelectTubeRadius.Input)
    val thumbShape = RoundedCornerShape(6.dp)

    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(if (isCurrent) colors.surface3 else Color.Transparent)
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier         = Modifier.width(26.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (isCurrent) {
                Icon(
                    imageVector        = if (isPlaying) Icons.Default.Audiotrack else Icons.Default.Pause,
                    contentDescription = "Playing",
                    tint               = colors.accent,
                    modifier           = Modifier.size(16.dp),
                )
            } else {
                Text(
                    text  = String.format(Locale.US, "%02d", index + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted.copy(alpha = if (isPlayed) 0.45f else 0.9f),
                )
            }
        }

        Box(
            modifier = Modifier
                .width(64.dp)
                .height(36.dp)
                .clip(thumbShape)
                .background(Color.Black)
                .hairlineBorder(shape = thumbShape, color = colors.hairline),
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model              = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text     = item.title.ifBlank { "Video" },
                style    = MaterialTheme.typography.bodySmall,
                color    = when {
                    isCurrent -> colors.textPrimary
                    isPlayed  -> colors.textMuted
                    else      -> colors.textPrimary.copy(alpha = 0.9f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text     = if (isCurrent) "Playing · ${item.channelName}" else item.channelName,
                style    = MaterialTheme.typography.labelSmall,
                color    = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (onRemove != null) {
            IconButton(
                onClick  = onRemove,
                modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
            ) {
                Icon(
                    imageVector        = Icons.Default.DeleteOutline,
                    contentDescription = "Remove from queue",
                    tint               = colors.textMuted,
                    modifier           = Modifier.size(18.dp),
                )
            }
        } else {
            Spacer(modifier = Modifier.width(SelectTubeSpacing.MinTouchSize))
        }
    }
}
