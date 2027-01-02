package com.selecttube.app.ui.feed

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.selecttube.app.data.db.CategoryEntity
import com.selecttube.app.data.db.LocalPlaylistWithCount
import com.selecttube.app.data.db.PlaylistDao
import com.selecttube.app.data.db.WatchHistoryEntity
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.repository.CategoryRepository
import com.selecttube.app.data.repository.ChannelRepository
import com.selecttube.app.data.repository.LocalPlaylistRepository
import com.selecttube.app.data.repository.VideoTitleOverrideRepository
import com.selecttube.app.data.repository.WatchHistoryRepository
import com.selecttube.app.data.update.AppReleaseInfo
import com.selecttube.app.data.update.AppUpdateManager
import com.selecttube.app.data.update.UpdateState
import com.selecttube.app.data.youtube.ChannelVideosPage
import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.data.youtube.YouTubeRepository
import com.selecttube.app.domain.Channel
import com.selecttube.app.ui.common.ErrorContext
import com.selecttube.app.ui.common.ErrorTranslator
import com.selecttube.app.ui.common.VideoActionTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabExtractor
import java.util.Collections
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class PlaylistItemUiState(
    val playlistId: String,
    val name: String,
    val thumbnailUrl: String?,
    val uploaderName: String?,
    val videoCount: Long,
    val isActive: Boolean,
    val remainingCountdown: String?,
)

