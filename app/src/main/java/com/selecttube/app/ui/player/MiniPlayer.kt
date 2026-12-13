package com.selecttube.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.playback.PlaybackState
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder

/**
 * Floating monochrome mini-player capsule designed to sit seamlessly above the FloatingDock.
 * Features a 0.5dp hairline border, 2dp bone-white progress hairline, haptic feedback,
 * and swipe-up-to-expand gesture.
 */
@Composable
fun MiniPlayer(
    playbackState: PlaybackState,
    player: ExoPlayer,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = playbackState.playbackInfo ?: return
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    val draggableState = rememberDraggableState { delta ->
        accumulatedDrag += delta
        if (accumulatedDrag < -20f) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onExpand()
            accumulatedDrag = 0f
        }
    }

    val capsuleShape = RoundedCornerShape(18.dp)
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Input)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Surface(
            onClick         = onExpand,
            shape           = capsuleShape,
            color           = colors.surface1.copy(alpha = 0.96f),
            shadowElevation = 10.dp,
            modifier        = Modifier
                .fillMaxWidth()
                .hairlineBorder(shape = capsuleShape, color = colors.hairlineStrong)
                .draggable(
                    state         = draggableState,
                    orientation   = Orientation.Vertical,
                    onDragStopped = { accumulatedDrag = 0f },
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier          = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Hairline-framed live preview / thumbnail
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(48.dp)
                            .clip(thumbShape)
                            .background(Color.Black)
                            .hairlineBorder(shape = thumbShape, color = colors.hairline),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!info.thumbnailUrl.isNullOrBlank()) {
                            val req = remember(info.thumbnailUrl) {
                                ImageRequest.Builder(context)
                                    .data(info.thumbnailUrl)
                                    .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                                    .build()
                            }
                            AsyncImage(
                                model              = req,
                                contentDescription = null,
                                contentScale       = ContentScale.Crop,
                                modifier           = Modifier.fillMaxSize(),
                            )
                        }

                        if (!playbackState.isBackgroundOnly) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        this.player = player
                                        useController = false
                                    }
                                },
                                update = { playerView ->
                                    if (playerView.player != player) {
                                        playerView.player = player
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        if (playbackState.isResolving || playbackState.isBuffering) {
                            Box(
                                modifier         = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier    = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color       = colors.accent,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Title & Channel
                    Column(
                        modifier            = Modifier
                            .weight(1f)
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text     = info.title.ifBlank { "Playing video" },
                            style    = MaterialTheme.typography.titleSmall,
                            color    = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (info.channelName.isNotBlank()) {
                            Text(
                                text     = info.channelName,
                                style    = MaterialTheme.typography.bodySmall,
                                color    = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Play / Pause (48dp target)
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePlayPause()
                        },
                        modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                    ) {
                        Icon(
                            imageVector        = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint               = colors.textPrimary,
                            modifier           = Modifier.size(24.dp),
                        )
                    }

                    // Close (48dp target)
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClose()
                        },
                        modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                    ) {
                        Icon(
                            imageVector        = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint               = colors.textMuted,
                            modifier           = Modifier.size(20.dp),
                        )
                    }
                }

                // Bottom 2dp monochrome progress hairline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(colors.hairline),
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = progress)
                                .fillMaxHeight()
                                .background(colors.accent),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}
