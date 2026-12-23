package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType.MUSIC
import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackStatus
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SessionTrackTest {
    private fun NowPlayingState.shown() = toSessionTrack(NO_TITLE, NO_ARTIST)

    private suspend fun libraryTrack(): TrackView =
        checkNotNull(FakeActivePlaybackDao(listOf(MUSIC)).trackViewById(FakeActivePlaybackDao.trackId(0)))

    private fun playing(track: TrackView?) =
        NowPlayingState.IDLE.copy(status = PlaybackStatus.PLAYING, currentTrack = track)

    @Test
    fun `shows the title and the artist of the library when the track has them`() =
        runTest {
            // Arrange
            val track = libraryTrack().copy(title = "Eterna Soledad", artistName = "Enanitos Verdes")

            // Act
            val shown = playing(track).shown()

            // Assert
            assertThat(shown).isEqualTo(SessionTrack("Eterna Soledad", "Enanitos Verdes", track.uri))
        }

    @Test
    fun `shows the labels when the track has no title nor artist`() =
        runTest {
            // Arrange
            val track = libraryTrack().copy(title = null, artistName = "")

            // Act
            val shown = playing(track).shown()

            // Assert
            assertThat(shown).isEqualTo(SessionTrack(NO_TITLE, NO_ARTIST, track.uri))
        }

    @Test
    fun `shows the labels when the track left the library`() {
        // Arrange
        val state = playing(track = null)

        // Act
        val shown = state.shown()

        // Assert
        assertThat(shown).isEqualTo(SessionTrack(NO_TITLE, NO_ARTIST, uri = null))
    }

    @Test
    fun `shows nothing when there is no session`() {
        // Arrange
        val state = NowPlayingState.IDLE

        // Act
        val shown = state.shown()

        // Assert
        assertThat(shown).isNull()
    }

    private companion object {
        const val NO_TITLE = "no title"
        const val NO_ARTIST = "no artist"
    }
}
