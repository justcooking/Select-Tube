package com.selecttube.app.data.repository

data class WatchProgress(
    val positionMs: Long,
    val durationMs: Long,
    val fraction: Float,
    val isWatched: Boolean,
) {
    val resumePositionMs: Long
        get() = if (isWatched) 0L else positionMs
}

fun calculateWatchProgress(positionMs: Long, durationMs: Long): WatchProgress {
    val fraction = if (durationMs > 0L) {
        (positionMs.coerceAtLeast(0L).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    return WatchProgress(
        positionMs = positionMs.coerceAtLeast(0L),
        durationMs = durationMs.coerceAtLeast(0L),
        fraction = fraction,
        isWatched = fraction >= 0.90f,
    )
}
