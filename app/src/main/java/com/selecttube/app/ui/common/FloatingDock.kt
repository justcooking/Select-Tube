package com.selecttube.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.player.LocalPlayerCollapseProgress
import com.selecttube.app.ui.player.PlayerMorphConstants
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.matteGlass
import com.selecttube.app.ui.theme.pressScale

data class DockDestination(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

private val OverlaySurfaceDark = Color(0xEB161618) // ~92% opacity high-contrast dark surface
private val OverlayBorderStroke = Color(0x1AFFFFFF) // 10% white border stroke

/**
 * Slim floating high-contrast dark bottom navigation pill.
 *
 * Syncs vertically with the player morph (`p = 0.45f..1f`, translating from `+90.dp` down to `0f`)
 * purely inside `Modifier.graphicsLayer` for zero-recomposition 60fps motion.
 */
@Composable
fun FloatingDock(
    destinations: List<DockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val collapseProgressState = LocalPlayerCollapseProgress.current
    val slideOffsetPx = with(density) { PlayerMorphConstants.BottomNavSlideOffset.toPx() }
    val dockShape = RoundedCornerShape(SelectTubeRadius.Dock)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = collapseProgressState.floatValue.coerceIn(0f, 1f)
                val slideFraction = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                translationY = slideOffsetPx * (1f - slideFraction)
                alpha = slideFraction
            }
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.45f to colors.surface0.copy(alpha = 0.82f),
                    1.0f to colors.surface0,
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .shadow(elevation = 8.dp, shape = dockShape, clip = false)
                .clip(dockShape)
                .background(OverlaySurfaceDark)
                .border(width = 1.dp, color = OverlayBorderStroke, shape = dockShape)
                .padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val itemShape = RoundedCornerShape(SelectTubeRadius.Dock - 4.dp)

                val containerColor by animateColorAsState(
                    targetValue   = if (isSelected) colors.surface3 else Color.Transparent,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label         = "dockItemBg",
                )
                val contentColor by animateColorAsState(
                    targetValue   = if (isSelected) colors.accent else colors.textMuted,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label         = "dockItemFg",
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(interactionSource = interactionSource, pressedScale = 0.95f)
                        .clip(itemShape)
                        .background(containerColor)
                        .then(
                            if (isSelected) Modifier.hairlineBorder(itemShape, colors.hairline)
                            else Modifier
                        )
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication        = null,
                            role              = Role.Tab,
                            onClick           = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                        )
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment     = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector        = dest.icon,
                        contentDescription = dest.label,
                        tint               = contentColor,
                        modifier           = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text     = dest.label,
                        style    = MaterialTheme.typography.labelSmall,
                        color    = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Adaptive monochrome navigation rail for tablets, foldables, and landscape phones (>= 600dp).
 */
@Composable
fun SelectTubeNavRail(
    destinations: List<DockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(84.dp)
                .fillMaxHeight()
                .background(colors.surface0)
                .padding(vertical = 20.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            destinations.forEachIndexed { index, dest ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val itemShape = RoundedCornerShape(14.dp)

                val fgColor by animateColorAsState(
                    targetValue   = if (isSelected) colors.accent else colors.textMuted,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label         = "railFg",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(interactionSource = interactionSource, pressedScale = 0.95f)
                        .then(
                            if (isSelected) Modifier.matteGlass(itemShape, elevated = false)
                            else Modifier.clip(itemShape)
                        )
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication        = null,
                            role              = Role.Tab,
                            onClick           = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                        )
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector        = dest.icon,
                        contentDescription = dest.label,
                        tint               = fgColor,
                        modifier           = Modifier.size(21.dp),
                    )
                    Text(
                        text     = dest.label,
                        style    = MaterialTheme.typography.labelSmall,
                        color    = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(colors.accent),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(0.5.dp)
                .fillMaxHeight()
                .background(colors.hairline),
        )
    }
}

@SelectTubePreviews
@Composable
private fun FloatingDockPreview() {
    SelectTubeTheme {
        FloatingDock(
            destinations = listOf(
                DockDestination("Feed", Icons.Default.Subscriptions),
                DockDestination("Playlists", Icons.Default.PlaylistPlay, badgeCount = 4),
                DockDestination("Recents", Icons.Default.History, badgeCount = 12),
            ),
            selectedIndex = 0,
            onSelect      = {},
        )
    }
}
