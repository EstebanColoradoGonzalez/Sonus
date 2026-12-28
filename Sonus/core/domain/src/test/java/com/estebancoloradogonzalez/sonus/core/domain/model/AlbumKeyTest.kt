package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AlbumKeyTest {
    private fun track(
        album: String?,
        artist: String?,
        areTagsEditable: Boolean = true,
    ) = EditableTrack(
        trackId = 5L,
        tags =
            buildMap {
                album?.let { put(TagField.ALBUM, it) }
                artist?.let { put(TagField.ARTIST, it) }
            },
        contentType = ContentType.MUSIC,
        areTagsEditable = areTagsEditable,
    )

    @Test
    fun `leaves out the spaces around but keeps the case when the album is written`() {
        // Arrange
        val track = track(album = "  the Wall ", artist = " Pink Floyd ")

        // Act
        val key = track.albumKey()

        // Assert
        assertThat(key).isEqualTo(AlbumKey(name = "the Wall", artistName = "Pink Floyd"))
    }

    @Test
    fun `has an empty artist when the tag is absent or blank`() {
        // Arrange
        val tracks = listOf(track("The Wall", null), track("The Wall", "  "))

        // Act
        val keys = tracks.map { it.albumKey() }

        // Assert
        val expected = AlbumKey(name = "The Wall", artistName = "")
        assertThat(keys).containsExactly(expected, expected)
    }

    @Test
    fun `says no album when it is absent or blank or the tags cannot be edited`() {
        // Arrange
        val tracks = listOf(track(null, "A"), track("  ", "A"), track("The Wall", "A", areTagsEditable = false))

        // Act
        val keys = tracks.mapNotNull { it.albumKey() }

        // Assert
        assertThat(keys).isEmpty()
    }
}
