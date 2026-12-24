package com.selecttube.app.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.selecttube.app.MainActivity
import com.selecttube.app.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val LOG_TAG = "SelectTubeMedia"

internal fun shouldStopPlaybackService(isIdle: Boolean, playWhenReady: Boolean, isResolving: Boolean): Boolean =
    isIdle && !playWhenReady && !isResolving

internal fun shouldKeepPlaybackForeground(
    startInForegroundRequired: Boolean,
    isResolving: Boolean,
    playWhenReady: Boolean,
): Boolean = startInForegroundRequired || isResolving || playWhenReady

@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var playerManager: PlayerManager

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    // Set to true once we have called startForeground() this service lifecycle.
    private var isForegroundStarted = false

    private val customCommandSeekBack = SessionCommand(ACTION_SEEK_BACKWARD_10S, Bundle.EMPTY)
    private val customCommandSeekForward = SessionCommand(ACTION_SEEK_FORWARD_10S, Bundle.EMPTY)

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            stopIfIdleAndNotPlaying(playbackState == Player.STATE_IDLE)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            stopIfIdleAndNotPlaying(playerManager.player.playbackState == Player.STATE_IDLE)
        }
    }

    private fun hasNextInQueue(): Boolean {
        val queue = playerManager.queue.value
        val idx = playerManager.currentQueueIndex.value
        return idx in 0 until queue.lastIndex
    }

    override fun onCreate() {
        super.onCreate()

        // Channel is already registered in SelectTubeApp.onCreate(); this is a safety net.
        ensureNotificationChannel()

        // The notification provider MUST use the same NOTIFICATION_ID and CHANNEL_ID as the
        // placeholder we post in promoteForeground(). If the IDs differ, Media3 posts a second,
        // separate notification instead of replacing ours, and the placeholder stays forever.
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setNotificationId(NOTIFICATION_ID)   // must match the ID used in startForeground()
            .setChannelId(CHANNEL_ID)              // must match the channel used in startForeground()
            .setChannelName(R.string.playback_notification_channel_name)
            .build()
        setMediaNotificationProvider(notificationProvider)

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val sharedPlayer = playerManager.player
        Log.d(LOG_TAG, "PlaybackService.onCreate: binding MediaSession to player ${sharedPlayer.hashCode()}")

        sharedPlayer.addListener(playerListener)

        // Wrap ExoPlayer so Android's media notification always advertises Next (⏭)
        // whenever PlayerManager's in-memory queue has another video after the current one,
        // even before ExoPlayer finishes preloading it.
        val sessionPlayer = object : ForwardingPlayer(sharedPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                val base = super.getAvailableCommands()
                return if (hasNextInQueue()) {
                    base.buildUpon()
                        .add(Player.COMMAND_SEEK_TO_NEXT)
                        .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                        .build()
                } else {
                    base
                }
            }

            override fun isCommandAvailable(command: Int): Boolean {
                if ((command == Player.COMMAND_SEEK_TO_NEXT || command == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM) &&
                    hasNextInQueue()
                ) {
                    return true
                }
                return super.isCommandAvailable(command)
            }

            override fun hasNextMediaItem(): Boolean {
                return hasNextInQueue() || super.hasNextMediaItem()
            }

            override fun seekToNext() {
                if (hasNextInQueue()) {
                    playerManager.playNextFromQueue()
                } else {
                    super.seekToNext()
                }
            }

            override fun seekToNextMediaItem() {
                if (hasNextInQueue()) {
                    playerManager.playNextFromQueue()
                } else {
                    super.seekToNextMediaItem()
                }
            }
        }

        val seekBackButton = CommandButton.Builder()
            .setDisplayName("-10s")
            .setIconResId(android.R.drawable.ic_media_rew)
            .setSessionCommand(customCommandSeekBack)
            .build()

        val seekForwardButton = CommandButton.Builder()
            .setDisplayName("+10s")
            .setIconResId(android.R.drawable.ic_media_ff)
            .setSessionCommand(customCommandSeekForward)
            .build()

        val session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCustomLayout(listOf(seekBackButton, seekForwardButton))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                ): MediaSession.ConnectionResult {
                    val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(customCommandSeekBack)
                        .add(customCommandSeekForward)
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(sessionCommands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        ACTION_SEEK_BACKWARD_10S -> playerManager.seekBackward(10_000L)
                        ACTION_SEEK_FORWARD_10S -> playerManager.seekForward(10_000L)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
        mediaSession = session
        addSession(session)

        // Trigger notification refresh whenever the queue or current index changes
        serviceScope.launch {
            combine(playerManager.queue, playerManager.currentQueueIndex) { _, _ ->
                hasNextInQueue()
            }.collect {
                mediaSession?.let { s ->
                    onUpdateNotification(s, startInForegroundRequired = playerManager.player.playWhenReady)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Let MediaSessionService handle its own bookkeeping first.
        super.onStartCommand(intent, flags, startId)
        Log.d(
            LOG_TAG,
            "PlaybackService.onStartCommand: playWhenReady=${playerManager.player.playWhenReady}, " +
                "playbackState=${playerManager.player.playbackState}, " +
                "isForegroundStarted=$isForegroundStarted",
        )

        if (!isForegroundStarted) {
            promoteForeground()
        }

        return START_NOT_STICKY
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val shouldStayForeground = shouldKeepPlaybackForeground(
            startInForegroundRequired = startInForegroundRequired,
            isResolving = playerManager.playbackState.value.isResolving,
            playWhenReady = session.player.playWhenReady,
        )
        Log.d(
            LOG_TAG,
            "PlaybackService.onUpdateNotification called with title: '${session.player.mediaMetadata.title}', " +
                "startInForegroundRequired=$startInForegroundRequired, shouldStayForeground=$shouldStayForeground",
        )

        super.onUpdateNotification(session, shouldStayForeground)
        isForegroundStarted = true
    }

    private fun stopIfIdleAndNotPlaying(isIdle: Boolean) {
        val player = playerManager.player
        if (shouldStopPlaybackService(isIdle, player.playWhenReady, playerManager.playbackState.value.isResolving)) {
            Log.d(LOG_TAG, "PlaybackService: player IDLE and not playing → stopSelf()")
            stopSelf()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        Log.d(LOG_TAG, "PlaybackService.onGetSession called: ${controllerInfo.packageName}")
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = playerManager.player
        val isResolving = playerManager.playbackState.value.isResolving
        if (!isResolving &&
            (!player.playWhenReady || player.playbackState == Player.STATE_ENDED)
        ) {
            Log.d(LOG_TAG, "PlaybackService.onTaskRemoved: not playing → stopSelf()")
            stopSelf()
        }
    }

    override fun onDestroy() {
        Log.d(LOG_TAG, "PlaybackService.onDestroy")
        serviceScope.cancel()
        playerManager.player.removeListener(playerListener)
        mediaSession?.run {
            removeSession(this)
            // Do NOT release the player — it is a @Singleton managed by PlayerManager.
            release()
            mediaSession = null
        }
        isForegroundStarted = false
        super.onDestroy()
    }

    private fun promoteForeground() {
        val notification = buildLoadingNotification()
        startForeground(NOTIFICATION_ID, notification)
        isForegroundStarted = true
        Log.d(LOG_TAG, "PlaybackService.promoteForeground: startForeground(id=$NOTIFICATION_ID) called")
    }

    private fun buildLoadingNotification(): Notification {
        val builder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Loading…")
            .setOngoing(true)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val manager = getSystemService(android.app.NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = android.app.NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playback_notification_channel_name),
                    android.app.NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Media controls for video and audio playback"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        private const val TAG = "PlaybackService"
        const val CHANNEL_ID = "select_tube_playback_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_SEEK_BACKWARD_10S = "com.selecttube.app.action.SEEK_BACKWARD_10S"
        const val ACTION_SEEK_FORWARD_10S = "com.selecttube.app.action.SEEK_FORWARD_10S"
    }
}
