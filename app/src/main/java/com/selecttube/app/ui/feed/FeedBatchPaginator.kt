package com.selecttube.app.ui.feed

import com.selecttube.app.data.youtube.VideoFeedItem
import kotlin.random.Random

class FeedBatchPaginator(
    private val random: Random = Random.Default,
) {
    private var channelIds: List<String> = emptyList()
    private var sessionKey: String = ""
    private var nextChannelIndex: Int = 0
    private var lastDisplayedChannelId: String? = null
    private val exhaustedChannels = mutableSetOf<String>()
    private val seenVideoIds = mutableSetOf<String>()
    private val bufferedVideos = ArrayDeque<VideoFeedItem>()

    fun reset(sessionKey: String, channelIds: List<String>) {
        this.sessionKey = sessionKey
        this.channelIds = channelIds.distinct().shuffled(random)
        nextChannelIndex = 0
        lastDisplayedChannelId = null
        exhaustedChannels.clear()
        seenVideoIds.clear()
        bufferedVideos.clear()
    }

    fun selectLatest(
        items: List<VideoFeedItem>,
        limit: Int,
        maxPerChannel: Int,
    ): List<VideoFeedItem> {
        if (limit <= 0 || maxPerChannel <= 0) return emptyList()

        val uniqueItems = items.distinctBy { it.videoId }
            .filter { it.videoId.isNotBlank() }
            .sortedByDescending { it.uploadTimestamp }
        val channelCounts = mutableMapOf<String, Int>()
        return uniqueItems.filter { item ->
            val count = channelCounts[item.channelId] ?: 0
            if (count >= maxPerChannel) {
                false
            } else {
                channelCounts[item.channelId] = count + 1
                true
            }
        }.take(limit)
    }

    fun enqueuePriority(items: List<VideoFeedItem>) {
        items.forEach { item ->
            if (item.videoId.isNotBlank() && seenVideoIds.add(item.videoId)) {
                bufferedVideos.addLast(item)
            }
        }
    }

    fun nextChannels(limit: Int): List<String> {
        if (limit <= 0 || channelIds.isEmpty()) return emptyList()
        val selected = mutableListOf<String>()
        var scanned = 0
        while (scanned < channelIds.size && selected.size < limit) {
            val channelId = channelIds[nextChannelIndex]
            nextChannelIndex = (nextChannelIndex + 1) % channelIds.size
            scanned++
            if (channelId !in exhaustedChannels) selected += channelId
        }
        return selected
    }

    fun markExhausted(channelId: String) {
        exhaustedChannels += channelId
    }

    fun append(items: List<VideoFeedItem>) {
        val unique = items.filter { item ->
            item.videoId.isNotBlank() && seenVideoIds.add(item.videoId)
        }.shuffled(random).toMutableList()
        var previousChannel = bufferedVideos.lastOrNull()?.channelId ?: lastDisplayedChannelId
        while (unique.isNotEmpty()) {
            val nextIndex = unique.indexOfFirst { it.channelId != previousChannel }
                .takeIf { it >= 0 } ?: 0
            val next = unique.removeAt(nextIndex)
            bufferedVideos.addLast(next)
            previousChannel = next.channelId
        }
    }

    fun takeVideos(limit: Int): List<VideoFeedItem> = buildList {
        repeat(limit.coerceAtLeast(0)) {
            val video = bufferedVideos.removeFirstOrNull() ?: return@buildList
            add(video)
            lastDisplayedChannelId = video.channelId
        }
    }

    fun isBufferEmpty(): Boolean = bufferedVideos.isEmpty()

    fun isExhausted(): Boolean =
        channelIds.isEmpty() || (exhaustedChannels.containsAll(channelIds) && bufferedVideos.isEmpty())

    fun activeSessionKey(): String = sessionKey
}
