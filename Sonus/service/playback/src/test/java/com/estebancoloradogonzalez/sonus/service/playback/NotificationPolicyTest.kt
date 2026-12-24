package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipDirection.NEXT
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationPolicyTest {
    private val queue = FakeActivePlaybackDao(List(3) { MUSIC })

    private fun PlayerUnderTest.allowsUpdate(): Boolean =
        NotificationPolicy(skips).allowsUpdate(isEngineIdle = engine.isIdle)

    @Test
    fun `allows updates when a track sounds`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)

            // Act
            val allows = player.allowsUpdate()

            // Assert
            assertThat(allows).isTrue()
        }

    @Test
    fun `holds updates when no track of the queue is ready yet`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)

            // Act
            player.loadAnotherQueue(damaged = emptySet())
            val whilePreparing = player.allowsUpdate()
            advanceUntilIdle()
            val onceReady = player.allowsUpdate()

            // Assert
            assertThat(whilePreparing).isFalse()
            assertThat(onceReady).isTrue()
        }

    @Test
    fun `shows nothing when the system rejects the first track of a new session`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            player.stops.stop()
            player.loadAnotherQueue(damaged = emptySet())
            player.engine.isPlaying = false

            // Act
            advanceUntilIdle()
            val onceRejected = player.allowsUpdate()
            player.resume()
            val onceSounding = player.allowsUpdate()

            // Assert
            assertThat(onceRejected).isFalse()
            assertThat(onceSounding).isTrue()
        }

    @Test
    fun `shows nothing until it is played when the output is lost before the first track is ready`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            player.stops.stop()
            player.loadAnotherQueue(damaged = emptySet())
            player.skips.onPlayRequestChanged(isRequested = true)

            // Act
            player.unplug()
            advanceUntilIdle()
            val onceReady = player.allowsUpdate()
            player.resume()
            val onceSounding = player.allowsUpdate()

            // Assert
            assertThat(onceReady).isFalse()
            assertThat(onceSounding).isTrue()
        }

    @Test
    fun `keeps the notification when the output is lost while a track sounds`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)

            // Act
            player.unplug()

            // Assert
            assertThat(player.allowsUpdate()).isTrue()
        }

    @Test
    fun `withdraws the notification when no track of the queue could be played`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)

            // Act
            player.loadAnotherQueue(damaged = setOf(0, 1, 2))
            advanceUntilIdle()

            // Assert
            assertThat(player.engine.isIdle).isTrue()
            assertThat(player.allowsUpdate()).isTrue()
        }

    @Test
    fun `keeps the notification when the engine is idle between two tracks being checked`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 0)
            player.skips.skip(NEXT)
            runCurrent()

            // Act
            val allows = NotificationPolicy(player.skips).allowsUpdate(isEngineIdle = true)

            // Assert
            assertThat(allows).isFalse()
        }

    @Test
    fun `keeps the notification when the queue ends after a track sounded`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 2)

            // Act
            player.finishTrack()
            advanceUntilIdle()

            // Assert
            assertThat(player.engine.isIdle).isFalse()
            assertThat(player.allowsUpdate()).isTrue()
        }

    @Test
    fun `shows nothing when a stopped session is being resumed`() =
        runTest {
            // Arrange
            val player = playerUnderTest(queue, index = 1)
            player.stops.stop()
            runCurrent()

            // Act
            player.stops.resume()
            val whileChecking = NotificationPolicy(player.skips).allowsUpdate(isEngineIdle = false)
            advanceUntilIdle()
            val onceSounding = player.allowsUpdate()

            // Assert
            assertThat(whileChecking).isFalse()
            assertThat(onceSounding).isTrue()
        }
}
