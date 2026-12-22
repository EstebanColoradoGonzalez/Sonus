package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SessionPersistenceCoordinatorTest {
    private val queue = listOf(ContentType.MUSIC, ContentType.PODCAST)
    private val repository = FakeSessionRepository()
    private val session = SessionPersistenceCoordinator(FakeActivePlaybackDao(queue), repository)

    @Test
    fun `keeps the paused position when the pause follows a track change`() =
        runTest {
            // Arrange
            session.persistTrackEntered(index = 1)

            // Act
            session.persistPause(positionMs = 45_000, currentIndex = 1)

            // Assert
            assertThat(repository.currentQueueItemId).isEqualTo(queueItemId(1))
            assertThat(repository.positionMs).isEqualTo(45_000L)
        }

    @Test
    fun `saves the listening point when the paused track is a podcast`() =
        runTest {
            // Act
            session.persistPause(positionMs = 45_000, currentIndex = 1)

            // Assert
            assertThat(repository.markers).containsExactly(trackId(1), 45_000L)
        }

    @Test
    fun `saves no listening point when the paused track is music`() =
        runTest {
            // Act
            session.persistPause(positionMs = 45_000, currentIndex = 0)

            // Assert
            assertThat(repository.markers).isEmpty()
        }

    @Test
    fun `writes nothing when the position is not in the queue`() =
        runTest {
            // Act
            session.persistTrackEntered(index = 9)

            // Assert
            assertThat(repository.writeCount).isEqualTo(0)
        }

    @Test
    fun `reports a track as unplayable only when the catalog discarded it`() =
        runTest {
            // Arrange
            val dao = FakeActivePlaybackDao(queue, unsupported = setOf(0))

            // Act
            val playability = SessionPersistenceCoordinator(dao, repository).knownPlayability()

            // Assert
            assertThat(playability).containsExactly(false, null).inOrder()
        }
}
