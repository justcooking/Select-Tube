package com.selecttube.app.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.selecttube.app.data.repository.WatchProgress
import com.selecttube.app.data.repository.WatchHistoryRepository
import com.selecttube.app.data.repository.calculateWatchProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class WatchProgressViewModel @Inject constructor(
    watchHistoryRepository: WatchHistoryRepository,
) : ViewModel() {
    val progress: StateFlow<Map<String, WatchProgress>> = watchHistoryRepository.history
        .map { history ->
            history.associate { item ->
                item.videoId to calculateWatchProgress(
                    positionMs = item.lastPositionMs,
                    durationMs = item.durationSeconds * 1_000L,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}
