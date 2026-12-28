package com.estebancoloradogonzalez.sonus.core.domain.usecase

import com.estebancoloradogonzalez.sonus.core.domain.builder.PlayContextBuilder
import com.estebancoloradogonzalez.sonus.core.domain.builder.ResolvedTrackBuilder
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakePlaybackController
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeQueueSourceResolver
import com.estebancoloradogonzalez.sonus.core.domain.fake.FakeSessionRepository
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack
import com.estebancoloradogonzalez.sonus.core.domain.model.ResumeMarker
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.random.Random

class PlayContextUseCaseTest {
    private fun available(id: Long): ResolvedTrack = ResolvedTrackBuilder().withTrackId(id).build()

    private fun unsupported(id: Long): ResolvedTrack =
        ResolvedTrackBuilder().withTrackId(id).withAvailability(TrackAvailability.UNSUPPORTED).build()

    private fun podcast(id: Long): ResolvedTrack =
        ResolvedTrackBuilder().withTrackId(id).withContentType(ContentType.PODCAST).build()

    private fun useCase(
        resolver: FakeQueueSourceResolver,
        session: FakeSessionRepository = FakeSessionRepository(),
        controller: FakePlaybackController = FakePlaybackController(),
    ) = PlayContextUseCase(resolver, session, controller, Random(SEED))

    @Test
    fun `builds the whole album queue and starts at the tapped track when playing from an album`() =
        runTest {
            // Arrange (Escenario 1)
            val resolver = FakeQueueSourceResolver(listOf(available(10), available(20), available(30)))
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()

            // Act
            val result =
                useCase(resolver, session, controller)(
                    PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = 20),
                )

