package com.estebancoloradogonzalez.sonus.feature.library.presentation.edit

import androidx.lifecycle.SavedStateHandle
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumNumbering
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumTrackNumber
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.EditableTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.TagField
import com.estebancoloradogonzalez.sonus.core.domain.model.TypeFileState
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.EditTrackTagsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.LoadEditableTrackUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumNumberingUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** The help to choose the number of the track (US-042), with the base data of its `qa.md`. The edited track is P5. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditTrackViewModelAlbumTest {
    private val load = mockk<LoadEditableTrackUseCase>()
    private val edit = mockk<EditTrackTagsUseCase>()
    private val observeTypeFileState = typeFileStateOf(TypeFileState.UP_TO_DATE)
    private val observeNumbering = mockk<ObserveAlbumNumberingUseCase>()
    private val artwork = noArtworkUseCases()
    private val wall = AlbumKey(name = "The Wall", artistName = "Pink Floyd")
    private val animals = AlbumKey(name = "Animals", artistName = "Pink Floyd")
    private val wallTracks =
        listOf(
            other(1, 1, "In the Flesh?"),
            other(2, 2, "Hey You"),
            other(3, 4, "Vera"),
            other(4, null, "Mother"),
        )
    private val track =
        EditableTrack(
            trackId = 5L,
            tags =
                mapOf(
                    TagField.TITLE to "Comfortably Numb",
                    TagField.ARTIST to "Pink Floyd",
                    TagField.ALBUM to "The Wall",
                ),
            contentType = ContentType.MUSIC,
            areTagsEditable = true,
        )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { load(5L) } returns OperationResult.Success(track)
        every { observeNumbering(5L, any()) } answers { flowOf(success(secondArg(), emptyList())) }
        givenTracks(wall, wallTracks)
        givenTracks(animals, listOf(other(7, 1, "Dogs")))
        givenTracks(AlbumKey("The Wall", "Roger Waters"), listOf(other(6, 3, "The Wall en vivo")))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun other(
        id: Long,
        number: Int?,
        title: String?,
    ): AlbumTrackNumber = AlbumTrackNumberBuilder().withTrackId(id).withNumber(number).withTitle(title).build()

    /** As many tracks as [count], numbered from 1. */
    private fun tracks(count: Int): List<AlbumTrackNumber> = (1..count).map { other(it + 100L, it, "Track $it") }

    private fun success(
        album: AlbumKey,
        tracks: List<AlbumTrackNumber>,
    ): OperationResult<AlbumNumbering> = OperationResult.Success(AlbumNumbering(album, tracks))

    private fun givenTracks(
        album: AlbumKey,
        tracks: List<AlbumTrackNumber>,
    ) = every { observeNumbering(5L, album) } returns flowOf(success(album, tracks))

    private fun givenTrackWithNumber(number: String) =
        coEvery { load(5L) } returns
            OperationResult.Success(track.copy(tags = track.tags + (TagField.TRACK_NUMBER to number)))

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

    /** Longer than the wait after writing, and within the limit of RN-08. */
    private fun TestScope.waitForAlbum() {
        advanceTimeBy(300)
        runCurrent()
    }

    @Test
    fun `shows the other tracks and offers the first free number when the form opens`() =
        runTest {
            // Arrange
            val open = { viewModel() }

            // Act
            val state = open().uiState.value

            // Assert
            assertThat(state.visibleAlbumTracks).isEqualTo(wallTracks)
            assertThat(state.offeredNumber).isEqualTo(3)
            assertThat(state.canUseOfferedNumber).isTrue()
        }

    @Test
    fun `writes the free number only in the form when it is used`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            viewModel.onCommand(EditTrackCommand.UseFreeNumber)

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.textOf(TagField.TRACK_NUMBER)).isEqualTo("3")
            assertThat(state.offeredNumber).isNull()
            coVerify(exactly = 0) { edit(any()) }
        }

    @Test
    fun `says who uses the number and can save when it is repeated`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.TRACK_NUMBER, "02")

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.tracksWithSameNumber.map { it.title }).containsExactly("Hey You")
            assertThat(state.canSave).isTrue()
        }

    @Test
    fun `says who uses the number when the form opens with it repeated`() =
        runTest {
            // Arrange
            givenTrackWithNumber("2")

            // Act
            val viewModel = viewModel()

            // Assert
            assertThat(viewModel.uiState.value.tracksWithSameNumber.map { it.title }).containsExactly("Hey You")
        }

    @Test
    fun `says no repeated number when it is not valid`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            val repeated =
                listOf("0", "1000").map { text ->
                    viewModel.type(TagField.TRACK_NUMBER, text)
                    viewModel.uiState.value.tracksWithSameNumber
                }

            // Assert
            assertThat(repeated.flatten()).isEmpty()
            assertThat(viewModel.uiState.value.invalidFields).containsExactly(TagField.TRACK_NUMBER)
        }

    @Test
    fun `follows the album without changing the number when another is written`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.type(TagField.TRACK_NUMBER, "1")

            // Act
            viewModel.type(TagField.ALBUM, "Animals")
            waitForAlbum()

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.tracksWithSameNumber.map { it.title }).containsExactly("Dogs")
            assertThat(state.offeredNumber).isEqualTo(2)
            assertThat(state.textOf(TagField.TRACK_NUMBER)).isEqualTo("1")
        }

    @Test
    fun `shows the album of the artist when another is written`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.ARTIST, "Roger Waters")
            waitForAlbum()

            // Assert
            assertThat(viewModel.uiState.value.visibleAlbumTracks.map { it.title }).containsExactly("The Wall en vivo")
        }

    @Test
    fun `reads the library only once when an album is written quickly`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            "Animals".indices.forEach { viewModel.type(TagField.ALBUM, "Animals".take(it + 1)) }
            waitForAlbum()

            // Assert
            verify(exactly = 1) { observeNumbering(5L, animals) }
            verify(exactly = 2) { observeNumbering(any(), any()) }
        }

    @Test
    fun `offers the number 1 when the album is new`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.ALBUM, "Mis favoritas")
            waitForAlbum()

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.shownNumbering?.otherTracks).isEmpty()
            assertThat(state.offeredNumber).isEqualTo(1)
        }

    @Test
    fun `gives no help when the album is blank`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.type(TagField.TRACK_NUMBER, "1")

            // Act
            viewModel.type(TagField.ALBUM, "  ")

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.isAlbumHelpShown).isFalse()
            assertThat(state.shownNumbering).isNull()
            assertThat(state.tracksWithSameNumber).isEmpty()
            assertThat(state.canSave).isTrue()
        }

    @Test
    fun `gives no help nor reads the library when the format cannot be edited`() =
        runTest {
            // Arrange
            coEvery { load(5L) } returns OperationResult.Success(track.copy(areTagsEditable = false))

            // Act
            val viewModel = viewModel()

            // Assert
            assertThat(viewModel.uiState.value.isAlbumHelpShown).isFalse()
            verify(exactly = 0) { observeNumbering(any(), any()) }
        }

    @Test
    fun `shows every track without folding when there are five`() =
        runTest {
            // Arrange
            givenTracks(wall, tracks(5))

            // Act
            val viewModel = viewModel()

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.visibleAlbumTracks).hasSize(5)
            assertThat(state.canFoldAlbumTracks).isFalse()
        }

    @Test
    fun `unfolds and folds the tracks when there are more than five`() =
        runTest {
            // Arrange
            givenTracks(wall, tracks(12))
            val viewModel = viewModel()

            // Act
            val folded = viewModel.uiState.value.visibleAlbumTracks.size
            viewModel.onCommand(EditTrackCommand.ToggleAlbumTracks)
            val unfolded = viewModel.uiState.value.visibleAlbumTracks.size
            viewModel.onCommand(EditTrackCommand.ToggleAlbumTracks)
            val foldedAgain = viewModel.uiState.value.visibleAlbumTracks.size

            // Assert
            assertThat(listOf(folded, unfolded, foldedAgain)).containsExactly(5, 12, 5).inOrder()
        }

    @Test
    fun `starts folded when the list of another album arrives`() =
        runTest {
            // Arrange
            givenTracks(wall, tracks(12))
            givenTracks(animals, tracks(8))
            val viewModel = viewModel()
            viewModel.onCommand(EditTrackCommand.ToggleAlbumTracks)

            // Act
            viewModel.type(TagField.ALBUM, "Animals")
            waitForAlbum()

            // Assert
            assertThat(viewModel.uiState.value.visibleAlbumTracks).hasSize(5)
        }

    @Test
    fun `keeps what was written and the list unfolded when the library changes`() =
        runTest {
            // Arrange
            val library = MutableStateFlow(success(wall, tracks(12)))
            every { observeNumbering(5L, wall) } returns library
            val viewModel = viewModel()
            viewModel.type(TagField.TITLE, "Comf")
            viewModel.onCommand(EditTrackCommand.ToggleAlbumTracks)

            // Act
            library.value = success(wall, tracks(11))

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.visibleAlbumTracks).hasSize(11)
            assertThat(state.offeredNumber).isEqualTo(12)
            assertThat(state.textOf(TagField.TITLE)).isEqualTo("Comf")
        }

    @Test
    fun `keeps the previous list without notice nor number when the new one has not arrived`() =
        runTest {
            // Arrange
            every { observeNumbering(5L, animals) } returns MutableSharedFlow()
            givenTrackWithNumber("2")
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.ALBUM, "Animals")
            waitForAlbum()
            viewModel.onCommand(EditTrackCommand.UseFreeNumber)

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.visibleAlbumTracks).isEqualTo(wallTracks)
            assertThat(state.tracksWithSameNumber).isEmpty()
            assertThat(state.offeredNumber).isEqualTo(3)
            assertThat(state.canUseOfferedNumber).isFalse()
            assertThat(state.textOf(TagField.TRACK_NUMBER)).isEqualTo("2")
        }

    @Test
    fun `offers no number when the field already has the free one of the new album`() =
        runTest {
            // Arrange
            givenTrackWithNumber("2")
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.ALBUM, "Animals")
            waitForAlbum()

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.visibleAlbumTracks.map { it.title }).containsExactly("Dogs")
            assertThat(state.offeredNumber).isNull()
        }

    @Test
    fun `ignores the free number and unfolding when it is saving`() =
        runTest {
            // Arrange
            coEvery { edit(any()) } coAnswers { awaitCancellation() }
            givenTracks(wall, tracks(12))
            val viewModel = viewModel()
            viewModel.type(TagField.TITLE, "New")
            viewModel.onCommand(EditTrackCommand.Save)

            // Act
            viewModel.onCommand(EditTrackCommand.UseFreeNumber)
            viewModel.onCommand(EditTrackCommand.ToggleAlbumTracks)

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.canUseOfferedNumber).isFalse()
            assertThat(state.textOf(TagField.TRACK_NUMBER)).isEmpty()
            assertThat(state.visibleAlbumTracks).hasSize(5)
        }

    @Test
    fun `gives no help and can save when the library cannot be read`() =
        runTest {
            // Arrange
            every { observeNumbering(5L, wall) } returns flowOf(OperationResult.Failure(DomainError.StorageIo))
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.TITLE, "New")

            // Assert
            val state = viewModel.uiState.value
            assertThat(state.isAlbumHelpShown).isFalse()
            assertThat(state.shownNumbering).isNull()
            assertThat(state.canSave).isTrue()
        }

    @Test
    fun `gives help again when another album can be read`() =
        runTest {
            // Arrange
            every { observeNumbering(5L, wall) } returns flowOf(OperationResult.Failure(DomainError.StorageIo))
            val viewModel = viewModel()

            // Act
            viewModel.type(TagField.ALBUM, "Animals")
            waitForAlbum()

            // Assert
            assertThat(viewModel.uiState.value.visibleAlbumTracks.map { it.title }).containsExactly("Dogs")
        }
}
