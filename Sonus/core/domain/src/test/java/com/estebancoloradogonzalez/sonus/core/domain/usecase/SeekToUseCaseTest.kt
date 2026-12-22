package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SeekToUseCaseTest {
    private val playbackController = FakePlaybackController()
    private val useCase = SeekToUseCase(playbackController)

    @Test
    fun `relays the position and the playthrough when invoked`() =
        runTest {
            // Act
            useCase(PlayerCommand.SeekTo(positionMs = 148_000, playthroughId = 7))

            // Assert
            assertThat(playbackController.seeks).containsExactly(148_000L to 7L)
        }
}
