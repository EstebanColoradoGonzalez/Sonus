package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.saf.SafDataSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackAvailabilityRepository
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Finds out through SAF whether the file of a track that failed is gone, and marks the track in Room (US-029 RN-03).
 * Only its availability is written: nothing about the failure itself is kept (RN-11).
 */
class TrackAvailabilityRepositoryImpl
    @Inject
    constructor(
        private val trackDao: TrackDao,
        private val safDataSource: SafDataSource,
        private val dispatcherProvider: DispatcherProvider,
    ) : TrackAvailabilityRepository {
        override suspend fun registerFailure(
            trackId: TrackId,
            isDamaged: Boolean,
        ): TrackAvailability =
            withContext(dispatcherProvider.io) {
                val cause = if (isDamaged) TrackAvailability.UNSUPPORTED else causeOfUnreadable(trackId)
                if (cause != TrackAvailability.AVAILABLE) {
                    mark(trackId, cause)
                }
                cause
            }

        private suspend fun causeOfUnreadable(trackId: TrackId): TrackAvailability {
            val uri = fileOf(trackId)
            val isMissing = uri != null && safDataSource.isMissing(uri)
            return if (isMissing) TrackAvailability.MISSING else TrackAvailability.AVAILABLE
        }

        /** The file of the track, or `null` when the catalog cannot tell it, which proves nothing about the file. */
        @Suppress("SwallowedException")
        private suspend fun fileOf(trackId: TrackId): String? =
            try {
                trackDao.findUriById(trackId)
            } catch (error: SQLiteException) {
                null
            }

        /** Playback goes on without the mark when it cannot be saved: the track is tried again next time (RN-01). */
        @Suppress("SwallowedException")
        private suspend fun mark(
            trackId: TrackId,
            availability: TrackAvailability,
        ) {
            try {
                trackDao.updateAvailability(trackId, availability)
            } catch (error: SQLiteException) {
                // Nothing to undo: the track stays as it was.
            }
        }
    }
