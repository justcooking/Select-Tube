package com.selecttube.app.ui.takeout

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.selecttube.app.config.ChannelConfig
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.db.ChannelEntity
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.repository.CategoryRepository
import com.selecttube.app.data.repository.ChannelRepository
import com.selecttube.app.data.youtube.ChannelHydrator
import com.selecttube.app.domain.takeout.ImportSource
import com.selecttube.app.domain.takeout.ParsedImportChannel
import com.selecttube.app.domain.takeout.SubscriptionImportException
import com.selecttube.app.domain.takeout.SubscriptionImportParser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import javax.inject.Inject

enum class TakeoutImportStep {
    GUIDE,
    TRIAGE,
    DONE,
}

data class TakeoutImportUiState(
    val step: TakeoutImportStep = TakeoutImportStep.GUIDE,
    val isParsing: Boolean = false,
    val isImporting: Boolean = false,
    val importProcessedCount: Int = 0,
    val importTotalCount: Int = 0,
    val currentImportingChannelName: String? = null,
    val source: ImportSource? = null,
    val channels: List<ParsedImportChannel> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val hideAlreadySubscribed: Boolean = true,
    val skippedRows: Int = 0,
    val importedCount: Int = 0,
    val categories: List<CategoryEntity> = emptyList(),
    val categorisationEnabled: Boolean = false,
    val selectedCategoryId: String? = null,
    val applyCoolingOff: Boolean = false,
    val appMode: AppMode = AppMode.ADULT,
    val errorMessage: String? = null,
) {
    val importProgress: Float
        get() = if (importTotalCount > 0) {
            (importProcessedCount.toFloat() / importTotalCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val newChannelsCount: Int
        get() = channels.count { !it.alreadySubscribed }

    val alreadySubscribedCount: Int
        get() = channels.count { it.alreadySubscribed }

    val visibleChannels: List<ParsedImportChannel>
        get() {
            val query = searchQuery.trim()
            return channels.filter { channel ->
                val matchesSubscribed = !hideAlreadySubscribed || !channel.alreadySubscribed
                val matchesQuery = query.isEmpty() ||
                    channel.name.contains(query, ignoreCase = true) ||
                    channel.channelId.contains(query, ignoreCase = true)
                matchesSubscribed && matchesQuery
            }
        }
}

@HiltViewModel
class TakeoutImportViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val channelRepository: ChannelRepository,
    private val categoryRepository: CategoryRepository,
    private val channelHydrator: ChannelHydrator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TakeoutImportUiState())
    val uiState: StateFlow<TakeoutImportUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                categoryRepository.categories,
                categoryRepository.categorisationEnabled,
                channelRepository.appMode,
            ) { categories, enabled, mode ->
                Triple(categories, enabled, mode)
            }.collect { (categories, enabled, mode) ->
                _uiState.update {
                    it.copy(
                        categories = categories,
                        categorisationEnabled = enabled,
                        appMode = mode,
                    )
                }
            }
        }
    }

    fun parseFile(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isParsing = true, errorMessage = null) }
            try {
                val existingIds = channelRepository.channels.first().map { it.channelId }.toSet()
                val result = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        SubscriptionImportParser.parse(stream, existingIds)
                    } ?: throw SubscriptionImportException("Could not open the selected file.")
                }

                val preselected = result.channels
                    .asSequence()
                    .filter { !it.alreadySubscribed }
                    .map { it.channelId }
                    .toSet()

                val allAlreadyAdded = preselected.isEmpty()
                _uiState.update {
                    it.copy(
                        step = TakeoutImportStep.TRIAGE,
                        isParsing = false,
                        source = result.source,
                        channels = result.channels,
                        selectedIds = preselected,
                        searchQuery = "",
                        hideAlreadySubscribed = !allAlreadyAdded,
                        skippedRows = result.skippedRows,
                        errorMessage = null,
                    )
                }
            } catch (e: SubscriptionImportException) {
                _uiState.update { it.copy(isParsing = false, errorMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isParsing = false,
                        errorMessage = "Could not read that file. Pick the Google Takeout .zip, subscriptions.csv, or NewPipe .json export.",
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleHideAlreadySubscribed() {
        _uiState.update { it.copy(hideAlreadySubscribed = !it.hideAlreadySubscribed) }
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
            val toAdd = state.visibleChannels
                .asSequence()
                .filter { !it.alreadySubscribed }
                .map { it.channelId }
                .toSet()
            state.copy(selectedIds = state.selectedIds + toAdd)
        }
    }

    fun clearVisibleSelection() {
        _uiState.update { state ->
            val toRemove = state.visibleChannels.map { it.channelId }.toSet()
            state.copy(selectedIds = state.selectedIds - toRemove)
        }
    }

    fun onCategorySelected(categoryId: String?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onToggleCoolingOff(apply: Boolean) {
        _uiState.update { it.copy(applyCoolingOff = apply) }
    }

    fun importSelected() {
        val state = _uiState.value
        val toImport = state.channels.filter { !it.alreadySubscribed && it.channelId in state.selectedIds }
        if (toImport.isEmpty() || state.isImporting) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isImporting = true,
                    importProcessedCount = 0,
                    importTotalCount = toImport.size,
                    currentImportingChannelName = toImport.first().name,
                    errorMessage = null,
                )
            }
            try {
                val now = System.currentTimeMillis()
                val activationTimestamp = if (state.applyCoolingOff && state.appMode == AppMode.ADULT) {
                    now + ChannelConfig.ACTIVATION_DELAY_MS
                } else {
                    null
                }
                val categoryId = if (state.categorisationEnabled && state.appMode == AppMode.ADULT) {
                    state.selectedCategoryId
                } else {
                    null
                }

                val batches = toImport.chunked(IMPORT_BATCH_SIZE)
                var processed = 0

                for (batch in batches) {
                    val batchEntities = batch.mapIndexed { offset, ch ->
                        val globalIndex = processed + offset
                        ChannelEntity(
                            channelId = ch.channelId,
                            name = ch.name,
                            thumbnailUrl = null,
                            activationTimestamp = activationTimestamp,
                            addedAt = now - globalIndex,
                            categoryId = categoryId,
                        )
                    }

                    _uiState.update {
                        it.copy(currentImportingChannelName = batch.first().name)
                    }

                    withContext(Dispatchers.IO) {
                        channelRepository.importChannels(batchEntities)
                    }

                    processed += batchEntities.size
                    _uiState.update {
                        it.copy(
                            importProcessedCount = processed,
                            currentImportingChannelName = batch.last().name,
                        )
                    }

                    if (processed < toImport.size) {
                        yield()
                        delay(BATCH_PACE_DELAY_MS)
                    }
                }

                if (!channelRepository.isFirstSetupConsumed()) {
                    channelRepository.setFirstSetupConsumed(true)
                }
                channelHydrator.kickoff()

                _uiState.update {
                    it.copy(
                        step = TakeoutImportStep.DONE,
                        isImporting = false,
                        importProcessedCount = toImport.size,
                        currentImportingChannelName = null,
                        importedCount = toImport.size,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        currentImportingChannelName = null,
                        errorMessage = "Failed to import channels: ${e.message ?: "unknown error"}",
                    )
                }
            }
        }
    }

    fun reset() {
        _uiState.update {
            it.copy(
                step = TakeoutImportStep.GUIDE,
                isParsing = false,
                isImporting = false,
                importProcessedCount = 0,
                importTotalCount = 0,
                currentImportingChannelName = null,
                source = null,
                channels = emptyList(),
                selectedIds = emptySet(),
                searchQuery = "",
                hideAlreadySubscribed = true,
                skippedRows = 0,
                importedCount = 0,
                selectedCategoryId = null,
                applyCoolingOff = false,
                errorMessage = null,
            )
        }
    }

    companion object {
        internal const val IMPORT_BATCH_SIZE = 5
        internal const val BATCH_PACE_DELAY_MS = 90L
    }
}
