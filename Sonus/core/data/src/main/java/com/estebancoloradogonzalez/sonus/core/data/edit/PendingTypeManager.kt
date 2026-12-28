package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Changes the type of a track in the library and knows whether its file is still behind (US-046). The Listener may
 * change it again while the file is being written: then the one written is no longer the good one. Failures are thrown
 * as `IOException` or `SQLiteException`.
 */
@Singleton
class PendingTypeManager
    @Inject
    constructor(
        private val store: PendingTypeStore,
        private val trackDao: TrackDao,
        private val catalogSynchronizer: CatalogSynchronizer,
    ) {
        private val changes = Mutex()

        /** The type to write in the file of [track], or `null` when there is none. */
        fun pendingTypeOf(track: Track): ContentType? = track.contentType.takeIf { track.id in store.trackIds() }

        /** [isWritable] tells whether the format of the file has a place for the type. */
        suspend fun change(
            trackId: Long,
            contentType: ContentType,
            isWritable: Boolean,
        ) = changes.withLock {
            // Registered first: if the app is closed in between, comparing it with the file is enough to forget it.
            if (isWritable) {
                store.add(trackId)
            }
            catalogSynchronizer.applyEdit(trackId, edited = null, contentType)
        }

        /** The file of [trackId] says [writtenType]: nothing is left to write, unless the type changed meanwhile. */
        suspend fun settle(
            trackId: Long,
            writtenType: ContentType,
        ) = changes.withLock {
            val current = trackDao.findById(trackId)?.contentType
            if (current == null || current == writtenType) {
                store.remove(trackId)
            }
        }
    }
