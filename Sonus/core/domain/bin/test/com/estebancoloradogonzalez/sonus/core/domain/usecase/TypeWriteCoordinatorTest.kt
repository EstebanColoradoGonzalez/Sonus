package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeMetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeTrackTypeRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackViewBuilder
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TypeWriteCoordinatorTest {
    private val types = FakeTrackTypeRepository()
    private val editor = FakeMetadataEditor()
    private val playback = FakePlaybackController()
    private val lock = LibraryWriteLock()
    private val success = OperationResult.Success(Unit)
    private var keepCount = 0

    private fun TestScope.coordinator(repository: FakeTrackTypeRepository = types) =
        TypeWriteCoordinator(
            trackTypes = repository,
            metadataEditor = editor,
            libraryWriteLock = lock,
            typeWriteKeeper = { keepCount++ },
            playbackController = playback,
            dispatcherProvider = TestDispatcherProvider(StandardTestDispatcher(testScheduler)),
        ).also { runCurrent() }

    private fun failWith(error: DomainError) {
        editor.onWritePendingType = { OperationResult.Failure(error) }
    }

    /** The current track is no longer the same one. */
    private fun changeTrackInPlayer() {
        val next = TrackViewBuilder().withId(9L).build()
        playback.nowPlaying.value = NowPlayingState.IDLE.copy(status = PlaybackStatus.PLAYING, currentTrack = next)
    }

    @Test
    fun `changes the library before the file is written when the type changes`() =
        runTest {
            // Arrange (Scenario 1)
            val coordinator = coordinator()
            val writing = CompletableDeferred<Unit>()
            editor.onWritePendingType = {
                writing.await()
                success
            }

            // Act
            val result = coordinator.change(1L, ContentType.MUSIC)
            runCurrent()

            // Assert
            assertThat(result).isEqualTo(success)
            assertThat(types.changes).containsExactly(1L to ContentType.MUSIC)
            assertThat(editor.typeWrites).containsExactly(1L)
            assertThat(coordinator.isWriting.value).isTrue()
            writing.complete(Unit)
        }

    @Test
    fun `writes the files one after another when several types change`() =
        runTest {
            // Arrange (RN-08)
            val coordinator = coordinator()
            val first = CompletableDeferred<Unit>()
            editor.onWritePendingType = {
                if (it == 1L) first.await()
                success
            }

            // Act
            listOf(1L, 2L, 3L).forEach { coordinator.change(it, ContentType.MUSIC) }
            runCurrent()
            val meanwhile = editor.typeWrites
            first.complete(Unit)
            runCurrent()

            // Assert
            assertThat(types.changes).hasSize(3)
            assertThat(meanwhile).containsExactly(1L)
            assertThat(editor.typeWrites).containsExactly(1L, 2L, 3L).inOrder()
            assertThat(coordinator.isWriting.value).isFalse()
        }

    @Test
    fun `writes a file again when its type changes while it is being written`() =
        runTest {
            // Arrange (RN-06)
            val coordinator = coordinator()
            val first = CompletableDeferred<Unit>()
            editor.onWritePendingType = {
                first.await()
                success
            }
            coordinator.change(1L, ContentType.MUSIC)
            runCurrent()

            // Act
            coordinator.change(1L, ContentType.PODCAST)
            first.complete(Unit)
            runCurrent()

            // Assert
            assertThat(editor.typeWrites).containsExactly(1L, 1L)
        }

    @Test
    fun `waits for the track to leave the player when it is the current one`() =
        runTest {
            // Arrange (Scenario 5)
            val coordinator = coordinator()
            failWith(DomainError.TrackInUse)
            coordinator.change(1L, ContentType.MUSIC)
            runCurrent()
            val whilePlaying = editor.typeWrites
            editor.onWritePendingType = { success }

            // Act
            changeTrackInPlayer()
            runCurrent()

            // Assert
            assertThat(whilePlaying).containsExactly(1L)
            assertThat(editor.typeWrites).containsExactly(1L, 1L)
        }

    @Test
    fun `is not lost when the track leaves the player while it is being found in use`() =
        runTest {
            // Arrange (Scenario 5)
            val coordinator = coordinator()
            editor.onWritePendingType = {
                changeTrackInPlayer()
                yield()
                editor.onWritePendingType = { success }
                OperationResult.Failure(DomainError.TrackInUse)
            }

            // Act
            coordinator.change(1L, ContentType.MUSIC)
            runCurrent()

            // Assert
            assertThat(editor.typeWrites).containsExactly(1L, 1L)
        }

    @Test
    fun `does not try again until the app is opened when writing fails`() =
        runTest {
            // Arrange (Scenario 6)
            val coordinator = coordinator()
            coordinator.onVisibilityChanged(isVisible = true)
            failWith(DomainError.StorageFull)
            coordinator.change(1L, ContentType.MUSIC)
            runCurrent()
            types.pending = setOf(1L)

            // Act
            changeTrackInPlayer()
            runCurrent()
            val beforeOpening = editor.typeWrites
            coordinator.onVisibilityChanged(isVisible = false)
            coordinator.onVisibilityChanged(isVisible = true)
            runCurrent()

            // Assert
            assertThat(beforeOpening).containsExactly(1L)
            assertThat(editor.typeWrites).containsExactly(1L, 1L)
        }

    @Test
    fun `changes nothing when an order of the Listener is working`() =
        runTest {
            // Arrange (RN-08)
            val coordinator = coordinator()

            // Act
            val result = lock.whenFree { coordinator.change(1L, ContentType.MUSIC) }
            runCurrent()

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.ScanInProgress))
            assertThat(types.changes).isEmpty()
            assertThat(editor.typeWrites).isEmpty()
        }

    @Test
    fun `writes nothing when the library could not change`() =
        runTest {
            // Arrange
            val failure = OperationResult.Failure(DomainError.TagWriteFailed)

            // Act
            val result = coordinator(FakeTrackTypeRepository(failure)).change(1L, ContentType.MUSIC)
            runCurrent()

            // Assert
            assertThat(result).isEqualTo(failure)
            assertThat(editor.typeWrites).isEmpty()
        }

    @Test
    fun `keeps the app working when it is hidden with a file halfway`() =
        runTest {
            // Arrange (RN-09)
            val coordinator = coordinator()
            coordinator.onVisibilityChanged(isVisible = true)
            val writing = CompletableDeferred<Unit>()
            editor.onWritePendingType = {
                writing.await()
                success
            }
            coordinator.change(1L, ContentType.MUSIC)
            runCurrent()
            val whileVisible = keepCount

            // Act
            coordinator.onVisibilityChanged(isVisible = false)

            // Assert
            assertThat(whileVisible).isEqualTo(0)
            assertThat(keepCount).isEqualTo(1)
            writing.complete(Unit)
        }

    @Test
    fun `only leaves the file for later when nothing but the type is saved`() =
        runTest {
            // Arrange (Scenario 8)
            val save = EditTrackTagsUseCase(editor, coordinator())
            val alone = MetadataCommand.EditTags(1L, emptyMap(), ContentType.MUSIC)
            val withTitle = alone.copy(tagChanges = mapOf(TagField.TITLE to "Alba 2"))

            // Act
            save(alone)
            save(withTitle)

            // Assert
            assertThat(types.changes).containsExactly(1L to ContentType.MUSIC)
            assertThat(editor.edits).containsExactly(withTitle)
        }
}
