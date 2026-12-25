package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/** Keeps the Playback Engine away from the files that are being written (US-031 RN-09) or deleted (US-038). */
interface TrackFileReservation {
    /**
     * Reserves the files at [uris], left halfway when the app was closed. The engine opens no file at all until this is
     * called for the first time.
     */
    suspend fun reserveInterrupted(uris: Set<String>)

    /**
     * Reserves the file at [uri] of [trackId]: from now on the engine waits to open it, and drops what it had read
     * ahead. Returns `false`, reserving nothing, when it is the current track.
     */
    suspend fun reserve(
        trackId: TrackId,
        uri: String,
    ): Boolean

    /**
     * Reserves the file at [uri], about to be deleted, even if it is the one of the current track: what is already open
     * goes on, but the engine waits to open it again.
     */
    suspend fun reserveForDeletion(uri: String)

    /** The file at [uri] can be opened again. */
    suspend fun release(uri: String)
}
