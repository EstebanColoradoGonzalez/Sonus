package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult

/** Port that turns an image of the device into one that can be kept in the audio files (US-043 RN-02 to RN-04). */
interface ArtworkPreparer {
    /** The image at [uri], which is only read. Fails with `ImageUnreadable` when it cannot be opened. */
    suspend fun prepare(uri: String): OperationResult<PreparedArtwork>
}
