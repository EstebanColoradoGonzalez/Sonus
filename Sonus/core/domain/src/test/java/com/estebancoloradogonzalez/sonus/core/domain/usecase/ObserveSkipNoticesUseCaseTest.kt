package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.model.SkipNotice
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObserveSkipNoticesUseCaseTest {
    @Test
    fun `emits every notice in order when observed`() =
        runTest {
            // Arrange
            val notices = listOf(SkipNotice.OneTrack("Big Bang", isMissing = false), SkipNotice.SeveralTracks(2))
            val controller = FakePlaybackController()
            controller.skipNotices = notices.asFlow()
            val useCase = ObserveSkipNoticesUseCase(controller)

            // Act
            val told = useCase().toList()

            // Assert
            assertThat(told).containsExactlyElementsIn(notices).inOrder()
        }
}
