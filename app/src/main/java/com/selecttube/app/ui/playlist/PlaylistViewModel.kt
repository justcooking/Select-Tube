package com.selecttube.app.ui.playlist

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.selecttube.app.config.ChannelConfig
import com.selecttube.app.data.db.LocalPlaylistWithCount
import com.selecttube.app.data.db.PlaylistDao
import com.selecttube.app.data.db.PlaylistEntity
import com.selecttube.app.data.preferences.AppMode
import com.selecttube.app.data.repository.ChannelRepository
import com.selecttube.app.data.repository.LocalPlaylistRepository
import com.selecttube.app.data.repository.VideoTitleOverrideRepository
import com.selecttube.app.data.youtube.ResolvedPlaylist
import com.selecttube.app.data.youtube.VideoFeedItem
import com.selecttube.app.data.youtube.YouTubeRepository
import com.selecttube.app.ui.common.ErrorContext
import com.selecttube.app.ui.common.ErrorKind
import com.selecttube.app.ui.common.ErrorTranslator
import com.selecttube.app.ui.common.VideoActionTarget
import com.selecttube.app.util.PasswordSecurity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class PlaylistUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val playlist: ResolvedPlaylist? = null,
    val videos: List<VideoFeedItem> = emptyList(),
    val isAllowed: Boolean = false,
    val isActive: Boolean = false,
    val remainingCountdown: String? = null,
    val appMode: AppMode = AppMode.ADULT,
    val showAddDialog: Boolean = false,
    val passwordInput: String = "",
    val addError: String? = null,
    val isAdding: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val youTubeRepository: YouTubeRepository,
    private val channelRepository: ChannelRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistDao: PlaylistDao,
    private val videoTitleOverrideRepository: VideoTitleOverrideRepository,
) : ViewModel() {

    val localPlaylists: StateFlow<List<LocalPlaylistWithCount>> = localPlaylistRepository
        .observeAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val titleOverrides: StateFlow<Map<String, String>> = videoTitleOverrideRepository.overrides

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

    fun observeAssignedPlaylistsForVideo(videoId: String) =
        localPlaylistRepository.observePlaylistIdsForVideo(videoId)

    val playlistIdParam: String = try {
        val raw = savedStateHandle.get<String>("playlistId").orEmpty()
        URLDecoder.decode(raw, "UTF-8")
    } catch (_: Exception) {
        savedStateHandle.get<String>("playlistId").orEmpty()
    }

    val playlistNameParam: String = try {
        val raw = savedStateHandle.get<String>("playlistName").orEmpty()
        URLDecoder.decode(raw, "UTF-8")
    } catch (_: Exception) {
        savedStateHandle.get<String>("playlistName").orEmpty()
    }

    private val _uiState = MutableStateFlow(PlaylistUiState())
    val uiState: StateFlow<PlaylistUiState> = _uiState.asStateFlow()

    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000)
        }
    }

    init {
        observePlaylistCuration()
        observeAppMode()
        loadPlaylist(isRefresh = false)
    }

    private fun observeAppMode() {
        viewModelScope.launch {
            channelRepository.appMode.collect { mode ->
                _uiState.update { it.copy(appMode = mode) }
            }
        }
    }

    private fun observePlaylistCuration() {
        viewModelScope.launch {
            combine(channelRepository.playlists, ticker) { playlists, now ->
                val matching = playlists.firstOrNull { it.playlistId == playlistIdParam }
                val isAllowed = matching != null
                val isActive = matching != null && (matching.activationTimestamp == null || now >= matching.activationTimestamp)
                val msUntilActive = if (matching?.activationTimestamp == null) 0L else maxOf(0L, matching.activationTimestamp - now)

                val countdown = if (matching != null && !isActive) {
                    val hours = TimeUnit.MILLISECONDS.toHours(msUntilActive)
                    val minutes = TimeUnit.MILLISECONDS.toMinutes(msUntilActive) % 60
                    val seconds = TimeUnit.MILLISECONDS.toSeconds(msUntilActive) % 60
                    when {
                        hours > 0 -> "Active in ${hours}h ${minutes}m"
                        minutes > 0 -> "Active in ${minutes}m ${seconds}s"
                        else -> "Active in ${seconds}s"
                    }
                } else null

                Triple(isAllowed, isActive, countdown)
            }.collect { (isAllowed, isActive, countdown) ->
                _uiState.update {
                    it.copy(
                        isAllowed = isAllowed,
                        isActive = isActive,
                        remainingCountdown = countdown,
                    )
                }
            }
        }
    }

    fun loadPlaylist(isRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                if (isRefresh) it.copy(isRefreshing = true, error = null)
                else it.copy(isLoading = true, error = null)
            }

            try {
                val (resolved, videos) = youTubeRepository.fetchPlaylistVideos(playlistIdParam)
                val actualCount = maxOf(resolved.videoCount, videos.size.toLong())
                try {
                    playlistDao.updateMetadata(
                        playlistId = resolved.playlistId.ifBlank { playlistIdParam },
                        name = resolved.name,
                        thumbnailUrl = resolved.thumbnailUrl,
                        videoCount = actualCount,
                    )
                } catch (e: Exception) {
                    Log.w("PlaylistViewModel", "Failed to sync playlist metadata: ${e.message}")
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        playlist = resolved.copy(videoCount = actualCount),
                        videos = videos,
                        error = null,
                    )
                }
            } catch (e: Exception) {
                Log.e("PlaylistViewModel", "Failed to load playlist: $playlistIdParam", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = ErrorTranslator.translate(e, ErrorContext.PLAYLIST).message,
                    )
                }
            }
        }
    }

    fun openAddDialog() {
        _uiState.update { it.copy(showAddDialog = true, passwordInput = "", addError = null) }
    }

    fun dismissAddDialog() {
        _uiState.update { it.copy(showAddDialog = false, addError = null) }
    }

    fun onPasswordChange(input: String) {
        _uiState.update { it.copy(passwordInput = input, addError = null) }
    }

    fun confirmAddPlaylist() {
        val state = _uiState.value
        val playlist = state.playlist ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isAdding = true, addError = null) }

            if (state.appMode == AppMode.CHILD) {
                val stored = channelRepository.getPasswordHash()
                if (stored == null || !PasswordSecurity.verify(state.passwordInput, stored)) {
                    _uiState.update {
                        it.copy(
                            isAdding = false,
                            addError = "Incorrect parent password. Please re-enter.",
                        )
                    }
                    return@launch
                }
            }

            try {
                val now = System.currentTimeMillis()
                val activationTime = if (state.appMode == AppMode.ADULT) {
                    now + ChannelConfig.ACTIVATION_DELAY_MS
                } else {
                    null // Activated immediately upon parent entry in Child Mode
                }

                val entity = PlaylistEntity(
                    playlistId = playlist.playlistId,
                    name = playlist.name,
                    thumbnailUrl = playlist.thumbnailUrl,
                    uploaderName = playlist.uploaderName,
                    videoCount = playlist.videoCount,
                    activationTimestamp = activationTime,
                    addedAt = now,
                )

                channelRepository.addPlaylist(entity)
                _uiState.update {
                    it.copy(
                        isAdding = false,
                        showAddDialog = false,
                        addError = null,
                    )
                }
            } catch (e: Exception) {
                Log.e("PlaylistViewModel", "Failed to add playlist: ${playlist.playlistId}", e)
                val translated = ErrorTranslator.translate(e, ErrorContext.PLAYLIST)
                val friendlyMsg = if (translated.kind == ErrorKind.GENERIC) {
                    "Couldn't add this playlist right now. Please try again."
                } else {
                    translated.message
                }
                _uiState.update {
                    it.copy(
                        isAdding = false,
                        addError = friendlyMsg,
                    )
                }
            }
        }
    }
}
