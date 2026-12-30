package com.selecttube.app.data.youtube

import android.util.Log
import com.selecttube.app.data.repository.ChannelRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Collections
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
    private val queueMutex = Mutex()
    private val queue = ArrayDeque<String>()
    private val queuedSet = HashSet<String>()
    private val failedThisSession = Collections.synchronizedSet(HashSet<String>())
    private val isRunning = AtomicBoolean(false)

    fun scheduleBackgroundSweep() {
        scope.launch {
            val unhydrated = try {
                channelRepository.getUnhydratedChannelIds()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to query unhydrated channels", e)
                return@launch
            }

            if (unhydrated.isEmpty()) return@launch

            queueMutex.withLock {
                for (id in unhydrated) {
                    if (id !in failedThisSession && queuedSet.add(id)) {
                        queue.addLast(id)
                    }
                }
            }
            startWorkerIfNeeded()
        }
    }

    fun prioritize(channelId: String) {
        if (channelId.isBlank() || channelId in failedThisSession) return
        scope.launch {
            queueMutex.withLock {
                if (queuedSet.contains(channelId)) {
                    queue.remove(channelId)
                } else {
                    queuedSet.add(channelId)
                }
                queue.addFirst(channelId)
            }
            startWorkerIfNeeded()
        }
    }

    private fun startWorkerIfNeeded() {
        if (!isRunning.compareAndSet(false, true)) return

        scope.launch {
            var consecutiveFailures = 0
            try {
                while (true) {
                    val nextId = queueMutex.withLock {
                        val id = queue.removeFirstOrNull()
                        if (id != null) queuedSet.remove(id)
                        id
                    } ?: break

                    if (nextId in failedThisSession) continue

                    val current = try {
                        channelRepository.getChannel(nextId)
                    } catch (_: Exception) {
                        null
                    }
                    if (current == null || !current.thumbnailUrl.isNullOrBlank()) {
                        continue
                    }

                    try {
                        val resolved = youTubeRepository.resolveChannel(nextId)
                        channelRepository.updateChannelMetadata(
                            channelId = nextId,
                            name = resolved.name,
                            thumbnailUrl = resolved.thumbnailUrl,
                        )
                        consecutiveFailures = 0
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to hydrate channel $nextId", e)
                        failedThisSession.add(nextId)
                        consecutiveFailures++

                        if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
                            Log.w(TAG, "Pausing channel hydration after $consecutiveFailures consecutive failures")
                            break
                        }

                        val backoffMs = BACKOFF_STEPS_MS.getOrElse(consecutiveFailures - 1) { BACKOFF_STEPS_MS.last() }
                        delay(backoffMs)
                        continue
                    }

                    delay(Random.nextLong(MIN_DELAY_MS, MAX_DELAY_MS))
                }
            } finally {
                isRunning.set(false)
            }
        }
    }

    companion object {
        private const val TAG = "ChannelHydrator"
        private const val MIN_DELAY_MS = 1_500L
        private const val MAX_DELAY_MS = 2_500L
        private const val MAX_CONSECUTIVE_FAILURES = 3
        private val BACKOFF_STEPS_MS = longArrayOf(30_000L, 120_000L, 600_000L)
    }
}
