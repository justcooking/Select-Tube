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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selecttube.app.ui.theme.LiquidGlassPhysics
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.liquidGlassVideoPill

private val HudWarmBone = Color(0xFFF2F0EB)

/**
 * Liquid-glass monochrome pill displayed at the top of the player viewport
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
        enter    = fadeIn() + scaleIn(initialScale = 0.90f, animationSpec = LiquidGlassPhysics.ExpandSpring),
        exit     = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier,
    ) {
        Row(
            modifier              = Modifier
                .liquidGlassVideoPill(shape = CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector        = Icons.Default.FastForward,
                contentDescription = null,
                tint               = HudWarmBone,
                modifier           = Modifier.size(15.dp),
            )
            Text(
                text       = speedLabel,
                style      = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color      = HudWarmBone,
            )
        }
    }
}

/**
 * Ultra-thin vertical liquid-glass hardware meter for brightness & volume edge gestures,
 * featuring Fluid Glide spring fill and a luminous specular leading edge.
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
        animationSpec = LiquidGlassPhysics.ExpandSpring,
        label         = "edgeMeterFill",
    )

    AnimatedVisibility(
        visible  = visible,
        enter    = fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = LiquidGlassPhysics.ExpandSpring),
        exit     = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier,
    ) {
        Column(
            modifier            = Modifier
                .liquidGlassVideoPill(
                    shape = CircleShape,
                    showTopCaustic = true,
                )
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector        = if (isVolume) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.Brightness6,
                contentDescription = if (isVolume) "Volume" else "Brightness",
                tint               = HudWarmBone,
                modifier           = Modifier.size(16.dp),
            )

            Box(
                modifier         = Modifier
                    .width(4.dp)
                    .height(104.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedFill)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.White,
                                0.18f to HudWarmBone,
                                1.0f to HudWarmBone.copy(alpha = 0.72f),
                            ),
                        ),
                )
            }

            Text(
                text  = "${(animatedFill * 100).toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = HudWarmBone,
            )
        }
    }
}

/**
 * Liquid-glass double-tap seek feedback pill (-10s / +10s) with spring pop-in physics.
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
        enter    = fadeIn() + scaleIn(initialScale = 0.86f, animationSpec = LiquidGlassPhysics.ExpandSpring),
        exit     = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier,
    ) {
        val pillShape = RoundedCornerShape(SelectTubeRadius.Card)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier            = Modifier
                .liquidGlassVideoPill(shape = pillShape)
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector        = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                contentDescription = null,
                tint               = HudWarmBone,
                modifier           = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text       = label,
                style      = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color      = HudWarmBone,
            )
        }
    }
}
