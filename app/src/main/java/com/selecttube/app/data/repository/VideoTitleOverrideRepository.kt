package com.selecttube.app.data.repository

import com.selecttube.app.data.db.VideoTitleOverrideDao
import com.selecttube.app.data.db.VideoTitleOverrideEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoTitleOverrideRepository internal constructor(
    private val videoTitleOverrideDao: VideoTitleOverrideDao,
    scope: CoroutineScope,
) {
    @Inject
    constructor(videoTitleOverrideDao: VideoTitleOverrideDao) : this(
        videoTitleOverrideDao = videoTitleOverrideDao,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    )

    val overrides: StateFlow<Map<String, String>> = videoTitleOverrideDao
        .observeAll()
        .map { list -> list.associate { it.videoId to it.customTitle } }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap(),
        )

    suspend fun setCustomTitle(
        videoId: String,
        newTitle: String,
        originalTitle: String? = null,
    ) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank() || (originalTitle != null && trimmed == originalTitle.trim())) {
            videoTitleOverrideDao.deleteByVideoId(videoId)
            return
        }
        videoTitleOverrideDao.upsert(
            VideoTitleOverrideEntity(
                videoId = videoId,
                customTitle = trimmed,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun resetTitle(videoId: String) {
        videoTitleOverrideDao.deleteByVideoId(videoId)
    }

    fun resolveTitle(videoId: String, originalTitle: String): String =
        overrides.value[videoId] ?: originalTitle
}
