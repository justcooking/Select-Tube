package com.selecttube.app.ui.channel

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.youtube.ResolvedPlaylist
import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.ui.common.AddToPlaylistSheet
import com.selecttube.app.ui.common.LiquidGlassDestructivePillButton
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.RenameVideoSheet
import com.selecttube.app.ui.common.ShimmerVideoCard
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
import com.selecttube.app.ui.theme.tactileClickable
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelScreen(
    onNavigateBack: () -> Unit,
    onVideoClick: (VideoFeedItem) -> Unit,
    onPlaylistClick: (ResolvedPlaylist) -> Unit = {},
    onPlayBackground: (VideoActionTarget) -> Unit = {},
    onPlayNext: (VideoActionTarget) -> Unit = {},
    onEnqueue: (VideoActionTarget) -> Unit = {},
    isCurrentlyPlaying: Boolean = false,
    viewModel: ChannelViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val titleOverrides by viewModel.titleOverrides.collectAsStateWithLifecycle()
    val watchProgressViewModel: WatchProgressViewModel = hiltViewModel()
    val watchProgress by watchProgressViewModel.progress.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    var activeActionTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeAddToPlaylistTarget by remember { mutableStateOf<VideoActionTarget?>(null) }
    var activeRenameTarget by remember { mutableStateOf< Pair<String, String>? >(null) }
    var showCategoryMenu by remember { mutableStateOf(false) }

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

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 4
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && state.hasNextPage && !state.isLoadingMore) {
            viewModel.loadMoreVideos()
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
                        text = state.channel?.name ?: viewModel.channelNameParam.ifBlank { "Channel" },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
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
                    if (
                        state.isAllowed &&
                        state.categorisationEnabled &&
                        state.appMode == AppMode.ADULT
                    ) {
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            LiquidGlassSecondaryPillButton(
                                text = state.categories.firstOrNull { it.id == state.categoryId }?.name
                                    ?: "Uncategorised",
                                height = 34.dp,
                                onClick = { showCategoryMenu = true },
                            )
                            DropdownMenu(
                                expanded = showCategoryMenu,
                                onDismissRequest = { showCategoryMenu = false },
                                containerColor = colors.glassSurfaceStrong,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Uncategorised", color = colors.textPrimary) },
                                    onClick = {
                                        viewModel.assignCategory(null)
                                        showCategoryMenu = false
                                    },
                                )
                                state.categories.forEach { category ->
                                    DropdownMenuItem(
                                        text = {
                                            val parentName = category.parentId?.let { parentId ->
                                                state.categories.firstOrNull { it.id == parentId }?.name
                                            }
                                            Text(
                                                if (parentName == null) category.name
                                                else "$parentName / ${category.name}",
                                                color = colors.textPrimary,
                                            )
                                        },
                                        onClick = {
                                            viewModel.assignCategory(category.id)
                                            showCategoryMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface0,
                ),
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.onRefresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                state.isLoading && state.channel == null -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(5) { ShimmerVideoCard() }
                    }
                }

                state.error != null && state.channel == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        LiquidGlassEmptyMedallion(
                            icon = Icons.Default.Warning,
                            size = 72.dp,
                            iconSize = 30.dp,
                            iconTint = colors.destructive,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Could not load channel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.error.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        LiquidGlassPrimaryPillButton(
                            text = "Retry",
                            height = 42.dp,
                            onClick = { viewModel.loadChannelProfile(isRefresh = false) },
                        )
                    }
                }

                state.channel != null -> {
                    val channel = state.channel!!
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 112.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // 1. Channel Banner
                        item(key = "banner") {
                            if (!channel.bannerUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = channel.bannerUrl,
                                    contentDescription = "Channel Banner",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 4.5f),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(76.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(colors.surface2, colors.surface1, colors.surface0),
                                            ),
                                        ),
                                )
                            }
                        }

                        // 2. Channel Profile & Header Details
                        item(key = "header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (!channel.thumbnailUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = channel.thumbnailUrl,
                                            contentDescription = channel.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(CircleShape)
                                                .hairlineBorder(CircleShape, colors.hairlineStrong),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .liquidGlassShell(CircleShape, blurRadius = 16.dp, elevation = 0.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = channel.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Spacer(modifier = Modifier.height(3.dp))

                                        val subCount = channel.subscriberCount
                                        val subText = when {
                                            subCount >= 1_000_000 -> String.format(Locale.US, "%.1fM subscribers", subCount / 1_000_000.0)
                                            subCount >= 1_000 -> String.format(Locale.US, "%.1fK subscribers", subCount / 1000.0)
                                            subCount > 0 -> "$subCount subscribers"
                                            else -> "Channel"
                                        }

                                        Text(
                                            text = subText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                when {
                                    state.isAllowed && state.isActive -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .height(38.dp)
                                                    .liquidGlassShell(CircleShape, blurRadius = 16.dp, elevation = 0.dp)
                                                    .padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                        tint = colors.accent,
                                                    )
                                                    Text(
                                                        text = "Allowed Channel",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = colors.textPrimary,
                                                    )
                                                }
                                            }

                                            LiquidGlassDestructivePillButton(
                                                text = "Remove",
                                                icon = Icons.Default.Close,
                                                height = 38.dp,
                                                onClick = { viewModel.onRemoveChannelClick() },
                                            )
                                        }
                                    }

                                    state.isAllowed && !state.isActive -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .height(38.dp)
                                                    .liquidGlassShell(CircleShape, blurRadius = 16.dp, elevation = 0.dp)
                                                    .padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.HourglassTop,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                        tint = colors.textSecondary,
                                                    )
                                                    Text(
                                                        text = state.remainingCountdown ?: "Pending",
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.sp,
                                                        color = colors.textPrimary,
                                                    )
                                                }
                                            }

                                            LiquidGlassSecondaryPillButton(
                                                text = "Cancel",
                                                height = 38.dp,
                                                onClick = { viewModel.onRemoveChannelClick() },
                                            )
                                        }
                                    }

                                    else -> {
                                        LiquidGlassPrimaryPillButton(
                                            text = "Add to Allowed Channels",
                                            icon = Icons.Default.Add,
                                            height = 44.dp,
                                            onClick = { viewModel.onAllowChannelClick() },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                if (!channel.description.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    var isExpanded by remember { mutableStateOf(false) }
                                    val descShape = RoundedCornerShape(14.dp)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlassShell(descShape, blurRadius = 16.dp, elevation = 0.dp)
                                            .clickable { isExpanded = !isExpanded }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                    ) {
                                        Column(modifier = Modifier.animateContentSize()) {
                                            Text(
                                                text = channel.description.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 18.sp,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (isExpanded) "Show less" else "More",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Videos & Shorts Section
                        when {
                            !state.isAllowed -> {
                                item(key = "restricted_not_allowed") {
                                    val cardShape = RoundedCornerShape(20.dp)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                            .liquidGlassShell(cardShape, blurRadius = 20.dp, elevation = 0.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            LiquidGlassEmptyMedallion(
                                                icon = Icons.Default.Lock,
                                                size = 64.dp,
                                                iconSize = 26.dp,
                                                iconTint = colors.textPrimary,
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = "Channel Not Allowed",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Videos from this channel are hidden because it is not in your curated channels list. Add it to view and watch its content.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textSecondary,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(modifier = Modifier.height(18.dp))
                                            LiquidGlassPrimaryPillButton(
                                                text = "Add to Allowed Channels",
                                                icon = Icons.Default.Add,
                                                height = 44.dp,
                                                onClick = { viewModel.onAllowChannelClick() },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }

                            state.isAllowed && !state.isActive -> {
                                item(key = "restricted_pending") {
                                    val cardShape = RoundedCornerShape(20.dp)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                            .liquidGlassShell(cardShape, blurRadius = 20.dp, elevation = 0.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            LiquidGlassEmptyMedallion(
                                                icon = Icons.Default.HourglassTop,
                                                size = 64.dp,
                                                iconSize = 26.dp,
                                                iconTint = colors.textPrimary,
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = "Activation in Progress",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "This channel is in its cooling-off window:\n${state.remainingCountdown ?: "Activating soon"}.\n\nVideos will unlock automatically once active.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textSecondary,
                                                textAlign = TextAlign.Center,
                                            )
                                            Spacer(modifier = Modifier.height(18.dp))
                                            LiquidGlassSecondaryPillButton(
                                                text = "Cancel Request",
                                                height = 40.dp,
                                                onClick = { viewModel.onRemoveChannelClick() },
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                // Monochrome Capsule Category Tab Row
                                item(key = "category_tabs") {
                                    val categories = state.availableCategories
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        categories.forEach { category ->
                                            val isSelected = category == state.selectedCategory
                                            Box(
                                                modifier = Modifier
                                                    .height(34.dp)
                                                    .then(
                                                        if (isSelected) {
                                                            Modifier
                                                                .clip(CircleShape)
                                                                .background(colors.accent)
                                                        } else {
                                                            Modifier.liquidGlassShell(
                                                                CircleShape,
                                                                blurRadius = 14.dp,
                                                                elevation = 0.dp,
                                                            )
                                                        },
                                                    )
                                                    .tactileClickable(pressedScale = 0.95f) {
                                                        viewModel.onCategorySelected(category)
                                                    }
                                                    .padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = category.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                        fontSize = 12.5.sp,
                                                    ),
                                                    color = if (isSelected) colors.onAccent else colors.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                if (state.isLoadingTab) {
                                    item(key = "tab_loading") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(48.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(
                                                color = colors.accent,
                                                strokeWidth = 2.dp,
                                            )
                                        }
                                    }
                                } else if (
                                    (state.selectedCategory == ChannelCategory.PLAYLISTS && state.playlists.isEmpty()) ||
                                    (state.selectedCategory != ChannelCategory.PLAYLISTS && state.videos.isEmpty())
                                ) {
                                    item(key = "tab_empty") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(48.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            LiquidGlassEmptyMedallion(
                                                icon = Icons.Default.PlayCircleOutline,
                                                size = 60.dp,
                                                iconSize = 24.dp,
                                                iconTint = colors.textMuted,
                                            )
                                            Text(
                                                text = "No ${state.selectedCategory.label.lowercase()} found.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.textSecondary,
                                            )
                                        }
                                    }
                                } else {
                                    when (state.selectedCategory) {
                                        ChannelCategory.PLAYLISTS -> {
                                            item(key = "playlists_top_spacing") {
                                                Spacer(modifier = Modifier.height(6.dp))
                                            }
                                            items(state.playlists, key = { "pl_${it.playlistId}" }) { playlist ->
                                                ChannelPlaylistItem(
                                                    playlist = playlist,
                                                    onClick = { onPlaylistClick(playlist) },
                                                )
                                                HorizontalDivider(
                                                    color = colors.hairline,
                                                    thickness = SelectTubeSpacing.HairlineWidth,
                                                    modifier = Modifier.padding(horizontal = 16.dp),
                                                )
                                            }
                                        }

                                        ChannelCategory.SHORTS -> {
                                            item(key = "shorts_top_spacing") {
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }
                                            items(
                                                state.videos.chunked(2),
                                                key = { pair -> pair.first().url.ifBlank { pair.first().videoId } },
                                            ) { pair ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 5.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    pair.forEach { shortVideo ->
                                                        val shortKey = shortVideo.videoId.ifBlank { shortVideo.url }
                                                        val shortDisplayTitle = titleOverrides[shortKey] ?: shortVideo.title
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            ShortGridItem(
                                                                video = shortVideo.copy(title = shortDisplayTitle),
                                                                progress = watchProgress[shortVideo.videoId],
                                                                onClick = {
                                                                    val progress = watchProgress[shortVideo.videoId]
                                                                    onVideoClick(shortVideo.copy(resumePositionMs = progress?.resumePositionMs ?: 0L))
                                                                },
                                                            )
                                                        }
                                                    }
                                                    if (pair.size == 1) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }

                                        else -> {
                                            item(key = "videos_top_spacing") {
                                                Spacer(modifier = Modifier.height(6.dp))
                                            }
                                            items(state.videos, key = { it.videoId.ifBlank { it.url } }) { video ->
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
                                                        resumePositionMs = watchProgress[videoKey]?.resumePositionMs ?: 0L,
                                                    )
                                                }
                                                ChannelWidescreenVideoItem(
                                                    video = video.copy(title = displayTitle),
                                                    isLiveTab = state.selectedCategory == ChannelCategory.LIVESTREAMS,
                                                    progress = watchProgress[videoKey],
                                                    onClick = {
                                                        val progress = watchProgress[videoKey]
                                                        onVideoClick(video.copy(resumePositionMs = progress?.resumePositionMs ?: 0L))
                                                    },
                                                    onMoreOptions = { activeActionTarget = target },
                                                )
                                            }
                                        }
                                    }

                                    if (state.isLoadingMore) {
                                        item(key = "loading_more") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(20.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(26.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colors.accent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Password Dialog for Allowing Channel
    if (state.showPasswordDialog) {
        var passwordVisible by remember { mutableStateOf(false) }

        LiquidGlassDialog(
            onDismissRequest = { viewModel.dismissPasswordDialog() },
            icon = Icons.Default.Lock,
            title = if (state.isFirstTimePasswordSetup) "Set Protection Password" else "Confirm Allow Channel",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { viewModel.dismissPasswordDialog() },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = if (state.isSubmittingAction) "Saving..." else "Confirm",
                        height = 42.dp,
                        enabled = !state.isSubmittingAction,
                        onClick = { viewModel.onConfirmPasswordSubmit() },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = if (state.isFirstTimePasswordSetup) {
                    "Set a password for Select Tube. This channel will become active immediately."
                } else {
                    "Enter your password to allow this channel. Once confirmed, it will activate in 2 hours."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )

            ChannelPasswordField(
                value = state.passwordInput,
                onValueChange = { viewModel.onPasswordInputChange(it) },
                placeholder = "Password",
                visible = passwordVisible,
                onToggleVisibility = { passwordVisible = !passwordVisible },
            )

            if (state.isFirstTimePasswordSetup) {
                ChannelPasswordField(
                    value = state.confirmPasswordInput,
                    onValueChange = { viewModel.onConfirmPasswordInputChange(it) },
                    placeholder = "Confirm password",
                    visible = passwordVisible,
                    onToggleVisibility = { passwordVisible = !passwordVisible },
                )
            }

            if (state.passwordError != null) {
                Text(
                    text = state.passwordError.orEmpty(),
                    color = colors.destructive,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    // Remove Confirmation Dialog
    if (state.showRemoveConfirmDialog) {
        LiquidGlassDialog(
            onDismissRequest = { viewModel.dismissRemoveConfirmDialog() },
            icon = Icons.Default.Close,
            iconTint = colors.destructive,
            title = "Remove Channel?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { viewModel.dismissRemoveConfirmDialog() },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassDestructivePillButton(
                        text = "Remove",
                        height = 42.dp,
                        onClick = { viewModel.onConfirmRemove() },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = "Remove '${state.channel?.name ?: "this channel"}' from your allowed list? Videos from this channel will stop appearing in your feed.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ChannelPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .liquidGlassShell(RoundedCornerShape(14.dp), blurRadius = 16.dp, elevation = 0.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ShortGridItem(
    video: VideoFeedItem,
    progress: com.selecttube.app.data.repository.WatchProgress?,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val cardShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(cardShape)
            .background(colors.surface1)
            .hairlineBorder(cardShape, colors.hairline)
            .tactileClickable(pressedScale = 0.97f, onClick = onClick),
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
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = colors.textMuted,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.92f),
                        ),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Column {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF2F0EB),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp,
                )
                if (!video.uploadDateText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = video.uploadDateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF2F0EB).copy(alpha = 0.72f),
                        maxLines = 1,
                    )
                }
            }
            WatchProgressOverlay(progress)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChannelWidescreenVideoItem(
    video: VideoFeedItem,
    isLiveTab: Boolean,
    progress: com.selecttube.app.data.repository.WatchProgress?,
    onClick: () -> Unit,
    onMoreOptions: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val thumbShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onMoreOptions,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                    modifier = Modifier.size(48.dp),
                    tint = colors.textMuted,
                )
            }

            if (video.durationSeconds > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .liquidGlassVideoPill(badgeShape, showTopCaustic = false)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = formatDuration(video.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF2F0EB),
                    )
                }
            } else if (isLiveTab) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(badgeShape)
                        .background(colors.destructive)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            WatchProgressOverlay(progress)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 20.sp,
                )

                if (!video.uploadDateText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = video.uploadDateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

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
    val s = seconds % 60
    val m = (seconds / 60) % 60
    val h = seconds / 3600
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

@Composable
private fun ChannelPlaylistItem(
    playlist: ResolvedPlaylist,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val thumbShape = RoundedCornerShape(10.dp)
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(132.dp)
                .aspectRatio(16f / 9f)
                .clip(thumbShape)
                .background(colors.surface1)
                .hairlineBorder(thumbShape, colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (!playlist.thumbnailUrl.isNullOrBlank()) {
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
                    modifier = Modifier.size(34.dp),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .liquidGlassVideoPill(badgeShape, showTopCaustic = false)
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlaylistPlay,
                        contentDescription = null,
                        tint = Color(0xFFF2F0EB),
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "${playlist.videoCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF2F0EB),
                        fontSize = 10.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${playlist.uploaderName ?: "Playlist"} · ${playlist.videoCount} videos",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "VIEW PLAYLIST",
                style = SelectTubeTextStyles.SectionHeader,
                color = colors.textMuted,
            )
        }
    }
}
