package com.selecttube.app.ui.common

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder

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
    hasCustomTitle: Boolean = false,
    onRename: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Input)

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
                .padding(bottom = 14.dp),
        ) {
            // Hairline-framed video header preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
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
                            model = req,
                            contentDescription = video.title,
                            modifier = Modifier.size(width = 104.dp, height = 58.dp),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = video.channelName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = SelectTubeSpacing.HairlineWidth,
                color = colors.hairline,
            )

            LiquidGlassSheetRow(
                icon = Icons.Default.PlayArrow,
                title = "Play in player",
                tint = colors.accent,
                onClick = {
                    onPlayInPlayer()
                    onDismiss()
                },
            )

            LiquidGlassSheetRow(
                icon = Icons.Default.Headphones,
                title = "Play in background",
                onClick = {
                    onPlayInBackground()
                    onDismiss()
                },
            )

            if (isCurrentlyPlaying) {
                LiquidGlassSheetRow(
                    icon = Icons.Default.PlaylistPlay,
                    title = "Play next",
                    onClick = {
                        onPlayNext()
                        onDismiss()
                    },
                )
                LiquidGlassSheetRow(
                    icon = Icons.Default.PlaylistAdd,
                    title = "Add to queue",
                    onClick = {
                        onEnqueue()
                        onDismiss()
                    },
                )
            } else {
                LiquidGlassSheetRow(
                    icon = Icons.Default.PlaylistAdd,
                    title = "Enqueue",
                    onClick = {
                        onEnqueue()
                        onDismiss()
                    },
                )
            }

            LiquidGlassSheetRow(
                icon = Icons.Default.BookmarkAdd,
                title = "Add to playlist",
                onClick = {
                    onAddToPlaylist()
                    onDismiss()
                },
            )

            if (onRename != null) {
                LiquidGlassSheetRow(
                    icon = Icons.Default.Edit,
                    title = if (hasCustomTitle) "Edit custom title" else "Rename video",
                    onClick = {
                        onRename()
                        onDismiss()
                    },
                )
            }
        }
    }
}
