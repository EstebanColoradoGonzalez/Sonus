package com.estebancoloradogonzalez.sonus.service.playback

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import kotlin.random.Random

/**
 * Foreground `mediaPlayback` host of the Playback Engine (blueprint C-02, ADR-007). A Media3
 * [MediaSessionService]: it owns the [ExoPlayer] and publishes a [MediaSession] so the engine survives
 * the UI ([RNF-04]) and Media3 manages the persistent transport notification ([RF-13]), which
 * [PlaybackNotificationManager] configures and [NotificationPolicy] holds back when it must not change. Audio focus
 * and becoming-noisy are handled by ExoPlayer's built-ins ([RF-10]/[RF-11]), [InterruptionCoordinator] decides how
 * long to wait for another app (US-027) and [OutputLossCoordinator] what follows a lost output (US-028).
 * On [ACTION_PLAY_CURRENT] it hydrates and plays the persisted session (`TRG-PLAY-01`).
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
    lateinit var rejectedOrderBus: RejectedOrderBus

    @Inject
    lateinit var sessionRepository: SessionRepository

    @Inject
    lateinit var random: Random

    @Inject
    lateinit var notifications: PlaybackNotificationManager

    @Inject
    lateinit var playerIntentProvider: PlayerIntentProvider

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var mediaSession: MediaSession? = null
    private var sonusPlayer: SonusPlayer? = null
    private var skips: TrackSkipCoordinator? = null
    private var notificationPolicy: NotificationPolicy? = null
    private var orders: PlaybackOrders? = null
    private var foregroundPromise: ForegroundPromise? = null
    private var isKeptAlive = false

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        setMediaNotificationProvider(notifications.createProvider())
        val exoPlayer = createExoPlayer()
        // Wrap the engine so every transport order from any surface (C1 or C3 media buttons routed by the
        // MediaSession) goes through a single point (`TRG-PLAY-02` to `08`, §5.1).
        val loadedQueue = LoadedQueue(activePlaybackDao)
        val session = SessionPersistenceCoordinator(loadedQueue, sessionRepository)
        val engine = Media3SkipEngine(exoPlayer)
        val skips = TrackSkipCoordinator(engine, loadedQueue, session, scope, rejectedOrderBus::report)
        val seeks = TrackSeekCoordinator(engine, skips, session, scope)
        val stops = TrackStopCoordinator(engine, skips, session, scope)
        val repeats = TrackRepeatCoordinator(engine, session, scope)
        val shuffles = TrackShuffleCoordinator(engine, skips, session, scope, random)
        val queueLock = Mutex()
        val enqueues = TrackEnqueueCoordinator(engine, skips, loadedQueue, session, queueLock)
        val removals = TrackRemovalCoordinator(engine, skips, seeks, loadedQueue, session, queueLock)
        val reorders = TrackReorderCoordinator(engine, skips, seeks, loadedQueue, session, queueLock)
        val points = ListeningPointCoordinator(skips, loadedQueue, session, scope)
        val interruptions =
            InterruptionCoordinator(engine, skips, session, points, scope, SystemClock::elapsedRealtime)
        val coordinators =
            PlaybackCoordinators(
                skips,
                seeks,
                repeats,
                shuffles,
                enqueues,
                removals,
                reorders,
                points,
                interruptions,
                OutputLossCoordinator(engine, skips, interruptions),
            )
        val closedSessionPlayer = ClosedSessionPlayer(exoPlayer, skips, stops)
        val persistingPlayer = PersistingPlayer(closedSessionPlayer, session, coordinators, scope)
        val publisher = NowPlayingPublisher(persistingPlayer, loadedQueue, nowPlayingBus, coordinators, scope)
        val sonusPlayer =
            SonusPlayer(persistingPlayer, loadedQueue, playbackStateDao, publisher, coordinators, rejectedOrderBus)
        this.sonusPlayer = sonusPlayer
        orders = PlaybackOrders(sonusPlayer, queueRequests, scope, onStop = ::stopSelf)
        this.skips = skips
        val policy = NotificationPolicy(skips)
        notificationPolicy = policy
        foregroundPromise = ForegroundPromise(this, notifications, policy, scope)
        val controlsPlayer = TransportControlsPlayer(persistingPlayer, controls = publisher::controls)
        startSession(
            LibraryMetadataPlayer(controlsPlayer),
            MediaSessionCallback(sonusPlayer::toggleShuffle, sonusPlayer::cycleRepeatMode),
        )
        followControls(controlsPlayer)
    }

    private fun createExoPlayer(): ExoPlayer {
        val audioAttributes =
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        // handleAudioFocus = true: ExoPlayer negotiates audio focus itself, and lowers the volume ([RF-10]).
        return ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            // Keeps the processor awake only while a track sounds or is being prepared (US-025 RN-01).
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
    }

    @OptIn(UnstableApi::class)
    private fun startSession(
        player: LibraryMetadataPlayer,
        callback: MediaSessionCallback,
    ) {
        val openPlayer =
            PendingIntent.getActivity(
                this,
                0,
                playerIntentProvider.openPlayer(),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val session =
            MediaSession.Builder(this, player)
                .setSessionActivity(openPlayer)
                .setCallback(callback)
                // While the system silences the track for a moment, pausing is still offered, as in the full player.
                .setShowPlayButtonIfPlaybackIsSuppressed(false)
                .build()
        // Without this, the system puts another button where the missing one was.
        session.setSessionExtras(
            Bundle().apply {
                putBoolean(MediaConstants.EXTRAS_KEY_SLOT_RESERVATION_SEEK_TO_PREV, true)
                putBoolean(MediaConstants.EXTRAS_KEY_SLOT_RESERVATION_SEEK_TO_NEXT, true)
            },
        )
        mediaSession = session
        // Media3 only manages the notification and the foreground of the sessions it knows, and no controller binds
        // here.
        addSession(session)
        val noTitle = getString(R.string.playback_no_title)
        val noArtist = getString(R.string.playback_no_artist)
        scope.launch {
            nowPlayingBus.state.collect { player.show(it.toSessionTrack(noTitle, noArtist)) }
        }
        scope.launch {
            nowPlayingBus.state.distinctUntilChangedBy { it.status }.collect {
                // An update held back meanwhile may have been the last event of an engine that is now idle.
                if (player.playbackState == Player.STATE_IDLE) {
                    onUpdateNotification(session, startInForegroundRequired = false)
                }
            }
        }
    }

    /** Keeps the buttons of the system up to date with the engine (US-026 RN-03). */
    @OptIn(UnstableApi::class)
    private fun followControls(player: TransportControlsPlayer) {
        scope.launch {
            nowPlayingBus.state.collect {
                val haveCommandsChanged = player.refresh()
                // Media3 does not look at the commands to bring the notification up to date.
                mediaSession?.takeIf { haveCommandsChanged }
                    ?.let { onUpdateNotification(it, startInForegroundRequired = false) }
            }
        }
        scope.launch {
            nowPlayingBus.state.distinctUntilChangedBy { it.shuffleEnabled to it.repeatMode }.collect {
                mediaSession?.setCustomLayout(modeButtons(it.shuffleEnabled, it.repeatMode))
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val player = mediaSession?.player
        val action = intent?.action
        val isMediaButton = action == Intent.ACTION_MEDIA_BUTTON
        // The rest of the buttons of the notification arrive with an action of Media3.
        val isControl = action != null && !action.startsWith(ORDER_PREFIX)
        when {
            !isControl -> {
                if (action == ACTION_PLAY_CURRENT) {
                    keepAlive()
                }
                intent?.let { orders?.follow(it, startId) }
            }
            player == null || player.mediaItemCount == 0 -> {
                // A button of a session that is gone, because the system closed the app (US-025 Scenario 8).
                foregroundPromise?.dismissControls(isPromised = isMediaButton)
                stopSelf(startId)
                return START_NOT_STICKY
            }
            isMediaButton -> foregroundPromise?.keep(player)
        }
        super.onStartCommand(intent, flags, startId)
        // The system must not start it again by itself: there would be nothing to play (US-025 RN-07).
        return START_NOT_STICKY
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

    /**
     * Once the app is dismissed only a track that sounds or is about to keeps the service (US-025 Scenario 9). Media3
     * would look at the foreground instead, where a stopped session being resumed is not yet.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (isKeptAlive) {
            unbindService(SelfConnection)
            isKeptAlive = false
        }
        if (skips?.isPlaybackExpected != true) {
            stopSelf()
        }
    }

    /** Media3 shows the notification whenever the engine is not idle; [NotificationPolicy] knows when it must wait. */
    @OptIn(UnstableApi::class)
    override fun onUpdateNotification(
        session: MediaSession,
        startInForegroundRequired: Boolean,
    ) {
        val isIdle = session.player.playbackState == Player.STATE_IDLE
        if (notificationPolicy?.allowsUpdate(isIdle) != false) {
            if (startInForegroundRequired) {
                foregroundPromise?.onForeground()
            }
            super.onUpdateNotification(session, startInForegroundRequired)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        sonusPlayer?.release()
        sonusPlayer = null
        orders = null
        scope.cancel()
        // The session is gone with the engine: the surfaces must not offer controls that no longer work.
        nowPlayingBus.update(NowPlayingState.IDLE)
        queueRequests.abandonAll()
        notifications.withdraw()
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
        /** What the action of every order of the app starts with. */
        private const val ORDER_PREFIX = "com.estebancoloradogonzalez.sonus.service.playback.action."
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
