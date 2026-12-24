package com.selecttube.app.ui.common

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class ErrorKind {
    UPCOMING,    // Scheduled premiere / upcoming livestream (calm clock icon)
    UNAVAILABLE, // Private, deleted, removed
    RESTRICTED,  // Members-only, age-restricted, geo-blocked
    NETWORK,     // Offline, DNS, timeout, 403/503
    GENERIC,     // Clean context-aware fallback
}

enum class ErrorContext {
    PLAYBACK,
    CHANNEL,
    PLAYLIST,
    SEARCH,
    UPDATE,
    LINK,
}

data class UserFacingError(
    val title: String,
    val message: String,
    val kind: ErrorKind = ErrorKind.GENERIC,
    val canRetry: Boolean = true,
)

object ErrorTranslator {

    private val quotedCountdownRegex =
        Regex("\"([^\"]*(?:premieres|begins|starts|live)[^\"]*)\"", RegexOption.IGNORE_CASE)
    private val plainCountdownRegex =
        Regex("(Premieres in [^.\\n\"]+|Live event will begin in [^.\\n\"]+)", RegexOption.IGNORE_CASE)

    fun translate(
        throwable: Throwable?,
        context: ErrorContext = ErrorContext.PLAYBACK,
    ): UserFacingError {
        val (raw, hasNetworkCause, hasIoCause) = inspectThrowable(throwable)

        if (hasNetworkCause) {
            return networkError()
        }

        return translateMessage(raw, context, isIoError = hasIoCause)
    }

    fun translateMessage(
        rawMessage: String?,
        context: ErrorContext = ErrorContext.PLAYBACK,
        isIoError: Boolean = false,
    ): UserFacingError {
        val raw = rawMessage.orEmpty().trim()
        val lower = raw.lowercase()

        // 1. Scheduled Premiere / Upcoming Live
        if (
            "live_stream_offline" in lower ||
            "premieres in" in lower ||
            "live event will begin" in lower ||
            "scheduled for" in lower
        ) {
            val detail = extractPremiereDetail(raw)
            return UserFacingError(
                title = "Upcoming Premiere",
                message = detail ?: "This video hasn't premiered yet. Check back once it goes live.",
                kind = ErrorKind.UPCOMING,
                canRetry = true,
            )
        }

        // 2. Members-only / Paid content
        if (
            "join_membership" in lower ||
            "members-only" in lower ||
            "members only" in lower ||
            "requires payment" in lower ||
            "paid content" in lower
        ) {
            return UserFacingError(
                title = "Members-Only Video",
                message = "This video is only available to channel members.",
                kind = ErrorKind.RESTRICTED,
                canRetry = false,
            )
        }

        // 3. Age-restricted / Sign-in required
        if (
            "age_restricted" in lower ||
            "age-restricted" in lower ||
            "confirm your age" in lower ||
            "login_required" in lower ||
            "sign in to confirm" in lower
        ) {
            return UserFacingError(
                title = "Age-Restricted",
                message = "This video requires signing in to a YouTube account to verify age.",
                kind = ErrorKind.RESTRICTED,
                canRetry = false,
            )
        }

        // 4. Region-blocked
        if (
            "geo_restricted" in lower ||
            "not available in your country" in lower ||
            "blocked it in your country" in lower
        ) {
            return UserFacingError(
                title = "Unavailable in Your Region",
                message = "The uploader hasn't made this video available in your country.",
                kind = ErrorKind.RESTRICTED,
                canRetry = false,
            )
        }

        // 5. Private / Deleted / Unavailable
        if (
            "private_video" in lower ||
            "video_unavailable" in lower ||
            "private video" in lower ||
            "removed by the uploader" in lower ||
            "this video is unavailable" in lower ||
            "account associated with this video has been terminated" in lower
        ) {
            return UserFacingError(
                title = "Video Unavailable",
                message = "This video is private or no longer available.",
                kind = ErrorKind.UNAVAILABLE,
                canRetry = false,
            )
        }

        // 6. Network / Connection / HTTP throttling
        if (
            isIoError ||
            "unable to resolve host" in lower ||
            "failed to connect" in lower ||
            "connection refused" in lower ||
            "network is unreachable" in lower ||
            "timed out" in lower ||
            "sockettimeout" in lower ||
            "http 403" in lower ||
            "http 503" in lower ||
            "status code 403" in lower ||
            "status code 503" in lower
        ) {
            return networkError()
        }

        // 7. Clean context-aware fallback (never leak raw exception / stack jargon)
        return when (context) {
            ErrorContext.PLAYBACK -> UserFacingError(
                title = "Can't Play Video",
                message = "Something went wrong while loading this video. Try again in a moment.",
                kind = ErrorKind.GENERIC,
                canRetry = true,
            )
            ErrorContext.CHANNEL -> UserFacingError(
                title = "Couldn't Load Channel",
                message = "Unable to load this channel right now. Check your connection and try again.",
                kind = ErrorKind.GENERIC,
                canRetry = true,
            )
            ErrorContext.PLAYLIST -> UserFacingError(
                title = "Couldn't Load Playlist",
                message = "This playlist may be private, unavailable, or temporarily unreachable.",
                kind = ErrorKind.GENERIC,
                canRetry = true,
            )
            ErrorContext.SEARCH -> UserFacingError(
                title = "Search Failed",
                message = "Couldn't complete the search right now. Check your connection and try again.",
                kind = ErrorKind.NETWORK,
                canRetry = true,
            )
            ErrorContext.UPDATE -> UserFacingError(
                title = "Update Failed",
                message = "Couldn't download the update right now. Try again later.",
                kind = ErrorKind.NETWORK,
                canRetry = true,
            )
            ErrorContext.LINK -> UserFacingError(
                title = "Couldn't Open Link",
                message = "That link couldn't be loaded. Make sure it's a valid, public YouTube link.",
                kind = ErrorKind.GENERIC,
                canRetry = false,
            )
        }
    }

    private fun extractPremiereDetail(raw: String): String? {
        val match = quotedCountdownRegex.find(raw)?.groupValues?.getOrNull(1)
            ?: plainCountdownRegex.find(raw)?.groupValues?.getOrNull(1)
            ?: return null

        val cleaned = match.trim().trimEnd('.')
        return when {
            cleaned.startsWith("Premieres ", ignoreCase = true) ->
                "This video ${cleaned.replaceFirstChar { it.lowercase() }}."
            else -> "$cleaned."
        }
    }

    private fun networkError() = UserFacingError(
        title = "Connection Issue",
        message = "Couldn't connect right now. Check your internet connection and try again.",
        kind = ErrorKind.NETWORK,
        canRetry = true,
    )

    private data class ThrowableInspection(
        val combinedMessage: String,
        val hasNetworkCause: Boolean,
        val hasIoCause: Boolean,
    )

    private fun inspectThrowable(throwable: Throwable?): ThrowableInspection {
        val parts = mutableListOf<String>()
        var hasNetwork = false
        var hasIo = false
        var current = throwable
        var depth = 0
        while (current != null && depth < 6) {
            if (current is UnknownHostException || current is SocketTimeoutException) {
                hasNetwork = true
            }
            if (current is IOException) {
                hasIo = true
            }
            current.message?.takeIf { it.isNotBlank() }?.let(parts::add)
            current = current.cause
            depth++
        }
        return ThrowableInspection(
            combinedMessage = parts.joinToString(" | "),
            hasNetworkCause = hasNetwork,
            hasIoCause = hasIo,
        )
    }
}
