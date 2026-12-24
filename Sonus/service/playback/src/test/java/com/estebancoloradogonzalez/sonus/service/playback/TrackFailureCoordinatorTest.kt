package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class TrackFailureCoordinatorTest {
    private val queue = FakeActivePlaybackDao(List(3) { MUSIC })
    private val availability = FakeTrackAvailabilityRepository(queue)
    private var notices: List<SkipNotice> = emptyList()

    private suspend fun TestScope.failures(): TrackFailureCoordinator {
        val loadedQueue = LoadedQueue(queue)
        loadedQueue.onLoaded(loadedQueue.persisted())
        return TrackFailureCoordinator(loadedQueue, availability, this) { notices += it }
    }

    @Test
    fun `tells the catalog whether the file was read when a track fails`() =
        runTest {
            // Arrange
            val failures = failures()

            // Act
            failures.onFailed(index = 0, isDamaged = true)
            failures.onFailed(index = 1, isDamaged = false)
            advanceUntilIdle()

            // Assert
            assertThat(availability.registered).containsExactly(trackId(0) to true, trackId(1) to false).inOrder()
        }

    @Test
    fun `tells nothing when no track failed`() =
        runTest {
            // Arrange
            val failures = failures()

            // Act
            failures.onTrackPlayable()
            failures.onQueueEnded(hasPlayed = false)
            advanceUntilIdle()

            // Assert
            assertThat(notices).isEmpty()
        }

    @Test
    fun `tells nothing when the track that failed already left the library`() =
        runTest {
            // Arrange
            val failures = failures()
            queue.purgedTracks = setOf(trackId(1))

            // Act
            failures.onFailed(index = 1, isDamaged = false)
            failures.onTrackPlayable()
            advanceUntilIdle()

            // Assert
            assertThat(notices).isEmpty()
            assertThat(availability.registered).isEmpty()
        }

    @Test
    fun `tells how many failed when a track of the queue had already sounded`() =
        runTest {
            // Arrange
            val failures = failures()

            // Act
            repeat(3) { failures.onFailed(index = it, isDamaged = true) }
            failures.onQueueEnded(hasPlayed = true)
            advanceUntilIdle()

            // Assert
            assertThat(notices).containsExactly(SkipNotice.SeveralTracks(3))
        }
}
