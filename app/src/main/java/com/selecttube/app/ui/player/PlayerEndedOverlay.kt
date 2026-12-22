package com.selecttube.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.liquidGlassVideoPill
import com.selecttube.app.ui.theme.tactileClickable

/**
 * Monochrome end-of-video overlay shown inside the player viewport when playback finishes
 * (and there is no next queued video to auto-advance to).
 *
 * Displays the video's thumbnail as a dimmed backdrop with a centered liquid-glass Replay pill.
 */
@Composable
fun PlayerEndedOverlay(
    thumbnailUrl: String?,
    title: String,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(SelectTubeRadius.Pill)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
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
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Cinema dim scrim so the Replay control stays crisp over bright thumbnails
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f)),
        )

        // Centered optical liquid-glass Replay pill
        Row(
            modifier = Modifier
                .liquidGlassVideoPill(
                    shape = pillShape,
                    showTopCaustic = true,
                )
                .tactileClickable(pressedScale = 0.94f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReplay()
                }
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Replay,
                contentDescription = "Replay video",
                tint = Color(0xFFF2F0EB),
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "Replay",
                style = MaterialTheme.typography.labelLarge,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF2F0EB),
            )
        }
    }
}

@SelectTubePreviews
@Composable
private fun PlayerEndedOverlayPreview() {
    SelectTubeTheme {
        Box(modifier = Modifier.size(width = 360.dp, height = 202.dp)) {
            PlayerEndedOverlay(
                thumbnailUrl = null,
                title = "Sample Video",
                onReplay = {},
            )
        }
    }
}
