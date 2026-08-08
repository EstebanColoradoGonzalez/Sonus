package com.estebancoloradogonzalez.sonus.core.domain.fake

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack
import com.estebancoloradogonzalez.sonus.core.domain.port.QueueSourceResolver

/**
 * In-memory [QueueSourceResolver] returning a preconfigured context and recording the source it was
 * asked to resolve (fakes over mocks for ports — coding-standards §5.3). Holds no resolution rule.
 */
class FakeQueueSourceResolver(
    private val tracks: List<ResolvedTrack> = emptyList(),
) : QueueSourceResolver {
    var receivedSource: PlaybackSource? = null

    override suspend fun resolve(source: PlaybackSource): List<ResolvedTrack> {
        receivedSource = source
        return tracks
    }
}
