package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObserveRejectedOrdersUseCaseTest {
    @Test
    fun `emits every rejected order when observed`() =
        runTest {
            // Arrange
            val controller = FakePlaybackController()
            controller.rejectedOrders = flowOf(Unit, Unit)
            val useCase = ObserveRejectedOrdersUseCase(controller)

            // Act
            val rejected = useCase().toList()

            // Assert
            assertThat(rejected).hasSize(2)
        }
}
