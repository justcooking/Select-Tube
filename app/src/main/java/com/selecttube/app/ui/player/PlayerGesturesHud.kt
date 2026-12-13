package com.selecttube.app.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.theme.SelectTubeMotion
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.hairlineBorder

/**
 * Frosted monochrome pill displayed at the top of the player viewport
 * while holding anywhere on the screen for 2× fast playback.
 */
@Composable
internal fun FastSpeedPillOverlay(
    visible: Boolean,
    speedLabel: String = "2.0×",
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible  = visible,
        enter    = fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = SelectTubeMotion.snappySpring()),
        exit     = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier,
    ) {
        val pillShape = RoundedCornerShape(SelectTubeRadius.Pill)
        Surface(
            shape    = pillShape,
            color    = Color(0xD909090B),
            modifier = Modifier.hairlineBorder(shape = pillShape, color = Color.White.copy(alpha = 0.22f)),
        ) {
            Row(
                modifier              = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector        = Icons.Default.FastForward,
                    contentDescription = null,
                    tint               = Color(0xFFF2F0EB),
                    modifier           = Modifier.size(15.dp),
                )
                Text(
                    text  = speedLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF2F0EB),
                )
            }
        }
    }
}

/**
 * Ultra-thin vertical hardware meter for left/right edge brightness & volume gestures.
 */
@Composable
internal fun EdgeMeterOverlay(
    visible: Boolean,
    fraction: Float,
    isVolume: Boolean,
    modifier: Modifier = Modifier,
) {
    val animatedFill by animateFloatAsState(
        targetValue   = fraction.coerceIn(0f, 1f),
        animationSpec = SelectTubeMotion.snappySpring(),
        label         = "edgeMeterFill",
    )

    AnimatedVisibility(
        visible  = visible,
        enter    = fadeIn(),
        exit     = fadeOut(),
        modifier = modifier,
    ) {
        val capsuleShape = RoundedCornerShape(SelectTubeRadius.Pill)
        Surface(
            shape    = capsuleShape,
            color    = Color(0xD909090B),
            modifier = Modifier.hairlineBorder(shape = capsuleShape, color = Color.White.copy(alpha = 0.16f)),
        ) {
            Column(
                modifier            = Modifier.padding(horizontal = 9.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector        = if (isVolume) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.Brightness6,
                    contentDescription = if (isVolume) "Volume" else "Brightness",
                    tint               = Color(0xFFF2F0EB),
                    modifier           = Modifier.size(16.dp),
                )

                Box(
                    modifier         = Modifier
                        .width(4.dp)
                        .height(104.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedFill)
                            .background(Color(0xFFF2F0EB)),
                    )
                }

                Text(
                    text  = "${(animatedFill * 100).toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFF2F0EB),
                )
            }
        }
    }
}

/**
 * Monochrome double-tap seek feedback pill (-10s / +10s).
 */
@Composable
internal fun SeekFeedbackPill(
    visible: Boolean,
    isForward: Boolean,
    label: String = "10s",
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible  = visible,
        enter    = fadeIn() + scaleIn(initialScale = 0.86f, animationSpec = SelectTubeMotion.snappySpring()),
        exit     = fadeOut(),
        modifier = modifier,
    ) {
        val pillShape = RoundedCornerShape(SelectTubeRadius.Card)
        Surface(
            shape    = pillShape,
            color    = Color(0xCC09090B),
            modifier = Modifier.hairlineBorder(shape = pillShape, color = Color.White.copy(alpha = 0.18f)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier            = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector        = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                    contentDescription = null,
                    tint               = Color(0xFFF2F0EB),
                    modifier           = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text  = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF2F0EB),
                )
            }
        }
    }
}
