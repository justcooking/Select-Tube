package com.selecttube.app.playback

import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import java.io.IOException

/**
 * Resilient chunked DataSource for YouTube googlevideo.com streams.
 *
 * Key guarantees:
 * - Parses exact total stream length from `&clen=` or `Content-Range` so ExoPlayer's MP4/WebM
 *   extractors have accurate seek tables and never read past EOF.
 * - Reads in ~1 MB `&range=start-end` chunks to avoid YouTube server-side throttling.
 * - Handles 0-byte 200 OK responses and HTTP 416 at EOF cleanly without throwing "Source error".
 * - Loops seamlessly across chunk boundaries inside [read] and retries transient chunk IO drops
 *   (up to [MAX_CHUNK_RETRIES] times) from the exact byte offset [currentPosition].
 */
class YoutubeChunkedDataSource(
    private val baseHttpDataSourceFactory: HttpDataSource.Factory,
    private val onRequestLogged: ((host: String, statusCode: Int, ttfbMs: Long) -> Unit)? = null,
) : BaseDataSource(/* isNetwork = */ true) {

    companion object {
        const val CHUNK_SIZE = 1024L * 1024L // ~1 MB chunk size
        private const val MAX_CHUNK_RETRIES = 2
        private val CONTENT_RANGE_TOTAL_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""")
    }

    private var currentDataSpec: DataSpec? = null
    private var isGoogleVideo: Boolean = false

    // State for non-googlevideo delegation
    private var delegateDataSource: DataSource? = null

    // State for googlevideo chunked playback
    private var currentChunkSource: HttpDataSource? = null
    private var currentPosition: Long = 0L
    private var knownTotalLength: Long = C.LENGTH_UNSET.toLong()
    private var totalBytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var bytesRemainingInCurrentChunk: Long = 0L
    private var bytesReadInCurrentChunk: Long = 0L
    private var requestedBytesInCurrentChunk: Long = 0L
    private var reachedStreamEofAfterChunk: Boolean = false
    private var opened: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        this.currentDataSpec = dataSpec
        transferInitializing(dataSpec)

        val uri = dataSpec.uri
        val host = uri.host.orEmpty()
        isGoogleVideo = host.contains("googlevideo.com")

        if (!isGoogleVideo) {
            val delegate = baseHttpDataSourceFactory.createDataSource()
            delegateDataSource = delegate
            val startTime = SystemClock.elapsedRealtime()
            try {
                val bytes = delegate.open(dataSpec)
                val ttfbMs = SystemClock.elapsedRealtime() - startTime
                val statusCode = (delegate as? HttpDataSource)?.responseCode ?: 200
                onRequestLogged?.invoke(host, statusCode, ttfbMs)
                opened = true
                transferStarted(dataSpec)
                return bytes
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                val ttfbMs = SystemClock.elapsedRealtime() - startTime
                onRequestLogged?.invoke(host, e.responseCode, ttfbMs)
                throw e
            } catch (e: Exception) {
                val ttfbMs = SystemClock.elapsedRealtime() - startTime
                onRequestLogged?.invoke(host, -1, ttfbMs)
                throw e
            }
        }

        currentPosition = dataSpec.position.coerceAtLeast(0L)
        knownTotalLength = parseContentLengthFromUri(uri)
        bytesRemainingInCurrentChunk = 0L
        bytesReadInCurrentChunk = 0L
        requestedBytesInCurrentChunk = 0L
        reachedStreamEofAfterChunk = false

        // If caller sought at or past exact EOF, report 0 bytes immediately without hitting the network.
        if (knownTotalLength != C.LENGTH_UNSET.toLong() && currentPosition >= knownTotalLength) {
            totalBytesRemaining = 0L
            reachedStreamEofAfterChunk = true
            opened = true
            transferStarted(dataSpec)
            return 0L
        }

        totalBytesRemaining = computeInitialBytesRemaining(dataSpec, knownTotalLength)

        val openedFirst = openNextChunk(isFirstChunk = true)

        opened = true
        transferStarted(dataSpec)

        if (!openedFirst) {
            totalBytesRemaining = 0L
            return 0L
        }

        // Recompute remaining bytes in case Content-Range revealed the exact total length.
        if (totalBytesRemaining == C.LENGTH_UNSET.toLong() && knownTotalLength != C.LENGTH_UNSET.toLong()) {
            totalBytesRemaining = (knownTotalLength - currentPosition).coerceAtLeast(0L)
        }

        return totalBytesRemaining
    }

    private fun openNextChunk(isFirstChunk: Boolean): Boolean {
        val originalDataSpec = currentDataSpec ?: return false
        val originalUri = originalDataSpec.uri

        if (totalBytesRemaining != C.LENGTH_UNSET.toLong() && totalBytesRemaining <= 0L) {
            reachedStreamEofAfterChunk = true
            return false
        }
        if (knownTotalLength != C.LENGTH_UNSET.toLong() && currentPosition >= knownTotalLength) {
            reachedStreamEofAfterChunk = true
            return false
        }

        val chunkStart = currentPosition
        var bytesToRequest = CHUNK_SIZE
        if (totalBytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesToRequest = minOf(bytesToRequest, totalBytesRemaining)
        }
        if (knownTotalLength != C.LENGTH_UNSET.toLong()) {
            val remainingInFile = (knownTotalLength - chunkStart).coerceAtLeast(0L)
            bytesToRequest = minOf(bytesToRequest, remainingInFile)
        }
        if (bytesToRequest <= 0L) {
            reachedStreamEofAfterChunk = true
            return false
        }

        val chunkEnd = chunkStart + bytesToRequest - 1L
        val chunkUri = buildChunkUri(originalUri, chunkStart, chunkEnd)

        var attempt = 0
        var lastError: IOException? = null

        while (attempt <= MAX_CHUNK_RETRIES) {
            closeCurrentChunk()
            val source = baseHttpDataSourceFactory.createDataSource()
            currentChunkSource = source

            val chunkDataSpec = originalDataSpec.buildUpon()
                .setUri(chunkUri)
                .setPosition(0)
                .setLength(C.LENGTH_UNSET.toLong())
                .build()

            val startTime = SystemClock.elapsedRealtime()
            try {
                val openResult = source.open(chunkDataSpec)
                val ttfbMs = SystemClock.elapsedRealtime() - startTime
                val statusCode = source.responseCode
                val host = chunkUri.host.orEmpty()
                onRequestLogged?.invoke(host, statusCode, ttfbMs)

                // Learn exact total file length from Content-Range header if clen wasn't present
                if (knownTotalLength == C.LENGTH_UNSET.toLong()) {
                    parseContentRangeTotal(source.responseHeaders)?.let { total ->
                        knownTotalLength = total
                    }
                }

                // googlevideo.com often returns HTTP 200 with Content-Length: 0 at EOF
                if (openResult == 0L) {
                    closeCurrentChunk()
                    bytesRemainingInCurrentChunk = 0L
                    reachedStreamEofAfterChunk = true
                    return false
                }

                requestedBytesInCurrentChunk = bytesToRequest
                bytesReadInCurrentChunk = 0L
                bytesRemainingInCurrentChunk = if (openResult != C.LENGTH_UNSET.toLong() && openResult > 0L) {
                    openResult
                } else {
                    bytesToRequest
                }

                if (openResult != C.LENGTH_UNSET.toLong() && openResult < bytesToRequest) {
                    reachedStreamEofAfterChunk = true
                }
                if (knownTotalLength != C.LENGTH_UNSET.toLong() && chunkEnd >= knownTotalLength - 1L) {
                    reachedStreamEofAfterChunk = true
                }
                return true
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                val ttfbMs = SystemClock.elapsedRealtime() - startTime
                val host = chunkUri.host.orEmpty()
                onRequestLogged?.invoke(host, e.responseCode, ttfbMs)
                closeCurrentChunk()

                // 416 (Range Not Satisfiable) at any non-zero offset means clean EOF
                if (e.responseCode == 416 && (!isFirstChunk || currentPosition > 0L)) {
                    bytesRemainingInCurrentChunk = 0L
                    reachedStreamEofAfterChunk = true
                    return false
                }

                // Do not retry permanent client errors (403 expired URL, 404, 410) — let PlayerManager re-resolve
                val isRetryableHttp = e.responseCode >= 500 || e.responseCode == 429 || e.responseCode == 408
                if (!isRetryableHttp || attempt >= MAX_CHUNK_RETRIES) {
                    throw e
                }
                lastError = e
            } catch (e: IOException) {
                val ttfbMs = SystemClock.elapsedRealtime() - startTime
                val host = chunkUri.host.orEmpty()
                onRequestLogged?.invoke(host, -1, ttfbMs)
                closeCurrentChunk()

                if (attempt >= MAX_CHUNK_RETRIES) {
                    throw e
                }
                lastError = e
            }

            attempt++
            try {
                Thread.sleep(150L * attempt)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw lastError ?: IOException("Chunk retry interrupted")
            }
        }

        throw lastError ?: IOException("Failed to open YouTube stream chunk")
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0

        if (!isGoogleVideo) {
            val bytesRead = delegateDataSource?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
            if (bytesRead > 0) {
                bytesTransferred(bytesRead)
            }
            return bytesRead
        }

        var readRetries = 0
        while (true) {
            if (totalBytesRemaining == 0L) {
                return C.RESULT_END_OF_INPUT
            }
            if (knownTotalLength != C.LENGTH_UNSET.toLong() && currentPosition >= knownTotalLength) {
                return C.RESULT_END_OF_INPUT
            }

            // Advance to next chunk when current chunk is exhausted
            if (bytesRemainingInCurrentChunk <= 0L) {
                if (reachedStreamEofAfterChunk) {
                    return C.RESULT_END_OF_INPUT
                }
                val openedNext = openNextChunk(isFirstChunk = false)
                if (!openedNext || bytesRemainingInCurrentChunk <= 0L) {
                    return C.RESULT_END_OF_INPUT
                }
            }

            val source = currentChunkSource ?: return C.RESULT_END_OF_INPUT
            val maxToRead = if (totalBytesRemaining != C.LENGTH_UNSET.toLong()) {
                minOf(length.toLong(), bytesRemainingInCurrentChunk, totalBytesRemaining).toInt()
            } else {
                minOf(length.toLong(), bytesRemainingInCurrentChunk).toInt()
            }
            if (maxToRead <= 0) {
                return C.RESULT_END_OF_INPUT
            }

            val bytesRead = try {
                source.read(buffer, offset, maxToRead)
            } catch (e: IOException) {
                // Recover from transient mid-chunk TCP reset by reopening from currentPosition
                closeCurrentChunk()
                bytesRemainingInCurrentChunk = 0L
                if (readRetries < MAX_CHUNK_RETRIES) {
                    readRetries++
                    try {
                        Thread.sleep(150L * readRetries)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw e
                    }
                    continue
                }
                throw e
            }

            if (bytesRead == C.RESULT_END_OF_INPUT) {
                val readShortOfChunk = bytesReadInCurrentChunk < requestedBytesInCurrentChunk
                closeCurrentChunk()
                bytesRemainingInCurrentChunk = 0L

                val hitKnownEnd = reachedStreamEofAfterChunk ||
                    totalBytesRemaining == 0L ||
                    (knownTotalLength != C.LENGTH_UNSET.toLong() && currentPosition >= knownTotalLength) ||
                    (knownTotalLength == C.LENGTH_UNSET.toLong() && readShortOfChunk)

                if (hitKnownEnd) {
                    reachedStreamEofAfterChunk = true
                    return C.RESULT_END_OF_INPUT
                }
                // Otherwise the server ended this chunk cleanly; loop to open the next chunk seamlessly
                continue
            }

            bytesRemainingInCurrentChunk -= bytesRead
            bytesReadInCurrentChunk += bytesRead
            currentPosition += bytesRead
            if (totalBytesRemaining != C.LENGTH_UNSET.toLong()) {
                totalBytesRemaining = (totalBytesRemaining - bytesRead).coerceAtLeast(0L)
            }

            bytesTransferred(bytesRead)
            return bytesRead
        }
    }

    override fun getUri(): Uri? {
        return if (isGoogleVideo) {
            currentChunkSource?.uri ?: currentDataSpec?.uri
        } else {
            delegateDataSource?.uri ?: currentDataSpec?.uri
        }
    }

    override fun getResponseHeaders(): Map<String, List<String>> {
        return if (isGoogleVideo) {
            currentChunkSource?.responseHeaders ?: emptyMap()
        } else {
            delegateDataSource?.responseHeaders ?: emptyMap()
        }
    }

    override fun close() {
        if (!isGoogleVideo) {
            delegateDataSource?.close()
            delegateDataSource = null
        } else {
            closeCurrentChunk()
        }
        if (opened) {
            opened = false
            transferEnded()
        }
    }

    private fun closeCurrentChunk() {
        try {
            currentChunkSource?.close()
        } catch (_: Exception) {
            // Ignore cleanup errors on already-broken sockets
        } finally {
            currentChunkSource = null
        }
    }

    private fun parseContentLengthFromUri(uri: Uri): Long {
        return uri.getQueryParameter("clen")
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
            ?: C.LENGTH_UNSET.toLong()
    }

    private fun parseContentRangeTotal(headers: Map<String, List<String>>): Long? {
        val headerValue = headers.entries
            .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
            ?.value
            ?.firstOrNull()
            ?: return null
        return CONTENT_RANGE_TOTAL_REGEX.find(headerValue)
            ?.groupValues
            ?.getOrNull(1)
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
    }

    private fun computeInitialBytesRemaining(dataSpec: DataSpec, totalLen: Long): Long {
        if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            return if (totalLen != C.LENGTH_UNSET.toLong()) {
                minOf(dataSpec.length, (totalLen - dataSpec.position).coerceAtLeast(0L))
            } else {
                dataSpec.length
            }
        }
        return if (totalLen != C.LENGTH_UNSET.toLong()) {
            (totalLen - dataSpec.position).coerceAtLeast(0L)
        } else {
            C.LENGTH_UNSET.toLong()
        }
    }

    private fun buildChunkUri(baseUri: Uri, start: Long, end: Long): Uri {
        var uriString = baseUri.toString()
            .replace(Regex("([?&])range=[^&]*(&|$)")) { match ->
                if (match.groupValues[1] == "?" && match.groupValues[2] == "&") "?"
                else if (match.groupValues[2] == "&") "&"
                else ""
            }
        if (uriString.endsWith("?") || uriString.endsWith("&")) {
            uriString = uriString.dropLast(1)
        }
        val separator = if (uriString.contains("?")) "&" else "?"
        return Uri.parse("$uriString${separator}range=$start-$end")
    }
}

/**
 * Factory for creating [YoutubeChunkedDataSource] instances.
 */
class YoutubeChunkedDataSourceFactory(
    private val baseHttpDataSourceFactory: HttpDataSource.Factory,
    private val onRequestLogged: ((host: String, statusCode: Int, ttfbMs: Long) -> Unit)? = null,
) : DataSource.Factory {
    override fun createDataSource(): DataSource {
        return YoutubeChunkedDataSource(baseHttpDataSourceFactory, onRequestLogged)
    }
}
