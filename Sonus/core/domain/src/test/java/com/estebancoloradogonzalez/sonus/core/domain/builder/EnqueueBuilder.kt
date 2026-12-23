package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.EnqueueMode

/** Test Data Builder for [PlayerCommand.Enqueue]: a track to play next by default. */
class EnqueueBuilder {
    private var trackId: Long = 40
    private var mode: EnqueueMode = EnqueueMode.PLAY_NEXT

    fun withTrackId(trackId: Long) = apply { this.trackId = trackId }

    fun withMode(mode: EnqueueMode) = apply { this.mode = mode }

    fun build(): PlayerCommand.Enqueue = PlayerCommand.Enqueue(trackId, mode)
}