data class FeedUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isFeedExhausted: Boolean = false,
    val videos: List<VideoFeedItem> = emptyList(),
    val playlists: List<PlaylistItemUiState> = emptyList(),
    val channelErrors: Map<String, String> = emptyMap(),
    val hasActiveChannels: Boolean = false,
    val activeChannels: List<Channel> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val categorisationEnabled: Boolean = false,
    val selectedCategoryId: String? = null,
    val visibleChannelIds: Set<String> = emptySet(),
    val appMode: AppMode = AppMode.ADULT,
)

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val channelRepository: ChannelRepository,
    private val categoryRepository: CategoryRepository,
    private val youTubeRepository: YouTubeRepository,
    private val appUpdateManager: AppUpdateManager,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistDao: PlaylistDao,
    private val videoTitleOverrideRepository: VideoTitleOverrideRepository,
) : ViewModel() {

    val localPlaylists: StateFlow<List<LocalPlaylistWithCount>> = localPlaylistRepository
        .observeAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val titleOverrides: StateFlow< Map<String, String> > = videoTitleOverrideRepository.overrides

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = watchHistoryRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }

    private val channelErrorsMap = Collections.synchronizedMap(mutableMapOf<String, String>())
    private data class ChannelPaginationState(
        val canonicalChannelId: String,
        val extractor: ChannelTabExtractor?,
        val nextPage: Page?,
        val exhausted: Boolean,
    )
    private val paginationByChannel = mutableMapOf<String, ChannelPaginationState>()
    private val batchPaginator = FeedBatchPaginator()

    @Volatile
    private var activeChannelsList: List<Channel> = emptyList()
    @Volatile
    private var lastActiveChannelIds: Set<String> = emptySet()
    private var loadMoreJob: Job? = null

    init {
        viewModelScope.launch {
            combine(channelRepository.channels, ticker) { channels, now ->
                channels.filter { it.activationTimestamp == null || now >= it.activationTimestamp }
            }
                .distinctUntilChanged()
                .collect { activeList ->
                    onActiveChannelsChanged(activeList)
                }
        }

        viewModelScope.launch {
            channelRepository.appMode.collect { mode ->
                _uiState.update { it.copy(appMode = mode) }
            }
        }

        viewModelScope.launch {
            combine(
                categoryRepository.categories,
                categoryRepository.categorisationEnabled,
                categoryRepository.selectedCategoryId,
            ) { categories, enabled, selectedId -> Triple(categories, enabled, selectedId) }
                .collect { (categories, enabled, selectedId) ->
                    val validSelection = selectedId == null ||
                        selectedId == CategoryRepository.UNCATEGORISED_CATEGORY_ID ||
                        categories.any { it.id == selectedId }
                    if (!validSelection) categoryRepository.setSelectedCategoryId(null)
                    val visibleIds = getVisibleChannelIds(
                        categories = categories,
                        enabled = enabled,
                        selectedCategoryId = if (validSelection) selectedId else null,
                    )
                    _uiState.update {
                        it.copy(
                            categories = categories,
                            categorisationEnabled = enabled,
                            selectedCategoryId = if (validSelection) selectedId else null,
                            visibleChannelIds = visibleIds,
                        )
                    }
                    resetFeedPoolIfChanged()
                }
        }

        viewModelScope.launch {
            combine(channelRepository.playlists, ticker) { playlists, now ->
                playlists.map { p ->
                    val isActive = p.activationTimestamp == null || now >= p.activationTimestamp
                    val msUntilActive = if (p.activationTimestamp == null) 0L else maxOf(0L, p.activationTimestamp - now)
                    val countdown = if (!isActive) {
                        val hours = TimeUnit.MILLISECONDS.toHours(msUntilActive)
                        val minutes = TimeUnit.MILLISECONDS.toMinutes(msUntilActive) % 60
                        val seconds = TimeUnit.MILLISECONDS.toSeconds(msUntilActive) % 60
                        when {
                            hours > 0 -> "Active in ${hours}h ${minutes}m"
                            minutes > 0 -> "Active in ${minutes}m ${seconds}s"
                            else -> "Active in ${seconds}s"
                        }
                    } else null

                    PlaylistItemUiState(
                        playlistId = p.playlistId,
                        name = p.name,
                        thumbnailUrl = p.thumbnailUrl,
                        uploaderName = p.uploaderName,
                        videoCount = p.videoCount,
                        isActive = isActive,
                        remainingCountdown = countdown,
                    )
                }
            }.collect { playlistItems ->
                _uiState.update { it.copy(playlists = playlistItems) }
            }
        }

        // Check for app updates silently in background on launch
        viewModelScope.launch {
            try {
                val result = appUpdateManager.checkForUpdate()
                result.getOrNull()?.let { release ->
                    _updateState.value = UpdateState.UpdateAvailable(release)
                }
            } catch (_: Exception) {
                // Background update check should never disrupt user experience
            }
        }
    }

    fun downloadUpdate(release: AppReleaseInfo) {
        viewModelScope.launch {
            appUpdateManager.downloadApk(release).collect { state ->
                _updateState.value = state
            }
        }
    }

    fun installUpdate(apkFile: java.io.File) {
        appUpdateManager.installApk(apkFile)
    }

    fun dismissUpdate() {
        _updateState.value = UpdateState.Idle
    }

    fun retryUpdate() {
        val current = _updateState.value
        if (current is UpdateState.Error) {
            viewModelScope.launch {
                val result = appUpdateManager.checkForUpdate()
                result.getOrNull()?.let { release ->
                    downloadUpdate(release)
                } ?: run {
                    _updateState.value = UpdateState.Idle
                }
            }
        }
    }

    private fun onActiveChannelsChanged(activeList: List<Channel>) {
        val newActiveIds = activeList.mapTo(mutableSetOf()) { it.channelId }
        val membershipChanged = newActiveIds != lastActiveChannelIds
        lastActiveChannelIds = newActiveIds
        activeChannelsList = activeList

        if (activeList.isEmpty()) {
            if (membershipChanged) {
                resetFeedPool(force = true)
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    videos = emptyList(),
                    channelErrors = emptyMap(),
                    hasActiveChannels = false,
                    activeChannels = emptyList(),
                    visibleChannelIds = emptySet(),
                    isLoadingMore = false,
                    isFeedExhausted = true,
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                hasActiveChannels = true,
                activeChannels = activeList,
                visibleChannelIds = getVisibleChannelIds(),
            )
        }
        // Only reset/reload the feed when the actual set of active channel IDs changes;
        // metadata-only updates (name/thumbnail from ChannelHydrator) must not trigger a reload.
        if (membershipChanged) {
            resetFeedPoolIfChanged()
        }
    }

    fun refresh() {
        refreshSavedPlaylistsMetadata()
        if (activeChannelsList.isEmpty()) {
            _uiState.update { it.copy(isRefreshing = false) }
            return
        }
        resetFeedPool(force = true, isPullToRefresh = true)
    }

    private fun refreshSavedPlaylistsMetadata() {
        val saved = _uiState.value.playlists
        if (saved.isEmpty()) return
        viewModelScope.launch {
            val semaphore = Semaphore(3)
            coroutineScope {
                saved.map { item ->
                    async {
                        semaphore.withPermit {
                            try {
                                val (resolved, videos) = youTubeRepository.fetchPlaylistVideos(item.playlistId)
                                val actualCount = maxOf(resolved.videoCount, videos.size.toLong())
                                playlistDao.updateMetadata(
                                    playlistId = item.playlistId,
                                    name = resolved.name,
                                    thumbnailUrl = resolved.thumbnailUrl,
                                    videoCount = actualCount,
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("FeedViewModel", "Failed to refresh playlist ${item.playlistId}: ${e.message}")
                            }
                        }
                    }
                }.awaitAll()
            }
        }
    }

    private fun resetFeedPoolIfChanged() {
        resetFeedPool(force = false)
    }

    private fun resetFeedPool(force: Boolean, isPullToRefresh: Boolean = false) {
        val visibleIds = getVisibleChannelIds()
        val visibleChannels = activeChannelsList.filter { it.channelId in visibleIds }
        val sessionKey = buildString {
            append(_uiState.value.categorisationEnabled)
            append('|')
            append(_uiState.value.selectedCategoryId.orEmpty())
            append('|')
            append(visibleChannels.map { it.channelId }.sorted().joinToString(","))
        }
        if (!force && sessionKey == batchPaginator.activeSessionKey()) return

        loadMoreJob?.cancel()
        batchPaginator.reset(sessionKey, visibleChannels.map { it.channelId })
        paginationByChannel.clear()
        channelErrorsMap.clear()
        _uiState.update {
            it.copy(
                videos = emptyList(),
                channelErrors = emptyMap(),
                visibleChannelIds = visibleIds,
                isLoading = visibleChannels.isNotEmpty(),
                isRefreshing = isPullToRefresh && visibleChannels.isNotEmpty(),
                isLoadingMore = false,
                isFeedExhausted = visibleChannels.isEmpty(),
            )
        }
        if (visibleChannels.isNotEmpty()) loadInitialFeed(visibleChannels, isPullToRefresh)
    }

    private fun loadInitialFeed(visibleChannels: List<Channel>, isPullToRefresh: Boolean) {
        val initialChannelIds = batchPaginator.nextChannels(INITIAL_FETCH_CHANNELS)
            .ifEmpty { visibleChannels.take(INITIAL_FETCH_CHANNELS).map { it.channelId } }
        _uiState.update {
            it.copy(
                isLoading = true,
                isLoadingMore = true,
                isRefreshing = isPullToRefresh,
            )
        }
        loadMoreJob = viewModelScope.launch {
            val pageResults = coroutineScope {
                val semaphore = Semaphore(INITIAL_FETCH_CONCURRENCY)
                initialChannelIds.map { channelId ->
                    async {
                        channelId to semaphore.withPermit {
                            try {
                                youTubeRepository.fetchInitialChannelVideosPage(channelId)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e("FeedViewModel", "Failed to load initial feed videos for $channelId", e)
                                ChannelVideosPage(
                                    items = emptyList(),
                                    canonicalChannelId = channelId,
                                    tabExtractor = null,
                                    nextPage = null,
                                    error = ErrorTranslator.translate(e, ErrorContext.CHANNEL).message,
                                )
                            }
                        }
                    }
                }.awaitAll()
            }

            val pageItems = recordPageResults(pageResults)
            val priorityLatest = batchPaginator.selectLatest(
                items = pageItems,
                limit = LATEST_PRIORITY_SIZE,
                maxPerChannel = MAX_LATEST_PER_CHANNEL,
            )
            batchPaginator.enqueuePriority(priorityLatest)
            val priorityIds = priorityLatest.mapTo(mutableSetOf()) { it.videoId }
            batchPaginator.append(pageItems.filterNot { it.videoId in priorityIds })
            val initialVideos = batchPaginator.takeVideos(FEED_BATCH_SIZE)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    isRefreshing = false,
                    videos = it.videos + initialVideos,
                    channelErrors = getErrorDisplayMap(),
                    isFeedExhausted = batchPaginator.isExhausted(),
                )
            }
        }
    }

    fun loadMoreFeed(isPullToRefresh: Boolean = false) {
        if (_uiState.value.isLoadingMore) return
        val buffered = batchPaginator.takeVideos(FEED_BATCH_SIZE)
        if (buffered.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    videos = it.videos + buffered,
                    isFeedExhausted = batchPaginator.isExhausted(),
                )
            }
            return
        }

        if (batchPaginator.isExhausted()) {
            _uiState.update { it.copy(isFeedExhausted = true) }
            return
        }

        val channelIds = batchPaginator.nextChannels(CHANNELS_PER_WAVE)
        if (channelIds.isEmpty()) return

        _uiState.update {
            it.copy(
                isLoading = it.videos.isEmpty(),
                isLoadingMore = true,
                isRefreshing = isPullToRefresh,
            )
        }
        loadMoreJob = viewModelScope.launch {
            val pageResults = coroutineScope {
                channelIds.map { channelId ->
                    async {
                        val existing = paginationByChannel[channelId]
                        val page = try {
                            when {
                                existing == null -> youTubeRepository.fetchInitialChannelVideosPage(channelId)
                                existing.exhausted -> null
                                existing.nextPage != null && existing.extractor != null ->
                                    youTubeRepository.fetchNextChannelVideosPage(
                                        tabExtractor = existing.extractor,
                                        page = existing.nextPage,
                                        canonicalChannelId = existing.canonicalChannelId,
                                    )
                                else -> null
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e("FeedViewModel", "Failed to load more feed videos for $channelId", e)
                            ChannelVideosPage(
                                items = emptyList(),
                                canonicalChannelId = existing?.canonicalChannelId ?: channelId,
                                tabExtractor = existing?.extractor,
                                nextPage = existing?.nextPage,
                                error = ErrorTranslator.translate(e, ErrorContext.CHANNEL).message,
                            )
                        }
                        channelId to page
                    }
                }.awaitAll()
            }

            val newItems = recordPageResults(pageResults)
            batchPaginator.append(newItems)
            val nextVideos = batchPaginator.takeVideos(FEED_BATCH_SIZE)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    isRefreshing = false,
                    videos = it.videos + nextVideos,
                    channelErrors = getErrorDisplayMap(),
                    isFeedExhausted = batchPaginator.isExhausted(),
                )
            }
        }
    }

    private fun recordPageResults(
        pageResults: List<Pair<String, ChannelVideosPage?>>,
    ): List<VideoFeedItem> {
        val items = mutableListOf<VideoFeedItem>()
        for ((channelId, result) in pageResults) {
            if (result == null) continue
            if (result.error != null) {
                channelErrorsMap[channelId] = result.error
                continue
            }
            channelErrorsMap.remove(channelId)
            val exhausted = result.nextPage == null
            paginationByChannel[channelId] = ChannelPaginationState(
                canonicalChannelId = result.canonicalChannelId,
                extractor = result.tabExtractor,
                nextPage = result.nextPage,
                exhausted = exhausted,
            )
            if (exhausted) batchPaginator.markExhausted(channelId)
            items += result.items
        }
        return items
    }

    private companion object {
        const val CHANNELS_PER_WAVE = 3
        const val FEED_BATCH_SIZE = 25
        const val LATEST_PRIORITY_SIZE = 25
        const val MAX_LATEST_PER_CHANNEL = 2
        const val INITIAL_FETCH_CHANNELS = 12
        const val INITIAL_FETCH_CONCURRENCY = 5
    }

    private fun getVisibleChannelIds(
        categories: List<CategoryEntity> = _uiState.value.categories,
        enabled: Boolean = _uiState.value.categorisationEnabled,
        selectedCategoryId: String? = _uiState.value.selectedCategoryId,
    ): Set<String> =
        filterChannelsForCategory(
            channels = activeChannelsList,
            categories = categories,
            categorisationEnabled = enabled,
            selectedCategoryId = selectedCategoryId,
        ).map { it.channelId }.toSet()

    fun selectCategory(categoryId: String?) {
        viewModelScope.launch { categoryRepository.setSelectedCategoryId(categoryId) }
    }

    private fun getErrorDisplayMap(): Map<String, String> {
        val errorMap = mutableMapOf<String, String>()
        synchronized(channelErrorsMap) {
            for ((id, err) in channelErrorsMap) {
                val name = activeChannelsList.firstOrNull { it.channelId == id }?.name ?: id
                errorMap[name] = err
            }
        }
        return errorMap
    }

    // ── Video Title Override Operations ───────────────────────────────────────
    fun renameVideo(videoId: String, newTitle: String, originalTitle: String) {
        viewModelScope.launch {
            videoTitleOverrideRepository.setCustomTitle(
                videoId = videoId,
                newTitle = newTitle,
                originalTitle = originalTitle,
            )
        }
    }

    fun resetVideoTitle(videoId: String) {
        viewModelScope.launch {
            videoTitleOverrideRepository.resetTitle(videoId)
        }
    }

    // ── Watch History Operations ───────────────────────────────────────────────
    fun deleteHistoryItem(videoId: String) {
        viewModelScope.launch {
            watchHistoryRepository.deleteItem(videoId)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            watchHistoryRepository.clearHistory()
        }
    }

    // ── Local Playlist Operations ─────────────────────────────────────────────
    fun createLocalPlaylist(name: String, initialVideo: VideoActionTarget? = null) {
        viewModelScope.launch {
            val id = localPlaylistRepository.createPlaylist(name)
            if (initialVideo != null) {
                localPlaylistRepository.addVideoToPlaylist(
                    playlistId = id,
                    videoId = initialVideo.videoId,
                    title = initialVideo.title,
                    channelName = initialVideo.channelName,
                    channelId = initialVideo.channelId,
                    thumbnailUrl = initialVideo.thumbnailUrl,
                    durationSeconds = initialVideo.durationSeconds,
                )
            }
        }
    }

    fun toggleVideoInLocalPlaylist(playlistId: String, video: VideoActionTarget) {
        viewModelScope.launch {
            localPlaylistRepository.toggleVideoInPlaylist(
                playlistId = playlistId,
                videoId = video.videoId,
                title = video.title,
                channelName = video.channelName,
                channelId = video.channelId,
                thumbnailUrl = video.thumbnailUrl,
                durationSeconds = video.durationSeconds,
            )
        }
    }

    fun observeAssignedPlaylistsForVideo(videoId: String): kotlinx.coroutines.flow.Flow<List<String>> =
        localPlaylistRepository.observePlaylistIdsForVideo(videoId)

    fun deleteLocalPlaylist(playlistId: String) {
        viewModelScope.launch {
            localPlaylistRepository.deletePlaylist(playlistId)
        }
    }
}
