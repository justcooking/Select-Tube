package com.selecttube.app.ui.addchannel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.youtube.ResolvedChannel
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.LiquidGlassTextField
import com.selecttube.app.ui.takeout.TakeoutImportDialog
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChannelScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddChannelViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var showTakeoutImport by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            onNavigateBack()
        }
    }

    if (showTakeoutImport && state.appMode == AppMode.ADULT) {
        TakeoutImportDialog(
            onDismiss = { showTakeoutImport = false },
            onImportComplete = {
                showTakeoutImport = false
                onNavigateBack()
            },
        )
    }

    Scaffold(
        containerColor = colors.surface0,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Add Channels",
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
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Segmented Liquid Glass Mode Switcher ─────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassShell(CircleShape, blurRadius = 18.dp, elevation = 0.dp)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SegmentedGlassTab(
                    label = "Search Channels",
                    icon = Icons.Default.Search,
                    selected = state.selectedTab == AddChannelTab.SEARCH,
                    onClick = { viewModel.onTabSelected(AddChannelTab.SEARCH) },
                    modifier = Modifier.weight(1f),
                )
                SegmentedGlassTab(
                    label = "ID, URL or Handle",
                    icon = Icons.Default.Link,
                    selected = state.selectedTab == AddChannelTab.DIRECT_INPUT,
                    onClick = { viewModel.onTabSelected(AddChannelTab.DIRECT_INPUT) },
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.appMode == AppMode.ADULT) {
                LiquidGlassSecondaryPillButton(
                    text = "Import Subscriptions from YouTube",
                    icon = Icons.Default.UploadFile,
                    height = 42.dp,
                    onClick = { showTakeoutImport = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // ── Input / Search Area ──────────────────────────────────────────
            when (state.selectedTab) {
                AddChannelTab.SEARCH -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiquidGlassTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchQueryChange,
                            placeholder = "e.g. Veritasium, Kurzgesagt",
                            leadingIcon = Icons.Default.Search,
                            imeAction = ImeAction.Search,
                            onImeAction = { viewModel.searchChannels() },
                            modifier = Modifier.weight(1f),
                        )

                        LiquidGlassPrimaryPillButton(
                            text = if (state.isSearching) "..." else "Go",
                            height = 46.dp,
                            enabled = !state.isSearching && state.searchQuery.isNotBlank(),
                            onClick = viewModel::searchChannels,
                        )
                    }

                    if (state.searchResults.isNotEmpty()) {
                        Text(
                            text = "SEARCH RESULTS",
                            style = SelectTubeTextStyles.SectionHeader,
                            color = colors.textMuted,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.searchResults.forEach { channel ->
                                val isAlreadyStaged = state.stagedChannels.any { it.channelId == channel.channelId }
                                SearchResultCard(
                                    channel = channel,
                                    isStaged = isAlreadyStaged,
                                    onAdd = { viewModel.addResolvedChannelToStaged(channel) },
                                )
                            }
                        }
                    }
                }

                AddChannelTab.DIRECT_INPUT -> {
                    LiquidGlassTextField(
                        value = state.directInput,
                        onValueChange = viewModel::onDirectInputChange,
                        placeholder = "@veritasium or UC_x5XG1OV2P6uZZ5FSM9Ttw",
                        leadingIcon = Icons.Default.Link,
                        imeAction = ImeAction.Done,
                        onImeAction = { viewModel.resolveAndStageDirectInput() },
                    )

                    LiquidGlassSecondaryPillButton(
                        text = if (state.isResolving) "Resolving channel..." else "Resolve & Add to Review List",
                        icon = if (state.isResolving) null else Icons.Default.Add,
                        height = 44.dp,
                        enabled = !state.isResolving && state.directInput.isNotBlank(),
                        onClick = viewModel::resolveAndStageDirectInput,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (
                state.categorisationEnabled &&
                state.appMode == AppMode.ADULT &&
                state.stagedChannels.isNotEmpty()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "ASSIGN CATEGORY",
                        style = SelectTubeTextStyles.SectionHeader,
                        color = colors.textMuted,
                    )
                    Box {
                        LiquidGlassSecondaryPillButton(
                            text = state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name
                                ?: "Uncategorised",
                            height = 34.dp,
                            onClick = { categoryMenuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = categoryMenuExpanded,
                            onDismissRequest = { categoryMenuExpanded = false },
                            containerColor = colors.glassSurfaceStrong,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Uncategorised", color = colors.textPrimary) },
                                onClick = {
                                    viewModel.onCategorySelected(null)
                                    categoryMenuExpanded = false
                                },
                            )
                            state.categories.forEach { category ->
                                DropdownMenuItem(
                                    text = {
                                        val parentName = category.parentId?.let { parentId ->
                                            state.categories.firstOrNull { it.id == parentId }?.name
                                        }
                                        Text(
                                            if (parentName == null) category.name else "$parentName / ${category.name}",
                                            color = colors.textPrimary,
                                        )
                                    },
                                    onClick = {
                                        viewModel.onCategorySelected(category.id)
                                        categoryMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = SelectTubeSpacing.HairlineWidth, color = colors.hairline)

            // ── Review List ──────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "REVIEW LIST",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
                Text(
                    text = "${state.stagedChannels.size} channel${if (state.stagedChannels.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textPrimary,
                )
            }

            if (state.stagedChannels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassShell(RoundedCornerShape(16.dp), blurRadius = 16.dp, elevation = 0.dp)
                        .padding(16.dp),
                ) {
                    Text(
                        text = "No channels in review list yet. Search or enter a channel above to stage it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            } else {
                state.stagedChannels.forEach { item ->
                    val cardShape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassShell(cardShape, blurRadius = 16.dp, elevation = 0.dp)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (item.thumbnailUrl != null) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.displayName,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .hairlineBorder(CircleShape, colors.hairline),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface2),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = colors.textMuted)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.channelId,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(onClick = { viewModel.removeStagedChannel(item.channelId) }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = colors.destructive,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = SelectTubeSpacing.HairlineWidth, color = colors.hairline)

            // ── Authorization / Cooling-Off Notice ───────────────────────────
            if (state.appMode == AppMode.ADULT) {
                InfoGlassCard(
                    title = if (state.isFirstBatch) "Initial Channel Setup (Adult Mode)" else "2-Hour Impulse Activation Wait",
                    body = if (state.isFirstBatch) {
                        "All channels in this initial setup batch will become active immediately without any password."
                    } else {
                        "No password needed. To prevent impulse binging, these channels will activate after a 2-hour wait. You can cancel any addition during this time."
                    },
                )
            } else {
                InfoGlassCard(
                    title = if (!state.hasPassword) "Parent Master Password Setup" else "Parent Authorization Required",
                    body = if (!state.hasPassword) {
                        "Set a Parent Master Password to authorize channel additions and lock parental controls."
                    } else {
                        "Enter your Parent Master Password to authorize this channel batch."
                    },
                )

                PasswordGlassField(
                    value = state.passwordInput,
                    onValueChange = viewModel::onPasswordInputChange,
                    placeholder = "Parent Master Password",
                )

                if (!state.hasPassword) {
                    PasswordGlassField(
                        value = state.confirmPasswordInput,
                        onValueChange = viewModel::onConfirmPasswordInputChange,
                        placeholder = "Confirm Password",
                    )
                }
            }

            if (state.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.destructive.copy(alpha = 0.14f))
                        .hairlineBorder(RoundedCornerShape(12.dp), colors.destructive.copy(alpha = 0.4f))
                        .padding(14.dp),
                ) {
                    Text(
                        text = state.errorMessage ?: "",
                        color = colors.destructive,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            val buttonText = when {
                state.appMode == AppMode.ADULT && state.isFirstBatch ->
                    "Confirm & Add Channels ${if (state.stagedChannels.isNotEmpty()) "(${state.stagedChannels.size})" else ""}"
                state.appMode == AppMode.ADULT ->
                    "Start 2-Hour Activation ${if (state.stagedChannels.isNotEmpty()) "(${state.stagedChannels.size})" else ""}"
                state.isFirstBatch && !state.hasPassword ->
                    "Set Password & Add ${if (state.stagedChannels.isNotEmpty()) "(${state.stagedChannels.size})" else ""}"
                else ->
                    "Authorize & Add Batch ${if (state.stagedChannels.isNotEmpty()) "(${state.stagedChannels.size})" else ""}"
            }

            LiquidGlassPrimaryPillButton(
                text = if (state.isLoading) "Saving..." else buttonText,
                height = 50.dp,
                enabled = !state.isLoading && state.stagedChannels.isNotEmpty(),
                onClick = viewModel::confirmBatch,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SegmentedGlassTab(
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
            .background(if (selected) colors.accent else androidx.compose.ui.graphics.Color.Transparent)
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
                    fontSize = 12.sp,
                ),
                color = if (selected) colors.onAccent else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InfoGlassCard(title: String, body: String) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(16.dp), blurRadius = 16.dp, elevation = 0.dp)
            .padding(16.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun PasswordGlassField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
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
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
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

@Composable
private fun SearchResultCard(
    channel: ResolvedChannel,
    isStaged: Boolean,
    onAdd: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(16.dp), blurRadius = 16.dp, elevation = 0.dp)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (channel.thumbnailUrl != null) {
            AsyncImage(
                model = channel.thumbnailUrl,
                contentDescription = channel.name,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .hairlineBorder(CircleShape, colors.hairline),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = colors.textMuted)
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!channel.description.isNullOrBlank()) {
                Text(
                    text = channel.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (isStaged) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Added",
                    tint = colors.onAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            LiquidGlassSecondaryPillButton(
                text = "Add",
                height = 34.dp,
                onClick = onAdd,
            )
        }
    }
}
