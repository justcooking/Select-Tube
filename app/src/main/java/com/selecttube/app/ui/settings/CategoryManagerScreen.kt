package com.selecttube.app.ui.settings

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.domain.Channel
import com.selecttube.app.ui.common.LiquidGlassDestructivePillButton
import com.selecttube.app.ui.common.LiquidGlassDialog
import com.selecttube.app.ui.common.LiquidGlassIconButton
import com.selecttube.app.ui.common.LiquidGlassPrimaryPillButton
import com.selecttube.app.ui.common.LiquidGlassSecondaryPillButton
import com.selecttube.app.ui.common.LiquidGlassTextField
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import com.selecttube.app.ui.theme.liquidGlassShell
import com.selecttube.app.ui.theme.tactileClickable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerScreen(
    onNavigateBack: () -> Unit,
    viewModel: CategoryManagerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var categoryToAddUnder by remember { mutableStateOf<String?>(null) }
    var categoryToRename by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }
    var categoryToAssign by remember { mutableStateOf<CategoryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var categoryName by remember { mutableStateOf("") }
    var selectedChannelIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val colors = SelectTubeTheme.colors

    Scaffold(
        containerColor = colors.surface0,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Manage Categories",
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
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CategoryManagerToggle(
                enabled = state.categorisationEnabled,
                onChange = viewModel::setEnabled,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "CATEGORIES",
                    color = colors.textMuted,
                    style = SelectTubeTextStyles.SectionHeader,
                )
                LiquidGlassSecondaryPillButton(
                    text = "Add category",
                    icon = Icons.Default.Add,
                    height = 34.dp,
                    onClick = {
                        categoryToAddUnder = null
                        categoryName = ""
                        showAddDialog = true
                    },
                )
            }

            state.categories.filter { it.parentId == null }.forEach { category ->
                CategoryManagerRow(
                    category = category,
                    channelCount = state.channels.count { channel ->
                        channel.categoryId == category.id ||
                            state.categories.any { it.parentId == category.id && it.id == channel.categoryId }
                    },
                    onAssign = {
                        categoryToAssign = category
                        selectedChannelIds = state.channels
                            .filter { it.categoryId == category.id }
                            .map { it.channelId }
                            .toSet()
                    },
                    onRename = {
                        categoryToRename = category
                        categoryName = category.name
                    },
                    onDelete = { categoryToDelete = category },
                    onAddChild = {
                        categoryToAddUnder = category.id
                        categoryName = ""
                        showAddDialog = true
                    },
                )
                state.categories.filter { it.parentId == category.id }.forEach { child ->
                    CategoryManagerRow(
                        category = child,
                        channelCount = state.channels.count { it.categoryId == child.id },
                        indented = true,
                        onAssign = {
                            categoryToAssign = child
                            selectedChannelIds = state.channels
                                .filter { it.categoryId == child.id }
                                .map { it.channelId }
                                .toSet()
                        },
                        onRename = {
                            categoryToRename = child
                            categoryName = child.name
                        },
                        onDelete = { categoryToDelete = child },
                    )
                }
            }

            if (state.categories.isEmpty()) {
                Text(
                    "Create a category to start organising your channels.",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }

    if (showAddDialog) {
        LiquidGlassDialog(
            onDismissRequest = {
                showAddDialog = false
                categoryToAddUnder = null
            },
            icon = Icons.Default.Add,
            title = if (categoryToAddUnder == null) "New Category" else "New Subcategory",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = {
                            showAddDialog = false
                            categoryToAddUnder = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = "Create",
                        height = 42.dp,
                        enabled = categoryName.isNotBlank(),
                        onClick = {
                            viewModel.createCategory(categoryName, categoryToAddUnder)
                            showAddDialog = false
                            categoryToAddUnder = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            LiquidGlassTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                placeholder = "Category name",
                imeAction = ImeAction.Done,
                onImeAction = {
                    if (categoryName.isNotBlank()) {
                        viewModel.createCategory(categoryName, categoryToAddUnder)
                        showAddDialog = false
                        categoryToAddUnder = null
                    }
                },
            )
        }
    }

    categoryToRename?.let { category ->
        LiquidGlassDialog(
            onDismissRequest = { categoryToRename = null },
            icon = Icons.Default.Edit,
            title = "Rename category",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { categoryToRename = null },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = "Save",
                        height = 42.dp,
                        enabled = categoryName.isNotBlank(),
                        onClick = {
                            viewModel.renameCategory(category.id, categoryName)
                            categoryToRename = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            LiquidGlassTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                placeholder = "Category name",
                imeAction = ImeAction.Done,
                onImeAction = {
                    if (categoryName.isNotBlank()) {
                        viewModel.renameCategory(category.id, categoryName)
                        categoryToRename = null
                    }
                },
            )
        }
    }

    categoryToDelete?.let { category ->
        LiquidGlassDialog(
            onDismissRequest = { categoryToDelete = null },
            icon = Icons.Default.Delete,
            iconTint = colors.destructive,
            title = "Delete ${category.name}?",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { categoryToDelete = null },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassDestructivePillButton(
                        text = "Delete",
                        height = 42.dp,
                        onClick = {
                            viewModel.deleteCategory(category.id)
                            categoryToDelete = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Text(
                "Channels assigned to this category will become uncategorised.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }

    categoryToAssign?.let { category ->
        LiquidGlassDialog(
            onDismissRequest = { categoryToAssign = null },
            icon = Icons.Default.Group,
            title = "Assign · ${category.name}",
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassSecondaryPillButton(
                        text = "Cancel",
                        height = 42.dp,
                        onClick = { categoryToAssign = null },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassPrimaryPillButton(
                        text = "Save",
                        height = 42.dp,
                        onClick = {
                            viewModel.assignChannels(category.id, selectedChannelIds)
                            categoryToAssign = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                state.channels.forEach { channel ->
                    ChannelAssignmentRow(
                        channel = channel,
                        checked = channel.channelId in selectedChannelIds,
                        currentCategoryName = state.categories
                            .firstOrNull { it.id == channel.categoryId && it.id != category.id }
                            ?.name,
                        onClick = {
                            selectedChannelIds = if (channel.channelId in selectedChannelIds) {
                                selectedChannelIds - channel.channelId
                            } else {
                                selectedChannelIds + channel.channelId
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryManagerToggle(enabled: Boolean, onChange: (Boolean) -> Unit) {
    val colors = SelectTubeTheme.colors
    val shape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassShell(shape, blurRadius = 16.dp, elevation = 0.dp)
            .tactileClickable(pressedScale = 0.98f) { onChange(!enabled) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Channel Categorisation", color = colors.textPrimary, fontWeight = FontWeight.Medium)
            Text(
                "Use categories to filter your feed",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.surface0,
                uncheckedBorderColor = colors.hairlineStrong,
            ),
        )
    }
}

@Composable
private fun CategoryManagerRow(
    category: CategoryEntity,
    channelCount: Int,
    onAssign: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    indented: Boolean = false,
    onAddChild: (() -> Unit)? = null,
) {
    val colors = SelectTubeTheme.colors
    val shape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 18.dp else 0.dp)
            .liquidGlassShell(shape, blurRadius = 16.dp, elevation = 0.dp)
            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(category.name, color = colors.textPrimary, fontWeight = FontWeight.Medium)
            Text(
                "$channelCount channels",
                color = colors.textMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (onAddChild != null) {
            IconButton(onClick = onAddChild) {
                Icon(Icons.Default.Add, contentDescription = "Add subcategory", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onAssign) {
            Icon(Icons.Default.Group, contentDescription = "Assign channels", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.destructive, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ChannelAssignmentRow(
    channel: Channel,
    checked: Boolean,
    currentCategoryName: String?,
    onClick: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) colors.accent else colors.surface2)
                .hairlineBorder(CircleShape, if (checked) colors.accent else colors.hairlineStrong),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(channel.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            if (currentCategoryName != null) {
                Text(
                    if (checked) "Currently in $currentCategoryName · will move on save"
                    else "Currently in $currentCategoryName",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}
