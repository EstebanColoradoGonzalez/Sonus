package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.RepeatMode
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ModeButtonsTest {
    @Test
    fun `tells shuffle on from off when it is shown`() {
        // Arrange
        val states = listOf(true, false)

        // Act
        val icons = states.map(::shuffleIconOf)
        val labels = states.map(::shuffleLabelOf)

        // Assert
        assertThat(icons).containsExactly(R.drawable.ic_shuffle_on, R.drawable.ic_shuffle_off).inOrder()
        assertThat(labels).containsExactly(R.string.playback_shuffle_on, R.string.playback_shuffle_off).inOrder()
    }

    @Test
    fun `has its own icon and label when each repeat mode is shown`() {
        // Arrange
        val modes = listOf(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.ONE)

        // Act
        val icons = modes.map(::repeatIconOf)
        val labels = modes.map(::repeatLabelOf)

        // Assert
        assertThat(icons)
            .containsExactly(R.drawable.ic_repeat_off, R.drawable.ic_repeat_all, R.drawable.ic_repeat_one)
            .inOrder()
        assertThat(labels)
            .containsExactly(R.string.playback_repeat_off, R.string.playback_repeat_all, R.string.playback_repeat_one)
            .inOrder()
    }
}
