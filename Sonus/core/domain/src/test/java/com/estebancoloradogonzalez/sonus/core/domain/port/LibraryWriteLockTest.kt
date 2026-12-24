package com.estebancoloradogonzalez.sonus.core.domain.port

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class LibraryWriteLockTest {
    @Test
    fun `runs nothing when something else is working`() =
        runTest {
            // Arrange
            val lock = LibraryWriteLock()

            // Act
            val result = lock.whenFree { listOf(lock.ifFree { "edited" }) }

            // Assert
            assertThat(result).containsExactly(null)
        }

    @Test
    fun `is free again when the previous work failed`() =
        runTest {
            // Arrange
            val lock = LibraryWriteLock()
            runCatching { lock.ifFree { error("failed") } }

            // Act
            val result = lock.ifFree { "edited" }

            // Assert
            assertThat(result).isEqualTo("edited")
        }
}
