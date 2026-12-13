package com.selecttube.app.ui.player

import com.selecttube.app.playback.SleepTimerInfo
import java.util.Locale
import kotlin.math.round

internal fun formatPlayerTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

internal fun formatPlaybackSpeed(speed: Float): String {
    val rounded = round(speed * 100f) / 100f
    return when {
        rounded % 1.0f == 0f          -> "${rounded.toInt()}.0×"
        (rounded * 10f) % 1.0f == 0f  -> String.format(Locale.US, "%.1f×", rounded)
        else                          -> String.format(Locale.US, "%.2f×", rounded)
    }
}

internal fun formatSleepTimer(info: SleepTimerInfo): String {
    if (!info.isActive) return "Sleep"
    if (info.isEndOfVideo) return "End of video"
    val mins = (info.remainingSeconds / 60L).coerceAtLeast(0L)
    val secs = (info.remainingSeconds % 60L).coerceAtLeast(0L)
    return if (mins > 0L) "${mins}m" else "${secs}s"
}
