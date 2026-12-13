package com.selecttube.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.common.CoolingOffBadgeRing
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.tactileClickable

/**
 * Pure-monochrome settings toggle row with hairline framing, tactile press physics,
 * haptic feedback, and TalkBack stateDescription semantics.
 */
@Composable
fun MonochromeControlToggle(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(SelectTubeRadius.Thumbnail)

    Surface(
        shape    = shape,
        color    = colors.surface1,
        modifier = modifier
            .fillMaxWidth()
            .hairlineBorder(
                shape = shape,
                color = if (checked) colors.hairlineStrong else colors.hairline,
            )
            .semantics(mergeDescendants = true) {
                stateDescription = if (checked) "Enabled" else "Disabled"
            }
            .tactileClickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
    ) {
        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            Row(
                modifier          = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier         = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(SelectTubeRadius.Input))
                        .background(if (checked) colors.surface3 else colors.surface2)
                        .hairlineBorder(RoundedCornerShape(SelectTubeRadius.Input), colors.hairline),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector        = icon,
                        contentDescription = null,
                        tint               = if (checked) colors.accent else colors.textMuted,
                        modifier           = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text  = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text  = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Switch(
                checked         = checked,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor    = colors.onAccent,
                    checkedTrackColor    = colors.accent,
                    uncheckedThumbColor  = colors.textMuted,
                    uncheckedTrackColor  = colors.surface0,
                    uncheckedBorderColor = colors.hairlineStrong,
                ),
            )
        }
    }
}

/**
 * Quiet monochrome status pill (`ACTIVE` / `PENDING`) for channel & playlist rows.
 */
@Composable
fun MonochromeStatusPill(
    label: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val shape = RoundedCornerShape(SelectTubeRadius.Badge)

    Surface(
        shape    = shape,
        color    = if (isActive) colors.surface3 else colors.surface1,
        modifier = modifier.hairlineBorder(
            shape = shape,
            color = if (isActive) colors.hairlineStrong else colors.hairline,
        ),
    ) {
        Text(
            text     = label.uppercase(),
            style    = SelectTubeTextStyles.SectionHeader,
            color    = if (isActive) colors.textPrimary else colors.textMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@SelectTubePreviews
@Composable
private fun MonochromeSettingsComponentsPreview() {
    SelectTubeTheme {
        Surface(color = SelectTubeTheme.colors.surface0) {
            Column(
                modifier            = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MonochromeControlToggle(
                    icon            = Icons.Default.Bedtime,
                    title           = "Bedtime Schedule",
                    subtitle        = "Pauses playback between 9:00 PM and 7:00 AM",
                    checked         = true,
                    onCheckedChange = {},
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonochromeStatusPill(label = "Active", isActive = true)
                    CoolingOffBadgeRing(remainingLabel = "1h 18m")
                }
            }
        }
    }
}
