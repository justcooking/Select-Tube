package com.selecttube.app.ui.takeout

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

private const val YOUTUBE_TAKEOUT_URL = "https://takeout.google.com/takeout/custom/youtube"

@Composable
fun TakeoutImportDialog(
    onDismiss: () -> Unit,
    onImportComplete: () -> Unit = onDismiss,
    viewModel: TakeoutImportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.parseFile { context.contentResolver.openInputStream(uri) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.reset()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val colors = SelectTubeTheme.colors
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface0)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // ── Top Bar ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiquidGlassIconButton(
                    icon = if (state.step == TakeoutImportStep.TRIAGE) {
                        Icons.AutoMirrored.Filled.ArrowBack
                    } else {
                        Icons.Default.Close
                    },
                    contentDescription = if (state.step == TakeoutImportStep.TRIAGE) "Back" else "Close",
                    size = 38.dp,
                    iconSize = 18.dp,
                    onClick = {
                        when (state.step) {
                            TakeoutImportStep.TRIAGE -> viewModel.backToGuide()
                            TakeoutImportStep.DONE -> onImportComplete()
                            TakeoutImportStep.GUIDE -> onDismiss()
                        }
                    },
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (state.step) {
                            TakeoutImportStep.GUIDE -> "Import from YouTube"
                            TakeoutImportStep.TRIAGE -> "Choose Channels"
                            TakeoutImportStep.DONE -> "Import Complete"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    if (state.step == TakeoutImportStep.TRIAGE) {
                        Text(
                            text = "${state.selectedIds.size} of ${state.selectableCount} new selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = SelectTubeSpacing.HairlineWidth,
                color = colors.hairline,
            )

            when (state.step) {
                TakeoutImportStep.GUIDE -> GuideStepContent(
                    isParsing = state.isParsing,
                    errorMessage = state.errorMessage,
                    onOpenTakeout = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(YOUTUBE_TAKEOUT_URL))
                        runCatching { context.startActivity(intent) }
                    },
                    onPickFile = {
                        filePicker.launch(
                            arrayOf(
                                "application/zip",
                                "text/csv",
                                "text/comma-separated-values",
                                "application/json",
                                "*/*",
                            )
                        )
                    },
                )

                TakeoutImportStep.TRIAGE -> TriageStepContent(
                    state = state,
                    onSearchChange = viewModel::onSearchQueryChange,
                    onToggleChannel = viewModel::toggleChannel,
                    onSelectAllVisible = viewModel::selectAllVisible,
                    onClearSelection = viewModel::clearSelection,
                    onToggleHideAdded = viewModel::toggleHideAlreadyAdded,
                    onCategorySelected = viewModel::onCategorySelected,
                    onCoolingOffToggle = viewModel::onCoolingOffToggle,
                    onConfirmImport = viewModel::confirmImport,
                )

                TakeoutImportStep.DONE -> DoneStepContent(
                    importedCount = state.importedCount,
                    onDone = onImportComplete,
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
    onPickFile: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Bring your YouTube subscriptions into Select Tube in under a minute — no Google login inside the app.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )

        // ── Step 1 ───────────────────────────────────────────────────────────
        StepCard(
            stepNumber = "1",
            title = "Open YouTube Takeout",
            body = "This link pre-selects only YouTube so you skip all other Google services.",
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            LiquidGlassSecondaryPillButton(
                text = "Open Google Takeout",
                icon = Icons.Default.OpenInNew,
                height = 42.dp,
                onClick = onOpenTakeout,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // ── Step 2 ───────────────────────────────────────────────────────────
        StepCard(
            stepNumber = "2",
            title = "Export only subscriptions (~30 sec)",
            body = "1. Tap \"All YouTube data included\" → Deselect all → check only subscriptions.\n" +
                "2. Tap Next step → Create export.\n" +
                "3. Download the .zip file when Google finishes.",
        )

        // ── Step 3 ───────────────────────────────────────────────────────────
        StepCard(
            stepNumber = "3",
            title = "Select the downloaded file",
            body = "No need to unzip — pick the Takeout .zip straight from Downloads. Raw subscriptions.csv and NewPipe .json files also work.",
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            LiquidGlassPrimaryPillButton(
                text = if (isParsing) "Reading file..." else "Select .zip, .csv, or .json",
                icon = if (isParsing) null else Icons.Default.UploadFile,
                height = 46.dp,
                enabled = !isParsing,
                onClick = onPickFile,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!errorMessage.isNullOrBlank()) {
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
private fun StepCard(
    stepNumber: String,
    title: String,
    body: String,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(RoundedCornerShape(18.dp), blurRadius = 18.dp, elevation = 0.dp)
            .padding(16.dp),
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
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
        action?.invoke()
    }
}

@Composable
private fun TriageStepContent(
    state: TakeoutImportUiState,
    onSearchChange: (String) -> Unit,
    onToggleChannel: (String) -> Unit,
    onSelectAllVisible: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleHideAdded: () -> Unit,
    onCategorySelected: (String?) -> Unit,
    onCoolingOffToggle: (Boolean) -> Unit,
    onConfirmImport: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    var categoryMenuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // ── Sticky Filter Header ─────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = "Filter ${state.channels.size} channels...",
                leadingIcon = Icons.Default.Search,
                imeAction = ImeAction.Search,
                onImeAction = {},
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactPill(
                    label = "Select All",
                    selected = false,
                    onClick = onSelectAllVisible,
                )
                CompactPill(
                    label = "Clear",
                    selected = false,
                    onClick = onClearSelection,
                )
                val alreadyAddedCount = state.channels.count { it.alreadySubscribed }
                if (alreadyAddedCount > 0) {
                    CompactPill(
                        label = if (state.hideAlreadyAdded) "Hiding $alreadyAddedCount added" else "Showing added",
                        selected = state.hideAlreadyAdded,
                        onClick = onToggleHideAdded,
                    )
                }
            }
        }

        HorizontalDivider(thickness = SelectTubeSpacing.HairlineWidth, color = colors.hairline)

        // ── Channel Checklist ────────────────────────────────────────────────
        val visible = state.visibleChannels
        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.selectableCount == 0) {
                        "Every channel in this export is already in Select Tube."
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
                modifier = Modifier.weight(1f),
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

        // ── Bottom Batch Options & Confirm Bar ───────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassShell(
                    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    blurRadius = 22.dp,
                    elevation = 8.dp,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.categorisationEnabled && state.categories.isNotEmpty()) {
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
                                    onCategorySelected(null)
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
                                        onCategorySelected(category.id)
                                        categoryMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (!state.isFirstBatch) {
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
                            text = "Off by default for existing YouTube subscriptions",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                    Switch(
                        checked = state.applyCoolingOff,
                        onCheckedChange = onCoolingOffToggle,
                    )
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(
                    text = state.errorMessage,
                    color = colors.destructive,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            val count = state.selectedIds.size
            LiquidGlassPrimaryPillButton(
                text = when {
                    state.isImporting -> "Importing..."
                    count == 1 -> "Import 1 Channel"
                    else -> "Import $count Channels"
                },
                icon = if (state.isImporting) null else Icons.Default.Download,
                height = 48.dp,
                enabled = !state.isImporting && count > 0,
                onClick = onConfirmImport,
                modifier = Modifier.fillMaxWidth(),
            )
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
    val initial = channel.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = 0.99f,
                onClick = { if (!channel.alreadySubscribed) onToggle() },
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
                text = initial,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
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
        }

        if (channel.alreadySubscribed) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surface2)
                    .hairlineBorder(CircleShape, colors.hairline)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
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
                    .size(22.dp)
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
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = Modifier
            .height(32.dp)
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
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onAccent else colors.textSecondary,
        )
    }
}

@Composable
private fun DoneStepContent(
    importedCount: Int,
    onDone: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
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
                icon = Icons.Default.Check,
                size = 64.dp,
                iconSize = 28.dp,
                iconTint = colors.accent,
            )
            Text(
                text = "Imported $importedCount channel${if (importedCount == 1) "" else "s"}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Your channels are ready in Select Tube. Channel avatars will load quietly in the background.",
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
