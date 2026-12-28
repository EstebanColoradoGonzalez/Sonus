package com.estebancoloradogonzalez.sonus.core.domain.model

/**
 * An image chosen by the Listener, already as it is kept in the audio files: an upright JPEG of [width] x [height],
 * within the limits of US-043 RN-03 and without the data of the photo (RN-04).
 */
data class PreparedArtwork(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
) {
    // Two arrays with the same content are different for a data class.
    override fun equals(other: Any?): Boolean =
        other is PreparedArtwork && bytes.contentEquals(other.bytes) && width == other.width && height == other.height

    override fun hashCode(): Int = bytes.contentHashCode()
}
