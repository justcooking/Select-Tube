package com.selecttube.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.pressScale

data class DockDestination(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
)

/**
 * Slim floating monochrome pill dock replacing the bulky default Material 3 NavigationBar.
 * Sits cleanly above the system navigation bar with a 0.5dp hairline border and spring press physics.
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
    val dockShape = RoundedCornerShape(SelectTubeRadius.Dock)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape           = dockShape,
            color           = colors.surface1.copy(alpha = 0.94f),
            shadowElevation = 12.dp,
            modifier        = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .hairlineBorder(shape = dockShape, color = colors.hairlineStrong),
        ) {
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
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
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment     = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector        = dest.icon,
                            contentDescription = dest.label,
                            tint               = contentColor,
                            modifier           = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text     = dest.label,
                            style    = MaterialTheme.typography.labelSmall,
                            color    = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (dest.badgeCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text     = dest.badgeCount.toString(),
                                style    = MaterialTheme.typography.labelSmall,
                                color    = if (isSelected) colors.textSecondary else colors.textMuted.copy(alpha = 0.7f),
                                maxLines = 1,
                            )
                        }
                    }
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

                val bgColor by animateColorAsState(
                    targetValue   = if (isSelected) colors.surface2 else Color.Transparent,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label         = "railBg",
                )
                val fgColor by animateColorAsState(
                    targetValue   = if (isSelected) colors.accent else colors.textMuted,
                    animationSpec = SelectTubeMotion.snappySpring(),
                    label         = "railFg",
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(interactionSource = interactionSource, pressedScale = 0.95f)
                        .clip(itemShape)
                        .background(bgColor)
                        .then(
                            if (isSelected) Modifier.hairlineBorder(itemShape, colors.hairlineStrong)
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
