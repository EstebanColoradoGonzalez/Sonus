package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.id3.Id3DataSource
import com.estebancoloradogonzalez.sonus.core.data.local.room.CatalogSynchronizer
import com.estebancoloradogonzalez.sonus.core.data.local.room.FolderContent
import com.estebancoloradogonzalez.sonus.core.data.local.saf.DiscoveredFile
import com.estebancoloradogonzalez.sonus.core.data.local.saf.FolderListing
import com.estebancoloradogonzalez.sonus.core.data.local.saf.SafDataSource
import com.estebancoloradogonzalez.sonus.core.data.mapper.toScannedTrack
import com.estebancoloradogonzalez.sonus.core.data.scan.FileSettling
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.FolderId
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanMode
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanSummary
import com.estebancoloradogonzalez.sonus.core.domain.model.ScannedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.WaitingFiles
import com.estebancoloradogonzalez.sonus.core.domain.port.CatalogRepository
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.ScanStateEmitter
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Orchestrates the scan on an injected I/O dispatcher (blueprint C-04): recursively discovers audio
 * files (SAF), extracts metadata (ID3) publishing deterministic `Scanning` progress, then delegates
 * the deterministic write to [CatalogSynchronizer] while publishing `Syncing`. A folder that cannot be read whole keeps
 * its tracks, and the others go on (US-044 RN-07). A catalog that cannot be written is caught at this border and
 * returned as a value, preserving the last coherent one (§5.3, principle P1).
 *
 * In [ScanMode.INCREMENTAL] the real diff by `fileLastModifiedMs` (US-008) skips unchanged files
 * *before* extracting their metadata (AC1): a discovered file whose mtime equals the fingerprint
 * persisted for its URI is neither re-read nor re-written, while new or modified files are processed
 * as usual. The purge still runs against the *full* discovered URI set, so skipped-but-present tracks
 * are never removed. Tracks marked as not playable have no fingerprint, so they are always processed (US-029 RN-09).
 * [ScanMode.FULL] processes every discovered file regardless of fingerprints (AC8).
 *
 * [update] does the same silently and in small batches, without looking again at the tracks that could not be read and
 * have not changed (US-044 RN-03). Neither of them reads a file that is still being copied ([FileSettling]).
 */
