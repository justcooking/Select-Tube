package com.selecttube.app.ui.player

import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.selecttube.app.R
import com.selecttube.app.playback.PlaybackState
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.tactileClickable

private val MiniPlayerSurfaceDark = Color(0xEB161618) // ~92% opacity high-contrast dark surface
private val MiniPlayerBorderStroke = Color(0x1AFFFFFF)

/**
 * Floating high-contrast dark industrial mini-player capsule.
 * Strict geometry: `66.dp` height, `14.dp` corner radius, `96.dp × 54.dp` (`8.dp` radius,
 * `6.dp` start/vertical margin) video preview rect, `#EB161618` fill, `1.dp` `#1AFFFFFF` border.
 */
@Composable
fun IndustrialMiniPlayerCapsule(
    title: String,
    channelName: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    videoPreviewSlot: (@Composable BoxScope.() -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val capsuleShape = RoundedCornerShape(PlayerMorphConstants.MiniPlayerCornerRadius)
    val thumbShape = RoundedCornerShape(PlayerMorphConstants.MiniVideoCornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PlayerMorphConstants.MiniPlayerHeight)
            .shadow(elevation = 8.dp, shape = capsuleShape, clip = false)
            .clip(capsuleShape)
            .background(MiniPlayerSurfaceDark)
            .border(width = 1.dp, color = MiniPlayerBorderStroke, shape = capsuleShape)
            .tactileClickable(pressedScale = 0.985f, onClick = onExpand),
    ) {
        Row(
            modifier          = Modifier
                .fillMaxSize()
                .padding(start = PlayerMorphConstants.MiniVideoInset, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier         = Modifier
                    .width(PlayerMorphConstants.MiniVideoWidth)
                    .height(PlayerMorphConstants.MiniVideoHeight)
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
                        model              = req,
                        contentDescription = null,
                        contentScale       = ContentScale.Crop,
                        modifier           = Modifier.fillMaxSize(),
                    )
                }

                videoPreviewSlot?.invoke(this)

                if (isBuffering) {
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

            Column(
                modifier            = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text     = title.ifBlank { "Playing video" },
                    style    = MaterialTheme.typography.titleSmall,
                    color    = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (channelName.isNotBlank()) {
                    Text(
                        text     = channelName,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
                modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
            ) {
                Icon(
                    imageVector        = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint               = colors.textPrimary,
                    modifier           = Modifier.size(22.dp),
                )
            }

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
                    modifier           = Modifier.size(19.dp),
                )
            }
        }

        // Razor-thin 2dp warm-bone progress hairline clipped cleanly at the bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.BottomCenter)
                .background(colors.hairline),
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(colors.accent),
                )
            }
        }
    }
}

/**
 * Floating high-contrast mini-player capsule using TextureView-backed Media3 PlayerView.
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
    val haptic = LocalHapticFeedback.current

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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = PlayerMorphConstants.MiniPlayerHorizontalMargin, vertical = 6.dp),
    ) {
        IndustrialMiniPlayerCapsule(
            title             = info.title,
            channelName       = info.channelName,
            thumbnailUrl      = info.thumbnailUrl,
            isPlaying         = playbackState.isPlaying,
            isBuffering       = playbackState.isResolving || playbackState.isBuffering,
            progress          = progress,
            onExpand          = onExpand,
            onTogglePlayPause = onTogglePlayPause,
            onClose           = onClose,
            modifier          = Modifier.draggable(
                state         = draggableState,
                orientation   = Orientation.Vertical,
                onDragStopped = { accumulatedDrag = 0f },
            ),
            videoPreviewSlot  = if (!playbackState.isBackgroundOnly) {
                {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.player_texture_view, null) as PlayerView).apply {
                                this.player = player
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
            } else null,
        )

        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@SelectTubePreviews
@Composable
private fun IndustrialMiniPlayerPreview() {
    SelectTubeTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(SelectTubeTheme.colors.surface0)
                .padding(12.dp),
        ) {
            IndustrialMiniPlayerCapsule(
                title             = "Dieter Rams & Quiet Hardware",
                channelName       = "Industrial Archive",
                thumbnailUrl      = null,
                isPlaying         = true,
                isBuffering       = false,
                progress          = 0.38f,
                onExpand          = {},
                onTogglePlayPause = {},
                onClose           = {},
            )
        }
    }
}
