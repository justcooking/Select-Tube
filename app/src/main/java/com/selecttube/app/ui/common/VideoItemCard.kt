package com.selecttube.app.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlass
import com.selecttube.app.ui.theme.pressScale
import com.selecttube.app.data.repository.WatchProgress

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoItemCard(
    title: String,
    channelName: String,
    thumbnailUrl: String?,
    durationSeconds: Long,
    uploadDateText: String? = null,
    watchProgress: WatchProgress? = null,
    onClick: () -> Unit,
    onMoreOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource = interactionSource)
            .semantics(mergeDescendants = true) {}
            .combinedClickable(
                interactionSource = interactionSource,
                indication        = null,
                onClick           = onClick,
                onLongClick       = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMoreOptions()
                },
            )
            .padding(horizontal = SelectTubeSpacing.Lg),
    ) {
        // ── 16:9 Hairline-Framed Thumbnail ──────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(colors.surface1)
                .hairlineBorder(shape = thumbShape, color = colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (!thumbnailUrl.isNullOrBlank()) {
                val request = remember(thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(thumbnailUrl)
                        .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                        .build()
                }
                AsyncImage(
                    model              = request,
                    contentDescription = title,
                    modifier           = Modifier
                        .fillMaxSize()
                        .alpha(if (watchProgress?.isWatched == true) 0.68f else 1f),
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

            if (durationSeconds > 0 || watchProgress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.42f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f)),
                            ),
                        ),
                )
            }

            // Liquid-glass monospace duration pill
            if (durationSeconds > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .liquidGlass(shape = badgeShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text  = formatDuration(durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF2F0EB),
                    )
                }
            }

            // Monochrome bone-white watch progress hairline
            WatchProgressOverlay(watchProgress)
        }

        // ── Metadata Row (48dp accessible hit target for MoreVert) ──────────
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
            ) {
                Text(
                    text     = title,
                    style    = MaterialTheme.typography.titleSmall,
                    color    = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = buildString {
                    append(channelName)
                    if (!uploadDateText.isNullOrBlank()) append(" · $uploadDateText")
                }
                Text(
                    text     = subtitle,
                    style    = MaterialTheme.typography.bodySmall,
                    color    = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick  = onMoreOptions,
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
    }
}

@Composable
fun BoxScope.WatchProgressOverlay(
    progress: WatchProgress?,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val watchProgress = progress ?: return
    if (watchProgress.fraction > 0f) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.BottomCenter)
                .background(colors.textMuted.copy(alpha = 0.55f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (watchProgress.isWatched) 1f else watchProgress.fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(colors.textPrimary),
            )
        }
    }
    if (watchProgress.isWatched) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(SelectTubeRadius.Badge))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            Text(
                text = "WATCHED",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
            )
        }
    }
}

internal fun formatDuration(durationSeconds: Long): String {
    if (durationSeconds <= 0) return ""
    val hours   = durationSeconds / 3600
    val minutes = (durationSeconds % 3600) / 60
    val seconds = durationSeconds % 60
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%d:%02d", minutes, seconds)
    }
}

@SelectTubePreviews
@Composable
private fun VideoItemCardPreview() {
    SelectTubeTheme {
        VideoItemCard(
            title           = "Dieter Rams & The Architecture of Quiet Hardware",
            channelName     = "Industrial Archive",
            thumbnailUrl    = null,
            durationSeconds = 1482L,
            uploadDateText  = "3 hours ago",
            watchProgress   = WatchProgress(25_200L, 60_000L, 0.42f, false),
            onClick         = {},
            onMoreOptions   = {},
            modifier        = Modifier.padding(vertical = 12.dp),
        )
    }
}
