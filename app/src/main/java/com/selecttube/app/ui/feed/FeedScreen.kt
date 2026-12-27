package com.selecttube.app.ui.feed

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.selecttube.app.data.db.LocalPlaylistWithCount
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.db.WatchHistoryEntity
import com.selecttube.app.data.repository.calculateWatchProgress
import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.data.repository.CategoryRepository
import com.selecttube.app.ui.common.AddToPlaylistSheet
import com.selecttube.app.ui.common.DockDestination
import com.selecttube.app.ui.common.FloatingDock
import com.selecttube.app.ui.common.LiquidGlassChipItem
import com.selecttube.app.ui.common.LiquidGlassChipRow
import com.selecttube.app.ui.common.LiquidGlassDragHandle
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.RenameVideoSheet
import com.selecttube.app.ui.common.SelectTubeNavRail
import com.selecttube.app.ui.common.SelectTubeTabRow
import com.selecttube.app.ui.common.ShimmerVideoCard
import com.selecttube.app.ui.common.VideoActionBottomSheet
import com.selecttube.app.ui.common.VideoActionTarget
import com.selecttube.app.ui.common.VideoItemCard
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlass
import com.selecttube.app.ui.theme.matteGlass
import com.selecttube.app.ui.theme.tactileClickable
import com.selecttube.app.ui.update.UpdateDialog
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onVideoClick: (VideoFeedItem) -> Unit = {},
    onRecentVideoClick: (WatchHistoryEntity) -> Unit = {},
    onPlaylistClick: (PlaylistItemUiState) -> Unit = {},
    onLocalPlaylistClick: (LocalPlaylistWithCount) -> Unit = {},
    onPlayBackground: (VideoActionTarget) -> Unit = {},
    onPlayNext: (VideoActionTarget) -> Unit = {},
    onEnqueue: (VideoActionTarget) -> Unit = {},
    onAddPlaylist: () -> Unit = {},
    onManageCategories: () -> Unit = {},
    isCurrentlyPlaying: Boolean = false,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val titleOverrides by viewModel.titleOverrides.collectAsStateWithLifecycle()
    var selectedFeedTab by rememberSaveable { mutableIntStateOf(0) }
    val feedGridState = rememberLazyGridState()

    var activeActionTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeAddToPlaylistTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeRenameTarget by remember { mutableStateOf< Pair<String, String>? >(null) }
    var showCreateLocalPlaylistDialog by remember { mutableStateOf(false) }
    var newLocalPlaylistName by remember { mutableStateOf("") }
    var showCategorySheet by rememberSaveable { mutableStateOf(false) }

    val colors = SelectTubeTheme.colors
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val assignedPlaylistIds by produceState< List<String> >(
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

    val watchProgressMap = remember(watchHistory) {
        watchHistory.associate { item ->
            item.videoId to calculateWatchProgress(
                positionMs = item.lastPositionMs,
                durationMs = item.durationSeconds * 1_000L,
            )
        }
    }

    val resumeCandidate = remember(watchHistory) {
        watchHistory.firstOrNull { item ->
            val progress = calculateWatchProgress(item.lastPositionMs, item.durationSeconds * 1_000L)
            item.lastPositionMs > 5_000L && !progress.isWatched && progress.fraction >= 0.02f
        }
    }

    LaunchedEffect(
        selectedFeedTab,
        state.videos.size,
        state.isFeedExhausted,
        state.hasActiveChannels,
    ) {
        if (selectedFeedTab != 0 || !state.hasActiveChannels || state.isFeedExhausted || state.isLoading) return@LaunchedEffect
        snapshotFlow {
            val layout = feedGridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            val totalItems = layout.totalItemsCount
            (totalItems > 0 && lastVisible >= totalItems - 6) to totalItems
        }.distinctUntilChanged().collect { nearBottom ->
            if (nearBottom.first) viewModel.loadMoreFeed()
        }
    }

    UpdateDialog(
        state = updateState,
        onDismiss = viewModel::dismissUpdate,
        onDownload = viewModel::downloadUpdate,
        onInstall = viewModel::installUpdate,
        onRetry = viewModel::retryUpdate,
    )

    if (showCategorySheet && state.categorisationEnabled) {
        CategoryModeSheet(
            state = state,
            onDismiss = { showCategorySheet = false },
            onSelect = {
                viewModel.selectCategory(it)
                showCategorySheet = false
            },
            onManageCategories = {
                showCategorySheet = false
                onManageCategories()
            },
        )
    }

    // Create Playlist — ModalBottomSheet
    if (showCreateLocalPlaylistDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showCreateLocalPlaylistDialog = false
                newLocalPlaylistName = ""
            },
            sheetState = sheetState,
            containerColor = colors.glassSurfaceStrong,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "New Playlist",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                OutlinedTextField(
                    value = newLocalPlaylistName,
                    onValueChange = { newLocalPlaylistName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        onClick = {
                            showCreateLocalPlaylistDialog = false
                            newLocalPlaylistName = ""
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val name = newLocalPlaylistName.trim()
                            if (name.isNotBlank()) {
                                viewModel.createLocalPlaylist(name)
                                newLocalPlaylistName = ""
                                showCreateLocalPlaylistDialog = false
                            }
                        },
                        enabled = newLocalPlaylistName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                        ),
                        modifier = Modifier.weight(1f),
                    ) { Text("Create") }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    activeActionTarget?.let { target ->
        val hasCustomTitle = target.videoId in titleOverrides
        val originalTitle = state.videos.firstOrNull { it.videoId.ifBlank { it.url } == target.videoId }?.title
            ?: watchHistory.firstOrNull { it.videoId == target.videoId }?.title
            ?: target.title
        VideoActionBottomSheet(
            video = target,
            isCurrentlyPlaying = isCurrentlyPlaying,
            hasCustomTitle = hasCustomTitle,
            onDismiss = { activeActionTarget = null },
            onPlayInPlayer = {
                activeActionTarget = null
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
                        resumePositionMs = watchProgressMap[target.videoId]?.resumePositionMs ?: 0L,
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

    val totalPlaylistsCount = localPlaylists.size + state.playlists.size
    val categoryChipItems = remember(state.categories, state.activeChannels, state.categorisationEnabled) {
        if (!state.categorisationEnabled) {
            emptyList()
        } else {
            buildList {
                add(LiquidGlassChipItem(id = null, label = "All", badgeCount = state.activeChannels.size))
                val topLevel = state.categories.filter { it.parentId == null }
                topLevel.forEach { category ->
                    val childIds = state.categories
                        .filter { it.parentId == category.id }
                        .map { it.id }
                        .toSet()
                    val matchingIds = childIds + category.id
                    add(
                        LiquidGlassChipItem(
                            id = category.id,
                            label = category.name,
                            badgeCount = state.activeChannels.count { it.categoryId in matchingIds },
                        ),
                    )
                }
                val uncategorisedCount = state.activeChannels.count { it.categoryId == null }
                if (uncategorisedCount > 0) {
                    add(
                        LiquidGlassChipItem(
                            id = CategoryRepository.UNCATEGORISED_CATEGORY_ID,
                            label = "Uncategorised",
                            badgeCount = uncategorisedCount,
                        ),
                    )
                }
            }
        }
    }
    val dockDestinations = remember(totalPlaylistsCount, watchHistory.size) {
        listOf(
            DockDestination("Feed", Icons.Default.Subscriptions),
            DockDestination("Playlists", Icons.Default.PlaylistPlay, badgeCount = totalPlaylistsCount),
            DockDestination("Recents", Icons.Default.History, badgeCount = watchHistory.size),
        )
    }

    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomNavTotalHeight = 78.dp // 58dp pill + 20dp vertical margins
    val miniPlayerTotalHeight = 74.dp // 64dp capsule + 10dp vertical gap
    val hazeState = rememberHazeState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.surface0)) {
        val isWideScreen = maxWidth >= 600.dp
        val gridColumns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else               -> 1
        }
        // Dynamic bottom clearance: (BottomNavHeight + MiniPlayerHeight + 24dp) when mini-player is active
        val listBottomPadding = when {
            isWideScreen       -> navBarBottomInset + (if (isCurrentlyPlaying) miniPlayerTotalHeight else 0.dp) + 24.dp
            isCurrentlyPlaying -> navBarBottomInset + bottomNavTotalHeight + miniPlayerTotalHeight + 24.dp
            else               -> navBarBottomInset + bottomNavTotalHeight + 24.dp
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen) {
                SelectTubeNavRail(
                    destinations  = dockDestinations,
                    selectedIndex = selectedFeedTab,
                    onSelect      = { selectedFeedTab = it },
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Scaffold(
                    modifier = Modifier
                        .hazeSource(state = hazeState)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    containerColor = colors.surface0,
                    topBar         = {
                        TopAppBar(
                            scrollBehavior = scrollBehavior,
                            title = {
                                if (state.categorisationEnabled) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(SelectTubeRadius.Input))
                                            .hairlineBorder(
                                                RoundedCornerShape(SelectTubeRadius.Input),
                                                colors.hairline,
                                            )
                                            .clickable { showCategorySheet = true },
                                        color = colors.glassSurfaceStrong,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = categoryModeLabel(
                                                    state.selectedCategoryId,
                                                    state.categories,
                                                ).uppercase(),
                                                style = SelectTubeTextStyles.Label,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text("▾", color = colors.textSecondary)
                                        }
                                    }
                                } else {
                                    Text(
                                        text  = "Select Tube",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary,
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick  = onOpenSearch,
                                    modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                                ) {
                                    Icon(
                                        imageVector        = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint               = colors.textPrimary,
                                    )
                                }
                                IconButton(
                                    onClick  = onOpenSettings,
                                    modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                                ) {
                                    Icon(
                                        imageVector        = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint               = colors.textPrimary,
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor         = colors.surface0,
                                scrolledContainerColor = colors.glassSurfaceStrong,
                                titleContentColor      = colors.textPrimary,
                            ),
                        )
                    },
                ) { innerPadding ->
                    AnimatedContent(
                        targetState    = selectedFeedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label          = "feedTabContent",
                        modifier       = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding()),
                    ) { tab ->
                        when (tab) {
                            0 -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    if (state.categorisationEnabled && categoryChipItems.isNotEmpty()) {
                                        LiquidGlassChipRow(
                                            items = categoryChipItems,
                                            selectedId = state.selectedCategoryId,
                                            onSelect = viewModel::selectCategory,
                                        )
                                    }
                                    PullToRefreshBox(
                                        isRefreshing = state.isRefreshing,
                                        onRefresh    = { viewModel.refresh() },
                                        modifier     = Modifier.weight(1f).fillMaxWidth(),
                                    ) {
                                    when {
                                        state.isLoading && state.videos.isEmpty() -> {
                                            LazyVerticalGrid(
                                                columns               = GridCells.Fixed(gridColumns),
                                                state                 = feedGridState,
                                                modifier              = Modifier.fillMaxSize(),
                                                contentPadding        = PaddingValues(top = 8.dp, bottom = listBottomPadding),
                                                verticalArrangement   = Arrangement.spacedBy(SelectTubeSpacing.FeedCardGap),
                                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            ) {
                                                items(6) { ShimmerVideoCard() }
                                            }
                                        }

                                        !state.hasActiveChannels -> {
                                            EmptyStateBlock(
                                                title       = "No channels selected",
                                                description = "Open Settings to approve channels. Only videos from your chosen channels appear here.",
                                                actionLabel = "Open Settings",
                                                onAction    = onOpenSettings,
                                            )
                                        }

                                        state.videos.isEmpty() && !state.isLoading -> {
                                            Column(
                                                modifier            = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(32.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                if (state.channelErrors.isNotEmpty()) {
                                                    ChannelErrorsSection(errors = state.channelErrors)
                                                    Spacer(modifier = Modifier.height(16.dp))
                                                }
                                                Text(
                                                    text  = if (state.categorisationEnabled && state.selectedCategoryId != null) {
                                                        "No videos in ${categoryModeLabel(state.selectedCategoryId, state.categories)}"
                                                    } else "No videos found",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = colors.textPrimary,
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text      = if (state.categorisationEnabled && state.selectedCategoryId != null) {
                                                        "Try another category or choose All Channels."
                                                    } else "No videos available from your active channels yet.",
                                                    style     = MaterialTheme.typography.bodyMedium,
                                                    textAlign = TextAlign.Center,
                                                    color     = colors.textSecondary,
                                                )
                                                if (state.isFeedExhausted) {
                                                    Spacer(modifier = Modifier.height(20.dp))
                                                    EndOfFeedFooter()
                                                }
                                            }
                                        }

                                        else -> {
                                            val groupedFeed = remember(state.videos) {
                                                groupVideosEditorially(state.videos)
                                            }

                                            LazyVerticalGrid(
                                                columns               = GridCells.Fixed(gridColumns),
                                                state                 = feedGridState,
                                                modifier              = Modifier.fillMaxSize(),
                                                contentPadding        = PaddingValues(top = 6.dp, bottom = listBottomPadding),
                                                verticalArrangement   = Arrangement.spacedBy(SelectTubeSpacing.FeedCardGap),
                                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            ) {
                                                if (state.channelErrors.isNotEmpty()) {
                                                    item(
                                                        key  = "feed_errors",
                                                        span = { GridItemSpan(gridColumns) },
                                                    ) {
                                                        ChannelErrorsSection(
                                                            errors   = state.channelErrors,
                                                            modifier = Modifier.padding(horizontal = 16.dp),
                                                        )
                                                    }
                                                }

                                                if (resumeCandidate != null) {
                                                    item(
                                                        key  = "continue_watching_hero",
                                                        span = { GridItemSpan(gridColumns) },
                                                    ) {
                                                        ContinueWatchingHero(
                                                            item         = resumeCandidate,
                                                            displayTitle = titleOverrides[resumeCandidate.videoId] ?: resumeCandidate.title,
                                                            onClick      = { onRecentVideoClick(resumeCandidate) },
                                                        )
                                                    }
                                                }

                                                groupedFeed.forEach { section ->
                                                    item(
                                                        key  = "header_${section.header}",
                                                        span = { GridItemSpan(gridColumns) },
                                                    ) {
                                                        EditorialSectionHeader(title = section.header)
                                                    }

                                                    items(
                                                        items       = section.videos,
                                                        key         = { it.videoId.ifBlank { it.url } },
                                                        contentType = { "video_item" },
                                                    ) { video ->
                                                        val videoKey = video.videoId.ifBlank { video.url }
                                                        val displayTitle = titleOverrides[videoKey] ?: video.title
                                                        val target = remember(video, displayTitle, watchProgressMap[videoKey]) {
                                                            VideoActionTarget(
                                                                videoId         = videoKey,
                                                                title           = displayTitle,
                                                                channelName     = video.channelName,
                                                                channelId       = video.channelId.orEmpty(),
                                                                thumbnailUrl    = video.thumbnailUrl,
                                                                durationSeconds = video.durationSeconds,
                                                                resumePositionMs = watchProgressMap[videoKey]?.resumePositionMs ?: 0L,
                                                            )
                                                        }
                                                        VideoItemCard(
                                                            title           = displayTitle,
                                                            channelName     = video.channelName,
                                                            thumbnailUrl    = video.thumbnailUrl,
                                                            durationSeconds = video.durationSeconds,
                                                            uploadDateText  = video.uploadDateText,
                                                            watchProgress   = watchProgressMap[videoKey],
                                                            onClick         = {
                                                                val progress = watchProgressMap[videoKey]
                                                                onVideoClick(video.copy(resumePositionMs = progress?.resumePositionMs ?: 0L))
                                                            },
                                                            onMoreOptions   = { activeActionTarget = target },
                                                        )
                                                    }
                                                }

                                                item(
                                                    key  = "caught_up_footer",
                                                    span = { GridItemSpan(gridColumns) },
                                                ) {
                                                    when {
                                                        state.isLoadingMore -> Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(vertical = 18.dp),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(18.dp),
                                                                strokeWidth = 1.5.dp,
                                                                color = colors.textMuted,
                                                            )
                                                        }
                                                        state.isFeedExhausted -> EndOfFeedFooter()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    }
                                }
                            }

                            1 -> {
                                PlaylistsFeedView(
                                    youtubePlaylists      = state.playlists,
                                    localPlaylists        = localPlaylists,
                                    bottomPadding         = listBottomPadding,
                                    onPlaylistClick       = onPlaylistClick,
                                    onLocalPlaylistClick  = onLocalPlaylistClick,
                                    onAddPlaylist         = onAddPlaylist,
                                    onCreateLocalPlaylist = {
                                        newLocalPlaylistName = ""
                                        showCreateLocalPlaylistDialog = true
                                    },
                                    onDeleteLocalPlaylist = viewModel::deleteLocalPlaylist,
                                )
                            }

                            2 -> {
                                RecentsView(
                                    history        = if (
                                        state.categorisationEnabled &&
                                        state.selectedCategoryId != null
                                    ) watchHistory.filter { it.channelId in state.visibleChannelIds } else watchHistory,
                                    titleOverrides = titleOverrides,
                                    onVideoClick   = onRecentVideoClick,
                                    onDeleteItem   = viewModel::deleteHistoryItem,
                                    onClearHistory = viewModel::clearWatchHistory,
                                    onMoreOptions  = { target -> activeActionTarget = target },
                                    bottomPadding  = listBottomPadding,
                                )
                            }
                        }
                    }
                }

                if (!isWideScreen) {
                    FloatingDock(
                        destinations  = dockDestinations,
                        selectedIndex = selectedFeedTab,
                        onSelect      = { selectedFeedTab = it },
                        hazeState     = hazeState,
                        modifier      = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

// ── Editorial Feed Grouping ──────────────────────────────────────────────────

private data class FeedSection(
    val header: String,
    val videos: List<VideoFeedItem>,
)

private fun categoryModeLabel(selectedId: String?, categories: List<CategoryEntity>): String {
    if (selectedId == null) return "All Channels"
    if (selectedId == com.selecttube.app.data.repository.CategoryRepository.UNCATEGORISED_CATEGORY_ID) {
        return "Uncategorised"
    }
    val selected = categories.firstOrNull { it.id == selectedId } ?: return "All Channels"
    val parentName = selected.parentId?.let { parentId ->
        categories.firstOrNull { it.id == parentId }?.name
    }
    return if (parentName == null) selected.name else "$parentName / ${selected.name}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryModeSheet(
    state: FeedUiState,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
    onManageCategories: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.glassSurfaceStrong,
        dragHandle = { LiquidGlassDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "SELECT MODE",
                style = SelectTubeTextStyles.SectionHeader,
                color = colors.textMuted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            CategoryModeRow(
                title = "All Channels",
                count = state.activeChannels.size,
                selected = state.selectedCategoryId == null,
                onClick = { onSelect(null) },
            )
            val topLevel = state.categories.filter { it.parentId == null }
            topLevel.forEach { category ->
                val children = state.categories.filter { it.parentId == category.id }
                val ids = children.map { it.id }.toSet() + category.id
                CategoryModeRow(
                    title = category.name,
                    count = state.activeChannels.count { it.categoryId in ids },
                    selected = state.selectedCategoryId == category.id,
                    onClick = { onSelect(category.id) },
                )
                children.forEach { child ->
                    CategoryModeRow(
                        title = child.name,
                        count = state.activeChannels.count { it.categoryId == child.id },
                        selected = state.selectedCategoryId == child.id,
                        indented = true,
                        onClick = { onSelect(child.id) },
                    )
                }
            }
            val uncategorisedCount = state.activeChannels.count { it.categoryId == null }
            if (uncategorisedCount > 0) {
                CategoryModeRow(
                    title = "Uncategorised",
                    count = uncategorisedCount,
                    selected = state.selectedCategoryId == com.selecttube.app.data.repository.CategoryRepository.UNCATEGORISED_CATEGORY_ID,
                    onClick = {
                        onSelect(com.selecttube.app.data.repository.CategoryRepository.UNCATEGORISED_CATEGORY_ID)
                    },
                )
            }
            if (state.appMode == AppMode.ADULT) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = colors.hairline,
                )
                LiquidGlassSecondaryPillButton(
                    text     = "Manage categories →",
                    height   = 42.dp,
                    onClick  = onManageCategories,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CategoryModeRow(
    title: String,
    count: Int,
    selected: Boolean,
    indented: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SelectTubeRadius.Input))
            .clickable(onClick = onClick),
        color = if (selected) colors.surface3 else Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (indented) 32.dp else 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = if (indented) MaterialTheme.typography.bodyMedium else SelectTubeTextStyles.Label,
                color = if (selected) colors.textPrimary else colors.textSecondary,
            )
            Text("$count", color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = colors.textPrimary,
                    modifier = Modifier.padding(start = 8.dp).size(16.dp),
                )
            }
        }
    }
}

private fun groupVideosEditorially(videos: List<VideoFeedItem>): List<FeedSection> {
    if (videos.isEmpty()) return emptyList()

    val now = System.currentTimeMillis()
    val oneDayMs = TimeUnit.DAYS.toMillis(1)
    val twoDaysMs = TimeUnit.DAYS.toMillis(2)
    val weekMs = TimeUnit.DAYS.toMillis(7)

    val today = mutableListOf<VideoFeedItem>()
    val yesterday = mutableListOf<VideoFeedItem>()
    val thisWeek = mutableListOf<VideoFeedItem>()
    val archive = mutableListOf<VideoFeedItem>()

    for (v in videos) {
        val bucket = when {
            v.uploadTimestamp > 0L -> {
                val age = (now - v.uploadTimestamp).coerceAtLeast(0L)
                when {
                    age < oneDayMs  -> 0
                    age < twoDaysMs -> 1
                    age < weekMs    -> 2
                    else            -> 3
                }
            }
            else -> {
                val text = v.uploadDateText.orEmpty().lowercase()
                when {
                    "second" in text || "minute" in text || "hour" in text || "just now" in text || "today" in text -> 0
                    "1 day" in text || "yesterday" in text -> 1
                    "day" in text -> 2
                    else -> 3
                }
            }
        }
        when (bucket) {
            0 -> today.add(v)
            1 -> yesterday.add(v)
            2 -> thisWeek.add(v)
            else -> archive.add(v)
        }
    }

    return buildList {
        if (today.isNotEmpty()) add(FeedSection("TODAY · ${today.size} NEW", today))
        if (yesterday.isNotEmpty()) add(FeedSection("YESTERDAY", yesterday))
        if (thisWeek.isNotEmpty()) add(FeedSection("EARLIER THIS WEEK", thisWeek))
        if (archive.isNotEmpty()) add(FeedSection("ARCHIVE", archive))
    }
}

@Composable
private fun EditorialSectionHeader(title: String) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text  = title,
            style = SelectTubeTextStyles.SectionHeader,
            color = colors.textMuted,
        )
        Spacer(modifier = Modifier.width(12.dp))
        HorizontalDivider(
            modifier  = Modifier.weight(1f),
            thickness = SelectTubeSpacing.HairlineWidth,
            color     = colors.hairline,
        )
    }
}

