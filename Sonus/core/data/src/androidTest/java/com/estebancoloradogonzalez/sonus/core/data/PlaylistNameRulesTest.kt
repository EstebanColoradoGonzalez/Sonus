package com.estebancoloradogonzalez.sonus.core.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.limitPlaylistName
import com.estebancoloradogonzalez.sonus.core.domain.model.sortedByName
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The rules of the name rely on the regular expressions and the text normalization of the platform, which are not the
 * ones of the JVM. They are tested in the domain, and here only what could differ on a device (US-032 RN-02, RN-04).
 */
@RunWith(AndroidJUnit4::class)
class PlaylistNameRulesTest {
    @Test
    fun keepsTheEmojiWholeWhenItIsTheLastCharacterThatFits() {
        // Arrange - simple, with skin tone, a family and a flag
        val letters = "a".repeat(99)
        val emojis =
            listOf(
                "\uD83C\uDFB5",
                "\uD83D\uDC4D\uD83C\uDFFD",
                "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67",
                "\uD83C\uDDE8\uD83C\uDDF4",
            )

        // Act
        val limited = emojis.map { limitPlaylistName(letters + it + "z") }

        // Assert
        assertThat(limited).isEqualTo(emojis.map { letters + it })
    }

    @Test
    fun turnsEachLineBreakIntoASpaceWhenATextIsPasted() {
        // Arrange
        val texts = listOf("Rock\nPop", "Rock\r\nPop")

        // Act
        val limited = texts.map(::limitPlaylistName)

        // Assert
        assertThat(limited).containsExactly("Rock Pop", "Rock Pop")
    }

    @Test
    fun putsTheEnyeAfterTheNWhenSorting() {
        // Arrange
        val names = listOf("Zamba", "Ñame", "Ánimo", "Nube", "banda")

        // Act
        val playlists = names.mapIndexed { index, name -> PlaylistView(index + 1L, name, trackCount = 0) }
        val sorted = playlists.sortedByName().map { it.name }

        // Assert
        assertThat(sorted).containsExactly("Ánimo", "banda", "Nube", "Ñame", "Zamba").inOrder()
    }
}
