package com.selecttube.app.ui.takeout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.selecttube.app.config.ChannelConfig
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.db.ChannelEntity
import com.selecttube.app.data.repository.CategoryRepository
import com.selecttube.app.data.repository.ChannelRepository
import com.selecttube.app.data.youtube.ChannelHydrator
import com.selecttube.app.domain.takeout.ImportSource
import com.selecttube.app.domain.takeout.ParsedImportChannel
import com.selecttube.app.domain.takeout.SubscriptionImportException
import com.selecttube.app.domain.takeout.SubscriptionImportParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import javax.inject.Inject

enum class TakeoutImportStep {
    GUIDE,
    TRIAGE,
    DONE,
}

data class TakeoutImportUiState(
    val step: TakeoutImportStep = TakeoutImportStep.GUIDE,
    val source: ImportSource? = null,
    val channels: List<ParsedImportChannel> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val hideAlreadyAdded: Boolean = true,
    val skippedRows: Int = 0,
    val categories: List<CategoryEntity> = emptyList(),
    val categorisationEnabled: Boolean = false,
    val selectedCategoryId: String? = null,
    val applyCoolingOff: Boolean = false,
    val isFirstBatch: Boolean = true,
    val isParsing: Boolean = false,
    val isImporting: Boolean = false,
    val importedCount: Int = 0,
    val errorMessage: String? = null,
) {
    val visibleChannels: List<ParsedImportChannel>
        get() {
            val query = searchQuery.trim().lowercase()
            return channels.filter { ch ->
                (!hideAlreadyAdded || !ch.alreadySubscribed) &&
                    (query.isEmpty() || ch.name.lowercase().contains(query))
            }
        }

    val selectableCount: Int
        get() = channels.count { !it.alreadySubscribed }
}

@HiltViewModel
class TakeoutImportViewModel @Inject constructor(
    private val channelRepository: ChannelRepository,
    private val categoryRepository: CategoryRepository,
    private val channelHydrator: ChannelHydrator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TakeoutImportUiState())
    val uiState: StateFlow<TakeoutImportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val isFirstBatch = !channelRepository.isFirstSetupConsumed()
            _uiState.update { it.copy(isFirstBatch = isFirstBatch) }
        }
        viewModelScope.launch {
            combine(
                categoryRepository.categories,
                categoryRepository.categorisationEnabled,
            ) { categories, enabled -> categories to enabled }
                .collect { (categories, enabled) ->
                    _uiState.update { state ->
                        val validCategoryId = state.selectedCategoryId?.takeIf { id ->
                            categories.any { it.id == id }
                        }
                        state.copy(
                            categories = categories,
                            categorisationEnabled = enabled,
                            selectedCategoryId = validCategoryId,
                        )
                    }
                }
        }
    }

    fun parseFile(openStream: () -> InputStream?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isParsing = true, errorMessage = null) }
            try {
                val existingIds = channelRepository.getAllChannelIds()
                val parsed = withContext(Dispatchers.IO) {
                    val stream = openStream()
                        ?: throw SubscriptionImportException("Could not read the selected file.")
                    stream.use { SubscriptionImportParser.parse(it, existingIds) }
                }

                val defaultSelected = parsed.channels
                    .filter { !it.alreadySubscribed }
                    .map { it.channelId }
                    .toSet()

                _uiState.update {
                    it.copy(
                        step = TakeoutImportStep.TRIAGE,
                        source = parsed.source,
                        channels = parsed.channels,
                        selectedIds = defaultSelected,
                        searchQuery = "",
                        skippedRows = parsed.skippedRows,
                        isParsing = false,
                        errorMessage = null,
                    )
                }
            } catch (e: SubscriptionImportException) {
                _uiState.update {
                    it.copy(isParsing = false, errorMessage = e.message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isParsing = false,
                        errorMessage = "Could not parse this file. Pick the Google Takeout .zip, subscriptions.csv, or NewPipe .json.",
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleChannel(channelId: String) {
        _uiState.update { state ->
            val target = state.channels.firstOrNull { it.channelId == channelId } ?: return@update state
            if (target.alreadySubscribed) return@update state
            val updated = if (channelId in state.selectedIds) {
                state.selectedIds - channelId
            } else {
                state.selectedIds + channelId
            }
            state.copy(selectedIds = updated)
        }
    }

    fun selectAllVisible() {
        _uiState.update { state ->
            val visibleNewIds = state.visibleChannels
                .filter { !it.alreadySubscribed }
                .map { it.channelId }
            state.copy(selectedIds = state.selectedIds + visibleNewIds)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet()) }
    }

    fun toggleHideAlreadyAdded() {
        _uiState.update { it.copy(hideAlreadyAdded = !it.hideAlreadyAdded) }
    }

    fun onCategorySelected(categoryId: String?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onCoolingOffToggle(enabled: Boolean) {
        _uiState.update { it.copy(applyCoolingOff = enabled) }
    }

    fun backToGuide() {
        _uiState.update {
            it.copy(
                step = TakeoutImportStep.GUIDE,
                errorMessage = null,
            )
        }
    }

    fun confirmImport() {
        val state = _uiState.value
        val toImport = state.channels.filter {
            !it.alreadySubscribed && it.channelId in state.selectedIds
        }
        if (toImport.isEmpty() || state.isImporting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            try {
                val now = System.currentTimeMillis()
                val activationTimestamp = if (state.applyCoolingOff && !state.isFirstBatch) {
                    now + ChannelConfig.ACTIVATION_DELAY_MS
                } else {
                    null
                }

                val entities = toImport.mapIndexed { idx, channel ->
                    ChannelEntity(
                        channelId = channel.channelId,
                        name = channel.name,
                        thumbnailUrl = null,
                        activationTimestamp = activationTimestamp,
                        addedAt = now - idx,
                        categoryId = if (state.categorisationEnabled) state.selectedCategoryId else null,
                    )
                }

                val rowIds = channelRepository.addChannelsIgnoreConflicts(entities)
                val actuallyInserted = rowIds.count { it != -1L }

                if (!channelRepository.isFirstSetupConsumed() && actuallyInserted > 0) {
                    channelRepository.setFirstSetupConsumed(true)
                }

                channelHydrator.scheduleBackgroundSweep()

                _uiState.update {
                    it.copy(
                        step = TakeoutImportStep.DONE,
                        isImporting = false,
                        importedCount = actuallyInserted,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "Failed to save imported channels. Please try again.",
                    )
                }
            }
        }
    }

    fun reset() {
        _uiState.update { state ->
            TakeoutImportUiState(
                categories = state.categories,
                categorisationEnabled = state.categorisationEnabled,
                isFirstBatch = state.isFirstBatch,
            )
        }
    }
}
