package com.selecttube.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.tactileClickable

data class VideoActionTarget(
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelId: String = "",
    val thumbnailUrl: String?,
    val durationSeconds: Long = 0L,
    val resumePositionMs: Long = 0L,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoActionBottomSheet(
    video: VideoActionTarget,
    isCurrentlyPlaying: Boolean,
    onDismiss: () -> Unit,
    onPlayInPlayer: () -> Unit,
    onPlayInBackground: () -> Unit,
    onPlayNext: () -> Unit,
    onEnqueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Input)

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
                .padding(vertical = 14.dp),
        ) {
            // Hairline-framed video header preview
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier         = Modifier
                        .width(100.dp)
                        .aspectRatio(16f / 9f)
                        .clip(thumbShape)
                        .background(Color.Black)
                        .hairlineBorder(shape = thumbShape, color = colors.hairline),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!video.thumbnailUrl.isNullOrBlank()) {
                        val req = remember(video.thumbnailUrl) {
                            ImageRequest.Builder(context)
                                .data(video.thumbnailUrl)
                                .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                                .build()
                        }
                        AsyncImage(
                            model              = req,
                            contentDescription = video.title,
                            modifier           = Modifier.size(width = 100.dp, height = 56.dp),
                            contentScale       = ContentScale.Crop,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text     = video.title,
                        style    = MaterialTheme.typography.titleSmall,
                        color    = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text     = video.channelName,
                        style    = MaterialTheme.typography.bodySmall,
                        color    = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(
                modifier  = Modifier.padding(vertical = 8.dp),
                thickness = SelectTubeSpacing.HairlineWidth,
                color     = colors.hairline,
            )

            ActionMenuItem(
                icon    = Icons.Default.PlayArrow,
                title   = "Play in player",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayInPlayer()
                    onDismiss()
                },
            )

            ActionMenuItem(
                icon    = Icons.Default.Headphones,
                title   = "Play in background",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayInBackground()
                    onDismiss()
                },
            )

            if (isCurrentlyPlaying) {
                ActionMenuItem(
                    icon    = Icons.Default.PlaylistPlay,
                    title   = "Play next",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayNext()
                        onDismiss()
                    },
                )
                ActionMenuItem(
                    icon    = Icons.Default.PlaylistAdd,
                    title   = "Add to queue",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEnqueue()
                        onDismiss()
                    },
                )
            } else {
                ActionMenuItem(
                    icon    = Icons.Default.PlaylistAdd,
                    title   = "Enqueue",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEnqueue()
                        onDismiss()
                    },
                )
            }

            ActionMenuItem(
                icon    = Icons.Default.BookmarkAdd,
                title   = "Add to playlist",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAddToPlaylist()
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun ActionMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector        = icon,
            contentDescription = null,
            tint               = colors.textSecondary,
            modifier           = Modifier.size(22.dp),
        )
        Text(
            text  = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
    }
}
