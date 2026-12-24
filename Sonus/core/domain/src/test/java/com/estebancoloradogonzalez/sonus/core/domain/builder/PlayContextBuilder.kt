package com.estebancoloradogonzalez.sonus.core.domain.builder

import com.estebancoloradogonzalez.sonus.core.domain.command.PlayerCommand
import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource

/** Test Data Builder for [PlayerCommand.PlayContext]: a whole album from its first track by default. */
class PlayContextBuilder {
    private var source: PlaybackSource = PlaybackSource.Album(albumId = 7)
    private var startTrackId: Long? = null
    private var startShuffled: Boolean = false

    fun withSource(source: PlaybackSource) = apply { this.source = source }

    fun withStartTrackId(startTrackId: Long) = apply { this.startTrackId = startTrackId }

    fun withStartShuffled() = apply { this.startShuffled = true }

    fun build(): PlayerCommand.PlayContext = PlayerCommand.PlayContext(source, startTrackId, startShuffled)
}
