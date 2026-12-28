package com.estebancoloradogonzalez.sonus.feature.library.presentation.artwork

/** Intentions of the Listener over the artwork of an album (channel C1, US-043). */
sealed interface AlbumArtworkCommand {
    /** The library shows the tracks of [albumId], or `null` when it shows anything else. */
    data class ShowAlbum(val albumId: Long?) : AlbumArtworkCommand

    /** Asks for an image, if there is any track to put it in. */
    data object ChooseImage : AlbumArtworkCommand

    /** The image at [uri] was chosen, and it is asked to confirm it. */
    data class UseImage(val uri: String) : AlbumArtworkCommand

    /** Asks to confirm that the artwork is removed. */
    data object Remove : AlbumArtworkCommand

    data object Confirm : AlbumArtworkCommand

    data object Cancel : AlbumArtworkCommand

    /** Leaves the rest of the tracks as they are (Scenario 7). */
    data object Stop : AlbumArtworkCommand

    /** The tracks that were not changed have been seen. */
    data object DismissResult : AlbumArtworkCommand
}
