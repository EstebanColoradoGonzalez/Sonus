package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class LoadedQueueTest {
    private val dao = FakeActivePlaybackDao(List(3) { MUSIC })
    private val loadedQueue = LoadedQueue(dao)

    @Test
    fun `keeps the engine positions when a track is purged from the catalog`() =
        runTest {
            // Arrange
            loadedQueue.onLoaded(loadedQueue.persisted())

            // Act
            dao.purged = setOf(1)

            // Assert
            assertThat(loadedQueue.items().map { it?.queueItemId })
                .containsExactly(queueItemId(0), null, queueItemId(2))
                .inOrder()
        }

    @Test
    fun `returns the persisted queue when the engine has not loaded any`() =
        runTest {
            // Act
            val items = loadedQueue.items()

            // Assert
            assertThat(items.map { it?.queueItemId })
                .containsExactly(queueItemId(0), queueItemId(1), queueItemId(2))
                .inOrder()
        }
}
