package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistId
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.CreatePlaylistUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.PlaylistViewBuilder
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
class CreatePlaylistViewModelTest {
    private val createPlaylist = mockk<CreatePlaylistUseCase>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { createPlaylist(any()) } returns OperationResult.Success(7)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The dialog open, with [name] written, to create a playlist empty or with [firstTrackId]. */
    private fun writing(
        name: String,
        firstTrackId: TrackId? = null,
    ) = CreatePlaylistViewModel(createPlaylist).apply {
        onCommand(CreatePlaylistCommand.Open(firstTrackId))
        onCommand(CreatePlaylistCommand.ChangeName(name))
    }

    /** Creating a playlist lasts until the result is completed. */
    private fun slowSaving(): CompletableDeferred<OperationResult<PlaylistId>> {
        val result = CompletableDeferred<OperationResult<PlaylistId>>()
        coEvery { createPlaylist(any()) } coAnswers { result.await() }
        return result
    }

    @Test
    fun `closes the dialog and tells the new playlist when it is created`() =
        runTest {
            // Arrange (QA-01)
            val vm = writing(" Para correr ")
            val created = PlaylistViewBuilder().withId(7).withName("Para correr").build()

            vm.events.test {
                // Act
                vm.onCommand(CreatePlaylistCommand.Create)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistCreated(created))
                assertThat(vm.uiState.value).isEqualTo(CreatePlaylistUiState())
                coVerify(exactly = 1) { createPlaylist(PlaylistCommand.Create(" Para correr ")) }
            }
        }

    @Test
    fun `creates nothing and stays open when the name is blank`() {
        // Arrange (QA-04)
        val blanks = listOf("", "   ").map { writing(it) }

        // Act
        blanks.forEach { it.onCommand(CreatePlaylistCommand.Create) }

        // Assert
        assertThat(blanks.map { it.uiState.value.canCreate }).containsExactly(false, false)
        assertThat(blanks.map { it.uiState.value.isOpen }).containsExactly(true, true)
        coVerify(exactly = 0) { createPlaylist(any()) }
    }

    @Test
    fun `can create only while there is a name when it is written and erased`() {
        // Arrange (QA-04)
        val vm = writing("A")

        // Act
        val withName = vm.uiState.value.canCreate
        vm.onCommand(CreatePlaylistCommand.ChangeName(""))
        val erased = vm.uiState.value.canCreate

        // Assert
        assertThat(listOf(withName, erased)).containsExactly(true, false).inOrder()
    }

    @Test
    fun `keeps the first 100 characters when a longer text is pasted`() {
        // Arrange (QA-06)
        val text = "a".repeat(101)

        // Act
        val vm = writing(text)

        // Assert
        assertThat(vm.uiState.value.name).isEqualTo("a".repeat(100))
    }

    @Test
    fun `opens with an empty name when it was cancelled before`() {
        // Arrange (QA-07)
        val vm = writing("Prueba")

        // Act
        vm.onCommand(CreatePlaylistCommand.Cancel)
        val cancelled = vm.uiState.value
        vm.onCommand(CreatePlaylistCommand.Open())

        // Assert
        assertThat(cancelled.isOpen).isFalse()
        assertThat(vm.uiState.value).isEqualTo(CreatePlaylistUiState(isOpen = true))
        coVerify(exactly = 0) { createPlaylist(any()) }
    }

    @Test
    fun `stays open with the name and the message when saving fails`() {
        // Arrange (QA-09)
        coEvery { createPlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Para correr")

        // Act
        vm.onCommand(CreatePlaylistCommand.Create)

        // Assert
        assertThat(vm.uiState.value)
            .isEqualTo(CreatePlaylistUiState(isOpen = true, name = "Para correr", hasFailed = true))
    }

    @Test
    fun `keeps the message until the name is another when it is edited`() {
        // Arrange (QA-09)
        coEvery { createPlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Para correr")
        vm.onCommand(CreatePlaylistCommand.Create)

        // Act
        vm.onCommand(CreatePlaylistCommand.ChangeName("Para correr"))
        val withSameName = vm.uiState.value.hasFailed
        vm.onCommand(CreatePlaylistCommand.ChangeName("Para correr 2"))
        val withOtherName = vm.uiState.value.hasFailed

        // Assert
        assertThat(listOf(withSameName, withOtherName)).containsExactly(true, false).inOrder()
    }

    @Test
    fun `removes the message when it is created again`() {
        // Arrange (QA-09)
        coEvery { createPlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Para correr")
        vm.onCommand(CreatePlaylistCommand.Create)
        val result = slowSaving()

        // Act
        vm.onCommand(CreatePlaylistCommand.Create)
        val whileSaving = vm.uiState.value.hasFailed
        result.complete(OperationResult.Failure(DomainError.StorageIo))
        val afterFailing = vm.uiState.value.hasFailed

        // Assert
        assertThat(listOf(whileSaving, afterFailing)).containsExactly(false, true).inOrder()
    }

    @Test
    fun `creates one playlist when it is asked for many times in a row`() {
        // Arrange (QA-14)
        val result = slowSaving()
        val vm = writing("Para correr")

        // Act
        repeat(5) { vm.onCommand(CreatePlaylistCommand.Create) }
        result.complete(OperationResult.Success(7))
        vm.onCommand(CreatePlaylistCommand.Create)

        // Assert
        coVerify(exactly = 1) { createPlaylist(any()) }
    }

    @Test
    fun `ignores every order when it is saving`() {
        // Arrange (QA-14)
        slowSaving()
        val vm = writing("Para correr")
        vm.onCommand(CreatePlaylistCommand.Create)
        val saving = vm.uiState.value

        // Act
        vm.onCommand(CreatePlaylistCommand.ChangeName("Otra"))
        vm.onCommand(CreatePlaylistCommand.Cancel)

        // Assert
        assertThat(saving.isSaving).isTrue()
        assertThat(vm.uiState.value).isEqualTo(saving)
    }

    @Test
    fun `tells only that the track was added when the playlist is created with it`() =
        runTest {
            // Arrange (US-034 QA-03)
            val vm = writing("  Viajes  ", firstTrackId = 40)

            vm.events.test {
                // Act
                vm.onCommand(CreatePlaylistCommand.Create)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.TrackAddedToPlaylist("Viajes"))
                assertThat(vm.uiState.value).isEqualTo(CreatePlaylistUiState())
                coVerify(exactly = 1) { createPlaylist(PlaylistCommand.Create("  Viajes  ", firstTrackId = 40)) }
            }
        }

    @Test
    fun `closes and tells that the track is gone when it left the library meanwhile`() =
        runTest {
            // Arrange (US-034 QA-08)
            coEvery { createPlaylist(any()) } returns OperationResult.Failure(DomainError.EntityNotFound("track", 40))
            val vm = writing("Viajes", firstTrackId = 40)

            vm.events.test {
                // Act
                vm.onCommand(CreatePlaylistCommand.Create)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.TrackMissing)
                assertThat(vm.uiState.value.isOpen).isFalse()
            }
        }

    @Test
    fun `keeps the track and the name when creating the playlist fails`() {
        // Arrange (US-034 QA-07)
        coEvery { createPlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Viajes", firstTrackId = 40)

        // Act
        vm.onCommand(CreatePlaylistCommand.Create)

        // Assert
        assertThat(vm.uiState.value)
            .isEqualTo(CreatePlaylistUiState(isOpen = true, name = "Viajes", hasFailed = true, firstTrackId = 40))
    }

    @Test
    fun `forgets the track when it is cancelled and opened again without one`() {
        // Arrange (US-034 QA-05)
        val vm = writing("Prueba", firstTrackId = 40)

        // Act
        vm.onCommand(CreatePlaylistCommand.Cancel)
        vm.onCommand(CreatePlaylistCommand.Open())

        // Assert
        assertThat(vm.uiState.value).isEqualTo(CreatePlaylistUiState(isOpen = true))
    }
}
