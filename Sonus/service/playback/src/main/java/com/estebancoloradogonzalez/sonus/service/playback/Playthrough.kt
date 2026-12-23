package com.estebancoloradogonzalez.sonus.service.playback

import com.estebancoloradogonzalez.sonus.core.domain.model.QueueMove
import com.estebancoloradogonzalez.sonus.core.domain.model.QueueRemoval

/** One run of the track at queue position [index]; restarting the track is another run, with another [id]. */
data class Playthrough(
    val id: Long,
    val index: Int,
) {
    /** The same run after [removal], or `null` when its track is the one removed. */
    fun relocatedBy(removal: QueueRemoval): Playthrough? = removal.relocate(index)?.let { copy(index = it) }

    /** The same run after [move]. */
    fun relocatedBy(move: QueueMove): Playthrough = copy(index = move.relocate(index))
}
