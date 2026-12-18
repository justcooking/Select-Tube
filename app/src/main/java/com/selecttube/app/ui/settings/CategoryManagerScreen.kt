package com.selecttube.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.domain.Channel
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder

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
                title = { Text("Manage Categories") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface0,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CategoryManagerToggle(
                enabled = state.categorisationEnabled,
                onChange = viewModel::setEnabled,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("CATEGORIES", color = colors.textMuted, style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = {
                    categoryToAddUnder = null
                    categoryName = ""
                    showAddDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add category")
                }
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
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                categoryToAddUnder = null
            },
            title = { Text(if (categoryToAddUnder == null) "New Category" else "New Subcategory") },
            text = {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = categoryName.isNotBlank(),
                    onClick = {
                        viewModel.createCategory(categoryName, categoryToAddUnder)
                        showAddDialog = false
                        categoryToAddUnder = null
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    categoryToAddUnder = null
                }) { Text("Cancel") }
            },
        )
    }

    categoryToRename?.let { category ->
        AlertDialog(
            onDismissRequest = { categoryToRename = null },
            title = { Text("Rename category") },
            text = {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = categoryName.isNotBlank(),
                    onClick = {
                        viewModel.renameCategory(category.id, categoryName)
                        categoryToRename = null
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { categoryToRename = null }) { Text("Cancel") } },
        )
    }

    categoryToDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete ${category.name}?") },
            text = { Text("Channels assigned to this category will become uncategorised.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCategory(category.id)
                        categoryToDelete = null
                    },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") } },
        )
    }

    categoryToAssign?.let { category ->
        AlertDialog(
            onDismissRequest = { categoryToAssign = null },
            title = { Text("Assign channels · ${category.name}") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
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
                                } else selectedChannelIds + channel.channelId
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.assignChannels(category.id, selectedChannelIds)
                        categoryToAssign = null
                    },
                ) { Text("Save assignments") }
            },
            dismissButton = { TextButton(onClick = { categoryToAssign = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CategoryManagerToggle(enabled: Boolean, onChange: (Boolean) -> Unit) {
    val colors = SelectTubeTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .hairlineBorder(androidx.compose.foundation.shape.RoundedCornerShape(SelectTubeRadius.Thumbnail), colors.hairline)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(SelectTubeRadius.Thumbnail))
            .clickable { onChange(!enabled) },
        color = colors.surface1,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Channel Categorisation", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                Text("Use categories to filter your feed", color = colors.textMuted, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = enabled, onCheckedChange = onChange)
        }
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 18.dp else 0.dp)
            .hairlineBorder(androidx.compose.foundation.shape.RoundedCornerShape(SelectTubeRadius.Thumbnail), colors.hairline),
        color = colors.surface1,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(category.name, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                Text("$channelCount channels", color = colors.textMuted, style = MaterialTheme.typography.bodySmall)
            }
            if (onAddChild != null) {
                IconButton(onClick = onAddChild) {
                    Icon(Icons.Default.Add, contentDescription = "Add subcategory", tint = colors.textSecondary)
                }
            }
            IconButton(onClick = onAssign) {
                Icon(Icons.Default.Group, contentDescription = "Assign channels", tint = colors.textSecondary)
            }
            IconButton(onClick = onRename) {
                Icon(Icons.Default.Edit, contentDescription = "Rename", tint = colors.textSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colors.textSecondary)
            }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onClick() })
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(channel.name, style = MaterialTheme.typography.bodyMedium)
            if (currentCategoryName != null) {
                Text(
                    if (checked) "Currently in $currentCategoryName · will move on save"
                    else "Currently in $currentCategoryName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
