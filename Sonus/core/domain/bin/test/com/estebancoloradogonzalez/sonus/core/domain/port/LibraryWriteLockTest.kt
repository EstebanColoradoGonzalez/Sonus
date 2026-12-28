package com.estebancoloradogonzalez.sonus.core.domain.port

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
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

    @Test
    fun `interrupts the automatic update and runs right away when the Listener asks for something`() =
        runTest {
            // Arrange (US-044 RN-12)
            val lock = LibraryWriteLock()
            val update = async { lock.yielding<Unit> { awaitCancellation() } }
            runCurrent()

            // Act
            val order = lock.ifFree { "edited" }

            // Assert
            assertThat(order).isEqualTo("edited")
            assertThat(update.await()).isNull()
        }

    @Test
    fun `rejects a second order when the first is waiting for the automatic update to leave`() =
        runTest {
            // Arrange
            val lock = LibraryWriteLock()
            val hasLeft = CompletableDeferred<Unit>()
            launch { lock.yielding { withContext(NonCancellable) { hasLeft.await() } } }
            runCurrent()
            val first = async { lock.ifFree { "first" } }
            runCurrent()

            // Act
            val second = lock.ifFree { "second" }
            hasLeft.complete(Unit)

            // Assert
            assertThat(second).isNull()
            assertThat(first.await()).isEqualTo("first")
        }

    @Test
    fun `makes the automatic update wait when the Listener asked for something before`() =
        runTest {
            // Arrange (US-044 RN-12)
            val lock = LibraryWriteLock()
            val saving = CompletableDeferred<Unit>()
            launch { lock.whenFree { saving.await() } }
            runCurrent()
            val update = async { lock.yielding { "updated" } }
            runCurrent()

            // Act
            val hadStarted = update.isCompleted
            saving.complete(Unit)

            // Assert
            assertThat(hadStarted).isFalse()
            assertThat(update.await()).isEqualTo("updated")
        }

    @Test
    fun `is free again when the automatic update fails`() =
        runTest {
            // Arrange
            val lock = LibraryWriteLock()
            runCatching { lock.yielding { error("failed") } }

            // Act
            val result = lock.ifFree { "edited" }

            // Assert
            assertThat(result).isEqualTo("edited")
        }

    @Test
    fun `gives nothing back when whoever asked for the automatic update is cancelled`() =
        runTest {
            // Arrange
            val lock = LibraryWriteLock()
            var hasGoneOn = false
            val update =
                launch {
                    lock.yielding<Unit> { awaitCancellation() }
                    hasGoneOn = true
                }
            runCurrent()

            // Act
            update.cancelAndJoin()

            // Assert
            assertThat(hasGoneOn).isFalse()
        }

    @Test
    fun `lets the Listener change a type when another one is being written`() =
        runTest {
            // Arrange (US-046 RN-08)
            val lock = LibraryWriteLock()
            val writing = launch { lock.afterOrders<Unit> { awaitCancellation() } }
            runCurrent()

            // Act
            val result = lock.ifNoOrder { "changed" }
            writing.cancelAndJoin()

            // Assert
            assertThat(result).isEqualTo("changed")
        }

    @Test
    fun `does not let the Listener change a type when an order is working`() =
        runTest {
            // Arrange (US-046 RN-08)
            val lock = LibraryWriteLock()

            // Act
            val result = lock.whenFree { listOf(lock.ifNoOrder { "changed" }) }

            // Assert
            assertThat(result).containsExactly(null)
        }

    @Test
    fun `runs the order after the file in progress and before the next one when types are being written`() =
        runTest {
            // Arrange (US-046 RN-08)
            val lock = LibraryWriteLock()
            val steps = mutableListOf<String>()
            val firstFile = CompletableDeferred<Unit>()
            launch {
                lock.afterOrders { firstFile.await().also { steps += "first" } }
                lock.afterOrders { steps += "second" }
            }
            runCurrent()

            // Act
            val order = async { lock.ifFree { steps.add("order") } }
            runCurrent()
            firstFile.complete(Unit)
            advanceUntilIdle()

            // Assert
            assertThat(order.await()).isTrue()
            assertThat(steps).containsExactly("first", "order", "second").inOrder()
        }

    @Test
    fun `interrupts the automatic update when a type must be written`() =
        runTest {
            // Arrange (US-046 RN-05)
            val lock = LibraryWriteLock()
            val update = async { lock.yielding<Unit> { awaitCancellation() } }
            runCurrent()

            // Act
            val result = lock.afterOrders { "written" }

            // Assert
            assertThat(result).isEqualTo("written")
            assertThat(update.await()).isNull()
        }
}
