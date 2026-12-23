package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSessionRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueTrackView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObserveQueueUseCaseTest {
    @Test
    fun `emits the saved queue when observed`() =
        runTest {
            // Arrange
            val repository = FakeSessionRepository()
            repository.queue = listOf(QueueTrackView(100, "Big Bang", "", TrackAvailability.AVAILABLE))
            val useCase = ObserveQueueUseCase(repository)

            // Act
            val queue = useCase().first()

            // Assert
            assertThat(queue).isEqualTo(repository.queue)
        }
}
