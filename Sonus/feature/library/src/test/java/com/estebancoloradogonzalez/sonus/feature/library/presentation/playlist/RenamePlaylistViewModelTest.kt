package com.estebancoloradogonzalez.sonus.feature.library.presentation.playlist

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlaylistCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RenamePlaylistUseCase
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
class RenamePlaylistViewModelTest {
    private val renamePlaylist = mockk<RenamePlaylistUseCase>()
    private val running = PlaylistViewBuilder().withId(1).withName("Para correr").build()
    private val trips = PlaylistViewBuilder().withId(2).withName("Viajes").build()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { renamePlaylist(any()) } returns OperationResult.Success(Unit)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The dialog of [running] open, with [name] written. */
    private fun writing(name: String) =
        RenamePlaylistViewModel(renamePlaylist).apply {
            onCommand(RenamePlaylistCommand.Open(running))
            onCommand(RenamePlaylistCommand.ChangeName(name))
        }

    /** Renaming a playlist lasts until the result is completed. */
    private fun slowSaving(): CompletableDeferred<OperationResult<Unit>> {
        val result = CompletableDeferred<OperationResult<Unit>>()
        coEvery { renamePlaylist(any()) } coAnswers { result.await() }
        return result
    }

    @Test
    fun `starts from the current name and cannot save when it opens`() {
        // Arrange (QA-02)
        val vm = RenamePlaylistViewModel(renamePlaylist)

        // Act
        vm.onCommand(RenamePlaylistCommand.Open(running))

        // Assert
        assertThat(vm.uiState.value).isEqualTo(RenamePlaylistUiState(playlist = running, name = "Para correr"))
        assertThat(vm.uiState.value.canRename).isFalse()
    }

