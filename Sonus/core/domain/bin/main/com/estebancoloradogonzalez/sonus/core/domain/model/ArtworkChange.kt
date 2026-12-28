package com.estebancoloradogonzalez.sonus.core.domain.model

/** What to do with the images that an audio file carries, always with all of them at once (US-043 RN-05). */
sealed interface ArtworkChange {
    /** Leaves [image] as the only one. */
    data class Replace(val image: PreparedArtwork) : ArtworkChange

    data object Remove : ArtworkChange
}
