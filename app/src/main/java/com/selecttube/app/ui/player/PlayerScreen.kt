package com.selecttube.app.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.view.LayoutInflater
import android.view.OrientationEventListener
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WifiOff
import com.selecttube.app.ui.common.ErrorKind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.selecttube.app.ui.theme.LiquidGlassMiniProgressBar
import com.selecttube.app.ui.theme.liquidGlassMorphShell
import dev.chrisbanes.haze.HazeState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.selecttube.app.R
import com.selecttube.app.data.db.LocalPlaylistWithCount
import com.selecttube.app.data.youtube.ChapterInfo
import com.selecttube.app.data.youtube.DescriptionType
import com.selecttube.app.data.youtube.ResolvedPlaybackInfo
import com.selecttube.app.playback.PlaybackState
import com.selecttube.app.playback.PlayQueueItem
import com.selecttube.app.playback.SleepTimerInfo
import com.selecttube.app.ui.theme.SelectTubeTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.absoluteValue

private fun lerpDp(start: Dp, stop: Dp, fraction: Float): Dp =
    (start.value + (stop.value - start.value) * fraction).dp

/**
 * Unified sliding Player sheet that seamlessly bridges Full Player and Mini Player.
 * Uses a single persistent PlayerView so video playback never stops, hitches, or restarts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel = hiltViewModel(),
    bottomBarOffset: androidx.compose.ui.unit.Dp = 0.dp,
    onNavigateBack: () -> Unit = { viewModel.collapsePlayer() },
    onChannelClick: (String, String) -> Unit = { _, _ -> },
    hazeState: HazeState? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isExpanded by viewModel.isPlayerExpanded.collectAsStateWithLifecycle()
    val parentalRestriction by viewModel.parentalRestriction.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val currentQueueIndex by viewModel.currentQueueIndex.collectAsStateWithLifecycle()
    val hasNextInQueue = currentQueueIndex >= 0 && currentQueueIndex < queue.lastIndex
    val history by viewModel.history.collectAsStateWithLifecycle()
    val sleepTimer by viewModel.sleepTimer.collectAsStateWithLifecycle()
    val localPlaylists by viewModel.localPlaylists.collectAsStateWithLifecycle(emptyList())
    var showQueueSheet by rememberSaveable { mutableStateOf(false) }
    var showSleepTimerDialog by rememberSaveable { mutableStateOf(false) }
    var showSavePlaylistDialog by rememberSaveable { mutableStateOf(false) }
    var showSpeedSheet by rememberSaveable { mutableStateOf(false) }
    var showChaptersSheet by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()

    // Request POST_NOTIFICATIONS on Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
        ) { /* playback continues regardless */ }

        LaunchedEffect(Unit) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(permission)
            }
        }
    }

    // Fullscreen state: synced with both manual toggle and device landscape orientation
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var enteredViaAutoRotate by remember { mutableStateOf(false) }
    var hasSeenLandscapeOrientation by remember { mutableStateOf(false) }
    var isManuallyLockedToPortrait by remember { mutableStateOf(false) }

    // Detect if current video has vertical aspect ratio (e.g. Shorts or portrait videos)
    val isVerticalVideo = remember(state.videoWidth, state.videoHeight, state.playbackInfo?.videoWidth, state.playbackInfo?.videoHeight) {
        when {
            state.videoWidth > 0 && state.videoHeight > 0 -> state.videoHeight > state.videoWidth
            (state.playbackInfo?.videoHeight ?: 0) > 0 && (state.playbackInfo?.videoWidth ?: 0) > 0 ->
                (state.playbackInfo?.videoHeight ?: 0) > (state.playbackInfo?.videoWidth ?: 0)
            else -> false
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val inFullscreenMode = isFullscreen || isLandscape

    val currentInFullscreenMode by rememberUpdatedState(inFullscreenMode)
    val currentIsFullscreen by rememberUpdatedState(isFullscreen)

    LaunchedEffect(inFullscreenMode) {
        activity?.let { act ->
            setFullscreen(act, inFullscreenMode)
        }
    }

    LaunchedEffect(isExpanded) {
        if (!isExpanded) {
            isFullscreen = false
            enteredViaAutoRotate = false
            hasSeenLandscapeOrientation = false
            isManuallyLockedToPortrait = false
            activity?.let { act ->
                setFullscreen(act, false)
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Hardware orientation listener: auto-rotates to fullscreen when tilted to landscape,
    // and returns to portrait when tilted vertical (just like YouTube).
    DisposableEffect(activity, isExpanded) {
        val act = activity ?: return@DisposableEffect onDispose {}
        if (!isExpanded) {
            return@DisposableEffect onDispose {}
        }

        val listener = object : OrientationEventListener(act) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return

                val autoRotateOn = try {
                    android.provider.Settings.System.getInt(
                        act.contentResolver,
                        android.provider.Settings.System.ACCELEROMETER_ROTATION,
                        0,
                    ) == 1
                } catch (_: Exception) {
                    true
                }
                if (!autoRotateOn) return

                val isDeviceLandscape = (orientation in 60..120) || (orientation in 240..300)
                val isDevicePortrait = (orientation in 0..45) || (orientation in 315..359)

                if (isDevicePortrait) {
                    if (isManuallyLockedToPortrait) {
                        isManuallyLockedToPortrait = false
                        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                    if (enteredViaAutoRotate || hasSeenLandscapeOrientation) {
                        isFullscreen = false
                        enteredViaAutoRotate = false
                        hasSeenLandscapeOrientation = false
                        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                } else if (isDeviceLandscape) {
                    if (!isManuallyLockedToPortrait && !isVerticalVideo) {
                        hasSeenLandscapeOrientation = true
                        if (!currentInFullscreenMode) {
                            enteredViaAutoRotate = true
                            isFullscreen = true
                            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    }
                }
            }
        }

        if (listener.canDetectOrientation()) {
            listener.enable()
        }

        onDispose {
            listener.disable()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                setFullscreen(act, false)
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Quality, Audio & Subtitle menu states
    var isQualityMenuOpen by rememberSaveable { mutableStateOf(false) }
    var isAudioMenuOpen by rememberSaveable { mutableStateOf(false) }
    var isSubtitleMenuOpen by rememberSaveable { mutableStateOf(false) }

    // Subtitle cues state — updated via Player.Listener, cleared when subtitle changes/disabled
    var currentCues by remember { mutableStateOf<List<androidx.media3.common.text.Cue>>(emptyList()) }

    LaunchedEffect(state.selectedSubtitle) {
        currentCues = emptyList()
    }

    DisposableEffect(viewModel.player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                currentCues = cueGroup.cues
            }
        }
        viewModel.player.addListener(listener)
        onDispose {
            viewModel.player.removeListener(listener)
            currentCues = emptyList()
        }
    }

    // Description expanded state (collapsed by default; reset on new video)
    var isDescriptionExpanded by rememberSaveable(state.playbackInfo?.videoId) { mutableStateOf(false) }

    // Controls visibility and auto-hide
    var controlsVisible by remember { mutableStateOf(false) }
    var lastUserInteractionTime by remember { mutableLongStateOf(0L) }
    var scrubPositionMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(state.playbackInfo?.videoId, state.isEnded, isExpanded) {
        scrubPositionMs = null
    }

    // Back button priority
    BackHandler(enabled = isQualityMenuOpen) {
        isQualityMenuOpen = false
        lastUserInteractionTime = System.currentTimeMillis()
    }

    BackHandler(enabled = !isQualityMenuOpen && isAudioMenuOpen) {
        isAudioMenuOpen = false
        lastUserInteractionTime = System.currentTimeMillis()
    }

    BackHandler(enabled = !isQualityMenuOpen && !isAudioMenuOpen && isSubtitleMenuOpen) {
        isSubtitleMenuOpen = false
        lastUserInteractionTime = System.currentTimeMillis()
    }

    BackHandler(enabled = !isQualityMenuOpen && !isAudioMenuOpen && !isSubtitleMenuOpen && inFullscreenMode) {
        isFullscreen = false
        enteredViaAutoRotate = false
        hasSeenLandscapeOrientation = false
        isManuallyLockedToPortrait = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    // Double-tap visual feedback state
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var seekFeedbackIsForward by remember { mutableStateOf(false) }
    var seekFeedbackVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(controlsVisible, lastUserInteractionTime, isQualityMenuOpen, isAudioMenuOpen, isSubtitleMenuOpen, scrubPositionMs) {
        if (isQualityMenuOpen || isAudioMenuOpen || isSubtitleMenuOpen) {
            return@LaunchedEffect
        }
        if (controlsVisible && scrubPositionMs == null) {
            delay(3000L)
            if (!isQualityMenuOpen && !isAudioMenuOpen && !isSubtitleMenuOpen) {
                controlsVisible = false
            }
        }
    }

    LaunchedEffect(seekFeedbackVersion) {
        if (seekFeedbackVersion > 0) {
            delay(700L)
            seekFeedbackText = null
        }
    }

    val sheetController = rememberPlayerSheetController(initialExpanded = isExpanded)
    val isInPipMode by rememberIsInPictureInPictureMode()
    var videoSourceRect by remember { mutableStateOf<android.graphics.Rect?>(null) }

    LaunchedEffect(isExpanded) {
        sheetController.animateTo(
            if (isExpanded) PlayerSheetAnchor.EXPANDED else PlayerSheetAnchor.COLLAPSED,
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val density = LocalDensity.current
        val colors = SelectTubeTheme.colors
        val haptic = LocalHapticFeedback.current
        val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val miniPlayerHeight = PlayerMorphConstants.MiniPlayerHeight
        val collapsedOffsetY = (screenHeight - miniPlayerHeight - navBarHeight - bottomBarOffset).coerceAtLeast(0.dp)
        val collapsedOffsetYPx = with(density) { collapsedOffsetY.toPx() }.coerceAtLeast(1f)
        val flingThresholdPx = with(density) { PlayerMorphConstants.FlingVelocityThresholdDp.toPx() }

        val collapseState = LocalPlayerCollapseProgress.current
        val effectiveCollapseProgress = if (inFullscreenMode || isInPipMode) 0f else sheetController.collapseProgress
        SideEffect {
            collapseState.floatValue = effectiveCollapseProgress
        }

        val metrics = computePlayerTransitionMetrics(
            collapseProgress = effectiveCollapseProgress,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            dockedBottomMargin = navBarHeight + bottomBarOffset,
        )
        val progress = metrics.expandFraction
        val currentSheetOffsetY = lerpDp(collapsedOffsetY, 0.dp, progress)

        BackHandler(enabled = !inFullscreenMode && !isQualityMenuOpen && !isAudioMenuOpen && !isSubtitleMenuOpen && metrics.collapseProgress < 0.5f) {
            viewModel.collapsePlayer()
        }

        // Backdrop Dim Scrim behind the expanding player sheet (passes touches through when docked)
        if (!inFullscreenMode && !isInPipMode && metrics.backdropScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = metrics.backdropScrimAlpha }
                    .background(Color.Black)
                    .then(
                        if (metrics.interceptsBackdropTouch) {
                            Modifier.pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            )
        }

        // Drag gesture modifier attached to the video/drag area
        val dragGestureModifier = Modifier.pointerInput(inFullscreenMode, isInPipMode, state.error, state.isBackgroundOnly, isQualityMenuOpen, isAudioMenuOpen, isSubtitleMenuOpen) {
            var lastTapTime = 0L
            var lastTapX = 0f
            var pendingSingleTapJob: Job? = null
            val doubleTapTimeoutMs = 300L

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                sheetController.stopAnimation()
                val downY = down.position.y
                val downX = down.position.x
                var lastY = downY
                val velocityTracker = VelocityTracker()
                velocityTracker.addPosition(down.uptimeMillis, down.position)

                var isDragging = false
                val touchSlop = viewConfiguration.touchSlop

                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break

                    if (!change.pressed && change.previousPressed) {
                        if (isDragging) {
                            change.consume()
                            val velocityY = velocityTracker.calculateVelocity().y
                            val target = sheetController.settle(
                                velocityYPxPerSec = velocityY,
                                travelDistancePx = collapsedOffsetYPx,
                                flingThresholdPxPerSec = flingThresholdPx,
                            )
                            if (target == PlayerSheetAnchor.COLLAPSED) {
                                if (isExpanded) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                viewModel.collapsePlayer()
                            } else {
                                if (!isExpanded) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                viewModel.expandPlayer()
                            }
                        } else if (!change.isConsumed && !isQualityMenuOpen && !isAudioMenuOpen && !isSubtitleMenuOpen) {
                            // Tap on video area: only if not consumed by a button and menu not open
                            val currentP = sheetController.expandFraction
                            if (currentP > 0.85f) {
                                if (state.error == null && !state.isBackgroundOnly && !state.isEnded) {
                                    val now = System.currentTimeMillis()
                                    val tapX = change.position.x
                                    val width = size.width

                                    if (now - lastTapTime < doubleTapTimeoutMs && (tapX - lastTapX).absoluteValue < touchSlop * 4) {
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = null
                                        lastTapTime = 0L

                                        val isForward = tapX >= width / 2
                                        if (isForward) {
                                            viewModel.seekForward()
                                            seekFeedbackText = "+10s"
                                            seekFeedbackIsForward = true
                                        } else {
                                            viewModel.seekBackward()
                                            seekFeedbackText = "-10s"
                                            seekFeedbackIsForward = false
                                        }
                                        seekFeedbackVersion++
                                    } else {
                                        lastTapTime = now
                                        lastTapX = tapX
                                        pendingSingleTapJob?.cancel()
                                        pendingSingleTapJob = coroutineScope.launch {
                                            delay(doubleTapTimeoutMs)
                                            controlsVisible = !controlsVisible
                                            lastUserInteractionTime = System.currentTimeMillis()
                                            lastTapTime = 0L
                                        }
                                    }
                                }
                            } else if (currentP < 0.2f) {
                                // Tap on mini player expands to full player
                                viewModel.expandPlayer()
                            }
                        }
                        break
                    }

                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    val totalDeltaY = change.position.y - downY
                    val totalDeltaX = (change.position.x - downX).absoluteValue

                    if (!isDragging) {
                        if (!inFullscreenMode && !isInPipMode && totalDeltaY.absoluteValue > touchSlop && totalDeltaY.absoluteValue > totalDeltaX) {
                            isDragging = true
                            pendingSingleTapJob?.cancel()
                            pendingSingleTapJob = null
                            lastTapTime = 0L
                            lastY = change.position.y
                            change.consume()
                        }
                    } else {
                        change.consume()
                        val incrementalDeltaY = change.position.y - lastY
                        lastY = change.position.y
                        sheetController.dragBy(incrementalDeltaY, collapsedOffsetYPx)
                    }
                }
            }
        }

        val sheetHeight = if (inFullscreenMode || isInPipMode) screenHeight else metrics.sheetHeight
        val capsuleShape = RoundedCornerShape(metrics.containerCornerRadius)
        val isFloatingCapsule = !inFullscreenMode && !isInPipMode && metrics.glassChromeAlpha > 0f

        // Entire Sliding Sheet Container
        Box(
            modifier = if (isInPipMode) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .offset { IntOffset(0, with(density) { currentSheetOffsetY.roundToPx() }) }
                    .padding(horizontal = metrics.horizontalInset)
                    .liquidGlassMorphShell(
                        shape = capsuleShape,
                        glassAlpha = if (inFullscreenMode || isInPipMode) 0f else metrics.glassChromeAlpha,
                        hazeState = hazeState,
                    )
            },
        ) {
            Box(modifier = Modifier.fillMaxSize()) {

                // 1. Top status bar block (fades in when nearing full expansion in portrait)
                if (!inFullscreenMode && !isInPipMode && progress > 0.6f) {
                    val statusAlpha = ((progress - 0.6f) / 0.4f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(statusBarHeight)
                            .align(Alignment.TopCenter)
                            .alpha(statusAlpha)
                            .background(Color.Black),
                    )
                }

                // 2. Mini Player Bottom 2dp Progress Hairline (visible when collapsed / collapsing)
                if (!inFullscreenMode && !isInPipMode && metrics.miniProgressAlpha > 0.01f) {
                    val progressFraction = if (state.durationMs > 0L) {
                        (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    LiquidGlassMiniProgressBar(
                        progress = progressFraction,
                        alpha = metrics.miniProgressAlpha,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                // 3. Mini Player Controls Row (right of the 96dp preview inside 66dp capsule)
                if (!inFullscreenMode && !isInPipMode && metrics.isMiniControlsVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(miniPlayerHeight)
                            .padding(start = 108.dp, end = 4.dp)
                            .align(Alignment.TopStart)
                            .graphicsLayer {
                                alpha = metrics.miniControlsAlpha
                                translationX = metrics.miniControlsSlideX.toPx()
                            }
                            .pointerInput(inFullscreenMode, isInPipMode) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    sheetController.stopAnimation()
                                    val downY = down.position.y
                                    val downX = down.position.x
                                    var lastY = downY
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                                    var isDragging = false
                                    val touchSlop = viewConfiguration.touchSlop

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed && change.previousPressed) {
                                            if (isDragging) {
                                                change.consume()
                                                val velocityY = velocityTracker.calculateVelocity().y
                                                val target = sheetController.settle(
                                                    velocityYPxPerSec = velocityY,
                                                    travelDistancePx = collapsedOffsetYPx,
                                                    flingThresholdPxPerSec = flingThresholdPx,
                                                )
                                                if (target == PlayerSheetAnchor.EXPANDED) {
                                                    if (!isExpanded) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    viewModel.expandPlayer()
                                                } else {
                                                    if (isExpanded) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    viewModel.collapsePlayer()
                                                }
                                            }
                                            break
                                        }
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val totalDeltaY = change.position.y - downY
                                        val totalDeltaX = (change.position.x - downX).absoluteValue
                                        if (!isDragging) {
                                            if (!inFullscreenMode && !isInPipMode && totalDeltaY.absoluteValue > touchSlop && totalDeltaY.absoluteValue > totalDeltaX) {
                                                isDragging = true
                                                lastY = change.position.y
                                                change.consume()
                                            }
                                        } else {
                                            change.consume()
                                            val incrementalDeltaY = change.position.y - lastY
                                            lastY = change.position.y
                                            sheetController.dragBy(incrementalDeltaY, collapsedOffsetYPx)
                                        }
                                    }
                                }
                            }
                            .clickable(enabled = metrics.isMiniControlsVisible) { viewModel.expandPlayer() },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = state.playbackInfo?.title.orEmpty().ifBlank { "Playing video" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!state.playbackInfo?.channelName.isNullOrBlank()) {
                                Text(
                                    text = state.playbackInfo?.channelName.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.togglePlayPause()
                            },
                            enabled = progress < 0.2f,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        if (hasNextInQueue) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.playNext()
                                },
                                enabled = progress < 0.2f,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "Next video",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.stop()
                            },
                            enabled = progress < 0.2f,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // 4. Content Below Full Player (Title, Caret, Channel Row, Action Row, Queue)
                if (!inFullscreenMode && !isInPipMode && metrics.isDetailsVisible) {
                    val topPaddingBelowVideo = statusBarHeight + (screenWidth * (9f / 16f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .requiredWidth(screenWidth)
                            .padding(top = topPaddingBelowVideo)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = metrics.detailsAlpha }
                            .verticalScroll(rememberScrollState(), enabled = metrics.collapseProgress < 0.15f)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        // Title Row (tapping expands/collapses description)
                        val description = state.playbackInfo?.description
                        val chapters = state.playbackInfo?.chapters ?: emptyList()
                        val hasDescription = !description.isNullOrBlank() || chapters.isNotEmpty()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (hasDescription) {
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                isDescriptionExpanded = !isDescriptionExpanded
                                            }
                                            .padding(vertical = 2.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = state.playbackInfo?.title.orEmpty().ifBlank { "Loading video..." },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            if (hasDescription) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isDescriptionExpanded) {
                                        Icons.Default.KeyboardArrowUp
                                    } else {
                                        Icons.Default.KeyboardArrowDown
                                    },
                                    contentDescription = if (isDescriptionExpanded) "Collapse description" else "Expand description",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Channel Row: Avatar, Name, Subscribers (left) | Views, Likes (right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val channelId = state.playbackInfo?.channelId.orEmpty()
                                .ifBlank { state.playbackInfo?.channelName.orEmpty() }
                            val channelName = state.playbackInfo?.channelName.orEmpty()
                            val isChannelClickable = channelId.isNotBlank() || channelName.isNotBlank()

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = isChannelClickable) {
                                        onChannelClick(channelId, channelName)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                            ) {
                                val avatarUrl = state.playbackInfo?.channelAvatarUrl
                                if (!avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = avatarUrl,
                                        contentDescription = state.playbackInfo?.channelName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = state.playbackInfo?.channelName?.take(1)?.uppercase() ?: "C",
                                            color = colors.onAccent,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = state.playbackInfo?.channelName.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subCount = state.playbackInfo?.subscriberCount ?: -1L
                                    val subText = when {
                                        subCount >= 1_000_000 -> String.format(Locale.US, "%.1fM subscribers", subCount / 1_000_000.0)
                                        subCount >= 1_000 -> String.format(Locale.US, "%.1fk subscribers", subCount / 1000.0)
                                        subCount > 0 -> "$subCount subscribers"
                                        else -> "Subscribers"
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (isChannelClickable) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "View Channel",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Views + Likes
                            Column(horizontalAlignment = Alignment.End) {
                                val viewCount = state.playbackInfo?.viewCount ?: -1L
                                val viewText = when {
                                    viewCount >= 0 -> String.format(Locale.US, "%,d views", viewCount)
                                    else -> ""
                                }
                                if (viewText.isNotEmpty()) {
                                    Text(
                                        text = viewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                val likeCount = state.playbackInfo?.likeCount ?: -1L
                                val likeText = when {
                                    likeCount >= 1_000_000 -> String.format(Locale.US, "%.1fM", likeCount / 1_000_000.0)
                                    likeCount >= 1_000 -> String.format(Locale.US, "%.1fk", likeCount / 1000.0)
                                    likeCount > 0 -> "$likeCount"
                                    else -> ""
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUp,
                                        contentDescription = "Likes",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    if (likeText.isNotEmpty()) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = likeText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Icon-only action buttons row: Background (doubles as Play/Pause), Pop-up (PiP), Queue, Speed, Share
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PlayerActionBarButton(
                                icon = when {
                                    !state.isBackgroundOnly -> Icons.Default.Headphones
                                    state.isPlaying -> Icons.Default.Pause
                                    else -> Icons.Default.PlayArrow
                                },
                                label = when {
                                    !state.isBackgroundOnly -> "Play in background"
                                    state.isPlaying -> "Pause background audio"
                                    else -> "Resume background audio"
                                },
                                active = state.isBackgroundOnly,
                                onClick = {
                                    if (state.isBackgroundOnly) {
                                        viewModel.togglePlayPause()
                                    } else {
                                        if (isFullscreen) {
                                            isFullscreen = false
                                            enteredViaAutoRotate = false
                                            hasSeenLandscapeOrientation = false
                                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        }
                                        viewModel.setBackgroundOnly(true)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )

                            if (PlayerPipHelper.isPipSupported(context)) {
                                PopupPlayerActionButton(
                                    onClick = {
                                        if (state.isBackgroundOnly) {
                                            viewModel.resumeFromBackground()
                                        }
                                        if (!isExpanded) {
                                            viewModel.expandPlayer()
                                        }
                                        PlayerPipHelper.enterPictureInPicture(
                                            context = context,
                                            videoWidth = state.videoWidth,
                                            videoHeight = state.videoHeight,
                                            sourceRectHint = videoSourceRect,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            PlayerActionBarButton(
                                icon = Icons.Default.QueueMusic,
                                label = if (queue.isNotEmpty()) "Queue · ${queue.size}" else "Queue",
                                active = queue.isNotEmpty(),
                                onClick = {
                                    showQueueSheet = true
                                },
                                modifier = Modifier.weight(1f),
                            )

                            val speedActive = state.playbackSpeed != 1.0f ||
                                state.skipSilenceEnabled ||
                                state.stableVolumeEnabled
                            PlayerActionBarButton(
                                icon = if (state.skipSilenceEnabled) Icons.Default.GraphicEq else Icons.Default.Speed,
                                label = buildString {
                                    append("Speed ")
                                    append(formatSpeedLabel(state.playbackSpeed))
                                    if (state.skipSilenceEnabled) append(" • Skip silence")
                                    if (state.stableVolumeEnabled) append(" • Stable volume")
                                },
                                active = speedActive,
                                onClick = {
                                    showSpeedSheet = true
                                },
                                modifier = Modifier.weight(1f),
                            )

                            val shareInfo = state.playbackInfo
                            PlayerActionBarButton(
                                icon = Icons.Default.Share,
                                label = "Share",
                                enabled = shareInfo != null && shareInfo.videoId.isNotBlank(),
                                onClick = {
                                    val info = shareInfo ?: return@PlayerActionBarButton
                                    val shareUrl = if (info.videoId.isNotBlank()) {
                                        "https://youtu.be/${info.videoId}"
                                    } else {
                                        info.originalUrl
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, info.title)
                                        putExtra(Intent.EXTRA_TEXT, shareUrl)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share video"))
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Description View (expandable/collapsible, only when non-empty)
                        if (hasDescription) {
                            AnimatedVisibility(
                                visible = isDescriptionExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp),
                                ) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.padding(bottom = 14.dp),
                                    )

                                    // 1. Timestamps / Chapters Section (shown at the top of description when available)
                                    if (chapters.isNotEmpty()) {
                                        Text(
                                            text = "Timestamps (${chapters.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .padding(vertical = 4.dp),
                                        ) {
                                            chapters.forEach { chapter ->
                                                val timestampStr = formatTime(chapter.startSeconds * 1000L)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            viewModel.seekTo(chapter.startSeconds * 1000L)
                                                            lastUserInteractionTime = System.currentTimeMillis()
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = colors.surface3,
                                                    ) {
                                                        Text(
                                                            text = timestampStr,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.accent,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = chapter.title,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = Color.White,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }

                                        if (!description.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(14.dp))
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                                modifier = Modifier.padding(bottom = 12.dp),
                                            )
                                        }
                                    }

                                    // 2. Full Description Body
                                    if (!description.isNullOrBlank()) {
                                        val uriHandler = LocalUriHandler.current
                                        val descType = state.playbackInfo?.descriptionType ?: DescriptionType.PLAIN_TEXT
                                        val formattedDescription = remember(description, descType) {
                                            formatDescriptionToAnnotatedString(
                                                content = description.orEmpty(),
                                                type = descType,
                                                uriHandler = uriHandler,
                                                linkColor = colors.accent,
                                                onSeekTo = { targetMs ->
                                                    viewModel.seekTo(targetMs)
                                                    lastUserInteractionTime = System.currentTimeMillis()
                                                },
                                            )
                                        }
                                        Text(
                                            text = formattedDescription,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f),
                                            lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.35f,
                                        )
                                    }
                                }
                            }
                        }

                        // Queue section (includes currently playing, played, and upcoming videos)
                        if (queue.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            PlayerQueueSection(
                                queue = queue,
                                currentQueueIndex = currentQueueIndex,
                                isPlaying = state.isPlaying,
                                isEnded = state.isEnded,
                                sleepTimer = sleepTimer,
                                onPlayItem = { index ->
                                    viewModel.playQueueIndex(index)
                                },
                                onRemoveItem = { index ->
                                    viewModel.removeQueueItem(index)
                                },
                                onShuffleQueue = {
                                    viewModel.shuffleQueue()
                                },
                                onClearQueue = {
                                    viewModel.clearQueue()
                                },
                                onOpenSleepTimer = {
                                    showSleepTimerDialog = true
                                },
                                onSaveAsPlaylist = {
                                    showSavePlaylistDialog = true
                                },
                                onOpenFullQueue = {
                                    showQueueSheet = true
                                },
                            )
                        }
                    }
                }

                // 5. THE SINGLE PERSISTENT VIDEO CONTAINER
                // Smoothly interpolates width, height, X offset, Y offset and corner radius
                val videoTop = lerpDp(metrics.videoTopPadding, statusBarHeight, progress)
                val videoShape = RoundedCornerShape(metrics.videoCornerRadius)

                val videoBoxModifier = when {
                    isInPipMode -> Modifier.fillMaxSize()
                    inFullscreenMode -> Modifier
                        .fillMaxSize()
                        .then(dragGestureModifier)
                    else -> Modifier
                        .offset {
                            IntOffset(
                                with(density) { metrics.videoStartPadding.roundToPx() },
                                with(density) { videoTop.roundToPx() },
                            )
                        }
                        .size(metrics.videoWidth, metrics.videoHeight)
                        .clip(videoShape)
                        .then(dragGestureModifier)
                }

                Box(
                    modifier = videoBoxModifier
                        .onGloballyPositioned { coords ->
                            val bounds = coords.boundsInWindow()
                            if (bounds.width > 0f && bounds.height > 0f) {
                                videoSourceRect = android.graphics.Rect(
                                    bounds.left.toInt(),
                                    bounds.top.toInt(),
                                    bounds.right.toInt(),
                                    bounds.bottom.toInt(),
                                )
                            }
                        }
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    // Persistent Video PlayerView / Thumbnail (never unmounts)
                    if (state.isBackgroundOnly && !isInPipMode) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val thumbUrl = state.playbackInfo?.thumbnailUrl
                            if (!thumbUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = thumbUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            if (progress > 0.5f) {
                                val bgScrimAlpha = ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(bgScrimAlpha)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.alpha(bgScrimAlpha),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.5f))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true, radius = 32.dp),
                                                onClick = {
                                                    viewModel.resumeFromBackground()
                                                    lastUserInteractionTime = System.currentTimeMillis()
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Resume video",
                                            tint = Color.White,
                                            modifier = Modifier.size(44.dp),
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "Playing in background",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                (LayoutInflater.from(ctx).inflate(R.layout.player_texture_view, null) as PlayerView).apply {
                                    this.player = viewModel.player
                                    useController = false
                                    resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    // Subtitles are rendered directly in Compose below so they
                                    // are 100% positioned bottom-center and unaffected by WebVTT line tags.
                                    subtitleView?.visibility = android.view.View.GONE
                                    subtitleView?.alpha = 0f
                                }
                            },
                            update = { playerView ->
                                if (playerView.player != viewModel.player) {
                                    playerView.player = viewModel.player
                                }
                                playerView.resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                                playerView.subtitleView?.visibility = android.view.View.GONE
                                playerView.subtitleView?.alpha = 0f
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // In-Player Subtitle overlay (positioned bottom-center with spacing from bottom)
                    val showSubtitleOverlay = !isInPipMode && state.selectedSubtitle != null && !state.isBackgroundOnly && progress > 0.5f && currentCues.isNotEmpty()
                    if (showSubtitleOverlay) {
                        val subtitleText = remember(currentCues) {
                            currentCues.mapNotNull { it.text?.toString() }
                                .filter { it.isNotBlank() }
                                .joinToString("\n")
                        }
                        if (subtitleText.isNotBlank()) {
                            val bottomSpace = when {
                                inFullscreenMode && controlsVisible -> 56.dp
                                inFullscreenMode -> 24.dp
                                controlsVisible -> 48.dp
                                else -> 24.dp
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        bottom = bottomSpace,
                                        start = if (inFullscreenMode) 32.dp else 16.dp,
                                        end = if (inFullscreenMode) 32.dp else 16.dp,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(4.dp),
                                ) {
                                    Text(
                                        text = subtitleText,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 14.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Buffering Spinner (Expanded only)
                    if (!isInPipMode && progress > 0.8f && (state.isResolving || state.isBuffering)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (controlsVisible) 0f else 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(48.dp),
                                    strokeWidth = 3.dp,
                                )
                                if (state.isResolving) {
                                    Text(
                                        text = "Resolving video stream...",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }

                    // Seek feedback badge: Left -10s
                    if (!isInPipMode && progress > 0.8f) {
                        AnimatedVisibility(
                            visible = seekFeedbackText != null && !seekFeedbackIsForward,
                            enter = fadeIn() + scaleIn(initialScale = 0.8f),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 40.dp),
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = CircleShape,
                                shadowElevation = 6.dp,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FastRewind,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "10s",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        // Seek feedback badge: Right +10s
                        AnimatedVisibility(
                            visible = seekFeedbackText != null && seekFeedbackIsForward,
                            enter = fadeIn() + scaleIn(initialScale = 0.8f),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 40.dp),
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = CircleShape,
                                shadowElevation = 6.dp,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FastForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "10s",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // On-Video Controls Overlay (NewPipe Styled, Expanded only)
                    if (!isInPipMode && !state.isEnded && metrics.overlayControlsAlpha > 0f && !state.isBackgroundOnly) {
                        AnimatedVisibility(
                            visible = (controlsVisible || isQualityMenuOpen || isAudioMenuOpen || isSubtitleMenuOpen) && state.error == null && metrics.isOverlayControlsInteractive,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = metrics.overlayControlsAlpha },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f)),
                            ) {
                                // Top row: Subtitle button (top left), Audio dropdown, Quality dropdown, Fullscreen
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent),
                                            ),
                                        )
                                        .padding(
                                            horizontal = if (inFullscreenMode) (if (isLandscape) 28.dp else 16.dp) else 12.dp,
                                            vertical = if (inFullscreenMode) (if (isLandscape) 14.dp else 24.dp) else 8.dp,
                                        ),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (inFullscreenMode) {
                                        IconButton(
                                            onClick = {
                                                isFullscreen = false
                                                enteredViaAutoRotate = false
                                                hasSeenLandscapeOrientation = false
                                                isManuallyLockedToPortrait = true
                                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                                lastUserInteractionTime = System.currentTimeMillis()
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.5f)),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Exit fullscreen",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier)
                                    }

                                    PlayerTopOverlayControlGroup {
                                        // Subtitles dropdown button (CC)
                                        val availableSubtitles = state.playbackInfo?.availableSubtitles.orEmpty()
                                        if (availableSubtitles.isNotEmpty()) {
                                            Box {
                                                val subActive = state.selectedSubtitle != null
                                                PlayerTopOverlayIconPill(
                                                    icon = if (subActive) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionOff,
                                                    contentDescription = "Subtitles",
                                                    label = state.selectedSubtitle,
                                                    tint = if (subActive) colors.onAccent else Color(0xFFF2F0EB),
                                                    containerColor = if (subActive) colors.accent else Color(0x8C000000),
                                                    onClick = {
                                                        isSubtitleMenuOpen = true
                                                        controlsVisible = true
                                                        lastUserInteractionTime = System.currentTimeMillis()
                                                    },
                                                )

                                                DropdownMenu(
                                                    expanded = isSubtitleMenuOpen,
                                                    onDismissRequest = {
                                                        isSubtitleMenuOpen = false
                                                        lastUserInteractionTime = System.currentTimeMillis()
                                                    },
                                                ) {
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = "Off",
                                                                fontWeight = if (state.selectedSubtitle == null) FontWeight.Bold else FontWeight.Normal,
                                                                color = if (state.selectedSubtitle == null) colors.accent else Color.Unspecified,
                                                            )
                                                        },
                                                        onClick = {
                                                            isSubtitleMenuOpen = false
                                                            lastUserInteractionTime = System.currentTimeMillis()
                                                            viewModel.setSubtitle(null)
                                                        },
                                                    )

                                                    availableSubtitles.forEach { sub ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = sub.displayName,
                                                                    fontWeight = if (sub.displayName == state.selectedSubtitle) FontWeight.Bold else FontWeight.Normal,
                                                                    color = if (sub.displayName == state.selectedSubtitle) colors.accent else Color.Unspecified,
                                                                )
                                                            },
                                                            onClick = {
                                                                isSubtitleMenuOpen = false
                                                                lastUserInteractionTime = System.currentTimeMillis()
                                                                viewModel.setSubtitle(sub.displayName)
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Speed, Skip Silence & Stable Volume button
                                        val isSpeedOrSkipActive = state.playbackSpeed != 1.0f ||
                                            state.skipSilenceEnabled ||
                                            state.stableVolumeEnabled
                                        PlayerTopOverlayIconPill(
                                            icon = if (state.skipSilenceEnabled) Icons.Default.GraphicEq else Icons.Default.Speed,
                                            contentDescription = "Playback speed, skip silence & stable volume",
                                            label = formatSpeedLabel(state.playbackSpeed),
                                            tint = if (isSpeedOrSkipActive) colors.onAccent else Color(0xFFF2F0EB),
                                            containerColor = if (isSpeedOrSkipActive) colors.accent else Color(0x8C000000),
                                            onClick = {
                                                showSpeedSheet = true
                                                controlsVisible = true
                                                lastUserInteractionTime = System.currentTimeMillis()
                                            },
                                        )

                                        // Audio track selection with dropdown
                                        val availableTracks = state.playbackInfo?.availableAudioTracks.orEmpty()
                                        if (availableTracks.isNotEmpty()) {
                                            Box {
                                                PlayerTopOverlayIconPill(
                                                    icon = Icons.Filled.Audiotrack,
                                                    contentDescription = "Audio language",
                                                    label = state.audioTrack ?: availableTracks.firstOrNull() ?: "Audio",
                                                    onClick = {
                                                        isAudioMenuOpen = true
                                                        controlsVisible = true
                                                        lastUserInteractionTime = System.currentTimeMillis()
                                                    },
                                                )

                                                DropdownMenu(
                                                    expanded = isAudioMenuOpen,
                                                    onDismissRequest = {
                                                        isAudioMenuOpen = false
                                                        lastUserInteractionTime = System.currentTimeMillis()
                                                    },
                                                ) {
                                                    availableTracks.forEach { track ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    text = track,
                                                                    fontWeight = if (track == state.audioTrack) FontWeight.Bold else FontWeight.Normal,
                                                                    color = if (track == state.audioTrack) colors.accent else Color.Unspecified,
                                                                )
                                                            },
                                                            onClick = {
                                                                isAudioMenuOpen = false
                                                                lastUserInteractionTime = System.currentTimeMillis()
                                                                viewModel.setAudioTrack(track)
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Quality button with dropdown
                                        Box {
                                            PlayerTopOverlayPill(
                                                onClick = {
                                                    isQualityMenuOpen = true
                                                    controlsVisible = true
                                                    lastUserInteractionTime = System.currentTimeMillis()
                                                },
                                            ) {
                                                Text(
                                                    text = state.videoQuality ?: "720p",
                                                    color = Color(0xFFF2F0EB),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }

                                            DropdownMenu(
                                                expanded = isQualityMenuOpen,
                                                onDismissRequest = {
                                                    isQualityMenuOpen = false
                                                    lastUserInteractionTime = System.currentTimeMillis()
                                                },
                                            ) {
                                                val available = state.playbackInfo?.availableQualities.orEmpty().ifEmpty {
                                                    listOf("1080p", "720p", "480p", "360p", "240p", "144p")
                                                }
                                                available.forEach { q ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = q,
                                                                fontWeight = if (q == state.videoQuality) FontWeight.Bold else FontWeight.Normal,
                                                                color = if (q == state.videoQuality) colors.accent else Color.Unspecified,
                                                            )
                                                        },
                                                        onClick = {
                                                            isQualityMenuOpen = false
                                                            lastUserInteractionTime = System.currentTimeMillis()
                                                            viewModel.setQuality(q)
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        // Queue badge pill
                                        PlayerTopOverlayPill(
                                            onClick = {
                                                showQueueSheet = true
                                                lastUserInteractionTime = System.currentTimeMillis()
                                            },
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (queue.isNotEmpty()) {
                                                        Badge(
                                                            containerColor = colors.accent,
                                                            contentColor = colors.onAccent,
                                                        ) {
                                                            Text("${queue.size}")
                                                        }
                                                    }
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.QueueMusic,
                                                    contentDescription = "Queue",
                                                    tint = Color(0xFFF2F0EB),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }

                                        // Fullscreen toggle pill
                                        PlayerTopOverlayIconPill(
                                            icon = if (inFullscreenMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                            contentDescription = if (inFullscreenMode) "Exit fullscreen" else "Fullscreen",
                                            onClick = {
                                                if (inFullscreenMode) {
                                                    isFullscreen = false
                                                    enteredViaAutoRotate = false
                                                    hasSeenLandscapeOrientation = false
                                                    isManuallyLockedToPortrait = true
                                                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                                } else {
                                                    isFullscreen = true
                                                    enteredViaAutoRotate = false
                                                    hasSeenLandscapeOrientation = false
                                                    isManuallyLockedToPortrait = false
                                                    if (isVerticalVideo) {
                                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                                    } else {
                                                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                                    }
                                                }
                                                lastUserInteractionTime = System.currentTimeMillis()
                                            },
                                        )
                                    }
                                }

                                // Center: Previous / Play-Pause / Next controls
                                if (!state.isBuffering && !state.isResolving) {
                                    Row(
                                        modifier = Modifier.align(Alignment.Center),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                                    ) {
                                        // Previous video button
                                        IconButton(
                                            onClick = {
                                                viewModel.playPrevious()
                                                lastUserInteractionTime = System.currentTimeMillis()
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SkipPrevious,
                                                contentDescription = "Previous video",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }

                                        // Play / Pause button
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(bounded = true, radius = 32.dp),
                                                    onClick = {
                                                        viewModel.togglePlayPause()
                                                        lastUserInteractionTime = System.currentTimeMillis()
                                                    },
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                                tint = Color.White,
                                                modifier = Modifier.size(44.dp),
                                            )
                                        }

                                        // Next video button
                                        IconButton(
                                            onClick = {
                                                viewModel.playNext()
                                                lastUserInteractionTime = System.currentTimeMillis()
                                            },
                                            enabled = hasNextInQueue,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = if (hasNextInQueue) 0.35f else 0.15f)),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SkipNext,
                                                contentDescription = "Next video",
                                                tint = if (hasNextInQueue) Color.White else Color.White.copy(alpha = 0.35f),
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }
                                    }
                                }

                                // Bottom row: Machined Hardware Timeline Scrubber + Chapters
                                val overlayChapters = state.playbackInfo?.chapters.orEmpty()

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                                            ),
                                        )
                                        .padding(
                                            horizontal = if (inFullscreenMode) (if (isLandscape) 28.dp else 16.dp) else 14.dp,
                                            vertical = if (inFullscreenMode) (if (isLandscape) 12.dp else 24.dp) else 6.dp,
                                        ),
                                ) {
                                    PlayerScrubber(
                                        currentPositionMs = state.currentPositionMs,
                                        durationMs = state.durationMs,
                                        scrubPositionMs = scrubPositionMs,
                                        chapters = overlayChapters,
                                        onScrubChange = { posMs ->
                                            scrubPositionMs = posMs
                                            lastUserInteractionTime = System.currentTimeMillis()
                                        },
                                        onScrubFinished = { posMs ->
                                            viewModel.seekTo(posMs)
                                            scrubPositionMs = null
                                            lastUserInteractionTime = System.currentTimeMillis()
                                        },
                                        onOpenChapters = {
                                            showChaptersSheet = true
                                            lastUserInteractionTime = System.currentTimeMillis()
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Ended Replay Overlay
                    if (!isInPipMode && state.isEnded && state.error == null && !state.isResolving) {
                        PlayerEndedOverlay(
                            thumbnailUrl = state.playbackInfo?.thumbnailUrl,
                            title = state.playbackInfo?.title.orEmpty(),
                            onReplay = {
                                viewModel.replay()
                                controlsVisible = true
                                lastUserInteractionTime = System.currentTimeMillis()
                            },
                        )
                    }

                    // Error overlay
                    val activeError = state.userError
                    if (!isInPipMode && activeError != null && progress > 0.5f) {
                        val errorIcon = when (activeError.kind) {
                            ErrorKind.UPCOMING -> Icons.Rounded.Schedule
                            ErrorKind.RESTRICTED -> Icons.Rounded.Lock
                            ErrorKind.UNAVAILABLE -> Icons.Rounded.Block
                            ErrorKind.NETWORK -> Icons.Rounded.WifiOff
                            ErrorKind.GENERIC -> Icons.Rounded.ErrorOutline
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.86f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(
                                            Color.White.copy(alpha = 0.10f),
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = errorIcon,
                                        contentDescription = null,
                                        tint = Color.White.copy(
                                            alpha = if (activeError.kind == ErrorKind.UPCOMING) 0.92f else 0.82f,
                                        ),
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Text(
                                    text = activeError.title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = activeError.message,
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                                if (activeError.canRetry) {
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Button(onClick = { viewModel.retry() }) {
                                        Icon(Icons.Default.Refresh, contentDescription = null)
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                }

                // Inset spacer so the surface background extends cleanly behind navigation bars when docked in portrait
                if (!inFullscreenMode) {
                    Spacer(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsBottomHeight(WindowInsets.navigationBars),
                    )
                }
            }
        }
    }

    // ── Bedtime restriction dialog ───────────────────────────────────────────
    if (parentalRestriction.isBedtimeRestricted) {
        AlertDialog(
            onDismissRequest = { /* Modal: require action */ },
            icon = {
                Icon(
                    Icons.Default.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = { Text("Bedtime Schedule Active") },
            text = {
                Text(
                    "It's bedtime! 🌙 Playback is locked until morning to ensure healthy rest.\n\nA parent can unlock playback if needed.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.requestParentalUnlock() }) {
                    Text("Parent Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.stop()
                    onNavigateBack()
                }) {
                    Text("Close")
                }
            },
        )
    }

    // ── Daily Screen Time restriction dialog ───────────────────────────────────
    if (parentalRestriction.isScreenTimeRestricted) {
        AlertDialog(
            onDismissRequest = { /* Modal: require action */ },
            icon = {
                Icon(
                    Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = { Text("Daily Limit Reached") },
            text = {
                Text(
                    "You've reached your daily screen time limit! ⏳ Take a break and explore other activities.\n\nA parent can unlock playback if needed.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.requestParentalUnlock() }) {
                    Text("Parent Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.stop()
                    onNavigateBack()
                }) {
                    Text("Close")
                }
            },
        )
    }

    // ── Parental Unlock Dialog ───────────────────────────────────────────────
    if (parentalRestriction.showUnlockDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissParentalUnlockDialog() },
            title = { Text("Parent Authentication") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter Parent Master Password to unlock playback:")
                    OutlinedTextField(
                        value = parentalRestriction.unlockPasswordInput,
                        onValueChange = { viewModel.onParentalUnlockPasswordChange(it) },
                        label = { Text("Parent Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = parentalRestriction.unlockError != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (parentalRestriction.unlockError != null) {
                        Text(
                            text = parentalRestriction.unlockError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.submitParentalUnlock() },
                    enabled = parentalRestriction.unlockPasswordInput.isNotBlank(),
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissParentalUnlockDialog() }) {
                    Text("Cancel")
                }
            },
        )
    }

    // ── Queue Management Bottom Sheet ─────────────────────────────────────────
    if (showQueueSheet) {
        PlayerQueueBottomSheet(
            queue = queue,
            currentQueueIndex = currentQueueIndex,
            isPlaying = state.isPlaying,
            isEnded = state.isEnded,
            sleepTimer = sleepTimer,
            onPlayIndex = { index ->
                viewModel.playQueueIndex(index)
            },
            onRemoveIndex = { index ->
                viewModel.removeQueueItem(index)
            },
            onShuffleQueue = {
                viewModel.shuffleQueue()
            },
            onClearQueue = {
                viewModel.clearQueue()
            },
            onOpenSleepTimer = {
                showSleepTimerDialog = true
            },
            onSaveAsPlaylist = {
                showSavePlaylistDialog = true
            },
            onDismiss = {
                showQueueSheet = false
            },
        )
    }

    // ── Sleep Timer Dialog ────────────────────────────────────────────────────
    if (showSleepTimerDialog) {
        SleepTimerDialog(
            sleepTimer = sleepTimer,
            onSetMinutes = { minutes ->
                viewModel.startSleepTimer(minutes)
                showSleepTimerDialog = false
            },
            onSetEndOfVideo = {
                viewModel.setSleepTimerEndOfVideo()
                showSleepTimerDialog = false
            },
            onCancelTimer = {
                viewModel.cancelSleepTimer()
                showSleepTimerDialog = false
            },
            onDismiss = {
                showSleepTimerDialog = false
            },
        )
    }

    // ── Save Queue as Playlist Dialog ─────────────────────────────────────────
    if (showSavePlaylistDialog) {
        SaveQueueToPlaylistDialog(
            currentVideo = state.playbackInfo,
            queue = queue,
            currentQueueIndex = currentQueueIndex,
            existingPlaylists = localPlaylists,
            onSaveNew = { name, includeCurrent ->
                viewModel.saveQueueAsNewPlaylist(name, includeCurrent) { savedName ->
                    val total = if (queue.isNotEmpty()) {
                        if (includeCurrent || currentQueueIndex !in queue.indices) queue.size else (queue.size - 1).coerceAtLeast(0)
                    } else if (includeCurrent && state.playbackInfo != null) 1 else 0
                    Toast.makeText(context, "Saved $total videos to '$savedName'", Toast.LENGTH_SHORT).show()
                }
                showSavePlaylistDialog = false
            },
            onSaveExisting = { playlistId, playlistName, includeCurrent ->
                viewModel.addQueueToExistingPlaylist(playlistId, playlistName, includeCurrent) { savedName ->
                    val total = if (queue.isNotEmpty()) {
                        if (includeCurrent || currentQueueIndex !in queue.indices) queue.size else (queue.size - 1).coerceAtLeast(0)
                    } else if (includeCurrent && state.playbackInfo != null) 1 else 0
                    Toast.makeText(context, "Added $total videos to '$savedName'", Toast.LENGTH_SHORT).show()
                }
                showSavePlaylistDialog = false
            },
            onDismiss = {
                showSavePlaylistDialog = false
            },
        )
    }

    // ── Playback Speed, Skip Silence & Stable Volume Sheet ────────────────────
    if (showSpeedSheet) {
        PlaybackSpeedDialSheet(
            playbackSpeed = state.playbackSpeed,
            skipSilenceEnabled = state.skipSilenceEnabled,
            stableVolumeEnabled = state.stableVolumeEnabled,
            onSpeedChange = { speed ->
                viewModel.setPlaybackSpeed(speed)
                lastUserInteractionTime = System.currentTimeMillis()
            },
            onSkipSilenceChange = { enabled ->
                viewModel.setSkipSilenceEnabled(enabled)
                lastUserInteractionTime = System.currentTimeMillis()
            },
            onStableVolumeChange = { enabled ->
                viewModel.setStableVolumeEnabled(enabled)
                lastUserInteractionTime = System.currentTimeMillis()
            },
            onDismiss = {
                showSpeedSheet = false
            },
        )
    }

    // ── Video Chapters Section Sheet (YouTube-style section cards) ────────────
    if (showChaptersSheet) {
        val chaptersList = state.playbackInfo?.chapters.orEmpty()
        PlayerChaptersSheet(
            chapters = chaptersList,
            currentPositionMs = state.currentPositionMs,
            durationMs = state.durationMs,
            thumbnailUrl = state.playbackInfo?.thumbnailUrl,
            onSelectChapter = { chapter ->
                viewModel.seekTo(chapter.startSeconds * 1000L)
                lastUserInteractionTime = System.currentTimeMillis()
                showChaptersSheet = false
            },
            onDismiss = {
                showChaptersSheet = false
            },
        )
    }
}

private fun formatSpeedLabel(speed: Float): String {
    val rounded = kotlin.math.round(speed * 100f) / 100f
    return if (rounded % 1.0f == 0f) {
        "${rounded.toInt()}x"
    } else if ((rounded * 10f) % 1.0f == 0f) {
        String.format(Locale.US, "%.1fx", rounded)
    } else {
        String.format(Locale.US, "%.2fx", rounded)
    }
}

@Composable
private fun SleepTimerDialog(
    sleepTimer: SleepTimerInfo,
    onSetMinutes: (Int) -> Unit,
    onSetEndOfVideo: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface1,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        icon = {
            Icon(
                imageVector = Icons.Default.Bedtime,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Sleep Timer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (sleepTimer.isActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.surface3,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (sleepTimer.isEndOfVideo) "Active: Stops at end of video"
                                else "Active: ${formatSleepTime(sleepTimer.remainingSeconds)} remaining",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onCancelTimer) {
                                Text("Turn Off", color = colors.destructive)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                val options = listOf(
                    15 to "15 minutes",
                    30 to "30 minutes",
                    45 to "45 minutes",
                    60 to "60 minutes",
                )

                options.forEach { (mins, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSetMinutes(mins) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (sleepTimer.isActive && !sleepTimer.isEndOfVideo && (sleepTimer.remainingSeconds + 59) / 60 == mins.toLong()) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSetEndOfVideo() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "End of this video",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (sleepTimer.isActive && sleepTimer.isEndOfVideo) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun SaveQueueToPlaylistDialog(
    currentVideo: ResolvedPlaybackInfo?,
    queue: List<PlayQueueItem>,
    currentQueueIndex: Int,
    existingPlaylists: List<LocalPlaylistWithCount>,
    onSaveNew: (name: String, includeCurrent: Boolean) -> Unit,
    onSaveExisting: (playlistId: String, playlistName: String, includeCurrent: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SelectTubeTheme.colors
    var newPlaylistName by rememberSaveable { mutableStateOf("") }
    var includeCurrentVideo by rememberSaveable { mutableStateOf(currentVideo != null) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val hasOtherItems = if (currentQueueIndex in queue.indices) queue.size > 1 else queue.isNotEmpty()
    val totalVideos = if (queue.isNotEmpty()) {
        if (includeCurrentVideo || currentQueueIndex !in queue.indices) queue.size else (queue.size - 1).coerceAtLeast(0)
    } else {
        if (includeCurrentVideo && currentVideo != null) 1 else 0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface1,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        icon = {
            Icon(
                imageVector = Icons.Default.PlaylistAdd,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Save Queue as Playlist",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "$totalVideos video${if (totalVideos == 1) "" else "s"} will be saved",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                if (currentVideo != null && hasOtherItems) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { includeCurrentVideo = !includeCurrentVideo }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (includeCurrentVideo) colors.accent else colors.hairlineStrong,
                            modifier = Modifier.size(18.dp),
                        ) {
                            if (includeCurrentVideo) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.onAccent,
                                    modifier = Modifier.padding(2.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Include currently playing video",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    }
                }

                if (existingPlaylists.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { selectedTab = 0 },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedTab == 0) colors.surface3 else colors.surface2,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "New Playlist",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 0) colors.accent else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                        Surface(
                            onClick = { selectedTab = 1 },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedTab == 1) colors.surface3 else colors.surface2,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Existing (${existingPlaylists.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 1) colors.accent else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }

                if (selectedTab == 0 || existingPlaylists.isEmpty()) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Playlist Name") },
                        placeholder = { Text("e.g. My Watch Queue") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(existingPlaylists) { _, playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSaveExisting(playlist.id, playlist.name, includeCurrentVideo)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${playlist.videoCount} videos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.PlaylistAdd,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedTab == 0 || existingPlaylists.isEmpty()) {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onSaveNew(newPlaylistName.trim(), includeCurrentVideo)
                        }
                    },
                    enabled = newPlaylistName.isNotBlank() && totalVideos > 0,
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatSleepTime(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins >= 60) {
        val hrs = mins / 60
        val remMins = mins % 60
        "${hrs}h ${remMins}m"
    } else if (mins > 0) {
        "${mins}m ${secs}s"
    } else {
        "${secs}s"
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun setFullscreen(activity: Activity, fullscreen: Boolean) {
    val window = activity.window ?: return
    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
    if (fullscreen) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val params = window.attributes
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = params
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val params = window.attributes
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
            window.attributes = params
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        insetsController.show(WindowInsetsCompat.Type.systemBars())
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun plainTextToHtml(text: String): String {
    val escaped = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    val urlRegex = Regex("""(https?://[^\s<]+)""")
    val linked = urlRegex.replace(escaped) { match ->
        val url = match.value
        "<a href=\"$url\">$url</a>"
    }
    return linked.replace("\n", "<br>")
}

private fun markdownToHtml(text: String): String {
    // 1. Markdown links [text](url)
    val mdLinkRegex = Regex("""\[([^\]]+)\]\((https?://[^\s)]+)\)""")
    var result = mdLinkRegex.replace(text) { match ->
        val linkText = match.groupValues[1]
        val url = match.groupValues[2]
        "<a href=\"$url\">$linkText</a>"
    }
    // 2. Bold **text** or __text__
    result = result.replace(Regex("""\*\*(.+?)\*\*"""), "<b>$1</b>")
    result = result.replace(Regex("""__(.+?)__"""), "<b>$1</b>")
    // 3. Italic *text* or _text_
    result = result.replace(Regex("""(?<!\*)\*(?!\*)(.+?)(?<!\*)\*(?!\*)"""), "<i>$1</i>")
    result = result.replace(Regex("""(?<!_)_(?!_)(.+?)(?<!_)_(?!_)"""), "<i>$1</i>")
    // 4. Headers: # Header
    result = result.replace(Regex("""(?m)^#{1,6}\s*(.*)$"""), "<b>$1</b><br>")
    // 5. Bare URLs not already in href
    val bareUrlRegex = Regex("""(?<!href=")(https?://[^\s<")]+)""")
    result = bareUrlRegex.replace(result) { match ->
        val url = match.value
        "<a href=\"$url\">$url</a>"
    }
    return result.replace("\n", "<br>")
}

private fun timestampToSeconds(ts: String): Long? {
    val parts = ts.split(':').mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60L + parts[1]
        3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
        else -> null
    }
}

private fun linkifyRawTimestamps(html: String): String {
    val pattern = Regex("""(?<![0-9:a-zA-Z/="\'_])(\b(?:\d{1,2}:)?[0-5]?\d:[0-5]\d\b)(?![0-9:a-zA-Z/="\'_])""")
    val tagSplit = Regex("""(<a\b[^>]*>.*?</a>)""", RegexOption.IGNORE_CASE)
    val tokens = tagSplit.split(html)
    val matches = tagSplit.findAll(html).map { it.value }.toList()

    val result = StringBuilder()
    for (i in tokens.indices) {
        val token = tokens[i]
        val replaced = pattern.replace(token) { m ->
            val ts = m.groupValues[1]
            val sec = timestampToSeconds(ts)
            if (sec != null) {
                "<a href=\"selecttube://seek?seconds=$sec\">$ts</a>"
            } else {
                ts
            }
        }
        result.append(replaced)
        if (i < matches.size) {
            result.append(matches[i])
        }
    }
    return result.toString()
}

private fun parseTimeParamToMs(timeParam: String): Long? {
    val clean = timeParam.trim().lowercase(Locale.ROOT)
    if (clean.all { it.isDigit() }) {
        return clean.toLongOrNull()?.times(1000L)
    }
    if (clean.endsWith("s") && clean.dropLast(1).all { it.isDigit() }) {
        return clean.dropLast(1).toLongOrNull()?.times(1000L)
    }

    val parts = Regex("""(\d+)([hms])""").findAll(clean).toList()
    if (parts.isNotEmpty()) {
        var totalSeconds = 0L
        for (part in parts) {
            val count = part.groupValues[1].toLongOrNull() ?: 0L
            when (part.groupValues[2]) {
                "h" -> totalSeconds += count * 3600L
                "m" -> totalSeconds += count * 60L
                "s" -> totalSeconds += count
            }
        }
        return totalSeconds * 1000L
    }
    return null
}

private fun parseTimestampToMs(url: String): Long? {
    // 1. Inbuilt selecttube://seek link
    val stMatch = Regex("""selecttube://seek\?(?:ms=(\d+)|seconds=(\d+))""").find(url)
    if (stMatch != null) {
        val msStr = stMatch.groupValues[1]
        val secStr = stMatch.groupValues[2]
        if (msStr.isNotEmpty()) return msStr.toLongOrNull()
        if (secStr.isNotEmpty()) return (secStr.toLongOrNull() ?: 0L) * 1000L
    }

    // 2. YouTube timestamp URL parameters (?t=..., &t=..., #t=..., ?time_continue=..., &time_continue=...)
    val ytTimeMatch = Regex("""(?:[?&#]t=|time_continue=)([0-9hmsHMS]+)""").find(url)
    if (ytTimeMatch != null) {
        val timeParam = ytTimeMatch.groupValues[1]
        return parseTimeParamToMs(timeParam)
    }

    return null
}

private fun formatDescriptionToAnnotatedString(
    content: String,
    type: DescriptionType,
    uriHandler: UriHandler,
    linkColor: Color,
    onSeekTo: (Long) -> Unit,
): AnnotatedString {
    val baseHtml = when (type) {
        DescriptionType.HTML -> content
        DescriptionType.MARKDOWN -> markdownToHtml(content)
        DescriptionType.PLAIN_TEXT -> plainTextToHtml(content)
    }

    val finalHtml = linkifyRawTimestamps(baseHtml)

    return try {
        AnnotatedString.fromHtml(
            htmlString = finalHtml,
            linkStyles = TextLinkStyles(
                style = SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline,
                ),
            ),
            linkInteractionListener = { link ->
                if (link is LinkAnnotation.Url) {
                    val targetMs = parseTimestampToMs(link.url)
                    if (targetMs != null) {
                        onSeekTo(targetMs)
                    } else {
                        try {
                            uriHandler.openUri(link.url)
                        } catch (_: Exception) {
                            // Ignore unhandled links
                        }
                    }
                }
            },
        )
    } catch (_: Exception) {
        AnnotatedString(content)
    }
}
