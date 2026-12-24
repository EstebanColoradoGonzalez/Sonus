package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.local.room.SonusDatabase
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ActivePlaybackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackStateDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackProgress
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.PlaybackState
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.QueueItem
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueInsertion
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedQueueTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.SavedSession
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

        override suspend fun savedSession(): SavedSession? =
            unlessItFails {
                database.withTransaction {
                    val state = playbackStateDao.get()
                    val tracks = activePlaybackDao.savedQueue()
                    state?.takeIf { tracks.isNotEmpty() }?.toSavedSession(tracks)
                }
            }

        override suspend fun saveListeningPoint(marker: ResumeMarker) = saving { saveMarker(marker) }

        override suspend fun clearListeningPoint(trackId: Long) = saving { playbackProgressDao.delete(trackId) }

        override suspend fun persistOpened() = saving { playbackStateDao.updateResumeStatus(ResumeStatus.PAUSED) }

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
                playbackStateDao.updateResumeStatus(ResumeStatus.PAUSED)
            }
        }

        override suspend fun persistPause(
            positionMs: Long,
            podcastTrackId: Long?,
        ) {
            saving {
                playbackStateDao.markPaused(resumeStatus = ResumeStatus.PAUSED, positionMs = positionMs)
                saveMarker(podcastTrackId?.let { ResumeMarker(it, positionMs) })
            }
        }

        override suspend fun persistCurrentTrack(
            queueItemId: Long,
            positionMs: Long,
            podcastMarker: ResumeMarker?,
        ) {
            saving {
                saveMarker(podcastMarker)
                playbackStateDao.updatePointer(queueItemId = queueItemId, positionMs = positionMs)
                playbackStateDao.updateResumeStatus(ResumeStatus.PAUSED)
            }
        }

        override suspend fun persistStopped(
            queueItemId: Long,
            positionMs: Long,
            podcastMarker: ResumeMarker?,
        ) {
            saving {
                saveMarker(podcastMarker)
                playbackStateDao.markStopped(
                    queueItemId = queueItemId,
                    positionMs = positionMs,
                    resumeStatus = ResumeStatus.STOPPED,
                )
            }
        }

        override suspend fun persistRepeatMode(repeatMode: RepeatMode) =
            saving { playbackStateDao.updateRepeatMode(repeatMode) }

        override suspend fun persistShuffle(
            isEnabled: Boolean,
            queueItemIds: List<Long>,
        ) {
            saving {
                queueDao.reorderPlayback(queueItemIds)
                playbackStateDao.updateShuffleEnabled(isEnabled)
            }
        }

        override suspend fun enqueue(
            trackId: Long,
            insertion: QueueInsertion,
            queueItemIds: List<Long?>,
        ): Long? =
            unlessItFails {
                database.withTransaction {
                    activePlaybackDao.trackViewById(trackId)?.let { queueDao.enqueue(it.id, insertion, queueItemIds) }
                }
            }

        override suspend fun removeFromQueue(
            queueItemId: Long,
            successorId: Long?,
            successorPositionMs: Long,
            podcastMarker: ResumeMarker?,
        ) {
            saving {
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
        ) = saving { queueDao.reorder(playbackIds, originalIds) }

        override fun observeQueue(): Flow<List<QueueTrackView>> = activePlaybackDao.observeQueueTracks()

        /** Runs [write] in a single transaction. Playback goes on when it fails, until the next one (US-030 RN-11). */
        private suspend fun saving(write: suspend () -> Unit) {
            unlessItFails { database.withTransaction { write() } }
        }

        /** What [access] returns, or `null` when the database fails: nothing is written then (US-030 RN-11). */
        @Suppress("SwallowedException")
        private suspend fun <T> unlessItFails(access: suspend () -> T): T? =
            try {
                access()
            } catch (error: SQLiteException) {
                null
            }

        private fun PlaybackState.toSavedSession(tracks: List<SavedQueueTrack>) =
            SavedSession(
                tracks = tracks,
                currentQueueItemId = currentQueueItemId,
                positionMs = positionMs,
                repeatMode = repeatMode,
                shuffleEnabled = shuffleEnabled,
                resumeStatus = resumeStatus,
            )

        /** Called within a transaction, so the track cannot leave the library in between (US-024 RN-10). */
        private suspend fun saveMarker(marker: ResumeMarker?) {
            if (marker != null && activePlaybackDao.trackViewById(marker.trackId) != null) {
                playbackProgressDao.upsert(PlaybackProgress(marker.trackId, marker.positionMs))
            }
        }
    }
