package com.selecttube.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.repository.CategoryRepository
import com.selecttube.app.data.repository.ChannelRepository
import com.selecttube.app.domain.Channel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoryManagerUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val channels: List<Channel> = emptyList(),
    val categorisationEnabled: Boolean = false,
)

@HiltViewModel
class CategoryManagerViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    channelRepository: ChannelRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CategoryManagerUiState())
    val uiState: StateFlow<CategoryManagerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                categoryRepository.categories,
                channelRepository.channels,
                categoryRepository.categorisationEnabled,
            ) { categories, channels, enabled ->
                CategoryManagerUiState(categories, channels, enabled)
            }.collect { _uiState.value = it }
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { categoryRepository.setCategorisationEnabled(enabled) }
    }

    fun createCategory(name: String, parentId: String? = null) {
        viewModelScope.launch { categoryRepository.createCategory(name, parentId) }
    }

    fun renameCategory(id: String, name: String) {
        viewModelScope.launch { categoryRepository.renameCategory(id, name) }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch { categoryRepository.deleteCategory(id) }
    }

    fun assignChannels(categoryId: String, selectedChannelIds: Set<String>) {
        viewModelScope.launch {
            val currentlyAssigned = _uiState.value.channels
                .filter { it.categoryId == categoryId }
                .map { it.channelId }
                .toSet()
            categoryRepository.assignChannels(selectedChannelIds.toList(), categoryId)
            categoryRepository.assignChannels((currentlyAssigned - selectedChannelIds).toList(), null)
        }
    }
}
