package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.AlbumArtworkPlanBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeMetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkPlan
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkReport
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumArtworkState
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.model.UnchangedReason
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumArtworkCoordinatorTest {
    private val editor = FakeMetadataEditor()
    private val lock = LibraryWriteLock()
    private val plan = AlbumArtworkPlanBuilder().build()

    /** What the state was while each track was being saved. */
    private val progress = mutableListOf<AlbumArtworkState>()

    private fun TestScope.coordinator() =
        AlbumArtworkCoordinator(editor, lock, TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler)))

    private fun failure(error: DomainError) = OperationResult.Failure(error)

    private suspend fun AlbumArtworkCoordinator.reportOf(plan: AlbumArtworkPlan): AlbumArtworkReport {
        start(plan, ArtworkChange.Remove)
        return (state.value as AlbumArtworkState.Finished).report
    }

    private fun AlbumArtworkReport.reasons() = unchanged.associate { it.trackId to it.reason }

    @Test
    fun `saves each track in order telling the progress when it is started`() =
        runTest {
            // Arrange
            val coordinator = coordinator()
            editor.onEditWithinTurn = {
                progress += coordinator.state.value
                OperationResult.Success(Unit)
            }

            // Act
            val report = coordinator.reportOf(plan)

            // Assert
            assertThat(progress).containsExactlyElementsIn((1..4).map { AlbumArtworkState.Saving(it, 4) }).inOrder()
            assertThat(editor.edits.map { it.trackId }).containsExactly(1L, 2L, 3L, 4L).inOrder()
            assertThat(editor.edits.map { it.artwork }.distinct()).containsExactly(ArtworkChange.Remove)
            assertThat(report).isEqualTo(AlbumArtworkReport(isRemoval = true, 4, 4, emptyList()))
        }

    @Test
    fun `goes on with the others and tells why when some tracks fail`() =
        runTest {
            // Arrange (QA-07)
            val errors =
                mapOf(
                    1L to DomainError.TagWriteFailed,
                    2L to DomainError.FileUnavailable,
                    3L to DomainError.PermissionRevoked,
                    4L to DomainError.StorageFull,
                )
            editor.onEditWithinTurn = { failure(errors.getValue(it.trackId)) }

            // Act
            val report = coordinator().reportOf(plan)

            // Assert
            assertThat(report.changed).isEqualTo(0)
            assertThat(report.reasons())
                .containsExactly(
                    1L,
                    UnchangedReason.NOT_SAVED,
                    2L,
                    UnchangedReason.GONE,
                    3L,
                    UnchangedReason.NO_PERMISSION,
                    4L,
                    UnchangedReason.STORAGE_FULL,
                )
        }

    @Test
    fun `does not count the tracks that were left out but tells them when it ends`() =
        runTest {
            // Arrange (QA-06)
            val partial = AlbumArtworkPlanBuilder().withExclusion(1, UnchangedReason.IN_PLAYER).build()

            // Act
            val report = coordinator().reportOf(partial)

            // Assert
            assertThat(listOf(report.changed, report.total)).containsExactly(3, 3)
            assertThat(report.reasons()).containsExactly(1L, UnchangedReason.IN_PLAYER)
            assertThat(editor.edits.map { it.trackId }).doesNotContain(1L)
        }

    @Test
    fun `leaves a track out when it becomes the current one before its turn`() =
        runTest {
            // Arrange (QA-23 a)
            val partial = AlbumArtworkPlanBuilder().withExclusion(1, UnchangedReason.IN_PLAYER).build()
            editor.onEditWithinTurn = {
                if (it.trackId == 4L) failure(DomainError.TrackInUse) else OperationResult.Success(Unit)
            }

            // Act
            val report = coordinator().reportOf(partial)

            // Assert
            assertThat(listOf(report.changed, report.total)).containsExactly(2, 3).inOrder()
            assertThat(report.reasons())
                .containsExactly(1L, UnchangedReason.IN_PLAYER, 4L, UnchangedReason.IN_PLAYER)
        }

    @Test
    fun `ends with the track in progress when it is stopped`() =
        runTest {
            // Arrange (QA-08)
            val coordinator = coordinator()
            editor.onEditWithinTurn = {
                if (it.trackId == 2L) coordinator.stop()
                OperationResult.Success(Unit)
            }

            // Act
            val report = coordinator.reportOf(plan)

            // Assert
            assertThat(editor.edits.map { it.trackId }).containsExactly(1L, 2L)
            assertThat(report.changed).isEqualTo(2)
            assertThat(report.reasons())
                .containsExactly(3L, UnchangedReason.NOT_REACHED, 4L, UnchangedReason.NOT_REACHED)
        }

    @Test
    fun `ends as usual when it is stopped during the last track`() =
        runTest {
            // Arrange
            val coordinator = coordinator()
            editor.onEditWithinTurn = {
                if (it.trackId == 4L) coordinator.stop()
                OperationResult.Success(Unit)
            }

            // Act
            val report = coordinator.reportOf(plan)

            // Assert
            assertThat(report.isComplete).isTrue()
        }

    @Test
    fun `changes nothing when the files are being scanned or saved`() =
        runTest {
            // Arrange (QA-21 a)
            val coordinator = coordinator()
            val scanning = CompletableDeferred<Unit>()
            launch(UnconfinedTestDispatcher(testScheduler)) { lock.whenFree { scanning.await() } }

            // Act
            val result = coordinator.start(plan, ArtworkChange.Remove)

            // Assert
            assertThat(result).isEqualTo(failure(DomainError.ScanInProgress))
            assertThat(editor.edits).isEmpty()
            assertThat(coordinator.state.value).isEqualTo(AlbumArtworkState.Idle)
            scanning.complete(Unit)
        }

    @Test
    fun `makes a scan wait for the last track when it is asked meanwhile`() =
        runTest {
            // Arrange (QA-21 b)
            val saving = CompletableDeferred<Unit>()
            var editsBeforeScan = 0
            editor.onEditWithinTurn = {
                saving.await()
                OperationResult.Success(Unit)
            }
            coordinator().start(plan, ArtworkChange.Remove)

            // Act
            launch(UnconfinedTestDispatcher(testScheduler)) { lock.whenFree { editsBeforeScan = editor.edits.size } }
            val editsWhileSaving = editor.edits.size
            saving.complete(Unit)

            // Assert
            assertThat(editsWhileSaving).isEqualTo(1)
            assertThat(editsBeforeScan).isEqualTo(4)
        }

    @Test
    fun `recovers what was interrupted before the first track when it starts`() =
        runTest {
            // Arrange
            var recoveries = 0
            editor.onEditWithinTurn = {
                if (it.trackId == 1L) recoveries = editor.recoveryCount
                OperationResult.Success(Unit)
            }

            // Act
            coordinator().start(plan, ArtworkChange.Remove)

            // Assert
            assertThat(recoveries).isEqualTo(1)
        }

    @Test
    fun `forgets how it ended when the Listener has seen it`() =
        runTest {
            // Arrange
            val coordinator = coordinator()
            coordinator.start(plan, ArtworkChange.Remove)

            // Act
            coordinator.dismiss()

            // Assert
            assertThat(coordinator.state.value).isEqualTo(AlbumArtworkState.Idle)
        }
}
