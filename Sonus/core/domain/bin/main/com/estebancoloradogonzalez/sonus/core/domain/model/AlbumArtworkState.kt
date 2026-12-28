package com.estebancoloradogonzalez.sonus.core.domain.model

/** Whether the artwork of an album is being changed (US-043 Scenario 4). */
sealed interface AlbumArtworkState {
    data object Idle : AlbumArtworkState

    /** The track in the place [current] of the [total] is being saved. When [isStopping], it is the last one. */
    data class Saving(
        val current: Int,
        val total: Int,
        val isStopping: Boolean = false,
    ) : AlbumArtworkState

    /** It ended, and the Listener has not seen it yet. */
    data class Finished(val report: AlbumArtworkReport) : AlbumArtworkState
}
