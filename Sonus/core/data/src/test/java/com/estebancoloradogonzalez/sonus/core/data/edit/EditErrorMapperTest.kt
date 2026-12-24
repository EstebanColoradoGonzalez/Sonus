package com.estebancoloradogonzalez.sonus.core.data.edit

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.io.IOException

class EditErrorMapperTest {
    @Test
    fun `reports a full storage only when that is the cause`() {
        // Arrange
        val errors =
            listOf(
                StorageFullException(),
                IOException("write failed: ENOSPC (No space left on device)"),
                IOException(RuntimeException(IOException("ENOSPC"))),
                IOException("EIO"),
                IOException(),
            )

        // Act
        val results = errors.map { it.toDomainError() }

        // Assert
        assertThat(results)
            .containsExactly(
                DomainError.StorageFull,
                DomainError.StorageFull,
                DomainError.StorageFull,
                DomainError.TagWriteFailed,
                DomainError.TagWriteFailed,
            ).inOrder()
    }
}
