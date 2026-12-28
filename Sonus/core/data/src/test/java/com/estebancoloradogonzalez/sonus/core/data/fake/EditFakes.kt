package com.estebancoloradogonzalez.sonus.core.data.fake

import com.estebancoloradogonzalez.sonus.core.data.edit.PendingTagEdit
import com.estebancoloradogonzalez.sonus.core.data.edit.TagEditJournal
import com.estebancoloradogonzalez.sonus.core.data.id3.AudioFormat
import com.estebancoloradogonzalez.sonus.core.data.local.saf.AudioFileDataSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.TrackFileReservation
import java.io.File

/** In-memory [TagEditJournal] that writes down each step in [steps]. The errors, when set, are thrown by their step. */
class FakeTagEditJournal(
    private val steps: MutableList<String>,
) : TagEditJournal {
    var registered: Map<Long, PendingTagEdit> = emptyMap()
        private set
    var preparedArtwork: ArtworkChange? = null
        private set
    var prepareError: Exception? = null
    var applyError: Exception? = null
    var undoError: Exception? = null

    /** The system closed the app while [edit] was being saved. */
    fun interrupt(edit: PendingTagEdit) {
        registered += edit.trackId to edit
    }

    override fun pending(): List<PendingTagEdit> = registered.values.toList()

    override fun prepare(
        edit: PendingTagEdit,
        changes: Map<TagField, String?>,
        artwork: ArtworkChange?,
    ) {
        steps += "prepare"
        preparedArtwork = artwork
        prepareError?.let { throw it }
        registered += edit.trackId to edit
    }

    override fun apply(edit: PendingTagEdit) {
        steps += "apply"
        applyError?.let { throw it }
    }

    override fun undo(edit: PendingTagEdit) {
        steps += "undo"
        registered += edit.trackId to edit.copy(isUndone = true)
        undoError?.let { throw it }
    }

    override fun close(edit: PendingTagEdit) {
        steps += "close"
        registered -= edit.trackId
    }
}

/** [TrackFileReservation] of an engine that plays [current]. Writes down each step in [steps]. */
class FakeTrackFileReservation(
    private val steps: MutableList<String>,
) : TrackFileReservation {
    var current: TrackId? = null

    override suspend fun reserveInterrupted(uris: Set<String>) {
        steps += "reserveInterrupted ${uris.size}"
    }

    override suspend fun reserve(
        trackId: TrackId,
        uri: String,
    ): Boolean {
        steps += "reserve"
        return trackId != current
    }

    override suspend fun reserveForDeletion(uri: String) {
        steps += "reserveForDeletion"
    }

    override suspend fun release(uri: String) {
        steps += "release"
    }
}

/**
 * Files of one [format], or that fail with [formatError] when it is asked. Deleting one calls [onDelete], which may
 * throw.
 */
class FakeAudioFileDataSource : AudioFileDataSource {
    var format: AudioFormat? = AudioFormat.MP3
    var formatError: Exception? = null
    var onDelete: (String) -> Unit = {}

    /** What tells the name of a file. */
    var readName: (String) -> String? = { null }

    override fun formatOf(uri: String): AudioFormat? {
        formatError?.let { throw it }
        return format
    }

    override fun sizeOf(uri: String): Long = 1_000L

    override fun nameOf(uri: String): String? = readName(uri)

    override fun delete(uri: String) = onDelete(uri)

    override fun lastModifiedMs(uri: String): Long = 99L

    override fun requireWritable(uri: String) = Unit

    override fun copyTo(
        uri: String,
        target: File,
    ) = Unit

    override fun overwrite(
        uri: String,
        source: File,
    ) = Unit
}