    @Test
    fun `closes the dialog and tells the playlist with its new name when it is renamed`() =
        runTest {
            // Arrange (QA-01)
            val vm = writing(" Gimnasio ")

            vm.events.test {
                // Act
                vm.onCommand(RenamePlaylistCommand.Rename)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistRenamed(running.copy(name = "Gimnasio")))
                assertThat(vm.uiState.value).isEqualTo(RenamePlaylistUiState())
                coVerify(exactly = 1) { renamePlaylist(PlaylistCommand.Rename(running.id, " Gimnasio ")) }
            }
        }

    @Test
    fun `renames nothing and stays open when the name is blank or the current one`() {
        // Arrange (QA-04, QA-05)
        val invalid = listOf("", "   ", "Para correr", "  Para correr  ").map(::writing)

        // Act
        invalid.forEach { it.onCommand(RenamePlaylistCommand.Rename) }

        // Assert
        assertThat(invalid.map { it.uiState.value.canRename }.distinct()).containsExactly(false)
        assertThat(invalid.map { it.uiState.value.isOpen }.distinct()).containsExactly(true)
        coVerify(exactly = 0) { renamePlaylist(any()) }
    }

    @Test
    fun `can rename only while the name is another when it is edited`() {
        // Arrange (QA-05)
        val vm = writing("Para correr 2")

        // Act
        val withOther = vm.uiState.value.canRename
        vm.onCommand(RenamePlaylistCommand.ChangeName("Para correr"))
        val withCurrent = vm.uiState.value.canRename

        // Assert
        assertThat(listOf(withOther, withCurrent)).containsExactly(true, false).inOrder()
    }

    @Test
    fun `can rename when only the case, an accent or a space in the middle changes`() {
        // Arrange (QA-12)
        val names = listOf("para correr", "Pára correr", "Para  correr")

        // Act
        val states = names.map { writing(it).uiState.value }

        // Assert
        assertThat(states.map { it.canRename }.distinct()).containsExactly(true)
    }

    @Test
    fun `keeps the first 100 characters when a letter is added to a full name`() {
        // Arrange (QA-07)
        val full = running.copy(name = "a".repeat(100))
        val vm = RenamePlaylistViewModel(renamePlaylist)
        vm.onCommand(RenamePlaylistCommand.Open(full))

        // Act
        vm.onCommand(RenamePlaylistCommand.ChangeName(full.name + "z"))
        val addedAtTheEnd = vm.uiState.value
        vm.onCommand(RenamePlaylistCommand.ChangeName("z" + full.name))
        val addedAtTheStart = vm.uiState.value

        // Assert
        assertThat(listOf(addedAtTheEnd, addedAtTheStart).map { it.name to it.canRename })
            .containsExactly(full.name to false, "z" + "a".repeat(99) to true)
            .inOrder()
    }

    @Test
    fun `opens with the name of each playlist when another was cancelled before`() {
        // Arrange (QA-08)
        val vm = writing("Prueba")

        // Act
        vm.onCommand(RenamePlaylistCommand.Cancel)
        val cancelled = vm.uiState.value
        val reopened =
            listOf(running, trips).map {
                vm.onCommand(RenamePlaylistCommand.Open(it))
                vm.uiState.value.name
            }

        // Assert
        assertThat(cancelled.isOpen).isFalse()
        assertThat(reopened).containsExactly("Para correr", "Viajes").inOrder()
        coVerify(exactly = 0) { renamePlaylist(any()) }
    }

    @Test
    fun `stays open with the name and the message when saving fails`() {
        // Arrange (QA-09)
        coEvery { renamePlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Gimnasio")

        // Act
        vm.onCommand(RenamePlaylistCommand.Rename)

        // Assert
        assertThat(vm.uiState.value)
            .isEqualTo(RenamePlaylistUiState(playlist = running, name = "Gimnasio", hasFailed = true))
    }

    @Test
    fun `keeps the message until the name is another when it is edited`() {
        // Arrange (QA-09)
        coEvery { renamePlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Gimnasio")
        vm.onCommand(RenamePlaylistCommand.Rename)

        // Act
        vm.onCommand(RenamePlaylistCommand.ChangeName("Gimnasio"))
        val withSameName = vm.uiState.value.hasFailed
        vm.onCommand(RenamePlaylistCommand.ChangeName("Gimnasio 2"))
        val withOtherName = vm.uiState.value.hasFailed

        // Assert
        assertThat(listOf(withSameName, withOtherName)).containsExactly(true, false).inOrder()
    }

    @Test
    fun `removes the message while it is saved again when it failed before`() {
        // Arrange (QA-09)
        coEvery { renamePlaylist(any()) } returns OperationResult.Failure(DomainError.StorageIo)
        val vm = writing("Gimnasio")
        vm.onCommand(RenamePlaylistCommand.Rename)
        val result = slowSaving()

        // Act
        vm.onCommand(RenamePlaylistCommand.Rename)
        val whileSaving = vm.uiState.value.hasFailed
        result.complete(OperationResult.Failure(DomainError.StorageIo))
        val afterFailing = vm.uiState.value.hasFailed

        // Assert
        assertThat(listOf(whileSaving, afterFailing)).containsExactly(false, true).inOrder()
    }

    @Test
    fun `renames once and tells it once when it is asked for many times in a row`() =
        runTest {
            // Arrange (QA-13, QA-16)
            val result = slowSaving()
            val vm = writing("Gimnasio")

            vm.events.test {
                // Act
                repeat(5) { vm.onCommand(RenamePlaylistCommand.Rename) }
                result.complete(OperationResult.Success(Unit))
                vm.onCommand(RenamePlaylistCommand.Rename)
                val event = awaitItem()

                // Assert
                assertThat(event).isEqualTo(LibraryUiEvent.PlaylistRenamed(running.copy(name = "Gimnasio")))
                expectNoEvents()
                coVerify(exactly = 1) { renamePlaylist(any()) }
            }
        }

    @Test
    fun `ignores every order when it is saving`() {
        // Arrange (QA-13)
        slowSaving()
        val vm = writing("Gimnasio")
        vm.onCommand(RenamePlaylistCommand.Rename)
        val saving = vm.uiState.value

        // Act
        vm.onCommand(RenamePlaylistCommand.ChangeName("Otra"))
        vm.onCommand(RenamePlaylistCommand.Cancel)
        vm.onCommand(RenamePlaylistCommand.Open(trips))

        // Assert
        assertThat(saving.isSaving).isTrue()
        assertThat(vm.uiState.value).isEqualTo(saving)
    }
}
