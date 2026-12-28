package com.estebancoloradogonzalez.sonus.core.data.local.room

import androidx.room.withTransaction
import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTypeStore
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.AlbumDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.ArtistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.GenreDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaybackProgressDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.TrackFingerprint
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
 * by URI, purges the tracks that are no longer in the folders that were read whole (Invariant 2, US-044 RN-07) and
 * purges orphan dimensions (§6.2). Returns the counts that make up the [ScanSummary].
 *
 * The `INCREMENTAL` skip of unchanged files (US-008 AC1) happens upstream in `CatalogRepositoryImpl`,
 * which reads [indexedFingerprints] to avoid re-extracting metadata; this class stays the
 * deterministic writer and receives the full discovered URI set so purge never removes a skipped but
 * still-present track.
 */
@Suppress("LongParameterList", "TooManyFunctions") // One DAO per table, and every write of the catalog.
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
        private val pendingTypes: PendingTypeStore,
    ) {
        /**
         * `uri → fileLastModifiedMs` of the tracks that can be played, driving the `INCREMENTAL` diff (AC1). The ones
         * marked as not playable are left out, so they are always read again (US-029 RN-09).
         */
        suspend fun indexedFingerprints(): Map<String, Long> =
            fingerprintsOf { it.availability == TrackAvailability.AVAILABLE }

        /**
         * The same with the ones whose file could not be read, for the automatic update: they are only read again when
         * their file changes (US-044 RN-03). The ones whose file was missing are left out: if found, it is back.
         */
        suspend fun knownFingerprints(): Map<String, Long> =
            fingerprintsOf { it.availability != TrackAvailability.MISSING }

        private suspend fun fingerprintsOf(isIncluded: (TrackFingerprint) -> Boolean): Map<String, Long> =
            trackDao.fingerprints().filter(isIncluded).associate { it.uri to it.fileLastModifiedMs }

        /**
         * @param processed tracks the scan decided to (re)write — new or changed files; in
         *   `INCREMENTAL` the unchanged ones are already filtered out upstream.
         * @param wholeFolders every URI found (including skipped ones) in the folders that could be read whole; their
         *   other tracks are purged (Invariant 2). The tracks of any other folder are kept (US-044 RN-07).
         */
        suspend fun sync(
            processed: List<ScannedTrack>,
            wholeFolders: List<FolderContent>,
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
                        save(existing, existing.updatedWith(track))
                    }
                }
                val purged = purgeMissing(wholeFolders)
                val orphanDimsPurged = purgeOrphanDimensions()
                ScanSummary(
                    added = added,
                    purged = purged,
                    unsupported = trackDao.countByAvailability(TrackAvailability.UNSUPPORTED),
                    orphanDimsPurged = orphanDimsPurged,
                )
            }

        private suspend fun purgeMissing(wholeFolders: List<FolderContent>): Int {
            val urisByFolder = wholeFolders.associate { it.folderId to it.uris }
            val gone =
                trackDao.locations()
                    .filter { track -> urisByFolder[track.sourceFolderId]?.let { track.uri !in it } ?: false }
                    .map { it.id }
            if (gone.isEmpty()) {
                return 0
            }
            return sessionPointerKeeper.keepingPlace {
                gone.chunked(MAX_SQL_VARIABLES).sumOf { trackDao.deleteByIds(it) }
            }
        }

        /**
         * Applies an edit of the Listener to [trackId] (US-031): what its file says after writing it, when it [was
         * read][edited] again, and its new [contentType], if it changes. Returns `false`, changing nothing, when the
         * track left the library.
         */
        suspend fun applyEdit(
            trackId: Long,
            edited: ScannedTrack?,
            contentType: ContentType?,
        ): Boolean =
            database.withTransaction {
                val track = trackDao.findById(trackId) ?: return@withTransaction false
                val updated = edited?.let { track.updatedWith(it) } ?: track
                save(track, updated.copy(contentType = contentType ?: updated.contentType))
                purgeOrphanDimensions()
                true
            }

        /** A listening point only belongs to a `PODCAST`, so none outlives a change of type. */
        private suspend fun save(
            before: Track,
            after: Track,
        ) {
            trackDao.update(after)
            if (after.contentType != before.contentType) {
                playbackProgressDao.delete(before.id)
            }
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
         * metadata, so it keeps the ones it had. It is always the same track: it keeps the date it was added and the
         * type that the Listener gave it (US-031 RN-11). Only when it is undefined it takes the one of the file, unless
         * that is what the Listener chose and it is not written yet (US-046 RN-04).
         */
        private suspend fun Track.updatedWith(scanned: ScannedTrack): Track =
            if (scanned.availability == TrackAvailability.AVAILABLE) {
                val isUndecided = contentType == ContentType.UNKNOWN && id !in pendingTypes.trackIds()
                val type = if (isUndecided) scanned.contentType else contentType
                scanned.resolve(dateAddedMs).copy(id = id, contentType = type)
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
            const val MAX_SQL_VARIABLES = 999
        }
    }
