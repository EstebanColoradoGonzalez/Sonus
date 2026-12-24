package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RemoveTrackFromPlaylistUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryNode
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemoveFromPlaylistViewModelTest {
    private val removeTrack = mockk<RemoveTrackFromPlaylistUseCase>()
    private val playlist = LibraryNode.PlaylistTracks(50, "Para correr")
    private val removed = LibraryUiEvent.TrackRemovedFromPlaylist("Para correr")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { removeTrack(any()) } returns OperationResult.Success(true)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `tells each track that is removed when several are in a row`() =
        runTest {
            // Arrange (QA-01, QA-13)
            val vm = RemoveFromPlaylistViewModel(removeTrack)

            vm.events.test {
                // Act
                listOf(40L, 41L, 42L).forEach { vm.onRemove(it, playlist) }
                val events = List(3) { awaitItem() }

                // Assert
                assertThat(events.distinct()).containsExactly(removed)
                listOf(40L, 41L, 42L).forEach {
                    coVerify(exactly = 1) { removeTrack(PlaylistCommand.RemoveTrack(50, it)) }
                }
            }
        }

    @Test
    fun `tells it once when the same track is removed twice`() =
        runTest {
            // Arrange (QA-11)
            coEvery { removeTrack(any()) } returnsMany
                listOf(OperationResult.Success(true), OperationResult.Success(false))
            val vm = RemoveFromPlaylistViewModel(removeTrack)

            vm.events.test {
                // Act
                repeat(2) { vm.onRemove(40, playlist) }
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(removed)
                expectNoEvents()
            }
        }

    @Test
    fun `tells the failure and then the success when it is tried again`() =
        runTest {
            // Arrange (QA-08)
            coEvery { removeTrack(any()) } returnsMany
                listOf(OperationResult.Failure(DomainError.StorageIo), OperationResult.Success(true))
            val vm = RemoveFromPlaylistViewModel(removeTrack)

            vm.events.test {
                // Act
                repeat(2) { vm.onRemove(40, playlist) }
                val events = List(2) { awaitItem() }

                // Assert
                assertThat(events).containsExactly(LibraryUiEvent.TrackNotRemoved, removed).inOrder()
            }
        }

    @Test
    fun `keeps the notice for later when the library is left before it is saved`() =
        runTest {
            // Arrange (QA-14)
            val saved = CompletableDeferred<OperationResult<Boolean>>()
            coEvery { removeTrack(any()) } coAnswers { saved.await() }
            val vm = RemoveFromPlaylistViewModel(removeTrack)
            vm.events.test { vm.onRemove(40, playlist) }

            // Act
            saved.complete(OperationResult.Success(true))

            // Assert
            vm.events.test {
                assertThat(awaitItem()).isEqualTo(removed)
                expectNoEvents()
            }
            coVerify(exactly = 1) { removeTrack(any()) }
        }
}
