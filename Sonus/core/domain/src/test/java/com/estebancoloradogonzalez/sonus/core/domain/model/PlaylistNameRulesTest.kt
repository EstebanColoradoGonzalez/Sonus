package com.estebancoloradogonzalez.sonus.core.domain.model

import com.estebancoloradogonzalez.sonus.core.domain.builder.PlaylistViewBuilder
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PlaylistNameRulesTest {
    private val letters = "a".repeat(99)

    @Test
    fun `keeps the whole name when it has up to 100 characters`() {
        // Arrange (QA-06)
        val names = listOf(letters, letters + "b")

        // Act
        val limited = names.map(::limitPlaylistName)

        // Assert
        assertThat(limited).isEqualTo(names)
    }

    @Test
    fun `keeps the first 100 characters when the name is longer`() {
        // Arrange (QA-06)
        val name = letters + "bc"

        // Act
        val limited = limitPlaylistName(name)

        // Assert
        assertThat(limited).isEqualTo(letters + "b")
    }

    @Test
    fun `keeps the emoji whole when it is the last character that fits`() {
        // Arrange (QA-06) - simple, with skin tone, a family and a flag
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
    fun `counts the spaces around the name when limiting it`() {
        // Arrange (RN-02)
        val name = "  " + letters

        // Act
        val normalized = normalizePlaylistName(name)

        // Assert
        assertThat(normalized).isEqualTo("a".repeat(98))
    }

    @Test
    fun `turns each line break into a space when a text is pasted`() {
        // Arrange (QA-12)
        val texts = listOf("Rock\nPop", "Rock\r\nPop", "Rock\rPop")

        // Act
        val limited = texts.map(::limitPlaylistName)

        // Assert
        assertThat(limited.distinct()).containsExactly("Rock Pop")
    }

    @Test
    fun `removes only the spaces around the name when normalizing it`() {
        // Arrange (QA-12)
        val names = listOf("  Para  correr  ", "Mañana ☀ (2026)")

        // Act
        val normalized = names.map(::normalizePlaylistName)

        // Assert
        assertThat(normalized).containsExactly("Para  correr", "Mañana ☀ (2026)").inOrder()
    }

    @Test
    fun `ignores case and accents and puts the enye after the n when sorting`() {
        // Arrange (QA-13)
        val names = listOf("viajes", "Zamba", "Ánimo", "concentración", "Árbol", "Banda", "Ñame", "Nube")

        // Act
        val sorted = playlists(names).sortedByName().map { it.name }

        // Assert
        assertThat(sorted)
            .containsExactly("Ánimo", "Árbol", "Banda", "concentración", "Nube", "Ñame", "viajes", "Zamba")
            .inOrder()
    }

    @Test
    fun `puts the enye between the n and the o when it is inside the name`() {
        // Arrange - the second one is written with a separate tilde
        val names = listOf("Caoba", "Can\u0303a", "Caña", "Canza")

        // Act
        val sorted = playlists(names).sortedByName().map { it.name }

        // Assert
        assertThat(sorted).containsExactly("Canza", "Can\u0303a", "Caña", "Caoba").inOrder()
    }

    @Test
    fun `puts the one created before first when the names are equal for the order`() {
        // Arrange (QA-05) - given in another order
        val playlists = playlists(listOf("para correr", "Para correr", "Pará correr")).reversed()

        // Act
        val sorted = playlists.sortedByName().map { it.id }

        // Assert
        assertThat(sorted).containsExactly(1L, 2L, 3L).inOrder()
    }

    /** One playlist per name, created in that order. */
    private fun playlists(names: List<String>) =
        names.mapIndexed { index, name -> PlaylistViewBuilder().withId(index + 1L).withName(name).build() }
}
