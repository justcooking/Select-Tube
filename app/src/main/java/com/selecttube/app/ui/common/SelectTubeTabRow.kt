package com.selecttube.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTheme

/**
 * Unified, spring-animated monochrome tab row used across Feed, Playlists, and Settings.
 * Features a sliding bone-white hairline indicator and subtle haptic tick on selection.
 */
@Composable
fun SelectTubeTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return

    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorWidth = (tabWidth * 0.45f).coerceIn(28.dp, 72.dp)
            val indicatorOffset by animateDpAsState(
                targetValue   = tabWidth * safeIndex + (tabWidth - indicatorWidth) / 2f,
                animationSpec = SelectTubeMotion.snappySpring(),
                label         = "tabIndicatorOffset",
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, label ->
                        val isSelected = index == safeIndex
                        val textColor by animateColorAsState(
                            targetValue   = if (isSelected) colors.textPrimary else colors.textMuted,
                            animationSpec = SelectTubeMotion.snappySpring(),
                            label         = "tabTextColor",
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .semantics { selected = isSelected }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication        = null,
                                    role              = Role.Tab,
                                    onClick           = {
                                        if (!isSelected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTabSelected(index)
                                        }
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text     = label,
                                style    = MaterialTheme.typography.labelMedium,
                                color    = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }

                // Sliding spring indicator
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(indicatorWidth)
                        .height(2.dp)
                        .background(
                            color = colors.accent,
                            shape = RoundedCornerShape(1.dp),
                        ),
                )
            }
        }

        HorizontalDivider(
            thickness = SelectTubeSpacing.HairlineWidth,
            color     = colors.hairline,
        )
    }
}

@SelectTubePreviews
@Composable
private fun SelectTubeTabRowPreview() {
    SelectTubeTheme {
        SelectTubeTabRow(
            tabs          = listOf("All (6)", "My Playlists (2)", "YouTube (4)"),
            selectedIndex = 1,
            onTabSelected = {},
        )
    }
}
