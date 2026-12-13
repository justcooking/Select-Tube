package com.selecttube.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.selecttube.app.config.ChannelConfig
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTextStyles
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.hairlineBorder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Serene, watchmaker-inspired precision countdown ring for Select Tube's
 * 2-hour cooling-off period. Turns intentional friction into a signature feature.
 */
@Composable
fun CoolingOffCountdownRing(
    remainingMs: Long,
    totalMs: Long = ChannelConfig.ACTIVATION_DELAY_MS,
    caption: String = "COOLING OFF",
    diameter: Dp = 148.dp,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val safeTotal = totalMs.coerceAtLeast(1L)
    val elapsedFraction = (1f - (remainingMs.coerceIn(0L, safeTotal).toFloat() / safeTotal.toFloat()))
        .coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue   = elapsedFraction,
        animationSpec = SelectTubeMotion.gentleSpring(),
        label         = "coolingOffSweep",
    )
    val formatted = formatCoolingOffClock(remainingMs)

    Box(
        modifier = modifier
            .size(diameter)
            .semantics(mergeDescendants = true) {
                contentDescription = "$caption, unlocks in $formatted"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 3.dp.toPx()
            val tickOuter = size.minDimension / 2f
            val tickInnerMinor = tickOuter - 4.dp.toPx()
            val tickInnerMajor = tickOuter - 7.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)

            // 60 subtle watchmaker perimeter ticks
            for (i in 0 until 60) {
                val angleRad = ((i * 6.0) - 90.0) * (PI / 180.0)
                val isMajor = i % 5 == 0
                val inner = if (isMajor) tickInnerMajor else tickInnerMinor
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                drawLine(
                    color       = if (isMajor) colors.hairlineStrong else colors.hairline,
                    start       = Offset(center.x + inner * cosA, center.y + inner * sinA),
                    end         = Offset(center.x + tickOuter * cosA, center.y + tickOuter * sinA),
                    strokeWidth = if (isMajor) 1.2.dp.toPx() else 0.75.dp.toPx(),
                    cap         = StrokeCap.Round,
                )
            }

            // Inner precision progress ring
            val inset = 13.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Track
            drawArc(
                color      = colors.hairlineStrong,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter  = false,
                topLeft    = topLeft,
                size       = arcSize,
                style      = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Elapsed sweep in warm bone
            if (animatedProgress > 0.005f) {
                drawArc(
                    color      = colors.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter  = false,
                    topLeft    = topLeft,
                    size       = arcSize,
                    style      = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text      = formatted,
                style     = SelectTubeTextStyles.TelemetryReadout,
                color     = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text      = caption,
                style     = SelectTubeTextStyles.SectionHeader,
                color     = colors.textMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Compact inline pill with a micro countdown ring + monospace time remaining.
 * Drops directly into pending channel / playlist rows in Settings and ChannelScreen.
 */
@Composable
fun CoolingOffBadgeRing(
    remainingLabel: String,
    progressFraction: Float? = null,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val parsedFraction = progressFraction ?: estimateProgressFromLabel(remainingLabel)
    val animatedProgress by animateFloatAsState(
        targetValue   = parsedFraction.coerceIn(0.04f, 1f),
        animationSpec = SelectTubeMotion.gentleSpring(),
        label         = "coolingOffBadgeSweep",
    )
    val badgeShape = RoundedCornerShape(SelectTubeRadius.Badge)

    Surface(
        shape    = badgeShape,
        color    = colors.surface2,
        modifier = modifier
            .hairlineBorder(shape = badgeShape, color = colors.hairlineStrong)
            .semantics(mergeDescendants = true) {
                contentDescription = "Cooling off, unlocks in $remainingLabel"
            },
    ) {
        Row(
            modifier          = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val stroke = 1.6.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color      = colors.hairlineStrong,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter  = false,
                    topLeft    = Offset(pad, pad),
                    size       = arcSize,
                    style      = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color      = colors.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter  = false,
                    topLeft    = Offset(pad, pad),
                    size       = arcSize,
                    style      = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text  = remainingLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textPrimary,
            )
        }
    }
}

internal fun formatCoolingOffClock(remainingMs: Long): String {
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun estimateProgressFromLabel(label: String): Float {
    val h = Regex("""(\d+)\s*h""").find(label)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    val m = Regex("""(\d+)\s*m""").find(label)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    val s = Regex("""(\d+)\s*s""").find(label)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    val remainingMs = ((h * 3600L) + (m * 60L) + s) * 1000L
    val totalMs = ChannelConfig.ACTIVATION_DELAY_MS.coerceAtLeast(1L)
    return if (remainingMs <= 0L) 0.5f else (1f - (remainingMs.toFloat() / totalMs.toFloat())).coerceIn(0.04f, 1f)
}

@SelectTubePreviews
@Composable
private fun CoolingOffCountdownRingPreview() {
    SelectTubeTheme {
        Surface(color = SelectTubeTheme.colors.surface0) {
            Column(
                modifier            = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CoolingOffCountdownRing(
                    remainingMs = 4_920_000L, // 1h 22m remaining of 2h
                )
                CoolingOffBadgeRing(remainingLabel = "1h 22m")
            }
        }
    }
}
