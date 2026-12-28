package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaylistView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort

/** Navigation intents of the Listener over the library screen (channel C1, US-010/US-011). */
sealed interface LibraryCommand {
    data class SelectDimension(val dimension: BrowseDimension) : LibraryCommand

    data class OpenGenre(val genre: GenreView) : LibraryCommand

    data class OpenArtist(val artist: ArtistView) : LibraryCommand

    data class OpenAlbum(val album: AlbumView) : LibraryCommand

    /** Shows the tracks of a playlist (US-034 Scenario 8). */
    data class OpenPlaylist(val playlist: PlaylistView) : LibraryCommand

    data object NavigateUp : LibraryCommand

    /** Updates the free-text filter as the Listener types (US-011, debounced downstream). */
    data class SetTextFilter(val query: String) : LibraryCommand

    /** Clears the free-text filter, restoring the unfiltered catalog view (US-011 Escenario 3). */
    data object ClearTextFilter : LibraryCommand

    /** Sets the active sort criterion of the flat track list (US-012, applied immediately). */
    data class SetSort(val sort: TrackSort) : LibraryCommand

    /**
     * Plays a track tapped inside an album, a playlist or a tab of tracks: builds the queue from the whole [source]
     * and starts from the tapped track (US-013 `TRG-PLAY-01`, Scenario 1; US-034 Scenario 10; US-041 Scenario 5).
     */
    data class PlayTrack(val trackId: Long, val source: PlaybackSource) : LibraryCommand

    /** Plays the whole [source] shuffled, whatever the search shows (US-019 `TRG-PLAY-01`, Scenario 4 / RN-10). */
    data class Shuffle(val source: PlaybackSource) : LibraryCommand

    /** Adds a track of any list to the active queue (US-020 `TRG-QUEUE-01`). */
    data class Enqueue(val trackId: Long, val mode: EnqueueMode) : LibraryCommand
}
