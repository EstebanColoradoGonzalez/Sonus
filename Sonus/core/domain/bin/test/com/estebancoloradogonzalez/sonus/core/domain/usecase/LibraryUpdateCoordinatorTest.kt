package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeCatalogRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeLibraryChangeSource
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeMetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSettingsRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSourceFolderRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.WaitingFiles
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryUpdateCoordinatorTest {
    private val catalog = FakeCatalogRepository()
    private val changes = FakeLibraryChangeSource()
    private val playback = FakePlaybackController()
    private val lock = LibraryWriteLock()
    private var keepCount = 0

    private fun TestScope.coordinator(
        settings: FakeSettingsRepository = FakeSettingsRepository(initialCompleted = true),
    ) = LibraryUpdateCoordinator(
        sourceFolderRepository = FakeSourceFolderRepository(),
        catalogRepository = catalog,
        metadataEditor = FakeMetadataEditor(),
        libraryWriteLock = lock,
        settingsRepository = settings,
        changeSource = changes,
        updateKeeper = { keepCount++ },
        playbackController = playback,
        dispatcherProvider = TestDispatcherProvider(StandardTestDispatcher(testScheduler)),
    ).also { runCurrent() }

    /** On screen, and with the update that opening the app asks for already over. */
    private fun TestScope.openedCoordinator(): LibraryUpdateCoordinator {
        val coordinator = coordinator()
        coordinator.onVisibilityChanged(isVisible = true)
        advanceTimeBy(SETTLED_MS)
        return coordinator
    }

    private fun play() {
        playback.nowPlaying.value = NowPlayingState.IDLE.copy(status = PlaybackStatus.PLAYING)
    }

    @Test
    fun `updates the library when the app is shown`() =
        runTest {
            // Arrange (Scenario 2)
            val coordinator = coordinator()

            // Act
            coordinator.onVisibilityChanged(isVisible = true)
            runCurrent()

            // Assert
            assertThat(catalog.updates).hasSize(1)
        }

    @Test
    fun `updates again when the app comes back even if the device told nothing`() =
        runTest {
            // Arrange (RN-15)
            val coordinator = openedCoordinator()
            coordinator.onVisibilityChanged(isVisible = false)

            // Act
            coordinator.onVisibilityChanged(isVisible = true)
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(catalog.updates).hasSize(2)
        }

    @Test
    fun `updates when something changes with the app on screen`() =
        runTest {
            // Arrange (Scenario 1)
            openedCoordinator()

            // Act
            changes.tell()
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(catalog.updates).hasSize(2)
        }

    @Test
    fun `updates when something changes with the app hidden but sounding`() =
        runTest {
            // Arrange (RN-01)
            coordinator()
            play()
            runCurrent()

            // Act
            changes.tell()
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(catalog.updates).hasSize(1)
        }

    @Test
    fun `stops listening when the app is hidden and silent`() =
        runTest {
            // Arrange (RN-01)
            val coordinator = openedCoordinator()

            // Act
            coordinator.onVisibilityChanged(isVisible = false)
            runCurrent()

            // Assert
            assertThat(changes.isObserved).isFalse()
        }

    @Test
    fun `reads no folder when nothing changes`() =
        runTest {
            // Arrange (RN-14)
            openedCoordinator()
            play()

            // Act
            advanceTimeBy(HALF_AN_HOUR_MS)

            // Assert
            assertThat(catalog.updates).hasSize(1)
            assertThat(catalog.waitingCheckCount).isEqualTo(1)
        }

    @Test
    fun `keeps bringing files in when a long copy goes on`() =
        runTest {
            // Arrange (Scenario 6): 500 files, one every 600 ms
            openedCoordinator()
            val gaps = mutableListOf<Long>()
            var lastUpdateMs = testScheduler.currentTime
            catalog.onUpdate = {
                gaps += testScheduler.currentTime - lastUpdateMs
                lastUpdateMs = testScheduler.currentTime
                OperationResult.Success(emptySet())
            }

            // Act
            repeat(500) {
                changes.tell()
                advanceTimeBy(600)
            }
            val endMs = testScheduler.currentTime
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(gaps.max()).isLessThan(10_000L)
            assertThat(lastUpdateMs - endMs).isAtLeast(0L)
        }

    @Test
    fun `updates again when something changes during an update`() =
        runTest {
            // Arrange (RN-04)
            openedCoordinator()
            val reading = CompletableDeferred<Unit>()
            catalog.onUpdate = {
                reading.await()
                OperationResult.Success(emptySet())
            }
            changes.tell()
            advanceTimeBy(SETTLED_MS)

            // Act
            changes.tell()
            advanceTimeBy(SETTLED_MS)
            reading.complete(Unit)
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(catalog.updates).hasSize(3)
        }

    @Test
    fun `starts over when it gave up its turn to the Listener`() =
        runTest {
            // Arrange (Scenario 10)
            val coordinator = coordinator()
            val reading = CompletableDeferred<Unit>()
            catalog.onUpdate = {
                reading.await()
                OperationResult.Success(emptySet())
            }
            coordinator.onVisibilityChanged(isVisible = true)
            runCurrent()

            // Act
            val order = lock.ifFree { "saved" }
            reading.complete(Unit)
            runCurrent()

            // Assert
            assertThat(order).isEqualTo("saved")
            assertThat(catalog.updates).hasSize(2)
            assertThat(coordinator.state.value.isUpdating).isFalse()
        }

    @Test
    fun `ends without telling anything and tries again with the next change when it fails`() =
        runTest {
            // Arrange (Scenario 11)
            catalog.onUpdate = { OperationResult.Failure(DomainError.ScanAborted(DomainError.StorageIo)) }
            val coordinator = openedCoordinator()
            val hasEnded = !coordinator.state.value.isUpdating

            // Act
            changes.tell()
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(hasEnded).isTrue()
            assertThat(catalog.updates).hasSize(2)
        }

    @Test
    fun `is updating until the tracks are in the library when a folder is added`() =
        runTest {
            // Arrange (Scenario 5)
            val coordinator = openedCoordinator()

            // Act
            coordinator.onFolderAdded(FOLDER_ID)
            val before = coordinator.state.value
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(before.addedFolderIds).containsExactly(FOLDER_ID)
            assertThat(coordinator.state.value.isUpdating).isFalse()
            assertThat(coordinator.state.value.unreadFolderIds).isEmpty()
        }

    @Test
    fun `names the folder just added until it answers when it could not be read`() =
        runTest {
            // Arrange (Scenario 8)
            val coordinator = openedCoordinator()
            catalog.onUpdate = { OperationResult.Success(setOf(FOLDER_ID, OTHER_FOLDER_ID)) }
            coordinator.onFolderAdded(FOLDER_ID)
            advanceTimeBy(SETTLED_MS)
            val unread = coordinator.state.value.unreadFolderIds

            // Act
            catalog.onUpdate = { OperationResult.Success(emptySet()) }
            changes.tell()
            advanceTimeBy(SETTLED_MS)

            // Assert - the other one was there before, so nothing is said of it
            assertThat(unread).containsExactly(FOLDER_ID)
            assertThat(coordinator.state.value.unreadFolderIds).isEmpty()
        }

    @Test
    fun `updates by itself when a file that was being copied is complete`() =
        runTest {
            // Arrange (RN-10)
            openedCoordinator()
            catalog.waiting = WaitingFiles.WAITING
            changes.tell()
            advanceTimeBy(HALF_AN_HOUR_MS)
            val updatesWhileCopying = catalog.updates.size

            // Act
            catalog.waiting = WaitingFiles.READY
            catalog.onUpdate = {
                catalog.waiting = WaitingFiles.NONE
                OperationResult.Success(emptySet())
            }
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(updatesWhileCopying).isEqualTo(2)
            assertThat(catalog.updates).hasSize(3)
        }

    @Test
    fun `leaves a file that never ends for the next time when the app is out of use`() =
        runTest {
            // Arrange (RN-01, RN-14)
            catalog.waiting = WaitingFiles.WAITING
            val coordinator = openedCoordinator()
            coordinator.onVisibilityChanged(isVisible = false)
            advanceTimeBy(HALF_AN_HOUR_MS)
            val checks = catalog.waitingCheckCount

            // Act
            advanceTimeBy(HALF_AN_HOUR_MS)

            // Assert
            assertThat(catalog.waitingCheckCount).isEqualTo(checks)
        }

    @Test
    fun `asks to keep working only when it is hidden during an update`() =
        runTest {
            // Arrange (RN-01)
            val coordinator = openedCoordinator()
            coordinator.onVisibilityChanged(isVisible = false)
            val keptWhenIdle = keepCount
            catalog.onUpdate = { CompletableDeferred<OperationResult<Set<Long>>>().await() }
            coordinator.onVisibilityChanged(isVisible = true)
            advanceTimeBy(SETTLED_MS)

            // Act
            coordinator.onVisibilityChanged(isVisible = false)

            // Assert
            assertThat(keptWhenIdle).isEqualTo(0)
            assertThat(keepCount).isEqualTo(1)
        }

    @Test
    fun `does nothing when the first run is going on nor right after it`() =
        runTest {
            // Arrange (RN-01)
            val settings = FakeSettingsRepository(initialCompleted = false)
            val coordinator = coordinator(settings)
            coordinator.onVisibilityChanged(isVisible = true)
            coordinator.onScanEnded()
            advanceTimeBy(SETTLED_MS)

            // Act
            settings.completeOnboarding()
            coordinator.onOnboardingCompleted()
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(catalog.updates).isEmpty()
        }

    @Test
    fun `brings in what changed during the first run when it ends`() =
        runTest {
            // Arrange (RN-04)
            val settings = FakeSettingsRepository(initialCompleted = false)
            val coordinator = coordinator(settings)
            coordinator.onVisibilityChanged(isVisible = true)
            runCurrent()
            changes.tell()
            advanceTimeBy(SETTLED_MS)

            // Act
            settings.completeOnboarding()
            coordinator.onOnboardingCompleted()
            advanceTimeBy(SETTLED_MS)

            // Assert
            assertThat(catalog.updates).hasSize(1)
        }

    private companion object {
        const val FOLDER_ID = 7L
        const val OTHER_FOLDER_ID = 8L

        /** More than an update and what is waited around it take. */
        const val SETTLED_MS = 5_000L
        const val HALF_AN_HOUR_MS = 1_800_000L
    }
}
