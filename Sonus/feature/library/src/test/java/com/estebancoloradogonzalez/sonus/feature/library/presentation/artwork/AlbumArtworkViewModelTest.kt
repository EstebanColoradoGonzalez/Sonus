package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkEntry
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkReport
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.PreparedArtwork
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedReason
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedTrack
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ChangeAlbumArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.DismissAlbumArtworkResultUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumArtworkPlanUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveAlbumArtworkStateUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.PrepareArtworkUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.StopAlbumArtworkUseCase
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.LibraryUiEvent
import com.estebancoloradogonzalez.sonus.feature.library.presentation.browse.TrackViewBuilder
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumArtworkViewModelTest {
    private val browse = mockk<BrowseCatalogUseCase>()
    private val prepare = mockk<PrepareArtworkUseCase>()
    private val observePlan = mockk<ObserveAlbumArtworkPlanUseCase>()
    private val change = mockk<ChangeAlbumArtworkUseCase>()
    private val observeState = mockk<ObserveAlbumArtworkStateUseCase>()
    private val stop = mockk<StopAlbumArtworkUseCase>(relaxUnitFun = true)
    private val dismiss = mockk<DismissAlbumArtworkResultUseCase>(relaxUnitFun = true)
    private val image = PreparedArtwork(byteArrayOf(1), width = 1, height = 1)
    private val replaced = ArtworkChange.Replace(image)
    private val nobody = planOf(target = null)
    private val plans = MutableStateFlow(planOf(target = 2L))
    private val progress = MutableStateFlow<AlbumArtworkState>(AlbumArtworkState.Idle)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { browse(BrowseQuery(albumId = ALBUM_ID)) } returns flowOf(listOf(TrackViewBuilder().build()))
        every { observePlan(ALBUM_ID, any()) } returns plans
        every { observeState() } returns progress
        coEvery { prepare(IMAGE_URI) } returns OperationResult.Success(image)
        coEvery { change(any(), any()) } returns OperationResult.Success(Unit)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The track 1 is in the player. */
    private fun planOf(target: Long?) =
        AlbumArtworkPlan(
            listOfNotNull(
                AlbumArtworkEntry(1L, "In the Flesh?", UnchangedReason.IN_PLAYER),
                target?.let { AlbumArtworkEntry(it, "Hey You", exclusion = null) },
            ),
        )

    private fun viewModel() =
        AlbumArtworkViewModel(
            browse,
            AlbumArtworkUseCases(prepare, observePlan, change, observeState, stop, dismiss),
        ).also { it.onCommand(AlbumArtworkCommand.ShowAlbum(ALBUM_ID)) }

    private fun reportOf(
        changed: Int,
        total: Int,
        isRemoval: Boolean = false,
        unchanged: List<UnchangedTrack> = emptyList(),
    ) = AlbumArtworkReport(isRemoval, changed, total, unchanged)

    @Test
    fun `offers to remove when a track of the album carries artwork`() {
        // Arrange
        val with = TrackViewBuilder().withEmbeddedArtwork(true).build()
        every { browse(BrowseQuery(albumId = ALBUM_ID)) } returns flowOf(listOf(TrackViewBuilder().build(), with))

        // Act
        val viewModel = viewModel()

        // Assert
        assertThat(viewModel.uiState.value.hasArtwork).isTrue()
    }

    @Test
    fun `does not offer to remove when no track of the album carries artwork`() {
        // Arrange
        val tracks = flowOf(listOf(TrackViewBuilder().build()))
        every { browse(BrowseQuery(albumId = ALBUM_ID)) } returns tracks

        // Act
        val viewModel = viewModel()

        // Assert
        assertThat(viewModel.uiState.value.hasArtwork).isFalse()
    }

    @Test
    fun `asks for an image when there is a track to change`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            viewModel.onCommand(AlbumArtworkCommand.ChooseImage)

            // Assert
            viewModel.imageRequests.test { awaitItem() }
        }

    @Test
    fun `asks for nothing when no track can be changed`() =
        runTest {
            // Arrange (QA-17, QA-24 b)
            plans.value = nobody
            val viewModel = viewModel()

            // Act
            viewModel.onCommand(AlbumArtworkCommand.ChooseImage)
            viewModel.onCommand(AlbumArtworkCommand.Remove)

            // Assert
            viewModel.events.test {
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.AlbumArtworkUnchangeable)
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.AlbumArtworkUnchangeable)
            }
            viewModel.imageRequests.test { expectNoEvents() }
            assertThat(viewModel.uiState.value.confirmation).isNull()
        }

    @Test
    fun `changes nothing when the image is not confirmed yet`() {
        // Arrange
        val viewModel = viewModel()

        // Act
        viewModel.onCommand(AlbumArtworkCommand.UseImage(IMAGE_URI))

        // Assert
        val expected = AlbumArtworkConfirmation(replaced, plans.value)
        assertThat(viewModel.uiState.value.confirmation).isEqualTo(expected)
        coVerify(exactly = 0) { change(any(), any()) }
    }

    @Test
    fun `updates the question when the player changes`() {
        // Arrange
        val viewModel = viewModel()
        viewModel.onCommand(AlbumArtworkCommand.Remove)
        val updated = planOf(target = 3L)

        // Act
        plans.value = updated

        // Assert
        assertThat(viewModel.uiState.value.confirmation?.plan).isEqualTo(updated)
    }

    @Test
    fun `stops asking when there is nothing left to change`() =
        runTest {
            // Arrange
            val viewModel = viewModel()
            viewModel.onCommand(AlbumArtworkCommand.Remove)

            // Act
            plans.value = nobody

            // Assert
            assertThat(viewModel.uiState.value.confirmation).isNull()
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(LibraryUiEvent.AlbumArtworkUnchangeable) }
        }

    @Test
    fun `changes what was seen when it is confirmed`() {
        // Arrange
        val viewModel = viewModel()
        val seen = plans.value
        viewModel.onCommand(AlbumArtworkCommand.UseImage(IMAGE_URI))

        // Act
        viewModel.onCommand(AlbumArtworkCommand.Confirm)

        // Assert
        coVerify(exactly = 1) { change(seen, replaced) }
        assertThat(viewModel.uiState.value.confirmation).isNull()
    }

    @Test
    fun `changes nothing when it is cancelled`() {
        // Arrange
        val viewModel = viewModel()
        viewModel.onCommand(AlbumArtworkCommand.Remove)

        // Act
        viewModel.onCommand(AlbumArtworkCommand.Cancel)

        // Assert
        assertThat(viewModel.uiState.value.confirmation).isNull()
        coVerify(exactly = 0) { change(any(), any()) }
    }

    @Test
    fun `tells to wait when the files are busy`() =
        runTest {
            // Arrange (QA-21)
            coEvery { change(any(), any()) } returns OperationResult.Failure(DomainError.ScanInProgress)
            val viewModel = viewModel()
            viewModel.onCommand(AlbumArtworkCommand.Remove)

            // Act
            viewModel.onCommand(AlbumArtworkCommand.Confirm)

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(LibraryUiEvent.AlbumArtworkBusy) }
        }

    @Test
    fun `does not ask when the image cannot be opened`() =
        runTest {
            // Arrange (QA-10)
            coEvery { prepare(IMAGE_URI) } returns OperationResult.Failure(DomainError.ImageUnreadable)
            val viewModel = viewModel()

            // Act
            viewModel.onCommand(AlbumArtworkCommand.UseImage(IMAGE_URI))

            // Assert
            viewModel.events.test { assertThat(awaitItem()).isEqualTo(LibraryUiEvent.ImageUnreadable) }
            assertThat(viewModel.uiState.value.confirmation).isNull()
        }

    @Test
    fun `only gives a notice when every track was changed`() =
        runTest {
            // Arrange
            val viewModel = viewModel()

            // Act
            progress.value = AlbumArtworkState.Finished(reportOf(changed = 4, total = 4))
            progress.value = AlbumArtworkState.Finished(reportOf(changed = 2, total = 2, isRemoval = true))

            // Assert
            viewModel.events.test {
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.AlbumArtworkChanged)
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.AlbumArtworkRemoved)
            }
            verify(exactly = 2) { dismiss() }
        }

    @Test
    fun `shows the tracks that were not changed when it ends`() {
        // Arrange
        val kept = UnchangedTrack(1L, "In the Flesh?", UnchangedReason.IN_PLAYER)
        val finished = AlbumArtworkState.Finished(reportOf(changed = 3, total = 3, unchanged = listOf(kept)))

        // Act: the screen is created again after the change ended (RN-16)
        progress.value = finished
        val viewModel = viewModel()

        // Assert
        assertThat(viewModel.uiState.value.progress).isEqualTo(finished)
        verify(exactly = 0) { dismiss() }
    }

    @Test
    fun `stops the change when it is asked`() {
        // Arrange
        progress.value = AlbumArtworkState.Saving(current = 2, total = 4)
        val viewModel = viewModel()

        // Act
        viewModel.onCommand(AlbumArtworkCommand.Stop)

        // Assert
        verify(exactly = 1) { stop() }
    }

    private companion object {
        const val ALBUM_ID = 3L
        const val IMAGE_URI = "content://photo/1"
    }
}
