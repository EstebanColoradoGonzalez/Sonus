package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueueFileCoordinatorTest {
    private val queue = FakeActivePlaybackDao(List(5) { MUSIC })

    private fun PlayerUnderTest.files() = QueueFileCoordinator(engine, skips, loadedQueue)

    private fun QueueFileCoordinator.tracksInUse() = (0..4).filter { isInUse(trackId(it)) }

    @Test
    fun `only the current track is in use when it is paused`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 2)
            player.engine.isPlaying = false

            // Act
            val inUse = player.files().tracksInUse()

            // Assert
            assertThat(inUse).containsExactly(2)
        }

    @Test
    fun `the next track is in use too when a skip is preparing it`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)

            // Act
            player.skips.skip(NEXT)
            val inUse = player.files().tracksInUse()
            advanceUntilIdle()

            // Assert
            assertThat(inUse).contains(1)
        }

    @Test
    fun `no track is in use when there is no queue`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            player.engine.clear()

            // Act
            val inUse = player.files().tracksInUse()

            // Assert
            assertThat(inUse).isEmpty()
        }

    @Test
    fun `forgets what was read ahead when the track is not the current one`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1)

            // Act
            player.files().dropReadAhead(trackId(2), "uri")
            player.files().dropReadAhead(trackId(1), "uri")

            // Assert
            assertThat(player.engine.reloaded).containsExactly(2)
        }
}
