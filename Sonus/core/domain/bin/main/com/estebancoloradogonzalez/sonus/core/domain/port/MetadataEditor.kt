package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/**
 * Port that corrects the tags and the artwork of the audio files and brings the catalog up to date ([RF-04],
 * `TRG-META-01`).
 */
interface MetadataEditor {
    /** What the file of [trackId] says now. Fails with `EntityNotFound` when the track left the library. */
    suspend fun load(trackId: TrackId): OperationResult<EditableTrack>

    /**
     * Applies [command] entirely or not at all (US-031 RN-06), and goes on even if whoever asked for it is gone. The
     * first problem in the order of RN-12 is the only one reported: `EntityNotFound`, `ScanInProgress`, `TrackInUse`,
     * `PermissionRevoked`, `FileUnavailable`, `StorageFull` or `TagWriteFailed`.
     */
    suspend fun edit(command: MetadataCommand.EditTags): OperationResult<Unit>

    /** The same as [edit] for whoever already has the turn of [LibraryWriteLock], which goes on to other tracks. */
    suspend fun editWithinTurn(command: MetadataCommand.EditTags): OperationResult<Unit>

    /**
     * Brings the file of [trackId] up to date with the type that the library has, if it was pending (US-046 RN-05).
     * Writes nothing when it already says it (RN-06). Fails like [edit], and then it is still pending. To be called
     * within [LibraryWriteLock].
     */
    suspend fun writePendingType(trackId: TrackId): OperationResult<Unit>

    /**
     * Whether the format of the file at [uri] admits changes (US-031 RN-14). One that cannot be read is taken for
     * editable: why it cannot is told when saving.
     */
    suspend fun isEditable(uri: String): Boolean

    /**
     * Finishes, or undoes, the edits that were interrupted because the system closed the app (US-031 Scenario 13). What
     * cannot be done now stays for the next time. To be called within [LibraryWriteLock], before using the files.
     */
    suspend fun recoverInterrupted()
}
