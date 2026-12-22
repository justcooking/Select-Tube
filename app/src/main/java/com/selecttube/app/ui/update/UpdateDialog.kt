package com.selecttube.app.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.selecttube.app.data.update.AppReleaseInfo
import com.selecttube.app.data.update.UpdateState
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import java.io.File
import java.util.Locale

@Composable
fun UpdateDialog(
    state: UpdateState,
    onDismiss: () -> Unit,
    onDownload: (AppReleaseInfo) -> Unit,
    onInstall: (File) -> Unit,
    onRetry: () -> Unit,
) {
    val colors = SelectTubeTheme.colors

    when (state) {
        is UpdateState.UpdateAvailable -> {
            LiquidGlassDialog(
                onDismissRequest = onDismiss,
                icon = Icons.Default.SystemUpdate,
                title = "New Version Available",
                buttons = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassSecondaryPillButton(
                            text = "Later",
                            height = 42.dp,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidGlassPrimaryPillButton(
                            text = "Update",
                            icon = Icons.Default.Download,
                            height = 42.dp,
                            onClick = { onDownload(state.release) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface2)
                            .hairlineBorder(CircleShape, colors.hairlineStrong)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "v${state.release.versionName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                    }
                    if (state.release.apkSizeBytes > 0) {
                        Text(
                            text = formatBytes(state.release.apkSizeBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                Text(
                    text = "WHAT'S NEW",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )

                val notesShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .clip(notesShape)
                        .background(colors.surface0.copy(alpha = if (colors.isLight) 0.55f else 0.45f))
                        .hairlineBorder(notesShape, colors.hairline)
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = state.release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        is UpdateState.Downloading -> {
            LiquidGlassDialog(
                onDismissRequest = { /* Do not dismiss while downloading */ },
                properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
                icon = Icons.Default.Download,
                title = "Downloading Update...",
            ) {
                LinearProgressIndicator(
                    progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = colors.accent,
                    trackColor = colors.surface2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${state.progressPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    if (state.totalBytes > 0) {
                        Text(
                            text = "${formatBytes(state.downloadedBytes)} / ${formatBytes(state.totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                Text(
                    text = "Please keep the app open while the update downloads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        is UpdateState.ReadyToInstall -> {
            LiquidGlassDialog(
                onDismissRequest = onDismiss,
                icon = Icons.Default.InstallMobile,
                title = "Update Ready to Install",
                buttons = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassSecondaryPillButton(
                            text = "Later",
                            height = 42.dp,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidGlassPrimaryPillButton(
                            text = "Install",
                            icon = Icons.Default.InstallMobile,
                            height = 42.dp,
                            onClick = { onInstall(state.apkFile) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            ) {
                Text(
                    text = "Select Tube v${state.release.versionName} is downloaded. Tap below to complete the update.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        is UpdateState.Error -> {
            LiquidGlassDialog(
                onDismissRequest = onDismiss,
                icon = Icons.Default.ErrorOutline,
                iconTint = colors.destructive,
                title = "Update Failed",
                buttons = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassSecondaryPillButton(
                            text = "Close",
                            height = 42.dp,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidGlassPrimaryPillButton(
                            text = "Retry",
                            height = 42.dp,
                            onClick = onRetry,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            ) {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        else -> {
            // Idle, Checking, UpToDate -> No dialog needed
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
        else -> "$bytes B"
    }
}
