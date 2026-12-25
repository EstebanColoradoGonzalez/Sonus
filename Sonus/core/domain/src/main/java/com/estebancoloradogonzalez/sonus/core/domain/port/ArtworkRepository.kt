package com.estebancoloradogonzalez.sonus.core.domain.port

/** Port that reads the artwork carried by the audio files. Nothing is ever written ([RNF-08], US-040 RN-05). */
interface ArtworkRepository {
    /** The image, still encoded, in the file at [uri], or `null` when it carries none or cannot be read. */
    suspend fun read(uri: String): ByteArray?
}
