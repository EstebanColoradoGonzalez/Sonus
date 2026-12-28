package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.MetadataCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.EditTrackTagsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LoadEditableTrackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumNumberingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveTypeFileStateUseCase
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
class EditTrackViewModelTest {
    private val load = mockk<LoadEditableTrackUseCase>()
    private val edit = mockk<EditTrackTagsUseCase>()
    private val typeFileStates = MutableStateFlow(TypeFileState.UP_TO_DATE)
    private val observeTypeFileState =
        mockk<ObserveTypeFileStateUseCase>().also { useCase -> every { useCase(5L) } returns typeFileStates }
    private val observeNumbering = mockk<ObserveAlbumNumberingUseCase>()
    private val artwork = noArtworkUseCases()
    private val track =
        EditableTrack(
            trackId = 5L,
            tags = mapOf(TagField.TITLE to "Old", TagField.ARTIST to "Artist"),
            contentType = ContentType.MUSIC,
            areTagsEditable = true,
        )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { load(5L) } returns OperationResult.Success(track)
        coEvery { edit(any()) } returns OperationResult.Success(Unit)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() =
        EditTrackViewModel(
            SavedStateHandle(mapOf(EditTrackViewModel.ARG_TRACK_ID to 5L)),
            load,
            edit,
            observeNumbering,
            artwork,
            observeTypeFileState,
        )

    private fun EditTrackViewModel.type(
        field: TagField,
        text: String,
    ) = onCommand(EditTrackCommand.ChangeTag(field, text))

    @Test
    fun `can only save when something changes`() {
        // Arrange
        val viewModel = viewModel()

        // Act
        val before = viewModel.uiState.value.canSave
        viewModel.type(TagField.TITLE, "New")
        val changed = viewModel.uiState.value.canSave
        viewModel.type(TagField.TITLE, " Old ")
        val restored = viewModel.uiState.value.canSave

        // Assert
        assertThat(listOf(before, changed, restored)).containsExactly(false, true, false).inOrder()
    }

    @Test
    fun `cannot save when a number is out of its limits`() {
        // Arrange
        val viewModel = viewModel()

        // Act
        viewModel.type(TagField.TRACK_NUMBER, "1000")

        // Assert
        assertThat(viewModel.uiState.value.invalidFields).containsExactly(TagField.TRACK_NUMBER)
        assertThat(viewModel.uiState.value.canSave).isFalse()
    }

    @Test
    fun `can save when a number out of its limits was already in the file`() {
        // Arrange
        coEvery { load(5L) } returns OperationResult.Success(track.copy(tags = mapOf(TagField.YEAR to "10000")))
        val viewModel = viewModel()

        // Act
        viewModel.type(TagField.TITLE, "New")

        // Assert
        assertThat(viewModel.uiState.value.invalidFields).isEmpty()
        assertThat(viewModel.uiState.value.canSave).isTrue()
    }

    @Test
    fun `saves only what changed and closes when saving is requested`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.type(TagField.TITLE, "New")
            viewModel.type(TagField.ARTIST, "")
            viewModel.onCommand(EditTrackCommand.ChangeType(ContentType.PODCAST))

            // Act
            viewModel.onCommand(EditTrackCommand.Save)

            // Assert
            val changes = mapOf(TagField.TITLE to "New", TagField.ARTIST to null)
            coVerify { edit(MetadataCommand.EditTags(5L, changes, ContentType.PODCAST)) }
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.Saved) }
        }

    @Test
    fun `answers nothing when it is saving`() =
        runTest {
            // Arrange
            val saving = CompletableDeferred<OperationResult<Unit>>()
            coEvery { edit(any()) } coAnswers { saving.await() }
            val viewModel = viewModel()
            viewModel.type(TagField.TITLE, "New")

            // Act
            viewModel.onCommand(EditTrackCommand.Save)
            viewModel.onCommand(EditTrackCommand.Save)
            viewModel.type(TagField.TITLE, "Other")
            viewModel.onCommand(EditTrackCommand.Leave)

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.isSaving).isTrue()
            assertThat(state.textOf(TagField.TITLE)).isEqualTo("New")
            assertThat(state.isAskingToDiscard).isFalse()
            coVerify(exactly = 1) { edit(any()) }
        }

    @Test
    fun `keeps what was written when saving fails`() {
        // Arrange
        coEvery { edit(any()) } returns OperationResult.Failure(DomainError.TrackInUse)
        val viewModel = viewModel()
        viewModel.type(TagField.TITLE, "New")

        // Act
        viewModel.onCommand(EditTrackCommand.Save)

        // Assert
        val state = viewModel.uiState.value
        assertThat(state.error).isEqualTo(DomainError.TrackInUse)
        assertThat(state.textOf(TagField.TITLE)).isEqualTo("New")
        assertThat(state.canSave).isTrue()
    }

    @Test
    fun `forgets the error when a field changes`() {
        // Arrange
        coEvery { edit(any()) } returns OperationResult.Failure(DomainError.TrackInUse)
        val viewModel = viewModel()
        viewModel.type(TagField.TITLE, "New")
        viewModel.onCommand(EditTrackCommand.Save)

        // Act
        viewModel.type(TagField.TITLE, "Newer")

        // Assert
        assertThat(viewModel.uiState.value.error).isNull()
    }

    @Test
    fun `closes when the track is gone before opening`() =
        runTest {
            // Arrange
            coEvery { load(5L) } returns OperationResult.Failure(DomainError.EntityNotFound("track", 5L))

            // Act
            val viewModel = viewModel()

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.TrackMissing) }
        }

    @Test
    fun `closes when the file is gone on saving`() =
        runTest {
            // Arrange
            coEvery { edit(any()) } returns OperationResult.Failure(DomainError.FileUnavailable)
            val viewModel = viewModel()
            viewModel.type(TagField.TITLE, "New")

            // Act
            viewModel.onCommand(EditTrackCommand.Save)

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.TrackMissing) }
        }

    @Test
    fun `asks before leaving only when there are changes`() =
        runTest {
            // Arrange
            val unchanged = viewModel()
            val changed = viewModel()
            changed.type(TagField.TITLE, "New")

            // Act
            unchanged.onCommand(EditTrackCommand.Leave)
            changed.onCommand(EditTrackCommand.Leave)
            val asking = changed.uiState.value.isAskingToDiscard
            changed.onCommand(EditTrackCommand.KeepEditing)

            // Assert
            assertThat(asking).isTrue()
            assertThat(changed.uiState.value.isAskingToDiscard).isFalse()
            assertThat(changed.uiState.value.textOf(TagField.TITLE)).isEqualTo("New")
            unchanged.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.Close) }
            changed.events.test { expectNoEvents() }
        }

    @Test
    fun `closes without saving when the changes are discarded`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.type(TagField.TITLE, "New")
            viewModel.onCommand(EditTrackCommand.Leave)

            // Act
            viewModel.onCommand(EditTrackCommand.Discard)

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.Close) }
            coVerify(exactly = 0) { edit(any()) }
        }

    @Test
    fun `stops telling that the type is not in the file when it is written with the form open`() {
        // Arrange (US-046 Scenario 7)
        typeFileStates.value = TypeFileState.PENDING
        val viewModel = viewModel()
        val before = viewModel.uiState.value.typeFileState

        // Act
        typeFileStates.value = TypeFileState.UP_TO_DATE

        // Assert
        assertThat(before).isEqualTo(TypeFileState.PENDING)
        assertThat(viewModel.uiState.value.typeFileState).isEqualTo(TypeFileState.UP_TO_DATE)
    }
}
