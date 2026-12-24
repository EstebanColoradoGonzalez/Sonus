package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSourceFolderRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolder
import com.estebancoloradogonzalez.sonus.core.domain.model.SourceFolderRemovalImpact
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class GetSourceFolderRemovalImpactUseCaseTest {
    @Test
    fun `returns the tracks and the playlists when the folder has them`() =
        runTest {
            // Arrange (US-006 AC1, US-034 QA-18 — impact for the confirmation dialog)
            val repository = FakeSourceFolderRepository()
            val id =
                repository.add(
                    SourceFolder(treeUri = "content://tree/music", displayPath = "Music", dateAddedMs = 1L),
                )
            repository.tracksUnder[id] = 12
            val playlistRepository = FakePlaylistRepository().apply { playlistsUnder[id] = 2 }
            val useCase = GetSourceFolderRemovalImpactUseCase(repository, playlistRepository)

            // Act
            val impact = useCase(id)

            // Assert
            assertThat(impact).isEqualTo(SourceFolderRemovalImpact(trackCount = 12, playlistCount = 2))
        }

    @Test
    fun `returns zero when the folder has no tracks`() =
        runTest {
            // Arrange (empty folder — e.g. removed before scanning)
            val repository = FakeSourceFolderRepository()
            val id =
                repository.add(
                    SourceFolder(treeUri = "content://tree/empty", displayPath = "Empty", dateAddedMs = 1L),
                )
            val useCase = GetSourceFolderRemovalImpactUseCase(repository, FakePlaylistRepository())

            // Act
            val impact = useCase(id)

            // Assert
            assertThat(impact).isEqualTo(SourceFolderRemovalImpact(trackCount = 0, playlistCount = 0))
        }
}
