package com.estebancoloradogonzalez.sonus.core.domain.model

/** How changing the artwork of an album ended: [changed] tracks of the [total] that were going to be changed. */
data class AlbumArtworkReport(
    val isRemoval: Boolean,
    val changed: Int,
    val total: Int,
    val unchanged: List<UnchangedTrack>,
) {
    /** There is nothing to explain to the Listener. */
    val isComplete: Boolean
        get() = unchanged.isEmpty()
}
