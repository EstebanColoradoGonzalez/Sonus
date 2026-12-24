package com.estebancoloradogonzalez.sonus.service.playback

import androidx.media3.common.PlaybackException
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.io.EOFException
import java.io.IOException

class FailureCauseTest {
    @Test
    fun `proves that the file is damaged when it was read but cannot be decoded`() {
        // Arrange
        val codes =
            listOf(
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            )

        // Act
        val areDamaged = codes.map { isDamagedFile(it, cause = null) }.distinct()

        // Assert
        assertThat(areDamaged).containsExactly(true)
    }

    @Test
    fun `proves nothing when the file could not be read or the device failed`() {
        // Arrange
        val codes =
            listOf(
                PlaybackException.ERROR_CODE_UNSPECIFIED,
                PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
            )

        // Act
        val areDamaged = codes.map { isDamagedFile(it, IOException("disk")) }.distinct()

        // Assert
        assertThat(areDamaged).containsExactly(false)
    }

    @Test
    fun `proves that the file is damaged when it ends too soon`() {
        // Arrange
        val cause = IOException(EOFException())

        // Act
        val isDamaged = isDamagedFile(PlaybackException.ERROR_CODE_IO_UNSPECIFIED, cause)

        // Assert
        assertThat(isDamaged).isTrue()
    }
}
