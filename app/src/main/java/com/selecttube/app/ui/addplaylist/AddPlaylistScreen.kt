package com.selecttube.app.ui.addplaylist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.youtube.ResolvedPlaylist
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassTextField
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaylistScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddPlaylistViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            onNavigateBack()
        }
    }

    Scaffold(
        containerColor = colors.surface0,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Add Playlist",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface0),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Mode notice pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .liquidGlassShell(RoundedCornerShape(12.dp), blurRadius = 14.dp, elevation = 0.dp)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = if (state.appMode == AppMode.ADULT) {
                        "Adult Mode: No passwords required. 2-hour delay applies after your first playlist."
                    } else {
                        "Child Mode: Parent Master Password is required to approve playlists."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            // Segmented Liquid Glass Tab Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .liquidGlassShell(CircleShape, blurRadius = 18.dp, elevation = 0.dp)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PlaylistModeTab(
                    label = "Paste Link",
                    icon = Icons.Default.Link,
                    selected = state.selectedTab == AddPlaylistTab.LINK_PASTE,
                    onClick = { viewModel.onTabSelected(AddPlaylistTab.LINK_PASTE) },
                    modifier = Modifier.weight(1f),
                )
                PlaylistModeTab(
                    label = "Search",
                    icon = Icons.Default.Search,
                    selected = state.selectedTab == AddPlaylistTab.SEARCH,
                    onClick = { viewModel.onTabSelected(AddPlaylistTab.SEARCH) },
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "tab_input") {
                    when (state.selectedTab) {
                        AddPlaylistTab.LINK_PASTE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "YOUTUBE PLAYLIST URL OR ID",
                                    style = SelectTubeTextStyles.SectionHeader,
                                    color = colors.textMuted,
                                )
                                LiquidGlassTextField(
                                    value = state.linkInput,
                                    onValueChange = viewModel::onLinkInputChange,
                                    placeholder = "https://www.youtube.com/playlist?list=PL...",
                                    leadingIcon = Icons.Default.Link,
                                    imeAction = ImeAction.Done,
                                    onImeAction = { viewModel.resolveDirectLink() },
                                )
                                LiquidGlassPrimaryPillButton(
                                    text = if (state.isResolving) "Finding playlist..." else "Find & Select Playlist",
                                    icon = if (state.isResolving) null else Icons.Default.Add,
                                    height = 44.dp,
                                    enabled = state.linkInput.isNotBlank() && !state.isResolving,
                                    onClick = viewModel::resolveDirectLink,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        AddPlaylistTab.SEARCH -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LiquidGlassTextField(
                                    value = state.searchQuery,
                                    onValueChange = viewModel::onSearchQueryChange,
                                    placeholder = "Search playlists (e.g. Crash Course)",
                                    leadingIcon = Icons.Default.Search,
                                    imeAction = ImeAction.Search,
                                    onImeAction = { viewModel.searchPlaylists() },
                                    modifier = Modifier.weight(1f),
                                )
                                LiquidGlassPrimaryPillButton(
                                    text = if (state.isSearching) "..." else "Go",
                                    height = 46.dp,
                                    enabled = state.searchQuery.isNotBlank() && !state.isSearching,
                                    onClick = viewModel::searchPlaylists,
                                )
                            }
                        }
                    }
                }

                if (state.errorMessage != null) {
                    item(key = "error_banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.destructive.copy(alpha = 0.14f))
                                .hairlineBorder(RoundedCornerShape(12.dp), colors.destructive.copy(alpha = 0.4f))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = state.errorMessage ?: "",
                                color = colors.destructive,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                if (state.selectedTab == AddPlaylistTab.SEARCH) {
                    if (state.isSearching) {
                        item(key = "search_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp)
                            }
                        }
                    } else {
                        items(state.searchResults, key = { it.playlistId }) { playlist ->
                            val isStaged = state.stagedPlaylists.any { it.playlistId == playlist.playlistId }
                            PlaylistSearchCard(
                                playlist = playlist,
                                isStaged = isStaged,
                                onToggleStage = {
                                    if (isStaged) {
                                        viewModel.unstagePlaylist(playlist.playlistId)
                                    } else {
                                        viewModel.stagePlaylist(playlist)
                                    }
                                },
                            )
                        }
                    }
                }

                if (state.stagedPlaylists.isNotEmpty()) {
                    item(key = "staged_header") {
                        Text(
                            text = "SELECTED PLAYLISTS · ${state.stagedPlaylists.size}",
                            style = SelectTubeTextStyles.SectionHeader,
                            color = colors.textMuted,
                        )
                    }

                    items(state.stagedPlaylists, key = { "staged_${it.playlistId}" }) { playlist ->
                        StagedPlaylistCard(
                            playlist = playlist,
                            onRemove = { viewModel.unstagePlaylist(playlist.playlistId) },
                        )
                    }

                    item(key = "save_section") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            if (state.appMode == AppMode.CHILD) {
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
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (state.passwordInput.isEmpty()) {
                                                Text(
                                                    "Parent Master Password",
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
                                }
                            }

                            LiquidGlassPrimaryPillButton(
                                text = when {
                                    state.isSaving -> "Saving..."
                                    state.appMode == AppMode.ADULT -> "Save ${state.stagedPlaylists.size} Playlist(s)"
                                    else -> "Approve & Add ${state.stagedPlaylists.size} Playlist(s)"
                                },
                                height = 48.dp,
                                enabled = !state.isSaving && (state.appMode == AppMode.ADULT || state.passwordInput.isNotBlank()),
                                onClick = viewModel::saveStagedPlaylists,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (selected) colors.accent else Color.Transparent)
            .tactileClickable(pressedScale = 0.96f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.onAccent else colors.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                ),
                color = if (selected) colors.onAccent else colors.textSecondary,
            )
        }
    }
}

@Composable
private fun PlaylistSearchCard(
    playlist: ResolvedPlaylist,
    isStaged: Boolean,
    onToggleStage: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(16.dp), blurRadius = 16.dp, elevation = 0.dp)
            .tactileClickable(pressedScale = 0.98f, onClick = onToggleStage)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 96.dp, height = 54.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surface1)
                .hairlineBorder(RoundedCornerShape(8.dp), colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (playlist.thumbnailUrl != null) {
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
                    modifier = Modifier.size(30.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${playlist.uploaderName ?: "Unknown"} · ${playlist.videoCount} videos",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isStaged) colors.accent else colors.surface2)
                .tactileClickable(pressedScale = 0.92f, onClick = onToggleStage),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isStaged) Icons.Default.Check else Icons.Default.Add,
                contentDescription = if (isStaged) "Selected" else "Add",
                tint = if (isStaged) colors.onAccent else colors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun StagedPlaylistCard(
    playlist: ResolvedPlaylist,
    onRemove: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(16.dp), blurRadius = 16.dp, elevation = 0.dp)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 80.dp, height = 45.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surface1)
                .hairlineBorder(RoundedCornerShape(6.dp), colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            if (playlist.thumbnailUrl != null) {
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
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${playlist.uploaderName ?: "Unknown"} · ${playlist.videoCount} videos",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        IconButton(onClick = onRemove) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove",
                tint = colors.destructive,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
