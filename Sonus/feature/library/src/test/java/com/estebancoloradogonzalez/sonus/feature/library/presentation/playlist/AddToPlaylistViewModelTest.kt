package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.AddTracksToPlaylistUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListPlaylistsUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.PlaylistViewBuilder
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddToPlaylistViewModelTest {
    private val listPlaylists = mockk<ListPlaylistsUseCase>()
    private val addTracks = mockk<AddTracksToPlaylistUseCase>()
    private val playlist = PlaylistViewBuilder().withId(50).withName("Para correr").withTrackCount(3).build()
    private val other = PlaylistViewBuilder().withId(51).withName("Ánimo").build()
    private val stored = MutableStateFlow(listOf(other, playlist))

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { listPlaylists() } returns stored
        coEvery { addTracks(any()) } returns OperationResult.Success(1)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The dialog open for the track 40. */
    private fun opened() =
        AddToPlaylistViewModel(listPlaylists, addTracks).apply { onCommand(AddToPlaylistCommand.Open(TRACK)) }

    /** Adding a track lasts until the result is completed. */
    private fun slowSaving(): CompletableDeferred<OperationResult<Int>> {
        val result = CompletableDeferred<OperationResult<Int>>()
        coEvery { addTracks(any()) } coAnswers { result.await() }
        return result
    }

    @Test
    fun `shows the playlists as they change when it is open`() {
        // Arrange (QA-24)
        val vm = opened()
        val before = vm.uiState.value

        // Act
        stored.value = listOf(playlist)

        // Assert
        assertThat(before).isEqualTo(AddToPlaylistUiState(trackId = TRACK, playlists = listOf(other, playlist)))
        assertThat(vm.uiState.value.playlists).containsExactly(playlist)
    }

    @Test
    fun `tells an empty list from one not loaded yet when there are no playlists`() {
        // Arrange (QA-04)
        stored.value = emptyList()

        // Act
        val vm = opened()

        // Assert
        assertThat(vm.uiState.value.playlists).isEqualTo(emptyList<PlaylistView>())
        assertThat(AddToPlaylistUiState().playlists).isNull()
    }

    @Test
    fun `closes and tells whether the playlist already had the track when it is chosen`() =
        runTest {
            // Arrange (QA-01, QA-02)
            coEvery { addTracks(any()) } returnsMany listOf(OperationResult.Success(1), OperationResult.Success(0))
            val vm = opened()

            vm.events.test {
                // Act
                vm.onCommand(AddToPlaylistCommand.Add(playlist))
                val closed = vm.uiState.value
                vm.onCommand(AddToPlaylistCommand.Open(TRACK))
                vm.onCommand(AddToPlaylistCommand.Add(playlist))
                val events = listOf(awaitItem(), awaitItem())

                // Assert
                assertThat(closed).isEqualTo(AddToPlaylistUiState())
                assertThat(events)
                    .containsExactly(
                        LibraryUiEvent.TrackAddedToPlaylist("Para correr"),
                        LibraryUiEvent.TrackAlreadyInPlaylist("Para correr"),
                    ).inOrder()
                coVerify(exactly = 2) { addTracks(PlaylistCommand.AddTracks(50, listOf(TRACK))) }
            }
        }

    @Test
    fun `adds nothing and stops listing when it is closed`() {
        // Arrange (QA-05)
        val vm = opened()

        // Act
        vm.onCommand(AddToPlaylistCommand.Close)
        stored.value = listOf(playlist)
        vm.onCommand(AddToPlaylistCommand.Add(playlist))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(AddToPlaylistUiState())
        coVerify(exactly = 0) { addTracks(any()) }
    }

    @Test
    fun `stays open with the message when it cannot be saved or the playlist does not exist`() {
        // Arrange (QA-06)
        val errors = listOf(DomainError.StorageIo, DomainError.EntityNotFound("playlist", 50))
        coEvery { addTracks(any()) } returnsMany errors.map { OperationResult.Failure(it) }
        val dialogs = errors.map { opened() }

        // Act
        dialogs.forEach { it.onCommand(AddToPlaylistCommand.Add(playlist)) }

        // Assert
        val failed = AddToPlaylistUiState(TRACK, listOf(other, playlist), isSaving = false, hasFailed = true)
        assertThat(dialogs.map { it.uiState.value }).containsExactly(failed, failed)
    }

    @Test
    fun `forgets the message when a playlist is chosen again or a new one is wanted`() {
        // Arrange (QA-06)
        coEvery { addTracks(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val dialogs = List(2) { opened().apply { onCommand(AddToPlaylistCommand.Add(playlist)) } }
        slowSaving()

        // Act
        dialogs[0].onCommand(AddToPlaylistCommand.Add(playlist))
        dialogs[1].onCommand(AddToPlaylistCommand.NewPlaylist)

        // Assert
        assertThat(dialogs.map { it.uiState.value.hasFailed }).containsExactly(false, false)
        assertThat(dialogs[1].uiState.value.isOpen).isTrue()
    }

    @Test
    fun `closes and tells that the track is gone when it left the library meanwhile`() =
        runTest {
            // Arrange (QA-08)
            coEvery { addTracks(any()) } returns OperationResult.Failure(DomainError.EntityNotFound("track", TRACK))
            val vm = opened()

            vm.events.test {
                // Act
                vm.onCommand(AddToPlaylistCommand.Add(playlist))
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.TrackMissing)
                assertThat(vm.uiState.value.isOpen).isFalse()
            }
        }

    @Test
    fun `adds the track once and answers to nothing else when it is saving`() =
        runTest {
            // Arrange (QA-22, QA-25)
            val result = slowSaving()
            val vm = opened()

            vm.events.test {
                // Act
                repeat(3) { vm.onCommand(AddToPlaylistCommand.Add(playlist)) }
                vm.onCommand(AddToPlaylistCommand.Add(other))
                vm.onCommand(AddToPlaylistCommand.NewPlaylist)
                vm.onCommand(AddToPlaylistCommand.Close)
                val saving = vm.uiState.value
                result.complete(OperationResult.Success(1))
                vm.onCommand(AddToPlaylistCommand.Add(playlist))
                val event = awaitItem()

                // Assert
                assertThat(saving.isOpen && saving.isSaving).isTrue()
                assertThat(event).isEqualTo(LibraryUiEvent.TrackAddedToPlaylist("Para correr"))
                expectNoEvents()
                coVerify(exactly = 1) { addTracks(any()) }
            }
        }

    private companion object {
        const val TRACK = 40L
    }
}
