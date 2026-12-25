package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.port.DispatcherProvider
import com.estebancoloradogonzalez.sonus.service.playback.FakeActivePlaybackDao.Companion.trackId
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.InterruptedIOException

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackFileReservationTest {
    private val queue = FakeActivePlaybackDao(List(5) { MUSIC })

    private fun TestScope.reservation(): PlaybackFileReservation {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        return PlaybackFileReservation(
            object : DispatcherProvider {
                override val io: CoroutineDispatcher = dispatcher
                override val default: CoroutineDispatcher = dispatcher
                override val main: CoroutineDispatcher = dispatcher
            },
        )
    }

    private fun PlayerUnderTest.files() = QueueFileCoordinator(engine, skips, loadedQueue)

    /** Whether the file can be opened without waiting: an interrupted thread fails instead of waiting. */
    @Suppress("SwallowedException")
    private fun PlaybackFileReservation.isOpenable(uri: String): Boolean {
        Thread.currentThread().interrupt()
        return try {
            awaitOpenable(uri)
            true
        } catch (error: InterruptedIOException) {
            false
        } finally {
            Thread.interrupted()
        }
    }

    @Test
    fun `opens nothing when the interrupted edits are not known yet`() =
        runTest {
            // Arrange
            val reservation = reservation()

            // Act
            val isOpenable = reservation.isOpenable("a")

            // Assert
            assertThat(isOpenable).isFalse()
        }

    @Test
    fun `holds only the interrupted files when they are known`() =
        runTest {
            // Arrange
            val reservation = reservation()

            // Act
            reservation.reserveInterrupted(setOf("a"))

            // Assert
            assertThat(listOf("a", "b").filter { reservation.isOpenable(it) }).containsExactly("b")
        }

    @Test
    fun `holds a file when it is reserved and frees it when it is released`() =
        runTest {
            // Arrange
            val reservation = reservation()
            reservation.reserveInterrupted(emptySet())

            // Act
            reservation.reserve(1L, "a")
            val whileReserved = reservation.isOpenable("a")
            reservation.release("a")
            val afterRelease = reservation.isOpenable("a")

            // Assert
            assertThat(listOf(whileReserved, afterRelease)).containsExactly(false, true).inOrder()
        }

    @Test
    fun `reserves nothing when it is the current track`() =
        runTest {
            // Arrange
            val reservation = reservation()
            reservation.reserveInterrupted(emptySet())
            reservation.attach(playerUnderTest(queue, index = 1).files()) {}

            // Act
            val isReserved = reservation.reserve(trackId(1), "a")

            // Assert
            assertThat(isReserved).isFalse()
            assertThat(reservation.isOpenable("a")).isTrue()
        }

    @Test
    fun `holds the file of the current track without touching it when it is to be deleted`() =
        runTest {
            // Arrange (US-038 RN-05)
            val reservation = reservation()
            val player = playerUnderTest(queue, index = 1)
            reservation.reserveInterrupted(emptySet())
            reservation.attach(player.files()) {}

            // Act
            reservation.reserveForDeletion("a")

            // Assert
            assertThat(reservation.isOpenable("a")).isFalse()
            assertThat(player.engine.isPlaying).isTrue()
            assertThat(player.engine.reloaded).isEmpty()
        }

    @Test
    fun `drops what was read ahead when it reserves`() =
        runTest {
            // Arrange
            val reservation = reservation()
            val player = playerUnderTest(queue, index = 1)
            reservation.attach(player.files()) {}

            // Act
            reservation.reserve(trackId(2), "a")

            // Assert
            assertThat(player.engine.reloaded).containsExactly(2)
        }

    @Test
    fun `tells the engine when the file is released`() =
        runTest {
            // Arrange
            var releases = 0
            val reservation = reservation()
            reservation.attach(playerUnderTest(queue, index = 1).files()) { releases++ }

            // Act
            reservation.release("a")

            // Assert
            assertThat(releases).isEqualTo(1)
        }
}
