package com.estebancoloradogonzalez.sonus.core.data.scan

import com.estebancoloradogonzalez.sonus.core.data.fake.SettableTimeProvider
import com.estebancoloradogonzalez.sonus.core.data.local.saf.DiscoveredFile
import com.estebancoloradogonzalez.sonus.core.data.local.saf.FileStamp
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** When a file is taken as complete (US-044 RN-10). */
class FileSettlingTest {
    private val time = SettableTimeProvider(NOW_MS)
    private val settling = FileSettling(time)

    /** A file last written [ageMs] ago. */
    private fun file(
        ageMs: Long,
        sizeBytes: Long = 100L,
    ) = DiscoveredFile(URI, "audio/mpeg", NOW_MS - ageMs, sizeBytes)

    private fun canRead(file: DiscoveredFile) = settling.canRead(file, isManual = false)

    private fun accepts(
        file: DiscoveredFile,
        after: FileStamp? = file.stamp,
        isUnreadable: Boolean = false,
        isManual: Boolean = false,
    ) = settling.accepts(file, after, isUnreadable, isManual)

    @Test
    fun `reads a file right away when it was written long ago`() {
        // Arrange
        val file = file(ageMs = 60_000)

        // Act
        val canRead = canRead(file)

        // Assert
        assertThat(canRead).isTrue()
    }

    @Test
    fun `waits three seconds when the file was just written`() {
        // Arrange
        val file = file(ageMs = 0)
        val atFirst = canRead(file)

        // Act
        time.nowMs += 3_000
        val later = canRead(file)

        // Assert
        assertThat(atFirst).isFalse()
        assertThat(later).isTrue()
    }

    @Test
    fun `waits when the file grows although its date is old`() {
        // Arrange - some copies set the date of the original file
        canRead(file(ageMs = 60_000, sizeBytes = 100))
        time.nowMs += 1_000
        val grown = file(ageMs = 60_000, sizeBytes = 200)
        val whileGrowing = canRead(grown)

        // Act
        time.nowMs += 3_000
        val later = canRead(grown)

        // Assert
        assertThat(whileGrowing).isFalse()
        assertThat(later).isTrue()
    }

    @Test
    fun `reads a file right away when its date is in the future`() {
        // Arrange
        val file = file(ageMs = -60_000)

        // Act
        val canRead = canRead(file)

        // Assert
        assertThat(canRead).isTrue()
    }

    @Test
    fun `rejects what was read when the file went on growing`() {
        // Arrange
        val file = file(ageMs = 60_000)
        canRead(file)

        // Act
        val isAccepted = accepts(file, after = FileStamp(sizeBytes = 200, file.lastModifiedMs))

        // Assert
        assertThat(isAccepted).isFalse()
        assertThat(settling.waitingUris).containsExactly(URI)
    }

    @Test
    fun `forgets the file when it is accepted`() {
        // Arrange
        val file = file(ageMs = 60_000)
        canRead(file)

        // Act
        val isAccepted = accepts(file)

        // Assert
        assertThat(isAccepted).isTrue()
        assertThat(settling.waitingUris).isEmpty()
    }

    @Test
    fun `waits thirty seconds without reading it again when a file cannot be read`() {
        // Arrange
        val file = file(ageMs = 60_000)
        canRead(file)
        val atFirst = accepts(file, isUnreadable = true)
        time.nowMs += 29_000
        val meanwhile = canRead(file)

        // Act
        time.nowMs += 1_000
        val later = canRead(file) && accepts(file, isUnreadable = true)

        // Assert
        assertThat(atFirst).isFalse()
        assertThat(meanwhile).isFalse()
        assertThat(later).isTrue()
    }

    @Test
    fun `believes at once that an old file cannot be read when the Listener asks for the scan`() {
        // Arrange
        val file = file(ageMs = 60_000)
        settling.canRead(file, isManual = true)

        // Act
        val isAccepted = accepts(file, isUnreadable = true, isManual = true)

        // Assert
        assertThat(isAccepted).isTrue()
    }

    @Test
    fun `forgets the file when it no longer answers`() {
        // Arrange
        val file = file(ageMs = 60_000)
        canRead(file)

        // Act
        val isAccepted = accepts(file, after = null)

        // Assert
        assertThat(isAccepted).isFalse()
        assertThat(settling.waitingUris).isEmpty()
    }

    private companion object {
        const val URI = "content://doc/a"
        const val NOW_MS = 1_000_000L
    }
}
