package com.selecttube.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.selecttube.app.playback.PlayQueueItem
import com.selecttube.app.playback.PlayerManager
import com.selecttube.app.playback.SleepTimerInfo
import com.selecttube.app.ui.common.LiquidGlassDragHandle
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface QueueReorderEntryPoint {
    fun playerManager(): PlayerManager
}

@Composable
private fun rememberQueueMoveHandler(onMoveItem: ((Int, Int) -> Unit)?): (Int, Int) -> Unit {
    if (onMoveItem != null) return onMoveItem
    val context = LocalContext.current
    return remember(context) {
        val manager = runCatching {
            EntryPointAccessors
                .fromApplication(context.applicationContext, QueueReorderEntryPoint::class.java)
                .playerManager()
        }.getOrNull()
        val handler: (Int, Int) -> Unit = { from, to ->
            manager?.moveQueueItem(from, to)
        }
        handler
    }
}

/**
 * Monochrome Liquid Glass inline queue preview card shown in portrait player mode.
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
    isEnded: Boolean = false,
    onMoveItem: ((Int, Int) -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val resolvedMoveHandler = rememberQueueMoveHandler(onMoveItem)
    val currentMoveHandler by rememberUpdatedState(resolvedMoveHandler)

    val upcomingCount = if (currentQueueIndex in queue.indices) {
        (queue.size - 1 - currentQueueIndex).coerceAtLeast(0)
    } else {
        queue.size
    }
    val cardShape = RoundedCornerShape(20.dp)

    val defaultRowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }
    var rowHeightPx by remember { mutableFloatStateOf(defaultRowHeightPx) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassShell(
                shape = cardShape,
                blurRadius = 20.dp,
                elevation = 0.dp,
            ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "QUEUE",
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
                    text = countBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (queue.size > 1) {
                    TextButton(onClick = onClearQueue) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.destructive,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QueuePillButton(
                    icon = Icons.Default.Shuffle,
                    label = "Shuffle",
                    enabled = upcomingCount >= 2,
                    active = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShuffleQueue()
                    },
                )
                QueuePillButton(
                    icon = Icons.Default.Bedtime,
                    label = formatSleepTimer(sleepTimer),
                    enabled = true,
                    active = sleepTimer.isActive,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSleepTimer()
                    },
                )
                QueuePillButton(
                    icon = Icons.Default.PlaylistAdd,
                    label = "Save",
                    enabled = true,
                    active = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveAsPlaylist()
                    },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val previewStart = if (queue.size <= 4 || currentQueueIndex <= 1) {
                0
            } else {
                (currentQueueIndex - 1).coerceAtMost(queue.size - 4)
            }
            val previewEnd = (previewStart + 4).coerceAtMost(queue.size)
            val previewItems = queue.subList(previewStart, previewEnd)
            val currentPreviewStart by rememberUpdatedState(previewStart)
            val currentPreviewEnd by rememberUpdatedState(previewEnd)
            val canReorder = previewItems.size > 1

            previewItems.forEachIndexed { localIdx, item ->
                val actualIdx = previewStart + localIdx
                val currentActualIdx by rememberUpdatedState(actualIdx)
                val isCurrent = actualIdx == currentQueueIndex
                val isPlayed = currentQueueIndex >= 0 && actualIdx < currentQueueIndex
                val isDragging = draggingIndex == actualIdx

                val dragModifier = if (canReorder) {
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                draggingIndex = currentActualIdx
                                dragOffsetY = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragEnd = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val from = draggingIndex ?: return@detectVerticalDragGestures
                                dragOffsetY += dragAmount
                                val stepHeight = rowHeightPx.coerceAtLeast(1f)
                                val threshold = stepHeight * 0.55f
                                if (dragOffsetY > threshold && from < currentPreviewEnd - 1) {
                                    val to = from + 1
                                    currentMoveHandler(from, to)
                                    draggingIndex = to
                                    dragOffsetY -= stepHeight
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (dragOffsetY < -threshold && from > currentPreviewStart) {
                                    val to = from - 1
                                    currentMoveHandler(from, to)
                                    draggingIndex = to
                                    dragOffsetY += stepHeight
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                }

                QueueRowItem(
                    index = actualIdx,
                    item = item,
                    isCurrent = isCurrent,
                    isPlayed = isPlayed,
                    isPlaying = isPlaying,
                    isEnded = isCurrent && isEnded,
                    showDragHandle = canReorder,
                    isDragging = isDragging,
                    dragModifier = dragModifier,
                    onClick = {
                        if (draggingIndex == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayItem(actualIdx)
                        }
                    },
                    onRemove = if (!isCurrent) {
                        { onRemoveItem(actualIdx) }
                    } else null,
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .onSizeChanged { size ->
                            if (size.height > 0) rowHeightPx = size.height.toFloat()
                        }
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        },
                )
            }

            if (queue.size > 4) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onOpenFullQueue,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "VIEW ALL ${queue.size} VIDEOS",
                        style = SelectTubeTextStyles.SectionHeader,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Full monochrome Liquid Glass Queue ModalBottomSheet.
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
    isEnded: Boolean = false,
    onMoveIndex: ((Int, Int) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val resolvedMoveHandler = rememberQueueMoveHandler(onMoveIndex)
    val currentMoveHandler by rememberUpdatedState(resolvedMoveHandler)
    val currentQueueSize by rememberUpdatedState(queue.size)

    val upcomingCount = if (currentQueueIndex in queue.indices) {
        (queue.size - 1 - currentQueueIndex).coerceAtLeast(0)
    } else {
        queue.size
    }

    val defaultRowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }
    var rowHeightPx by remember { mutableFloatStateOf(defaultRowHeightPx) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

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
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val badge = if (currentQueueIndex in queue.indices) {
                    "QUEUE · ${currentQueueIndex + 1}/${queue.size}"
                } else {
                    "QUEUE · ${queue.size}"
                }
                Text(
                    text = badge,
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (queue.size > 1) {
                    TextButton(onClick = onClearQueue) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.destructive,
                        )
                    }
                }
                LiquidGlassIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Close queue",
                    size = 36.dp,
                    iconSize = 17.dp,
                    onClick = onDismiss,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QueuePillButton(
                    icon = Icons.Default.Shuffle,
                    label = "Shuffle",
                    enabled = upcomingCount >= 2,
                    active = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShuffleQueue()
                    },
                )
                QueuePillButton(
                    icon = Icons.Default.Bedtime,
                    label = formatSleepTimer(sleepTimer),
                    enabled = true,
                    active = sleepTimer.isActive,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSleepTimer()
                    },
                )
                QueuePillButton(
                    icon = Icons.Default.PlaylistAdd,
                    label = "Save",
                    enabled = queue.isNotEmpty(),
                    active = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSaveAsPlaylist()
                    },
                )
            }

            HorizontalDivider(
                thickness = SelectTubeSpacing.HairlineWidth,
                color = colors.hairline,
                modifier = Modifier.padding(vertical = 8.dp),
            )

            if (queue.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidGlassEmptyMedallion(
                        icon = Icons.Default.QueueMusic,
                        size = 64.dp,
                        iconSize = 26.dp,
                        iconTint = colors.textMuted,
                    )
                    Text(
                        text = "Queue is empty",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                }
            } else {
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = currentQueueIndex.coerceIn(0, queue.lastIndex),
                )
                val canReorder = queue.size > 1
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .padding(horizontal = 12.dp),
                ) {
                    itemsIndexed(queue) { index, item ->
                        val currentIndex by rememberUpdatedState(index)
                        val isCurrent = index == currentQueueIndex
                        val isPlayed = currentQueueIndex >= 0 && index < currentQueueIndex
                        val isDragging = draggingIndex == index

                        val dragModifier = if (canReorder) {
                            Modifier.pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        draggingIndex = currentIndex
                                        dragOffsetY = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = {
                                        draggingIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val from = draggingIndex ?: return@detectVerticalDragGestures
                                        dragOffsetY += dragAmount
                                        val stepHeight = rowHeightPx.coerceAtLeast(1f)
                                        val threshold = stepHeight * 0.55f
                                        if (dragOffsetY > threshold && from < currentQueueSize - 1) {
                                            val to = from + 1
                                            currentMoveHandler(from, to)
                                            draggingIndex = to
                                            dragOffsetY -= stepHeight
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        } else if (dragOffsetY < -threshold && from > 0) {
                                            val to = from - 1
                                            currentMoveHandler(from, to)
                                            draggingIndex = to
                                            dragOffsetY += stepHeight
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                )
                            }
                        } else {
                            Modifier
                        }

                        QueueRowItem(
                            index = index,
                            item = item,
                            isCurrent = isCurrent,
                            isPlayed = isPlayed,
                            isPlaying = isPlaying,
                            isEnded = isCurrent && isEnded,
                            showDragHandle = canReorder,
                            isDragging = isDragging,
                            dragModifier = dragModifier,
                            onClick = {
                                if (draggingIndex == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlayIndex(index)
                                    onDismiss()
                                }
                            },
                            onRemove = if (!isCurrent) {
                                { onRemoveIndex(index) }
                            } else null,
                            modifier = Modifier
                                .zIndex(if (isDragging) 1f else 0f)
                                .onSizeChanged { size ->
                                    if (size.height > 0) rowHeightPx = size.height.toFloat()
                                }
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                },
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
    val fg = when {
        active -> colors.onAccent
        enabled -> colors.textPrimary
        else -> colors.textMuted.copy(alpha = 0.55f)
    }

    val baseModifier = if (active) {
        Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(colors.accent)
    } else {
        Modifier
            .height(34.dp)
            .liquidGlassShell(
                shape = CircleShape,
                blurRadius = 14.dp,
                elevation = 0.dp,
            )
    }

    Row(
        modifier = baseModifier
            .tactileClickable(enabled = enabled, pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun QueueRowItem(
    index: Int,
    item: PlayQueueItem,
    isCurrent: Boolean,
    isPlayed: Boolean,
    isPlaying: Boolean,
    isEnded: Boolean = false,
    showDragHandle: Boolean = false,
    isDragging: Boolean = false,
    dragModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val rowShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val thumbShape = RoundedCornerShape(6.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isCurrent || isDragging) {
                    Modifier.liquidGlassShell(
                        shape = rowShape,
                        blurRadius = 14.dp,
                        elevation = if (isDragging) 8.dp else 0.dp,
                    )
                } else {
                    Modifier.clip(rowShape)
                }
            )
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showDragHandle) {
            Box(
                modifier = dragModifier
                    .size(width = 28.dp, height = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "Drag to reorder",
                    tint = if (isDragging) colors.accent else colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
        }

        Box(
            modifier = Modifier.width(24.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (isCurrent) {
                Icon(
                    imageVector = when {
                        isEnded -> Icons.Default.Replay
                        isPlaying -> Icons.Default.Audiotrack
                        else -> Icons.Default.Pause
                    },
                    contentDescription = when {
                        isEnded -> "Ended"
                        isPlaying -> "Playing"
                        else -> "Paused"
                    },
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    text = String.format(Locale.US, "%02d", index + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted.copy(alpha = if (isPlayed) 0.45f else 0.9f),
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .width(64.dp)
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(Color.Black)
                .hairlineBorder(shape = thumbShape, color = colors.hairline),
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = item.title.ifBlank { "Video" },
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isCurrent -> colors.textPrimary
                    isPlayed -> colors.textMuted
                    else -> colors.textPrimary.copy(alpha = 0.9f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.channelName,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove from queue",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
