package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.queueItemId
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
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
    fun `forgets the position and the file of a marked track when it is recovered`() =
        runTest {
            // Arrange
            dao.mark(trackId(1), TrackAvailability.MISSING)
            loadedQueue.onLoaded(loadedQueue.persisted())
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { loadedQueue.followAvailability {} }
            val file = loadedQueue.persisted()[1].uri

            // Act
            val whileMarked = loadedQueue.unplayableIndexes to loadedQueue.isUnplayableFile(file)
            dao.mark(trackId(1), TrackAvailability.AVAILABLE)
            val onceRecovered = loadedQueue.unplayableIndexes to loadedQueue.isUnplayableFile(file)

            // Assert
            assertThat(whileMarked).isEqualTo(setOf(1) to true)
            assertThat(onceRecovered).isEqualTo(emptySet<Int>() to false)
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
