package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EnqueueRequestsTest {
    private val requests = EnqueueRequests()
    private val failure = OperationResult.Failure(DomainError.NoActiveSession)

    @Test
    fun `answers each order with its own outcome when they finish out of order`() =
        runTest {
            // Arrange
            val ids = mutableListOf<Long>()
            val outcomes = List(2) { async { requests.request { ids += it } } }
            runCurrent()

            // Act
            requests.complete(ids.last(), failure)
            requests.complete(ids.first(), OperationResult.Success(Unit))

            // Assert
            assertThat(outcomes.map { it.await() }).containsExactly(OperationResult.Success(Unit), failure).inOrder()
        }

    @Test
    fun `answers that there is no session when the service is gone`() =
        runTest {
            // Arrange
            val outcome = async { requests.request {} }
            runCurrent()

            // Act
            requests.abandonAll()

            // Assert
            assertThat(outcome.await()).isEqualTo(failure)
        }
}
