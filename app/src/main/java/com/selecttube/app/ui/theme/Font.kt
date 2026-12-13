package com.selecttube.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.selecttube.app.R

val FontFamily.Companion.Inter: FontFamily
    get() = InterFontFamily

/**
 * Precision monospace family for telemetry: video durations, chapter indices,
 * playback speeds, and cooling-off countdowns.
 *
 * Uses system Monospace out of the box; drop `jetbrains_mono_regular.ttf` and
 * `jetbrains_mono_medium.ttf` into `res/font/` and swap the definition below
 * to bundle JetBrains Mono natively.
 */
val FontFamily.Companion.Mono: FontFamily
    get() = MonoFontFamily

private val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val MonoFontFamily: FontFamily = FontFamily.Monospace
