package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackWithdrawal
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Takes the track of a deleted file out of the library and of the engine (US-038). It outlives the [PlaybackService],
 * which takes part in it only while it runs, and so does [queueLock]: a session restored while the library changes
 * waits, and never loads the track (RN-10).
 */
@Singleton
class PlaybackTrackWithdrawal
    @Inject
    constructor(
        private val dispatcherProvider: DispatcherProvider,
    ) : TrackWithdrawal {
        /** Shared by everything that loads or changes the queue: only one does it at a time. */
        val queueLock = Mutex()
        private var removals: TrackRemovalCoordinator? = null
        private var onRemoved: () -> Unit = {}

        /** The engine starts, with [removals] over its queue; [onRemoved] is called once a track has left it. */
        fun attach(
            removals: TrackRemovalCoordinator,
            onRemoved: () -> Unit,
        ) {
            this.removals = removals
            this.onRemoved = onRemoved
        }

        /** The engine is gone. */
        fun detach() {
            removals = null
            onRemoved = {}
        }

        override suspend fun withdraw(
            trackId: TrackId,
            purge: suspend () -> Unit,
        ) = withContext(dispatcherProvider.main) {
            queueLock.withLock {
                val active = removals
                // With the track, its places leave the saved queue: without them nothing tells which one follows.
                val saved = active?.savedQueue().orEmpty()
                purge()
                // The service may have been destroyed meanwhile.
                if (active != null && active === removals && active.removeCopies(trackId, saved)) {
                    onRemoved()
                }
            }
        }
    }
