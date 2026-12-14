package com.selecttube.app.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import com.selecttube.app.ui.theme.SelectTubePreviews
import com.selecttube.app.ui.theme.SelectTubeRadius
import com.selecttube.app.ui.theme.SelectTubeTheme
import com.selecttube.app.ui.theme.matteGlass
import com.selecttube.app.ui.theme.tactileClickable

/**
 * Picture-in-Picture (Pop-up Player) helper for Select Tube.
 *
 * Requires `android:supportsPictureInPicture="true"` on `.MainActivity` in `AndroidManifest.xml`
 * (already has `launchMode="singleTask"` and `configChanges="orientation|screenSize|screenLayout|smallestScreenSize"`).
 */
object PlayerPipHelper {

    fun isPipSupported(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    /**
     * Enters system Picture-in-Picture mode using the video's true aspect ratio
     * (safely clamped to Android's legal 1:2.39 .. 2.39:1 bounds so ultra-wide or
     * vertical Shorts never throw [IllegalArgumentException]).
     */
    fun enterPictureInPicture(
        context: Context,
        videoWidth: Int = 16,
        videoHeight: Int = 9,
        sourceRectHint: Rect? = null,
    ): Boolean {
        val activity = context.findComponentActivity() ?: return false
        if (!isPipSupported(activity)) return false

        val aspectRatio = safePipAspectRatio(videoWidth, videoHeight)
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)

        if (sourceRectHint != null && !sourceRectHint.isEmpty) {
            builder.setSourceRectHint(sourceRectHint)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setSeamlessResizeEnabled(true)
        }

        return try {
            activity.enterPictureInPictureMode(builder.build())
        } catch (_: IllegalStateException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun safePipAspectRatio(width: Int, height: Int): Rational {
        if (width <= 0 || height <= 0) return Rational(16, 9)
        val raw = width.toFloat() / height.toFloat()
        // Android strictly enforces aspect ratio within [0.418410, 2.390000]
        val clamped = raw.coerceIn(0.45f, 2.35f)
        val scaledW = (clamped * 1000f).toInt().coerceAtLeast(450)
        return Rational(scaledW, 1000)
    }
}

/**
 * Observes whether the host [ComponentActivity] is currently in Picture-in-Picture mode
 * so `PlayerScreen` can hide all chrome/controls and render pure edge-to-edge video.
 */
@Composable
fun rememberIsInPictureInPictureMode(): State<Boolean> {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val isInPip = remember(activity) {
        mutableStateOf(activity?.isInPictureInPictureMode == true)
    }

    DisposableEffect(activity) {
        if (activity == null) {
            onDispose {}
        } else {
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                isInPip.value = info.isInPictureInPictureMode
            }
            activity.addOnPictureInPictureModeChangedListener(listener)
            onDispose {
                activity.removeOnPictureInPictureModeChangedListener(listener)
            }
        }
    }

    return isInPip
}

/**
 * Monochrome matte-glass Pop-up Player action button designed to sit right alongside
 * Background, Queue, and Speed in the player's portrait action bar.
 */
@Composable
fun PopupPlayerActionButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    PlayerActionBarButton(
        icon     = Icons.Default.PictureInPictureAlt,
        label    = "Pop-up",
        active   = false,
        enabled  = enabled,
        onClick  = onClick,
        modifier = modifier,
    )
}

/**
 * Unified pure-monochrome matte-glass action button for the player portrait action row
 * (Background, Pop-up, Queue, Speed).
 */
@Composable
fun PlayerActionBarButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SelectTubeTheme.colors
    val haptic = LocalHapticFeedback.current
    val chipShape = RoundedCornerShape(SelectTubeRadius.Thumbnail)
    val fgColor = when {
        !enabled -> colors.textMuted.copy(alpha = 0.45f)
        active   -> colors.accent
        else     -> colors.textPrimary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier            = modifier
            .matteGlass(shape = chipShape, elevated = active)
            .tactileClickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Icon(
            imageVector        = icon,
            contentDescription = label,
            tint               = fgColor,
            modifier           = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text  = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) colors.accent else colors.textSecondary,
        )
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper    -> baseContext.findComponentActivity()
    else                 -> null
}

@SelectTubePreviews
@Composable
private fun PopupPlayerActionButtonPreview() {
    SelectTubeTheme {
        PopupPlayerActionButton(
            onClick  = {},
            modifier = Modifier.padding(12.dp),
        )
    }
}
