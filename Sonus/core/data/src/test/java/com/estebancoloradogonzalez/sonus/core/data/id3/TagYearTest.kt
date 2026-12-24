package com.estebancoloradogonzalez.sonus.core.data.id3

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TagYearTest {
    @Test
    fun `takes the year when the text is a whole date and any other number as it is`() {
        // Arrange
        val texts =
            listOf("1994", " 1994 ", "1994-05-03", "1994-05-03T10:00", "10000", "0", "19940503", "abc", "", null)

        // Act
        val years = texts.map(::yearOf)

        // Assert
        assertThat(years).containsExactly(1994, 1994, 1994, 1994, 10_000, 0, 19_940_503, null, null, null).inOrder()
    }
}
