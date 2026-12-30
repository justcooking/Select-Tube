package com.selecttube.app.data.youtube

import android.util.Log
import com.selecttube.app.data.repository.ChannelRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class ChannelHydrator @Inject constructor(
    private val channelRepository: ChannelRepository,
    private val youTubeRepository: YouTubeRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isRunning = AtomicBoolean(false)
    private val priorityQueue = ConcurrentLinkedDeque<String>()
    private val skippedThisSession: MutableSet<String> = Collections.newSetFromMap(ConcurrentHashMap())

    fun kickoff() {
        if (!isRunning.compareAndSet(false, true)) return
        scope.launch {
            try {
                runSweep()
            } finally {
                isRunning.set(false)
                if (priorityQueue.isNotEmpty()) {
                    kickoff()
                }
            }
        }
    }

    fun prioritize(channelId: String) {
        if (channelId.isBlank() || channelId in skippedThisSession) return
        priorityQueue.addFirst(channelId)
        kickoff()
    }

    private suspend fun runSweep() {
        var consecutiveFailures = 0

        while (true) {
            val nextId = pollNextChannelId() ?: break

            try {
                val existing = channelRepository.getChannel(nextId)
                if (existing == null || !existing.thumbnailUrl.isNullOrBlank()) {
                    continue
                }

                val resolved = youTubeRepository.resolveChannel(nextId)
                val hydratedName = resolved.name.ifBlank { existing.name }
                channelRepository.updateHydratedMetadata(
                    channelId = nextId,
                    name = hydratedName,
                    thumbnailUrl = resolved.thumbnailUrl,
                )
                if (resolved.thumbnailUrl.isNullOrBlank()) {
                    skippedThisSession.add(nextId)
                }
                consecutiveFailures = 0
                delay(Random.nextLong(MIN_DELAY_MS, MAX_DELAY_MS))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                consecutiveFailures++
                skippedThisSession.add(nextId)
                Log.w(TAG, "Hydration failed for $nextId (streak=$consecutiveFailures): ${e.message}")
                if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
                    break
                }
                val backoffMs = BACKOFF_STEPS_MS.getOrElse(consecutiveFailures - 1) { BACKOFF_STEPS_MS.last() }
                delay(backoffMs)
            }
        }
    }

    private suspend fun pollNextChannelId(): String? {
        while (true) {
            val prioritized = priorityQueue.pollFirst() ?: break
            if (prioritized !in skippedThisSession) return prioritized
        }
        return channelRepository.getUnhydratedChannelIds().firstOrNull { it !in skippedThisSession }
    }

    private companion object {
        const val TAG = "ChannelHydrator"
        const val MIN_DELAY_MS = 1_500L
        const val MAX_DELAY_MS = 2_500L
        const val MAX_CONSECUTIVE_FAILURES = 3
        val BACKOFF_STEPS_MS = longArrayOf(30_000L, 120_000L, 600_000L)
    }
}
