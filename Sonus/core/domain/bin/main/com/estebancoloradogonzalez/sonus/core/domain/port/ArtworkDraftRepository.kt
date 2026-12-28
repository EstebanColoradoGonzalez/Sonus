package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork

/**
 * Port that keeps a copy of the image chosen in the form of a track, only so that it is still there if the system
 * closes the app meanwhile (US-043 RN-14). There is one at most.
 */
interface ArtworkDraftRepository {
    /** Keeps [image] instead of the previous one. Without room for it, the image just could not be recovered. */
    suspend fun save(image: PreparedArtwork)

    suspend fun load(): PreparedArtwork?

    suspend fun clear()
}
