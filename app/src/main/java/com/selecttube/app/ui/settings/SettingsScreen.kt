package com.selecttube.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.selecttube.app.data.update.UpdateState
import com.selecttube.app.ui.common.LiquidGlassDestructivePillButton
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.takeout.TakeoutImportSheet
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable
import com.selecttube.app.ui.update.UpdateDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onAddChannel: () -> Unit,
    onAddPlaylist: () -> Unit = {},
    onManageCategories: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var channelToRemove by remember { mutableStateOf<ChannelItemUiState?>(null) }
    var playlistToRemove by remember { mutableStateOf<PlaylistItemUiState?>(null) }
    var showTakeoutImport by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.lockSettings()
        }
    }

    UpdateDialog(
        state = updateState,
        onDismiss = viewModel::dismissUpdate,
        onDownload = viewModel::downloadUpdate,
        onInstall = viewModel::installUpdate,
        onRetry = viewModel::retryUpdate,
    )

    // ── 1. Full Screen Parent Gate in Child Mode when locked ──────────────────
    if (uiState.appMode == AppMode.CHILD && !uiState.isParentUnlocked) {
        Scaffold(
            containerColor = colors.surface0,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Settings",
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
            bottomBar = {
                AppInfoSection(
                    versionName = viewModel.currentVersion,
                    updateState = updateState,
                    onCheckForUpdates = { viewModel.checkForUpdates() },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassShell(RoundedCornerShape(24.dp), blurRadius = 22.dp, elevation = 0.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LiquidGlassEmptyMedallion(
                        icon = Icons.Default.Lock,
                        size = 68.dp,
                        iconSize = 28.dp,
                        iconTint = colors.textPrimary,
                    )

                    Text(
                        text = "Parental Settings Locked",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = "Enter your Parent Master Password to view or edit settings, channels, and parental controls.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )

                    SettingsPasswordField(
                        value = uiState.unlockPasswordInput,
                        onValueChange = { viewModel.onUnlockPasswordChange(it) },
                        placeholder = "Parent Master Password",
                        imeAction = ImeAction.Done,
                        onDone = {
                            if (uiState.unlockPasswordInput.isNotBlank()) {
                                viewModel.submitUnlockPassword()
                            }
                        },
                    )

                    if (uiState.unlockError != null) {
                        Text(
                            text = uiState.unlockError ?: "",
                            color = colors.destructive,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                        )
                    }

                    LiquidGlassPrimaryPillButton(
                        text = "Unlock Settings",
                        icon = Icons.Default.LockOpen,
                        height = 46.dp,
                        enabled = uiState.unlockPasswordInput.isNotBlank(),
                        onClick = { viewModel.submitUnlockPassword() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        return
    }

    // ── 2. Full Settings Content (Adult Mode or Unlocked Child Mode) ─────────
    Scaffold(
        containerColor = colors.surface0,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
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
        bottomBar = {
            AppInfoSection(
                versionName = viewModel.currentVersion,
                updateState = updateState,
                onCheckForUpdates = { viewModel.checkForUpdates() },
            )
        },
        floatingActionButton = {
            var showAddMenu by remember { mutableStateOf(false) }

            Box {
                LiquidGlassIconButton(
                    icon = Icons.Default.Add,
                    contentDescription = "Add Content",
                    size = 52.dp,
                    iconSize = 24.dp,
                    tint = colors.onAccent,
                    onClick = {
                        when (selectedTab) {
                            1 -> onAddChannel()
                            2 -> onAddPlaylist()
                            else -> showAddMenu = true
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent),
                )

                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false },
                    containerColor = colors.glassSurfaceStrong,
                ) {
                    DropdownMenuItem(
                        text = { Text("Add Channel", color = colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = colors.textSecondary) },
                        onClick = {
                            showAddMenu = false
                            onAddChannel()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Add Playlist", color = colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = colors.textSecondary) },
                        onClick = {
                            showAddMenu = false
                            onAddPlaylist()
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            // ── Mode & Parental Controls Card ────────────────────────────────
            item(key = "mode_card") {
                ModeSection(
                    uiState = uiState,
                    onRequestSwitchToChild = { viewModel.requestSwitchToChildMode() },
                    onRequestSwitchToAdult = { viewModel.requestSwitchToAdultMode() },
                    onToggleShorts = { viewModel.setParentalShortsDisabled(it) },
                    onToggleDailyLimit = { viewModel.setParentalDailyLimitMinutes(if (it) 60 else 0) },
                    onToggleBedtime = { viewModel.setParentalBedtimeEnabled(it) },
                    onToggleCategorisation = viewModel::setCategorisationEnabled,
                    onManageCategories = onManageCategories,
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            // ── Monochrome Capsule Filter Chips ──────────────────────────────
            item(key = "curation_chips") {
                val pendingPlaylistsCount = uiState.playlists.count { !it.isActive }
                val pendingChannelsCount = uiState.channels.count { !it.isActive }
                val totalPending = pendingPlaylistsCount + pendingChannelsCount

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsFilterPill(
                        label = "All (${uiState.channels.size + uiState.playlists.size})",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                    )
                    SettingsFilterPill(
                        label = "Channels (${uiState.channels.size})",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                    )
                    SettingsFilterPill(
                        label = "Playlists (${uiState.playlists.size})",
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                    )
                    if (totalPending > 0) {
                        SettingsFilterPill(
                            label = "Pending ($totalPending)",
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                        )
                    }
                }
                HorizontalDivider(
                    thickness = SelectTubeSpacing.HairlineWidth,
                    color = colors.hairline,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            // ── Top Pending Activation Section ──
            val pendingChannels = uiState.channels.filter { !it.isActive }
            val pendingPlaylists = uiState.playlists.filter { !it.isActive }
            val showPendingSection = (selectedTab == 0 || selectedTab == 3) && (pendingChannels.isNotEmpty() || pendingPlaylists.isNotEmpty())

            if (showPendingSection) {
                item(key = "pending_activation_header") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PENDING ACTIVATION · ${pendingChannels.size + pendingPlaylists.size}",
                            style = SelectTubeTextStyles.SectionHeader,
                            color = colors.textMuted,
                        )
                    }
                }

                items(pendingChannels, key = { "top_pend_ch_${it.channelId}" }) { channel ->
                    ChannelItem(
                        channel = channel,
                        onRemove = { channelToRemove = channel },
                        onCancelPending = { viewModel.cancelPending(channel.channelId) },
                    )
                    HorizontalDivider(
                        thickness = SelectTubeSpacing.HairlineWidth,
                        color = colors.hairline,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                items(pendingPlaylists, key = { "top_pend_pl_${it.playlistId}" }) { playlist ->
                    PlaylistItem(
                        playlist = playlist,
                        onRemove = { playlistToRemove = playlist },
                        onCancelPending = { viewModel.cancelPendingPlaylist(playlist.playlistId) },
                    )
                    HorizontalDivider(
                        thickness = SelectTubeSpacing.HairlineWidth,
                        color = colors.hairline,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            if (selectedTab == 3 && pendingChannels.isEmpty() && pendingPlaylists.isEmpty()) {
                item(key = "pending_none_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No pending additions. All channels and playlists are active!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // ── Channels Section ─────────────────────────────────────────────
            if (selectedTab == 0 || selectedTab == 1) {
                val channelsToShow = if (selectedTab == 0 && (pendingChannels.isNotEmpty() || pendingPlaylists.isNotEmpty())) {
                    uiState.channels.filter { it.isActive }
                } else {
                    uiState.channels
                }

                item(key = "channels_header") {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ALLOWED CHANNELS · ${channelsToShow.size}",
                            style = SelectTubeTextStyles.SectionHeader,
                            color = colors.textMuted,
                        )
                        LiquidGlassSecondaryPillButton(
                            text = "Add",
                            icon = Icons.Default.Add,
                            height = 32.dp,
                            onClick = onAddChannel,
                        )
                    }
                }

                if (channelsToShow.isEmpty()) {
                    item(key = "channels_empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No channels added yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else {
                    items(channelsToShow, key = { "ch_${it.channelId}" }) { channel ->
                        ChannelItem(
                            channel = channel,
                            onRemove = { channelToRemove = channel },
                            onCancelPending = { viewModel.cancelPending(channel.channelId) },
                        )
                        HorizontalDivider(
                            thickness = SelectTubeSpacing.HairlineWidth,
                            color = colors.hairline,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            // ── Playlists Section ────────────────────────────────────────────
            if (selectedTab == 0 || selectedTab == 2) {
                val playlistsToShow = if (selectedTab == 0 && (pendingChannels.isNotEmpty() || pendingPlaylists.isNotEmpty())) {
                    uiState.playlists.filter { it.isActive }
                } else {
                    uiState.playlists
                }

                item(key = "playlists_header") {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CURATED PLAYLISTS · ${playlistsToShow.size}",
                            style = SelectTubeTextStyles.SectionHeader,
                            color = colors.textMuted,
                        )
                        LiquidGlassSecondaryPillButton(
                            text = "Add",
                            icon = Icons.Default.Add,
                            height = 32.dp,
                            onClick = onAddPlaylist,
                        )
                    }
                }

                if (playlistsToShow.isEmpty()) {
                    item(key = "playlists_empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No playlists added yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else {
                    items(playlistsToShow, key = { "pl_${it.playlistId}" }) { playlist ->
                        PlaylistItem(
                            playlist = playlist,
                            onRemove = { playlistToRemove = playlist },
                            onCancelPending = { viewModel.cancelPendingPlaylist(playlist.playlistId) },
                        )
                        HorizontalDivider(
                            thickness = SelectTubeSpacing.HairlineWidth,
                            color = colors.hairline,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            // ── Import & Backup Section ──────────────────────────────────────
            item(key = "import_backup_section") {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "IMPORT & BACKUP",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .liquidGlassShell(RoundedCornerShape(20.dp), blurRadius = 20.dp, elevation = 0.dp)
                        .tactileClickable { showTakeoutImport = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .hairlineBorder(RoundedCornerShape(10.dp), colors.hairline),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bulk Import (Google Takeout / NewPipe)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Import subscriptions from a Takeout .zip/.csv or NewPipe .json file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Takeout Import Sheet ─────────────────────────────────────────────────
    if (showTakeoutImport) {
        TakeoutImportSheet(
            onDismiss = { showTakeoutImport = false },
        )
    }

    // ── Dialogs ──────────────────────────────────────────────────────────────
    channelToRemove?.let { channel ->
        LiquidGlassDialog(
            onDismissRequest = { channelToRemove = null },
            icon = Icons.Default.Delete,
            iconTint = colors.destructive,
            title = "Remove channel?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { channelToRemove = null },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassDestructivePillButton(
                        text = "Remove",
                        height = 42.dp,
                        onClick = {
                            viewModel.removeChannel(channel.channelId)
                            channelToRemove = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = "\"${channel.name}\" will be removed from your selected channels.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }

    playlistToRemove?.let { playlist ->
        LiquidGlassDialog(
            onDismissRequest = { playlistToRemove = null },
            icon = Icons.Default.Delete,
            iconTint = colors.destructive,
            title = "Remove playlist?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { playlistToRemove = null },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassDestructivePillButton(
                        text = "Remove",
                        height = 42.dp,
                        onClick = {
                            viewModel.removePlaylist(playlist.playlistId)
                            playlistToRemove = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = "\"${playlist.name}\" will be removed from your curated playlists.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }

    if (uiState.showConfirmSwitchToAdultDialog) {
        LiquidGlassDialog(
            onDismissRequest = { viewModel.dismissConfirmSwitchToAdultDialog() },
            icon = Icons.Default.Person,
            title = "Switch to Adult Mode?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { viewModel.dismissConfirmSwitchToAdultDialog() },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = "Switch",
                        height = 42.dp,
                        onClick = { viewModel.confirmSwitchToAdultMode() },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = "All parental controls (Shorts restrictions, bedtime schedule, screen time limit) will be disabled, and additions will use the 2-hour delay instead of a password.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }

    if (uiState.showSwitchToChildDialog) {
        LiquidGlassDialog(
            onDismissRequest = { viewModel.dismissSwitchToChildDialog() },
            icon = Icons.Default.Security,
            title = "Set Up Child Mode",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { viewModel.dismissSwitchToChildDialog() },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = "Enable",
                        height = 42.dp,
                        onClick = { viewModel.submitSwitchToChildMode() },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                text = "Create a Parent Master Password to lock Settings, channel approvals, and parental controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            SettingsPasswordField(
                value = uiState.childPasswordInput,
                onValueChange = { viewModel.onChildPasswordChange(it) },
                placeholder = "Parent Password",
            )
            SettingsPasswordField(
                value = uiState.childConfirmPasswordInput,
                onValueChange = { viewModel.onChildConfirmPasswordChange(it) },
                placeholder = "Confirm Parent Password",
            )
            if (uiState.childPasswordError != null) {
                Text(
                    text = uiState.childPasswordError ?: "",
                    color = colors.destructive,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SettingsFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = Modifier
            .height(34.dp)
            .then(
                if (selected) {
                    Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                } else {
                    Modifier.liquidGlassShell(CircleShape, blurRadius = 14.dp, elevation = 0.dp)
                },
            )
            .tactileClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) colors.onAccent else colors.textSecondary,
        )
    }
}

@Composable
private fun SettingsPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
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
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ModeSection(
    uiState: SettingsUiState,
    onRequestSwitchToChild: () -> Unit,
    onRequestSwitchToAdult: () -> Unit,
    onToggleShorts: (Boolean) -> Unit,
    onToggleDailyLimit: (Boolean) -> Unit,
    onToggleBedtime: (Boolean) -> Unit,
    onToggleCategorisation: (Boolean) -> Unit,
    onManageCategories: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .liquidGlassShell(RoundedCornerShape(20.dp), blurRadius = 20.dp, elevation = 0.dp)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (uiState.appMode == AppMode.ADULT) Icons.Default.Person else Icons.Default.Security,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.appMode == AppMode.ADULT) "Adult Mode" else "Child Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
            }
            MonochromeStatusPill(
                label = if (uiState.appMode == AppMode.ADULT) "Mindful" else "Protected",
                isActive = true,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.appMode == AppMode.ADULT) {
            Text(
                text = "Direct channel and playlist curation for mindful focus. Subsequent additions activate a 2-hour cooling-off delay to stop impulse binging.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))
            LiquidGlassSecondaryPillButton(
                text = "Switch to Child Mode",
                icon = Icons.Default.Security,
                height = 42.dp,
                onClick = onRequestSwitchToChild,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(
                text = "Channels, playlists, and settings are protected with your Parent Master Password.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonochromeControlToggle(
                    icon = Icons.Default.SmartDisplay,
                    title = "Block Shorts",
                    subtitle = "Completely hides YouTube Shorts across all channels",
                    checked = uiState.parentalShortsDisabled,
                    onCheckedChange = onToggleShorts,
                )
                MonochromeControlToggle(
                    icon = Icons.Default.Bedtime,
                    title = "Bedtime Schedule",
                    subtitle = "Pauses playback between 9:00 PM and 7:00 AM",
                    checked = uiState.parentalBedtimeEnabled,
                    onCheckedChange = onToggleBedtime,
                )
                MonochromeControlToggle(
                    icon = Icons.Default.Timer,
                    title = "Daily Limit (60 min)",
                    subtitle = if (uiState.parentalDailyLimitMinutes > 0) "Limit playback to 60 minutes per day" else "No daily limit",
                    checked = uiState.parentalDailyLimitMinutes > 0,
                    onCheckedChange = onToggleDailyLimit,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LiquidGlassSecondaryPillButton(
                text = "Switch to Adult Mode",
                icon = Icons.Default.Person,
                height = 42.dp,
                onClick = onRequestSwitchToAdult,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        MonochromeControlToggle(
            icon = Icons.Default.VideoLibrary,
            title = "Channel Categorisation",
            subtitle = "Filter the feed by your channel categories",
            checked = uiState.categorisationEnabled,
            onCheckedChange = onToggleCategorisation,
        )
        if (uiState.categorisationEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassSecondaryPillButton(
                text = "Manage Categories →",
                height = 40.dp,
                onClick = onManageCategories,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ChannelItem(
    channel: ChannelItemUiState,
    onRemove: () -> Unit,
    onCancelPending: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (channel.thumbnailUrl != null) {
            AsyncImage(
                model = channel.thumbnailUrl,
                contentDescription = channel.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .hairlineBorder(CircleShape, colors.hairline),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = colors.textMuted,
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!channel.isActive && channel.remainingTimeFormatted != null) {
                Text(
                    text = "Unlocks in ${channel.remainingTimeFormatted}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        MonochromeStatusPill(
            label = if (channel.isActive) "Active" else "Pending",
            isActive = channel.isActive,
        )

        IconButton(onClick = if (channel.isActive) onRemove else onCancelPending) {
            Icon(
                imageVector = if (channel.isActive) Icons.Default.Delete else Icons.Default.Cancel,
                contentDescription = if (channel.isActive) "Remove channel" else "Cancel addition",
                tint = if (channel.isActive) colors.textMuted else colors.destructive,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PlaylistItem(
    playlist: PlaylistItemUiState,
    onRemove: () -> Unit,
    onCancelPending: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 40.dp)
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
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${playlist.uploaderName ?: "Unknown"} · ${playlist.videoCount} videos",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!playlist.isActive && playlist.remainingTimeFormatted != null) {
                Text(
                    text = "Unlocks in ${playlist.remainingTimeFormatted}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        MonochromeStatusPill(
            label = if (playlist.isActive) "Active" else "Pending",
            isActive = playlist.isActive,
        )

        IconButton(onClick = if (playlist.isActive) onRemove else onCancelPending) {
            Icon(
                imageVector = if (playlist.isActive) Icons.Default.Delete else Icons.Default.Cancel,
                contentDescription = if (playlist.isActive) "Remove playlist" else "Cancel addition",
                tint = if (playlist.isActive) colors.textMuted else colors.destructive,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AppInfoSection(
    versionName: String,
    updateState: UpdateState,
    onCheckForUpdates: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), blurRadius = 22.dp, elevation = 8.dp)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Select Tube",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Version $versionName",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            LiquidGlassPrimaryPillButton(
                text = if (updateState is UpdateState.Checking) "Checking..." else "Check Updates",
                icon = if (updateState is UpdateState.Checking) null else Icons.Default.SystemUpdate,
                height = 38.dp,
                enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
                onClick = onCheckForUpdates,
            )
        }

        if (updateState is UpdateState.UpToDate) {
            Text(
                text = "You are using the latest version of Select Tube.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}
