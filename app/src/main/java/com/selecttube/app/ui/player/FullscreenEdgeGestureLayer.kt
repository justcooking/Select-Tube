package com.selecttube.app.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selecttube.app.ui.theme.LiquidGlassPhysics
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.liquidGlassVideoPill
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val LiquidHudWarmBone = Color(0xFFF2F0EB)
private const val HudAutoHideDelayMs = 1100L

private enum class ActiveEdgeGesture {
    NONE,
    BRIGHTNESS,
    VOLUME,
}

/**
 * Fullscreen-only vertical edge-swipe gesture layer for screen brightness (left half)
 * and media volume (right half), rendered with Select-Tube's Liquid Glass video pill
 * styling, Fluid Glide 2nd-order spring physics, velocity-coupled squash-and-stretch,
 * and a luminous warm-bone leading-edge meniscus.
 *
 * Strictly inactive outside fullscreen (`isFullscreen == false`) so portrait mode,
 * mini-player collapse drags, and feed scrolling are never affected.
 */
@Composable
fun FullscreenEdgeGestureOverlay(
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    showCalibrationTicks: Boolean = false,
    onGestureActiveChanged: (Boolean) -> Unit = {},
) {
    if (!isFullscreen) return

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val topBottomInsetPx = with(density) { 32.dp.toPx() }
    val sideInsetPx = with(density) { 20.dp.toPx() }

    var activeGesture by remember { mutableStateOf(ActiveEdgeGesture.NONE) }
    var visibleGesture by remember { mutableStateOf(ActiveEdgeGesture.NONE) }
    var brightnessFraction by remember {
        mutableFloatStateOf(readInitialBrightness(activity, context))
    }
    var volumeFraction by remember {
        mutableFloatStateOf(readCurrentVolumeFraction(audioManager))
    }
    var verticalVelocityNorm by remember { mutableFloatStateOf(0f) }
    var hideTrigger by remember { mutableIntStateOf(0) }

    // Restore system-managed brightness when exiting fullscreen
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { window ->
                val lp = window.attributes
                if (lp.screenBrightness != WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    window.attributes = lp
                }
            }
        }
    }

    // Auto-dismiss HUD pill smoothly after gesture release
    LaunchedEffect(hideTrigger, activeGesture) {
        if (activeGesture == ActiveEdgeGesture.NONE && visibleGesture != ActiveEdgeGesture.NONE) {
            delay(HudAutoHideDelayMs)
            visibleGesture = ActiveEdgeGesture.NONE
        }
    }

    val gestureModifier = Modifier.pointerInput(isFullscreen, activity, audioManager) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val width = size.width.toFloat()
            val height = size.height.toFloat()
            if (width <= 0f || height <= 0f) return@awaitEachGesture

            // Avoid hijacking Android system bars / edge-back gestures
            val inSafeBounds =
                down.position.y in topBottomInsetPx..(height - topBottomInsetPx) &&
                    down.position.x in sideInsetPx..(width - sideInsetPx)
            if (!inSafeBounds) return@awaitEachGesture

            val touchSlop = viewConfiguration.touchSlop
            val isVolumeSide = down.position.x >= width * 0.5f
            val travelPx = (height * 0.62f).coerceAtLeast(180f)

            var totalDx = 0f
            var totalDy = 0f
            var lockedVertical = false
            var cancelledByHorizontal = false

            var startFraction = if (isVolumeSide) {
                readCurrentVolumeFraction(audioManager).also { volumeFraction = it }
            } else {
                readInitialBrightness(activity, context).also { brightnessFraction = it }
            }
            var lastHapticStep = if (isVolumeSide) {
                val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                (startFraction * maxVol).roundToInt()
            } else {
                (startFraction * 10f).roundToInt()
            }

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break

                if (!change.pressed) {
                    if (lockedVertical) {
                        change.consume()
                        verticalVelocityNorm = 0f
                        activeGesture = ActiveEdgeGesture.NONE
                        hideTrigger++
                        onGestureActiveChanged(false)
                    }
                    break
                }

                // Abort if a second finger touches down (e.g. pinch-to-zoom)
                if (event.changes.count { it.pressed } > 1) {
                    if (lockedVertical) {
                        verticalVelocityNorm = 0f
                        activeGesture = ActiveEdgeGesture.NONE
                        hideTrigger++
                        onGestureActiveChanged(false)
                    }
                    break
                }

                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y

                if (!lockedVertical && !cancelledByHorizontal) {
                    if (abs(totalDx) > touchSlop && abs(totalDx) >= abs(totalDy)) {
                        cancelledByHorizontal = true
                        break
                    }
                    if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx) * 1.35f) {
                        lockedVertical = true
                        val gesture = if (isVolumeSide) {
                            ActiveEdgeGesture.VOLUME
                        } else {
                            ActiveEdgeGesture.BRIGHTNESS
                        }
                        activeGesture = gesture
                        visibleGesture = gesture
                        startFraction = if (isVolumeSide) {
                            readCurrentVolumeFraction(audioManager).also { volumeFraction = it }
                        } else {
                            readInitialBrightness(activity, context).also { brightnessFraction = it }
                        }
                        onGestureActiveChanged(true)
                    }
                }

                if (lockedVertical) {
                    change.consume()
                    val deltaFraction = (-totalDy / travelPx)
                    val nextFraction = (startFraction + deltaFraction).coerceIn(0f, 1f)

                    // Normalized vertical velocity for Liquid Glass squash-and-stretch
                    verticalVelocityNorm = (-delta.y / 32f).coerceIn(-1f, 1f)

                    if (isVolumeSide) {
                        volumeFraction = nextFraction
                        audioManager?.let { am ->
                            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val targetStep = (nextFraction * maxVol).roundToInt().coerceIn(0, maxVol)
                            if (targetStep != lastHapticStep) {
                                lastHapticStep = targetStep
                                // flags = 0 keeps Android's stock volume UI hidden so our Liquid Glass HUD owns it
                                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    } else {
                        brightnessFraction = nextFraction
                        applyWindowBrightness(activity, nextFraction)
                        val notch = (nextFraction * 10f).roundToInt()
                        if (notch != lastHapticStep) {
                            lastHapticStep = notch
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(gestureModifier),
    ) {
        LiquidGlassEdgeMeter(
            visible = visibleGesture == ActiveEdgeGesture.BRIGHTNESS,
            fraction = brightnessFraction,
            isVolume = false,
            velocityNorm = if (activeGesture == ActiveEdgeGesture.BRIGHTNESS) verticalVelocityNorm else 0f,
            showCalibrationTicks = showCalibrationTicks,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp),
        )

        LiquidGlassEdgeMeter(
            visible = visibleGesture == ActiveEdgeGesture.VOLUME,
            fraction = volumeFraction,
            isVolume = true,
            velocityNorm = if (activeGesture == ActiveEdgeGesture.VOLUME) verticalVelocityNorm else 0f,
            showCalibrationTicks = showCalibrationTicks,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp),
        )
    }
}

/**
 * Pure-monochrome Liquid Glass vertical hardware meter for fullscreen brightness & volume.
 * Matches Select-Tube's `liquidGlassVideoPill` recipe (`#A609090C` smoked obsidian, top sheen,
 * directional specular rim, razor-thin top caustic glint) with `LiquidGlassPhysics.ExpandSpring`
 * fill and velocity-coupled squash-and-stretch.
 */
@Composable
internal fun LiquidGlassEdgeMeter(
    visible: Boolean,
    fraction: Float,
    isVolume: Boolean,
    velocityNorm: Float = 0f,
    showCalibrationTicks: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val animatedFill by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = LiquidGlassPhysics.ExpandSpring,
        label = "liquidEdgeMeterFill",
    )
    val clampedFill = animatedFill.coerceIn(0f, 1f)

    val speed = abs(velocityNorm).coerceIn(0f, 1f)
    val animatedStretchY by animateFloatAsState(
        targetValue = 1f + speed * 0.045f,
        animationSpec = LiquidGlassPhysics.ExpandSpring,
        label = "liquidEdgeMeterStretchY",
    )
    val animatedSquashX by animateFloatAsState(
        targetValue = 1f - speed * 0.025f,
        animationSpec = LiquidGlassPhysics.ExpandSpring,
        label = "liquidEdgeMeterSquashX",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(
            initialScale = 0.90f,
            animationSpec = LiquidGlassPhysics.ExpandSpring,
        ),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = animatedSquashX
                    scaleY = animatedStretchY
                }
                .liquidGlassVideoPill(
                    shape = CircleShape,
                    showTopCaustic = true,
                )
                .padding(horizontal = 11.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val icon = when {
                !isVolume -> Icons.Default.Brightness6
                clampedFill <= 0.01f -> Icons.AutoMirrored.Filled.VolumeOff
                clampedFill < 0.45f -> Icons.AutoMirrored.Filled.VolumeDown
                else -> Icons.AutoMirrored.Filled.VolumeUp
            }

            Icon(
                imageVector = icon,
                contentDescription = if (isVolume) "Volume" else "Brightness",
                tint = LiquidHudWarmBone,
                modifier = Modifier.size(16.dp),
            )

            Box(
                modifier = Modifier
                    .width(if (showCalibrationTicks) 18.dp else 6.dp)
                    .height(112.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackWidth = 4.5.dp.toPx()
                    val centerX = size.width / 2f
                    val trackLeft = centerX - trackWidth / 2f
                    val corner = CornerRadius(trackWidth / 2f, trackWidth / 2f)

                    // Optional subtle hardware calibration ticks
                    if (showCalibrationTicks) {
                        val tickCount = 10
                        val tickGap = 3.5.dp.toPx()
                        for (i in 0..tickCount) {
                            val y = size.height * (i.toFloat() / tickCount.toFloat())
                            val isMajor = i % 5 == 0
                            val tickLen = if (isMajor) 3.5.dp.toPx() else 2.dp.toPx()
                            val tickAlpha = if (isMajor) 0.30f else 0.14f
                            val startX = trackLeft - tickGap - tickLen
                            val endX = trackLeft - tickGap
                            drawLine(
                                color = Color.White.copy(alpha = tickAlpha),
                                start = Offset(startX, y),
                                end = Offset(endX, y),
                                strokeWidth = 0.75.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // Recessed obsidian track groove
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.16f),
                        topLeft = Offset(trackLeft, 0f),
                        size = Size(trackWidth, size.height),
                        cornerRadius = corner,
                    )

                    // Luminous warm-bone fill + leading-edge meniscus glow
                    val fillHeight = (size.height * clampedFill).coerceIn(0f, size.height)
                    if (fillHeight > 0.5f) {
                        val fillTop = size.height - fillHeight
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White,
                                0.18f to LiquidHudWarmBone,
                                1.0f to LiquidHudWarmBone.copy(alpha = 0.72f),
                                startY = fillTop,
                                endY = size.height,
                            ),
                            topLeft = Offset(trackLeft, fillTop),
                            size = Size(trackWidth, fillHeight),
                            cornerRadius = corner,
                        )

                        // Subtle specular meniscus bloom at the active tip
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    Color.Transparent,
                                ),
                                center = Offset(centerX, fillTop + trackWidth * 0.5f),
                                radius = trackWidth * 1.9f,
                            ),
                            radius = trackWidth * 1.9f,
                            center = Offset(centerX, fillTop + trackWidth * 0.5f),
                        )
                    }
                }
            }

            Text(
                text = "${(clampedFill * 100f).roundToInt()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = LiquidHudWarmBone,
                maxLines = 1,
            )
        }
    }
}

private fun readCurrentVolumeFraction(audioManager: AudioManager?): Float {
    if (audioManager == null) return 0.5f
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

private fun readInitialBrightness(activity: Activity?, context: Context): Float {
    val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
    if (windowBrightness in 0f..1f) return windowBrightness
    return try {
        val sys = Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            128,
        )
        (sys / 255f).coerceIn(0.01f, 1f)
    } catch (_: Exception) {
        0.5f
    }
}

private fun applyWindowBrightness(activity: Activity?, fraction: Float) {
    val window = activity?.window ?: return
    val lp = window.attributes
    lp.screenBrightness = fraction.coerceIn(0.01f, 1f)
    window.attributes = lp
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@SelectTubePreviews
@Composable
private fun LiquidGlassEdgeMeterPreview() {
    SelectTubeTheme {
        Box(
            modifier = Modifier
                .width(240.dp)
                .height(220.dp)
                .padding(16.dp),
        ) {
            LiquidGlassEdgeMeter(
                visible = true,
                fraction = 0.68f,
                isVolume = false,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            LiquidGlassEdgeMeter(
                visible = true,
                fraction = 0.82f,
                isVolume = true,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}
