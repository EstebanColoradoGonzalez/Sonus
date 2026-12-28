package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.AlbumArtworkPlanBuilder
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeMetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.fake.TestDispatcherProvider
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtworkChange
import com.estebancoloradogonzalez.sonus.core.domain.port.LibraryWriteLock
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChangeAlbumArtworkUseCaseTest {
    private val lock = LibraryWriteLock()
    private val plan = AlbumArtworkPlanBuilder().build()
    private var keptCount = 0

    private fun TestScope.useCase(): ChangeAlbumArtworkUseCase {
        val dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher(testScheduler))
        val coordinator = AlbumArtworkCoordinator(FakeMetadataEditor(), lock, dispatchers)
        return ChangeAlbumArtworkUseCase(coordinator) { keptCount++ }
    }

    @Test
    fun `keeps the app working when the change starts`() =
        runTest {
            // Arrange
            val changeArtwork = useCase()

            // Act
            val result = changeArtwork(plan, ArtworkChange.Remove)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(keptCount).isEqualTo(1)
        }

    @Test
    fun `does not keep the app working when the files are busy`() =
        runTest {
            // Arrange
            val changeArtwork = useCase()

            // Act
            val result = lock.whenFree { changeArtwork(plan, ArtworkChange.Remove) }

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.ScanInProgress))
            assertThat(keptCount).isEqualTo(0)
        }
}
