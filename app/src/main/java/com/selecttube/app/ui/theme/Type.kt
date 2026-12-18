package com.selecttube.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Inter for calm editorial prose & UI; Mono + tabular figures (tnum) for precision telemetry.
val Typography = Typography(
    // ── Display (aligned to bundled Inter weights — no missing W300 fallback) ─
    displayLarge = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Normal,
        fontSize      = 52.sp,
        lineHeight    = 58.sp,
        letterSpacing = (-0.5).sp,
    ),
    displayMedium = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Normal,
        fontSize      = 40.sp,
        lineHeight    = 46.sp,
        letterSpacing = (-0.25).sp,
    ),
    displaySmall = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Medium,
        fontSize      = 32.sp,
        lineHeight    = 38.sp,
        letterSpacing = (-0.25).sp,
    ),

    // ── Headline ───────────────────────────────────────────────────────────
    headlineLarge = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 28.sp,
        lineHeight    = 34.sp,
        letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 24.sp,
        lineHeight    = 30.sp,
        letterSpacing = (-0.15).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 20.sp,
        lineHeight    = 26.sp,
        letterSpacing = 0.sp,
    ),

    // ── Title ──────────────────────────────────────────────────────────────
    titleLarge = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.SemiBold,
        fontSize      = 19.sp,
        lineHeight    = 25.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Medium,
        fontSize      = 16.sp,
        lineHeight    = 22.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Medium,
        fontSize      = 14.sp,
        lineHeight    = 20.sp,
        letterSpacing = 0.sp,
    ),

    // ── Body ───────────────────────────────────────────────────────────────
    bodyLarge = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Normal,
        fontSize      = 15.sp,
        lineHeight    = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Normal,
        fontSize      = 14.sp,
        lineHeight    = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily    = FontFamily.Inter,
        fontWeight    = FontWeight.Normal,
        fontSize      = 12.sp,
        lineHeight    = 16.sp,
        letterSpacing = 0.1.sp,
    ),

    // ── Label (Mono + tabular nums for precision telemetry) ────────────────
    labelLarge = TextStyle(
        fontFamily          = FontFamily.Inter,
        fontWeight          = FontWeight.Medium,
        fontSize            = 14.sp,
        lineHeight          = 20.sp,
        letterSpacing       = 0.1.sp,
        fontFeatureSettings = "tnum",
    ),
    labelMedium = TextStyle(
        fontFamily          = FontFamily.Mono,
        fontWeight          = FontWeight.Medium,
        fontSize            = 12.sp,
        lineHeight          = 16.sp,
        letterSpacing       = 0.4.sp,
        fontFeatureSettings = "tnum",
    ),
    labelSmall = TextStyle(
        fontFamily          = FontFamily.Mono,
        fontWeight          = FontWeight.Medium,
        fontSize            = 11.sp,
        lineHeight          = 14.sp,
        letterSpacing       = 0.4.sp,
        fontFeatureSettings = "tnum",
    ),
)

/**
 * Editorial & hardware-telemetry text styles outside the standard M3 slots.
 */
object SelectTubeTextStyles {
    /** Compact UI label for category and menu text. */
    val Label = TextStyle(
        fontFamily          = FontFamily.Inter,
        fontWeight          = FontWeight.Medium,
        fontSize            = 12.sp,
        lineHeight          = 16.sp,
        letterSpacing       = 0.1.sp,
        fontFeatureSettings = "tnum",
    )

    /** Quiet tracked-out uppercase feed/section divider: `TODAY · 3 NEW`. */
    val SectionHeader = TextStyle(
        fontFamily          = FontFamily.Mono,
        fontWeight          = FontWeight.Medium,
        fontSize            = 11.sp,
        lineHeight          = 14.sp,
        letterSpacing       = 1.4.sp,
        fontFeatureSettings = "tnum",
    )

    /** High-precision numeric readout for playback speed (`1.45×`) & timers. */
    val TelemetryReadout = TextStyle(
        fontFamily          = FontFamily.Mono,
        fontWeight          = FontWeight.SemiBold,
        fontSize            = 18.sp,
        lineHeight          = 22.sp,
        letterSpacing       = 0.2.sp,
        fontFeatureSettings = "tnum",
    )

    /** Large precision countdown for the 2-hour cooling-off ring. */
    val CountdownDisplay = TextStyle(
        fontFamily          = FontFamily.Mono,
        fontWeight          = FontWeight.Medium,
        fontSize            = 28.sp,
        lineHeight          = 32.sp,
        letterSpacing       = (-0.5).sp,
        fontFeatureSettings = "tnum",
    )
}
