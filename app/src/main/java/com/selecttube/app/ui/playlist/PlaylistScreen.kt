package com.selecttube.app.ui.playlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.playback.PlayQueueItem
import com.selecttube.app.ui.common.AddToPlaylistSheet
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.RenameVideoSheet
import com.selecttube.app.ui.common.VideoActionBottomSheet
import com.selecttube.app.ui.common.VideoActionTarget
import com.selecttube.app.ui.common.WatchProgressOverlay
import com.selecttube.app.ui.common.WatchProgressViewModel
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.liquidGlassVideoPill
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    onNavigateBack: () -> Unit,
    onVideoClick: (VideoFeedItem) -> Unit,
    onPlayAll: (List<PlayQueueItem>, Int) -> Unit = { _, _ -> },
    onPlayBackground: (VideoActionTarget) -> Unit = {},
    onPlayNext: (VideoActionTarget) -> Unit = {},
    onEnqueue: (VideoActionTarget) -> Unit = {},
    isCurrentlyPlaying: Boolean = false,
    viewModel: PlaylistViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val titleOverrides by viewModel.titleOverrides.collectAsStateWithLifecycle()
    val watchProgressViewModel: WatchProgressViewModel = hiltViewModel()
    val watchProgress by watchProgressViewModel.progress.collectAsStateWithLifecycle()

    var activeActionTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeAddToPlaylistTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeRenameTarget by remember { mutableStateOf< Pair<String, String>? >(null) }

    val assignedPlaylistIds by produceState<List<String>>(
        initialValue = emptyList(),
        key1 = activeAddToPlaylistTarget?.videoId,
    ) {
        val targetId = activeAddToPlaylistTarget?.videoId
        if (targetId != null) {
            viewModel.observeAssignedPlaylistsForVideo(targetId).collect { value = it }
        } else {
            value = emptyList()
        }
    }

    activeActionTarget?.let { target ->
        val hasCustomTitle = target.videoId in titleOverrides
        VideoActionBottomSheet(
            video = target,
            isCurrentlyPlaying = isCurrentlyPlaying,
            hasCustomTitle = hasCustomTitle,
            onDismiss = { activeActionTarget = null },
            onPlayInPlayer = {
                activeActionTarget = null
                val originalTitle = state.videos.firstOrNull { it.videoId.ifBlank { it.url } == target.videoId }?.title
                    ?: target.title
                onVideoClick(
                    VideoFeedItem(
                        videoId = target.videoId,
                        title = originalTitle,
                        channelName = target.channelName,
                        channelId = target.channelId,
                        thumbnailUrl = target.thumbnailUrl,
                        uploadDateText = null,
                        uploadTimestamp = 0L,
                        durationSeconds = target.durationSeconds,
                        url = target.videoId,
                        resumePositionMs = watchProgress[target.videoId]?.resumePositionMs ?: 0L,
                    ),
                )
            },
            onPlayInBackground = {
                activeActionTarget = null
                onPlayBackground(target)
            },
            onPlayNext = {
                activeActionTarget = null
                onPlayNext(target)
            },
            onEnqueue = {
                activeActionTarget = null
                onEnqueue(target)
            },
            onAddToPlaylist = {
                val savedTarget = target
                activeActionTarget = null
                activeAddToPlaylistTarget = savedTarget
            },
            onRename = {
                val originalTitle = state.videos.firstOrNull { it.videoId.ifBlank { it.url } == target.videoId }?.title
                    ?: target.title
                activeActionTarget = null
                activeRenameTarget = target.videoId to originalTitle
            },
        )
    }

    activeRenameTarget?.let { (videoId, originalTitle) ->
        val customTitle = titleOverrides[videoId]
        RenameVideoSheet(
            videoTitle = customTitle ?: originalTitle,
            originalTitle = originalTitle,
            hasCustomTitle = customTitle != null,
            onSave = { newTitle ->
                viewModel.renameVideo(videoId, newTitle, originalTitle)
                activeRenameTarget = null
            },
            onReset = {
                viewModel.resetVideoTitle(videoId)
                activeRenameTarget = null
            },
            onDismiss = { activeRenameTarget = null },
        )
    }

    activeAddToPlaylistTarget?.let { target ->
        AddToPlaylistSheet(
            video = target,
            playlists = localPlaylists,
            assignedPlaylistIds = assignedPlaylistIds.toSet(),
            onTogglePlaylist = { playlistId ->
                viewModel.toggleVideoInLocalPlaylist(playlistId, target)
            },
            onCreatePlaylist = { name ->
                viewModel.createLocalPlaylist(name, target)
            },
            onDismiss = { activeAddToPlaylistTarget = null },
        )
    }

    Scaffold(
        containerColor = colors.surface0,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.playlist?.name ?: viewModel.playlistNameParam.ifBlank { "Playlist" },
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface0,
                ),
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.loadPlaylist(isRefresh = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading && state.playlist == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp)
                    }
                }

                state.error != null && state.playlist == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LiquidGlassEmptyMedallion(
                                icon = Icons.Default.PlaylistPlay,
                                size = 68.dp,
                                iconSize = 28.dp,
                                iconTint = colors.destructive,
                            )
                            Text(
                                text = state.error ?: "Failed to load playlist",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = colors.textSecondary,
                            )
                            LiquidGlassPrimaryPillButton(
                                text = "Retry",
                                height = 42.dp,
                                onClick = { viewModel.loadPlaylist(isRefresh = false) },
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 112.dp),
                    ) {
                        item(key = "playlist_header") {
                            PlaylistHeaderCard(
                                state = state,
                                onPrimaryAction = {
                                    if (!state.isAllowed) {
                                        viewModel.openAddDialog()
                                    } else if (state.isActive && state.videos.isNotEmpty()) {
                                        val queueItems = state.videos.map { v ->
                                            PlayQueueItem(
                                                videoId = v.videoId.ifBlank { v.url },
                                                title = v.title,
                                                channelName = v.channelName,
                                                thumbnailUrl = v.thumbnailUrl,
                                                durationSeconds = v.durationSeconds,
                                                startPositionMs = watchProgress[v.videoId.ifBlank { v.url }]
                                                    ?.resumePositionMs ?: 0L,
                                            )
                                        }
                                        onPlayAll(queueItems, 0)
                                    }
                                },
                            )
                        }

                        if (!state.isActive && state.remainingCountdown != null) {
                            item(key = "pending_card") {
                                val cardShape = RoundedCornerShape(16.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .liquidGlassShell(cardShape, blurRadius = 18.dp, elevation = 0.dp)
                                        .padding(16.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.HourglassTop,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Playlist cooling down",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary,
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "Available in ${state.remainingCountdown}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "tracklist_header") {
                                HorizontalDivider(
                                    thickness = SelectTubeSpacing.HairlineWidth,
                                    color = colors.hairline,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "VIDEOS",
                                        style = SelectTubeTextStyles.SectionHeader,
                                        color = colors.textMuted,
                                    )
                                    Text(
                                        text = "${state.videos.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = colors.textSecondary,
                                    )
                                }
                            }

                            itemsIndexed(state.videos, key = { _, v -> v.videoId }) { index, video ->
                                val videoKey = video.videoId.ifBlank { video.url }
                                val displayTitle = titleOverrides[videoKey] ?: video.title
                                val target = remember(video, displayTitle, watchProgress[videoKey]) {
                                    VideoActionTarget(
                                        videoId = videoKey,
                                        title = displayTitle,
                                        channelName = video.channelName,
                                        channelId = video.channelId.orEmpty(),
                                        thumbnailUrl = video.thumbnailUrl,
                                        durationSeconds = video.durationSeconds,
                                        resumePositionMs = watchProgress[videoKey]
                                            ?.resumePositionMs ?: 0L,
                                    )
                                }
                                PlaylistTrackItem(
                                    index = index + 1,
                                    video = video.copy(title = displayTitle),
                                    progress = watchProgress[videoKey],
                                    isInteractive = state.isAllowed && state.isActive,
                                    onClick = {
                                        if (!state.isAllowed) {
                                            viewModel.openAddDialog()
                                        } else {
                                            val queueItems = state.videos.map { v ->
                                                PlayQueueItem(
                                                    videoId = v.videoId.ifBlank { v.url },
                                                    title = v.title,
                                                    channelName = v.channelName,
                                                    thumbnailUrl = v.thumbnailUrl,
                                                    durationSeconds = v.durationSeconds,
                                                    startPositionMs = watchProgress[v.videoId.ifBlank { v.url }]
                                                        ?.resumePositionMs ?: 0L,
                                                )
                                            }
                                            onPlayAll(queueItems, index)
                                        }
                                    },
                                    onMoreOptions = {
                                        if (state.isAllowed && state.isActive) {
                                            activeActionTarget = target
                                        } else {
                                            viewModel.openAddDialog()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showAddDialog) {
        LiquidGlassDialog(
            onDismissRequest = viewModel::dismissAddDialog,
            icon = Icons.Default.PlaylistPlay,
            title = if (state.appMode == AppMode.CHILD) "Parent Approval Required" else "Add Playlist?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = viewModel::dismissAddDialog,
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = if (state.isAdding) "Adding..." else "Add",
                        height = 42.dp,
                        enabled = !state.isAdding && (state.appMode != AppMode.CHILD || state.passwordInput.isNotBlank()),
                        onClick = viewModel::confirmAddPlaylist,
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = if (state.appMode == AppMode.CHILD) {
                    "Enter your Parent Master Password to add \"${state.playlist?.name ?: "this playlist"}\" to your library."
                } else {
                    "Add \"${state.playlist?.name ?: "this playlist"}\" to your curated playlists?"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            if (state.appMode == AppMode.CHILD) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .liquidGlassShell(RoundedCornerShape(14.dp), blurRadius = 16.dp, elevation = 0.dp)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.passwordInput.isEmpty()) {
                        Text(
                            text = "Parent Password",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                    BasicTextField(
                        value = state.passwordInput,
                        onValueChange = viewModel::onPasswordChange,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(colors.accent),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (state.addError != null) {
                Text(
                    text = state.addError ?: "",
                    color = colors.destructive,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun PlaylistHeaderCard(
    state: PlaylistUiState,
    onPrimaryAction: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val playlist = state.playlist
    val videoCount = playlist?.videoCount ?: state.videos.size.toLong()
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .hairlineBorder(thumbShape, colors.hairline)
                .background(colors.surface1),
            contentAlignment = Alignment.Center,
        ) {
            if (playlist?.thumbnailUrl != null) {
                AsyncImage(
                    model = playlist.thumbnailUrl,
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PlaylistPlay,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(48.dp),
                )
            }

            if (videoCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .liquidGlassVideoPill(badgeShape, showTopCaustic = false)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = null,
                            tint = Color(0xFFF2F0EB),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "$videoCount videos",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color(0xFFF2F0EB),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = playlist?.name.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = listOfNotNull(
                playlist?.uploaderName?.takeIf { it.isNotBlank() },
                if (videoCount > 0) "$videoCount videos" else null,
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            !state.isAllowed && state.playlist != null -> {
                LiquidGlassPrimaryPillButton(
                    text = "Add to Library",
                    icon = Icons.Default.Add,
                    height = 44.dp,
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassShell(RoundedCornerShape(12.dp), blurRadius = 14.dp, elevation = 0.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Preview only. Add this playlist to play videos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            state.isActive -> {
                LiquidGlassPrimaryPillButton(
                    text = "Play All",
                    icon = Icons.Default.PlayArrow,
                    height = 44.dp,
                    enabled = state.videos.isNotEmpty(),
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistTrackItem(
    index: Int,
    video: VideoFeedItem,
    progress: com.selecttube.app.data.repository.WatchProgress?,
    isInteractive: Boolean,
    onClick: () -> Unit,
    onMoreOptions: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val thumbShape = RoundedCornerShape(8.dp)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMoreOptions,
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = String.format(Locale.US, "%02d", index),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
            ),
            color = colors.textMuted,
            modifier = Modifier.width(26.dp),
        )

        Box(
            modifier = Modifier
                .size(width = 120.dp, height = 68.dp)
                .clip(thumbShape)
                .background(colors.surface1)
                .hairlineBorder(thumbShape, colors.hairline),
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (progress?.isWatched == true) 0.68f else 1f),
            )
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
                        color = Color(0xFFF2F0EB),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
            WatchProgressOverlay(progress)
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = video.channelName,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isInteractive) {
            IconButton(
                onClick = onMoreOptions,
                modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun formatDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}
