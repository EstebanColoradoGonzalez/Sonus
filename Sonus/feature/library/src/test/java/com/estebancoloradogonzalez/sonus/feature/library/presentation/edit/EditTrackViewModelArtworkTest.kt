package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DiscardArtworkDraftUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.EditTrackTagsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.KeepArtworkDraftUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LoadEditableTrackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumNumberingUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.PrepareArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.RestoreArtworkDraftUseCase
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

/** The artwork in the form of a track (US-043). */
@OptIn(ExperimentalCoroutinesApi::class)
class EditTrackViewModelArtworkTest {
    private val load = mockk<LoadEditableTrackUseCase>()
    private val edit = mockk<EditTrackTagsUseCase>()
    private val prepare = mockk<PrepareArtworkUseCase>()
    private val keepDraft = mockk<KeepArtworkDraftUseCase>()
    private val restoreDraft = mockk<RestoreArtworkDraftUseCase>()
    private val discardDraft = mockk<DiscardArtworkDraftUseCase>()
    private val artwork = EditTrackArtworkUseCases(prepare, keepDraft, restoreDraft, discardDraft)

    /** The copy that is kept while the form is open. */
    private var draft: PreparedArtwork? = null
    private val image = PreparedArtwork(byteArrayOf(1), width = 1, height = 1)
    private val replaced = ArtworkChange.Replace(image)
    private val savedState = SavedStateHandle(mapOf(EditTrackViewModel.ARG_TRACK_ID to 5L))
    private val track = EditableTrackBuilder().build()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { load(5L) } returns OperationResult.Success(track)
        coEvery { edit(any()) } returns OperationResult.Success(Unit)
        coEvery { prepare(IMAGE_URI) } returns OperationResult.Success(image)
        coEvery { keepDraft(any()) } answers { draft = firstArg() }
        coEvery { restoreDraft() } answers { draft }
        coEvery { discardDraft() } answers { draft = null }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** A second one with the same state is the one that the system creates after closing the app. */
    private fun viewModel() =
        EditTrackViewModel(
            savedState,
            load,
            edit,
            mockk<ObserveAlbumNumberingUseCase>(),
            artwork,
            typeFileStateOf(TypeFileState.UP_TO_DATE),
        )

    private fun EditTrackViewModel.choose() = onCommand(EditTrackCommand.ChooseArtwork(IMAGE_URI))

    @Test
    fun `shows the image without saving it when it is chosen`() {
        // Arrange
        val viewModel = viewModel()

        // Act
        viewModel.choose()

        // Assert
        assertThat(viewModel.uiState.value.artworkChange).isEqualTo(replaced)
        assertThat(viewModel.uiState.value.canSave).isTrue()
        coVerify(exactly = 0) { edit(any()) }
    }

    @Test
    fun `asks before leaving when an image was chosen`() {
        // Arrange
        val viewModel = viewModel()
        viewModel.choose()

        // Act
        viewModel.onCommand(EditTrackCommand.Leave)

        // Assert
        assertThat(viewModel.uiState.value.isAskingToDiscard).isTrue()
    }

    @Test
    fun `cannot save when the image is not ready yet`() {
        // Arrange
        coEvery { prepare(IMAGE_URI) } coAnswers { CompletableDeferred<OperationResult<PreparedArtwork>>().await() }
        val viewModel = viewModel()
        viewModel.onCommand(EditTrackCommand.ChangeTag(TagField.TITLE, "New"))

        // Act
        viewModel.choose()

        // Assert
        assertThat(viewModel.uiState.value.canSave).isFalse()
    }

    @Test
    fun `saves the image with the tags and leaves no copy when saving is requested`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.choose()
            viewModel.onCommand(EditTrackCommand.ChangeTag(TagField.TITLE, "New"))

            // Act
            viewModel.onCommand(EditTrackCommand.Save)

            // Assert
            coVerify { edit(match { it.artwork == replaced && it.tagChanges == mapOf(TagField.TITLE to "New") }) }
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.Saved) }
            assertThat(draft).isNull()
        }

    @Test
    fun `removes the image of the file when it is asked`() {
        // Arrange
        val viewModel = viewModel()

        // Act
        viewModel.onCommand(EditTrackCommand.RemoveArtwork)

        // Assert
        assertThat(viewModel.uiState.value.artworkChange).isEqualTo(ArtworkChange.Remove)
        assertThat(viewModel.uiState.value.hasArtwork).isFalse()
    }

    @Test
    fun `has nothing to save when the image chosen is removed and the file had none`() {
        // Arrange
        coEvery { load(5L) } returns OperationResult.Success(EditableTrackBuilder().withoutArtwork().build())
        val viewModel = viewModel()
        viewModel.choose()

        // Act
        viewModel.onCommand(EditTrackCommand.RemoveArtwork)

        // Assert
        assertThat(viewModel.uiState.value.canSave).isFalse()
        assertThat(draft).isNull()
    }

    @Test
    fun `keeps the image chosen before when another one cannot be opened`() =
        runTest {
            // Arrange
            coEvery { prepare(BROKEN_URI) } returns OperationResult.Failure(DomainError.ImageUnreadable)
            val viewModel = viewModel()
            viewModel.choose()

            // Act
            viewModel.onCommand(EditTrackCommand.ChooseArtwork(BROKEN_URI))

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.ImageUnreadable) }
            assertThat(viewModel.uiState.value.artworkChange).isEqualTo(replaced)
            assertThat(viewModel.uiState.value.canChangeArtwork).isTrue()
        }

    @Test
    fun `keeps the image and tells why when it cannot be saved`() {
        // Arrange
        coEvery { edit(any()) } returns OperationResult.Failure(DomainError.TrackInUse)
        val viewModel = viewModel()
        viewModel.choose()

        // Act
        viewModel.onCommand(EditTrackCommand.Save)

        // Assert
        assertThat(viewModel.uiState.value.error).isEqualTo(DomainError.TrackInUse)
        assertThat(viewModel.uiState.value.artworkChange).isEqualTo(replaced)
        assertThat(draft).isEqualTo(image)
    }

    @Test
    fun `leaves no copy of the image when the changes are discarded`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.choose()

            // Act
            viewModel.onCommand(EditTrackCommand.Discard)

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(EditTrackUiEvent.Close) }
            assertThat(draft).isNull()
        }

    @Test
    fun `shows the image and the texts again when the system had closed the app`() {
        // Arrange (QA-26 a)
        val before = viewModel()
        before.choose()
        before.onCommand(EditTrackCommand.ChangeTag(TagField.TITLE, "New"))
        before.onCommand(EditTrackCommand.ChangeType(ContentType.PODCAST))

        // Act
        val after = viewModel()

        // Assert
        val state = after.uiState.value
        assertThat(state.artworkChange).isEqualTo(replaced)
        assertThat(state.tagChanges).containsExactly(TagField.TITLE, "New")
        assertThat(state.isTypeChanged).isTrue()
    }

    @Test
    fun `shows it without artwork again when it had been removed before the system closed the app`() {
        // Arrange
        viewModel().onCommand(EditTrackCommand.RemoveArtwork)

        // Act
        val after = viewModel()

        // Assert
        assertThat(after.uiState.value.artworkChange).isEqualTo(ArtworkChange.Remove)
    }

    private companion object {
        const val IMAGE_URI = "content://photo/1"
        const val BROKEN_URI = "content://photo/2"
    }
}
