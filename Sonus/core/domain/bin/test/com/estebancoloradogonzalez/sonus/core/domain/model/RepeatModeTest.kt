package com.estebancoloradogonzalez.sonus.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class RepeatModeTest {
    @Test
    fun `goes through the whole queue and one track back to off when it advances three times`() {
        // Arrange
        val initial = RepeatMode.OFF

        // Act
        val modes = generateSequence(initial) { it.next() }.take(4).toList()

        // Assert
        assertThat(modes)
            .containsExactly(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.ONE, RepeatMode.OFF)
            .inOrder()
    }
}
