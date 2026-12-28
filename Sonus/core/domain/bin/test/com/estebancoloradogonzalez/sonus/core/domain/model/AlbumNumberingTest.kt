package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.builder.AlbumTrackNumberBuilder
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AlbumNumberingTest {
    private fun numbering(vararg numbers: Int?) =
        AlbumNumbering(
            album = AlbumKey(name = "The Wall", artistName = "Pink Floyd"),
            otherTracks =
                numbers.mapIndexed { index, number ->
                    AlbumTrackNumberBuilder().withTrackId(index + 1L).withNumber(number).build()
                },
        )

    @Test
    fun `offers the first missing number when there is a gap`() {
        // Arrange
        val numbering = numbering(1, 2, 4, null)

        // Act
        val free = numbering.freeNumber

        // Assert
        assertThat(free).isEqualTo(3)
    }

    @Test
    fun `offers the number 1 when no other track has a valid number`() {
        // Arrange
        val numberings = listOf(numbering(), numbering(null), numbering(0, 1000))

        // Act
        val free = numberings.map { it.freeNumber }

        // Assert
        assertThat(free).containsExactly(1, 1, 1)
    }

    @Test
    fun `offers the next number when there are no gaps`() {
        // Arrange
        val numbering = numbering(1, 2, 2, 3)

        // Act
        val free = numbering.freeNumber

        // Assert
        assertThat(free).isEqualTo(4)
    }

    @Test
    fun `offers no number when all are used`() {
        // Arrange
        val numbering = numbering(*(1..999).toList().toTypedArray())

        // Act
        val free = numbering.freeNumber

        // Assert
        assertThat(free).isNull()
    }

    @Test
    fun `finds every track with the number when it has zeros or spaces around`() {
        // Arrange
        val numbering = numbering(2, 3, 2)

        // Act
        val found = listOf("2", "02", " 2 ").map { text -> numbering.tracksWithNumber(text).map { it.trackId } }

        // Assert
        assertThat(found).containsExactly(listOf(1L, 3L), listOf(1L, 3L), listOf(1L, 3L))
    }

    @Test
    fun `finds no track when the text is not a valid number`() {
        // Arrange
        val numbering = numbering(0, 1000, null)

        // Act
        val found = listOf("", "0", "1000", "abc", "99999999999999").flatMap { numbering.tracksWithNumber(it) }

        // Assert
        assertThat(found).isEmpty()
    }
}
