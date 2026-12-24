package com.estebancoloradogonzalez.sonus.core.data.local.room

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import javax.inject.Inject

/**
 * Keeps the saved session at its place of the queue when its current track leaves the library (US-030 RN-06). The
 * `CASCADE` that takes the track out of the queue knows nothing about the pointer, and with the row its place is lost.
 */
class SessionPointerKeeper
    @Inject
    constructor(
        private val queueDao: QueueDao,
        private val playbackStateDao: PlaybackStateDao,
        private val playbackProgressDao: PlaybackProgressDao,
    ) {
        /**
         * Runs [purge], which may delete tracks. If the current one is among them, the session points from then on at
         * the start of the one that followed it, or else at the first one left. To be called within a transaction.
         */
        suspend fun <T> keepingPlace(purge: suspend () -> T): T {
            val current = playbackStateDao.get()?.currentQueueItemId?.let { queueDao.findById(it) }
            val result = purge()
            if (current != null && queueDao.findById(current.id) == null) {
                val remaining = queueDao.getAllByPlaybackOrder()
                val successor =
                    remaining.firstOrNull { it.playbackPosition > current.playbackPosition } ?: remaining.firstOrNull()
                // Only a `PODCAST` has a listening point.
                val positionMs = successor?.let { playbackProgressDao.positionMsFor(it.trackId) } ?: 0L
                playbackStateDao.updatePointer(successor?.id, positionMs)
            }
            return result
        }
    }
