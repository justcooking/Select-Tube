package com.selecttube.app.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.selecttube.app.data.db.LocalPlaylistVideoEntity
import com.selecttube.app.playback.PlayQueueItem
import com.selecttube.app.ui.common.LiquidGlassDestructivePillButton
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.RenameVideoSheet
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.LiquidGlassTextField
import com.selecttube.app.ui.common.WatchProgressOverlay
import com.selecttube.app.ui.common.WatchProgressViewModel
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassVideoPill
import com.selecttube.app.ui.theme.tactileClickable
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalPlaylistScreen(
    onNavigateBack: () -> Unit,
    onPlayVideo: (videoId: String, title: String, channelName: String, thumbnailUrl: String?, startPositionMs: Long) -> Unit,
    onPlayAll: (List<PlayQueueItem>) -> Unit,
    onPlayBackground: (videoId: String, title: String, channelName: String, thumbnailUrl: String?) -> Unit,
    viewModel: LocalPlaylistViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val titleOverrides by viewModel.titleOverrides.collectAsStateWithLifecycle()
    var activeRenameTarget by remember { mutableStateOf< Pair<String, String>? >(null) }
    val watchProgressViewModel: WatchProgressViewModel = hiltViewModel()
    val watchProgress by watchProgressViewModel.progress.collectAsStateWithLifecycle()

    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onNavigateBack()
        }
    }

    if (showRenameDialog) {
        LiquidGlassDialog(
            onDismissRequest = { showRenameDialog = false },
            icon = Icons.Default.Edit,
            title = "Rename Playlist",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { showRenameDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = "Save",
                        height = 42.dp,
                        enabled = renameInput.isNotBlank(),
                        onClick = {
                            viewModel.renamePlaylist(renameInput)
                            showRenameDialog = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            LiquidGlassTextField(
                value = renameInput,
                onValueChange = { renameInput = it },
                placeholder = "Playlist name",
                imeAction = ImeAction.Done,
                onImeAction = {
                    if (renameInput.isNotBlank()) {
                        viewModel.renamePlaylist(renameInput)
                        showRenameDialog = false
                    }
                },
            )
        }
    }

    if (showDeleteConfirm) {
        LiquidGlassDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = Icons.Default.Delete,
            iconTint = colors.destructive,
            title = "Delete Playlist?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { showDeleteConfirm = false },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassDestructivePillButton(
                        text = "Delete",
                        height = 42.dp,
                        onClick = {
                            showDeleteConfirm = false
                            viewModel.deletePlaylist()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = "Delete '${uiState.playlist?.name}'? This cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }

    activeRenameTarget?.let { (videoId, originalTitle) ->
        RenameVideoSheet(
            videoTitle = titleOverrides[videoId] ?: originalTitle,
            originalTitle = originalTitle,
            hasCustomTitle = videoId in titleOverrides,
            onSave = { viewModel.renameVideo(videoId, it, originalTitle); activeRenameTarget = null },
            onReset = { viewModel.resetVideoTitle(videoId); activeRenameTarget = null },
            onDismiss = { activeRenameTarget = null },
        )
    }

    Scaffold(
        containerColor = colors.surface0,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.playlist?.name ?: "Playlist",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                },
                navigationIcon = {
                    LiquidGlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onNavigateBack,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        LiquidGlassIconButton(
                            icon = Icons.Default.MoreVert,
                            contentDescription = "More",
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = { showMenu = true },
                        )
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            containerColor = colors.glassSurfaceStrong,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename", color = colors.textPrimary) },
                                onClick = {
                                    showMenu = false
                                    renameInput = uiState.playlist?.name.orEmpty()
                                    showRenameDialog = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null, tint = colors.textSecondary)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Playlist", color = colors.destructive) },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = colors.destructive)
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface0,
                ),
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp)
            }
        } else if (videos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp)
                    .padding(bottom = 96.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidGlassEmptyMedallion(
                        icon = Icons.Default.PlaylistPlay,
                        size = 72.dp,
                        iconSize = 30.dp,
                        iconTint = colors.textPrimary,
                    )
                    Text(
                        text = "Playlist is Empty",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Add videos by tapping the 3 dots (⋮) on any video or long-pressing a video card.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(bottom = 112.dp),
            ) {
                item(key = "header_actions") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "SAVED VIDEOS · ${videos.size}",
                            style = SelectTubeTextStyles.SectionHeader,
                            color = colors.textMuted,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LiquidGlassPrimaryPillButton(
                                text = "Play All",
                                icon = Icons.Default.PlayArrow,
                                height = 44.dp,
                                onClick = {
                                    val queueItems = videos.map { v ->
                                        PlayQueueItem(
                                            videoId = v.videoId,
                                            title = v.title,
                                            channelName = v.channelName,
                                            thumbnailUrl = v.thumbnailUrl,
                                            durationSeconds = v.durationSeconds,
                                            startPositionMs = watchProgress[v.videoId]?.resumePositionMs ?: 0L,
                                        )
                                    }
                                    onPlayAll(queueItems)
                                },
                                modifier = Modifier.weight(1f),
                            )

                            LiquidGlassSecondaryPillButton(
                                text = "Background",
                                icon = Icons.Default.Headphones,
                                height = 44.dp,
                                onClick = {
                                    val first = videos.firstOrNull() ?: return@LiquidGlassSecondaryPillButton
                                    onPlayBackground(first.videoId, first.title, first.channelName, first.thumbnailUrl)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = SelectTubeSpacing.HairlineWidth,
                        color = colors.hairline,
                    )
                }

                itemsIndexed(videos, key = { _, v -> v.videoId }) { index, video ->
                    LocalPlaylistVideoRow(
                        index = index + 1,
                        video = video,
                        titleOverrides = titleOverrides,
                        progress = watchProgress[video.videoId],
                        onClick = {
                            onPlayVideo(
                                video.videoId,
                                video.title,
                                video.channelName,
                                video.thumbnailUrl,
                                watchProgress[video.videoId]?.resumePositionMs ?: 0L,
                            )
                        },
                        onRename = { activeRenameTarget = video.videoId to video.title },
                        onRemove = { viewModel.removeVideo(video.videoId) },
                    )
                    HorizontalDivider(
                        thickness = SelectTubeSpacing.HairlineWidth,
                        color = colors.hairline,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalPlaylistVideoRow(
    index: Int,
    video: LocalPlaylistVideoEntity,
    titleOverrides: Map<String, String>,
    progress: com.selecttube.app.data.repository.WatchProgress?,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val thumbShape = RoundedCornerShape(8.dp)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = String.format(Locale.US, "%02d", index),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.textMuted,
            modifier = Modifier.width(26.dp),
        )

        Box(
            modifier = Modifier
                .width(114.dp)
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(colors.surface1)
                .hairlineBorder(thumbShape, colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (!video.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (progress?.isWatched == true) 0.68f else 1f),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PlayCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = colors.textMuted,
                )
            }

            if (video.durationSeconds > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .liquidGlassVideoPill(badgeShape, showTopCaustic = false)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = formatDuration(video.durationSeconds),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color(0xFFF2F0EB),
                    )
                }
            }
            WatchProgressOverlay(progress)
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleOverrides[video.videoId] ?: video.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = video.channelName,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onRename,
            modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Rename",
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Remove",
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatDuration(durationSeconds: Long): String {
    if (durationSeconds <= 0) return ""
    val hours = durationSeconds / 3600
    val minutes = (durationSeconds % 3600) / 60
    val seconds = durationSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
