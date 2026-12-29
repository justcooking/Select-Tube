package com.selecttube.app.ui.search

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.domain.Channel
import com.selecttube.app.ui.common.AddToPlaylistSheet
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.RenameVideoSheet
import com.selecttube.app.ui.common.VideoActionBottomSheet
import com.selecttube.app.ui.common.VideoActionTarget
import com.selecttube.app.ui.common.WatchProgressOverlay
import com.selecttube.app.ui.common.WatchProgressViewModel
import com.selecttube.app.ui.theme.LiquidGlassPhysics
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.drawLiquidGlassPill
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.liquidGlassVideoPill
import com.selecttube.app.ui.theme.pressScale
import com.selecttube.app.ui.theme.rememberLiquidGlassPalette
import com.selecttube.app.ui.theme.tactileClickable
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onVideoClick: (VideoFeedItem) -> Unit,
    onChannelClick: (String, String) -> Unit,
    onPlayBackground: (VideoActionTarget) -> Unit = {},
    onPlayNext: (VideoActionTarget) -> Unit = {},
    onEnqueue: (VideoActionTarget) -> Unit = {},
    isCurrentlyPlaying: Boolean = false,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val watchProgressViewModel: WatchProgressViewModel = hiltViewModel()
    val watchProgress by watchProgressViewModel.progress.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = navBarBottomInset + (if (isCurrentlyPlaying) 86.dp else 20.dp)

    var activeActionTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeAddToPlaylistTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    val titleOverrides by viewModel.titleOverrides.collectAsStateWithLifecycle()
    var activeRenameTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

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

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    activeActionTarget?.let { target ->
        VideoActionBottomSheet(
            video = target,
            isCurrentlyPlaying = isCurrentlyPlaying,
            onDismiss = { activeActionTarget = null },
            onPlayInPlayer = {
                activeActionTarget = null
                onVideoClick(
                    VideoFeedItem(
                        videoId = target.videoId,
                        title = target.title,
                        channelName = target.channelName,
                        channelId = target.channelId,
                        thumbnailUrl = target.thumbnailUrl,
                        uploadDateText = null,
                        uploadTimestamp = 0L,
                        durationSeconds = target.durationSeconds,
                        url = target.videoId,
                        resumePositionMs = watchProgress[target.videoId]?.resumePositionMs ?: 0L,
                    )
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface0,
                    navigationIconContentColor = colors.textPrimary,
                    titleContentColor = colors.textPrimary,
                ),
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 12.dp, end = 4.dp)
                            .size(40.dp)
                            .liquidGlassShell(shape = CircleShape)
                            .tactileClickable(
                                pressedScale = 0.92f,
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigateBack()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                },
                title = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp)
                            .height(44.dp)
                            .liquidGlassShell(shape = CircleShape)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(modifier = Modifier.weight(1f)) {
                                if (state.query.isEmpty()) {
                                    Text(
                                        text = "Search channels & videos...",
                                        color = colors.textMuted,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = state.query,
                                    onValueChange = viewModel::onQueryChange,
                                    textStyle = TextStyle(
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    cursorBrush = SolidColor(colors.accent),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            keyboardController?.hide()
                                            viewModel.onSearchSubmitted()
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester),
                                )
                            }

                            if (state.query.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface2)
                                        .tactileClickable(
                                            pressedScale = 0.90f,
                                            role = Role.Button,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.clearQuery()
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Fluid Glide Liquid Glass Channel Filter Strip
            if (state.activeChannels.isNotEmpty()) {
                ChannelFilterChipsBar(
                    channels = state.activeChannels,
                    selectedChannelId = state.selectedChannelId,
                    onChannelSelected = viewModel::onChannelFilterSelected,
                )
            }

            // Body content depending on state
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    !state.hasSearched && state.query.isBlank() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp)
                                .padding(bottom = listBottomPadding),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LiquidGlassEmptyMedallion(
                                    icon = Icons.Default.Search,
                                    size = 72.dp,
                                    iconSize = 30.dp,
                                    iconTint = colors.textPrimary,
                                )

                                Text(
                                    text = "Search Allowed Channels",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )

                                Text(
                                    text = "Type a channel name or keywords to find channels and videos strictly from your active allowed channels.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    state.matchingChannels.isNotEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 6.dp, bottom = listBottomPadding),
                        ) {
                            item(key = "channels_header") {
                                Text(
                                    text = "CHANNELS · ${state.matchingChannels.size}",
                                    style = SelectTubeTextStyles.SectionHeader,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }

                            items(state.matchingChannels, key = { "channel_${it.channelId}" }) { channel ->
                                SearchChannelResultRow(
                                    channel = channel,
                                    onClick = {
                                        keyboardController?.hide()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onChannelClick(channel.channelId, channel.name)
                                    },
                                )
                            }

                            when {
                                state.isLoading -> {
                                    item(key = "videos_loading") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 20.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            CircularProgressIndicator(
                                                color = colors.accent,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Searching videos...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                            )
                                        }
                                    }
                                }

                                state.results.isNotEmpty() -> {
                                    item(key = "videos_header") {
                                        Text(
                                            text = "VIDEOS · ${state.results.size}",
                                            style = SelectTubeTextStyles.SectionHeader,
                                            color = colors.textMuted,
                                            modifier = Modifier.padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                top = 14.dp,
                                                bottom = 6.dp,
                                            ),
                                        )
                                    }

                                    items(state.results, key = { it.videoId }) { video ->
                                        val target = remember(video, watchProgress[video.videoId]) {
                                            VideoActionTarget(
                                                videoId = video.videoId.ifBlank { video.url },
                                                title = video.title,
                                                channelName = video.channelName,
                                                channelId = video.channelId.orEmpty(),
                                                thumbnailUrl = video.thumbnailUrl,
                                                durationSeconds = video.durationSeconds,
                                                resumePositionMs = watchProgress[video.videoId]?.resumePositionMs ?: 0L,
                                            )
                                        }
                                        SearchResultCard(
                                            video = video,
                                            titleOverrides = titleOverrides,
                                            progress = watchProgress[video.videoId],
                                            onVideoClick = {
                                                val progress = watchProgress[video.videoId]
                                                onVideoClick(video.copy(resumePositionMs = progress?.resumePositionMs ?: 0L))
                                            },
                                            onChannelClick = {
                                                onChannelClick(video.channelId, video.channelName)
                                            },
                                            onRename = { activeRenameTarget = video.videoId to video.title },
                                            onMoreOptions = { activeActionTarget = target },
                                        )
                                    }
                                }

                                state.hasSearched -> {
                                    item(key = "no_videos_footer") {
                                        Text(
                                            text = "No matching videos found",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textMuted,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = listBottomPadding),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "Searching allowed channels...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }

                    state.hasSearched && state.results.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp)
                                .padding(bottom = listBottomPadding),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LiquidGlassEmptyMedallion(
                                    icon = Icons.Default.SearchOff,
                                    size = 68.dp,
                                    iconSize = 28.dp,
                                    iconTint = colors.textMuted,
                                )

                                Text(
                                    text = "No matching videos found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )

                                val filterDesc = if (state.selectedChannelId != null) {
                                    val matchedName = state.activeChannels.firstOrNull { it.channelId == state.selectedChannelId }?.name.orEmpty()
                                    "No videos matching \"${state.query}\" in $matchedName."
                                } else {
                                    "None of your ${state.activeChannels.size} allowed channels have videos matching \"${state.query}\"."
                                }

                                Text(
                                    text = filterDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                )

                                if (state.selectedChannelId != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LiquidGlassSecondaryPillButton(
                                        text = "Search all allowed channels",
                                        height = 40.dp,
                                        onClick = { viewModel.onChannelFilterSelected(null) },
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 6.dp, bottom = listBottomPadding),
                        ) {
                            item {
                                Text(
                                    text = "${state.results.size} result${if (state.results.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }

                            items(state.results, key = { it.videoId }) { video ->
                                val target = remember(video, watchProgress[video.videoId]) {
                                    VideoActionTarget(
                                        videoId = video.videoId.ifBlank { video.url },
                                        title = video.title,
                                        channelName = video.channelName,
                                        channelId = video.channelId.orEmpty(),
                                        thumbnailUrl = video.thumbnailUrl,
                                        durationSeconds = video.durationSeconds,
                                        resumePositionMs = watchProgress[video.videoId]?.resumePositionMs ?: 0L,
                                    )
                                }
                                SearchResultCard(
                                    video = video,
                                    titleOverrides = titleOverrides,
                                    progress = watchProgress[video.videoId],
                                    onVideoClick = {
                                        val progress = watchProgress[video.videoId]
                                        onVideoClick(video.copy(resumePositionMs = progress?.resumePositionMs ?: 0L))
                                    },
                                    onChannelClick = {
                                        onChannelClick(video.channelId, video.channelName)
                                    },
                                    onRename = { activeRenameTarget = video.videoId to video.title },
                                    onMoreOptions = { activeActionTarget = target },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchChannelResultRow(
    channel: Channel,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val rowShape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .liquidGlassShell(
                shape = rowShape,
                blurRadius = 16.dp,
                elevation = 0.dp,
            )
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(colors.surface2)
                .hairlineBorder(CircleShape, colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (!channel.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = channel.thumbnailUrl,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = channel.name.take(1).uppercase(),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (channel.channelId.startsWith("@")) channel.channelId else "Open channel",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Open ${channel.name}",
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

private data class SearchChannelChip(
    val channelId: String?,
    val label: String,
    val avatarUrl: String?,
)

/**
 * Fluid Glide Liquid Glass channel filter strip.
 * Single recessed optical glass track with a draw-phase 2nd-order spring lens
 * gliding smoothly between "All Channels" and individual channel chips.
 */
@Composable
private fun ChannelFilterChipsBar(
    channels: List<Channel>,
    selectedChannelId: String?,
    onChannelSelected: (String?) -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val palette = rememberLiquidGlassPalette(colors)
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()

    val items = remember(channels) {
        buildList {
            add(SearchChannelChip(channelId = null, label = "All Channels", avatarUrl = null))
            channels.forEach { ch ->
                add(SearchChannelChip(channelId = ch.channelId, label = ch.name, avatarUrl = ch.thumbnailUrl))
            }
        }
    }

    val selectedIndex = items.indexOfFirst { it.channelId == selectedChannelId }.coerceAtLeast(0)
    val chipBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val pillLeftPx = remember { Animatable(0f) }
    val pillWidthPx = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }

    val selectedBounds = chipBounds[selectedIndex]
    LaunchedEffect(selectedIndex, selectedBounds) {
        val (targetLeft, targetWidth) = selectedBounds ?: return@LaunchedEffect
        if (!hasInitialized) {
            pillLeftPx.snapTo(targetLeft)
            pillWidthPx.snapTo(targetWidth)
            hasInitialized = true
        } else {
            launch { pillLeftPx.animateTo(targetLeft, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
            launch { pillWidthPx.animateTo(targetWidth, animationSpec = LiquidGlassPhysics.FluidGlideSpring) }
            val viewport = scrollState.viewportSize
            if (viewport > 0) {
                val desiredScroll = (targetLeft + targetWidth * 0.5f - viewport * 0.5f)
                    .toInt()
                    .coerceIn(0, scrollState.maxValue)
                launch { scrollState.animateScrollTo(desiredScroll) }
            }
        }
    }

    val labelStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 12.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .horizontalScroll(scrollState)
                .height(40.dp)
                .liquidGlassShell(
                    shape = CircleShape,
                    blurRadius = 18.dp,
                    elevation = 0.dp,
                )
                .padding(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .drawBehind {
                        drawLiquidGlassPill(
                            left = pillLeftPx.value,
                            width = pillWidthPx.value,
                            velocityPxPerSec = pillLeftPx.velocity,
                            palette = palette,
                            maxStretchX = 0.12f,
                            maxSquashY = 0.05f,
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, chip ->
                    val isSelected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else colors.textMuted,
                        animationSpec = SelectTubeMotion.snappySpring(),
                        label = "searchChipFg_$index",
                    )
                    val textScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.025f else 1f,
                        animationSpec = LiquidGlassPhysics.ExpandSpring,
                        label = "searchChipScale_$index",
                    )

                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .onPlaced { coords ->
                                chipBounds[index] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .pressScale(interactionSource = interactionSource, pressedScale = 0.96f)
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (chip.channelId != null && isSelected) {
                                        onChannelSelected(null)
                                    } else {
                                        onChannelSelected(chip.channelId)
                                    }
                                },
                            )
                            .padding(
                                start = if (!chip.avatarUrl.isNullOrBlank()) 8.dp else 14.dp,
                                end = 14.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!chip.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = chip.avatarUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .hairlineBorder(CircleShape, colors.hairline),
                                contentScale = ContentScale.Crop,
                            )
                        }

                        Text(
                            text = chip.label,
                            style = labelStyle,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                scaleX = textScale
                                scaleY = textScale
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultCard(
    video: VideoFeedItem,
    titleOverrides: Map<String, String>,
    progress: com.selecttube.app.data.repository.WatchProgress?,
    onVideoClick: () -> Unit,
    onChannelClick: () -> Unit,
    onRename: () -> Unit,
    onMoreOptions: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val thumbShape = RoundedCornerShape(10.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onVideoClick,
                onLongClick = onMoreOptions,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        // 16:9 Thumbnail Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(colors.surface1)
                .hairlineBorder(thumbShape, colors.hairline),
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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleOutline,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }

            // Liquid Glass duration badge at bottom right
            if (video.durationSeconds > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .liquidGlassVideoPill(
                            shape = RoundedCornerShape(6.dp),
                            showTopCaustic = false,
                        )
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = formatDuration(video.durationSeconds),
                        color = Color(0xFFF2F0EB),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            WatchProgressOverlay(progress)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Metadata row (Channel avatar on left, Title & subtitle in center, 3-dots on right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            // Monochrome Channel Avatar (clickable)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surface2)
                    .hairlineBorder(CircleShape, colors.hairline)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, radius = 18.dp),
                        onClick = onChannelClick,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = video.channelName.take(1).uppercase(),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleOverrides[video.videoId] ?: video.title,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 20.sp,
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = video.channelName,
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onChannelClick,
                        ),
                    )

                    if (!video.uploadDateText.isNullOrBlank()) {
                        Text(
                            text = "•",
                            color = colors.textMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = video.uploadDateText,
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                        )
                    }
                }
            }

            IconButton(
                onClick = onRename,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Rename",
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onMoreOptions,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = colors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

private fun formatDuration(durationSeconds: Long): String {
    val hours = durationSeconds / 3600
    val minutes = (durationSeconds % 3600) / 60
    val seconds = durationSeconds % 60
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
    }
}
