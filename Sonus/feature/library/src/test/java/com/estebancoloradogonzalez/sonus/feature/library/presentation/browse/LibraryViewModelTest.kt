package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import app.cash.turbine.test
import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.error.DomainError
import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.BrowseQuery
import com.estebancoloradogonzalez.sonus.core.domain.model.ContentType
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.LibraryUpdateState
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackAvailability
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackView
import com.estebancoloradogonzalez.sonus.core.domain.result.OperationResult
import com.estebancoloradogonzalez.sonus.core.domain.usecase.BrowseCatalogUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.EnqueueUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListAlbumsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListArtistsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListGenresUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ListPlaylistsUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveCatalogEmptyUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.ObserveLibraryUpdateUseCase
import com.estebancoloradogonzalez.sonus.core.domain.usecase.PlayContextUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val browseCatalog = mockk<BrowseCatalogUseCase>()
    private val listGenres = mockk<ListGenresUseCase>()
    private val listArtists = mockk<ListArtistsUseCase>()
    private val listAlbums = mockk<ListAlbumsUseCase>()
    private val listPlaylists = mockk<ListPlaylistsUseCase>()
    private val playContext = mockk<PlayContextUseCase>()
    private val enqueue = mockk<EnqueueUseCase>()
    private val observeCatalogEmpty = mockk<ObserveCatalogEmptyUseCase>()
    private val observeLibraryUpdate = mockk<ObserveLibraryUpdateUseCase>()
    private val dispatcher = UnconfinedTestDispatcher()
    private val browseQueries = mutableListOf<BrowseQuery>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val genre = GenreView(id = 10, name = "Rock", trackCount = 3)
    private val artist = ArtistView(id = 20, name = "Queen", trackCount = 12)
    private val album =
        AlbumView(
            id = 30,
            name = "Opera",
            artistId = 20,
            artistName = "Queen",
            artworkUri = "content://track/40",
            artworkFileLastModifiedMs = 1,
            trackCount = 12,
        )
    private val playlist = PlaylistViewBuilder().build()
    private val track =
        TrackView(
            id = 40,
            uri = "content://track/40",
            title = "Bohemian Rhapsody",
            artistId = 20,
            artistName = "Queen",
            albumId = 30,
            albumName = "Opera",
            genreId = 10,
            genreName = "Rock",
            contentType = ContentType.MUSIC,
            trackNumber = 1,
            durationMs = 1000,
            hasEmbeddedArtwork = true,
            availability = TrackAvailability.AVAILABLE,
            fileLastModifiedMs = 1,
        )

    private fun viewModel(
        catalogEmpty: Boolean = false,
        update: LibraryUpdateState = LibraryUpdateState(),
    ): LibraryViewModel {
        every { browseCatalog(capture(browseQueries)) } returns flowOf(listOf(track))
        every { listGenres(any()) } returns flowOf(listOf(genre))
        every { listArtists(any(), any()) } returns flowOf(listOf(artist))
        every { listAlbums(any(), any()) } returns flowOf(listOf(album))
        every { listPlaylists() } returns flowOf(listOf(playlist))
        every { observeCatalogEmpty() } returns flowOf(catalogEmpty)
        every { observeLibraryUpdate() } returns MutableStateFlow(update)
        val queue = QueueUseCases(playContext, enqueue)
        val dimensions = DimensionUseCases(listGenres, listArtists, listAlbums, listPlaylists)
        return LibraryViewModel(browseCatalog, dimensions, queue, observeCatalogEmpty, observeLibraryUpdate)
    }

    private fun TestScope.keepSubscribed(viewModel: LibraryViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `starts on the tab of every track when Sonus opens`() =
        runTest {
            // Arrange
            val vm = viewModel()

            // Act
            keepSubscribed(vm)

            // Assert (US-041 Scenario 1)
            assertThat(vm.uiState.value.selectedDimension).isEqualTo(BrowseDimension.ALL)
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Tracks(listOf(track), ALL_TRACKS))
            assertThat(browseQueries).containsExactly(BrowseQuery())
            assertThat(vm.uiState.value.isLoading).isFalse()
        }

    @Test
    fun `switches dimension to music tracks`() =
        runTest {
            // Arrange
            val vm = viewModel()
            keepSubscribed(vm)

            // Act (Esc 2)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.MUSIC))

            // Assert
            assertThat(vm.uiState.value.selectedDimension).isEqualTo(BrowseDimension.MUSIC)
            assertThat(vm.uiState.value.content)
                .isEqualTo(
                    LibraryContent.Tracks(
                        listOf(track),
                        PlaybackSource.Library(ContentType.MUSIC, TrackSort.TITLE_ASC),
                    ),
                )
        }

    @Test
    fun `lists the playlists when their tab is selected whatever the sort is`() =
        runTest {
            // Arrange (US-032 RN-04)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))

            // Act
            vm.onCommand(LibraryCommand.SetSort(TrackSort.TITLE_DESC))

            // Assert
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Playlists(listOf(playlist)))
            assertThat(vm.uiState.value.canCreatePlaylist).isTrue()
        }

    @Test
    fun `finds tracks of the whole library when searching in the playlists tab`() =
        runTest(dispatcher) {
            // Arrange (US-032 RN-08)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))

            // Act
            vm.onCommand(LibraryCommand.SetTextFilter("soledad"))
            advanceUntilIdle()

            // Assert
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Tracks(listOf(track), source = null))
            assertThat(vm.uiState.value.canCreatePlaylist).isFalse()
            assertThat(browseQueries.last()).isEqualTo(BrowseQuery(textFilter = "soledad"))
        }

    @Test
    fun `lists the playlists again when the search in their tab is cleared`() =
        runTest(dispatcher) {
            // Arrange (US-032 RN-08)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))
            vm.onCommand(LibraryCommand.SetTextFilter("soledad"))
            advanceUntilIdle()

            // Act
            vm.onCommand(LibraryCommand.ClearTextFilter)
            advanceUntilIdle()

            // Assert
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Playlists(listOf(playlist)))
            assertThat(vm.uiState.value.canCreatePlaylist).isTrue()
        }

    @Test
    fun `drills into a genre and navigates back up`() =
        runTest {
            // Arrange
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.GENRES))

            // Act (Esc 4) — open a genre
            vm.onCommand(LibraryCommand.OpenGenre(genre))

            // Assert — pushed the artist level
            assertThat(vm.uiState.value.canNavigateUp).isTrue()
            assertThat(vm.uiState.value.currentNode).isEqualTo(LibraryNode.GenreArtists(10, "Rock"))
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Artists(listOf(artist)))

            // Act — navigate up
            vm.onCommand(LibraryCommand.NavigateUp)

            // Assert — back at the root dimension
            assertThat(vm.uiState.value.canNavigateUp).isFalse()
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Genres(listOf(genre)))
        }

    @Test
    fun `drills genre to artist to album to tracks`() =
        runTest {
            // Arrange
            val vm = viewModel()
            keepSubscribed(vm)

            // Act (Esc 4/5/6)
            vm.onCommand(LibraryCommand.OpenGenre(genre))
            vm.onCommand(LibraryCommand.OpenArtist(artist))
            vm.onCommand(LibraryCommand.OpenAlbum(album))

            // Assert — three levels deep showing the album tracks
            assertThat(vm.uiState.value.backStack).hasSize(4)
            assertThat(vm.uiState.value.currentNode).isEqualTo(LibraryNode.AlbumTracks(30, "Opera"))
            assertThat(vm.uiState.value.content)
                .isEqualTo(LibraryContent.Tracks(listOf(track), PlaybackSource.Album(30)))
        }

    @Test
    fun `exposes the empty catalog signal`() =
        runTest {
            // Arrange (Esc 10)
            val vm = viewModel(catalogEmpty = true)

            // Act
            keepSubscribed(vm)

            // Assert
            assertThat(vm.uiState.value.isCatalogEmpty).isTrue()
        }

    @Test
    fun `starts with an empty inactive text filter`() =
        runTest(dispatcher) {
            // Arrange (US-011 Esc 6)
            val vm = viewModel()

            // Act
            keepSubscribed(vm)

            // Assert — empty field on entry, unfiltered content
            assertThat(vm.uiState.value.textFilter).isEmpty()
            assertThat(vm.uiState.value.isSearchActive).isFalse()
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Tracks(listOf(track), ALL_TRACKS))
        }

    @Test
    fun `applies the debounced text filter producing a filtered track list`() =
        runTest(dispatcher) {
            // Arrange (US-011 Esc 1)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.GENRES))

            // Act — type a term and let the debounce elapse
            vm.onCommand(LibraryCommand.SetTextFilter("Bohemian"))
            advanceUntilIdle()

            // Assert — the field updates, content becomes a track list, the query carries the term
            assertThat(vm.uiState.value.textFilter).isEqualTo("Bohemian")
            assertThat(vm.uiState.value.isSearchActive).isTrue()
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Tracks(listOf(track), source = null))
            assertThat(browseQueries.last()).isEqualTo(BrowseQuery(textFilter = "Bohemian", isDefinedOnly = true))
        }

    @Test
    fun `clearing the text filter restores the unfiltered view`() =
        runTest(dispatcher) {
            // Arrange (US-011 Esc 3)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.GENRES))
            vm.onCommand(LibraryCommand.SetTextFilter("Bohemian"))
            advanceUntilIdle()

            // Act
            vm.onCommand(LibraryCommand.ClearTextFilter)
            advanceUntilIdle()

            // Assert — back to the dimension content with no active filter
            assertThat(vm.uiState.value.textFilter).isEmpty()
            assertThat(vm.uiState.value.isSearchActive).isFalse()
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Genres(listOf(genre)))
        }

    @Test
    fun `intersects the text filter with the active dimension`() =
        runTest(dispatcher) {
            // Arrange (US-011 Esc 4)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.MUSIC))

            // Act
            vm.onCommand(LibraryCommand.SetTextFilter("Queen"))
            advanceUntilIdle()

            // Assert — the query intersects the MUSIC content type with the term
            assertThat(browseQueries.last())
                .isEqualTo(BrowseQuery(contentType = ContentType.MUSIC, textFilter = "Queen"))
        }

    @Test
    fun `coalesces rapid keystrokes into a single filtered query`() =
        runTest(dispatcher) {
            // Arrange (US-011 Esc 5 / contract §4.1)
            val vm = viewModel()
            keepSubscribed(vm)

            // Act — three keystrokes closer together than the debounce window
            vm.onCommand(LibraryCommand.SetTextFilter("B"))
            advanceTimeBy(100)
            vm.onCommand(LibraryCommand.SetTextFilter("Bo"))
            advanceTimeBy(100)
            vm.onCommand(LibraryCommand.SetTextFilter("Boh"))
            advanceUntilIdle()

            // Assert — only the final term reached the catalog query (no per-keystroke queries)
            assertThat(browseQueries.mapNotNull { it.textFilter }).containsExactly("Boh")
        }

    @Test
    fun `starts with the default title-ascending sort`() =
        runTest {
            // Arrange (US-012 Esc 1)
            val vm = viewModel()

            // Act
            keepSubscribed(vm)

            // Assert — TITLE_ASC is the default criterion of the BrowseQuery
            assertThat(vm.uiState.value.activeSort).isEqualTo(TrackSort.TITLE_ASC)
        }

    @Test
    fun `applies the selected sort to the flat track query`() =
        runTest {
            // Arrange (US-012 Esc 2) — a flat track list (MUSIC dimension)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.MUSIC))

            // Act
            vm.onCommand(LibraryCommand.SetSort(TrackSort.ARTIST_ASC))

            // Assert — the criterion is active and forwarded on the query
            assertThat(vm.uiState.value.activeSort).isEqualTo(TrackSort.ARTIST_ASC)
            assertThat(browseQueries.last())
                .isEqualTo(BrowseQuery(contentType = ContentType.MUSIC, sort = TrackSort.ARTIST_ASC))
        }

    @Test
    fun `changing the sort keeps the active text filter`() =
        runTest(dispatcher) {
            // Arrange (US-012 Esc 6) — an active text filter over MUSIC
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.MUSIC))
            vm.onCommand(LibraryCommand.SetTextFilter("Queen"))
            advanceUntilIdle()

            // Act — reorder without touching the search field
            vm.onCommand(LibraryCommand.SetSort(TrackSort.ALBUM_ASC))
            advanceUntilIdle()

            // Assert — the term survives and both criteria travel on the query
            assertThat(vm.uiState.value.textFilter).isEqualTo("Queen")
            assertThat(browseQueries.last())
                .isEqualTo(
                    BrowseQuery(contentType = ContentType.MUSIC, textFilter = "Queen", sort = TrackSort.ALBUM_ASC),
                )
        }

    @Test
    fun `keeps the sort criterion when switching dimension`() =
        runTest {
            // Arrange (US-012) — pick a criterion on one dimension
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SetSort(TrackSort.DATE_ADDED_DESC))

            // Act — switch to another flat dimension
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PODCASTS))

            // Assert — the criterion persists and applies to the new query
            assertThat(vm.uiState.value.activeSort).isEqualTo(TrackSort.DATE_ADDED_DESC)
            assertThat(browseQueries.last())
                .isEqualTo(BrowseQuery(contentType = ContentType.PODCAST, sort = TrackSort.DATE_ADDED_DESC))
        }

    @Test
    fun `emits NavigateToPlayer when playing a track from an album succeeds`() =
        runTest(dispatcher) {
            // Arrange (US-013 Escenario 1)
            val vm = viewModel()
            keepSubscribed(vm)
            coEvery { playContext(any()) } returns OperationResult.Success(Unit)

            // Act + Assert
            vm.events.test {
                vm.onCommand(LibraryCommand.PlayTrack(trackId = 40, PlaybackSource.Album(30)))
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.NavigateToPlayer)
            }
        }

    @Test
    fun `emits PlaybackUnavailable when the album has no playable track`() =
        runTest(dispatcher) {
            // Arrange (US-013 Escenario 9)
            val vm = viewModel()
            keepSubscribed(vm)
            coEvery { playContext(any()) } returns OperationResult.Failure(DomainError.EmptyPlayableQueue)

            // Act + Assert
            vm.events.test {
                vm.onCommand(LibraryCommand.PlayTrack(trackId = 40, PlaybackSource.Album(30)))
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.PlaybackUnavailable)
            }
        }

    @Test
    fun `plays the whole album shuffled when it is requested during a search`() =
        runTest(dispatcher) {
            // Arrange
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SetTextFilter("zzz"))
            coEvery { playContext(any()) } returns OperationResult.Success(Unit)

            vm.events.test {
                // Act
                vm.onCommand(LibraryCommand.Shuffle(PlaybackSource.Album(30)))

                // Assert
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.NavigateToPlayer)
                coVerify(exactly = 1) {
                    playContext(PlayerCommand.PlayContext(PlaybackSource.Album(30), null, startShuffled = true))
                }
            }
        }

    @Test
    fun `emits PlaybackUnavailable when the album to shuffle has no playable track`() =
        runTest(dispatcher) {
            // Arrange
            val vm = viewModel()
            keepSubscribed(vm)
            coEvery { playContext(any()) } returns OperationResult.Failure(DomainError.EmptyPlayableQueue)

            vm.events.test {
                // Act
                vm.onCommand(LibraryCommand.Shuffle(PlaybackSource.Album(30)))

                // Assert
                assertThat(awaitItem()).isEqualTo(LibraryUiEvent.PlaybackUnavailable)
            }
        }

    @Test
    fun `adds the track and keeps the list when it is enqueued`() =
        runTest(dispatcher) {
            // Arrange
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.MUSIC))
            vm.onCommand(LibraryCommand.SetSort(TrackSort.TITLE_DESC))
            val before = vm.uiState.value
            coEvery { enqueue(any()) } returns OperationResult.Success(Unit)

            vm.events.test {
                // Act
                EnqueueMode.entries.forEach { vm.onCommand(LibraryCommand.Enqueue(trackId = 40, it)) }

                // Assert
                assertThat(List(2) { awaitItem() })
                    .containsExactlyElementsIn(EnqueueMode.entries.map(LibraryUiEvent::TrackEnqueued))
                    .inOrder()
                EnqueueMode.entries.forEach { coVerify(exactly = 1) { enqueue(PlayerCommand.Enqueue(40, it)) } }
                assertThat(vm.uiState.value).isEqualTo(before)
            }
        }

    @Test
    fun `tells why when the track cannot be enqueued`() =
        runTest(dispatcher) {
            // Arrange
            val vm = viewModel()
            coEvery { enqueue(any()) } returnsMany
                listOf(DomainError.NoActiveSession, DomainError.EntityNotFound("track", 40))
                    .map { OperationResult.Failure(it) }

            vm.events.test {
                // Act
                repeat(2) { vm.onCommand(LibraryCommand.Enqueue(trackId = 40, EnqueueMode.APPEND)) }

                // Assert
                assertThat(List(2) { awaitItem() })
                    .containsExactly(LibraryUiEvent.EnqueueWithoutSession, LibraryUiEvent.TrackMissing)
                    .inOrder()
            }
        }

    @Test
    fun `waits for the new queue when a track is enqueued right after playing an album`() =
        runTest(dispatcher) {
            // Arrange
            val vm = viewModel()
            val saved = CompletableDeferred<Unit>()
            val orders = mutableListOf<String>()
            coEvery { playContext(any()) } coAnswers {
                saved.await()
                orders += "play"
                OperationResult.Success(Unit)
            }
            coEvery { enqueue(any()) } coAnswers {
                orders += "enqueue"
                OperationResult.Success(Unit)
            }

            vm.events.test {
                // Act
                vm.onCommand(LibraryCommand.PlayTrack(trackId = 40, PlaybackSource.Album(30)))
                vm.onCommand(LibraryCommand.Enqueue(trackId = 40, EnqueueMode.APPEND))
                saved.complete(Unit)

                // Assert
                assertThat(List(2) { awaitItem() })
                    .containsExactly(
                        LibraryUiEvent.NavigateToPlayer,
                        LibraryUiEvent.TrackEnqueued(EnqueueMode.APPEND),
                    ).inOrder()
                assertThat(orders).containsExactly("play", "enqueue").inOrder()
            }
        }

    @Test
    fun `does not apply the global sort to a single album view`() =
        runTest {
            // Arrange (US-012 scope / US-010 Esc 6) — a criterion is active
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SetSort(TrackSort.ARTIST_ASC))

            // Act — drill into a concrete album
            vm.onCommand(LibraryCommand.OpenGenre(genre))
            vm.onCommand(LibraryCommand.OpenArtist(artist))
            vm.onCommand(LibraryCommand.OpenAlbum(album))

            // Assert — the album query keeps the default sort (data layer orders by track number)
            assertThat(browseQueries.last()).isEqualTo(BrowseQuery(albumId = 30))
        }

    @Test
    fun `shows the tracks of the playlist without the sort when it is opened`() =
        runTest {
            // Arrange (US-034 QA-09)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))

            // Act
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))
            val opened = vm.uiState.value
            vm.onCommand(LibraryCommand.NavigateUp)
            val back = vm.uiState.value

            // Assert
            assertThat(opened.currentNode).isEqualTo(LibraryNode.PlaylistTracks(50, "Soledad"))
            assertThat(opened.content)
                .isEqualTo(LibraryContent.PlaylistTracks(50, listOf(track), isPlaylistEmpty = false))
            assertThat(back.content).isEqualTo(LibraryContent.Playlists(listOf(playlist)))
        }

    @Test
    fun `searches only in the playlist and still knows that it has tracks when none matches`() =
        runTest {
            // Arrange (US-034 QA-15)
            val vm = viewModel()
            every { browseCatalog(BrowseQuery(playlistId = 50, textFilter = "xyz")) } returns flowOf(emptyList())
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))

            // Act
            vm.onCommand(LibraryCommand.SetTextFilter("xyz"))
            advanceUntilIdle()

            // Assert
            assertThat(vm.uiState.value.content)
                .isEqualTo(foundInPlaylist())
        }

    @Test
    fun `keeps the text and finds tracks of the whole library when leaving a playlist during a search`() =
        runTest {
            // Arrange (US-034 QA-15)
            val vm = viewModel()
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))
            vm.onCommand(LibraryCommand.SetTextFilter("zeta"))
            advanceUntilIdle()

            // Act
            vm.onCommand(LibraryCommand.NavigateUp)
            advanceUntilIdle()

            // Assert
            assertThat(vm.uiState.value.textFilter).isEqualTo("zeta")
            assertThat(vm.uiState.value.content).isEqualTo(LibraryContent.Tracks(listOf(track), source = null))
            assertThat(browseQueries.last()).isEqualTo(BrowseQuery(textFilter = "zeta"))
        }

    @Test
    fun `plays the whole playlist when a track is tapped or it is shuffled`() =
        runTest {
            // Arrange (US-034 QA-11, QA-13)
            coEvery { playContext(any()) } returns OperationResult.Success(Unit)
            val vm = viewModel()
            val source = PlaybackSource.PlaylistRef(50)

            vm.events.test {
                // Act
                vm.onCommand(LibraryCommand.PlayTrack(trackId = 40, source))
                vm.onCommand(LibraryCommand.Shuffle(source))
                val events = listOf(awaitItem(), awaitItem())

                // Assert
                assertThat(events.distinct()).containsExactly(LibraryUiEvent.NavigateToPlayer)
                coVerify(exactly = 1) { playContext(PlayerCommand.PlayContext(source, startTrackId = 40)) }
                coVerify(exactly = 1) {
                    playContext(PlayerCommand.PlayContext(source, startTrackId = null, startShuffled = true))
                }
            }
        }

    @Test
    fun `follows the tracks of the playlist until it is empty when they are removed`() =
        runTest {
            // Arrange (US-035 QA-01, QA-02)
            val other = track.copy(id = 41)
            val tracks = MutableStateFlow(listOf(track, other))
            val vm = viewModel()
            every { browseCatalog(BrowseQuery(playlistId = 50)) } returns tracks
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))

            // Act
            tracks.value = listOf(other)
            val withOne = vm.uiState.value
            tracks.value = emptyList()
            val withNone = vm.uiState.value

            // Assert
            assertThat(withOne.content)
                .isEqualTo(LibraryContent.PlaylistTracks(50, listOf(other), isPlaylistEmpty = false))
            assertThat(withNone.content)
                .isEqualTo(LibraryContent.PlaylistTracks(50, emptyList(), isPlaylistEmpty = true))
            assertThat(listOf(withOne.shuffleSource, withNone.shuffleSource))
                .containsExactly(PlaybackSource.PlaylistRef(50), null)
                .inOrder()
            assertThat(withNone.isContentPending).isFalse()
        }

    @Test
    fun `keeps the text and the other matches when a track found in the playlist is removed`() =
        runTest {
            // Arrange (US-035 QA-04)
            val other = track.copy(id = 41)
            val found = MutableStateFlow(listOf(track, other))
            val vm = viewModel()
            every { browseCatalog(BrowseQuery(playlistId = 50, textFilter = "zeta")) } returns found
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))
            vm.onCommand(LibraryCommand.SetTextFilter("zeta"))
            advanceUntilIdle()

            // Act
            found.value = listOf(other)
            val withOne = vm.uiState.value
            found.value = emptyList()
            val withNone = vm.uiState.value

            // Assert
            assertThat(listOf(withOne, withNone).map { it.textFilter }.distinct()).containsExactly("zeta")
            assertThat(withOne.content)
                .isEqualTo(foundInPlaylist(other))
            assertThat(withNone.content)
                .isEqualTo(foundInPlaylist())
            assertThat(withNone.shuffleSource).isEqualTo(PlaybackSource.PlaylistRef(50))
        }

    /** What a search finds in the playlist, which has tracks. */
    private fun foundInPlaylist(vararg tracks: TrackView) =
        LibraryContent.PlaylistTracks(50, tracks.toList(), isPlaylistEmpty = false, isSearchResult = true)

    @Test
    fun `lets reorder the playlist only when all of its tracks are seen`() =
        runTest {
            // Arrange (US-036 QA-05)
            val other = track.copy(id = 41)
            val vm = viewModel()
            every { browseCatalog(BrowseQuery(playlistId = 50)) } returns flowOf(listOf(track, other))
            every { browseCatalog(BrowseQuery(playlistId = 50, textFilter = "zeta")) } returns
                flowOf(listOf(track, other))
            keepSubscribed(vm)
            vm.onCommand(LibraryCommand.SelectDimension(BrowseDimension.PLAYLISTS))
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))

            // Act
            val opened = vm.uiState.value
            vm.onCommand(LibraryCommand.SetTextFilter("zeta"))
            val typed = vm.uiState.value
            advanceUntilIdle()
            val found = vm.uiState.value
            vm.onCommand(LibraryCommand.ClearTextFilter)
            advanceUntilIdle()
            val cleared = vm.uiState.value

            // Assert
            assertThat(listOf(opened, typed, found, cleared).map { it.reorderablePlaylist != null })
                .containsExactly(true, false, false, true)
                .inOrder()
        }

    @Test
    fun `does not let reorder when the list of a cleared search is still shown`() {
        // Arrange (US-036 QA-05)
        val opened = listOf(LibraryNode.Root(BrowseDimension.PLAYLISTS), LibraryNode.PlaylistTracks(50, "Soledad"))
        val state = LibraryUiState(opened, foundInPlaylist(track, track.copy(id = 41)), isLoading = false)

        // Act
        val reorderable = state.reorderablePlaylist

        // Assert
        assertThat(reorderable).isNull()
    }

    @Test
    fun `does not let reorder when there is a single track or the list is not the one of a playlist`() =
        runTest {
            // Arrange (US-036 QA-05)
            val vm = viewModel()
            keepSubscribed(vm)
            val states = mutableListOf<LibraryUiState>()

            // Act
            listOf(BrowseDimension.MUSIC, BrowseDimension.PODCASTS, BrowseDimension.PLAYLISTS).forEach {
                vm.onCommand(LibraryCommand.SelectDimension(it))
                states += vm.uiState.value
            }
            vm.onCommand(LibraryCommand.OpenPlaylist(playlist))
            states += vm.uiState.value

            // Assert
            assertThat(states.mapNotNull { it.reorderablePlaylist }).isEmpty()
        }

    @Test
    fun `tells that it is being updated when it is empty`() =
        runTest {
            // Arrange (US-044 Scenario 5)
            val vm = viewModel(catalogEmpty = true, update = LibraryUpdateState(isWorking = true))

            // Act
            keepSubscribed(vm)

            // Assert
            assertThat(vm.uiState.value.isUpdating).isTrue()
        }

    @Test
    fun `says nothing of the update when it has tracks`() =
        runTest {
            // Arrange (US-044 RN-05)
            val vm = viewModel(update = LibraryUpdateState(isWorking = true))

            // Act
            keepSubscribed(vm)

            // Assert
            assertThat(vm.uiState.value.isUpdating).isFalse()
        }

    private companion object {
        val ALL_TRACKS = PlaybackSource.Library(contentType = null, TrackSort.TITLE_ASC)
    }
}
