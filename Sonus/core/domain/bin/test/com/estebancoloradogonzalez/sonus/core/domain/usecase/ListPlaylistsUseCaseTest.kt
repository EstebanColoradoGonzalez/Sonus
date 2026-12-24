package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.PlaylistViewBuilder
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaylistRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ListPlaylistsUseCaseTest {
    @Test
    fun `lists the playlists in alphabetical order when they were created in another`() =
        runTest {
            // Arrange (RN-04)
            val trips = PlaylistViewBuilder().withId(1).withName("Viajes").build()
            val mood = PlaylistViewBuilder().withId(2).withName("Ánimo").build()
            val listPlaylists = ListPlaylistsUseCase(FakePlaylistRepository(listOf(trips, mood)))

            // Act
            val playlists = listPlaylists().first()

            // Assert
            assertThat(playlists).containsExactly(mood, trips).inOrder()
        }
}
