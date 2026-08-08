package com.estebancoloradogonzalez.sonus.core.domain.port

import com.estebancoloradogonzalez.sonus.core.domain.model.NowPlayingState
import kotlinx.coroutines.flow.Flow

/**
 * Port toward the Playback Engine (C-02) — the domain's only handle on transport (blueprint §3,
 * [RF-07]/[RF-13]). Implemented in `:app`/`:service:playback` over Media3 (ADR-002). Only the
 * operations required so far are declared; play/pause, next/prev, seek, stop… arrive in US-014+.
 */
interface PlaybackController {
    /**
     * Prepares and starts playback of the current session (the queue and pointer already persisted by
     * [SessionRepository]). Transition `IDLE/STOPPED → PREPARING → PLAYING`, sub-second ([RNF-02],
     * §5.1). When the current track is `PODCAST` with a resume marker, playback starts from the
     * persisted `positionMs` (Escenario 6); tracks that turn out non-`AVAILABLE` are auto-skipped
     * ([RF-09], Escenario 10).
     */
    suspend fun prepareAndPlay()

    /** Real-time engine projection (`TRG-OBS-01`, §2.5). */
    fun observeNowPlaying(): Flow<NowPlayingState>
}
