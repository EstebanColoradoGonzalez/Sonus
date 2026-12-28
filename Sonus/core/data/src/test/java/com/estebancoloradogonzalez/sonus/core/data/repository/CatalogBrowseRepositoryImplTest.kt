package com.estebancoloradogonzalez.sonus.core.data.repository

import android.database.sqlite.SQLiteException
import com.estebancoloradogonzalez.sonus.core.data.local.room.dao.CatalogBrowseDao
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumKey
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class CatalogBrowseRepositoryImplTest {
    private val dao = mockk<CatalogBrowseDao>()

    @Test
    fun `albumNumbers emits a Failure when the database cannot be read`() =
        runTest {
            // Arrange
            every { dao.albumNumbers("The Wall", "Pink Floyd") } returns flow { throw SQLiteException() }
            val repository = CatalogBrowseRepositoryImpl(dao)

            // Act
            val results = repository.albumNumbers(AlbumKey("The Wall", "Pink Floyd")).toList()

            // Assert
            assertThat(results).containsExactly(OperationResult.Failure(DomainError.StorageIo))
        }
}
