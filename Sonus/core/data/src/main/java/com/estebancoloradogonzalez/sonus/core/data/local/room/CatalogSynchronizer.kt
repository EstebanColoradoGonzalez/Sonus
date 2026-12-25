package com.estebancoloradogonzalez.sonus.core.data.local.room

import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.AlbumDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ArtistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.GenreDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Album
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Artist
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Genre
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Track
import com.estebancoloradogonzalez.sonus.core.data.mapper.toEntity
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.estebancoloradogonzalez.sonus.core.domain.model.ScannedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.TimeProvider
import javax.inject.Inject

/**
 * Deterministic catalog synchronizer (blueprint C-04). Runs the whole diff in a **single Room
 * transaction** ([androidx.room.withTransaction]): resolves each dimension name to its id
 * (get-or-create; absent name → `id = 1` sentinel, Invariant 4), upserts the [processed][sync] tracks
 * by URI, purges tracks whose URI is no longer among the discovered set (Invariant 2) and purges
 * orphan dimensions (§6.2). Returns the counts that make up the [ScanSummary].
 *
 * The `INCREMENTAL` skip of unchanged files (US-008 AC1) happens upstream in `CatalogRepositoryImpl`,
 * which reads [indexedFingerprints] to avoid re-extracting metadata; this class stays the
 * deterministic writer and receives the full discovered URI set so purge never removes a skipped but
 * still-present track.
 */
@Suppress("LongParameterList") // One DAO per table the scan writes, all in the same transaction.
class CatalogSynchronizer
    @Inject
    constructor(
        private val database: SonusDatabase,
        private val artistDao: ArtistDao,
        private val genreDao: GenreDao,
        private val albumDao: AlbumDao,
        private val trackDao: TrackDao,
        private val playbackProgressDao: PlaybackProgressDao,
        private val timeProvider: TimeProvider,
        private val sessionPointerKeeper: SessionPointerKeeper,
    ) {
        /**
         * `uri → fileLastModifiedMs` of the tracks that can be played, driving the `INCREMENTAL` diff (AC1). The ones
         * marked as not playable are left out, so they are always read again (US-029 RN-09).
         */
        suspend fun indexedFingerprints(): Map<String, Long> =
            trackDao.fingerprints().associate { it.uri to it.fileLastModifiedMs }

        /**
         * @param processed tracks the scan decided to (re)write — new or changed files; in
         *   `INCREMENTAL` the unchanged ones are already filtered out upstream.
         * @param discoveredUris every URI found by the SAF traversal (including skipped ones); tracks
         *   whose URI is absent from this set are purged (Invariant 2).
         */
        suspend fun sync(
            processed: List<ScannedTrack>,
            discoveredUris: List<String>,
        ): ScanSummary =
            database.withTransaction {
                val dateAddedMs = timeProvider.nowMs()
                var added = 0
                processed.forEach { track ->
                    val existing = trackDao.findByUri(track.uri)
                    if (existing == null) {
                        trackDao.insert(track.resolve(dateAddedMs))
                        added++
                    } else {
                        trackDao.update(existing.updatedWith(track))
                    }
                }
                val purged =
                    sessionPointerKeeper.keepingPlace {
                        if (discoveredUris.isEmpty()) {
                            trackDao.deleteAll()
                        } else {
                            trackDao.deleteWhereUriNotIn(discoveredUris)
                        }
                    }
                val orphanDimsPurged = purgeOrphanDimensions()
                ScanSummary(
                    added = added,
                    purged = purged,
                    unsupported = trackDao.countByAvailability(TrackAvailability.UNSUPPORTED),
                    orphanDimsPurged = orphanDimsPurged,
                )
            }

        /**
         * Applies an edit of the Listener to [trackId] (US-031): what its file says after writing it, when it [was
         * read][edited] again, and its new [contentType], if it changes. A listening point only belongs to a `PODCAST`,
         * so none outlives a change of type. Returns `false`, changing nothing, when the track left the library.
         */
        suspend fun applyEdit(
            trackId: Long,
            edited: ScannedTrack?,
            contentType: ContentType?,
        ): Boolean =
            database.withTransaction {
                val track = trackDao.findById(trackId) ?: return@withTransaction false
                val updated = edited?.let { track.updatedWith(it) } ?: track
                trackDao.update(updated.copy(contentType = contentType ?: track.contentType))
                if (contentType != null && contentType != track.contentType) {
                    playbackProgressDao.delete(trackId)
                }
                purgeOrphanDimensions()
                true
            }

        /**
         * Takes [trackId], whose file was deleted, out of the library and of everything that refers to it (US-038
         * RN-03). The saved session keeps its place in the queue.
         */
        suspend fun remove(trackId: Long) =
            database.withTransaction {
                sessionPointerKeeper.keepingPlace { trackDao.deleteById(trackId) }
                purgeOrphanDimensions()
                Unit
            }

        private suspend fun purgeOrphanDimensions(): Int =
            albumDao.purgeOrphans() + genreDao.purgeOrphans() + artistDao.purgeOrphans()

        /**
         * This track after reading its file again (US-029 RN-09). A file that cannot be read says nothing about its
         * metadata, so it keeps the ones it had. It is always the same track: it keeps the type that the Listener gave
         * it and the date it was added (US-031 RN-11).
         */
        private suspend fun Track.updatedWith(scanned: ScannedTrack): Track =
            if (scanned.availability == TrackAvailability.AVAILABLE) {
                scanned.resolve(dateAddedMs).copy(id = id, contentType = contentType)
            } else {
                copy(availability = scanned.availability, fileLastModifiedMs = scanned.fileLastModifiedMs)
            }

        /** The row of this track, with its dimensions created when they are new. */
        private suspend fun ScannedTrack.resolve(dateAddedMs: Long): Track {
            val artistId = resolveArtist(artistName)
            val albumId = resolveAlbum(albumName, artistId)
            val genreId = resolveGenre(genreName)
            return toEntity(artistId, albumId, genreId, dateAddedMs)
        }

        private suspend fun resolveArtist(name: String?): Long {
            if (name.isNullOrBlank()) return SENTINEL_ID
            artistDao.insertIgnore(Artist(name = name))
            return artistDao.findIdByName(name) ?: SENTINEL_ID
        }

        private suspend fun resolveAlbum(
            name: String?,
            artistId: Long,
        ): Long {
            if (name.isNullOrBlank()) return SENTINEL_ID
            albumDao.insertIgnore(Album(name = name, artistId = artistId))
            return albumDao.findId(name, artistId) ?: SENTINEL_ID
        }

        private suspend fun resolveGenre(name: String?): Long {
            if (name.isNullOrBlank()) return SENTINEL_ID
            genreDao.insertIgnore(Genre(name = name))
            return genreDao.findIdByName(name) ?: SENTINEL_ID
        }

        private companion object {
            const val SENTINEL_ID = 1L
        }
    }
