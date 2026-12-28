package com.estebancoloradogonzalez.sonus.core.data.repository

import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.QueueSourceDao
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack
import com.estebancoloradogonzalez.sonus.core.domain.port.QueueSourceResolver
import javax.inject.Inject

/**
 * Implements the queue-source port over [QueueSourceDao] (blueprint §3, `TRG-PLAY-01`). The `when` is
 * exhaustive over [PlaybackSource]; adding a source (AdHoc in a sibling
 * story) breaks compilation here until it is resolved — by design.
 */
class QueueSourceResolverImpl
    @Inject
    constructor(
        private val queueSourceDao: QueueSourceDao,
    ) : QueueSourceResolver {
        override suspend fun resolve(source: PlaybackSource): List<ResolvedTrack> =
            when (source) {
                is PlaybackSource.Album -> queueSourceDao.albumTracks(source.albumId)
                is PlaybackSource.Genre -> queueSourceDao.genreTracks(source.genreId, source.sort)
                is PlaybackSource.Artist -> queueSourceDao.artistTracks(source.artistId, source.sort)
                is PlaybackSource.PlaylistRef -> queueSourceDao.playlistTracks(source.playlistId)
                is PlaybackSource.Library -> queueSourceDao.libraryTracks(source.contentType, source.sort)
            }
    }
