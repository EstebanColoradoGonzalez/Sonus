package com.estebancoloradogonzalez.sonus.feature.player.presentation

import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.feature.player.R
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PlaybackNoticesTest {
    /** Each resource as its id and what fills it. */
    private val getString: (Int, Array<out Any>) -> String = { id, args -> (listOf(id) + args).joinToString() }

    @Test
    fun `gives the reason of each cause when one track was passed over`() {
        // Arrange
        val notices = listOf(false, true).map { SkipNotice.OneTrack("Eterna Soledad", isMissing = it) }

        // Act
        val texts = notices.map { it.toText(getString) }

        // Assert
        assertThat(texts)
            .containsExactly(
                "${R.string.player_skipped_unplayable}, Eterna Soledad",
                "${R.string.player_skipped_missing}, Eterna Soledad",
            ).inOrder()
    }

    @Test
    fun `uses the label for no title when the track passed over has none`() {
        // Arrange
        val notices = listOf(null, " ").map { SkipNotice.OneTrack(it, isMissing = false) }

        // Act
        val texts = notices.map { it.toText(getString) }.distinct()

        // Assert
        assertThat(texts).containsExactly("${R.string.player_skipped_unplayable}, ${R.string.player_no_title}")
    }

    @Test
    fun `tells how many tracks were passed over when there were several`() {
        // Arrange
        val notice = SkipNotice.SeveralTracks(3)

        // Act
        val text = notice.toText(getString)

        // Assert
        assertThat(text).isEqualTo("${R.string.player_skipped_several}, 3")
    }

    @Test
    fun `tells that nothing can be played when every track of the queue failed`() {
        // Arrange
        val notice = SkipNotice.NothingPlayable

        // Act
        val text = notice.toText(getString)

        // Assert
        assertThat(text).isEqualTo("${R.string.player_nothing_playable}")
    }
}
