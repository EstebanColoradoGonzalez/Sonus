package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.feature.library.R
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** What the menu of a track offers in each list (US-038 Scenario 8, RN-02). */
class TrackOptionsTest {
    private val album = LibraryNode.AlbumTracks(albumId = 1, albumName = "Ruta 40")
    private val playlist = LibraryNode.PlaylistTracks(playlistId = 1, playlistName = "Calma")
    private val playable = TrackViewBuilder().build()
    private val unplayable = TrackViewBuilder().withAvailability(TrackAvailability.UNSUPPORTED).build()
    private var deleted: List<TrackView> = emptyList()
    private val actions =
        TrackActions(
            onAddToPlaylist = {},
            onEdit = {},
            onRemoveFromPlaylist = { _, _ -> },
            onDeleteFile = { deleted += it },
        )

    private fun TrackView.optionsIn(node: LibraryNode) = options(node, onCommand = {}, actions)

    @Test
    fun `offers deleting the file last when the track can be played`() {
        // Arrange (QA-09)
        val nodes = listOf(album, playlist)

        // Act
        val labels = nodes.map { node -> playable.optionsIn(node).map { it.labelRes } }

        // Assert
        val common =
            listOf(
                R.string.library_play_next,
                R.string.library_add_to_queue,
                R.string.library_add_to_playlist,
                R.string.library_edit_track,
            )
        assertThat(labels)
            .containsExactly(
                common + R.string.library_delete_file,
                common + R.string.library_remove_from_playlist + R.string.library_delete_file,
            ).inOrder()
    }

    @Test
    fun `offers only deleting the file when the track cannot be played outside a playlist`() {
        // Arrange (QA-09)
        val nodes = listOf(album, playlist)

        // Act
        val labels = nodes.map { node -> unplayable.optionsIn(node).map { it.labelRes } }

        // Assert
        assertThat(labels)
            .containsExactly(
                listOf(R.string.library_delete_file),
                listOf(R.string.library_remove_from_playlist, R.string.library_delete_file),
            ).inOrder()
    }

    @Test
    fun `asks to delete the file of that track when the option is chosen`() {
        // Arrange (QA-09)
        val option = unplayable.optionsIn(album).last()

        // Act
        option.onSelect()

        // Assert
        assertThat(deleted).containsExactly(unplayable)
    }
}
