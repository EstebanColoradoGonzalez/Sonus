package com.estebancoloradogonzalez.sonus.feature.library.presentation.browse

import com.estebancoloradogonzalez.sonus.core.domain.model.AlbumView
import com.estebancoloradogonzalez.sonus.core.domain.model.ArtistView
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode
import com.estebancoloradogonzalez.sonus.core.domain.model.GenreView
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackSort

/** Navigation intents of the Listener over the library screen (channel C1, US-010/US-011). */
sealed interface LibraryCommand {
    data class SelectDimension(val dimension: BrowseDimension) : LibraryCommand

    data class OpenGenre(val genre: GenreView) : LibraryCommand

    data class OpenArtist(val artist: ArtistView) : LibraryCommand

    data class OpenAlbum(val album: AlbumView) : LibraryCommand

    data object NavigateUp : LibraryCommand

    /** Updates the free-text filter as the Listener types (US-011, debounced downstream). */
    data class SetTextFilter(val query: String) : LibraryCommand

    /** Clears the free-text filter, restoring the unfiltered catalog view (US-011 Escenario 3). */
    data object ClearTextFilter : LibraryCommand

    /** Sets the active sort criterion of the flat track list (US-012, applied immediately). */
    data class SetSort(val sort: TrackSort) : LibraryCommand

    /**
     * Plays a track tapped inside an album view: builds the queue from the album context and starts
     * from the tapped track (US-013 `TRG-PLAY-01`, Escenario 1).
     */
    data class PlayTrack(val trackId: Long, val albumId: Long) : LibraryCommand

    /** Plays the whole album shuffled, whatever the search shows (US-019 `TRG-PLAY-01`, Scenario 4 / RN-10). */
    data class ShuffleAlbum(val albumId: Long) : LibraryCommand

    /** Adds a track of any list to the active queue (US-020 `TRG-QUEUE-01`). */
    data class Enqueue(val trackId: Long, val mode: EnqueueMode) : LibraryCommand
}