@Composable
private fun ContinueWatchingHero(
    item: WatchHistoryEntity,
    displayTitle: String = item.title,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val totalMs = item.durationSeconds * 1000L
    val progress = if (totalMs > 0L) (item.lastPositionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val remainingSec = ((totalMs - item.lastPositionMs).coerceAtLeast(0L)) / 1000L
    val remainingLabel = when {
        remainingSec >= 3600 -> "${remainingSec / 3600}h${(remainingSec % 3600) / 60}m left"
        remainingSec >= 60   -> "${remainingSec / 60}m left"
        else                 -> "${remainingSec}s left"
    }

    val cardShape = RoundedCornerShape(SelectTubeRadius.Card)
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Input)

    Column(
        modifier            = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text  = "CONTINUE WATCHING",
            style = SelectTubeTextStyles.SectionHeader,
            color = colors.textMuted,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .matteGlass(shape = cardShape)
                .tactileClickable(onClick = onClick),
        ) {
            Row(
                modifier          = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier         = Modifier
                        .width(116.dp)
                        .aspectRatio(16f / 9f)
                        .clip(thumbShape)
                        .background(Color.Black)
                        .hairlineBorder(shape = thumbShape, color = colors.hairline),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        val req = remember(item.thumbnailUrl) {
                            ImageRequest.Builder(context)
                                .data(item.thumbnailUrl)
                                .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                                .build()
                        }
                        AsyncImage(
                            model              = req,
                            contentDescription = displayTitle,
                            contentScale       = ContentScale.Crop,
                            modifier           = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier         = Modifier
                            .size(30.dp)
                            .liquidGlass(shape = RoundedCornerShape(100.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector        = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint               = Color(0xFFF2F0EB),
                            modifier           = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text     = displayTitle,
                        style    = MaterialTheme.typography.titleSmall,
                        color    = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text     = "${item.channelName} · $remainingLabel",
                        style    = MaterialTheme.typography.labelSmall,
                        color    = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(colors.hairline),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(colors.accent),
                )
            }
        }
    }
}

@Composable
private fun EndOfFeedFooter() {
    val colors = SelectTubeTheme.colors
    Column(
        modifier            = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HorizontalDivider(
            modifier  = Modifier.width(40.dp),
            thickness = SelectTubeSpacing.HairlineWidth,
            color     = colors.hairlineStrong,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text  = "END OF FEED",
            style = SelectTubeTextStyles.SectionHeader,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun EmptyStateBlock(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier            = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text  = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text      = description,
            style     = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color     = colors.textSecondary,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                colors  = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor   = colors.onAccent,
                ),
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun ChannelErrorsSection(
    errors: Map<String, String>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier            = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        errors.forEach { (channelName, error) ->
            Surface(
                color    = MaterialTheme.colorScheme.errorContainer,
                shape    = RoundedCornerShape(SelectTubeRadius.Input),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier              = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment     = Alignment.Top,
                ) {
                    Icon(
                        imageVector        = Icons.Default.Warning,
                        contentDescription = null,
                        tint               = MaterialTheme.colorScheme.onErrorContainer,
                        modifier           = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text  = "Could not load $channelName",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text  = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

private enum class PlaylistFilter {
    ALL, MY_PLAYLISTS, YOUTUBE
}

@Composable
private fun PlaylistsFeedView(
    youtubePlaylists: List<PlaylistItemUiState>,
    localPlaylists: List<LocalPlaylistWithCount>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPlaylistClick: (PlaylistItemUiState) -> Unit,
    onLocalPlaylistClick: (LocalPlaylistWithCount) -> Unit,
    onAddPlaylist: () -> Unit,
    onCreateLocalPlaylist: () -> Unit,
    onDeleteLocalPlaylist: (String) -> Unit,
) {
    val colors = SelectTubeTheme.colors
    var selectedFilter by rememberSaveable { mutableStateOf(PlaylistFilter.ALL) }
    var playlistToDelete by remember { mutableStateOf<LocalPlaylistWithCount?>(null) }

    if (playlistToDelete != null) {
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("Delete Playlist?") },
            text = { Text("Are you sure you want to delete '${playlistToDelete?.name}'? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        playlistToDelete?.let { onDeleteLocalPlaylist(it.id) }
                        playlistToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    val showLocal = selectedFilter == PlaylistFilter.ALL || selectedFilter == PlaylistFilter.MY_PLAYLISTS
    val showYouTube = selectedFilter == PlaylistFilter.ALL || selectedFilter == PlaylistFilter.YOUTUBE
    val hasAny = (showLocal && localPlaylists.isNotEmpty()) || (showYouTube && youtubePlaylists.isNotEmpty())

    Column(modifier = Modifier.fillMaxSize()) {
        val filterTabs = listOf(
            "All (${localPlaylists.size + youtubePlaylists.size})",
            "Mine (${localPlaylists.size})",
            "YouTube (${youtubePlaylists.size})",
        )
        SelectTubeTabRow(
            tabs          = filterTabs,
            selectedIndex = selectedFilter.ordinal,
            onTabSelected = { selectedFilter = PlaylistFilter.entries[it] },
        )

        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassPrimaryPillButton(
                text     = "New Playlist",
                icon     = Icons.Default.Add,
                onClick  = onCreateLocalPlaylist,
                modifier = Modifier.weight(1f),
            )
            LiquidGlassSecondaryPillButton(
                text     = "YouTube",
                icon     = Icons.Default.Add,
                onClick  = onAddPlaylist,
                modifier = Modifier.weight(1f),
            )
        }

        if (!hasAny) {
            Box(
                modifier         = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomPadding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidGlassEmptyMedallion(
                        icon     = Icons.Default.PlaylistPlay,
                        size     = 72.dp,
                        iconSize = 30.dp,
                        iconTint = colors.textPrimary,
                    )
                    Text(
                        text  = when (selectedFilter) {
                            PlaylistFilter.MY_PLAYLISTS -> "No Custom Playlists"
                            PlaylistFilter.YOUTUBE      -> "No YouTube Playlists"
                            PlaylistFilter.ALL          -> "No Playlists Added"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text      = "Create your own custom playlists or import playlists from YouTube to watch without distraction.",
                        style     = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color     = colors.textSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier            = Modifier.fillMaxSize(),
                contentPadding      = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (showLocal && localPlaylists.isNotEmpty()) {
                    if (selectedFilter == PlaylistFilter.ALL) {
                        item(key = "local_playlists_header") {
                            Text(
                                text  = "MY PLAYLISTS · ${localPlaylists.size}",
                                style = SelectTubeTextStyles.SectionHeader,
                                color = colors.textMuted,
                            )
                        }
                    }
                    items(localPlaylists, key = { "local_${it.id}" }) { playlist ->
                        LocalPlaylistCard(
                            playlist = playlist,
                            onClick  = { onLocalPlaylistClick(playlist) },
                            onDelete = { playlistToDelete = playlist },
                        )
                    }
                }

                if (showYouTube && youtubePlaylists.isNotEmpty()) {
                    if (selectedFilter == PlaylistFilter.ALL) {
                        item(key = "yt_playlists_header") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text  = "YOUTUBE PLAYLISTS · ${youtubePlaylists.size}",
                                style = SelectTubeTextStyles.SectionHeader,
                                color = colors.textMuted,
                            )
                        }
                    }
                    items(youtubePlaylists, key = { "yt_${it.playlistId}" }) { playlist ->
                        PlaylistFeedCard(
                            playlist = playlist,
                            onClick  = {
                                if (playlist.isActive) {
                                    onPlaylistClick(playlist)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalPlaylistCard(
    playlist: LocalPlaylistWithCount,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .matteGlass(shape = cardShape)
            .tactileClickable(onClick = onClick),
    ) {
        Box(
            modifier         = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (!playlist.thumbnailUrl.isNullOrBlank()) {
                val req = remember(playlist.thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(playlist.thumbnailUrl)
                        .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                        .build()
                }
                AsyncImage(
                    model              = req,
                    contentDescription = playlist.name,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector        = Icons.Default.QueueMusic,
                    contentDescription = null,
                    tint               = colors.textMuted,
                    modifier           = Modifier.size(48.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.4f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))),
                    ),
            )

            Row(
                modifier          = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .liquidGlass(shape = badgeShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector        = Icons.Default.QueueMusic,
                    contentDescription = null,
                    tint               = Color(0xFFF2F0EB),
                    modifier           = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text  = "${playlist.videoCount} videos",
                    color = Color(0xFFF2F0EB),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = playlist.name,
                    style    = MaterialTheme.typography.titleMedium,
                    color    = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text  = "CUSTOM PLAYLIST",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
            }

            Box {
                IconButton(
                    onClick  = { showMenu = true },
                    modifier = Modifier.size(SelectTubeSpacing.MinTouchSize),
                ) {
                    Icon(
                        imageVector        = Icons.Default.MoreVert,
                        contentDescription = "Playlist options",
                        tint               = colors.textMuted,
                        modifier           = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded         = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text        = { Text("Delete playlist", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint               = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistFeedCard(
    playlist: PlaylistItemUiState,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .matteGlass(shape = cardShape)
            .tactileClickable(enabled = playlist.isActive, onClick = onClick),
    ) {
        Box(
            modifier         = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (playlist.thumbnailUrl != null) {
                val req = remember(playlist.thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(playlist.thumbnailUrl)
                        .crossfade(SelectTubeMotion.ImageCrossfadeMs)
                        .build()
                }
                AsyncImage(
                    model              = req,
                    contentDescription = playlist.name,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector        = Icons.Default.PlaylistPlay,
                    contentDescription = null,
                    tint               = colors.textMuted,
                    modifier           = Modifier.size(48.dp),
                )
            }

            Row(
                modifier          = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .liquidGlass(shape = badgeShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector        = Icons.Default.PlaylistPlay,
                    contentDescription = null,
                    tint               = Color(0xFFF2F0EB),
                    modifier           = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text  = "${playlist.videoCount} videos",
                    color = Color(0xFFF2F0EB),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text     = playlist.name,
                style    = MaterialTheme.typography.titleMedium,
                color    = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically,
            ) {
                Text(
                    text  = playlist.uploaderName ?: "Unknown Creator",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                if (!playlist.isActive && playlist.remainingCountdown != null) {
                    Surface(
                        color    = colors.surface2,
                        shape    = badgeShape,
                        modifier = Modifier.hairlineBorder(shape = badgeShape, color = colors.hairlineStrong),
                    ) {
                        Text(
                            text     = playlist.remainingCountdown,
                            style    = MaterialTheme.typography.labelSmall,
                            color    = colors.warning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
