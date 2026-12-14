package com.selecttube.app.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeTheme

private val OverlayPillBg = Color(0x8C000000) // 55% black
private val OverlayPillShape = RoundedCornerShape(16.dp)

/**
 * Unified top-overlay pill for video player controls (`CC`, `1x`, `Default`, `720p`, Queue badge, Fullscreen).
 * Strict `32.dp` height, `16.dp` pill radius, `12.dp` horizontal padding, `#8C000000` fill.
 */
@Composable
fun PlayerTopOverlayPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = OverlayPillBg,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier              = modifier
            .height(32.dp)
            .clip(OverlayPillShape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment     = Alignment.CenterVertically,
        content               = content,
    )
}

/**
 * Unified icon-only (or icon + label) top-overlay pill matching [PlayerTopOverlayPill] geometry.
 */
@Composable
fun PlayerTopOverlayIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    tint: Color = Color(0xFFF2F0EB),
    containerColor: Color = OverlayPillBg,
) {
    PlayerTopOverlayPill(
        onClick        = onClick,
        modifier       = modifier,
        containerColor = containerColor,
    ) {
        Icon(
            imageVector        = icon,
            contentDescription = contentDescription,
            tint               = tint,
            modifier           = Modifier.size(16.dp),
        )
        if (!label.isNullOrBlank()) {
            Text(
                text       = label,
                style      = MaterialTheme.typography.labelMedium,
                fontSize   = 12.sp,
                fontWeight = FontWeight.Medium,
                color      = tint,
                maxLines   = 1,
                softWrap   = false,
                overflow   = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Horizontally aligned container for top video overlay controls with strict `8.dp` spacing
 * along a single vertical center axis.
 */
@Composable
fun PlayerTopOverlayControlGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier              = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment     = Alignment.CenterVertically,
        content               = content,
    )
}

@SelectTubePreviews
@Composable
private fun PlayerTopOverlayControlsPreview() {
    SelectTubeTheme {
        Box(
            modifier = Modifier
                .background(Color(0xFF1A1A1A))
                .padding(12.dp),
        ) {
            PlayerTopOverlayControlGroup {
                PlayerTopOverlayIconPill(
                    icon               = Icons.Default.ClosedCaption,
                    contentDescription = "Captions",
                    onClick            = {},
                )
                PlayerTopOverlayIconPill(
                    icon               = Icons.Default.Speed,
                    contentDescription = "Speed",
                    label              = "1x",
                    onClick            = {},
                )
                PlayerTopOverlayPill(onClick = {}) {
                    Text(
                        text     = "720p",
                        style    = MaterialTheme.typography.labelMedium,
                        color    = Color(0xFFF2F0EB),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                PlayerTopOverlayIconPill(
                    icon               = Icons.Default.Fullscreen,
                    contentDescription = "Fullscreen",
                    onClick            = {},
                )
            }
        }
    }
}
