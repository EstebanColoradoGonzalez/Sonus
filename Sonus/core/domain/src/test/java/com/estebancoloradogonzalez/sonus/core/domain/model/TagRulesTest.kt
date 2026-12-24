package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TagRulesTest {
    private val original =
        mapOf(
            TagField.TITLE to "Mi Primer Dia Sin Ti",
            TagField.ARTIST to "Enanitos Verdes",
            TagField.TRACK_NUMBER to "2",
            TagField.YEAR to "1994",
        )

    @Test
    fun `accepts a track number when it goes from 1 to 999 or is empty`() {
        // Arrange
        val texts = listOf("0", "1", "999", "1000", "", "abc", "-1", "1.5", "007", "99999999999999")

        // Act
        val accepted = texts.filter { TagField.TRACK_NUMBER.isValid(it) }

        // Assert
        assertThat(accepted).containsExactly("1", "999", "", "007").inOrder()
    }

    @Test
    fun `accepts a year when it goes from 1 to 9999 or is empty`() {
        // Arrange
        val texts = listOf("0", "1", "9999", "10000", "", "abc", "-1", " 1994 ")

        // Act
        val accepted = texts.filter { TagField.YEAR.isValid(it) }

        // Assert
        assertThat(accepted).containsExactly("1", "9999", "", " 1994 ").inOrder()
    }

    @Test
    fun `changes nothing when only the spaces around or the leading zeros differ`() {
        // Arrange
        val edited = original + (TagField.TITLE to "Mi Primer Dia Sin Ti ") + (TagField.TRACK_NUMBER to "02")

        // Act
        val changes = tagChanges(original, edited)

        // Assert
        assertThat(changes).isEmpty()
    }

    @Test
    fun `keeps the inner spaces when a text changes`() {
        // Arrange
        val edited = original + (TagField.TITLE to "  Eterna  Soledad  ")

        // Act
        val changes = tagChanges(original, edited)

        // Assert
        assertThat(changes).containsExactly(TagField.TITLE, "Eterna  Soledad")
    }

    @Test
    fun `removes the tag when its field is empty or blank`() {
        // Arrange
        val edited = original + (TagField.ARTIST to "   ") + (TagField.YEAR to "")

        // Act
        val changes = tagChanges(original, edited)

        // Assert
        assertThat(changes).containsExactly(TagField.ARTIST, null, TagField.YEAR, null)
    }

    @Test
    fun `leaves out a number beyond the limit when it was already in the file`() {
        // Arrange
        val outOfRange = original + (TagField.TRACK_NUMBER to "1005")

        // Act
        val changes = tagChanges(outOfRange, outOfRange + (TagField.TITLE to "Otro"))

        // Assert
        assertThat(changes).containsExactly(TagField.TITLE, "Otro")
    }
}
