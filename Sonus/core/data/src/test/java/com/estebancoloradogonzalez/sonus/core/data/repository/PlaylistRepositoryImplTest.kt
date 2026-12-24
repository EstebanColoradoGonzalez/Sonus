package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.PlaylistDao
import com.estebancoloradogonzalez.sonus.core.data.local.room.entity.Playlist
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class PlaylistRepositoryImplTest {
    private val dao = mockk<PlaylistDao>()
    private val repository = PlaylistRepositoryImpl(dao)

    @Test
    fun `returns the id of the playlist when it is saved`() =
        runTest {
            // Arrange
            val saved = Playlist(name = "Para correr", createdAtMs = 5, updatedAtMs = 5)
            coEvery { dao.insert(saved) } returns 7

            // Act
            val result = repository.create("Para correr", createdAtMs = 5)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(7L))
        }

    @Test
    fun `returns StorageIo when the database fails`() =
        runTest {
            // Arrange (QA-09)
            coEvery { dao.insert(any()) } throws SQLiteException()

            // Act
            val result = repository.create("Para correr", createdAtMs = 5)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.StorageIo))
        }
}
