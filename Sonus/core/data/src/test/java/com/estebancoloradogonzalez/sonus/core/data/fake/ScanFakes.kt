package com.estebancoloradogonzalez.sonus.core.data.fake

import com.estebancoloradogonzalez.sonus.core.data.id3.Id3DataSource
import com.estebancoloradogonzalez.sonus.core.data.id3.RawTrackMetadata
import com.estebancoloradogonzalez.sonus.core.data.local.saf.DiscoveredFile
import com.estebancoloradogonzalez.sonus.core.data.local.saf.FileStamp
import com.estebancoloradogonzalez.sonus.core.data.local.saf.FolderListing
import com.estebancoloradogonzalez.sonus.core.data.local.saf.SafDataSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.ScanState
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.port.ScanStateEmitter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Returns preconfigured files per tree URI. The folders of [unreadTrees] do not answer. */
class FakeSafDataSource(
    var filesByTree: Map<String, List<DiscoveredFile>> = emptyMap(),
    var unreadTrees: Set<String> = emptySet(),
    private val missingUris: Set<String> = emptySet(),
) : SafDataSource {
    /** What a file is like when it is looked at again, if it is not as it was listed. */
    var stampsNow: Map<String, FileStamp?> = emptyMap()

    override suspend fun isMissing(uri: String): Boolean = uri in missingUris

    override suspend fun listAudioFiles(treeUri: String): FolderListing =
        FolderListing(filesByTree[treeUri].orEmpty(), isComplete = treeUri !in unreadTrees)

    override suspend fun stampOf(uri: String): FileStamp? =
        if (uri in stampsNow) stampsNow[uri] else filesByTree.values.flatten().firstOrNull { it.uri == uri }?.stamp
}

/** Returns preconfigured metadata per URI; defaults to a minimal available track. */
class FakeId3DataSource(
    private val metadataByUri: Map<String, RawTrackMetadata> = emptyMap(),
) : Id3DataSource {
    /** Every URI whose metadata was read, in order — lets tests assert unchanged files are skipped (AC1). */
    val readUris = mutableListOf<String>()

    override fun readMetadata(
        uri: String,
        mimeType: String,
    ): RawTrackMetadata {
        readUris.add(uri)
        return metadataByUri[uri]
            ?: RawTrackMetadata(
                title = null,
                artistName = null,
                albumName = null,
                genreName = null,
                contentType = ContentType.UNKNOWN,
                trackNumber = null,
                releaseYear = null,
                durationMs = 1_000L,
                hasEmbeddedArtwork = false,
                availability = TrackAvailability.AVAILABLE,
            )
    }
}

/** Records every scan-state emission. */
class RecordingScanStateEmitter : ScanStateEmitter {
    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    override val state: StateFlow<ScanState> = _state

    val emissions = mutableListOf<ScanState>()

    override suspend fun update(state: ScanState) {
        emissions.add(state)
        _state.value = state
    }
}

/** [DispatcherProvider] backed by a single injected test dispatcher. */
class TestDispatcherProvider(
    private val dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
    override val main: CoroutineDispatcher = dispatcher
}
