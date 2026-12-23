package com.estebancoloradogonzalez.sonus.service.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import kotlin.random.Random

/**
 * Foreground `mediaPlayback` host of the Playback Engine (blueprint C-02, ADR-007). A Media3
 * [MediaSessionService]: it owns the [ExoPlayer] and publishes a [MediaSession] so the engine survives
 * the UI ([RNF-04]) and Media3 manages the persistent transport notification ([RF-13]). Audio focus
 * and becoming-noisy are handled by ExoPlayer's built-ins ([RF-10]/[RF-11] baseline; full ducking is
 * US-014+). On [ACTION_PLAY_CURRENT] it hydrates and plays the persisted session (`TRG-PLAY-01`).
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    @Inject
    lateinit var activePlaybackDao: ActivePlaybackDao

    @Inject
    lateinit var playbackStateDao: PlaybackStateDao

    @Inject
    lateinit var nowPlayingBus: NowPlayingBus

    @Inject
    lateinit var queueRequests: QueueRequests

    @Inject
    lateinit var sessionRepository: SessionRepository

    @Inject
    lateinit var random: Random

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var mediaSession: MediaSession? = null
    private var sonusPlayer: SonusPlayer? = null
    private var closure: SessionClosure? = null
    private var isKeptAlive = false

    override fun onCreate() {
        super.onCreate()
        val audioAttributes =
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        // handleAudioFocus = true: ExoPlayer negotiates audio focus itself ([RF-10] baseline).
        val exoPlayer =
            ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        // Wrap the engine so every transport order from any surface (C1 or C3 media buttons routed by the
        // MediaSession) goes through a single point (`TRG-PLAY-02` to `08`, §5.1).
        val loadedQueue = LoadedQueue(activePlaybackDao)
        val session = SessionPersistenceCoordinator(loadedQueue, sessionRepository)
        val engine = Media3SkipEngine(exoPlayer)
        val skips = TrackSkipCoordinator(engine, loadedQueue, session, scope)
        val seeks = TrackSeekCoordinator(engine, skips, session, scope)
        val stops = TrackStopCoordinator(engine, skips, session, scope)
        val repeats = TrackRepeatCoordinator(engine, session, scope)
        val shuffles = TrackShuffleCoordinator(engine, skips, session, scope, random)
        val queueLock = Mutex()
        val enqueues = TrackEnqueueCoordinator(engine, skips, loadedQueue, session, queueLock)
        val removals = TrackRemovalCoordinator(engine, skips, seeks, loadedQueue, session, queueLock)
        val reorders = TrackReorderCoordinator(engine, skips, seeks, loadedQueue, session, queueLock)
        val points = ListeningPointCoordinator(skips, loadedQueue, session, scope)
        val coordinators = PlaybackCoordinators(skips, seeks, repeats, shuffles, enqueues, removals, reorders, points)
        val closedSessionPlayer = ClosedSessionPlayer(SkipCommandsPlayer(exoPlayer), skips, stops)
        val persistingPlayer = PersistingPlayer(closedSessionPlayer, session, coordinators, scope)
        val publisher =
            NowPlayingPublisher(persistingPlayer, loadedQueue, nowPlayingBus, skips, seeks, scope)
        sonusPlayer = SonusPlayer(persistingPlayer, loadedQueue, playbackStateDao, publisher, coordinators)
        closure = skips.closure
        mediaSession = MediaSession.Builder(this, persistingPlayer).build()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_PLAY_CURRENT -> {
                keepAlive()
                val startShuffled = intent.getBooleanExtra(EXTRA_START_SHUFFLED, false)
                scope.launch { sonusPlayer?.prepareAndPlayCurrentSession(startShuffled) }
            }
            ACTION_TOGGLE_PLAY_PAUSE -> sonusPlayer?.togglePlayPause()
            ACTION_SKIP_TO_NEXT -> sonusPlayer?.skipToNext()
            ACTION_SKIP_TO_PREVIOUS -> sonusPlayer?.skipToPrevious()
            ACTION_STOP -> sonusPlayer?.stop()
            ACTION_CYCLE_REPEAT_MODE -> sonusPlayer?.cycleRepeatMode()
            ACTION_TOGGLE_SHUFFLE -> sonusPlayer?.toggleShuffle()
            ACTION_SAVE_LISTENING_POINT -> changeQueue(intent, startId) { it.saveListeningPoint() }
            ACTION_ENQUEUE -> enqueue(intent, startId)
            ACTION_REMOVE_FROM_QUEUE -> {
                val command = PlayerCommand.RemoveFromQueue(intent.getLongExtra(EXTRA_QUEUE_ITEM_ID, 0L))
                changeQueue(intent, startId) { it.removeFromQueue(command) }
            }
            ACTION_REORDER_QUEUE -> reorderQueue(intent, startId)
            ACTION_SEEK_TO ->
                sonusPlayer?.seekTo(
                    positionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L),
                    playthroughId = intent.getLongExtra(EXTRA_PLAYTHROUGH_ID, 0L),
                )
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun enqueue(
        intent: Intent,
        startId: Int,
    ) {
        val mode = EnqueueMode.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_ENQUEUE_MODE) } ?: return
        val command = PlayerCommand.Enqueue(intent.getLongExtra(EXTRA_TRACK_ID, 0L), mode)
        changeQueue(intent, startId) { it.enqueue(command) }
    }

    private fun reorderQueue(
        intent: Intent,
        startId: Int,
    ) {
        val command =
            PlayerCommand.ReorderQueue(
                orderedQueueItemIds = intent.getLongArrayExtra(EXTRA_ORDERED_QUEUE_ITEM_IDS)?.toList().orEmpty(),
                movedQueueItemId = intent.getLongExtra(EXTRA_QUEUE_ITEM_ID, 0L),
            )
        changeQueue(intent, startId) { it.reorderQueue(command) }
    }

    /**
     * Runs [change], or what must precede it, and answers its request. An order without a session may have started the
     * service just for it.
     */
    private fun changeQueue(
        intent: Intent,
        startId: Int,
        change: suspend (SonusPlayer) -> OperationResult<Unit>,
    ) {
        scope.launch {
            val result = sonusPlayer?.let { change(it) } ?: OperationResult.Failure(DomainError.NoActiveSession)
            queueRequests.complete(intent.getLongExtra(EXTRA_REQUEST_ID, 0L), result)
            if (result == OperationResult.Failure(DomainError.NoActiveSession)) {
                stopSelf(startId)
            }
        }
    }

    /**
     * Binds the service to itself, so it lives as long as the app does. Once stopped it is not in the
     * foreground, and the system would destroy it shortly after the app goes to the background, leaving
     * nothing to resume (US-017 Scenario 3).
     */
    private fun keepAlive() {
        if (!isKeptAlive) {
            val intent = Intent(this, PlaybackService::class.java)
            isKeptAlive = bindService(intent, SelfConnection, Context.BIND_AUTO_CREATE)
        }
    }

    /** Once the app is dismissed only ongoing playback keeps the service, as Media3 does by default. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (isKeptAlive) {
            unbindService(SelfConnection)
            isKeptAlive = false
        }
        super.onTaskRemoved(rootIntent)
    }

    /**
     * Media3 shows the notification whenever the engine is not idle, but a stopped session checks tracks in
     * silence before resuming: until one is about to play, the controls stay withdrawn (US-017 RN-02).
     */
    @OptIn(UnstableApi::class)
    override fun onUpdateNotification(
        session: MediaSession,
        startInForegroundRequired: Boolean,
    ) {
        val isIdle = session.player.playbackState == Player.STATE_IDLE
        if (isIdle || closure?.areControlsWithdrawn != true) {
            super.onUpdateNotification(session, startInForegroundRequired)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        sonusPlayer?.release()
        sonusPlayer = null
        scope.cancel()
        // The session is gone with the engine: the surfaces must not offer controls that no longer work.
        nowPlayingBus.update(NowPlayingState.IDLE)
        queueRequests.abandonAll()
        super.onDestroy()
    }

    /** Only holds the service; orders travel as intents. */
    private object SelfConnection : ServiceConnection {
        override fun onServiceConnected(
            name: ComponentName?,
            service: IBinder?,
        ) = Unit

        override fun onServiceDisconnected(name: ComponentName?) = Unit
    }

    companion object {
        const val ACTION_PLAY_CURRENT = "com.estebancoloradogonzalez.sonus.service.playback.action.PLAY_CURRENT"
        const val ACTION_TOGGLE_PLAY_PAUSE =
            "com.estebancoloradogonzalez.sonus.service.playback.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_SKIP_TO_NEXT = "com.estebancoloradogonzalez.sonus.service.playback.action.SKIP_TO_NEXT"
        const val ACTION_SKIP_TO_PREVIOUS =
            "com.estebancoloradogonzalez.sonus.service.playback.action.SKIP_TO_PREVIOUS"
        const val ACTION_STOP = "com.estebancoloradogonzalez.sonus.service.playback.action.STOP"
        const val ACTION_CYCLE_REPEAT_MODE =
            "com.estebancoloradogonzalez.sonus.service.playback.action.CYCLE_REPEAT_MODE"
        const val ACTION_TOGGLE_SHUFFLE = "com.estebancoloradogonzalez.sonus.service.playback.action.TOGGLE_SHUFFLE"
        const val ACTION_SEEK_TO = "com.estebancoloradogonzalez.sonus.service.playback.action.SEEK_TO"
        const val ACTION_SAVE_LISTENING_POINT =
            "com.estebancoloradogonzalez.sonus.service.playback.action.SAVE_LISTENING_POINT"
        const val EXTRA_TRACK_ID = "com.estebancoloradogonzalez.sonus.service.playback.extra.TRACK_ID"
        const val EXTRA_ENQUEUE_MODE = "com.estebancoloradogonzalez.sonus.service.playback.extra.ENQUEUE_MODE"
        const val EXTRA_REQUEST_ID = "com.estebancoloradogonzalez.sonus.service.playback.extra.REQUEST_ID"
        const val ACTION_ENQUEUE = "com.estebancoloradogonzalez.sonus.service.playback.action.ENQUEUE"
        const val ACTION_REMOVE_FROM_QUEUE =
            "com.estebancoloradogonzalez.sonus.service.playback.action.REMOVE_FROM_QUEUE"
        const val ACTION_REORDER_QUEUE = "com.estebancoloradogonzalez.sonus.service.playback.action.REORDER_QUEUE"
        const val EXTRA_ORDERED_QUEUE_ITEM_IDS =
            "com.estebancoloradogonzalez.sonus.service.playback.extra.ORDERED_QUEUE_ITEM_IDS"
        const val EXTRA_QUEUE_ITEM_ID = "com.estebancoloradogonzalez.sonus.service.playback.extra.QUEUE_ITEM_ID"
        const val EXTRA_START_SHUFFLED = "com.estebancoloradogonzalez.sonus.service.playback.extra.START_SHUFFLED"
        const val EXTRA_POSITION_MS = "com.estebancoloradogonzalez.sonus.service.playback.extra.POSITION_MS"
        const val EXTRA_PLAYTHROUGH_ID =
            "com.estebancoloradogonzalez.sonus.service.playback.extra.PLAYTHROUGH_ID"
    }
}
