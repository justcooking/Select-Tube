package com.selecttube.app.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

enum class DeviceAngleZone {
    PORTRAIT,
    LANDSCAPE,
    NEUTRAL,
}

enum class OrientationLockState {
    NONE,
    MANUAL_LANDSCAPE,
    MANUAL_PORTRAIT,
}

data class OrientationSensorDecision(
    val nextLockState: OrientationLockState,
    val requestedOrientation: Int? = null,
    val clearManualFullscreenFlag: Boolean = false,
)

/**
 * Classifies raw accelerometer degrees from [OrientationEventListener] into
 * portrait, landscape, or neutral (dead-zone / flat phone) buckets.
 */
fun classifyDeviceAngle(orientationDegrees: Int): DeviceAngleZone {
    if (orientationDegrees == OrientationEventListener.ORIENTATION_UNKNOWN || orientationDegrees < 0) {
        return DeviceAngleZone.NEUTRAL
    }
    val normalized = orientationDegrees % 360
    return when {
        normalized in 0..45 || normalized in 315..359 -> DeviceAngleZone.PORTRAIT
        normalized in 60..120 || normalized in 240..300 -> DeviceAngleZone.LANDSCAPE
        else -> DeviceAngleZone.NEUTRAL
    }
}

/**
 * Pure state-transition resolver for sensor updates.
 *
 * Key invariant:
 * - Natural auto-rotation NEVER hard-locks [ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE].
 *   Android handles entering and exiting landscape natively when `requestedOrientation` is
 *   [ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED].
 * - Manual fullscreen/exit taps temporarily lock the activity orientation, and as soon as the
 *   physical device catches up to that target orientation (with system auto-rotate enabled),
 *   control is handed back to [ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED] so tilting back
 *   always rotates cleanly without getting stuck sideways.
 */
fun resolveSensorOrientationDecision(
    currentLockState: OrientationLockState,
    angleZone: DeviceAngleZone,
    autoRotateEnabled: Boolean,
    isVerticalVideo: Boolean,
): OrientationSensorDecision {
    if (!autoRotateEnabled || angleZone == DeviceAngleZone.NEUTRAL) {
        return OrientationSensorDecision(nextLockState = currentLockState)
    }

    return when (currentLockState) {
        OrientationLockState.MANUAL_LANDSCAPE -> {
            if (angleZone == DeviceAngleZone.LANDSCAPE) {
                // Device is now physically horizontal; hand orientation back to Android so
                // rotating back to vertical will naturally exit landscape fullscreen.
                OrientationSensorDecision(
                    nextLockState = OrientationLockState.NONE,
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
                    clearManualFullscreenFlag = true,
                )
            } else {
                OrientationSensorDecision(nextLockState = currentLockState)
            }
        }

        OrientationLockState.MANUAL_PORTRAIT -> {
            if (angleZone == DeviceAngleZone.PORTRAIT) {
                // Device is back upright after manually exiting landscape fullscreen;
                // unlock so future horizontal tilts can auto-rotate again.
                OrientationSensorDecision(
                    nextLockState = OrientationLockState.NONE,
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
                )
            } else {
                OrientationSensorDecision(nextLockState = currentLockState)
            }
        }

        OrientationLockState.NONE -> {
            // Do not lock to SENSOR_LANDSCAPE on auto-rotate.
            // Vertical videos stay in portrait fullscreen only via manual toggle.
            if (isVerticalVideo && angleZone == DeviceAngleZone.LANDSCAPE) {
                OrientationSensorDecision(nextLockState = OrientationLockState.NONE)
            } else {
                OrientationSensorDecision(nextLockState = OrientationLockState.NONE)
            }
        }
    }
}

@Stable
class PlayerOrientationController(
    private val activity: Activity?,
) {
    var isManualFullscreen by mutableStateOf(false)
        private set

    var lockState by mutableStateOf(OrientationLockState.NONE)
        private set

    fun enterFullscreen(isVerticalVideo: Boolean) {
        isManualFullscreen = true
        if (isVerticalVideo) {
            lockState = OrientationLockState.MANUAL_PORTRAIT
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            lockState = OrientationLockState.MANUAL_LANDSCAPE
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun exitFullscreen(isCurrentlyLandscape: Boolean) {
        isManualFullscreen = false
        if (isCurrentlyLandscape) {
            lockState = OrientationLockState.MANUAL_PORTRAIT
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            lockState = OrientationLockState.NONE
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun releaseOrientationLock(clearManualFullscreen: Boolean = true) {
        if (clearManualFullscreen) {
            isManualFullscreen = false
        }
        lockState = OrientationLockState.NONE
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    internal fun onSensorOrientationChanged(
        orientationDegrees: Int,
        autoRotateEnabled: Boolean,
        isVerticalVideo: Boolean,
    ) {
        val zone = classifyDeviceAngle(orientationDegrees)
        val decision = resolveSensorOrientationDecision(
            currentLockState = lockState,
            angleZone = zone,
            autoRotateEnabled = autoRotateEnabled,
            isVerticalVideo = isVerticalVideo,
        )
        lockState = decision.nextLockState
        if (decision.clearManualFullscreenFlag) {
            isManualFullscreen = false
        }
        decision.requestedOrientation?.let { targetOrientation ->
            activity?.requestedOrientation = targetOrientation
        }
    }
}

@Composable
fun rememberPlayerOrientationController(activity: Activity?): PlayerOrientationController {
    return remember(activity) { PlayerOrientationController(activity) }
}

/**
 * Keeps [Activity.requestedOrientation] unlocked whenever the player is collapsed,
 * in background-only audio mode, in PiP, or disposed, and listens to the orientation
 * sensor only to release temporary manual locks once the physical device matches.
 */
@Composable
fun PlayerOrientationEffect(
    activity: Activity?,
    controller: PlayerOrientationController,
    isExpanded: Boolean,
    isBackgroundOnly: Boolean,
    isInPipMode: Boolean,
    isVerticalVideo: Boolean,
) {
    val currentIsVerticalVideo by rememberUpdatedState(isVerticalVideo)
    val currentCanUseOrientationSensor by rememberUpdatedState(
        isExpanded && !isBackgroundOnly && !isInPipMode,
    )

    // Always release any manual orientation lock when leaving active expanded playback
    LaunchedEffect(isExpanded, isBackgroundOnly, isInPipMode) {
        if (!isExpanded || isBackgroundOnly || isInPipMode) {
            controller.releaseOrientationLock()
        }
    }

    DisposableEffect(activity) {
        val act = activity ?: return@DisposableEffect onDispose {}

        val listener = object : OrientationEventListener(act) {
            override fun onOrientationChanged(orientation: Int) {
                if (!currentCanUseOrientationSensor) return

                val autoRotateEnabled = try {
                    Settings.System.getInt(
                        act.contentResolver,
                        Settings.System.ACCELEROMETER_ROTATION,
                        0,
                    ) == 1
                } catch (_: Exception) {
                    true
                }

                controller.onSensorOrientationChanged(
                    orientationDegrees = orientation,
                    autoRotateEnabled = autoRotateEnabled,
                    isVerticalVideo = currentIsVerticalVideo,
                )
            }
        }

        if (listener.canDetectOrientation()) {
            listener.enable()
        }

        onDispose {
            listener.disable()
            controller.releaseOrientationLock()
        }
    }
}
