package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.port.MetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/** In-memory [MetadataEditor] with configurable outcomes that records what it was asked. */
class FakeMetadataEditor(
    private val track: EditableTrack? = null,
    private val editResult: OperationResult<Unit> = OperationResult.Success(Unit),
) : MetadataEditor {
    var edits: List<MetadataCommand.EditTags> = emptyList()
        private set
    var recoveryCount = 0
        private set

    /** What saving a track within a turn answers, and what happens meanwhile. */
    var onEditWithinTurn: suspend (MetadataCommand.EditTags) -> OperationResult<Unit> = { editResult }

    /** Files whose format does not admit changes. */
    var notEditableUris: Set<String> = emptySet()

    /** The tracks whose type was asked to be written, in order, and what writing each one does and answers. */
    var typeWrites: List<TrackId> = emptyList()
        private set
    var onWritePendingType: suspend (TrackId) -> OperationResult<Unit> = { OperationResult.Success(Unit) }

    override suspend fun load(trackId: TrackId): OperationResult<EditableTrack> =
        track?.let { OperationResult.Success(it) }
            ?: OperationResult.Failure(DomainError.EntityNotFound("track", trackId))

    override suspend fun edit(command: MetadataCommand.EditTags): OperationResult<Unit> {
        edits += command
        return editResult
    }

    override suspend fun editWithinTurn(command: MetadataCommand.EditTags): OperationResult<Unit> {
        edits += command
        return onEditWithinTurn(command)
    }

    override suspend fun writePendingType(trackId: TrackId): OperationResult<Unit> {
        typeWrites += trackId
        return onWritePendingType(trackId)
    }

    override suspend fun isEditable(uri: String): Boolean = uri !in notEditableUris

    override suspend fun recoverInterrupted() {
        recoveryCount++
    }
}