class CatalogRepositoryImpl
    @Inject
    constructor(
        private val safDataSource: SafDataSource,
        private val id3DataSource: Id3DataSource,
        private val catalogSynchronizer: CatalogSynchronizer,
        private val fileSettling: FileSettling,
        private val scanStateEmitter: ScanStateEmitter,
        private val dispatcherProvider: DispatcherProvider,
    ) : CatalogRepository {
        override suspend fun synchronize(
            sourceFolders: List<SourceFolder>,
            mode: ScanMode,
        ): OperationResult<ScanSummary> =
            withContext(dispatcherProvider.io) {
                returningFailures {
                    scanStateEmitter.update(ScanState.Scanning(processed = 0, total = null))
                    val listings = listingsOf(sourceFolders)
                    val unread = sourceFolders.filter { it.id in listings.unreadFolderIds }
                    if (mode == ScanMode.FULL && unread.isNotEmpty() && unread.size == sourceFolders.size) {
                        OperationResult.Failure(DomainError.ScanAborted(DomainError.PermissionRevoked))
                    } else {
                        val processed = readChanged(listings, mode)
                        scanStateEmitter.update(ScanState.Syncing)
                        val summary = catalogSynchronizer.sync(processed, listings.wholeFolders)
                        OperationResult.Success(summary.copy(unreadFolders = unread.map { it.displayPath }))
                    }
                }
            }

        private suspend fun readChanged(
            listings: Map<FolderId, FolderListing>,
            mode: ScanMode,
        ): List<ScannedTrack> {
            val files = listings.files
            val fingerprints =
                if (mode == ScanMode.INCREMENTAL) catalogSynchronizer.indexedFingerprints() else emptyMap()
            val processed = ArrayList<ScannedTrack>(files.size)
            fileSettling.waitOnlyFor(files.changedSince(fingerprints).map { it.second.uri }.toSet())
            files.forEachIndexed { index, (folderId, file) ->
                currentCoroutineContext().ensureActive()
                if (fingerprints[file.uri] != file.lastModifiedMs) {
                    readComplete(file, folderId, isManual = true)?.let(processed::add)
                }
                scanStateEmitter.update(ScanState.Scanning(processed = index + 1, total = files.size))
            }
            return processed
        }

        override suspend fun update(sourceFolders: List<SourceFolder>): OperationResult<Set<FolderId>> =
            withContext(dispatcherProvider.io) {
                returningFailures {
                    val listings = listingsOf(sourceFolders)
                    val fingerprints = catalogSynchronizer.knownFingerprints()
                    // What is gone leaves first, so that a file that was renamed is never seen twice.
                    catalogSynchronizer.sync(processed = emptyList(), listings.wholeFolders)
                    val batch = mutableListOf<ScannedTrack>()
                    val changed = listings.files.changedSince(fingerprints)
                    fileSettling.waitOnlyFor(changed.map { it.second.uri }.toSet())
                    changed.forEach { (folderId, file) ->
                        currentCoroutineContext().ensureActive()
                        readComplete(file, folderId, isManual = false)?.let(batch::add)
                        if (batch.size == BATCH_SIZE) {
                            catalogSynchronizer.sync(batch.toList(), wholeFolders = emptyList())
                            batch.clear()
                        }
                    }
                    if (batch.isNotEmpty()) {
                        catalogSynchronizer.sync(batch, wholeFolders = emptyList())
                    }
                    OperationResult.Success(listings.unreadFolderIds)
                }
            }

        override suspend fun waitingFiles(): WaitingFiles =
            withContext(dispatcherProvider.io) {
                val readiness =
                    fileSettling.waitingUris.mapNotNull { uri ->
                        val stamp = safDataSource.stampOf(uri)
                        if (stamp == null) {
                            // It is gone or does not answer: it is found again when its folder is read.
                            fileSettling.forget(uri)
                        }
                        stamp?.let { fileSettling.isReady(uri, it) }
                    }
                when {
                    readiness.isEmpty() -> WaitingFiles.NONE
                    readiness.any { it } -> WaitingFiles.READY
                    else -> WaitingFiles.WAITING
                }
            }

        private suspend fun listingsOf(sourceFolders: List<SourceFolder>): Map<FolderId, FolderListing> =
            sourceFolders.associate { it.id to safDataSource.listAudioFiles(it.treeUri) }

        /** What [file] says, or `null` when it is not complete yet and must wait. */
        private suspend fun readComplete(
            file: DiscoveredFile,
            folderId: FolderId,
            isManual: Boolean,
        ): ScannedTrack? {
            if (!fileSettling.canRead(file, isManual)) {
                return null
            }
            val track = id3DataSource.readMetadata(file.uri, file.mimeType).toScannedTrack(file, folderId)
            val isUnreadable = track.availability == TrackAvailability.UNSUPPORTED
            return track.takeIf {
                fileSettling.accepts(file, safDataSource.stampOf(file.uri), isUnreadable, isManual)
            }
        }

        @Suppress("SwallowedException") // Translated to a value at this border (principle P1).
        private inline fun <T> returningFailures(operation: () -> OperationResult<T>): OperationResult<T> =
            try {
                operation()
            } catch (error: SQLiteException) {
                OperationResult.Failure(DomainError.ScanAborted(DomainError.StorageIo))
            }

        private fun List<Pair<FolderId, DiscoveredFile>>.changedSince(fingerprints: Map<String, Long>) =
            filter { (_, file) -> fingerprints[file.uri] != file.lastModifiedMs }

        private val Map<FolderId, FolderListing>.files: List<Pair<FolderId, DiscoveredFile>>
            get() = flatMap { (folderId, listing) -> listing.files.map { folderId to it } }

        private val Map<FolderId, FolderListing>.wholeFolders: List<FolderContent>
            get() =
                filterValues { it.isComplete }
                    .map { (folderId, listing) -> FolderContent(folderId, listing.files.map { it.uri }.toSet()) }

        private val Map<FolderId, FolderListing>.unreadFolderIds: Set<FolderId>
            get() = filterValues { !it.isComplete }.keys

        private companion object {
            /** Few enough for the lists to keep their place, and for an order of the Listener not to wait. */
            const val BATCH_SIZE = 50
        }
    }
