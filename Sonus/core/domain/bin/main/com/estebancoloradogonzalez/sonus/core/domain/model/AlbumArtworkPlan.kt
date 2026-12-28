package com.estebancoloradogonzalez.sonus.core.domain.model

/** What changing the artwork of an album does with each of its tracks, in the order of the album (US-043 RN-08). */
data class AlbumArtworkPlan(
    val entries: List<AlbumArtworkEntry>,
) {
    /** The tracks that are going to be changed. */
    val targets: List<AlbumArtworkEntry> = entries.filter { it.exclusion == null }

    /** The track that is left out because it is in the player (RN-11), or `null` when none is. */
    val trackInPlayer: AlbumArtworkEntry? = entries.firstOrNull { it.exclusion == UnchangedReason.IN_PLAYER }
}

/**
 * Plan for these tracks of an album. When [isRemoval], the ones without artwork have nothing to do in it.
 * [trackInPlayerId] is the current track, and [editableUris] the files whose format admits changes.
 */
fun List<TrackView>.toArtworkPlan(
    isRemoval: Boolean,
    trackInPlayerId: TrackId?,
    editableUris: Set<String>,
): AlbumArtworkPlan =
    AlbumArtworkPlan(
        filter { !isRemoval || it.hasEmbeddedArtwork }.map { track ->
            val exclusion =
                when {
                    track.id == trackInPlayerId -> UnchangedReason.IN_PLAYER
                    track.availability != TrackAvailability.AVAILABLE -> UnchangedReason.UNPLAYABLE
                    track.uri !in editableUris -> UnchangedReason.FORMAT_NOT_EDITABLE
                    else -> null
                }
            AlbumArtworkEntry(track.id, track.title, exclusion)
        },
    )
