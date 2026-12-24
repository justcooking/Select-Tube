package com.selecttube.app.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.text.TextRenderer
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleExtractor
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.selecttube.app.data.youtube.PlayableStream
import com.selecttube.app.data.youtube.ResolvedPlaybackInfo
import com.selecttube.app.data.youtube.StreamResolver
import com.selecttube.app.ui.common.ErrorContext
import com.selecttube.app.ui.common.ErrorKind
import com.selecttube.app.ui.common.ErrorTranslator
import com.selecttube.app.ui.common.UserFacingError
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.ArrayList
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

private const val LOG_TAG = "SelectTubeMedia"
private const val NET_LOG_TAG = "SelectTubeNet"
private const val AUDIO_PREFS_NAME = "select_tube_audio_prefs"
private const val KEY_STABLE_VOLUME_ENABLED = "stable_volume_enabled"
private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

internal fun shouldDisableVideoTrack(isAppInBackground: Boolean, isBackgroundOnly: Boolean): Boolean =
    isAppInBackground || isBackgroundOnly

data class PlayQueueItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long = 0L,
    val startPositionMs: Long = 0L,
)

data class SleepTimerInfo(
    val isActive: Boolean = false,
    val remainingSeconds: Long = 0L,
    val isEndOfVideo: Boolean = false,
)

data class PlaybackState(
    val playbackInfo: ResolvedPlaybackInfo? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isResolving: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val userError: UserFacingError? = null,
    val videoQuality: String? = null,
    val audioTrack: String? = null,
    val selectedSubtitle: String? = null,
    val isBackgroundOnly: Boolean = false,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val skipSilenceEnabled: Boolean = false,
    val stableVolumeEnabled: Boolean = false,
    val isEnded: Boolean = false,
) {
    val error: String?
        get() = userError?.message
}

/**
 * Custom MediaSource.Factory that resolves YouTube video streams via an in-memory map.
 *
 * For any MediaItem whose mediaId exists in [streamMap], it builds:
 * - [MergingMediaSource] combining video and audio for [PlayableStream.Adaptive]
 * - [ProgressiveMediaSource] for [PlayableStream.Progressive]
 * Each child source is created from that same [MediaItem].
 * Any attached [MediaItem.subtitleConfigurations] are parsed and merged via [SubtitleExtractor].
 * Any other MediaItem is delegated to [DefaultMediaSourceFactory].
 */
