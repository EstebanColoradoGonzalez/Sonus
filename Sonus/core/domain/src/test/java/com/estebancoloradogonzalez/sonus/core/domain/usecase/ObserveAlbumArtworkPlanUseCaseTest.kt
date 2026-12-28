package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeCatalogBrowseRepository
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeMetadataEditor
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackViewBuilder
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ObserveAlbumArtworkPlanUseCaseTest {
    private val first = TrackViewBuilder().withId(1).build()
    private val second = TrackViewBuilder().withId(2).build()
    private val catalog = FakeCatalogBrowseRepository(tracks = listOf(first, second))
    private val playback = FakePlaybackController()
    private val editor = FakeMetadataEditor()
    private val observePlan = ObserveAlbumArtworkPlanUseCase(catalog, playback, editor)

    private fun playing(status: PlaybackStatus) = NowPlayingState.IDLE.copy(status = status, currentTrack = first)

    private suspend fun targets() = observePlan(ALBUM_ID, false).first().targets.map { it.trackId }

    @Test
    fun `asks for the whole album when there is a search`() =
        runTest {
            // Arrange
            val plans = observePlan(ALBUM_ID, false)

            // Act
            plans.first()

            // Assert (US-043 RN-08)
            assertThat(catalog.receivedBrowseQuery).isEqualTo(BrowseQuery(albumId = ALBUM_ID))
        }

    @Test
    fun `leaves the current track out when it sounds, is paused or its queue ended`() =
        runTest {
            // Arrange
            val statuses = listOf(PlaybackStatus.PLAYING, PlaybackStatus.PAUSED, PlaybackStatus.QUEUE_ENDED)

            // Act
            val targets =
                statuses.map { status ->
                    playback.nowPlaying.value = playing(status)
                    targets()
                }

            // Assert
            assertThat(targets.distinct()).containsExactly(listOf(2L))
        }

    @Test
    fun `changes the last track of the player too when it is stopped`() =
        runTest {
            // Arrange
            playback.nowPlaying.value = playing(PlaybackStatus.STOPPED)

            // Act
            val targets = targets()

            // Assert
            assertThat(targets).containsExactly(1L, 2L)
        }

    @Test
    fun `leaves a track out when its format cannot be written`() =
        runTest {
            // Arrange
            editor.notEditableUris = setOf(second.uri)

            // Act
            val targets = targets()

            // Assert
            assertThat(targets).containsExactly(1L)
        }

    private companion object {
        const val ALBUM_ID = 3L
    }
}
