package com.selecttube.app.ui.takeout

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.domain.takeout.ParsedImportChannel
import com.selecttube.app.ui.common.LiquidGlassEmptyMedallion
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.LiquidGlassTextField
import com.selecttube.app.ui.theme.SelectTubeSpacing
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable

private const val GOOGLE_TAKEOUT_YOUTUBE_URL = "https://takeout.google.com/takeout/custom/youtube"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakeoutImportSheet(
    onDismiss: () -> Unit,
    onImportComplete: () -> Unit = onDismiss,
    viewModel: TakeoutImportViewModel = hiltViewModel(),
) {
    val colors = SelectTubeTheme.colors
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.parseFile(uri)
        }
    }

    val openFilePicker = {
        filePicker.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "text/csv",
                "text/comma-separated-values",
                "application/json",
                "*/*",
            ),
        )
    }

    Dialog(
        onDismissRequest = {
            if (!state.isImporting) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Scaffold(
            containerColor = colors.surface0,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (state.step) {
                                TakeoutImportStep.GUIDE -> "Import from YouTube"
                                TakeoutImportStep.TRIAGE -> "Select Channels"
                                TakeoutImportStep.DONE -> "Import Complete"
                            },
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    },
                    navigationIcon = {
                        LiquidGlassIconButton(
                            icon = if (state.step == TakeoutImportStep.TRIAGE) {
                                Icons.AutoMirrored.Filled.ArrowBack
                            } else {
                                Icons.Default.Close
                            },
                            contentDescription = "Back",
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                if (state.step == TakeoutImportStep.TRIAGE && !state.isImporting) {
                                    viewModel.reset()
                                } else if (!state.isImporting) {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface0),
                )
            },
            bottomBar = {
                if (state.step == TakeoutImportStep.TRIAGE) {
                    TriageBottomBar(
                        state = state,
                        onSelectCategory = viewModel::onCategorySelected,
                        onToggleCoolingOff = viewModel::onToggleCoolingOff,
                        onImportClick = viewModel::importSelected,
                    )
                }
            },
        ) { innerPadding ->
            when (state.step) {
                TakeoutImportStep.GUIDE -> {
                    GuideStepContent(
                        isParsing = state.isParsing,
                        errorMessage = state.errorMessage,
                        onOpenTakeout = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_TAKEOUT_YOUTUBE_URL))
                            runCatching { context.startActivity(intent) }
                        },
                        onSelectFile = openFilePicker,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }

                TakeoutImportStep.TRIAGE -> {
                    TriageStepContent(
                        state = state,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onToggleHideAlreadySubscribed = viewModel::toggleHideAlreadySubscribed,
                        onSelectAllVisible = viewModel::selectAllVisible,
                        onClearVisible = viewModel::clearVisibleSelection,
                        onToggleChannel = viewModel::toggleChannel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }

                TakeoutImportStep.DONE -> {
                    DoneStepContent(
                        importedCount = state.importedCount,
                        onDone = onImportComplete,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )
                }
            }
        }

        if (state.isImporting) {
            ImportingChannelsModal(
                processedCount = state.importProcessedCount,
                totalCount = state.importTotalCount,
                progress = state.importProgress,
                currentChannelName = state.currentImportingChannelName,
            )
        }
    }
}

