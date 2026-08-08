package com.estebancoloradogonzalez.sonus.core.domain.command

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.TrackId

/**
 * Transport intentions of the Listener over the Playback Engine (C1/C3, interfaces_contract §2.3).
 * `sealed` so the dispatch is exhaustive (`when` without `else`). Only the subtype required so far is
 * declared; the hierarchy grows story by story (play/pause, next/prev, seek, stop, repeat, shuffle,
 * enqueue… arrive in US-014+).
 */
sealed interface PlayerCommand {
    /**
     * Build the Playback Queue from a [source] and start playing from [startTrackId] (`TRG-PLAY-01`).
     * [startTrackId] `null` means the first track of the context. [startShuffled] is carried for
     * contract fidelity; reversible shuffle is implemented in US-019, so Slice A only honors `false`.
     */
    data class PlayContext(
        val source: PlaybackSource,
        val startTrackId: TrackId?,
        val startShuffled: Boolean = false,
    ) : PlayerCommand
}
