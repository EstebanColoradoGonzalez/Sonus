package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Read-side catalog port for taxonomic navigation (`TRG-NAV-01`, [RF-12]). Split from the scan-side
 * `CatalogRepository` by SRP: this contract is purely observable queries backed by the indexed Room
 * tables (blueprint §3, [F-1]) and implemented in `:core:data`. Every stream re-emits on any catalog
 * mutation (Bucle de Coherencia del Catálogo, SDD §4.1); an empty result is a valid empty list, never
 * an error (US-010 Escenario 10/11). All queries exclude `MISSING` tracks (Invariant 2).
 * Genres, artists and albums, with their counts, only consider tracks whose type is defined (US-041 RN-04).
 */
interface CatalogBrowseRepository {
    /** Tracks matching [query]; ordered by its `sort` criterion (US-012), except inside a single album
     * where the track-number ordering is kept (US-010 Escenario 6). */
    fun browse(query: BrowseQuery): Flow<List<TrackView>>

    /** Genres that have at least one visible track, optionally restricted to [contentType]. */
    fun genres(contentType: ContentType?): Flow<List<GenreView>>

    /** Artists that have at least one visible track (`Track.artistId`), optionally within [genreId]/[contentType]. */
    fun artists(
        genreId: Long?,
        contentType: ContentType?,
    ): Flow<List<ArtistView>>

    /** Albums (by `Album.artistId`, `[F-7]`), optionally restricted to [artistId]/[contentType]. */
    fun albums(
        artistId: Long?,
        contentType: ContentType?,
    ): Flow<List<AlbumView>>

    /**
     * The tracks of exactly this [album], by number and then by title, with the ones of `UNKNOWN` type too: their files
     * already use a number (US-042 RN-01 to RN-03). A failed read is emitted as `StorageIo`.
     */
    fun albumNumbers(album: AlbumKey): Flow<OperationResult<List<AlbumTrackNumber>>>

    /** `true` while the catalog holds no visible track — distinguishes empty catalog from empty dimension. */
    fun observeCatalogEmpty(): Flow<Boolean>
}