@Composable
private fun ImportingChannelsModal(
    processedCount: Int,
    totalCount: Int,
    progress: Float,
    currentChannelName: String?,
) {
    val colors = SelectTubeTheme.colors
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "takeoutImportProgress",
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .liquidGlassShell(RoundedCornerShape(22.dp), blurRadius = 24.dp, elevation = 12.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.2.dp,
                    color = colors.accent,
                    trackColor = colors.surface2,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Importing channels",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "$processedCount of $totalCount channels",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = colors.accent,
                trackColor = colors.surface2,
                strokeCap = StrokeCap.Round,
            )

            if (!currentChannelName.isNullOrBlank()) {
                Text(
                    text = currentChannelName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (totalCount >= 20) {
                Text(
                    text = "Larger lists take a moment so everything saves cleanly.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun GuideStepContent(
    isParsing: Boolean,
    errorMessage: String?,
    onOpenTakeout: () -> Unit,
    onSelectFile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Bring your existing YouTube subscriptions into Select Tube in under a minute — private, offline, and no Google sign-in required.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )

        GuideStepCard(
            stepNumber = "1",
            title = "Open YouTube Takeout",
            body = "Opens Google Takeout with only YouTube pre-selected in your browser.",
        ) {
            LiquidGlassSecondaryPillButton(
                text = "Open Google Takeout",
                icon = Icons.Default.OpenInNew,
                height = 42.dp,
                onClick = onOpenTakeout,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        GuideStepCard(
            stepNumber = "2",
            title = "Export Only Subscriptions (~30 sec)",
            body = null,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BulletStep("1.", "Tap \"All YouTube data included\" → Deselect all → check \"subscriptions\" only.")
                BulletStep("2.", "Tap \"Next step\" → \"Create export\".")
                BulletStep("3.", "Download the .zip file when Google finishes (usually 15–30 seconds).")
            }
        }

        GuideStepCard(
            stepNumber = "3",
            title = "Pick the Downloaded File",
            body = "No need to unzip — Select Tube reads the Takeout .zip directly. Also supports raw subscriptions.csv and NewPipe .json.",
        ) {
            LiquidGlassPrimaryPillButton(
                text = if (isParsing) "Reading file..." else "Select .zip or .csv File",
                icon = if (isParsing) null else Icons.Default.FolderOpen,
                height = 46.dp,
                enabled = !isParsing,
                onClick = onSelectFile,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.destructive.copy(alpha = 0.14f))
                    .hairlineBorder(RoundedCornerShape(12.dp), colors.destructive.copy(alpha = 0.4f))
                    .padding(14.dp),
            ) {
                Text(
                    text = errorMessage,
                    color = colors.destructive,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    stepNumber: String,
    title: String,
    body: String?,
    content: @Composable () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(18.dp), blurRadius = 18.dp, elevation = 0.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onAccent,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
        }

        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        content()
    }
}

@Composable
private fun BulletStep(prefix: String, text: String) {
    val colors = SelectTubeTheme.colors
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = prefix,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            modifier = Modifier.width(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TriageStepContent(
    state: TakeoutImportUiState,
    onSearchQueryChange: (String) -> Unit,
    onToggleHideAlreadySubscribed: () -> Unit,
    onSelectAllVisible: () -> Unit,
    onClearVisible: () -> Unit,
    onToggleChannel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val visible = state.visibleChannels
    val visibleSelectable = remember(visible) { visible.filter { !it.alreadySubscribed } }
    val allVisibleSelected = visibleSelectable.isNotEmpty() &&
        visibleSelectable.all { it.channelId in state.selectedIds }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Filter ${state.channels.size} channels...",
                leadingIcon = Icons.Default.Search,
                imeAction = ImeAction.Search,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${state.selectedIds.size} / ${state.newChannelsCount} SELECTED",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.alreadySubscribedCount > 0) {
                        TriagePill(
                            label = if (state.hideAlreadySubscribed) {
                                "Show added (${state.alreadySubscribedCount})"
                            } else {
                                "Hide added"
                            },
                            selected = !state.hideAlreadySubscribed,
                            onClick = onToggleHideAlreadySubscribed,
                        )
                    }
                    if (visibleSelectable.isNotEmpty()) {
                        TriagePill(
                            label = if (allVisibleSelected) "Clear" else "Select all",
                            selected = false,
                            onClick = if (allVisibleSelected) onClearVisible else onSelectAllVisible,
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = SelectTubeSpacing.HairlineWidth, color = colors.hairline)

        if (state.errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.destructive.copy(alpha = 0.14f))
                    .padding(12.dp),
            ) {
                Text(
                    text = state.errorMessage,
                    color = colors.destructive,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.newChannelsCount == 0 && state.hideAlreadySubscribed) {
                        "All channels in this file are already in Select Tube."
                    } else {
                        "No channels match \"${state.searchQuery}\"."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 6.dp),
            ) {
                items(visible, key = { it.channelId }) { channel ->
                    TriageChannelRow(
                        channel = channel,
                        selected = channel.channelId in state.selectedIds,
                        onToggle = { onToggleChannel(channel.channelId) },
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
private fun TriageChannelRow(
    channel: ParsedImportChannel,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    val monogram = channel.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (channel.alreadySubscribed) Modifier else Modifier.tactileClickable(pressedScale = 0.99f, onClick = onToggle),
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surface2)
                .hairlineBorder(CircleShape, colors.hairline),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (channel.alreadySubscribed) colors.textMuted else colors.textPrimary,
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (channel.alreadySubscribed) colors.textMuted else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = channel.channelId,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (channel.alreadySubscribed) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surface2)
                    .hairlineBorder(CircleShape, colors.hairline)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "ADDED",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .hairlineBorder(
                        shape = CircleShape,
                        color = if (selected) colors.accent else colors.hairlineStrong,
                        width = 1.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = colors.onAccent,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TriagePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = Modifier
            .height(28.dp)
            .then(
                if (selected) {
                    Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                } else {
                    Modifier.liquidGlassShell(CircleShape, blurRadius = 12.dp, elevation = 0.dp)
                },
            )
            .tactileClickable(pressedScale = 0.95f, onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = if (selected) colors.onAccent else colors.textSecondary,
        )
    }
}

@Composable
private fun TriageBottomBar(
    state: TakeoutImportUiState,
    onSelectCategory: (String?) -> Unit,
    onToggleCoolingOff: (Boolean) -> Unit,
    onImportClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), blurRadius = 22.dp, elevation = 8.dp)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.categorisationEnabled && state.appMode == AppMode.ADULT && state.categories.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CATEGORY",
                    style = SelectTubeTextStyles.SectionHeader,
                    color = colors.textMuted,
                )
                Box {
                    LiquidGlassSecondaryPillButton(
                        text = state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name
                            ?: "Uncategorised",
                        height = 32.dp,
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
                                onSelectCategory(null)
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
                                    onSelectCategory(category.id)
                                    categoryMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        if (state.appMode == AppMode.ADULT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Apply 2-hour cooling-off wait",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Off by default for existing subscriptions",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                Switch(
                    checked = state.applyCoolingOff,
                    onCheckedChange = onToggleCoolingOff,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surface2,
                    ),
                )
            }
        }

        val count = state.selectedIds.size
        LiquidGlassPrimaryPillButton(
            text = when {
                state.isImporting -> "Importing..."
                count == 0 -> "Select Channels to Import"
                count == 1 -> "Import 1 Channel"
                else -> "Import $count Channels"
            },
            height = 48.dp,
            enabled = count > 0 && !state.isImporting,
            onClick = onImportClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DoneStepContent(
    importedCount: Int,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = modifier.padding(24.dp),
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
                icon = Icons.Default.Check,
                size = 68.dp,
                iconSize = 28.dp,
                iconTint = colors.accent,
            )

            Text(
                text = "Imported $importedCount ${if (importedCount == 1) "channel" else "channels"}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "Your channels are ready. Avatars will fill in quietly in the background without tripping YouTube rate limits.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            LiquidGlassPrimaryPillButton(
                text = "Done",
                height = 46.dp,
                onClick = onDone,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
