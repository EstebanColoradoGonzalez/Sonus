package com.estebancoloradogonzalez.sonus.core.data.repository

import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.port.SessionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Implements the durable session port over Room (blueprint §3, [RF-14]). Rebuilds the queue and moves
 * the `PlaybackState` pointer inside a **single transaction** ([androidx.room.withTransaction]), so a
 * new context atomically replaces the previous one (US-013 Escenario 7): the old `QueueItem` rows are
 * purged and the new ones inserted preserving the double order (`[F-3]`/`[F-8]`), then the singleton
 * points at the inserted item whose `playbackPosition` is the requested start (`[F-2]`).
 */
@Suppress("TooManyFunctions") // One function per operation of the port.
class SessionRepositoryImpl
    @Inject
    constructor(
        private val database: SonusDatabase,
        private val queueDao: QueueDao,
        private val playbackStateDao: PlaybackStateDao,
        private val playbackProgressDao: PlaybackProgressDao,
        private val activePlaybackDao: ActivePlaybackDao,
    ) : SessionRepository {
        override suspend fun resumePositionMsFor(trackId: Long): Long = playbackProgressDao.positionMsFor(trackId) ?: 0L

        override suspend fun saveListeningPoint(marker: ResumeMarker) = database.withTransaction { saveMarker(marker) }

        override suspend fun clearListeningPoint(trackId: Long) = playbackProgressDao.delete(trackId)

        override suspend fun replaceActiveQueue(
            entries: List<QueueEntry>,
            startPlaybackPosition: Int,
            startPositionMs: Long,
        ) {
            database.withTransaction {
                queueDao.clear()
                val rows =
                    entries.map { entry ->
                        QueueItem(
                            trackId = entry.trackId,
                            originalPosition = entry.originalPosition,
                            playbackPosition = entry.playbackPosition,
                        )
                    }
                val insertedIds = queueDao.insertAll(rows)
                val startIndex = entries.indexOfFirst { it.playbackPosition == startPlaybackPosition }
                val startQueueItemId = insertedIds.getOrNull(startIndex)
                playbackStateDao.updatePointer(queueItemId = startQueueItemId, positionMs = startPositionMs)
            }
        }

        override suspend fun persistPause(
            positionMs: Long,
            podcastTrackId: Long?,
        ) {
            database.withTransaction {
                playbackStateDao.markPaused(resumeStatus = ResumeStatus.PAUSED, positionMs = positionMs)
                saveMarker(podcastTrackId?.let { ResumeMarker(it, positionMs) })
            }
        }

        override suspend fun persistCurrentTrack(
            queueItemId: Long,
            positionMs: Long,
            podcastMarker: ResumeMarker?,
        ) {
            database.withTransaction {
                saveMarker(podcastMarker)
                playbackStateDao.updatePointer(queueItemId = queueItemId, positionMs = positionMs)
            }
        }

        override suspend fun persistStopped(
            queueItemId: Long,
            positionMs: Long,
            podcastMarker: ResumeMarker?,
        ) {
            database.withTransaction {
                saveMarker(podcastMarker)
                playbackStateDao.markStopped(
                    queueItemId = queueItemId,
                    positionMs = positionMs,
                    resumeStatus = ResumeStatus.STOPPED,
                )
            }
        }

        override suspend fun persistRepeatMode(repeatMode: RepeatMode) = playbackStateDao.updateRepeatMode(repeatMode)

        override suspend fun persistShuffle(
            isEnabled: Boolean,
            queueItemIds: List<Long>,
        ) {
            database.withTransaction {
                queueDao.reorderPlayback(queueItemIds)
                playbackStateDao.updateShuffleEnabled(isEnabled)
            }
        }

        override suspend fun enqueue(
            trackId: Long,
            insertion: QueueInsertion,
            queueItemIds: List<Long?>,
        ): Long? =
            database.withTransaction {
                activePlaybackDao.trackViewById(trackId)?.let { queueDao.enqueue(it.id, insertion, queueItemIds) }
            }

        override suspend fun removeFromQueue(
            queueItemId: Long,
            successorId: Long?,
            successorPositionMs: Long,
            podcastMarker: ResumeMarker?,
        ) {
            database.withTransaction {
                if (queueDao.remove(queueItemId)) {
                    saveMarker(podcastMarker)
                    when {
                        queueDao.count() == 0 -> playbackStateDao.updatePointer(queueItemId = null, positionMs = 0L)
                        successorId != null -> playbackStateDao.updatePointer(successorId, successorPositionMs)
                    }
                }
            }
        }

        override suspend fun reorderQueue(
            playbackIds: List<Long>,
            originalIds: List<Long>,
        ) = queueDao.reorder(playbackIds, originalIds)

        override fun observeQueue(): Flow<List<QueueTrackView>> = activePlaybackDao.observeQueueTracks()

        /** Called within a transaction, so the track cannot leave the library in between (US-024 RN-10). */
        private suspend fun saveMarker(marker: ResumeMarker?) {
            if (marker != null && activePlaybackDao.trackViewById(marker.trackId) != null) {
                playbackProgressDao.upsert(PlaybackProgress(marker.trackId, marker.positionMs))
            }
        }
    }