            // Assert
            assertThat(result).isEqualTo(OperationResult.Success(Unit))
            assertThat(session.replacedEntries!!.map { it.trackId }).containsExactly(10L, 20L, 30L).inOrder()
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(1)
            assertThat(session.replacedStartPositionMs).isEqualTo(0L)
            assertThat(controller.prepareAndPlayCallCount).isEqualTo(1)
        }

    @Test
    fun `starts at the first track when no start track is given`() =
        runTest {
            // Arrange (Escenario 1 — startTrackId null)
            val resolver = FakeQueueSourceResolver(listOf(available(10), available(20)))
            val session = FakeSessionRepository()

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = null),
            )

            // Assert
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(0)
        }

    @Test
    fun `builds a contiguous queue with playbackPosition equal to originalPosition`() =
        runTest {
            // Arrange (double order [F-3]/[F-8], sequential in Slice A)
            val resolver = FakeQueueSourceResolver(listOf(available(10), available(20), available(30)))
            val session = FakeSessionRepository()

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = null),
            )

            // Assert
            val entries = session.replacedEntries!!
            assertThat(entries.map { it.originalPosition }).containsExactly(0, 1, 2).inOrder()
            assertThat(entries.map { it.playbackPosition }).containsExactly(0, 1, 2).inOrder()
        }

    @Test
    fun `returns Failure EmptyPlayableQueue and touches nothing when no track is available`() =
        runTest {
            // Arrange (Escenario 9)
            val resolver = FakeQueueSourceResolver(listOf(unsupported(10), unsupported(20)))
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()

            // Act
            val result =
                useCase(resolver, session, controller)(
                    PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = 10),
                )

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EmptyPlayableQueue))
            assertThat(session.replaceCallCount).isEqualTo(0)
            assertThat(controller.prepareAndPlayCallCount).isEqualTo(0)
        }

    @Test
    fun `resumes from the podcast marker when the start track is a podcast with progress`() =
        runTest {
            // Arrange (Escenario 6)
            val resolver = FakeQueueSourceResolver(listOf(podcast(10), available(20)))
            val session = FakeSessionRepository(resumeMarkers = mapOf(10L to 42_000L))

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = 10),
            )

            // Assert
            assertThat(session.replacedStartPositionMs).isEqualTo(42_000L)
        }

    @Test
    fun `starts from zero for a music track even when a marker exists for it`() =
        runTest {
            // Arrange (Escenario 6 — only PODCAST resumes)
            val resolver = FakeQueueSourceResolver(listOf(available(10)))
            val session = FakeSessionRepository(resumeMarkers = mapOf(10L to 42_000L))

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = 10),
            )

            // Assert
            assertThat(session.replacedStartPositionMs).isEqualTo(0L)
        }

    @Test
    fun `advances to the next available track when the tapped one is not available`() =
        runTest {
            // Arrange (Escenario 10)
            val resolver = FakeQueueSourceResolver(listOf(available(10), unsupported(20), available(30)))
            val session = FakeSessionRepository()

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = 20),
            )

            // Assert
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(2)
        }

    @Test
    fun `wraps to an earlier available track when the tail from the tapped one is not playable`() =
        runTest {
            // Arrange (Escenario 10 — wrap-around)
            val resolver = FakeQueueSourceResolver(listOf(available(10), available(20), unsupported(30)))
            val session = FakeSessionRepository()

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = 30),
            )

            // Assert
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(0)
        }

    @Test
    fun `replaces the active queue in a single call when a new context is played`() =
        runTest {
            // Arrange (Escenario 7)
            val resolver = FakeQueueSourceResolver(listOf(available(10), available(20)))
            val session = FakeSessionRepository()

            // Act
            useCase(resolver, session)(
                PlayerCommand.PlayContext(source = PlaybackSource.Album(albumId = 7), startTrackId = null),
            )

            // Assert
            assertThat(session.replaceCallCount).isEqualTo(1)
            assertThat(session.replacedEntries).hasSize(2)
        }

    @Test
    fun `starts at a random available track of the whole album when shuffled from the start`() =
        runTest {
            // Arrange
            val resolver =
                FakeQueueSourceResolver(listOf(available(10), unsupported(20), available(30), available(40)))
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()
            val playContext = useCase(resolver, session, controller)

            // Act
            val starts =
                List(20) {
                    playContext(SHUFFLED_ALBUM)
                    session.replacedStartPlaybackPosition
                }

            // Assert
            assertThat(starts.toSet()).containsExactly(0, 2, 3)
            assertThat(session.replacedEntries!!.map { it.trackId }).containsExactly(10L, 20L, 30L, 40L).inOrder()
            assertThat(controller.startShuffled).isTrue()
        }

    @Test
    fun `resumes from the podcast marker when shuffle chooses a podcast`() =
        runTest {
            // Arrange
            val resolver = FakeQueueSourceResolver(listOf(unsupported(10), podcast(20)))
            val session = FakeSessionRepository(resumeMarkers = mapOf(20L to 2_400_000L))

            // Act
            useCase(resolver, session)(SHUFFLED_ALBUM)

            // Assert
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(1)
            assertThat(session.replacedStartPositionMs).isEqualTo(2_400_000L)
        }

    @Test
    fun `starts where the podcast has just been left when it is played again`() =
        runTest {
            // Arrange
            val session = FakeSessionRepository(resumeMarkers = mapOf(10L to 600_000L))
            val controller = FakePlaybackController()
            controller.onSaveListeningPoint = { session.saveListeningPoint(ResumeMarker(10, 2_400_000)) }

            // Act
            useCase(FakeQueueSourceResolver(listOf(podcast(10))), session, controller)(
                PlayContextBuilder().withStartTrackId(10).build(),
            )

            // Assert
            assertThat(session.replacedStartPositionMs).isEqualTo(2_400_000L)
        }

    @Test
    fun `saves the listening point before the queue is replaced when another context is played`() =
        runTest {
            // Arrange
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()
            var replacedBefore: Int? = null
            controller.onSaveListeningPoint = { replacedBefore = session.replaceCallCount }

            // Act
            useCase(FakeQueueSourceResolver(listOf(available(10))), session, controller)(SHUFFLED_ALBUM)

            // Assert
            assertThat(replacedBefore).isEqualTo(0)
            assertThat(session.replaceCallCount).isEqualTo(1)
        }

    @Test
    fun `touches nothing when shuffle finds no available track`() =
        runTest {
            // Arrange
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()

            // Act
            val result = useCase(FakeQueueSourceResolver(listOf(unsupported(10))), session, controller)(SHUFFLED_ALBUM)

            // Assert
            assertThat(result).isEqualTo(OperationResult.Failure(DomainError.EmptyPlayableQueue))
            assertThat(session.replaceCallCount).isEqualTo(0)
            assertThat(controller.saveListeningPointCallCount).isEqualTo(0)
            assertThat(controller.prepareAndPlayCallCount).isEqualTo(0)
        }

    @Test
    fun `follows the active mode when a track is chosen`() =
        runTest {
            // Arrange
            val controller = FakePlaybackController()
            val playContext = useCase(FakeQueueSourceResolver(listOf(available(10))), controller = controller)

            // Act
            playContext(PlayContextBuilder().withStartTrackId(10).build())

            // Assert
            assertThat(controller.startShuffled).isFalse()
        }

    @Test
    fun `queues the whole playlist and resumes its podcast when it is the track chosen`() =
        runTest {
            // Arrange (US-034 QA-12)
            val source = PlaybackSource.PlaylistRef(playlistId = 5)
            val resolver = FakeQueueSourceResolver(listOf(available(10), unsupported(20), podcast(30)))
            val session = FakeSessionRepository(resumeMarkers = mapOf(30L to 600_000L))
            val command = PlayContextBuilder().withSource(source).withStartTrackId(30).build()

            // Act
            useCase(resolver, session)(command)

            // Assert
            assertThat(resolver.receivedSource).isEqualTo(source)
            assertThat(session.replacedEntries!!.map { it.trackId }).containsExactly(10L, 20L, 30L).inOrder()
            assertThat(session.replacedStartPositionMs).isEqualTo(600_000L)
        }

    @Test
    fun `queues the whole tab from the track chosen and starts it from zero when its type is undefined`() =
        runTest {
            // Arrange (US-041 QA-06, QA-22)
            val source = PlaybackSource.Library(contentType = null, TrackSort.TITLE_ASC)
            val undefined = ResolvedTrackBuilder().withTrackId(20).withContentType(ContentType.UNKNOWN).build()
            val resolver = FakeQueueSourceResolver(listOf(available(10), undefined, podcast(30), unsupported(40)))
            val session = FakeSessionRepository(resumeMarkers = mapOf(20L to 5_000L, 30L to 600_000L))
            val command = PlayContextBuilder().withSource(source).withStartTrackId(20).build()

            // Act
            useCase(resolver, session)(command)

            // Assert
            assertThat(resolver.receivedSource).isEqualTo(source)
            assertThat(session.replacedEntries!!.map { it.trackId }).containsExactly(10L, 20L, 30L, 40L).inOrder()
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(1)
            assertThat(session.replacedStartPositionMs).isEqualTo(0L)
        }

    @Test
    fun `queues the whole genre or artist and resumes its podcast when it is the track chosen`() =
        runTest {
            // Arrange (US-045 QA-04, QA-17)
            val session = FakeSessionRepository(resumeMarkers = mapOf(30L to 600_000L))
            val resolver = FakeQueueSourceResolver(listOf(available(10), available(20), podcast(30), unsupported(60)))
            val playContext = useCase(resolver, session)

            // Act
            val received =
                GENRE_AND_ARTIST.map {
                    playContext(PlayContextBuilder().withSource(it).withStartTrackId(30).build())
                    resolver.receivedSource
                }

            // Assert
            assertThat(received).isEqualTo(GENRE_AND_ARTIST)
            assertThat(session.replacedEntries!!.map { it.trackId }).containsExactly(10L, 20L, 30L, 60L).inOrder()
            assertThat(session.replacedStartPlaybackPosition).isEqualTo(2)
            assertThat(session.replacedStartPositionMs).isEqualTo(600_000L)
        }

    @Test
    fun `starts a genre or an artist at an available track when it is shuffled`() =
        runTest {
            // Arrange (US-045 QA-06)
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()
            val playContext =
                useCase(FakeQueueSourceResolver(listOf(unsupported(60), available(10))), session, controller)

            // Act
            val starts =
                GENRE_AND_ARTIST.map {
                    playContext(PlayContextBuilder().withSource(it).withStartShuffled().build())
                    session.replacedStartPlaybackPosition
                }

            // Assert
            assertThat(starts).containsExactly(1, 1)
            assertThat(controller.startShuffled).isTrue()
        }

    @Test
    fun `keeps the session when no track of the genre or artist to shuffle is available`() =
        runTest {
            // Arrange (US-045 QA-10)
            val session = FakeSessionRepository()
            val controller = FakePlaybackController()
            val playContext = useCase(FakeQueueSourceResolver(listOf(unsupported(60))), session, controller)

            // Act
            val results =
                GENRE_AND_ARTIST.map { playContext(PlayContextBuilder().withSource(it).withStartShuffled().build()) }

            // Assert
            assertThat(results.distinct()).containsExactly(OperationResult.Failure(DomainError.EmptyPlayableQueue))
            assertThat(session.replaceCallCount).isEqualTo(0)
            assertThat(controller.prepareAndPlayCallCount).isEqualTo(0)
        }

    private companion object {
        const val SEED = 19
        val GENRE_AND_ARTIST =
            listOf(
                PlaybackSource.Genre(genreId = 4, TrackSort.TITLE_ASC),
                PlaybackSource.Artist(artistId = 5, TrackSort.TITLE_ASC),
            )
        val SHUFFLED_ALBUM = PlayContextBuilder().withStartShuffled().build()
    }
}