@OptIn(UnstableApi::class)
private class CustomMediaSourceFactory(
    private val defaultFactory: DefaultMediaSourceFactory,
    private val progressiveFactory: ProgressiveMediaSource.Factory,
    private val httpDataSourceFactory: DefaultHttpDataSource.Factory,
    private val streamMap: Map<String, PlayableStream>,
) : MediaSource.Factory by defaultFactory {

    private val subtitleParserFactory = DefaultSubtitleParserFactory()

    private fun createSubtitleMediaSource(config: MediaItem.SubtitleConfiguration): MediaSource {
        val format = Format.Builder()
            .setSampleMimeType(config.mimeType)
            .setLanguage(config.language)
            .setSelectionFlags(config.selectionFlags)
            .setRoleFlags(config.roleFlags)
            .setLabel(config.label)
            .setId(config.id)
            .build()

        val extractorsFactory = ExtractorsFactory {
            arrayOf(
                if (subtitleParserFactory.supportsFormat(format)) {
                    SubtitleExtractor(subtitleParserFactory.create(format), format)
                } else {
                    object : Extractor {
                        override fun init(output: ExtractorOutput) {}
                        override fun sniff(input: ExtractorInput): Boolean = false
                        override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int = Extractor.RESULT_END_OF_INPUT
                        override fun seek(position: Long, timeUs: Long) {}
                        override fun release() {}
                    }
                }
            )
        }

        return ProgressiveMediaSource.Factory(httpDataSourceFactory, extractorsFactory)
            .createMediaSource(MediaItem.fromUri(config.uri))
    }

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val stream = streamMap[mediaItem.mediaId]
            ?: return defaultFactory.createMediaSource(mediaItem)

        val subtitleConfigs = mediaItem.localConfiguration?.subtitleConfigurations.orEmpty()
        val subtitleSources = subtitleConfigs.map { createSubtitleMediaSource(it) }

        return when (stream) {
            is PlayableStream.Adaptive -> {
                val videoItem = mediaItem.buildUpon()
                    .setUri(Uri.parse(stream.videoUrl))
                    .setSubtitleConfigurations(emptyList())
                    .build()
                val audioItem = mediaItem.buildUpon()
                    .setUri(Uri.parse(stream.audioUrl))
                    .setSubtitleConfigurations(emptyList())
                    .build()
                val videoSource = progressiveFactory.createMediaSource(videoItem)
                val audioSource = progressiveFactory.createMediaSource(audioItem)
                if (subtitleSources.isEmpty()) {
                    MergingMediaSource(videoSource, audioSource)
                } else {
                    MergingMediaSource(
                        videoSource,
                        audioSource,
                        *subtitleSources.toTypedArray(),
                    )
                }
            }
            is PlayableStream.Progressive -> {
                val progressiveItem = mediaItem.buildUpon()
                    .setUri(Uri.parse(stream.streamUrl))
                    .setSubtitleConfigurations(emptyList())
                    .build()
                val progressiveSource = progressiveFactory.createMediaSource(progressiveItem)
                if (subtitleSources.isEmpty()) {
                    progressiveSource
                } else {
                    MergingMediaSource(
                        progressiveSource,
                        *subtitleSources.toTypedArray(),
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Singleton
class PlayerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val streamResolver: StreamResolver,
) {
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private val audioPrefs = context.getSharedPreferences(AUDIO_PREFS_NAME, Context.MODE_PRIVATE)
    private val stableVolumeProcessor = StableVolumeAudioProcessor().apply {
        enabled = audioPrefs.getBoolean(KEY_STABLE_VOLUME_ENABLED, false)
    }

    // In-memory map of videoId -> PlayableStream and ResolvedPlaybackInfo
    private val streamMap = ConcurrentHashMap<String, PlayableStream>()
    private val resolvedInfoMap = ConcurrentHashMap<String, ResolvedPlaybackInfo>()

    // Request counter for logging the first three data requests of each video
    private val netRequestCount = AtomicInteger(0)

    private val baseHttpDataSourceFactory = DefaultHttpDataSource.Factory()
        .setUserAgent(USER_AGENT)
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(15_000)
        .setKeepPostFor302Redirects(true)

    private val youtubeDataSourceFactory = YoutubeChunkedDataSourceFactory(
        baseHttpDataSourceFactory = baseHttpDataSourceFactory,
        onRequestLogged = { host, statusCode, ttfbMs ->
            val count = netRequestCount.incrementAndGet()
            if (count <= 3) {
                Log.d(NET_LOG_TAG, "Request #$count: host=$host, status=$statusCode, TTFB=${ttfbMs}ms")
            }
        },
    )

    private val progressiveFactory = ProgressiveMediaSource.Factory(youtubeDataSourceFactory)
    private val defaultMediaSourceFactory = DefaultMediaSourceFactory(context)
        .setDataSourceFactory(youtubeDataSourceFactory)

    private val customFactory = CustomMediaSourceFactory(
        defaultFactory = defaultMediaSourceFactory,
        progressiveFactory = progressiveFactory,
        httpDataSourceFactory = baseHttpDataSourceFactory,
        streamMap = streamMap,
    )

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            /* minBufferMs = */ 15_000,
            /* maxBufferMs = */ 50_000,
            /* bufferForPlaybackMs = */ 1_500,
            /* bufferForPlaybackAfterRebufferMs = */ 3_000,
        )
        .build()

    val player: ExoPlayer = ExoPlayer.Builder(
        context,
        object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(stableVolumeProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }

            override fun buildTextRenderers(
                context: Context,
                output: TextOutput,
                outputLooper: Looper,
                extensionRendererMode: Int,
                out: ArrayList<Renderer>,
            ) {
                val renderer = TextRenderer(output, outputLooper)
                @Suppress("DEPRECATION")
                renderer.experimentalSetLegacyDecodingEnabled(true)
                out.add(renderer)
            }
        },
    )
        .setMediaSourceFactory(customFactory)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            /* handleAudioFocus = */ true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setSeekBackIncrementMs(10_000L)
        .setSeekForwardIncrementMs(10_000L)
        .build()

    private val _playbackState = MutableStateFlow(
        PlaybackState(stableVolumeEnabled = stableVolumeProcessor.enabled),
    )
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _queue = MutableStateFlow<List<PlayQueueItem>>(emptyList())
    val queue: StateFlow<List<PlayQueueItem>> = _queue.asStateFlow()

    private val _currentQueueIndex = MutableStateFlow(-1)
    val currentQueueIndex: StateFlow<Int> = _currentQueueIndex.asStateFlow()

    private val _history = MutableStateFlow<List<PlayQueueItem>>(emptyList())
    val history: StateFlow<List<PlayQueueItem>> = _history.asStateFlow()

    private val _sleepTimer = MutableStateFlow(SleepTimerInfo())
    val sleepTimer: StateFlow<SleepTimerInfo> = _sleepTimer.asStateFlow()
    private var sleepTimerJob: Job? = null

    private var currentPlaybackInfo: ResolvedPlaybackInfo? = null
    private var lastUrlOrId: String? = null
    private var hasRetriedExpiration = false
    private var sourceRetryCount = 0
    private var resolveJob: Job? = null
    private var preloadJob: Job? = null
    private var preloadedQueueIndex: Int? = null
    private var isAppInBackground = false

    private var resolveWakeLock: PowerManager.WakeLock? = null
    private var resolveWifiLock: WifiManager.WifiLock? = null

    // Persistent MediaController connection to PlaybackService so MediaSessionService
    // registers the session and drives the system media notification.
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    init {
        ensureMediaControllerConnected()
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playbackState.update {
                    it.copy(
                        isPlaying = isPlaying,
                        currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                        durationMs = resolveValidDurationMs(it.durationMs),
                    )
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val isBuffering = playbackState == Player.STATE_BUFFERING
                val isEndedState = playbackState == Player.STATE_ENDED
                if (playbackState == Player.STATE_READY) {
                    sourceRetryCount = 0
                    hasRetriedExpiration = false
                }
                _playbackState.update {
                    it.copy(
                        isBuffering = isBuffering,
                        isEnded = if (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING) false else it.isEnded,
                        durationMs = resolveValidDurationMs(it.durationMs),
                        currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                    )
                }
                // Log when READY to verify metadata on the current MediaItem
                if (playbackState == Player.STATE_READY) {
                    Log.d(
                        LOG_TAG,
                        "STATE_READY — player.currentMediaItem?.mediaMetadata?.title='${player.currentMediaItem?.mediaMetadata?.title}' " +
                            "mediaMetadata.title='${player.mediaMetadata.title}' " +
                            "currentMediaItem?.mediaId='${player.currentMediaItem?.mediaId}'",
                    )
                }
                if (isEndedState) {
                    if (_sleepTimer.value.isActive && _sleepTimer.value.isEndOfVideo) {
                        cancelSleepTimer()
                        player.pause()
                        _playbackState.update {
                            it.copy(
                                isEnded = true,
                                isPlaying = false,
                                isBuffering = false,
                                userError = null,
                            )
                        }
                    } else if (_currentQueueIndex.value in 0 until (_queue.value.size - 1)) {
                        playNextFromQueue()
                    } else {
                        _playbackState.update {
                            it.copy(
                                isEnded = true,
                                isPlaying = false,
                                isBuffering = false,
                                userError = null,
                            )
                        }
                    }
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (!_playbackState.value.isResolving &&
                    player.currentMediaItem?.mediaId == currentPlaybackInfo?.videoId
                ) {
                    _playbackState.update {
                        it.copy(
                            currentPositionMs = newPosition.positionMs.coerceAtLeast(0L),
                            durationMs = resolveValidDurationMs(it.durationMs),
                        )
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                handlePlayerError(error)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    _playbackState.update {
                        it.copy(
                            videoWidth = videoSize.width,
                            videoHeight = videoSize.height,
                        )
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val size = player.videoSize
                if (size.width > 0 && size.height > 0) {
                    _playbackState.update {
                        it.copy(
                            videoWidth = size.width,
                            videoHeight = size.height,
                        )
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val newId = mediaItem?.mediaId ?: return
                if (newId == currentPlaybackInfo?.videoId) return
                val nextInfo = resolvedInfoMap[newId] ?: return

                // Save previous video to history
                currentPlaybackInfo?.let { prev ->
                    if (prev.videoId.isNotBlank() && prev.videoId != nextInfo.videoId) {
                        val prevItem = PlayQueueItem(
                            videoId = prev.videoId,
                            title = prev.title,
                            channelName = prev.channelName,
                            thumbnailUrl = prev.thumbnailUrl,
                            durationSeconds = prev.durationSeconds,
                        )
                        _history.update { current ->
                            (listOf(prevItem) + current.filter { it.videoId != prev.videoId }).take(50)
                        }
                    }
                }

                // Advance queue index to the transitioned item
                val nextIdx = preloadedQueueIndex?.takeIf {
                    it in _queue.value.indices && _queue.value[it].videoId == nextInfo.videoId
                } ?: run {
                    val cur = _currentQueueIndex.value
                    val candidate = cur + 1
                    if (candidate in _queue.value.indices && _queue.value[candidate].videoId == nextInfo.videoId) {
                        candidate
                    } else {
                        _queue.value.indexOfFirst { it.videoId == nextInfo.videoId }
                    }
                }
                if (nextIdx in _queue.value.indices) {
                    _currentQueueIndex.value = nextIdx
                    _queue.value[nextIdx].startPositionMs
                        .takeIf { it > 0L }
                        ?.let { player.seekTo(it) }
                }
                preloadedQueueIndex = null
                currentPlaybackInfo = nextInfo
                lastUrlOrId = nextInfo.videoId
                hasRetriedExpiration = false

                // If end-of-video sleep timer was active and ExoPlayer auto-transitioned, pause immediately
                if (_sleepTimer.value.isActive && _sleepTimer.value.isEndOfVideo &&
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                ) {
                    cancelSleepTimer()
                    player.pause()
                }

                val quality = when (val s = nextInfo.stream) {
                    is PlayableStream.Adaptive -> s.videoQuality
                    is PlayableStream.Progressive -> s.quality
                }
                val audioTrackLabel = when (nextInfo.stream) {
                    is PlayableStream.Adaptive -> nextInfo.stream.audioTrack ?: nextInfo.audioTrack
                    is PlayableStream.Progressive -> nextInfo.audioTrack
                }

                player.setPlaylistMetadata(mediaItem.mediaMetadata)

                // Reset subtitles to off on new video
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(
                        C.TRACK_TYPE_VIDEO,
                        shouldDisableVideoTrack(isAppInBackground, _playbackState.value.isBackgroundOnly),
                    )
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .build()

                _playbackState.update {
                    it.copy(
                        playbackInfo = nextInfo,
                        isResolving = false,
                        userError = null,
                        videoQuality = quality,
                        audioTrack = audioTrackLabel,
                        selectedSubtitle = null,
                        currentPositionMs = 0L,
                        durationMs = (nextInfo.durationSeconds * 1000L).coerceAtLeast(0L),
                        videoWidth = nextInfo.videoWidth,
                        videoHeight = nextInfo.videoHeight,
                    )
                }

                syncQueueItemMetadata(nextIdx, nextInfo)
                Log.d(LOG_TAG, "Gapless transition to queued video: ${nextInfo.title} (idx=$nextIdx)")
            }
        })

        // Periodic ticker for current position & pre-resolving the next queued video
        scope.launch {
            while (isActive) {
                val state = _playbackState.value
                if (!state.isResolving &&
                    player.playbackState != Player.STATE_IDLE &&
                    player.currentMediaItem?.mediaId == currentPlaybackInfo?.videoId &&
                    (player.isPlaying || player.playbackState == Player.STATE_READY)
                ) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = resolveValidDurationMs(state.durationMs)
                    _playbackState.update {
                        it.copy(
                            currentPositionMs = pos,
                            durationMs = dur,
                        )
                    }
                    if (player.isPlaying && dur > 0L && (dur - pos) <= 25_000L) {
                        maybePreloadNextInQueue()
                    }
                }
                delay(250)
            }
        }
    }

    private fun resolveValidDurationMs(fallbackMs: Long): Long {
        val raw = player.duration
        if (raw != C.TIME_UNSET && raw > 0L) return raw
        val infoDur = (currentPlaybackInfo?.durationSeconds ?: 0L) * 1000L
        return if (infoDur > 0L) infoDur else fallbackMs
    }

    fun hasNextInQueue(): Boolean =
        _currentQueueIndex.value in 0 until (_queue.value.size - 1)

    fun hasPreviousInQueue(): Boolean =
        _currentQueueIndex.value > 0 || _history.value.isNotEmpty()

    fun enqueue(item: PlayQueueItem, playNext: Boolean = false) {
        // If nothing is currently loaded or playing, start playing immediately
        if (_playbackState.value.playbackInfo == null && !_playbackState.value.isResolving) {
            playVideo(
                urlOrId = item.videoId,
                initialTitle = item.title,
                initialChannel = item.channelName,
                initialThumbnail = item.thumbnailUrl,
            )
            return
        }

        _queue.update { current ->
            if (playNext) {
                val insertIdx = (_currentQueueIndex.value + 1).coerceIn(0, current.size)
                current.toMutableList().apply { add(insertIdx, item) }
            } else {
                current + item
            }
        }
        invalidatePreloadedNext()
    }

    fun playQueue(items: List<PlayQueueItem>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, items.lastIndex)
        val target = items[safeIndex]
        _queue.value = items
        _currentQueueIndex.value = safeIndex
        playVideoInternal(
            urlOrId = target.videoId,
            initialTitle = target.title,
            initialChannel = target.channelName,
            initialThumbnail = target.thumbnailUrl,
            startPositionMs = target.startPositionMs,
            fromQueueIndex = safeIndex,
        )
    }

    fun playNextFromQueue() {
        val currentQueue = _queue.value
        val nextIndex = _currentQueueIndex.value + 1
        if (nextIndex !in currentQueue.indices) return
        val nextItem = currentQueue[nextIndex]
        _currentQueueIndex.value = nextIndex
        playVideoInternal(
            urlOrId = nextItem.videoId,
            initialTitle = nextItem.title,
            initialChannel = nextItem.channelName,
            initialThumbnail = nextItem.thumbnailUrl,
            startPositionMs = nextItem.startPositionMs,
            fromQueueIndex = nextIndex,
        )
    }

    fun playPrevious() {
        // If played more than 3 seconds, restart current video
        if (player.currentPosition > 3_000L) {
            seekTo(0L)
            if (!player.isPlaying) {
                player.play()
            }
            return
        }

        val currentQueue = _queue.value
        val prevQueueIndex = _currentQueueIndex.value - 1
        if (prevQueueIndex in currentQueue.indices) {
            val prevItem = currentQueue[prevQueueIndex]
            _currentQueueIndex.value = prevQueueIndex
            playVideoInternal(
                urlOrId = prevItem.videoId,
                initialTitle = prevItem.title,
                initialChannel = prevItem.channelName,
                initialThumbnail = prevItem.thumbnailUrl,
                startPositionMs = prevItem.startPositionMs,
                fromQueueIndex = prevQueueIndex,
            )
            return
        }

        val historyList = _history.value
        if (historyList.isEmpty()) {
            seekTo(0L)
            return
        }

        val prevItem = historyList.first()
        _history.value = historyList.drop(1)

        // Prepend previous item into the queue at index 0 so it remains in the queue
        _queue.update { listOf(prevItem) + it }
        _currentQueueIndex.value = 0

        playVideoInternal(
            urlOrId = prevItem.videoId,
            initialTitle = prevItem.title,
            initialChannel = prevItem.channelName,
            initialThumbnail = prevItem.thumbnailUrl,
            fromQueueIndex = 0,
        )
    }

    fun playQueueIndex(index: Int) {
        val currentQueue = _queue.value
        if (index !in currentQueue.indices) return
        val target = currentQueue[index]
        _currentQueueIndex.value = index
        playVideoInternal(
            urlOrId = target.videoId,
            initialTitle = target.title,
            initialChannel = target.channelName,
            initialThumbnail = target.thumbnailUrl,
            startPositionMs = target.startPositionMs,
            fromQueueIndex = index,
        )
    }

    fun removeQueueItem(index: Int) {
        val currentIdx = _currentQueueIndex.value
        if (index == currentIdx) return
        _queue.update { current ->
            if (index !in current.indices) current
            else current.filterIndexed { i, _ -> i != index }
        }
        if (index < currentIdx) {
            _currentQueueIndex.update { (it - 1).coerceAtLeast(0) }
        }
        invalidatePreloadedNext()
    }

    fun clearQueue() {
        val currentIdx = _currentQueueIndex.value
        val currentQueue = _queue.value
        if (currentIdx in currentQueue.indices) {
            _queue.value = listOf(currentQueue[currentIdx])
            _currentQueueIndex.value = 0
        } else {
            _queue.value = emptyList()
            _currentQueueIndex.value = -1
        }
        invalidatePreloadedNext()
    }

    fun shuffleQueue() {
        val currentIdx = _currentQueueIndex.value
        _queue.update { current ->
            if (currentIdx !in current.indices) {
                if (current.size <= 1) current else current.shuffled()
            } else {
                val upToCurrent = current.subList(0, currentIdx + 1)
                val upcoming = current.subList(currentIdx + 1, current.size)
                if (upcoming.size <= 1) current
                else upToCurrent + upcoming.shuffled()
            }
        }
        invalidatePreloadedNext()
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val totalSec = minutes * 60L
        _sleepTimer.value = SleepTimerInfo(
            isActive = true,
            remainingSeconds = totalSec,
            isEndOfVideo = false,
        )
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                _sleepTimer.update { it.copy(remainingSeconds = remaining) }
            }
            if (isActive) {
                player.pause()
                _sleepTimer.value = SleepTimerInfo()
            }
        }
    }

    fun setSleepTimerEndOfVideo() {
        sleepTimerJob?.cancel()
        _sleepTimer.value = SleepTimerInfo(
            isActive = true,
            remainingSeconds = 0L,
            isEndOfVideo = true,
        )
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _sleepTimer.value = SleepTimerInfo()
    }

    fun playVideo(
        urlOrId: String,
        initialTitle: String? = null,
        initialChannel: String? = null,
        initialThumbnail: String? = null,
        startPositionMs: Long = 0L,
    ) {
        // Standalone playVideo resets the queue to just this video at index 0
        val existingIdx = _currentQueueIndex.value
        val sameAsCurrent = lastUrlOrId == urlOrId &&
            existingIdx in _queue.value.indices &&
            _queue.value[existingIdx].videoId == urlOrId
        if (!sameAsCurrent) {
            _queue.value = listOf(
                PlayQueueItem(
                    videoId = urlOrId,
                    title = initialTitle.orEmpty(),
                    channelName = initialChannel.orEmpty(),
                    thumbnailUrl = initialThumbnail,
                )
            )
            _currentQueueIndex.value = 0
        }
        playVideoInternal(
            urlOrId = urlOrId,
            initialTitle = initialTitle,
            initialChannel = initialChannel,
            initialThumbnail = initialThumbnail,
            startPositionMs = startPositionMs,
            fromQueueIndex = _currentQueueIndex.value.takeIf { it in _queue.value.indices },
        )
    }

    private fun playVideoInternal(
        urlOrId: String,
        initialTitle: String? = null,
        initialChannel: String? = null,
        initialThumbnail: String? = null,
        startPositionMs: Long = 0L,
        fromQueueIndex: Int? = null,
        forceReload: Boolean = false,
    ) {
        netRequestCount.set(0)
        // If the same video is already loaded, prepared, and healthy, just ensure playing
        if (!forceReload &&
            lastUrlOrId == urlOrId &&
            currentPlaybackInfo != null &&
            _playbackState.value.error == null &&
            player.playbackState != Player.STATE_IDLE &&
            player.playerError == null
        ) {
            if (startPositionMs > 0L) {
                _playbackState.update { it.copy(currentPositionMs = startPositionMs, isEnded = false) }
                player.seekTo(startPositionMs)
            } else if (_playbackState.value.isEnded) {
                _playbackState.update { it.copy(currentPositionMs = 0L, isEnded = false) }
                player.seekTo(0L)
            } else {
                _playbackState.update { it.copy(isEnded = false) }
            }
            if (!player.isPlaying) {
                player.play()
            }
            startPlaybackService()
            return
        }

        // Save previous video to history
        currentPlaybackInfo?.let { prev ->
            if (prev.videoId.isNotBlank() && prev.videoId != urlOrId) {
                val prevItem = PlayQueueItem(
                    videoId = prev.videoId,
                    title = prev.title,
                    channelName = prev.channelName,
                    thumbnailUrl = prev.thumbnailUrl,
                    durationSeconds = prev.durationSeconds,
                )
                _history.update { current ->
                    (listOf(prevItem) + current.filter { it.videoId != prev.videoId }).take(50)
                }
            }
        }

        lastUrlOrId = urlOrId
        hasRetriedExpiration = false
        sourceRetryCount = 0
        resolveJob?.cancel()
        invalidatePreloadedNext()

        val preserveBackgroundOnly = _playbackState.value.isBackgroundOnly
        val initialMetadata = MediaMetadata.Builder()
            .setTitle(initialTitle ?: currentPlaybackInfo?.title ?: "Loading...")
            .setArtist(initialChannel ?: currentPlaybackInfo?.channelName ?: "")
            .setArtworkUri(
                initialThumbnail?.let { Uri.parse(it) }
                    ?: currentPlaybackInfo?.thumbnailUrl?.let { Uri.parse(it) },
            )
            .build()
        player.setPlaylistMetadata(initialMetadata)

        val placeholderInfo = currentPlaybackInfo?.copy(
            videoId = urlOrId,
            title = initialTitle ?: currentPlaybackInfo?.title.orEmpty(),
            channelName = initialChannel ?: currentPlaybackInfo?.channelName.orEmpty(),
            thumbnailUrl = initialThumbnail ?: currentPlaybackInfo?.thumbnailUrl,
        ) ?: ResolvedPlaybackInfo(
            videoId = urlOrId,
            title = initialTitle.orEmpty().ifBlank { "Loading..." },
            channelName = initialChannel.orEmpty(),
            channelId = "",
            thumbnailUrl = initialThumbnail,
            durationSeconds = 0L,
            stream = PlayableStream.Progressive("", ""),
            originalUrl = urlOrId,
        )

        _playbackState.update { prev ->
            PlaybackState(
                isResolving = true,
                userError = null,
                playbackInfo = placeholderInfo,
                isBackgroundOnly = preserveBackgroundOnly,
                playbackSpeed = prev.playbackSpeed,
                skipSilenceEnabled = prev.skipSilenceEnabled,
                stableVolumeEnabled = prev.stableVolumeEnabled,
            )
        }

        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(
                C.TRACK_TYPE_VIDEO,
                shouldDisableVideoTrack(isAppInBackground, preserveBackgroundOnly),
            )
            .build()

        // Mark the transition before stopping the old item so the service remains alive.
        if (fromQueueIndex == null) {
            player.pause()
        }
        player.stop()
        player.clearMediaItems()

        startPlaybackService()

        resolveJob = scope.launch {
            acquireResolutionLocks()
            try {
                val info = streamResolver.resolveStream(urlOrId)
                currentPlaybackInfo = info
                resolvedInfoMap[info.videoId] = info
                val quality = when (val s = info.stream) {
                    is PlayableStream.Adaptive -> s.videoQuality
                    is PlayableStream.Progressive -> s.quality
                }

                val metadata = MediaMetadata.Builder()
                    .setTitle(info.title)
                    .setArtist(info.channelName)
                    .setArtworkUri(info.thumbnailUrl?.let { Uri.parse(it) })
                    .build()
                player.setPlaylistMetadata(metadata)

                // 1. Put the PlayableStream in the map
                streamMap[info.videoId] = info.stream

                // 2. Build the MediaItem with videoId as mediaId, watch URL as URI, and metadata
                val mediaItem = MediaItem.Builder()
                    .setMediaId(info.videoId)
                    .setUri(Uri.parse(info.originalUrl))
                    .setMediaMetadata(metadata)
                    .build()

                // Reset subtitles to off on new video
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .build()

                // 3. Set MediaItem, prepare, and play (standard Media3 pattern)
                if (startPositionMs > 0L) {
                    player.setMediaItem(mediaItem, startPositionMs)
                } else {
                    player.setMediaItem(mediaItem)
                }
                player.prepare()
                player.play()

                val audioTrackLabel = when (info.stream) {
                    is PlayableStream.Adaptive -> info.stream.audioTrack ?: info.audioTrack
                    is PlayableStream.Progressive -> info.audioTrack
                }

                _playbackState.update {
                    it.copy(
                        playbackInfo = info,
                        isResolving = false,
                        userError = null,
                        videoQuality = quality,
                        audioTrack = audioTrackLabel,
                        selectedSubtitle = null,
                        currentPositionMs = startPositionMs.coerceAtLeast(0L),
                        durationMs = (info.durationSeconds * 1000L).coerceAtLeast(0L),
                        videoWidth = info.videoWidth,
                        videoHeight = info.videoHeight,
                    )
                }

                // Sync resolved metadata (title, channel, thumbnail, duration) into the active queue item
                syncQueueItemMetadata(_currentQueueIndex.value, info)

                if (info.durationSeconds in 1L..25L) {
                    maybePreloadNextInQueue()
                }
            } catch (e: CancellationException) {
                // Do not surface coroutine cancellation as an error
                throw e
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to resolve video stream for $urlOrId", e)
                _playbackState.update {
                    it.copy(
                        isResolving = false,
                        userError = ErrorTranslator.translate(e, ErrorContext.PLAYBACK),
                    )
                }
                player.pause()
            } finally {
                releaseResolutionLocks()
            }
        }
    }

    fun retry() {
        val target = lastUrlOrId ?: return
        hasRetriedExpiration = false
        sourceRetryCount = 0
        val resumePos = _playbackState.value.currentPositionMs.takeIf { !_playbackState.value.isEnded } ?: 0L
        playVideoInternal(
            urlOrId = target,
            startPositionMs = resumePos,
            fromQueueIndex = _currentQueueIndex.value.takeIf { it in _queue.value.indices },
            forceReload = true,
        )
    }

    fun replay() {
        val info = currentPlaybackInfo
        if (info == null) {
            retry()
            return
        }
        hasRetriedExpiration = false
        sourceRetryCount = 0
        _playbackState.update {
            it.copy(
                isEnded = false,
                isBuffering = true,
                userError = null,
                currentPositionMs = 0L,
            )
        }
        if (player.playbackState != Player.STATE_IDLE && player.playerError == null && player.mediaItemCount > 0) {
            player.seekTo(0L)
            player.playWhenReady = true
            player.play()
            startPlaybackService()
        } else {
            // Player entered STATE_IDLE (e.g. after EOF IO error or stop) — rebuild & prepare from 0L
            val target = lastUrlOrId ?: info.videoId
            playVideoInternal(
                urlOrId = target,
                initialTitle = info.title,
                initialChannel = info.channelName,
                initialThumbnail = info.thumbnailUrl,
                startPositionMs = 0L,
                fromQueueIndex = _currentQueueIndex.value.takeIf { it in _queue.value.indices },
                forceReload = true,
            )
        }
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else {
            if (_playbackState.value.isEnded) {
                replay()
                return
            }
            player.play()
            startPlaybackService()
        }
    }

    fun stop() {
        cancelSleepTimer()
        resolveJob?.cancel()
        invalidatePreloadedNext()
        releaseResolutionLocks()
        player.stop()
        player.clearMediaItems()
        player.setPlaybackSpeed(1.0f)
        player.skipSilenceEnabled = false
        currentPlaybackInfo = null
        lastUrlOrId = null
        resolvedInfoMap.clear()
        _queue.value = emptyList()
        _currentQueueIndex.value = -1
        _playbackState.update {
            PlaybackState(stableVolumeEnabled = stableVolumeProcessor.enabled)
        }
        setVideoTrackDisabled(isAppInBackground)
    }

    private fun syncQueueItemMetadata(index: Int, info: ResolvedPlaybackInfo) {
        if (index !in _queue.value.indices) return
        _queue.update { list ->
            val item = list.getOrNull(index)
            if (item != null) {
                list.toMutableList().apply {
                    set(
                        index,
                        item.copy(
                            videoId = info.videoId,
                            title = info.title,
                            channelName = info.channelName,
                            thumbnailUrl = info.thumbnailUrl ?: item.thumbnailUrl,
                            durationSeconds = if (info.durationSeconds > 0L) info.durationSeconds else item.durationSeconds,
                        ),
                    )
                }
            } else list
        }
    }

    private fun invalidatePreloadedNext() {
        preloadJob?.cancel()
        preloadJob = null
        preloadedQueueIndex = null
        val curMediaIdx = player.currentMediaItemIndex
        if (curMediaIdx >= 0 && player.mediaItemCount > curMediaIdx + 1) {
            player.removeMediaItems(curMediaIdx + 1, player.mediaItemCount)
        }
    }

    private fun maybePreloadNextInQueue() {
        val nextIndex = _currentQueueIndex.value + 1
        val currentQueue = _queue.value
        if (nextIndex !in currentQueue.indices) return
        if (preloadedQueueIndex == nextIndex) return
        if (preloadJob?.isActive == true) return
        if (_sleepTimer.value.isActive && _sleepTimer.value.isEndOfVideo) return

        val nextItem = currentQueue[nextIndex]
        preloadedQueueIndex = nextIndex

        preloadJob = scope.launch {
            acquireResolutionLocks()
            try {
                val nextInfo = streamResolver.resolveStream(nextItem.videoId)
                // Verify queue didn't change while resolving
                if (_currentQueueIndex.value + 1 != nextIndex ||
                    _queue.value.getOrNull(nextIndex)?.videoId != nextItem.videoId
                ) {
                    preloadedQueueIndex = null
                    return@launch
                }

                resolvedInfoMap[nextInfo.videoId] = nextInfo
                streamMap[nextInfo.videoId] = nextInfo.stream

                val metadata = MediaMetadata.Builder()
                    .setTitle(nextInfo.title)
                    .setArtist(nextInfo.channelName)
                    .setArtworkUri(nextInfo.thumbnailUrl?.let { Uri.parse(it) })
                    .build()

                val mediaItem = MediaItem.Builder()
                    .setMediaId(nextInfo.videoId)
                    .setUri(Uri.parse(nextInfo.originalUrl))
                    .setMediaMetadata(metadata)
                    .build()

                val curMediaIdx = player.currentMediaItemIndex
                if (curMediaIdx >= 0 && player.mediaItemCount > curMediaIdx + 1) {
                    player.removeMediaItems(curMediaIdx + 1, player.mediaItemCount)
                }
                player.addMediaItem(mediaItem)
                Log.d(LOG_TAG, "Preloaded next queued video for gapless transition: ${nextInfo.title}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(LOG_TAG, "Preload of next queued video failed: ${e.message}")
                preloadedQueueIndex = null
            } finally {
                releaseResolutionLocks()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun acquireResolutionLocks() {
        try {
            if (resolveWakeLock == null) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                resolveWakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SelectTube:StreamResolve")
                    ?.apply { setReferenceCounted(false) }
            }
            resolveWakeLock?.let { wl ->
                if (!wl.isHeld) wl.acquire(60_000L)
            }
        } catch (_: Throwable) {
            // Non-fatal
        }

        try {
            if (resolveWifiLock == null) {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                resolveWifiLock = wm?.createWifiLock(mode, "SelectTube:WifiResolve")
                    ?.apply { setReferenceCounted(false) }
            }
            resolveWifiLock?.let { wfl ->
                if (!wfl.isHeld) wfl.acquire()
            }
        } catch (_: Throwable) {
            // Non-fatal
        }
    }

    private fun releaseResolutionLocks() {
        try {
            resolveWakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Throwable) {
            // Non-fatal
        }
        try {
            resolveWifiLock?.let { if (it.isHeld) it.release() }
        } catch (_: Throwable) {
            // Non-fatal
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        player.setPlaybackSpeed(clamped)
        _playbackState.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSkipSilenceEnabled(enabled: Boolean) {
        player.skipSilenceEnabled = enabled
        _playbackState.update { it.copy(skipSilenceEnabled = enabled) }
    }

    fun setStableVolumeEnabled(enabled: Boolean) {
        stableVolumeProcessor.enabled = enabled
        audioPrefs.edit().putBoolean(KEY_STABLE_VOLUME_ENABLED, enabled).apply()
        _playbackState.update { it.copy(stableVolumeEnabled = enabled) }
    }

    fun setBackgroundOnly(enabled: Boolean) {
        if (_playbackState.value.isBackgroundOnly == enabled) return
        _playbackState.update { it.copy(isBackgroundOnly = enabled) }
        setVideoTrackDisabled(shouldDisableVideoTrack(isAppInBackground, enabled))
    }

    /**
     * Unified Background Audio button action:
     * - If not yet in background-only mode, switches into background mode and ensures playback is running.
     * - If already in background-only mode, toggles play/pause directly without leaving background mode.
     */
    fun toggleBackgroundAudioPlayback() {
        if (!_playbackState.value.isBackgroundOnly) {
            setBackgroundOnly(true)
            if (_playbackState.value.isEnded) {
                replay()
            } else if (!player.isPlaying) {
                player.play()
                startPlaybackService()
            }
        } else {
            togglePlayPause()
        }
    }

    fun setAppInBackground(inBackground: Boolean) {
        if (isAppInBackground == inBackground) return
        isAppInBackground = inBackground
        setVideoTrackDisabled(
            shouldDisableVideoTrack(isAppInBackground, _playbackState.value.isBackgroundOnly),
        )
    }

    private fun setVideoTrackDisabled(disabled: Boolean) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, disabled)
            .build()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
        _playbackState.update { it.copy(currentPositionMs = positionMs, isEnded = false) }
    }

    fun seekForward(deltaMs: Long = 10_000L) {
        val newPos = (player.currentPosition + deltaMs).coerceAtMost(player.duration.coerceAtLeast(0L))
        seekTo(newPos)
    }

    fun seekBackward(deltaMs: Long = 10_000L) {
        val newPos = (player.currentPosition - deltaMs).coerceAtLeast(0L)
        seekTo(newPos)
    }

    fun setQuality(quality: String) {
        val currentInfo = currentPlaybackInfo ?: return
        val currentAudio = _playbackState.value.audioTrack
        val newStream = streamResolver.resolveQuality(currentInfo.originalUrl, quality, currentAudio) ?: return

        val qualityLabel = when (newStream) {
            is PlayableStream.Adaptive -> newStream.videoQuality
            is PlayableStream.Progressive -> newStream.quality
        }
        val audioLabel = when (newStream) {
            is PlayableStream.Adaptive -> newStream.audioTrack ?: currentAudio
            is PlayableStream.Progressive -> currentAudio
        }

        val newInfo = currentInfo.copy(stream = newStream, audioTrack = audioLabel)
        currentPlaybackInfo = newInfo
        streamMap[newInfo.videoId] = newStream

        val currentPos = player.currentPosition
        val wasPlaying = player.isPlaying

        val metadata = MediaMetadata.Builder()
            .setTitle(newInfo.title)
            .setArtist(newInfo.channelName)
            .setArtworkUri(newInfo.thumbnailUrl?.let { Uri.parse(it) })
            .build()
        player.setPlaylistMetadata(metadata)

        val selectedSub = _playbackState.value.selectedSubtitle?.let { name ->
            newInfo.availableSubtitles.firstOrNull { it.displayName == name }
        }
        val subtitleConfigs = if (selectedSub != null) {
            listOf(
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(selectedSub.url))
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(selectedSub.languageCode)
                    .setLabel(selectedSub.displayName)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            )
        } else {
            emptyList()
        }

        val mediaItem = MediaItem.Builder()
            .setMediaId(newInfo.videoId)
            .setUri(Uri.parse(newInfo.originalUrl))
            .setMediaMetadata(metadata)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()

        player.setMediaItem(mediaItem, currentPos)
        player.prepare()
        if (wasPlaying) {
            player.play()
        }

        _playbackState.update {
            it.copy(
                playbackInfo = newInfo,
                videoQuality = qualityLabel,
                audioTrack = audioLabel,
            )
        }
    }

    fun setAudioTrack(trackName: String) {
        val currentInfo = currentPlaybackInfo ?: return
        val currentQuality = _playbackState.value.videoQuality
        val newStream = streamResolver.resolveAudioTrack(currentInfo.originalUrl, trackName, currentQuality) ?: return

        val newInfo = currentInfo.copy(stream = newStream, audioTrack = trackName)
        currentPlaybackInfo = newInfo
        streamMap[newInfo.videoId] = newStream

        val qualityLabel = when (newStream) {
            is PlayableStream.Adaptive -> newStream.videoQuality
            is PlayableStream.Progressive -> newStream.quality
        }

        val currentPos = player.currentPosition
        val wasPlaying = player.isPlaying

        val metadata = MediaMetadata.Builder()
            .setTitle(newInfo.title)
            .setArtist(newInfo.channelName)
            .setArtworkUri(newInfo.thumbnailUrl?.let { Uri.parse(it) })
            .build()
        player.setPlaylistMetadata(metadata)

        val selectedSub = _playbackState.value.selectedSubtitle?.let { name ->
            newInfo.availableSubtitles.firstOrNull { it.displayName == name }
        }
        val subtitleConfigs = if (selectedSub != null) {
            listOf(
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(selectedSub.url))
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(selectedSub.languageCode)
                    .setLabel(selectedSub.displayName)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
            )
        } else {
            emptyList()
        }

        val mediaItem = MediaItem.Builder()
            .setMediaId(newInfo.videoId)
            .setUri(Uri.parse(newInfo.originalUrl))
            .setMediaMetadata(metadata)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()

        player.setMediaItem(mediaItem, currentPos)
        player.prepare()
        if (wasPlaying) {
            player.play()
        }

        _playbackState.update {
            it.copy(
                playbackInfo = newInfo,
                videoQuality = qualityLabel,
                audioTrack = trackName,
            )
        }
    }

    fun setSubtitle(subtitleName: String?) {
        val currentInfo = currentPlaybackInfo ?: return
        val currentPos = player.currentPosition
        val wasPlaying = player.isPlaying
        val metadata = player.mediaMetadata

        if (subtitleName == null) {
            val mediaItem = MediaItem.Builder()
                .setMediaId(currentInfo.videoId)
                .setUri(Uri.parse(currentInfo.originalUrl))
                .setMediaMetadata(metadata)
                .setSubtitleConfigurations(emptyList())
                .build()

            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                .build()

            player.setMediaItem(mediaItem, currentPos)
            player.prepare()
            if (wasPlaying) {
                player.play()
            }

            _playbackState.update { it.copy(selectedSubtitle = null, userError = null) }
            return
        }

        val targetSub = currentInfo.availableSubtitles.firstOrNull { it.displayName == subtitleName } ?: return

        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(targetSub.url))
            .setMimeType(MimeTypes.TEXT_VTT)
            .setLanguage(targetSub.languageCode)
            .setLabel(targetSub.displayName)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val mediaItem = MediaItem.Builder()
            .setMediaId(currentInfo.videoId)
            .setUri(Uri.parse(currentInfo.originalUrl))
            .setMediaMetadata(metadata)
            .setSubtitleConfigurations(listOf(subtitleConfig))
            .build()

        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .apply {
                if (targetSub.languageCode.isNotBlank()) {
                    setPreferredTextLanguage(targetSub.languageCode)
                }
            }
            .build()

        player.setMediaItem(mediaItem, currentPos)
        player.prepare()
        if (wasPlaying) {
            player.play()
        }

        _playbackState.update { it.copy(selectedSubtitle = subtitleName, userError = null) }
    }

    private fun handlePlayerError(error: PlaybackException) {
        Log.e(LOG_TAG, "ExoPlayer error: ${error.message}, errorCode=${error.errorCode}", error)
        val cause = error.cause

        val isSubtitleError = (error is ExoPlaybackException && (
            error.type == ExoPlaybackException.TYPE_RENDERER &&
            error.rendererFormat?.sampleMimeType?.contains("vtt", ignoreCase = true) == true
        )) || (
            _playbackState.value.selectedSubtitle != null && (
                error.message?.contains("subtitle", ignoreCase = true) == true ||
                error.message?.contains("Legacy decoding", ignoreCase = true) == true
            )
        )

        if (isSubtitleError && _playbackState.value.selectedSubtitle != null) {
            Log.w(LOG_TAG, "Subtitle track failed to decode; turning off subtitle so video continues smoothly.")
            setSubtitle(null)
            return
        }

        val httpCode = (cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode
        val is403 = httpCode == 403 ||
            (httpCode == null && error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS) ||
            error.message?.contains("403") == true ||
            cause?.message?.contains("403") == true

        // If an IO/HTTP error happens right at the end of a video (e.g. tail chunk EOF),
        // advance cleanly to the next queued video or show the ended Replay state instead of "Source error".
        val dur = player.duration
        val pos = player.currentPosition
        val isAtVideoEnd = dur > 0L && pos >= (dur - 5_000L).coerceAtLeast(0L)
        val isEndIoOrHttpError = is403 ||
            httpCode == 416 ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
        if (isAtVideoEnd && isEndIoOrHttpError) {
            if (_sleepTimer.value.isActive && _sleepTimer.value.isEndOfVideo) {
                cancelSleepTimer()
                player.pause()
                _playbackState.update {
                    it.copy(
                        isEnded = true,
                        isPlaying = false,
                        isBuffering = false,
                        isResolving = false,
                        userError = null,
                        currentPositionMs = dur,
                    )
                }
                return
            }
            if (_currentQueueIndex.value in 0 until (_queue.value.size - 1)) {
                Log.w(LOG_TAG, "IO/HTTP error at end of video (pos=$pos, dur=$dur); advancing to next video in queue.")
                scope.launch {
                    playNextFromQueue()
                }
                return
            }
            Log.w(LOG_TAG, "IO/HTTP error at end of final video (pos=$pos, dur=$dur); marking playback ended.")
            player.pause()
            _playbackState.update {
                it.copy(
                    isEnded = true,
                    isPlaying = false,
                    isBuffering = false,
                    isResolving = false,
                    userError = null,
                    currentPositionMs = dur,
                )
            }
            return
        }

        val isRecoverableMidVideoError = is403 ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED

        if (isRecoverableMidVideoError && sourceRetryCount < 2 && currentPlaybackInfo != null) {
            sourceRetryCount++
            hasRetriedExpiration = true
            val resumePosition = player.currentPosition.coerceAtLeast(_playbackState.value.currentPositionMs)
            netRequestCount.set(0)
            Log.w(LOG_TAG, "Mid-video IO/Source error (attempt $sourceRetryCount, code=${error.errorCode}); re-resolving at $resumePosition ms.")
            scope.launch {
                try {
                    _playbackState.update { it.copy(isBuffering = true, userError = null) }
                    val freshInfo = streamResolver.reResolve(currentPlaybackInfo!!)
                    currentPlaybackInfo = freshInfo
                    resolvedInfoMap[freshInfo.videoId] = freshInfo
                    val metadata = MediaMetadata.Builder()
                        .setTitle(freshInfo.title)
                        .setArtist(freshInfo.channelName)
                        .setArtworkUri(freshInfo.thumbnailUrl?.let { Uri.parse(it) })
                        .build()
                    player.setPlaylistMetadata(metadata)

                    // Update map entry
                    streamMap[freshInfo.videoId] = freshInfo.stream

                    val freshMediaItem = MediaItem.Builder()
                        .setMediaId(freshInfo.videoId)
                        .setUri(Uri.parse(freshInfo.originalUrl))
                        .setMediaMetadata(metadata)
                        .build()

                    player.setMediaItem(freshMediaItem, resumePosition)
                    player.prepare()
                    player.play()

                    _playbackState.update {
                        it.copy(
                            playbackInfo = freshInfo,
                            isResolving = false,
                            userError = null,
                        )
                    }
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Failed to renew expired stream", e)
                    val translated = ErrorTranslator.translate(e, ErrorContext.PLAYBACK)
                    _playbackState.update {
                        it.copy(
                            isResolving = false,
                            isBuffering = false,
                            userError = if (translated.kind == ErrorKind.GENERIC) {
                                UserFacingError(
                                    title = "Stream Expired",
                                    message = "This video stream expired and couldn't be renewed. Tap Retry to reload.",
                                    kind = ErrorKind.NETWORK,
                                    canRetry = true,
                                )
                            } else {
                                translated
                            },
                        )
                    }
                }
            }
        } else {
            val userFacingError = when {
                is403 -> UserFacingError(
                    title = "Stream Expired",
                    message = "This video stream expired. Tap Retry to reload.",
                    kind = ErrorKind.NETWORK,
                    canRetry = true,
                )
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    UserFacingError(
                        title = "Connection Lost",
                        message = "Couldn't connect right now. Check your internet connection and try again.",
                        kind = ErrorKind.NETWORK,
                        canRetry = true,
                    )
                else -> ErrorTranslator.translate(error, ErrorContext.PLAYBACK)
            }
            _playbackState.update {
                it.copy(
                    userError = userFacingError,
                    isResolving = false,
                    isBuffering = false,
                )
            }
        }
    }

    private fun ensureMediaControllerConnected() {
        if (controllerFuture == null) {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            controllerFuture = future
            future.addListener({
                try {
                    mediaController = future.get()
                    Log.d(LOG_TAG, "MediaController connected: $mediaController")
                } catch (e: Exception) {
                    Log.e(LOG_TAG, "Failed to connect MediaController", e)
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    private fun startPlaybackService() {
        ensureMediaControllerConnected()
        try {
            val intent = Intent(context, PlaybackService::class.java)
            // startForegroundService is required so the service can call startForeground()
            // within Android's 10-second window. Using plain startService() leaves the
            // service in the background, so the media notification is never posted.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: IllegalStateException) {
            // Android 12+ restricts FGS start from the background.
            // This call is always triggered by a foreground user tap, so this should not
            // happen, but catch defensively.
        } catch (e: Exception) {
            // Catch other unexpected platform security/runtime exceptions.
        }
    }
}
