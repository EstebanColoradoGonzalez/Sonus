package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/** Port that deletes the audio files from the device and everything Sonus keeps of them ([RF-06], `TRG-FILE-01`). */
interface FileSystemGateway {
    /** Name of the file of [trackId], with its extension, or `null` when the storage does not tell it. */
    suspend fun fileNameOf(trackId: TrackId): OperationResult<String?>

    /**
     * Deletes the file of [trackId], and then the track from the library, the playlists and the queue. It goes on even
     * if whoever asked for it is gone. Only the first problem in the order of US-038 RN-06 is reported, and it changes
     * nothing: `EntityNotFound`, `ScanInProgress`, `PermissionRevoked` or `StorageIo`. There are two exceptions:
     * `FileUnavailable` tells that the file was already gone, and the track has left everywhere too; and
     * `CatalogNotUpdated`, that the file was deleted but the track is still everywhere.
     */
    suspend fun delete(trackId: TrackId): OperationResult<Unit>
}
