package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.CatalogBrowseDao
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.port.CatalogBrowseRepository
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Implements the read-side catalog port over [CatalogBrowseDao] (blueprint §3). Room's `Flow` queries
 * already run off the main thread and re-emit on catalog mutations, so no dispatcher orchestration is
 * needed here. When a track view is scoped to a single album the album-ordered query is used so tracks
 * come back by `trackNumber` (US-010 Scenario 6), and inside a playlist the one with its own order (US-034 RN-07);
 * otherwise the general title-ordered query applies.
 */
class CatalogBrowseRepositoryImpl
    @Inject
    constructor(
        private val catalogBrowseDao: CatalogBrowseDao,
    ) : CatalogBrowseRepository {
        override fun browse(query: BrowseQuery): Flow<List<TrackView>> {
            val albumId = query.albumId
            val playlistId = query.playlistId
            return if (playlistId != null) {
                catalogBrowseDao.browsePlaylistTracks(playlistId, query.availability, query.textFilter)
            } else if (albumId != null) {
                catalogBrowseDao.browseAlbumTracks(albumId, query.availability, query.textFilter)
            } else {
                catalogBrowseDao.browseTracks(
                    contentType = query.contentType,
                    genreId = query.genreId,
                    artistId = query.artistId,
                    availability = query.availability,
                    textFilter = query.textFilter,
                    sort = query.sort,
                    isDefinedOnly = query.isDefinedOnly,
                )
            }
        }

        override fun genres(contentType: ContentType?): Flow<List<GenreView>> = catalogBrowseDao.genres(contentType)

        override fun artists(
            genreId: Long?,
            contentType: ContentType?,
        ): Flow<List<ArtistView>> = catalogBrowseDao.artists(genreId, contentType)

        override fun albums(
            artistId: Long?,
            contentType: ContentType?,
        ): Flow<List<AlbumView>> = catalogBrowseDao.albums(artistId, contentType)

        override fun albumNumbers(album: AlbumKey): Flow<OperationResult<List<AlbumTrackNumber>>> =
            catalogBrowseDao
                .albumNumbers(album.name, album.artistName)
                .map<List<AlbumTrackNumber>, OperationResult<List<AlbumTrackNumber>>> { OperationResult.Success(it) }
                .catch { error ->
                    if (error !is SQLiteException) throw error
                    emit(OperationResult.Failure(DomainError.StorageIo))
                }

        override fun observeCatalogEmpty(): Flow<Boolean> = catalogBrowseDao.observeCatalogEmpty()
    }
