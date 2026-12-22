package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.PlaybackSource
import com.estebancoloradogonzalez.sonus.core.domain.model.ResolvedTrack

/**
 * Resolves the tracks of a [PlaybackSource] in its base sequential order (`TRG-PLAY-01`, [RF-08]).
 * Implemented in `:core:data` over the indexed catalog tables (`[F-1]`). Returns every track of the
 * context — including `UNSUPPORTED` — so the queue is complete; `MISSING` tracks are excluded
 * (Invariant 2). An empty list means the context has no resolvable track and the caller maps it to
 * `ERR_EMPTY_PLAYABLE_QUEUE`.
 */
interface QueueSourceResolver {
    suspend fun resolve(source: PlaybackSource): List<ResolvedTrack>
}
